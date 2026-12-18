import Phaser from "phaser";
import { advanceSession, fetchWave, recordScore, startGame, type GameSession } from "../api/client";
import { localWave } from "../combat/waves";
import {
  bomberCell,
  createWaveSim,
  pickTarget,
  tickWave,
  type WaveSimState,
} from "../combat/waveSim";
import type { GameConfig } from "../config/types";
import { activeMap } from "../map/maps";
import type { PlacedScenery } from "../map/types";
import { ANCHORS, registerTextures } from "../render/sprites";
import { paintMap, paintRiverCells } from "../render/terrain";
import { mountHud } from "../shell/hud";
import { hideOverlay, showEnd, showTitle } from "../shell/overlay";
import {
  Board,
  type Occupant,
  buildingSpec,
  gunCombat,
  productionPreview,
} from "../state/board";

interface Actor {
  role: "scenery" | "gun" | "plant" | "bomber" | "base";
  c: number;
  r: number;
  root: Phaser.GameObjects.Container;
  cx: number;
  cy: number;
  pathIndex?: number;
  bomberId?: number;
  hp?: number;
  maxHp?: number;
  range?: number;
  specId?: string;
  barrel?: Phaser.GameObjects.Image;
  lock?: Phaser.GameObjects.Image;
  tick?: (elapsed: number) => void;
}

interface Tracer {
  x1: number;
  y1: number;
  x2: number;
  y2: number;
  color: number;
  width: number;
  born: number;
}

const TILE = activeMap.tile;

/** Battlefield: build on the grass, then fight each wave along the road. */
export class GameScene extends Phaser.Scene {
  private board!: Board;
  private actors: Actor[] = [];
  private overlay!: Phaser.GameObjects.Graphics;
  private beams!: Phaser.GameObjects.Graphics;
  private tracers: Tracer[] = [];
  private ground!: CanvasRenderingContext2D;
  private groundTex!: Phaser.Textures.CanvasTexture;
  private seenRevision = -1;
  private elapsed = 0;
  private riverMs = 0;
  private riverPhase = 0;
  private paused = false;
  private speed: 1 | 2 = 1;
  private refreshHud: () => void = () => {};
  private sim: WaveSimState | null = null;
  private started = false;
  private playerName = "Commander";
  private session: GameSession | null = null;
  private resolving = false;

  constructor() {
    super("Game");
  }

  create(): void {
    const config = this.registry.get("config") as GameConfig;
    this.board = new Board(config, activeMap);
    registerTextures(this);
    this.drawGround();
    this.beams = this.add.graphics().setDepth(950);
    this.overlay = this.add.graphics().setDepth(1000);
    this.cameras.main.roundPixels = true;

    const hud = mountHud({
      board: this.board,
      paused: () => this.paused,
      speed: () => this.speed,
      onPause: () => {
        this.paused = !this.paused;
        this.applyClock();
      },
      onSpeed: () => {
        this.speed = this.speed === 1 ? 2 : 1;
        this.applyClock();
      },
      onStartWave: () => {
        void this.startWave();
      },
      onChange: () => this.syncFromBoard(),
    });
    this.refreshHud = hud.refresh;
    this.applyClock();
    this.syncFromBoard();
    this.presentTitle();

    this.input.setDefaultCursor("pointer");
    this.input.on("pointerdown", (pointer: Phaser.Input.Pointer) => {
      if (!this.started) return;
      const c = Math.floor(pointer.worldX / TILE);
      const r = Math.floor(pointer.worldY / TILE);
      this.board.select(c, r);
      this.syncFromBoard();
    });
  }

  update(time: number, delta: number): void {
    void time;
    const step = delta * this.time.timeScale;
    if (step <= 0) return;
    this.elapsed += step;
    this.riverMs += step;
    if (this.riverMs >= 520) {
      this.riverMs = 0;
      this.riverPhase = (this.riverPhase + 1) % 4;
      paintRiverCells(this.ground, activeMap, this.riverPhase);
      this.groundTex.refresh();
    }
    for (const actor of this.actors) actor.tick?.(this.elapsed);
    if (this.sim && this.board.phase === "wave" && !this.resolving) {
      const events = tickWave(this.sim, activeMap.path, step / 1000);
      this.syncLiveBombers();
      this.collectShots(events);
      this.drawBeams();
      this.drawSelection();
      if (this.sim.finished) void this.finishWave();
    } else {
      this.drawBeams();
      this.drawSelection();
    }
  }

