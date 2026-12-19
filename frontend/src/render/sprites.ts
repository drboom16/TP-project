import Phaser from "phaser";
import { cellHash } from "../map/hash";
import { canvasFromGrid, rows } from "./grid";

/** Where moving parts sit inside a 40×40 tile. */
export const ANCHORS = {
  barrel: { x: 20, y: 24 },
  vane: { x: 20, y: 9 },
  cart: { y: 28 },
  fire: { x: 8, y: 12 },
  stack: { x: 8, y: 2 },
  steam: { x: 20, y: 16 },
};

const LEAF = { g: "#2F7D3A", G: "#58A84A", t: "#6B4423", T: "#C4B7A6", c: "#C46A3A", C: "#E28A4A" };
const ROCK = { w: "#F8FAFC", s: "#CBD5E1", r: "#9CA3AF", R: "#4B5563", d: "#374151", g: "#166534" };

/** Texture pixels from the top of each tree/bush that sway in the wind; the rest stays planted. */
export const CANOPY_HEIGHT: Record<string, number> = {
  "tree-oak": 20,
  "tree-birch": 20,
  "tree-beech": 20,
  "tree-pine": 28,
  "bush-hedge": 24,
  "bush-bramble": 24,
  "bush-wildflower": 24,
  "bush-fern": 28,
};

function add(scene: Phaser.Scene, key: string, canvas: HTMLCanvasElement): void {
  if (scene.textures.exists(key)) scene.textures.remove(key);
  const texture = scene.textures.addCanvas(key, canvas);
  if (!texture) throw new Error(`Could not store sprite ${key}`);
  texture.setFilter(Phaser.Textures.FilterMode.NEAREST);
}

const GLYPHS: Record<string, string[]> = {
  L: ["#...", "#...", "#...", "#...", "####"],
  O: [".##.", "#..#", "#..#", "#..#", ".##."],
  N: ["#..#", "##.#", "#.##", "#..#", "#..#"],
  D: ["###.", "#..#", "#..#", "#..#", "###."],
  H: ["#..#", "#..#", "####", "#..#", "#..#"],
  Q: [".##.", "#..#", "#..#", ".##.", "...#"],
};

/** Compact London bunker flying a Union Jack. */
function hqCanvas(): HTMLCanvasElement {
  const scale = 4;
  const cols = 16;
  const rows = 16;
  const canvas = document.createElement("canvas");
  canvas.width = cols * scale;
  canvas.height = rows * scale;
  const ctx = canvas.getContext("2d");
  if (!ctx) throw new Error("Could not draw London");
  ctx.imageSmoothingEnabled = false;
  const px = (x: number, y: number, color: string) => {
    ctx.fillStyle = color;
    ctx.fillRect(x * scale, y * scale, scale, scale);
  };
  const rect = (x: number, y: number, w: number, h: number, color: string) => {
    ctx.fillStyle = color;
    ctx.fillRect(x * scale, y * scale, w * scale, h * scale);
  };
  const stamp = (word: string, x: number, y: number, color: string) => {
    let cursor = x;
    for (const letter of word) {
      GLYPHS[letter].forEach((line, gy) => {
        [...line].forEach((bit, gx) => {
          if (bit === "#") px(cursor + gx, y + gy, color);
        });
      });
      cursor += 5;
    }
  };

  for (let y = 0; y < 6; y++) px(6, y, "#6B5428");
  const flag = ["WBBRBBW", "BWBRBWB", "RRRRRRR", "BWBRBWB", "WBBRBBW"];
  const flagColors: Record<string, string> = { R: "#C8102E", W: "#F8FAFC", B: "#012169" };
  flag.forEach((line, fy) => [...line].forEach((bit, fx) => px(7 + fx, fy, flagColors[bit])));

  rect(0, 6, cols, rows - 6, "#E6B34B");
  rect(1, 7, cols - 2, rows - 8, "#C4A574");
  rect(2, 8, cols - 4, rows - 10, "#8A704E");
  rect(3, 9, cols - 6, rows - 12, "#374151");
  rect(6, 6, 4, 2, "#6B5642");
  stamp("HQ", 3, 10, "#EDE6D6");

  return canvas;
}

