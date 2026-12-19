import { describe, expect, it } from "vitest";
import { fallbackConfig } from "../config/fallbackConfig";
import { advanceWave, createWaveSim, pickTarget, tickWave, type SimGun } from "./waveSim";

const path = [
  { c: 0, r: 0 },
  { c: 1, r: 0 },
  { c: 2, r: 0 },
  { c: 3, r: 0 },
];

function gun(partial: Partial<SimGun> = {}): SimGun {
  return { c: 1, r: 1, damage: 10, reload: 3, range: 4, cooldown: 0, dry: false, ...partial };
}

describe("waveSim", () => {
  it("produces the same combat and events at each playback speed", () => {
    function run(speed: number, frames = 300) {
      const state = createWaveSim(fallbackConfig, ["heavy", "light"], [gun({ damage: 1, reload: 0.5 })], 100);
      const events = [];
      for (let frame = 0; frame < frames / speed; frame++) {
        events.push(...advanceWave(state, path, (speed * 2) / 60));
      }
      expect(state.accumulated).toBeCloseTo(0);
      return { state: { ...state, accumulated: 0 }, events };
    }

    expect(run(1, 60).events.filter((event) => event.kind === "fire")).toHaveLength(4);
    expect(run(2, 60)).toEqual(run(1, 60));
    expect(run(5, 60)).toEqual(run(1, 60));
    expect(run(2)).toEqual(run(1));
    expect(run(5)).toEqual(run(1));
  });

  it("retains partial steps without advancing while paused", () => {
    const state = createWaveSim(fallbackConfig, ["light"], [gun()], 100);
    expect(advanceWave(state, path, 1 / 120)).toEqual([]);
    expect(advanceWave(state, path, 0)).toEqual([]);
    expect(state.elapsed).toBe(0);
    expect(advanceWave(state, path, 1 / 120).some((event) => event.kind === "fire")).toBe(true);
    expect(state.elapsed).toBe(1 / 60);
  });

  it("targets the bomber furthest along the path", () => {
    const state = createWaveSim(fallbackConfig, ["light", "light"], [gun()], 100);
    state.bombers[0].spawned = true;
    state.bombers[1].spawned = true;
    state.bombers[0].progress = 0.2;
    state.bombers[1].progress = 1.4;
    expect(pickTarget(state.guns[0], state.bombers, path)?.id).toBe(1);
  });

  it("a standard-strength gun can kill a light bomber", () => {
    const state = createWaveSim(fallbackConfig, ["light"], [gun({ damage: 20, reload: 0.5 })], 100);
    for (let i = 0; i < 20 && !state.finished; i++) tickWave(state, path, 0.2);
    expect(state.bombers[0].destroyed).toBe(true);
    expect(state.baseHp).toBe(100);
    expect(state.finished).toBe(true);
  });

  it("an unshot bomber bombs the base and leaves", () => {
    const state = createWaveSim(fallbackConfig, ["light"], [], 100);
    for (let i = 0; i < 40 && !state.finished; i++) tickWave(state, path, 0.2);
    expect(state.bombers[0].bombed).toBe(true);
    expect(state.baseHp).toBe(95);
    expect(state.lost).toBe(false);
  });

  it("emits a fire event aimed at the locked bomber", () => {
    const state = createWaveSim(fallbackConfig, ["light"], [gun({ damage: 1, reload: 0.5 })], 100);
    const events = tickWave(state, path, 0.05);
    const shot = events.find((event) => event.kind === "fire");
    expect(shot?.bomberId).toBe(0);
    expect(shot?.gunC).toBe(1);
    expect(shot?.gunR).toBe(1);
  });

  it("a dry gun sits out and does not fire", () => {
    const state = createWaveSim(fallbackConfig, ["light"], [gun({ dry: true, damage: 50 })], 100);
    for (let i = 0; i < 40 && !state.finished; i++) tickWave(state, path, 0.2);
    expect(state.bombers[0].destroyed).toBe(false);
    expect(state.baseHp).toBe(95);
  });

  it("a full wave ends the same at every game speed and frame rate", () => {
    const longPath = Array.from({ length: 40 }, (_, c) => ({ c, r: 0 }));
    const guns = () => [
      gun({ c: 6, damage: 1, reload: 0.5, range: 2 }),
      gun({ c: 14, damage: 10, reload: 3, range: 4 }),
      gun({ c: 26, damage: 30, reload: 5.1, range: 6 }),
    ];
    const run = (frameDt: number) => {
      const state = createWaveSim(fallbackConfig, ["light", "standard", "light", "standard", "heavy", "light"], guns(), 100);
      let shots = 0;
      while (!state.finished) {
        shots += advanceWave(state, longPath, frameDt).filter((event) => event.kind === "fire").length;
      }
      return { baseHp: state.baseHp, kills: state.bombers.filter((b) => b.destroyed).length, shots };
    };
    const normal = run((1 / 60) * 2);
    expect(run((1 / 60) * 2 * 2)).toEqual(normal);
    expect(run((1 / 60) * 2 * 5)).toEqual(normal);
    expect(run(0.37)).toEqual(normal);
  });
});
