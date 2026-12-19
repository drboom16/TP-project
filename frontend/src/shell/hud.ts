import type { BuildingSpec, GunSpec, Resources, WaveSpec } from "../config/types";
import {
  type Board,
  type Occupant,
  type UpgradeTrack,
  buildingSpec,
  gunCombat,
  gunSpec,
  plantOutput,
  productionPreview,
} from "../state/board";

export interface HudControls {
  board: Board;
  paused: () => boolean;
  speed: () => 1 | 2 | 5;
  auto: () => boolean;
  /** Seconds until the next wave auto-starts, or null when no countdown is running. */
  autoCountdown: () => number | null;
  onPause: () => void;
  onSpeed: () => void;
  onAuto: () => void;
  onStartWave: () => void;
  onBuildAction: () => void;
  /** Gun id whose card is hovered or focused, so the map can preview its range; null when none. */
  onPreviewGun: (gunId: string | null) => void;
  onChange: () => void;
}

export function mountHud(controls: HudControls): { refresh: () => void } {
  const bar = document.querySelector<HTMLElement>("#command-bar");
  const panel = document.querySelector<HTMLElement>("#command-panel");
  if (!bar || !panel) throw new Error("Command shell is missing from the page");

  const refresh = () => {
    bar.innerHTML = renderBar(controls);
    panel.innerHTML = renderPanel(controls.board);
  };

  const onClick = (event: Event) => {
    const button = (event.target as HTMLElement).closest("button");
    if (!button || button.hasAttribute("disabled")) return;
    const action = button.dataset.action;
    const board = controls.board;
    if (action === "pause") controls.onPause();
    else if (action === "speed") controls.onSpeed();
    else if (action === "auto") controls.onAuto();
    else if (action === "start") controls.onStartWave();
    else if (action === "place" && (button.dataset.kind === "gun" || button.dataset.kind === "plant")) {
      board.place(button.dataset.kind, button.dataset.id ?? "");
    } else if (action === "sell") board.sell();
    else if (action === "upgrade" && isTrack(button.dataset.track)) board.upgrade(button.dataset.track);
    else if (action === "repair") board.repair();
    else if (action === "clear") board.clearScenery();
    if (action === "place" || action === "sell" || action === "upgrade" || action === "repair" || action === "clear") controls.onBuildAction();
    controls.onChange();
  };

  bar.addEventListener("click", onClick);
  panel.addEventListener("click", onClick);
  const previewFrom = (event: Event) => {
    const card = (event.target as HTMLElement).closest<HTMLElement>("[data-action=place][data-kind=gun]");
    controls.onPreviewGun(card?.dataset.id ?? null);
  };
  panel.addEventListener("pointerover", previewFrom);
  panel.addEventListener("focusin", previewFrom);
  panel.addEventListener("pointerleave", () => controls.onPreviewGun(null));
  panel.addEventListener("focusout", () => controls.onPreviewGun(null));
  refresh();
  return { refresh };
}

function isTrack(value: string | undefined): value is UpgradeTrack {
  return value === "crew" || value === "munitions" || value === "efficiency";
}

function renderBar(controls: HudControls): string {
  const { board } = controls;
  const paused = controls.paused();
  const badge = paused
    ? "PAUSED"
    : board.phase === "wave"
      ? "WAVE ACTIVE"
      : board.phase === "won"
        ? "WAVE 10 CLEARED"
        : board.phase === "lost"
          ? "LONDON FALLEN"
          : "BUILD PHASE";
  const badgeClass = paused || board.phase !== "build" ? "badge-live" : "badge-build";
  const waveLabel = board.wave <= 10 ? `${board.wave}/10` : `${board.wave} (ENDLESS)`;
  const stock = board.stock;
  const tips = resourceTips(board);
  const auto = controls.auto();
  const countdown = controls.autoCountdown();
  const startLabel =
    board.phase === "wave"
      ? "Wave active"
      : countdown !== null
        ? `Wave ${board.wave} in ${countdown}…`
        : `Start Wave ${board.wave}`;
  return `
    <div class="bar-left">
      <h1>BLITZ DEFENCE</h1>
      <span class="badge ${badgeClass}">${badge}</span>
      ${pill("gold", "GOLD", stock.gold, tips.gold)}
      ${pill("steel", "STEEL", stock.steel, tips.steel)}
      ${pill("coal", "COAL", stock.coal, tips.coal)}
      ${pill("food", "FOOD", stock.food, tips.food)}
    </div>
    <div class="bar-right">
      <span class="stat"><span>WAVE</span> ${waveLabel}</span>
      <span class="stat"><span>BASE</span> ${fmt(board.baseHp)}</span>
      <button type="button" data-action="pause" ${board.phase !== "wave" ? "disabled" : ""}>${paused ? "Resume" : "Pause"}</button>
      <button type="button" data-action="speed">${controls.speed()}×</button>
      <button type="button" data-action="auto" class="${auto ? "toggle-on" : ""}" aria-pressed="${auto}" title="Start the next wave automatically">
        Auto ${auto ? "On" : "Off"}
      </button>
      <button type="button" class="cta" data-action="start" ${board.phase !== "build" ? "disabled" : ""}>
        ${startLabel}
      </button>
    </div>
  `;
}

