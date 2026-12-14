import { cellHash } from "./hash";
import { key, traceOrthogonal } from "./trace";
import type {
  Cell,
  CompiledMap,
  MapDefinition,
  PlacedScenery,
  SceneryKind,
  SceneryPin,
  Terrain,
} from "./types";

const LABELS: Record<string, string> = {
  oak: "Broadleaf Oak",
  pine: "Tall Pine",
  birch: "Pale Birch",
  beech: "Copper Beech",
  hedge: "Lush Hedge",
  wildflower: "Wildflower Bush",
  bramble: "Berry Bramble",
  fern: "Fern and Heather",
  snow: "Snowy Crag",
  saddle: "Rocky Hill",
  tor: "Granite Tor",
  moss: "Mossy Foothill",
  alpine: "Snow Peak",
  ridge: "Craggy Ridge",
};

const TREE_VARIANTS = ["oak", "pine", "birch", "beech"];
const BUSH_VARIANTS = ["hedge", "wildflower", "bramble", "fern"];
const CRAG_VARIANTS = ["snow", "saddle", "tor", "moss"];

function fail(msg: string): never {
  throw new Error(`Map: ${msg}`);
}

function inBounds(map: MapDefinition, c: number, r: number): boolean {
  return c >= 0 && r >= 0 && c < map.cols && r < map.rows;
}

function footprint(pin: SceneryPin): { w: number; h: number; drawScale: number } {
  if (pin.kind === "peak") return { w: 2, h: 2, drawScale: 1 };
  const scale = pin.scale ?? 1;
  return { w: scale, h: scale, drawScale: scale };
}