  private presentTitle(): void {
    this.started = false;
    showTitle({
      onStart: (name) => {
        void this.beginGame(name);
      },
      onRestart: () => this.restartGame(),
      onEndless: () => this.continueEndless(),
    });
  }

  private async beginGame(name: string): Promise<void> {
    this.playerName = name;
    this.board.restart();
    this.session = null;
    try {
      this.session = await startGame(name);
    } catch {
      this.session = null;
    }
    this.started = true;
    hideOverlay();
    this.syncFromBoard();
  }

  private restartGame(): void {
    this.sim = null;
    this.resolving = false;
    this.presentTitle();
    this.board.restart();
    this.syncFromBoard();
  }

  private continueEndless(): void {
    this.board.continueEndless();
    hideOverlay();
    this.syncFromBoard();
  }

  private async startWave(): Promise<void> {
    if (!this.started || this.board.phase !== "build") return;
    let wave;
    try {
      wave = await fetchWave(this.board.wave);
    } catch {
      wave = localWave(this.board.wave, this.board.config);
    }
    this.board.beginWave();
    const guns = this.board.occupants
      .filter((unit) => unit.kind === "gun")
      .map((unit) => {
        const combat = gunCombat(unit, this.board.config);
        return {
          c: unit.c,
          r: unit.r,
          damage: combat.damage,
          reload: combat.reload,
          range: combat.range,
          cooldown: 0,
          dry: this.board.dryGuns.has(`${unit.c},${unit.r}`),
        };
      });
    this.sim = createWaveSim(this.board.config, wave.typeSequence, guns, this.board.baseHp);
    this.syncFromBoard();
  }

  private async finishWave(): Promise<void> {
    if (!this.sim || this.resolving) return;
    this.resolving = true;
    const fought = this.board.wave;
    this.board.finishWave(this.sim.baseHp);
    this.sim = null;
    this.tracers = [];
    this.beams.clear();
    this.syncFromBoard();
    this.showProduction();
    await this.persist(fought);
    this.syncFromBoard();
    if (this.board.phase === "won" || this.board.phase === "lost") {
      showEnd(this.board.phase, fought, {
        onStart: () => undefined,
        onRestart: () => this.restartGame(),
        onEndless: () => this.continueEndless(),
      });
    }
    this.resolving = false;
  }

  private async persist(foughtWave: number): Promise<void> {
    if (!this.session) return;
    try {
      this.session = await advanceSession(this.session.id, {
        currentWave: this.session.status === "WON" ? foughtWave : foughtWave,
        baseHp: this.board.baseHp,
        gold: this.board.stock.gold,
        steel: this.board.stock.steel,
        coal: this.board.stock.coal,
        food: this.board.stock.food,
      });
    } catch {
      // Keep playing locally if a save fails.
    }
    if (this.board.phase === "lost" || (this.board.phase === "won" && !this.board.endless)) {
      try {
        await recordScore(
          this.playerName,
          foughtWave,
          this.board.phase === "lost" ? "LOST" : "WON",
        );
      } catch {
        // Leaderboard is optional when the API is down.
      }
    }
  }

  private applyClock(): void {
    this.time.timeScale = this.paused ? 0 : this.speed;
  }

  private syncFromBoard(): void {
    if (this.seenRevision !== this.board.revision) {
      this.seenRevision = this.board.revision;
      this.syncActors();
    }
    this.drawBeams();
    this.drawSelection();
    this.refreshHud();
  }

