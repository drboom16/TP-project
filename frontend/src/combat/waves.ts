import type { GameConfig, Wave } from "../config/types";

/** Scripted waves 1–10, or a deterministic endless wave when the API is down. */
export function localWave(waveNumber: number, config: GameConfig): Wave {
  if (waveNumber < 1) {
    throw new Error(`waveNumber must be >= 1, was ${waveNumber}`);
  }
  if (waveNumber <= config.waves.length) {
    const spec = config.waves[waveNumber - 1];
    return {
      waveNumber: spec.wave,
      light: spec.light,
      standard: spec.standard,
      heavy: spec.heavy,
      totalPower: spec.totalPower,
      endless: false,
      typeSequence: spawnOrder(spec.light, spec.standard, spec.heavy),
    };
  }

  const budget = totalPowerFor(waveNumber, config);
  const rng = mulberry32(waveNumber * 2654435761);
  let light = 0;
  let standard = 0;
  let heavy = 0;
  let remaining = budget;
  while (remaining > 0) {
    const affordable: string[] = [];
    if (7 <= remaining) affordable.push("heavy");
    if (2 <= remaining) affordable.push("standard");
    if (1 <= remaining) affordable.push("light");
    const pick = affordable[Math.floor(rng() * affordable.length)];
    if (pick === "heavy") {
      heavy += 1;
      remaining -= 7;
    } else if (pick === "standard") {
      standard += 1;
      remaining -= 2;
    } else {
      light += 1;
      remaining -= 1;
    }
  }
  return {
    waveNumber,
    light,
    standard,
    heavy,
    totalPower: budget,
    endless: true,
    typeSequence: spawnOrder(light, standard, heavy),
  };
}

export function totalPowerFor(waveNumber: number, config: GameConfig): number {
  if (waveNumber <= config.waves.length) {
    return config.waves[waveNumber - 1].totalPower;
  }
  let power = config.waves[config.waves.length - 1].totalPower;
  const growth = config.endlessScaling.powerGrowthPerWave;
  for (let wave = config.waves.length + 1; wave <= waveNumber; wave++) {
    power = Math.ceil(power * (1 + growth));
  }
  return power;
}

function spawnOrder(light: number, standard: number, heavy: number): string[] {
  return [
    ...Array.from({ length: heavy }, () => "heavy"),
    ...Array.from({ length: standard }, () => "standard"),
    ...Array.from({ length: light }, () => "light"),
  ];
}

function mulberry32(seed: number): () => number {
  let t = seed >>> 0;
  return () => {
    t += 0x6d2b79f5;
    let r = Math.imul(t ^ (t >>> 15), 1 | t);
    r ^= r + Math.imul(r ^ (r >>> 7), 61 | r);
    return ((r ^ (r >>> 14)) >>> 0) / 4294967296;
  };
}