function renderPanel(board: Board): string {
  const { config } = board;
  const preview = productionPreview(board);
  const wave = config.waves.find((item) => item.wave === board.wave);
  const head = header(board, preview.dry);
  const short = board.occupants.filter(
    (unit) => unit.kind === "gun" && (board.dryGuns.has(`${unit.c},${unit.r}`) || preview.dry.has(`${unit.c},${unit.r}`)),
  ).length;
  const coalWarning = short
    ? `<span class="tag tag-warn" title="Guns that can't pay coal upkeep sit out the next wave">⚠ ${short} gun${short === 1 ? "" : "s"} short of coal: build coal mines</span>`
    : "";
  return `
    <div class="panel-head">
      <div class="panel-title">
        <h2>${esc(head.title)}</h2>
        <span class="tag">${esc(head.status)}</span>
        ${coalWarning}
      </div>
      <div class="panel-meta">
        <div>${wave ? esc(formatWave(wave)) : ""}</div>
        <div>${esc(formatNet(preview.net))}</div>
      </div>
    </div>
    <div class="panel-body">${body(board, preview.dry)}</div>
  `;
}

function header(board: Board, dry: Set<string>): { title: string; status: string } {
  const { selection, config } = board;
  const cell = `Cell (${selection.c}, ${selection.r})`;
  if (selection.kind === "gun") {
    const unit = board.selectedUnit();
    const name = unit ? gunTitle(gunSpec(config, unit.specId)) : "Gun";
    const status = unit && dry.has(`${unit.c},${unit.r}`) ? "NO COAL" : "ACTIVE";
    return { title: `${name} · ${cell}`, status };
  }
  if (selection.kind === "plant") {
    const unit = board.selectedUnit();
    const name = unit ? buildingSpec(config, unit.specId).name : "Plant";
    return { title: `${name} · ${cell}`, status: "ACTIVE" };
  }
  if (selection.kind === "base") return { title: `London HQ · ${cell}`, status: "BASE" };
  if (selection.kind === "none") return { title: "Nothing selected", status: "MAP" };
  if (selection.kind === "grass") return { title: `Open Field · ${cell}`, status: "CAPACITY: 1 BUILDING" };
  const labels = { path: "ENEMY PATH", river: "RIVER", bridge: "STONE BRIDGE", scenery: "SCENERY" };
  return { title: `${selection.label ?? "Blocked"} · ${cell}`, status: labels[selection.reason ?? "scenery"] };
}

function body(board: Board, dry: Set<string>): string {
  const { selection } = board;
  if (selection.kind === "grass") return buildGrid(board);
  if (selection.kind === "gun") return gunDetail(board, dry);
  if (selection.kind === "plant") return plantDetail(board);
  if (selection.kind === "base") return baseDetail(board);
  if (selection.kind === "none") return `<p class="banner">Click a cell to inspect it. Click it again to clear.</p>`;
  const copy = {
    path: "Bombers follow this road. Build on open grass beside it.",
    river: "Open water. Nothing can be built on the river.",
    bridge: "The stone bridge carries the road across the river.",
    scenery: `${selection.label ?? "This ground"} is in the way. Nothing can be built here.`,
  };
  const clearCost = board.clearCost();
  if (clearCost !== null) return clearDetail(board, clearCost);
  return `<p class="banner">${esc(copy[selection.reason ?? "scenery"])}</p>`;
}

function clearDetail(board: Board, cost: number): string {
  const { selection } = board;
  const tiles = selection.w * selection.h;
  const locked = board.phase !== "build" || board.stock.gold < cost;
  const note = board.phase !== "build" ? "Build phase only" : board.stock.gold < cost ? `Need ${fmt(cost - board.stock.gold)} more gold` : "";
  return `
    <div class="detail-2">
      <article class="card static">
        <span class="card-title">${esc(selection.label ?? "Scenery")}</span>
        <span class="card-sub">In the way. Clear it to free ${tiles} tile${tiles === 1 ? "" : "s"} of open grass for building.</span>
      </article>
      <button type="button" class="card" data-action="clear" ${locked ? "disabled" : ""}>
        <span class="card-title">Clear ground</span>
        <span class="card-cost">${fmt(cost)} Gold</span>
        ${note ? `<span class="card-note">${esc(note)}</span>` : ""}
      </button>
    </div>
  `;
}

