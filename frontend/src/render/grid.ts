/** Trim a shared indent off a pixel grid and reject uneven rows. */
export function rows(raw: string): string[] {
  const lines = raw.replace(/^\n/, "").replace(/\n\s*$/, "").split("\n");
  const indent = lines.reduce((min, line) => {
    if (!line.trim()) return min;
    return Math.min(min, line.match(/^ */)![0].length);
  }, 99);
  const out = lines.map((line) => line.slice(indent).replace(/\s+$/, ""));
  const width = out[0]?.length ?? 0;
  out.forEach((line, index) => {
    if (line.length !== width) {
      throw new Error(`Sprite row ${index} is ${line.length} wide, expected ${width}`);
    }
  });
  return out;
}

export function canvasFromGrid(grid: string[], scale: number, colors: Record<string, string>): HTMLCanvasElement {
  const canvas = document.createElement("canvas");
  const height = grid.length;
  const width = grid[0].length;
  canvas.width = width * scale;
  canvas.height = height * scale;
  const pen = canvas.getContext("2d");
  if (!pen) throw new Error("Could not draw a sprite");
  pen.imageSmoothingEnabled = false;
  for (let y = 0; y < height; y++) {
    for (let x = 0; x < width; x++) {
      const color = colors[grid[y][x]];
      if (!color) continue;
      pen.fillStyle = color;
      pen.fillRect(x * scale, y * scale, scale, scale);
    }
  }
  return canvas;
}
