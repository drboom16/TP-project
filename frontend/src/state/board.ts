import type { BuildingSpec, GameConfig, GunSpec, ResourceType, Resources } from "../config/types";
import type { CompiledMap, PlacedScenery, SceneryKind } from "../map/types";

export interface Occupant {
  c: number;
  r: number;
  kind: "gun" | "plant";
  specId: string;
  /** Steel spent on a gun, gold spent on a plant. Upgrades add to this. */
  spent: number;
  crew: number;
  munitions: number;
  efficiency: number;
}

export interface Selection {
  kind: "gun" | "plant" | "base" | "grass" | "blocked" | "none";
  c: number;
  r: number;
  w: number;
  h: number;
  reason?: "path" | "river" | "bridge" | "scenery";
  label?: string;
  sceneryKind?: SceneryKind;
}

export type UpgradeTrack = "crew" | "munitions" | "efficiency";

export interface PlantYield {
  c: number;
  r: number;
  resource: ResourceType;
  amount: number;
}

/**
 * Local preview of placements and stock so the shell can be used before a
 * session API exists. The Java economy service stays the rules trainees implement;
 * this only spends the spec's prices so the map can be built and sold on screen.
 */
export class Board {
  readonly stock: Resources;
  baseHp: number;
  wave = 1;
  phase: "build" | "wave" | "won" | "lost" = "build";
  occupants: Occupant[];
  selection: Selection;
  dryGuns = new Set<string>();
  endless = false;
  revision = 0;
  /** Plants that actually produced on the last resolved turn. */
  lastYields: PlantYield[] = [];
  /** Scenery the player has paid to clear, keyed by its top-left cell. */
  cleared = new Set<string>();

  constructor(
    readonly config: GameConfig,
    readonly map: CompiledMap,
  ) {
    this.stock = { ...config.startingStock };
    this.baseHp = config.baseHp;
    this.occupants = map.showcase.map((unit) => ({
      c: unit.c,
      r: unit.r,
      kind: unit.kind,
      specId: unit.specId,
      spent: unit.kind === "gun" ? gunSpec(config, unit.specId).costSteel : buildingSpec(config, unit.specId).costGold,
      crew: 0,
      munitions: 0,
      efficiency: 0,
    }));
    const selected = this.occupants.find((unit) => unit.specId === "standard" && unit.kind === "gun") ?? this.occupants[0];
    this.selection = selected
      ? this.describe(selected.c, selected.r)
      : { kind: "base", c: map.base.c, r: map.base.r, w: 1, h: 1 };
  }

  select(c: number, r: number): void {
    if (c < 0 || r < 0 || c >= this.map.cols || r >= this.map.rows) return;
    const next = this.describe(c, r);
    if (next.kind === this.selection.kind && next.c === this.selection.c && next.r === this.selection.r) {
      this.selection = { kind: "none", c: 0, r: 0, w: 0, h: 0 };
      return;
    }
    this.selection = next;
  }

  place(kind: "gun" | "plant", specId: string): void {
    if (this.phase !== "build" || this.selection.kind !== "grass") return;
    const { c, r } = this.selection;
    if (this.occupantAt(c, r)) return;
    if (kind === "gun") {
      const spec = gunSpec(this.config, specId);
      if (this.stock.steel < spec.costSteel) return;
      this.stock.steel -= spec.costSteel;
      this.occupants.push(blank(c, r, "gun", specId, spec.costSteel));
    } else {
      const spec = buildingSpec(this.config, specId);
      if (this.stock.gold < spec.costGold) return;
      this.stock.gold -= spec.costGold;
      this.occupants.push(blank(c, r, "plant", specId, spec.costGold));
    }
    this.selection = this.describe(c, r);
    this.revision += 1;
  }

  sell(): void {
    if (this.phase !== "build") return;
    const unit = this.selectedUnit();
    if (!unit) return;
    const refund = Math.floor(unit.spent * this.config.economyRules.scrapRefundFraction);
    if (unit.kind === "gun") this.stock.steel += refund;
    else this.stock.gold += refund;
    this.occupants = this.occupants.filter((item) => item !== unit);
    this.dryGuns.delete(`${unit.c},${unit.r}`);
    this.selection = this.describe(unit.c, unit.r);
    this.revision += 1;
  }

