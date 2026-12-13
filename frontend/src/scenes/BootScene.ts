import Phaser from "phaser";
import { fetchConfig } from "../api/client";
import { Palette } from "../config/palette";

/**
 * DONE — loads the game config from the backend before the game starts, then hands off to the
 * GameScene. This is the pattern for anything that must be ready before play: fetch it here,
 * stash it in the scene registry, then start the next scene.
 */
export class BootScene extends Phaser.Scene {
  constructor() {
    super("Boot");
  }

  create(): void {
    const { width, height } = this.scale;
    const label = this.add
      .text(width / 2, height / 2, "Loading Blitz Defence…", {
        color: Palette.text,
        fontSize: "24px",
      })
      .setOrigin(0.5);

    fetchConfig()
      .then((config) => {
        // Registry is shared across scenes; GameScene reads it from here.
        this.registry.set("config", config);
        this.scene.start("Game");
      })
      .catch((err: unknown) => {
        label.setText(
          "Could not reach the backend.\nStart it with `cd backend && ./run.sh`,\nthen reload.",
        );
        label.setColor("#d9534f");
        // eslint-disable-next-line no-console
        console.error(err);
      });
  }
}