function gridTexture(scene: Phaser.Scene, key: string, raw: string, scale: number, colors: Record<string, string>): void {
  add(scene, key, canvasFromGrid(rows(raw), scale, colors));
}

function peakCanvas(variant: "alpine" | "ridge"): HTMLCanvasElement {
  const n = 20;
  const scale = 4;
  const canvas = document.createElement("canvas");
  canvas.width = n * scale;
  canvas.height = n * scale;
  const ctx = canvas.getContext("2d");
  if (!ctx) throw new Error("Could not draw a mountain");
  ctx.imageSmoothingEnabled = false;
  const peakX = variant === "alpine" ? 8 : 14;
  for (let x = 0; x < n; x++) {
    const dx = (x - peakX) / (variant === "alpine" ? 7 : 10);
    let top = variant === "alpine" ? 4 + dx * dx * 15 : 5 + (x < peakX ? Math.abs(dx) * 8 : dx * dx * 16);
    if (variant === "ridge" && x < 5) top = 11;
    top = Math.max(2, Math.min(17, top));
    for (let y = 0; y < n; y++) {
      if (y + 0.4 < top) continue;
      const noise = cellHash(x, y, variant === "alpine" ? 3 : 4) % 5;
      const snowLine = top + 2 + (noise % 3) * 0.35;
      let color = x > peakX ? "#4B5563" : "#9CA3AF";
      if (y < snowLine) color = noise === 0 ? "#E2E8F0" : "#F8FAFC";
      else if (noise === 0) color = "#6B7280";
      if (variant === "ridge" && x === 11 && y > top + 2) color = "#374151";
      if (y > 15 && noise === 1 && Math.abs(x - peakX) > 3) color = "#166534";
      ctx.fillStyle = color;
      ctx.fillRect(x * scale, y * scale, scale, scale);
    }
  }
  return canvas;
}

