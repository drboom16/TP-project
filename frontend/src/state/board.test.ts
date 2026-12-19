import { describe, expect, it } from "vitest";
import { fallbackConfig } from "../config/fallbackConfig";
import { activeMap } from "../map/maps";
import { Board, productionPreview } from "./board";

function board(): Board {
  return new Board(fallbackConfig, activeMap);
}

describe("Board", () => {
  it("sells a gun for half the steel spent", () => {
    const game = board();
    const gun = game.occupants.find((unit) => unit.kind === "gun" && unit.specId === "standard");
    if (!gun) throw new Error("expected showcase gun");
    const before = game.stock.steel;
    if (game.selection.c !== gun.c || game.selection.r !== gun.r) game.select(gun.c, gun.r);
    game.sell();
    expect(game.stock.steel).toBe(before + 375);
  });

  it("runs production and upkeep after a survived wave", () => {
    const game = board();
    const food = game.stock.food;
    game.finishWave(90);
    expect(game.baseHp).toBe(90);
    expect(game.wave).toBe(2);
    expect(game.phase).toBe("build");
    expect(game.stock.food).toBeGreaterThan(food);
    expect(game.lastYields).toEqual([
      { c: 2, r: 2, resource: "FOOD", amount: 1000 },
      { c: 2, r: 4, resource: "COAL", amount: 1000 },
      { c: 2, r: 6, resource: "STEEL", amount: 1000 },
      { c: 2, r: 8, resource: "GOLD", amount: 1000 },
    ]);
  });

  it("records only the plants that actually produced", () => {
    const game = board();
    game.stock.coal = 0;
    expect(productionPreview(game).yields[0]).toEqual({ c: 2, r: 2, resource: "FOOD", amount: 250 });

    game.occupants = game.occupants.filter((unit) => unit.specId !== "farm");
    game.stock.food = 0;
    expect(productionPreview(game).yields).toEqual([]);
  });

  it("loses when base HP reaches 0", () => {
    const game = board();
    game.finishWave(0);
    expect(game.phase).toBe("lost");
  });

  it("clears a rock for gold so the tile becomes buildable, and restart puts it back", () => {
    const game = board();
    const rock = activeMap.scenery.find((item) => item.kind === "crag" && item.w === 1)!;
    const peak = activeMap.scenery.find((item) => item.kind === "peak")!;
    game.select(peak.c, peak.r);
    expect(game.clearCost()).toBeNull();

    game.select(rock.c, rock.r);
    const gold = game.stock.gold;
    game.clearScenery();
    expect(game.stock.gold).toBe(gold - fallbackConfig.economyRules.clearSceneryGoldPerTile);
    expect(game.selection.kind).toBe("grass");

    game.restart();
    expect(game.selection.kind).toBe("none");
    const steel = game.stock.steel;
    game.place("gun", "standard");
    expect(game.stock.steel).toBe(steel);
    expect(game.occupantAt(rock.c, rock.r)).toBeFalsy();
    game.select(rock.c, rock.r);
    expect(game.selection.reason).toBe("scenery");
  });

  it("selling a dry gun drops it from the shortage list", () => {
    const game = board();
    const gun = game.occupants.find((unit) => unit.kind === "gun")!;
    game.dryGuns = new Set([`${gun.c},${gun.r}`]);
    if (game.selection.c !== gun.c || game.selection.r !== gun.r) game.select(gun.c, gun.r);
    game.sell();
    expect(game.dryGuns.size).toBe(0);
  });

  it("wins after surviving wave 10, then can continue endless", () => {
    const game = board();
    game.wave = 10;
    game.finishWave(40);
    expect(game.phase).toBe("won");
    game.continueEndless();
    expect(game.endless).toBe(true);
    expect(game.wave).toBe(11);
    expect(game.phase).toBe("build");
  });
});
