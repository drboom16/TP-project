import Phaser from "phaser";
import type { GameConfig } from "../config/types";
import { activeMap } from "../map/maps";
import type { PlacedScenery } from "../map/types";
import { ANCHORS, registerTextures } from "../render/sprites";
import { paintMap, paintRiverCells } from "../render/terrain";
import { mountHud } from "../shell/hud";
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
  range?: number;
  barrel?: Phaser.GameObjects.Image;
  lock?: Phaser.GameObjects.Image;
  tick?: (elapsed: number) => void;
}

const TILE = activeMap.tile;

/**
 * Battlefield. The road, river, and landmarks come from the map config.
 * Placements and stock are a local preview until a session API exists.
 *
 *  - TODO(lead 1 — combat & flow): on Start Wave, fetch the wave with `fetchWave` and fly
 *    bombers along `activeMap.path` (bridge included). Mirror the backend `combat` rules for
 *    range, reload, damage and furthest-along targeting; then run the build↔wave loop.
 *  - TODO(lead 2 — interface): HP bars on the base and bombers, title and game-over screens.
 */
export class GameScene extends Phaser.Scene {
  private board!: Board;
  private actors: Actor[] = [];
  private overlay!: Phaser.GameObjects.Graphics;
  private ground!: CanvasRenderingContext2D;
  private groundTex!: Phaser.Textures.CanvasTexture;
  private seenRevision = -1;
  private elapsed = 0;
  private riverMs = 0;
  private riverPhase = 0;
  private paused = false;
  private speed: 1 | 2 = 1;
  private refreshHud: () => void = () => {};

  constructor() {
    super("Game");
  }

  create(): void {
    const config = this.registry.get("config") as GameConfig;
    this.board = new Board(config, activeMap);
    registerTextures(this);
    this.drawGround();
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
      onStartWave: () => this.board.beginWave(),
      onChange: () => this.syncFromBoard(),
    });
    this.refreshHud = hud.refresh;
    this.applyClock();
    this.syncFromBoard();

    this.input.setDefaultCursor("pointer");
    this.input.on("pointerdown", (pointer: Phaser.Input.Pointer) => {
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
  }

  private applyClock(): void {
    this.time.timeScale = this.paused ? 0 : this.speed;
  }

  private syncFromBoard(): void {
    if (this.seenRevision !== this.board.revision) {
      this.seenRevision = this.board.revision;
      this.syncActors();
    }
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
    if (this.board.phase === "build") {
      for (const bomber of activeMap.bombers) this.addBomber(bomber.specId, bomber.c, bomber.r, bomber.pathIndex);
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
    const dry = productionPreview(this.board).dry.has(`${unit.c},${unit.r}`);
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
        this.maybePopup(actor, spec.produces, spec.producesPerTurn, index, elapsed);
      };
    } else if (spec.id === "coal_mine") {
      const mine = this.add.image(0, 0, "plant-coal").setOrigin(0, 0);
      const cart = this.add.image(8, ANCHORS.cart.y, "cart").setOrigin(0, 0.5);
      root.add([mine, cart]);
      actor.tick = (elapsed) => {
        const t = (elapsed % 1600) / 1600;
        const ping = t < 0.5 ? t * 2 : (1 - t) * 2;
        cart.x = 6 + ping * 16;
        this.maybePopup(actor, spec.produces, spec.producesPerTurn, index, elapsed);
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
        this.maybePopup(actor, spec.produces, spec.producesPerTurn, index, elapsed);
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
        this.maybePopup(actor, spec.produces, spec.producesPerTurn, index, elapsed);
      };
    }
    this.actors.push(actor);
  }

  private addBomber(specId: string, c: number, r: number, pathIndex: number): void {
    const homeY = r * TILE;
    const root = this.add.container(c * TILE, homeY);
    root.add(this.add.image(0, 0, `bomber-${specId}`).setOrigin(0, 0));
    root.setDepth(layerDepth(r, 1, 7));
    const actor: Actor = {
      role: "bomber",
      c,
      r,
      root,
      cx: c * TILE + TILE / 2,
      cy: r * TILE + TILE / 2,
      pathIndex,
    };
    actor.tick = (elapsed) => {
      root.y = homeY + Math.sin(elapsed / 280 + pathIndex) * 1.5;
    };
    this.actors.push(actor);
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
    });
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
    if (gun.range === undefined) return undefined;
    const reach = gun.range * TILE;
    let best: Actor | undefined;
    for (const actor of this.actors) {
      if (actor.role !== "bomber" || actor.pathIndex === undefined) continue;
      if (Phaser.Math.Distance.Between(gun.cx, gun.cy, actor.cx, actor.cy) > reach) continue;
      if (!best || actor.pathIndex > (best.pathIndex ?? -1)) best = actor;
    }
    return best;
  }

  private popupAt = new Map<string, number>();

  private maybePopup(actor: Actor, resource: string, amount: number, index: number, elapsed: number): void {
    if (this.board.phase !== "build") return;
    const id = `${actor.c},${actor.r}`;
    const due = this.popupAt.get(id) ?? 500 + index * 1100;
    if (elapsed < due) {
      if (!this.popupAt.has(id)) this.popupAt.set(id, due);
      return;
    }
    this.popupAt.set(id, elapsed + 4800);
    const colors: Record<string, string> = {
      GOLD: "#E6B34B",
      STEEL: "#EDE6D6",
      COAL: "#D6D3D1",
      FOOD: "#6EE787",
    };
    this.floatText(actor.cx, actor.cy - 6, `+${Math.round(amount).toLocaleString("en-US")} ${resource}`, colors[resource] ?? "#EDE6D6");
  }

  private floatText(x: number, y: number, message: string, color: string): void {
    const text = this.add
      .text(x, y, message, {
        fontFamily: "Courier Prime, Courier New, monospace",
        fontSize: "12px",
        fontStyle: "bold",
        color,
      })
      .setOrigin(0.5, 1)
      .setDepth(2000);
    this.tweens.add({
      targets: text,
      y: y - 26,
      alpha: 0,
      duration: 1100,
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
    if (selection.kind === "none") return;
    this.overlay.lineStyle(2, 0xe6b34b, 1);
    for (let dy = 0; dy < selection.h; dy++) {
      for (let dx = 0; dx < selection.w; dx++) {
        this.overlay.strokeRect((selection.c + dx) * TILE + 1, (selection.r + dy) * TILE + 1, TILE - 2, TILE - 2);
      }
    }
  }
}

function layerDepth(r: number, h: number, layer: number): number {
  return (r + h) * 20 + layer;
}