  upgrade(track: UpgradeTrack): void {
    if (this.phase !== "build") return;
    const unit = this.selectedUnit();
    if (!unit) return;
    const spec = track === "efficiency" ? this.config.upgrades.plantEfficiency : track === "crew" ? this.config.upgrades.crewTraining : this.config.upgrades.improvedMunitions;
    const level = track === "efficiency" ? unit.efficiency : track === "crew" ? unit.crew : unit.munitions;
    if (level >= spec.maxLevels) return;
    if (track === "efficiency" && unit.kind !== "plant") return;
    if (track !== "efficiency" && unit.kind !== "gun") return;
    const cost = Math.floor(unit.spent * spec.costFractionOfSpent);
    if (unit.kind === "gun") {
      if (this.stock.steel < cost) return;
      this.stock.steel -= cost;
    } else {
      if (this.stock.gold < cost) return;
      this.stock.gold -= cost;
    }
    unit.spent += cost;
    if (track === "crew") unit.crew += 1;
    if (track === "munitions") unit.munitions += 1;
    if (track === "efficiency") unit.efficiency += 1;
    this.revision += 1;
  }

  repair(): void {
    if (this.phase !== "build" || this.selection.kind !== "base") return;
    if (this.baseHp >= this.config.baseHp) return;
    const cost = this.config.repairPerHp;
    if (this.stock.gold < cost.gold || this.stock.steel < cost.steel || this.stock.coal < cost.coal || this.stock.food < cost.food) {
      return;
    }
    this.stock.gold -= cost.gold;
    this.stock.steel -= cost.steel;
    this.stock.coal -= cost.coal;
    this.stock.food -= cost.food;
    this.baseHp += 1;
    this.revision += 1;
  }

  /** Gold to clear the selected scenery, or null if it can't be cleared (peaks stay). */
  clearCost(): number | null {
    const { selection } = this;
    if (selection.reason !== "scenery" || selection.sceneryKind === "peak") return null;
    return this.config.economyRules.clearSceneryGoldPerTile * selection.w * selection.h;
  }

  clearScenery(): void {
    const cost = this.clearCost();
    if (this.phase !== "build" || cost === null || this.stock.gold < cost) return;
    this.stock.gold -= cost;
    const { c, r } = this.selection;
    this.cleared.add(`${c},${r}`);
    this.selection = this.describe(c, r);
    this.revision += 1;
  }

  isCleared(item: PlacedScenery): boolean {
    return this.cleared.has(`${item.c},${item.r}`);
  }

  beginWave(): void {
    if (this.phase !== "build") return;
    this.phase = "wave";
    this.revision += 1;
  }

  /** Apply combat results, run production/upkeep, then return to build, win or lose. */
  finishWave(baseHp: number): void {
    this.baseHp = Math.max(0, baseHp);
    this.applyTurn();
    if (this.baseHp <= 0) {
      this.phase = "lost";
    } else if (!this.endless && this.wave >= this.config.waves.length) {
      this.phase = "won";
    } else {
      this.wave += 1;
      this.phase = "build";
    }
    this.revision += 1;
  }

  continueEndless(): void {
    if (this.phase !== "won") return;
    this.endless = true;
    this.wave += 1;
    this.phase = "build";
    this.revision += 1;
  }

  restart(): void {
    this.stock.gold = this.config.startingStock.gold;
    this.stock.steel = this.config.startingStock.steel;
    this.stock.coal = this.config.startingStock.coal;
    this.stock.food = this.config.startingStock.food;
    this.baseHp = this.config.baseHp;
    this.wave = 1;
    this.phase = "build";
    this.endless = false;
    this.dryGuns = new Set();
    this.lastYields = [];
    this.cleared = new Set();
    this.selection = { kind: "none", c: 0, r: 0, w: 0, h: 0 };
    this.occupants = this.map.showcase.map((unit) => ({
      c: unit.c,
      r: unit.r,
      kind: unit.kind,
      specId: unit.specId,
      spent: unit.kind === "gun" ? gunSpec(this.config, unit.specId).costSteel : buildingSpec(this.config, unit.specId).costGold,
      crew: 0,
      munitions: 0,
      efficiency: 0,
    }));
    this.revision += 1;
  }

  /** Spec turn order: farms, then other plants, then gun coal upkeep. */
  applyTurn(): void {
    const preview = productionPreview(this);
    this.stock.gold = Math.max(0, this.stock.gold + preview.net.gold);
    this.stock.steel = Math.max(0, this.stock.steel + preview.net.steel);
    this.stock.coal = Math.max(0, this.stock.coal + preview.net.coal);
    this.stock.food = Math.max(0, this.stock.food + preview.net.food);
    this.dryGuns = preview.dry;
    this.lastYields = preview.yields;
  }

  occupantAt(c: number, r: number): Occupant | undefined {
    return this.occupants.find((unit) => unit.c === c && unit.r === r);
  }

  selectedUnit(): Occupant | undefined {
    const { selection } = this;
    if (selection.kind !== "gun" && selection.kind !== "plant") return undefined;
    return this.occupantAt(selection.c, selection.r);
  }

