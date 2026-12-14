/** Stable 32-bit mix so grass speckles and scenery stay put between reloads. */
export function mix(n: number): number {
  let x = n | 0;
  x = Math.imul(x ^ (x >>> 16), 0x7feb352d);
  x = Math.imul(x ^ (x >>> 15), 0x846ca68b);
  return (x ^ (x >>> 16)) >>> 0;
}

export function cellHash(c: number, r: number, salt = 0): number {
  return mix(
    Math.imul(c + 1, 374761393) ^ Math.imul(r + 1, 668265263) ^ Math.imul(salt + 1, 1442695041),
  );
}