  private drawGround(): void {
    const canvas = document.createElement("canvas");
    canvas.width = activeMap.cols * TILE;
    canvas.height = activeMap.rows * TILE;
    const ctx = canvas.getContext("2d");
    if (!ctx) throw new Error("Could not draw the map");
    paintMap(ctx, activeMap, 0);
    const texture = this.textures.addCanvas("ground", canvas);
    if (!texture) throw new Error("Could not store the map texture");
    texture.setFilter(Phaser.Textures.FilterMode.NEAREST);
    this.ground = ctx;
    this.groundTex = texture;
    this.add.image(0, 0, "ground").setOrigin(0, 0).setDepth(0);
  }

  private syncActors(): void {
    this.tweens.killAll();
    for (const actor of this.actors) actor.root.destroy();
    this.actors = [];
    for (const scenery of activeMap.scenery) this.addScenery(scenery);
    this.board.occupants.forEach((unit, index) => {
      if (unit.kind === "gun") this.addGun(unit);
      else this.addPlant(unit, index);
    });
    if (this.sim) {
      for (const bomber of this.sim.bombers) {
        if (bomber.spawned && !bomber.destroyed && !bomber.bombed) this.addLiveBomber(bomber.id);
      }
    }
    this.addBase();
  }

  private addScenery(item: PlacedScenery): void {
    const homeX = item.c * TILE;
    const homeY = item.r * TILE;
    const root = this.add.container(homeX, homeY);
    const image = this.add.image(0, 0, `${item.kind}-${item.variant}`).setOrigin(0, 0);
    if (item.drawScale !== 1) image.setScale(item.drawScale);
    root.add(image);
    root.setDepth(layerDepth(item.r, item.h, item.kind === "peak" ? 1 : item.kind === "crag" ? 2 : item.kind === "bush" ? 3 : 4));
    const actor: Actor = { role: "scenery", c: item.c, r: item.r, root, cx: homeX + (item.w * TILE) / 2, cy: homeY + item.h * TILE - 8 };
    if (item.kind === "tree" || item.kind === "bush") {
      const sway = item.kind === "tree" ? 1.5 : 1;
      actor.tick = (elapsed) => {
        root.x = homeX + Math.sin(elapsed / 520 + item.c) * sway;
      };
    }
    this.actors.push(actor);
  }

  private addGun(unit: Occupant): void {
    const combat = gunCombat(unit, this.board.config);
    const dry = this.board.dryGuns.has(`${unit.c},${unit.r}`) || productionPreview(this.board).dry.has(`${unit.c},${unit.r}`);
    const root = this.add.container(unit.c * TILE, unit.r * TILE);
    const pit = this.add.image(0, 0, "gun-pit").setOrigin(0, 0);
    const barrel = this.add.image(ANCHORS.barrel.x, ANCHORS.barrel.y, `barrel-${unit.specId}`).setOrigin(0.5, 1);
    const rim = this.add.graphics();
    rim.lineStyle(2, dry ? 0xc94a42 : 0x88c999, 1);
    rim.strokeCircle(TILE / 2, TILE / 2, 15);
    const lock = this.add.image(6, 6, "lock-dot").setOrigin(0, 0).setVisible(false);
    root.add([pit, barrel, rim, lock]);
    root.setDepth(layerDepth(unit.r, 1, 6));
    const actor: Actor = {
      role: "gun",
      c: unit.c,
      r: unit.r,
      root,
      cx: unit.c * TILE + TILE / 2,
      cy: unit.r * TILE + TILE / 2,
      range: combat.range,
      specId: unit.specId,
      barrel,
      lock,
    };
    actor.tick = (elapsed) => this.aim(actor, elapsed);
    this.actors.push(actor);
  }

