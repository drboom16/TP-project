import type { Cell } from "./types";

export function key(c: number, r: number): string {
  return `${c},${r}`;
}

/** Fill the orthogonal cells between corner waypoints, including both ends. */
export function traceOrthogonal(points: Cell[]): Cell[] {
  if (points.length === 0) return [];
  const cells: Cell[] = [{ c: points[0].c, r: points[0].r }];
  for (let i = 0; i < points.length - 1; i++) {
    const a = points[i];
    const b = points[i + 1];
    if (a.c !== b.c && a.r !== b.r) {
      throw new Error(`Map segment ${a.c},${a.r} → ${b.c},${b.r} is diagonal`);
    }
    const dc = Math.sign(b.c - a.c);
    const dr = Math.sign(b.r - a.r);
    let c = a.c;
    let r = a.r;
    while (c !== b.c || r !== b.r) {
      c += dc;
      r += dr;
      cells.push({ c, r });
    }
  }
  return cells;
}
