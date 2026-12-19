import type { GameConfig } from "./types";

/**
 * Same numbers as GameConfig.defaults() in the backend. Used only when
 * GET /api/config cannot be reached, so the battlefield can be built on its own.
 * Once the backend is up, BootScene prefers that payload.
 */
export const fallbackConfig: GameConfig = {
  baseHp: 100,
  defenceLines: { count: 5, hpEach: 100, gunSlotsPerLine: 4 },
  startingStock: { gold: 1000, steel: 2000, coal: 1000, food: 500 },
  bombers: [
    { id: "light", name: "Light", aircraft: "Dornier Do 17", hp: 20, bombDamage: 5, speedTilesPerSecond: 0.75, power: 1 },
    { id: "standard", name: "Standard", aircraft: "Heinkel He 111", hp: 40, bombDamage: 10, speedTilesPerSecond: 1, power: 2 },
    { id: "heavy", name: "Heavy", aircraft: "Dornier Do 217", hp: 150, bombDamage: 20, speedTilesPerSecond: 1.25, power: 7 },
  ],
  guns: [
    { id: "light", name: "Light", gun: "Bofors 40 mm", damage: 1, reloadSeconds: 0.5, rangeTiles: 2, costSteel: 200, upkeepCoal: 20 },
    { id: "standard", name: "Standard", gun: "QF 3.7-inch", damage: 10, reloadSeconds: 3, rangeTiles: 4, costSteel: 750, upkeepCoal: 100 },
    { id: "heavy", name: "Heavy", gun: "QF 4.5-inch", damage: 25, reloadSeconds: 6, rangeTiles: 6, costSteel: 4000, upkeepCoal: 750 },
  ],
  buildings: [
    { id: "farm", name: "Farm", produces: "FOOD", producesPerTurn: 1000, costGold: 100, upkeepFood: 0 },
    { id: "coal_mine", name: "Coal mine", produces: "COAL", producesPerTurn: 1000, costGold: 100, upkeepFood: 25 },
    { id: "steel_mill", name: "Steel mill", produces: "STEEL", producesPerTurn: 1000, costGold: 300, upkeepFood: 25 },
    { id: "gold_refinery", name: "Gold refinery", produces: "GOLD", producesPerTurn: 1000, costGold: 300, upkeepFood: 25 },
  ],
  upgrades: {
    plantEfficiency: {
      id: "plant_efficiency",
      name: "Plant efficiency",
      maxLevels: 5,
      costFractionOfSpent: 0.3,
      outputMultiplierPerLevel: 1.25,
      upkeepMultiplierPerLevel: 1.15,
      reloadMultiplierPerLevel: 1,
      damageMultiplierPerLevel: 1,
    },
    crewTraining: {
      id: "crew_training",
      name: "Crew training",
      maxLevels: 3,
      costFractionOfSpent: 0.4,
      outputMultiplierPerLevel: 1,
      upkeepMultiplierPerLevel: 1,
      reloadMultiplierPerLevel: 0.85,
      damageMultiplierPerLevel: 1,
    },
    improvedMunitions: {
      id: "improved_munitions",
      name: "Improved munitions",
      maxLevels: 2,
      costFractionOfSpent: 0.4,
      outputMultiplierPerLevel: 1,
      upkeepMultiplierPerLevel: 1,
      reloadMultiplierPerLevel: 1,
      damageMultiplierPerLevel: 1.2,
    },
  },
  waves: [
    { wave: 1, light: 4, standard: 0, heavy: 0, totalPower: 4 },
    { wave: 2, light: 4, standard: 1, heavy: 0, totalPower: 6 },
    { wave: 3, light: 4, standard: 2, heavy: 0, totalPower: 8 },
    { wave: 4, light: 2, standard: 4, heavy: 0, totalPower: 10 },
    { wave: 5, light: 2, standard: 2, heavy: 1, totalPower: 13 },
    { wave: 6, light: 4, standard: 6, heavy: 0, totalPower: 16 },
    { wave: 7, light: 2, standard: 2, heavy: 2, totalPower: 20 },
    { wave: 8, light: 5, standard: 3, heavy: 2, totalPower: 25 },
    { wave: 9, light: 6, standard: 5, heavy: 2, totalPower: 30 },
    { wave: 10, light: 6, standard: 5, heavy: 3, totalPower: 37 },
  ],
  endlessScaling: { powerGrowthPerWave: 0.1, firstEndlessWave: 11 },
  repairPerHp: { gold: 10000, steel: 10000, coal: 10000, food: 10000 },
  economyRules: {
    scrapRefundFraction: 0.5,
    destroyedLineGunRefundFraction: 0.5,
    farmOutputFactorWhenNoCoal: 0.25,
    clearSceneryGoldPerTile: 150,
  },
};