function mulberry32(seed: number): () => number {
  let a = seed >>> 0;
  return () => {
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function chebyshevToRect(c: number, r: number, pin: PlacedScenery): number {
  const dx = c < pin.c ? pin.c - c : c >= pin.c + pin.w ? c - (pin.c + pin.w - 1) : 0;
  const dy = r < pin.r ? pin.r - r : r >= pin.r + pin.h ? r - (pin.r + pin.h - 1) : 0;
  return Math.max(dx, dy);
}

export function compileMap(def: MapDefinition): CompiledMap {
  if (def.cols * def.tile !== 1280 || def.rows * def.tile !== 720) {
    fail(`${def.id} must be 1280×720 (32×18 tiles of 40px) for this shell`);
  }

  const path = traceOrthogonal(def.path);
  const riverRun = traceOrthogonal(def.river);
  const terrain: Terrain[][] = Array.from({ length: def.rows }, () =>
    Array.from({ length: def.cols }, () => "grass" as Terrain),
  );

  const stamp = (cells: Cell[], kind: Terrain) => {
    for (const cell of cells) {
      if (!inBounds(def, cell.c, cell.r)) fail(`${kind} leaves the map at ${cell.c},${cell.r}`);
      terrain[cell.r][cell.c] = kind;
    }
  };

  stamp(path, "path");
  if (terrain[def.bridge.r]?.[def.bridge.c] !== "path") {
    fail(`bridge ${def.bridge.c},${def.bridge.r} is not on the road`);
  }
  const riverTouchesBridge = riverRun.some((cell) => cell.c === def.bridge.c && cell.r === def.bridge.r);
  if (!riverTouchesBridge) fail(`bridge ${def.bridge.c},${def.bridge.r} is not on the river`);

  for (const cell of riverRun) {
    if (!inBounds(def, cell.c, cell.r)) fail(`river leaves the map at ${cell.c},${cell.r}`);
    if (cell.c === def.bridge.c && cell.r === def.bridge.r) continue;
    if (terrain[cell.r][cell.c] === "path") {
      fail(`road and river meet at ${cell.c},${cell.r} — only the bridge may do that`);
    }
    terrain[cell.r][cell.c] = "river";
  }
  terrain[def.bridge.r][def.bridge.c] = "bridge";

  if (!inBounds(def, def.base.c, def.base.r)) fail("base is off the map");
  if (terrain[def.base.r][def.base.c] !== "grass") {
    fail(`base ${def.base.c},${def.base.r} must sit on grass beside the end of the road`);
  }
  terrain[def.base.r][def.base.c] = "base";

  for (const unit of def.showcase) {
    if (terrain[unit.r]?.[unit.c] !== "grass") {
      fail(`showcase ${unit.specId} at ${unit.c},${unit.r} is not open grass`);
    }
  }

  const sceneryBlocked = new Set<string>();
  const blockFootprint = (c: number, r: number, w: number, h: number) => {
    for (let dy = 0; dy < h; dy++) {
      for (let dx = 0; dx < w; dx++) sceneryBlocked.add(key(c + dx, r + dy));
    }
  };

  for (let r = 0; r < def.rows; r++) {
    for (let c = 0; c < def.cols; c++) {
      if (terrain[r][c] !== "grass") sceneryBlocked.add(key(c, r));
    }
  }
  for (const unit of def.showcase) sceneryBlocked.add(key(unit.c, unit.r));
  for (const rect of def.clearings) {
    for (let dy = 0; dy < rect.h; dy++) {
      for (let dx = 0; dx < rect.w; dx++) sceneryBlocked.add(key(rect.c + dx, rect.r + dy));
    }
  }

  const scenery: PlacedScenery[] = [];
  const place = (pin: SceneryPin) => {
    const { w, h, drawScale } = footprint(pin);
    const label = LABELS[pin.variant];
    if (!label) fail(`unknown scenery "${pin.variant}"`);
    for (let dy = 0; dy < h; dy++) {
      for (let dx = 0; dx < w; dx++) {
        const c = pin.c + dx;
        const r = pin.r + dy;
        if (!inBounds(def, c, r)) fail(`pin ${pin.variant} at ${pin.c},${pin.r} leaves the map`);
        if (terrain[r][c] !== "grass") {
          fail(`pin ${pin.variant} at ${pin.c},${pin.r} overlaps ${terrain[r][c]}`);
        }
        if (scenery.some((item) => c >= item.c && c < item.c + item.w && r >= item.r && r < item.r + item.h)) {
          fail(`pin ${pin.variant} at ${pin.c},${pin.r} overlaps another landmark`);
        }
      }
    }
    scenery.push({
      kind: pin.kind,
      variant: pin.variant,
      label,
      c: pin.c,
      r: pin.r,
      w,
      h,
      drawScale,
    });
    blockFootprint(pin.c, pin.r, w, h);
  };

  for (const pin of def.pins) place(pin);

  const rng = mulberry32(def.scenerySeed);
  const peaks = scenery.filter((item) => item.kind === "peak");
  const crags = scenery.filter((item) => item.kind === "crag");

  let plantedCrags = 0;
  for (let n = 0; n < 80 && plantedCrags < 4; n++) {
    const c = Math.floor(rng() * def.cols);
    const r = Math.floor(rng() * def.rows);
    if (sceneryBlocked.has(key(c, r))) continue;
    if (crags.some((crag) => Math.max(Math.abs(crag.c - c), Math.abs(crag.r - r)) < 3)) continue;
    if (peaks.some((peak) => chebyshevToRect(c, r, peak) < 2)) continue;
    const variant = CRAG_VARIANTS[plantedCrags % CRAG_VARIANTS.length];
    place({ kind: "crag", variant, c, r });
    crags.push(scenery[scenery.length - 1]);
    plantedCrags += 1;
  }

  const scatter = (kind: SceneryKind, variants: string[], chance: number, cap: number) => {
    let placed = 0;
    for (let r = 0; r < def.rows; r++) {
      for (let c = 0; c < def.cols; c++) {
        if (placed >= cap) return;
        if (sceneryBlocked.has(key(c, r))) continue;
        if (rng() > chance) continue;
        const variant = variants[cellHash(c, r, kind === "tree" ? 1 : 2) % variants.length];
        place({ kind, variant, c, r });
        placed += 1;
      }
    }
  };

  scatter("tree", TREE_VARIANTS, 0.1, 34);
  scatter("bush", BUSH_VARIANTS, 0.07, 22);

  const pathIndex = new Map<string, number>();
  path.forEach((cell, index) => pathIndex.set(key(cell.c, cell.r), index));

  const bombers = def.bombers.map((bomber) => {
    const pathIndexAt = pathIndex.get(key(bomber.c, bomber.r));
    if (pathIndexAt === undefined) fail(`bomber at ${bomber.c},${bomber.r} is not on the road`);
    return { ...bomber, pathIndex: pathIndexAt };
  });

  return {
    def,
    cols: def.cols,
    rows: def.rows,
    tile: def.tile,
    terrain,
    path,
    river: riverRun.filter((cell) => !(cell.c === def.bridge.c && cell.r === def.bridge.r)),
    bridge: def.bridge,
    base: def.base,
    scenery,
    showcase: def.showcase,
    bombers,
  };
}

export function sceneryAt(map: CompiledMap, c: number, r: number): PlacedScenery | undefined {
  return map.scenery.find(
    (item) => c >= item.c && c < item.c + item.w && r >= item.r && r < item.r + item.h,
  );
}
