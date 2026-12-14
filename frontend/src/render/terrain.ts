import { cellHash } from "../map/hash";
import type { CompiledMap, Terrain } from "../map/types";

const PX = 4;
const GRASS = ["#2B683B", "#317342", "#265D34", "#377E49"];
const FLOWER = ["#FACC15", "#F472B6", "#FFFFFF"];

function block(
  ctx: CanvasRenderingContext2D,
  ox: number,
  oy: number,
  x: number,
  y: number,
  color: string,
): void {
  ctx.fillStyle = color;
  ctx.fillRect(ox + x * PX, oy + y * PX, PX, PX);
}

function terrainAt(map: CompiledMap, c: number, r: number): Terrain | undefined {
  return map.terrain[r]?.[c];
}

function road(t: Terrain | undefined): boolean {
  return t === "path" || t === "bridge" || t === "base";
}

function water(t: Terrain | undefined): boolean {
  return t === "river" || t === "bridge";
}

export function paintGrass(ctx: CanvasRenderingContext2D, c: number, r: number, ox: number, oy: number): void {
  const tone = cellHash(c, r) % 4;
  for (let y = 0; y < 10; y++) {
    for (let x = 0; x < 10; x++) {
      const speck = cellHash(c, r, 20 + x + y * 13) % 5 === 0;
      block(ctx, ox, oy, x, y, GRASS[speck ? (tone + 1) % 4 : tone]);
    }
  }
  const variant = cellHash(c, r, 3) % 4;
  const fx = 2 + (cellHash(c, r, 4) % 6);
  const fy = 2 + (cellHash(c, r, 5) % 6);
  if (variant === 0) block(ctx, ox, oy, fx, fy, "#1F4D2C");
  if (variant === 1) block(ctx, ox, oy, fx, fy, "#245332");
  if (variant === 2) {
    block(ctx, ox, oy, fx, fy, "#4ADE80");
    block(ctx, ox, oy, fx + 1, fy, "#166534");
  }
  if (variant === 3) block(ctx, ox, oy, fx, fy, "#86EFAC");
  if (cellHash(c, r, 8) % 17 === 0) {
    block(ctx, ox, oy, fx, Math.min(9, fy + 1), FLOWER[cellHash(c, r, 9) % 3]);
  }
}

function paintRoad(ctx: CanvasRenderingContext2D, c: number, r: number, ox: number, oy: number, open: boolean[]): void {
  const [n, e, s, w] = open;
  for (let y = 0; y < 10; y++) {
    for (let x = 0; x < 10; x++) {
      const insetN = n ? 0 : 1;
      const insetS = s ? 9 : 8;
      const insetW = w ? 0 : 1;
      const insetE = e ? 9 : 8;
      const bed = x >= insetW && x <= insetE && y >= insetN && y <= insetS;
      if (!bed) {
        block(ctx, ox, oy, x, y, "#4A3B2C");
        continue;
      }
      const grit = cellHash(c, r, x + y * 10) % 7;
      const color = grit === 0 ? "#9A8468" : grit === 1 ? "#3F3226" : grit % 2 === 0 ? "#826A52" : "#6B5642";
      block(ctx, ox, oy, x, y, color);
    }
  }
}

function downstream(open: boolean[]): { dx: number; dy: number } {
  const [n, e, s, w] = open;
  if (e) return { dx: 1, dy: 0 };
  if (s) return { dx: 0, dy: 1 };
  if (w) return { dx: -1, dy: 0 };
  if (n) return { dx: 0, dy: -1 };
  return { dx: 1, dy: 0 };
}

export function paintRiver(
  ctx: CanvasRenderingContext2D,
  c: number,
  r: number,
  ox: number,
  oy: number,
  open: boolean[],
  phase: number,
): void {
  const [n, e, s, w] = open;
  const flow = downstream(open);
  const waterTone = ["#163D61", "#1E568A", "#1E568A", "#2A73B3"];
  for (let y = 0; y < 10; y++) {
    for (let x = 0; x < 10; x++) {
      const bank = (y === 0 && !n) || (y === 9 && !s) || (x === 0 && !w) || (x === 9 && !e);
      if (bank) {
        block(ctx, ox, oy, x, y, "#1E4A3B");
        continue;
      }
      const along = flow.dx !== 0 ? x : y;
      const across = flow.dx !== 0 ? y : x;
      const glint = across >= 4 && across <= 5 && (along - phase * 2 + 20) % 10 === 0;
      const tone = waterTone[cellHash(c, r, x + y * 3) % waterTone.length];
      block(ctx, ox, oy, x, y, glint ? "#BAE6FD" : tone);
    }
  }
  if (cellHash(c, r, 11) % 13 === 0) {
    const lx = 3 + (cellHash(c, r, 12) % 3);
    const ly = 4 + (cellHash(c, r, 13) % 2);
    block(ctx, ox, oy, lx, ly, "#166534");
    block(ctx, ox, oy, Math.min(8, lx + 1), ly, "#4ADE80");
  }
}

function paintBridge(ctx: CanvasRenderingContext2D, ox: number, oy: number, vertical: boolean): void {
  for (let y = 0; y < 10; y++) {
    for (let x = 0; x < 10; x++) {
      const across = vertical ? x : y;
      const along = vertical ? y : x;
      let color = "#6B5642";
      if (across === 0 || across === 9) color = "#1A4E7A";
      else if (across === 1 || across === 8) color = "#475569";
      else color = along % 3 === 0 ? "#9A8468" : along % 2 === 0 ? "#826A52" : "#6B5642";
      block(ctx, ox, oy, x, y, color);
    }
  }
}

function openings(map: CompiledMap, c: number, r: number, pass: (t: Terrain | undefined) => boolean): boolean[] {
  return [
    pass(terrainAt(map, c, r - 1)),
    pass(terrainAt(map, c + 1, r)),
    pass(terrainAt(map, c, r + 1)),
    pass(terrainAt(map, c - 1, r)),
  ];
}

export function paintMap(ctx: CanvasRenderingContext2D, map: CompiledMap, phase: number): void {
  ctx.imageSmoothingEnabled = false;
  for (let r = 0; r < map.rows; r++) {
    for (let c = 0; c < map.cols; c++) paintCell(ctx, map, c, r, phase);
  }
}

export function paintRiverCells(ctx: CanvasRenderingContext2D, map: CompiledMap, phase: number): void {
  for (let r = 0; r < map.rows; r++) {
    for (let c = 0; c < map.cols; c++) {
      if (map.terrain[r][c] === "river") paintCell(ctx, map, c, r, phase);
    }
  }
}

function paintCell(ctx: CanvasRenderingContext2D, map: CompiledMap, c: number, r: number, phase: number): void {
  const ox = c * map.tile;
  const oy = r * map.tile;
  const kind = map.terrain[r][c];
  if (kind !== "river") paintGrass(ctx, c, r, ox, oy);
  if (kind === "path") paintRoad(ctx, c, r, ox, oy, openings(map, c, r, road));
  if (kind === "river") {
    paintGrass(ctx, c, r, ox, oy);
    paintRiver(ctx, c, r, ox, oy, openings(map, c, r, water), phase);
  }
  if (kind === "bridge") {
    const open = openings(map, c, r, road);
    const vertical = (open[0] || open[2]) && !(open[1] && open[3]);
    paintBridge(ctx, ox, oy, vertical);
  }
}