  private addPlant(unit: Occupant, index: number): void {
    const spec = buildingSpec(this.board.config, unit.specId);
    const root = this.add.container(unit.c * TILE, unit.r * TILE);
    root.add(this.add.image(0, 0, "plot").setOrigin(0, 0));
    root.setDepth(layerDepth(unit.r, 1, 5));
    const actor: Actor = {
      role: "plant",
      c: unit.c,
      r: unit.r,
      root,
      cx: unit.c * TILE + TILE / 2,
      cy: unit.r * TILE + TILE / 2,
    };

    if (spec.id === "farm") {
      const primary = this.add.image(0, 0, "plant-farm").setOrigin(0, 0);
      const sway = this.add.image(0, 0, "plant-farm-b").setOrigin(0, 0);
      const vane = this.add.image(ANCHORS.vane.x, ANCHORS.vane.y, "vane").setOrigin(0.5, 0.5);
      root.add([primary, sway, vane]);
      actor.tick = (elapsed) => {
        const frame = Math.floor(elapsed / 700) % 2 === 1;
        primary.setVisible(!frame);
        sway.setVisible(frame);
        vane.rotation = elapsed / 480;
      };
    } else if (spec.id === "coal_mine") {
      const mine = this.add.image(0, 0, "plant-coal").setOrigin(0, 0);
      const cart = this.add.image(8, ANCHORS.cart.y, "cart").setOrigin(0, 0.5);
      root.add([mine, cart]);
      actor.tick = (elapsed) => {
        const t = (elapsed % 1600) / 1600;
        const ping = t < 0.5 ? t * 2 : (1 - t) * 2;
        cart.x = 6 + ping * 16;
      };
    } else if (spec.id === "steel_mill") {
      const mill = this.add.image(0, 0, "plant-steel").setOrigin(0, 0);
      const fireA = this.add.image(ANCHORS.fire.x, ANCHORS.fire.y, "fire-a").setOrigin(0, 0);
      const fireB = this.add.image(ANCHORS.fire.x, ANCHORS.fire.y, "fire-b").setOrigin(0, 0);
      root.add([mill, fireA, fireB]);
      let nextSmoke = 400 + index * 200;
      actor.tick = (elapsed) => {
        const hot = Math.floor(elapsed / 180) % 2 === 1;
        fireA.setVisible(!hot);
        fireB.setVisible(hot);
        if (elapsed >= nextSmoke) {
          nextSmoke = elapsed + 700;
          this.puff(root.x + ANCHORS.stack.x, root.y + ANCHORS.stack.y, 0xd6d3d1);
          this.puff(root.x + 28, root.y + ANCHORS.stack.y, 0xd6d3d1);
        }
      };
    } else {
      const refinery = this.add.image(0, 0, "plant-gold").setOrigin(0, 0);
      root.add(refinery);
      let nextSteam = 300 + index * 200;
      actor.tick = (elapsed) => {
        if (elapsed >= nextSteam) {
          nextSteam = elapsed + 500;
          this.puff(root.x + ANCHORS.steam.x, root.y + ANCHORS.steam.y, 0xfde68a);
        }
      };
    }
    this.actors.push(actor);
  }

  private addLiveBomber(bomberId: number): void {
    if (!this.sim) return;
    const bomber = this.sim.bombers[bomberId];
    const pos = bomberCell(bomber, activeMap.path);
    const root = this.add.container(pos.x * TILE, pos.y * TILE);
    root.add(this.add.image(0, 0, `bomber-${bomber.specId}`).setOrigin(0, 0));
    root.setDepth(layerDepth(pos.y, 1, 7));
    this.actors.push({
      role: "bomber",
      c: pos.x,
      r: pos.y,
      root,
      cx: pos.x * TILE + TILE / 2,
      cy: pos.y * TILE + TILE / 2,
      pathIndex: bomber.progress,
      bomberId,
      hp: bomber.hp,
      maxHp: bomber.maxHp,
    });
  }

  private addBase(): void {
    const { base } = activeMap;
    const root = this.add.container(base.c * TILE, base.r * TILE);
    root.add(this.add.image(-12, -20, "base").setOrigin(0, 0));
    root.setDepth(layerDepth(base.r + 1, 1, 12));
    this.actors.push({
      role: "base",
      c: base.c,
      r: base.r,
      root,
      cx: base.c * TILE + TILE / 2,
      cy: base.r * TILE + TILE / 2,
      hp: this.sim?.baseHp ?? this.board.baseHp,
      maxHp: this.board.config.baseHp,
    });
  }

