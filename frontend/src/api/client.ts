import type { GameConfig, Wave } from "../config/types";

const BASE = "/api";

export interface GameSession {
  id: number;
  playerName: string;
  currentWave: number;
  baseHp: number;
  gold: number;
  steel: number;
  coal: number;
  food: number;
  status: "IN_PROGRESS" | "WON" | "LOST";
}

async function send<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${BASE}${path}`, init);
  if (!res.ok) {
    throw new Error(`${init?.method ?? "GET"} ${path} failed: ${res.status} ${res.statusText}`);
  }
  if (res.status === 204) return undefined as T;
  return (await res.json()) as T;
}

export function fetchConfig(): Promise<GameConfig> {
  return send<GameConfig>("/config");
}

export function fetchWave(waveNumber: number): Promise<Wave> {
  return send<Wave>(`/waves/${waveNumber}`);
}

export function startGame(playerName: string): Promise<GameSession> {
  return send<GameSession>("/sessions", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ playerName }),
  });
}

export function advanceSession(
  id: number,
  payload: {
    currentWave: number;
    baseHp: number;
    gold: number;
    steel: number;
    coal: number;
    food: number;
  },
): Promise<GameSession> {
  return send<GameSession>(`/sessions/${id}/advance`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
}

export function recordScore(
  playerName: string,
  waveReached: number,
  finalStatus: "WON" | "LOST",
): Promise<unknown> {
  return send("/scores", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ playerName, waveReached, finalStatus }),
  });
}
