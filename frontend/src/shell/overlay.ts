export interface OverlayActions {
  onStart: (playerName: string) => void;
  onRestart: () => void;
  onEndless: () => void;
}

export function showTitle(actions: OverlayActions, playerName = "Commander"): void {
  const root = overlayRoot();
  root.hidden = false;
  root.innerHTML = `
    <div class="overlay-card">
      <h2>Blitz Defence</h2>
      <p>Hold the road to London. Build guns and plants, then start each wave.</p>
      <label>Commander <input id="player-name" maxlength="40" /></label>
      <button type="button" class="cta" data-overlay="start">Start game</button>
    </div>
  `;
  const input = root.querySelector<HTMLInputElement>("#player-name");
  const start = () => actions.onStart(input?.value.trim() || "Commander");
  if (input) {
    input.value = playerName;
    input.addEventListener("keydown", (event) => {
      if (event.key === "Enter") start();
    });
  }
  root.querySelector("[data-overlay=start]")?.addEventListener("click", start);
}

export function hideOverlay(): void {
  const root = overlayRoot();
  root.hidden = true;
  root.innerHTML = "";
}

export function showEnd(
  kind: "won" | "lost",
  wave: number,
  actions: OverlayActions,
): void {
  const root = overlayRoot();
  root.hidden = false;
  const title = kind === "won" ? "London holds" : "London has fallen";
  const copy =
    kind === "won"
      ? `You survived wave 10. Continue into endless mode, or start again.`
      : `The base was destroyed on wave ${wave}.`;
  root.innerHTML = `
    <div class="overlay-card">
      <h2>${title}</h2>
      <p>${copy}</p>
      ${kind === "won" ? `<button type="button" class="cta" data-overlay="endless">Continue endless</button>` : ""}
      <button type="button" data-overlay="restart">Restart</button>
    </div>
  `;
  root.querySelector("[data-overlay=endless]")?.addEventListener("click", () => actions.onEndless());
  root.querySelector("[data-overlay=restart]")?.addEventListener("click", () => actions.onRestart());
}

function overlayRoot(): HTMLElement {
  const root = document.querySelector<HTMLElement>("#overlay");
  if (!root) throw new Error("Overlay root is missing");
  return root;
}