  private syncLiveBombers(): void {
    if (!this.sim) return;
    const live = new Set(
      this.sim.bombers.filter((bomber) => bomber.spawned && !bomber.destroyed && !bomber.bombed).map((bomber) => bomber.id),
    );
    for (const actor of [...this.actors]) {
      if (actor.role !== "bomber" || actor.bomberId === undefined) continue;
      if (!live.has(actor.bomberId)) {
        actor.root.destroy();
        this.actors = this.actors.filter((item) => item !== actor);
        continue;
      }
      const bomber = this.sim.bombers[actor.bomberId];
      const pos = bomberCell(bomber, activeMap.path);
      actor.root.x = pos.x * TILE;
      actor.root.y = pos.y * TILE + Math.sin(this.elapsed / 280 + bomber.progress) * 1.5;
      actor.cx = pos.x * TILE + TILE / 2;
      actor.cy = pos.y * TILE + TILE / 2;
      actor.pathIndex = bomber.progress;
      actor.hp = bomber.hp;
    }
    for (const id of live) {
      if (!this.actors.some((actor) => actor.bomberId === id)) this.addLiveBomber(id);
    }
    const base = this.actors.find((actor) => actor.role === "base");
    if (base) base.hp = this.sim.baseHp;
  }

  private aim(gun: Actor, elapsed: number): void {
    if (!gun.barrel) return;
    const target = this.furthestBomber(gun);
    const desired = target
      ? Phaser.Math.Angle.Between(gun.cx, gun.cy, target.cx, target.cy) + Math.PI / 2
      : Math.sin(elapsed / 700 + gun.c) * 0.45;
    gun.barrel.rotation = Phaser.Math.Angle.RotateTo(gun.barrel.rotation, desired, 0.08);
    gun.lock?.setVisible(target !== undefined);
  }

  private furthestBomber(gun: Actor): Actor | undefined {
    if (this.sim && gun.range !== undefined) {
      const simGun = this.sim.guns.find((item) => item.c === gun.c && item.r === gun.r);
      if (!simGun) return undefined;
      const target = pickTarget(simGun, this.sim.bombers, activeMap.path);
      if (!target) return undefined;
      return this.actors.find((actor) => actor.bomberId === target.id);
    }
    return undefined;
  }

  private collectShots(events: { kind: string; bomberId?: number; gunC?: number; gunR?: number }[]): void {
    for (const event of events) {
      if (event.kind !== "fire" || event.bomberId === undefined || event.gunC === undefined || event.gunR === undefined) {
        continue;
      }
      const gun = this.actors.find((actor) => actor.role === "gun" && actor.c === event.gunC && actor.r === event.gunR);
      if (!gun || !this.sim) continue;
      const muzzle = this.muzzlePoint(gun);
      const bomber = this.sim.bombers[event.bomberId];
      const pos = bomber ? bomberCell(bomber, activeMap.path) : null;
      const tx = pos ? pos.x * TILE + TILE / 2 : muzzle.x;
      const ty = pos ? pos.y * TILE + TILE / 2 : muzzle.y;
      const style = beamStyle(gun.specId);
      this.tracers.push({
        x1: muzzle.x,
        y1: muzzle.y,
        x2: tx,
        y2: ty,
        color: style.shot,
        width: style.shotWidth,
        born: this.elapsed,
      });
    }
  }

  private drawBeams(): void {
    this.beams.clear();
    this.tracers = this.tracers.filter((shot) => this.elapsed - shot.born < 160);

    for (const shot of this.tracers) {
      const age = (this.elapsed - shot.born) / 160;
      const alpha = Math.max(0, 1 - age);
      this.beams.lineStyle(shot.width + 2, shot.color, alpha * 0.35);
      this.beams.lineBetween(shot.x1, shot.y1, shot.x2, shot.y2);
      this.beams.lineStyle(shot.width, 0xfff7d6, alpha);
      this.beams.lineBetween(shot.x1, shot.y1, shot.x2, shot.y2);
      this.beams.fillStyle(shot.color, alpha);
      this.beams.fillCircle(shot.x1, shot.y1, 3 + shot.width);
      this.beams.fillCircle(shot.x2, shot.y2, 2 + shot.width * 0.6);
    }
  }

