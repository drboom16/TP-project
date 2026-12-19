import type { BomberSpec, GameConfig } from "../config/types";
import type { Cell } from "../map/types";

export interface SimBomber {
  id: number;
  specId: string;
  hp: number;
  maxHp: number;
  bombDamage: number;
  speed: number;
  progress: number;
  spawned: boolean;
  bombed: boolean;
  destroyed: boolean;
}

export interface SimGun {
  c: number;
  r: number;
  damage: number;
  reload: number;
  range: number;
  cooldown: number;
  dry: boolean;
}

export interface WaveSimState {
  bombers: SimBomber[];
  guns: SimGun[];
  baseHp: number;
  elapsed: number;
  accumulated: number;
  nextSpawnAt: number;
  spawnIndex: number;
  finished: boolean;
  lost: boolean;
}

export interface WaveEvent {
  kind: "fire" | "kill" | "bomb" | "base-destroyed" | "wave-cleared";
  bomberId?: number;
  damage?: number;
  gunC?: number;
  gunR?: number;
}

const SPAWN_GAP = 0.7;
const SIM_STEP = 1 / 60;

export function createWaveSim(
  config: GameConfig,
  typeSequence: string[],
  guns: SimGun[],
  baseHp: number,
): WaveSimState {
  return {
    bombers: typeSequence.map((specId, id) => {
      const spec = bomberSpec(config, specId);
      return {
        id,
        specId,
        hp: spec.hp,
        maxHp: spec.hp,
        bombDamage: spec.bombDamage,
        speed: spec.speedTilesPerSecond,
        progress: 0,
        spawned: false,
        bombed: false,
        destroyed: false,
      };
    }),
    guns: guns.map((gun) => ({ ...gun, cooldown: 0 })),
    baseHp,
    elapsed: 0,
    accumulated: 0,
    nextSpawnAt: 0,
    spawnIndex: 0,
    finished: false,
    lost: false,
  };
}

/** Advance combat in fixed steps, retaining partial steps between frames. */
export function advanceWave(state: WaveSimState, path: Cell[], dt: number): WaveEvent[] {
  const events: WaveEvent[] = [];
  if (state.finished || dt <= 0) return events;
  state.accumulated += dt;
  while (state.accumulated + 1e-9 >= SIM_STEP && !state.finished) {
    state.accumulated = Math.max(0, state.accumulated - SIM_STEP);
    events.push(...tickWave(state, path, SIM_STEP));
  }
  if (state.finished) state.accumulated = 0;
  return events;
}

/** Advance the fight by `dt` seconds. Mutates the state and returns the events from this tick. */
export function tickWave(state: WaveSimState, path: Cell[], dt: number): WaveEvent[] {
  const events: WaveEvent[] = [];
  if (state.finished || dt <= 0) return events;

  state.elapsed += dt;
  spawnDue(state);
  moveAndBomb(state, path, dt, events);
  fireGuns(state, path, dt, events);

  if (state.baseHp <= 0) {
    state.baseHp = 0;
    state.lost = true;
    state.finished = true;
    events.push({ kind: "base-destroyed" });
    return events;
  }
  if (allResolved(state)) {
    state.finished = true;
    events.push({ kind: "wave-cleared" });
  }
  return events;
}

export function bomberCell(bomber: SimBomber, path: Cell[]): { x: number; y: number } {
  const last = Math.max(0, path.length - 1);
  const clamped = Math.max(0, Math.min(bomber.progress, last));
  if (path.length === 1) return { x: path[0].c, y: path[0].r };
  const i = Math.min(Math.floor(clamped), last - 1);
  const t = clamped - i;
  const a = path[i];
  const b = path[i + 1];
  return { x: a.c + (b.c - a.c) * t, y: a.r + (b.r - a.r) * t };
}

export function pickTarget(gun: SimGun, bombers: SimBomber[], path: Cell[]): SimBomber | undefined {
  let best: SimBomber | undefined;
  for (const bomber of bombers) {
    if (!bomber.spawned || bomber.destroyed || bomber.bombed) continue;
    const pos = bomberCell(bomber, path);
    if (Math.hypot(pos.x - gun.c, pos.y - gun.r) > gun.range) continue;
    if (!best || bomber.progress > best.progress) best = bomber;
  }
  return best;
}

function spawnDue(state: WaveSimState): void {
  while (state.spawnIndex < state.bombers.length && state.elapsed + 1e-9 >= state.nextSpawnAt) {
    state.bombers[state.spawnIndex].spawned = true;
    state.spawnIndex += 1;
    state.nextSpawnAt += SPAWN_GAP;
  }
}

function moveAndBomb(state: WaveSimState, path: Cell[], dt: number, events: WaveEvent[]): void {
  const end = Math.max(0, path.length - 1);
  for (const bomber of state.bombers) {
    if (!bomber.spawned || bomber.destroyed || bomber.bombed) continue;
    bomber.progress += bomber.speed * dt;
    if (bomber.progress >= end) {
      bomber.progress = end;
      bomber.bombed = true;
      state.baseHp -= bomber.bombDamage;
      events.push({ kind: "bomb", bomberId: bomber.id, damage: bomber.bombDamage });
    }
  }
}

function fireGuns(state: WaveSimState, path: Cell[], dt: number, events: WaveEvent[]): void {
  for (const gun of state.guns) {
    if (gun.dry) continue;
    gun.cooldown = Math.max(0, gun.cooldown - dt);
    while (gun.cooldown <= 1e-9) {
      const target = pickTarget(gun, state.bombers, path);
      if (!target) {
        gun.cooldown = 0;
        break;
      }
      target.hp = Math.max(0, target.hp - gun.damage);
      gun.cooldown += gun.reload;
      events.push({
        kind: "fire",
        bomberId: target.id,
        damage: gun.damage,
        gunC: gun.c,
        gunR: gun.r,
      });
      if (target.hp === 0) {
        target.destroyed = true;
        events.push({ kind: "kill", bomberId: target.id });
      }
    }
  }
}

function allResolved(state: WaveSimState): boolean {
  return (
    state.spawnIndex >= state.bombers.length &&
    state.bombers.every((bomber) => bomber.destroyed || bomber.bombed)
  );
}

function bomberSpec(config: GameConfig, specId: string): BomberSpec {
  const spec = config.bombers.find((item) => item.id === specId);
  if (!spec) throw new Error(`Unknown bomber "${specId}"`);
  return spec;
}
