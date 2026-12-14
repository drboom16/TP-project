import { campaignMap } from "./campaign";
import { compileMap } from "./compile";
import type { CompiledMap } from "./types";

/** Add another `compileMap(...)` here when a second battlefield is ready. */
export const MAPS: CompiledMap[] = [compileMap(campaignMap)];

export const activeMap: CompiledMap = MAPS[0];
