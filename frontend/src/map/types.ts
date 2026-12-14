export interface Cell {
  c: number;
  r: number;
}

export interface Rect {
  c: number;
  r: number;
  w: number;
  h: number;
}

export type Terrain = "grass" | "path" | "river" | "bridge" | "base";

export type SceneryKind = "tree" | "bush" | "crag" | "peak";

/** A hand-placed landmark. Peaks always occupy 2×2. `scale: 2` is a 2×2 tree or bush. */
export interface SceneryPin {
  kind: SceneryKind;
  variant: string;
  c: number;
  r: number;
  scale?: 1 | 2;
}

export interface Placement {
  kind: "gun" | "plant";
  specId: string;
  c: number;
  r: number;
}

/**
 * One battlefield. Paths and the river are corner waypoints, not every cell —
 * `compileMap` fills the straight runs between them. Both runs must be orthogonal.
 * The bridge cell has to sit on both runs; it is the only place they may touch.
 */
export interface MapDefinition {
  id: string;
  name: string;
  cols: number;
  rows: number;
  tile: number;
  path: Cell[];
  river: Cell[];
  bridge: Cell;
  base: Cell;
  scenerySeed: number;
  pins: SceneryPin[];
  /** Rectangles the random trees and bushes stay out of. Still buildable grass. */
  clearings: Rect[];
  showcase: Placement[];
  bombers: { specId: string; c: number; r: number }[];
}

export interface PlacedScenery {
  kind: SceneryKind;
  variant: string;
  label: string;
  c: number;
  r: number;
  w: number;
  h: number;
  /** 1 = texture already covers the footprint. 2 = a 1×1 texture drawn at 2×. */
  drawScale: number;
}

export interface CompiledMap {
  def: MapDefinition;
  cols: number;
  rows: number;
  tile: number;
  terrain: Terrain[][];
  /** Walk order, including the bridge. Bombers follow this. */
  path: Cell[];
  river: Cell[];
  bridge: Cell;
  base: Cell;
  scenery: PlacedScenery[];
  showcase: Placement[];
  bombers: { specId: string; c: number; r: number; pathIndex: number }[];
}
