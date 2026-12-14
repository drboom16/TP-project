import Phaser from "phaser";
import { fetchConfig } from "../api/client";
import { fallbackConfig } from "../config/fallbackConfig";
import { Palette } from "../config/palette";
import type { GameConfig } from "../config/types";

/**
 * Loads rule numbers, then opens the battlefield. The map itself does not come
 * from the backend. If the API is down, local rules keep the shell usable.
 */
export class BootScene extends Phaser.Scene {
  constructor() {
    super("Boot");
  }

  create(): void {
    const { width, height } = this.scale;
    this.add
      .text(width / 2, height / 2, "Loading battlefield…", {
        color: Palette.text,
        fontFamily: "Courier Prime, Courier New, monospace",
        fontSize: "24px",
      })
      .setOrigin(0.5);
    void this.boot();
  }

  private async boot(): Promise<void> {
    await Promise.race([
      document.fonts.load("16px Courier Prime"),
      new Promise((resolve) => window.setTimeout(resolve, 1200)),
    ]).catch(() => undefined);

    try {
      const config = await Promise.race([
        fetchConfig(),
        new Promise<GameConfig>((_resolve, reject) => {
          window.setTimeout(() => reject(new Error("config timeout")), 2000);
        }),
      ]);
      this.registry.set("config", config);
    } catch (err) {
      console.info("Blitz Defence is using local rules until the backend is up.");
      console.info(err);
      this.registry.set("config", fallbackConfig);
    }
    this.scene.start("Game");
  }
}
