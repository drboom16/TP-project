import { describe, expect, it } from "vitest";
import { fallbackConfig } from "../config/fallbackConfig";
import { localWave, totalPowerFor } from "./waves";

describe("localWave", () => {
  it("returns scripted wave 1", () => {
    const wave = localWave(1, fallbackConfig);
    expect(wave.light).toBe(4);
    expect(wave.endless).toBe(false);
    expect(wave.typeSequence).toEqual(["light", "light", "light", "light"]);
  });

  it("grows endless power by 10 percent, rounded up", () => {
    expect(totalPowerFor(10, fallbackConfig)).toBe(37);
    expect(totalPowerFor(11, fallbackConfig)).toBe(41);
    expect(totalPowerFor(12, fallbackConfig)).toBe(46);
  });

  it("spends the full endless power budget", () => {
    const wave = localWave(11, fallbackConfig);
    expect(wave.endless).toBe(true);
    expect(wave.light * 1 + wave.standard * 2 + wave.heavy * 7).toBe(wave.totalPower);
    expect(wave.typeSequence).toHaveLength(wave.light + wave.standard + wave.heavy);
  });
});