  private describe(c: number, r: number): Selection {
    const unit = this.occupantAt(c, r);
    if (unit) return { kind: unit.kind, c: unit.c, r: unit.r, w: 1, h: 1 };
    const terrain = this.map.terrain[r][c];
    if (terrain === "base") return { kind: "base", c, r, w: 1, h: 1 };
    const scenery = this.map.scenery.find(
      (item) => !this.isCleared(item) && c >= item.c && c < item.c + item.w && r >= item.r && r < item.r + item.h,
    );
    if (scenery) {
      return { kind: "blocked", c: scenery.c, r: scenery.r, w: scenery.w, h: scenery.h, reason: "scenery", label: scenery.label, sceneryKind: scenery.kind };
    }
    if (terrain === "path") return { kind: "blocked", c, r, w: 1, h: 1, reason: "path", label: "Enemy Path" };
    if (terrain === "river") return { kind: "blocked", c, r, w: 1, h: 1, reason: "river", label: "River" };
    if (terrain === "bridge") return { kind: "blocked", c, r, w: 1, h: 1, reason: "bridge", label: "Stone Bridge" };
    return { kind: "grass", c, r, w: 1, h: 1 };
  }
}

function blank(c: number, r: number, kind: "gun" | "plant", specId: string, spent: number): Occupant {
  return { c, r, kind, specId, spent, crew: 0, munitions: 0, efficiency: 0 };
}

export function gunSpec(config: GameConfig, id: string): GunSpec {
  const spec = config.guns.find((gun) => gun.id === id);
  if (!spec) throw new Error(`Unknown gun "${id}"`);
  return spec;
}

export function buildingSpec(config: GameConfig, id: string): BuildingSpec {
  const spec = config.buildings.find((building) => building.id === id);
  if (!spec) throw new Error(`Unknown plant "${id}"`);
  return spec;
}

export function gunCombat(unit: Occupant, config: GameConfig): { damage: number; reload: number; range: number } {
  const spec = gunSpec(config, unit.specId);
  return {
    damage: spec.damage * config.upgrades.improvedMunitions.damageMultiplierPerLevel ** unit.munitions,
    reload: spec.reloadSeconds * config.upgrades.crewTraining.reloadMultiplierPerLevel ** unit.crew,
    range: spec.rangeTiles,
  };
}

export function plantOutput(unit: Occupant, config: GameConfig): { perTurn: number; upkeep: number } {
  const spec = buildingSpec(config, unit.specId);
  const track = config.upgrades.plantEfficiency;
  return {
    perTurn: spec.producesPerTurn * track.outputMultiplierPerLevel ** unit.efficiency,
    upkeep: spec.upkeepFood * track.upkeepMultiplierPerLevel ** unit.efficiency,
  };
}

export function productionPreview(board: Board): { net: Resources; dry: Set<string>; yields: PlantYield[] } {
  const { config, stock, occupants } = board;
  const net: Resources = { gold: 0, steel: 0, coal: 0, food: 0 };
  const dry = new Set<string>();
  const yields: PlantYield[] = [];
  let foodBank = stock.food;
  let coalBank = stock.coal;
  const farmFactor = coalBank <= 0 ? config.economyRules.farmOutputFactorWhenNoCoal : 1;
  const plants = occupants.filter((unit) => unit.kind === "plant");

  for (const farm of plants) {
    const spec = buildingSpec(config, farm.specId);
    if (spec.produces !== "FOOD") continue;
    const amount = plantOutput(farm, config).perTurn * farmFactor;
    net.food += amount;
    foodBank += amount;
    if (amount > 0) yields.push({ c: farm.c, r: farm.r, resource: "FOOD", amount });
  }
  for (const plant of plants) {
    const spec = buildingSpec(config, plant.specId);
    if (spec.produces === "FOOD") continue;
    const output = plantOutput(plant, config);
    if (foodBank < output.upkeep) continue;
    foodBank -= output.upkeep;
    net.food -= output.upkeep;
    if (spec.produces === "GOLD") net.gold += output.perTurn;
    if (spec.produces === "STEEL") net.steel += output.perTurn;
    if (spec.produces === "COAL") net.coal += output.perTurn;
    if (output.perTurn > 0) yields.push({ c: plant.c, r: plant.r, resource: spec.produces, amount: output.perTurn });
  }
  for (const gun of occupants) {
    if (gun.kind !== "gun") continue;
    const upkeep = gunSpec(config, gun.specId).upkeepCoal;
    const id = `${gun.c},${gun.r}`;
    if (coalBank < upkeep) {
      dry.add(id);
      continue;
    }
    coalBank -= upkeep;
    net.coal -= upkeep;
  }
  return { net, dry, yields };
}