  private muzzlePoint(gun: Actor): { x: number; y: number } {
    const angle = (gun.barrel?.rotation ?? 0) - Math.PI / 2;
    const length = gun.specId === "heavy" ? 16 : gun.specId === "standard" ? 14 : 11;
    return {
      x: gun.cx + Math.cos(angle) * length,
      y: gun.cy + Math.sin(angle) * length,
    };
  }

  private showProduction(): void {
    const colors: Record<string, string> = {
      GOLD: "#E6B34B",
      STEEL: "#EDE6D6",
      COAL: "#D6D3D1",
      FOOD: "#6EE787",
    };
    for (const yielded of this.board.lastYields) {
      const plant = this.actors.find((actor) => actor.role === "plant" && actor.c === yielded.c && actor.r === yielded.r);
      if (!plant || yielded.amount <= 0) continue;
      this.floatText(
        plant.cx,
        plant.cy - 18,
        `+${Math.round(yielded.amount).toLocaleString("en-US")} ${yielded.resource}`,
        colors[yielded.resource] ?? "#EDE6D6",
      );
    }
  }

  private floatText(x: number, y: number, message: string, color: string): void {
    const text = this.add
      .text(x, y, message, {
        fontFamily: "Courier Prime, Courier New, monospace",
        fontSize: "12px",
        fontStyle: "bold",
        color,
        stroke: "#1a120c",
        strokeThickness: 3,
      })
      .setOrigin(0.5, 1)
      .setDepth(2000);
    this.tweens.add({
      targets: text,
      y: y - 22,
      alpha: 0,
      duration: 1400,
      onComplete: () => text.destroy(),
    });
  }

  private puff(x: number, y: number, tint: number): void {
    const puff = this.add.image(x, y, "puff").setTint(tint).setDepth(1800);
    this.tweens.add({
      targets: puff,
      y: y - 16,
      alpha: 0,
      duration: 900,
      onComplete: () => puff.destroy(),
    });
  }

  private drawSelection(): void {
    const selection = this.board.selection;
    this.overlay.clear();
    if (selection.kind === "gun") {
      const unit = this.board.selectedUnit();
      if (unit) {
        const range = gunCombat(unit, this.board.config).range * TILE;
        this.overlay.fillStyle(0x60a5fa, 0.16);
        this.overlay.lineStyle(2, 0x93c5fd, 0.95);
        this.overlay.fillCircle(unit.c * TILE + TILE / 2, unit.r * TILE + TILE / 2, range);
        this.overlay.strokeCircle(unit.c * TILE + TILE / 2, unit.r * TILE + TILE / 2, range);
      }
    }
    if (selection.kind !== "none") {
      this.overlay.lineStyle(2, 0xe6b34b, 1);
      for (let dy = 0; dy < selection.h; dy++) {
        for (let dx = 0; dx < selection.w; dx++) {
          this.overlay.strokeRect((selection.c + dx) * TILE + 1, (selection.r + dy) * TILE + 1, TILE - 2, TILE - 2);
        }
      }
    }
    this.paintHpBars();
  }

  private paintHpBars(): void {
    for (const actor of this.actors) {
      if ((actor.role !== "bomber" && actor.role !== "base") || actor.hp === undefined || actor.maxHp === undefined) continue;
      const width = actor.role === "base" ? 36 : 22;
      const ratio = Math.max(0, actor.hp / actor.maxHp);
      const x = actor.cx - width / 2;
      const y = actor.cy - (actor.role === "base" ? 28 : 16);
      this.overlay.fillStyle(0x1a120c, 0.9);
      this.overlay.fillRect(x, y, width, 4);
      this.overlay.fillStyle(ratio > 0.4 ? 0x6ee787 : 0xc94a42, 1);
      this.overlay.fillRect(x, y, width * ratio, 4);
    }
  }
}

function layerDepth(r: number, h: number, layer: number): number {
  return (r + h) * 20 + layer;
}

function beamStyle(specId: string | undefined): { shot: number; shotWidth: number } {
  if (specId === "heavy") return { shot: 0xfb923c, shotWidth: 3 };
  if (specId === "standard") return { shot: 0xfde68a, shotWidth: 2 };
  return { shot: 0xf8fafc, shotWidth: 1.5 };
}
