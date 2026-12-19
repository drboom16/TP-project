// Types mirroring the backend GameConfig JSON (GET /api/config).
// DONE — keep these in sync with backend/.../config/GameConfig.java. The backend is the single
// source of truth for the numbers; this file is just the TypeScript shape of that JSON.

export type ResourceType = "GOLD" | "STEEL" | "COAL" | "FOOD";

export interface Resources {
  gold: number;
  steel: number;
  coal: number;
  food: number;
}

export interface DefenceLines {
  count: number;
  hpEach: number;
  gunSlotsPerLine: number;
}

export interface BomberSpec {
  id: string;
  name: string;
  aircraft: string;
  hp: number;
  bombDamage: number;
  speedTilesPerSecond: number;
  power: number;
}

export interface GunSpec {
  id: string;
  name: string;
  gun: string;
  damage: number;
  reloadSeconds: number;
  rangeTiles: number;
  costSteel: number;
  upkeepCoal: number;
}

export interface BuildingSpec {
  id: string;
  name: string;
  produces: ResourceType;
  producesPerTurn: number;
  costGold: number;
  upkeepFood: number;
}

export interface UpgradeSpec {
  id: string;
  name: string;
  maxLevels: number;
  costFractionOfSpent: number;
  outputMultiplierPerLevel: number;
  upkeepMultiplierPerLevel: number;
  reloadMultiplierPerLevel: number;
  damageMultiplierPerLevel: number;
}

export interface Upgrades {
  plantEfficiency: UpgradeSpec;
  crewTraining: UpgradeSpec;
  improvedMunitions: UpgradeSpec;
}

export interface WaveSpec {
  wave: number;
  light: number;
  standard: number;
  heavy: number;
  totalPower: number;
}

export interface GameConfig {
  baseHp: number;
  defenceLines: DefenceLines;
  startingStock: Resources;
  bombers: BomberSpec[];
  guns: GunSpec[];
  buildings: BuildingSpec[];
  upgrades: Upgrades;
  waves: WaveSpec[];
  endlessScaling: { powerGrowthPerWave: number; firstEndlessWave: number };
  repairPerHp: Resources;
  economyRules: {
    scrapRefundFraction: number;
    destroyedLineGunRefundFraction: number;
    farmOutputFactorWhenNoCoal: number;
    /** Gold to clear one tile of rocks, trees or bushes. */
    clearSceneryGoldPerTile: number;
  };
}

// GET /api/waves/{n}
export interface Wave {
  waveNumber: number;
  light: number;
  standard: number;
  heavy: number;
  totalPower: number;
  endless: boolean;
  typeSequence: string[];
}
