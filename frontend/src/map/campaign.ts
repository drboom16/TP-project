import type { MapDefinition } from "./types";

/**
 * MVP map — one countryside. Edit the waypoints, then reload.
 *
 * `path` and `river` are corners only. Each step must share a column or a row
 * with the next (no diagonals). The road starts at the top and ends on the cell
 * north of London. The river has to run through `bridge`; that cell is the only
 * place the two are allowed to meet.
 *
 * `pins` are the mountains and big trees you want in a fixed spot.
 * `scenerySeed` grows the rest of the trees and bushes. `clearings` keep that
 * growth off the supply column and the guns.
 *
 * A second map is another object of this shape, added to `MAPS` in `maps.ts`.
 */
export const campaignMap: MapDefinition = {
  id: "london-approaches",
  name: "London Approaches",
  cols: 32,
  rows: 18,
  tile: 40,
  path: [
    { c: 5, r: 0 },
    { c: 5, r: 2 },
    { c: 28, r: 2 },
    { c: 28, r: 5 },
    { c: 8, r: 5 },
    { c: 8, r: 8 },
    { c: 27, r: 8 },
    { c: 27, r: 14 },
    { c: 6, r: 14 },
    { c: 6, r: 15 },
  ],
  river: [
    { c: 0, r: 12 },
    { c: 4, r: 12 },
    { c: 4, r: 13 },
    { c: 8, r: 13 },
    { c: 8, r: 10 },
    { c: 14, r: 10 },
    { c: 14, r: 13 },
    { c: 20, r: 13 },
    { c: 20, r: 11 },
    { c: 31, r: 11 },
  ],
  bridge: { c: 27, r: 11 },
  base: { c: 6, r: 16 },
  scenerySeed: 1940,
  pins: [
    { kind: "peak", variant: "ridge", c: 30, r: 0 },
    { kind: "peak", variant: "alpine", c: 22, r: 15 },
    { kind: "crag", variant: "snow", c: 18, r: 10 },
    { kind: "crag", variant: "saddle", c: 4, r: 9 },
    { kind: "crag", variant: "tor", c: 11, r: 16 },
    { kind: "crag", variant: "moss", c: 25, r: 9 },
    { kind: "crag", variant: "snow", c: 0, r: 9 },
    { kind: "tree", variant: "oak", c: 0, r: 16, scale: 2 },
    { kind: "tree", variant: "pine", c: 28, r: 16, scale: 2 },
  ],
  clearings: [
    { c: 0, r: 1, w: 5, h: 8 },
    { c: 6, r: 3, w: 8, h: 3 },
    { c: 18, r: 6, w: 5, h: 3 },
    { c: 4, r: 15, w: 5, h: 3 },
  ],
  showcase: [
    { kind: "gun", specId: "standard", c: 7, r: 4 },
    { kind: "gun", specId: "light", c: 12, r: 4 },
    { kind: "gun", specId: "heavy", c: 20, r: 7 },
    { kind: "plant", specId: "farm", c: 2, r: 2 },
    { kind: "plant", specId: "coal_mine", c: 2, r: 4 },
    { kind: "plant", specId: "steel_mill", c: 2, r: 6 },
    { kind: "plant", specId: "gold_refinery", c: 2, r: 8 },
  ],
  bombers: [
    { specId: "light", c: 9, r: 2 },
    { specId: "standard", c: 16, r: 5 },
    { specId: "heavy", c: 22, r: 8 },
  ],
};