export function registerTextures(scene: Phaser.Scene): void {
  gridTexture(scene, "tree-oak", `
    ...gggg...
    ..gGGGgg..
    .ggGGGggg.
    .ggGGGggg.
    ..ggGggg..
    ....tt....
    ....tt....
    ....tt....
    ...tttt...
    ..tttttt..
  `, 4, LEAF);

  gridTexture(scene, "tree-pine", `
    ....gg....
    ...ggGg...
    ..ggGGGg..
    ....tt....
    ...ggGg...
    ..ggGGGg..
    .ggGGGGGg.
    ....tt....
    ....tt....
    ...tttt...
  `, 4, LEAF);

  gridTexture(scene, "tree-birch", `
    ...gggg...
    ..gGGGgg..
    .ggGGGggg.
    ..ggGGgg..
    ...gggg...
    ....TT....
    ....TT....
    ....TT....
    ...TTTT...
    ..TTTTTT..
  `, 4, LEAF);

  gridTexture(scene, "tree-beech", `
    ...cccc...
    ..cCCCcc..
    .ccCCCCcc.
    .ccCCCCcc.
    ..cccccc..
    ....tt....
    ....tt....
    ....tt....
    ...tttt...
    ..tttttt..
  `, 4, LEAF);

  gridTexture(scene, "bush-hedge", `
    ..........
    ..........
    ..gggggg..
    .gGGGGGGg.
    .ggGGGGGg.
    ..gggggg..
    ...tttt...
    ..........
    ..........
    ..........
  `, 4, LEAF);

  gridTexture(scene, "bush-wildflower", `
    ..........
    ..........
    ..gGg.gG..
    .gYyGgYyG.
    .ggGGGGGg.
    ..gWgggW..
    ...gggg...
    ..........
    ..........
    ..........
  `, 4, { ...LEAF, Y: "#FACC15", W: "#F472B6" });

  gridTexture(scene, "bush-bramble", `
    ..........
    ..........
    ..gggggg..
    .gRgGRgGg.
    .ggGGGGRg.
    ..gRgggg..
    ...tttt...
    ..........
    ..........
    ..........
  `, 4, { ...LEAF, R: "#BE123C" });

  gridTexture(scene, "bush-fern", `
    ..........
    ..........
    ..g.gg.g..
    .gg.gg.gg.
    ..gggggg..
    .g.gggg.g.
    ...gggg...
    ....tt....
    ..........
    ..........
  `, 4, { g: "#3F7D4A", G: "#86EFAC", t: "#4B5563" });

  gridTexture(scene, "crag-snow", `
    ....ww....
    ...wwww...
    ..wrrrrw..
    ..rrRRrr..
    .rrRRRRrr.
    .rrRRRRrr.
    ..rRRRRr..
    ...rrrr...
    ....gg....
    ...gggg...
  `, 4, ROCK);

  gridTexture(scene, "crag-saddle", `
    ..rr..rr..
    .rrr..rrr.
    .rRRrrRRr.
    .rRRRRRRr.
    ..rRRRRr..
    ...rRRr...
    ...rrrr...
    ....gg....
    ...gggg...
    ..gggggg..
  `, 4, ROCK);

  gridTexture(scene, "crag-tor", `
    ...rrrr...
    ..rRRRRr..
    ..rRRRRr..
    .rrRRRRrr.
    .rrRRRRrr.
    .rrrRRrrr.
    ..rrrrrr..
    ...gggg...
    ..gggggg..
    ..gggggg..
  `, 4, ROCK);

  gridTexture(scene, "crag-moss", `
    ....rr....
    ...rrrr...
    ..rrGGrr..
    .rrGGGGRr.
    .rGGGGGRr.
    .rrGGGRrr.
    ..rrRRrr..
    ...gggg...
    ..gggggg..
    ..gggggg..
  `, 4, { ...ROCK, G: "#166534" });

  add(scene, "peak-alpine", peakCanvas("alpine"));
  add(scene, "peak-ridge", peakCanvas("ridge"));
  add(scene, "base", hqCanvas());

  gridTexture(scene, "gun-pit", `
    ..ssssss..
    .ssbbbbss.
    ssbccccbss
    sbccccccbs
    sbccccccbs
    sbccccccbs
    ssbccccbss
    .ssbbbbss.
    ..ssssss..
    ..........
  `, 4, { s: "#C4B49A", b: "#8A704E", c: "#9CA3AF" });

  gridTexture(scene, "barrel-light", `
    ..gg..
    ..gg..
    ..gg..
    .gggg.
    ..dd..
    .dddd.
  `, 2, { g: "#4B5563", d: "#1F2937" });

  gridTexture(scene, "barrel-standard", `
    ..gg..
    ..gg..
    ..gg..
    ..gg..
    ..gg..
    ..gg..
    .gggg.
    ..dd..
    .dddd.
    ..dd..
  `, 2, { g: "#374151", d: "#111827" });

  gridTexture(scene, "barrel-heavy", `
    ...gg...
    ..gggg..
    ..gggg..
    ..gggg..
    ..gggg..
    ..gddg..
    ..gddg..
    .ggddgg.
    .dddddd.
    ..dddd..
  `, 2, { g: "#1F2937", d: "#030712" });

  gridTexture(scene, "plot", `
    dddddddddd
    dDDDDDDDDd
    dDDDDDDDDd
    dDDDDDDDDd
    dDDDDDDDDd
    dDDDDDDDDd
    dDDDDDDDDd
    dDDDDDDDDd
    dDDDDDDDDd
    dddddddddd
  `, 4, { d: "#6B4423", D: "#8B5A2B" });

  // A windmill tower; its sails are a separate sprite rotated in the scene.
  gridTexture(scene, "plant-farm", `
    ....RR....
    ...RRRR...
    ...ccss...
    ...ccss...
    ..cccsss..
    ..ccddss..
    ..ccddss..
    .ccccssss.
    cccccsssss
    ..........
  `, 4, { R: "#7C2D12", c: "#E7DCC4", s: "#C4B7A6", d: "#451A03" });

  // Four pinwheel sails around a hub; rotated in the scene.
  gridTexture(scene, "vane", `
    ...wwb.....
    ...wwb.....
    ...wwb.....
    ...wwb.wwww
    .....b.wwww
    bbbbbhbbbbb
    wwww.b.....
    wwww.bww...
    .....bww...
    .....bww...
    .....bww...
  `, 2, { w: "#F8FAFC", b: "#78350F", h: "#1C1917" });

  gridTexture(scene, "plant-coal", `
    ....yy....
    ...t..t...
    ..t....t..
    .tttttttt.
    ....tt....
    ....tt....
    ..kkkkkk..
    .kkkkkkkk.
    kkkkkkkkkk
    .kkkkkkkk.
  `, 4, { y: "#FACC15", t: "#111827", k: "#292524" });

  gridTexture(scene, "cart", `
    cccccc
    crrrcc
    ssssss
  `, 2, { c: "#57534E", r: "#1C1917", s: "#292524" });

  gridTexture(scene, "plant-steel", `
    T......T..
    To....oT..
    TT....TT..
    .SSSSSS...
    .SxxxxSS..
    .SxxxxSS..
    SSSSSSSSSS
    .SSSSSSS..
    ..........
    ..........
  `, 4, { T: "#18181B", o: "#F97316", S: "#3F3F46", x: "#7C2D12" });

  gridTexture(scene, "fire-a", `
    .oy.
    oyyo
    oyyo
    .oo.
  `, 4, { o: "#F97316", y: "#FACC15" });

  gridTexture(scene, "fire-b", `
    .yo.
    yooo
    oyoy
    .yy.
  `, 4, { o: "#EA580C", y: "#FEF3C7" });

  gridTexture(scene, "plant-gold", `
    ..bbbbbb..
    .bYYYYYYb.
    .bYYYYYYb.
    bYYYYYYYYb
    .bYYYYYYb.
    ..bbbbbb..
    .ssssssss.
    ssssssssss
    .ssssssss.
    ..........
  `, 4, { b: "#A16207", Y: "#FDE047", s: "#78350F" });

  gridTexture(scene, "glint", `
    .w.
    www
    .w.
  `, 2, { w: "#FFFFFF" });

  gridTexture(scene, "ingot", `
    yYYy
    yyyy
  `, 2, { y: "#CA8A04", Y: "#FDE047" });

  gridTexture(scene, "bomber-light", `
    ....dd....
    ..dddddd..
    wwwwwwwwww
    ..ddrddd..
    ....dd....
    ....dd....
    ..........
    ..........
    ..........
    ..........
  `, 4, { d: "#E5E7EB", w: "#9CA3AF", r: "#B91C1C" });

  gridTexture(scene, "bomber-standard", `
    ....dd....
    ..dddddd..
    wwwwwwwwww
    .ddrddrdd.
    ..dddddd..
    ....dd....
    ....dd....
    ..........
    ..........
    ..........
  `, 4, { d: "#D1D5DB", w: "#6B7280", r: "#B91C1C" });

  gridTexture(scene, "bomber-heavy", `
    ...dddd...
    .dddddddd.
    wwwwwwwwww
    ddrddddrrd
    .dddddddd.
    ..dddddd..
    ....dd....
    ....dd....
    ..........
    ..........
  `, 4, { d: "#9CA3AF", w: "#4B5563", r: "#B91C1C" });

  gridTexture(scene, "puff", `
    oo
    oo
  `, 2, { o: "#FFFFFF" });

  gridTexture(scene, "lock-dot", `
    rr
    rr
  `, 2, { r: "#C94A42" });
}