function buildGrid(board: Board): string {
  const guns = board.config.guns.map((spec) => placeCard(board, "gun", spec.id, gunTitle(spec), gunBlurb(spec), spec.costSteel, "Steel", board.stock.steel)).join("");
  const plants = board.config.buildings.map((spec) => placeCard(board, "plant", spec.id, spec.name, plantBlurb(spec), spec.costGold, "Gold", board.stock.gold)).join("");
  return `<div class="build-grid"><div class="build-guns">${guns}</div><div class="build-plants">${plants}</div></div>`;
}

function placeCard(
  board: Board,
  kind: "gun" | "plant",
  id: string,
  title: string,
  blurb: string,
  cost: number,
  resource: string,
  held: number,
): string {
  const locked = board.phase !== "build" || held < cost;
  const note = board.phase === "wave" ? "Build phase only" : held < cost ? `Need ${fmt(cost - held)} more ${resource.toLowerCase()}` : "";
  return `
    <button type="button" class="card" data-action="place" data-kind="${kind}" data-id="${esc(id)}" ${locked ? "disabled" : ""}>
      <span class="card-title">${esc(title)}</span>
      <span class="card-sub">${esc(blurb)}</span>
      <span class="card-cost">${fmt(cost)} ${resource}</span>
      ${note ? `<span class="card-note">${esc(note)}</span>` : ""}
    </button>
  `;
}

function gunDetail(board: Board, dry: Set<string>): string {
  const unit = board.selectedUnit();
  if (!unit) return "";
  const spec = gunSpec(board.config, unit.specId);
  const combat = gunCombat(unit, board.config);
  const coalNote = dry.has(`${unit.c},${unit.r}`) ? "This gun cannot pay its coal upkeep." : `${fmt(spec.upkeepCoal)} coal / turn`;
  const stats = `
    <article class="card static">
      <span class="card-title">${esc(gunTitle(spec))}</span>
      <span class="card-sub">${esc(spec.gun)} · ${combat.range}-tile range · ${fmt(combat.damage)} dmg / ${trim(combat.reload)}s</span>
      <span class="card-note">${esc(coalNote)}</span>
    </article>
  `;
  return `<div class="detail-4">${stats}${upgradeButton(board, unit, "crew")}${upgradeButton(board, unit, "munitions")}${sellButton(board, unit, "Gun", "Steel")}</div>`;
}

function plantDetail(board: Board): string {
  const unit = board.selectedUnit();
  if (!unit) return "";
  const spec = buildingSpec(board.config, unit.specId);
  const output = plantOutput(unit, board.config);
  const stats = `
    <article class="card static">
      <span class="card-title">${esc(spec.name)}</span>
      <span class="card-sub">+${fmt(output.perTurn)} ${spec.produces.toLowerCase()} / turn</span>
      <span class="card-note">${output.upkeep ? `${fmt(output.upkeep)} food upkeep` : "No upkeep"}</span>
    </article>
  `;
  return `<div class="detail-3">${stats}${upgradeButton(board, unit, "efficiency")}${sellButton(board, unit, "Plant", "Gold")}</div>`;
}

function upgradeButton(board: Board, unit: Occupant, track: UpgradeTrack): string {
  const config = board.config;
  const spec = track === "crew" ? config.upgrades.crewTraining : track === "munitions" ? config.upgrades.improvedMunitions : config.upgrades.plantEfficiency;
  const level = track === "crew" ? unit.crew : track === "munitions" ? unit.munitions : unit.efficiency;
  const cost = Math.floor(unit.spent * spec.costFractionOfSpent);
  const resource = unit.kind === "gun" ? "Steel" : "Gold";
  const held = unit.kind === "gun" ? board.stock.steel : board.stock.gold;
  const maxed = level >= spec.maxLevels;
  const locked = board.phase !== "build" || maxed || held < cost;
  const effect = track === "crew" ? "Reload time ×0.85" : track === "munitions" ? "Damage ×1.20" : "Output ×1.25 · Upkeep ×1.15";
  const name = track === "crew" ? "Crew Training" : track === "munitions" ? "Munitions" : "Plant Efficiency";
  const note = maxed ? "" : board.phase !== "build" ? "Build phase only" : held < cost ? `Need ${fmt(cost - held)} more ${resource.toLowerCase()}` : "";
  return `
    <button type="button" class="card" data-action="upgrade" data-track="${track}" ${locked ? "disabled" : ""}>
      <span class="card-title">${name} (${level}/${spec.maxLevels})</span>
      <span class="card-sub">${effect}</span>
      <span class="card-cost">${maxed ? "Maxed" : `${fmt(cost)} ${resource}`}</span>
      ${note ? `<span class="card-note">${esc(note)}</span>` : ""}
    </button>
  `;
}

