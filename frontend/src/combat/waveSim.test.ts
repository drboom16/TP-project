import { describe, expect, it } from "vitest";
import { fallbackConfig } from "../config/fallbackConfig";
import { createWaveSim, pickTarget, tickWave, type SimGun } from "./waveSim";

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
});
