import Phaser from "phaser";
import { activeMap } from "./map/maps";
import { BootScene } from "./scenes/BootScene";
import { GameScene } from "./scenes/GameScene";

const config: Phaser.Types.Core.GameConfig = {
  type: Phaser.AUTO,
  parent: "battlefield",
  width: activeMap.cols * activeMap.tile,
  height: activeMap.rows * activeMap.tile,
  backgroundColor: "#0E1A11",
  pixelArt: true,
  banner: false,
  scale: {
    mode: Phaser.Scale.FIT,
    autoCenter: Phaser.Scale.CENTER_BOTH,
  },
  scene: [BootScene, GameScene],
};

// eslint-disable-next-line no-new
new Phaser.Game(config);