function sellButton(board: Board, unit: Occupant, noun: string, resource: string): string {
  const refund = Math.floor(unit.spent * board.config.economyRules.scrapRefundFraction);
  const locked = board.phase !== "build";
  return `
    <button type="button" class="card sell" data-action="sell" ${locked ? "disabled" : ""}>
      <span class="card-title">Sell ${noun}</span>
      <span class="card-sub">+${fmt(refund)} ${resource} refund</span>
      ${locked ? `<span class="card-note">Build phase only</span>` : ""}
    </button>
  `;
}

function baseDetail(board: Board): string {
  const cost = board.config.repairPerHp;
  const full = board.baseHp >= board.config.baseHp;
  const poor = board.stock.gold < cost.gold || board.stock.steel < cost.steel || board.stock.coal < cost.coal || board.stock.food < cost.food;
  const locked = board.phase !== "build" || full || poor;
  const note = full ? "" : board.phase !== "build" ? "Build phase only" : poor ? "Not enough of every resource" : "";
  return `
    <div class="detail-2">
      <article class="card static">
        <span class="card-title">Integrity</span>
        <span class="card-sub">${fmt(board.baseHp)} / ${fmt(board.config.baseHp)} HP</span>
      </article>
      <button type="button" class="card" data-action="repair" ${locked ? "disabled" : ""}>
        <span class="card-title">Repair +1 HP</span>
        <span class="card-cost">${full ? "At full strength" : `${fmt(cost.gold)} of each resource`}</span>
        ${note ? `<span class="card-note">${note}</span>` : ""}
      </button>
      </button>
    </div>
  `;
}

function gunTitle(spec: GunSpec): string {
  return `${spec.name} gun`;
}

function gunBlurb(spec: GunSpec): string {
  return `${spec.gun} · ${spec.rangeTiles}-tile range · ${fmt(spec.damage)} dmg / ${trim(spec.reloadSeconds)}s`;
}

function plantBlurb(spec: BuildingSpec): string {
  return `+${fmt(spec.producesPerTurn)} ${spec.produces.toLowerCase()} / turn`;
}

function formatWave(wave: WaveSpec): string {
  return `Next Wave ${wave.wave}: ${wave.light}L / ${wave.standard}S / ${wave.heavy}H (Power ${wave.totalPower})`;
}

function formatNet(net: Resources): string {
  return `Net/turn: ${signed(net.gold)} Gold · ${signed(net.steel)} Steel · ${signed(net.coal)} Coal · ${signed(net.food)} Food`;
}

function pill(kind: string, label: string, value: number, tip: string): string {
  return `<span class="pill ${kind}" data-tip="${esc(tip)}" tabindex="0"><span>${label}</span> ${fmt(value)}</span>`;
}

/** What each resource is for, built from the live config so the numbers stay true. */
function resourceTips(board: Board): Record<"gold" | "steel" | "coal" | "food", string> {
  const { config } = board;
  const net = productionPreview(board).net;
  const next = (amount: number) => `Next turn: ${signed(amount)}`;
  const plantCosts = config.buildings.map((b) => b.costGold);
  const coalUse = config.guns.map((g) => `${g.name} ${fmt(g.upkeepCoal)}`).join(", ");
  const foodUse = Math.max(...config.buildings.map((b) => b.upkeepFood));
  return {
    gold: `Buys plants (${fmt(Math.min(...plantCosts))}–${fmt(Math.max(...plantCosts))} gold), plant upgrades and clearing rocks and trees.\nMade by gold refineries.\n${next(net.gold)}`,
    steel: `Buys guns and gun upgrades. Selling a gun refunds half.\nMade by steel mills.\n${next(net.steel)}`,
    coal: `Every gun burns coal each turn (${coalUse}). A gun without coal sits out the next wave.\nMade by coal mines.\n${next(net.coal)}`,
    food: `Feeds your plants: each mine, mill and refinery eats ${fmt(foodUse)} food a turn and makes nothing without it.\nMade by farms.\n${next(net.food)}`,
  };
}

function signed(value: number): string {
  const rounded = Math.round(value);
  return `${rounded < 0 ? "-" : "+"}${fmt(Math.abs(rounded))}`;
}

function fmt(value: number): string {
  return Math.round(value).toLocaleString("en-US");
}

function trim(value: number): string {
  const rounded = Math.round(value * 100) / 100;
  return Number.isInteger(rounded) ? String(rounded) : String(rounded);
}

function esc(value: string): string {
  return value.replace(/[&<>"]/g, (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[char] ?? char);
}
