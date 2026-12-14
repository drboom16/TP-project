import type { GameConfig, Wave } from "../config/types";

// Thin typed wrapper over the backend REST API.
// DONE — fetchConfig and fetchWave are complete worked examples. Add more calls here as the
// backend grows (e.g. starting a game session, posting a score).

const BASE = "/api";

async function getJson<T>(path: string): Promise<T> {
  const res = await fetch(`${BASE}${path}`);
  if (!res.ok) {
    throw new Error(`GET ${path} failed: ${res.status} ${res.statusText}`);
  }
  return (await res.json()) as T;
}

/** Fetch the single source-of-truth game config. */
export function fetchConfig(): Promise<GameConfig> {
  return getJson<GameConfig>("/config");
}

/** Fetch the composition of a given wave (scripted 1–10, generated 11+). */
export function fetchWave(waveNumber: number): Promise<Wave> {
  return getJson<Wave>(`/waves/${waveNumber}`);
}

// TODO(lead 1): add startGame(playerName) -> POST /api/sessions, and
// submitScore(...) -> POST /api/scores once Trainee 2 builds those endpoints.
