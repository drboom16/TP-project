import Phaser from "phaser";
import type { GameConfig } from "../config/types";
import { Palette } from "../config/palette";
import { fetchWave } from "../api/client";

/**
 * The main play scene.
 *
 * MIXED — this draws a working placeholder board out of coloured shapes so nobody waits on
 * art (as the spec asks). The real gameplay is left for the team:
 *
 *  - TODO(lead 1 — map, combat & flow): spawn/move bombers along the corridor, gun range,
 *    targeting (furthest-along bomber), reload, damage, bomb damage, destroying lines, the
 *    kill / line-destroyed / base-destroyed / wave-cleared events, the build↔wave turn loop,
 *    win at wave 10, loss at base HP 0, restart, and wiring the backend economy/sessions.
 *  - TODO(lead 2 — interface & art): a real top bar, side panel for build/upgrade/sell/repair
 *    with costs and "why disabled" reasons, range circles, HP bars, sprites for the three
 *    bombers, three guns, four buildings, lines and base, plus title/game-over.
 *
 * Everything below is deliberately simple; replace it freely.
 */
export class GameScene extends Phaser.Scene {
  private config!: GameConfig;

  constructor() {
    super("Game");
  }

  create(): void {
    this.config = this.registry.get("config") as GameConfig;

    this.drawTopBar();
    this.drawCorridor();
    this.drawPlots();
    this.drawControls();
    this.drawWaveBombers();
  }

  /**
   * DONE (end-to-end demo) — the complete chain for rendering a backend entity in the UI:
   * fetch the wave from the Java backend (GET /api/waves/1), then draw one marker per bomber,
   * coloured/sized by type. This is the pattern Lead 1 extends into real spawning + movement.
   */
  private drawWaveBombers(): void {
    const colour: Record<string, number> = {
      light: 0xf2c14e,
      standard: 0xe8863a,
      heavy: 0xd9534f,
    };
    const radius: Record<string, number> = { light: 7, standard: 10, heavy: 15 };

    fetchWave(1)
      .then((wave) => {
        this.add.text(
          48,
          52,
          `Wave ${wave.waveNumber}: ${wave.typeSequence.length} bombers — from GET /api/waves/${wave.waveNumber}`,
          { color: Palette.text, fontSize: "13px" },
        );

        const startX = 70;
        const topY = 120;
        wave.typeSequence.forEach((type, i) => {
          const x = startX + (i % 8) * 34;
          const y = topY + Math.floor(i / 8) * 46;
          const dot = this.add.circle(x, y, radius[type] ?? 8, colour[type] ?? 0xffffff);
          // A gentle drift to the right so it reads as "flying up the corridor".
          this.tweens.add({ targets: dot, x: x + 60, duration: 1600, yoyo: true, repeat: -1 });
        });
      })
      .catch((err: unknown) => {
        // eslint-disable-next-line no-console
        console.error("Could not load wave", err);
      });
  }

  // ----- Placeholder rendering (DONE as a starting point) --------------------------------

  private drawTopBar(): void {
    const { width } = this.scale;
    this.add.rectangle(0, 0, width, 44, 0x11191f).setOrigin(0, 0);

    const stock = this.config.startingStock;
    const line = `GOLD ${stock.gold}    STEEL ${stock.steel}    COAL ${stock.coal}    FOOD ${stock.food}    WAVE 1/10    BASE HP ${this.config.baseHp}`;
    this.add.text(16, 12, line, { color: Palette.accent, fontSize: "18px" });

    // TODO(lead 2): make these live — bind to real game state and update each turn.
  }

  private drawCorridor(): void {
    const left = 40;
    const right = 1240;
    const top = 70;
    const bottom = 520;

    this.add
      .rectangle(left, top, right - left, bottom - top, Palette.corridor)
      .setOrigin(0, 0);

    const lines = this.config.defenceLines;
    const usableWidth = right - left - 120; // leave room for the base on the right
    const gap = usableWidth / lines.count;

    for (let i = 0; i < lines.count; i++) {
      const x = left + 40 + i * gap;
      this.drawDefenceLine(x, top + 20, bottom - top - 40, i + 1, lines.gunSlotsPerLine);
    }

    // Base on the far right.
    this.add.rectangle(right - 70, top + 20, 50, bottom - top - 40, Palette.base).setOrigin(0, 0);
    this.add.text(right - 70, bottom + 4, "BASE", { color: Palette.text, fontSize: "14px" });

    // TODO(lead 1): bombers enter from the left and fly right toward the base.
  }

  private drawDefenceLine(
    x: number,
    y: number,
    height: number,
    index: number,
    slots: number,
  ): void {
    this.add.rectangle(x, y, 24, height, Palette.line).setOrigin(0, 0);
    this.add.text(x - 2, y - 18, `L${index}`, { color: Palette.text, fontSize: "14px" });

    // Gun slots down the line.
    const slotGap = height / slots;
    for (let s = 0; s < slots; s++) {
      this.add
        .rectangle(x + 30, y + s * slotGap + slotGap / 2 - 10, 20, 20, Palette.slotEmpty)
        .setOrigin(0, 0);
    }

    // TODO(lead 2): draw the line's HP bar; grey it out / recolour when destroyed.
    // TODO(lead 1): clicking a slot should let the player build/select a gun.
  }

  private drawPlots(): void {
    const top = 540;
    this.add.text(16, top - 24, "Supply (plots)", { color: Palette.text, fontSize: "16px" });
    for (let i = 0; i < 8; i++) {
      this.add.rectangle(16 + i * 110, top, 96, 140, Palette.plot).setOrigin(0, 0);
    }
    // TODO(lead 2): place farms/mines/mills/refineries here and show output (output numbers
    // come from the backend economy that Trainee 1 builds).
  }

  private drawControls(): void {
    const y = 700;
    this.makeButton(1040, y - 24, "START WAVE", () => {
      // TODO(lead 1): kick off the wave phase (fetch the wave, spawn the bombers).
    });
    this.makeButton(1150, y - 24, "PAUSE", () => {
      // TODO(lead 1): pause/resume the simulation.
    });
    this.makeButton(1220, y - 24, "2x", () => {
      // TODO(lead 1): toggle 2x speed (this.time.timeScale / physics timeScale).
    });
  }

  private makeButton(x: number, y: number, label: string, onClick: () => void): void {
    const text = this.add
      .text(x, y, label, { color: Palette.text, backgroundColor: "#1d2933", fontSize: "16px" })
      .setPadding(8, 6, 8, 6)
      .setInteractive({ useHandCursor: true });
    text.on("pointerdown", onClick);
  }
}
