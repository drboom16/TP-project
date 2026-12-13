# Trainee tasks

This repo is a **foundation**: the build, the shared config, and a handful of fully-worked
examples are in place. Your job is to fill in the stubs. Search the codebase for the two
markers:

- `// DONE` / "DONE —" in javadoc → a finished example. **Copy its pattern.**
- `TODO(trainee ...)` → work for you. Each tag names the developer who owns it.

Everything compiles and `mvn test` / `npm run build` are green today. Keep them green.

## Do this together first (already set up for you)

- The repository, the two-app layout, and the toolchain are ready.
- The shared game state and the numbers live in **one** config file,
  [`GameConfig.java`](../backend/src/main/java/com/blitzdefence/config/GameConfig.java),
  mirrored on the client in [`types.ts`](../frontend/src/config/types.ts). Change numbers in
  the Java file only; the client fetches them from `GET /api/config`.

## Worked examples to learn from

| Pattern | File |
| --- | --- |
| Config as single source of truth | `config/GameConfig.java` |
| REST controller | `web/ConfigController.java`, `wave/WaveController.java` |
| Game logic + endless scaling | `wave/WaveService.java` |
| JPA entity + repository | `domain/GameSession.java`, `repository/GameSessionRepository.java` |
| Resource maths building block | `economy/ResourceBank.java`, `economy/Cost.java` |
| One done cost calc | `economy/BuildService.repairCost(...)` |
| Request DTO + validation | `web/dto/NewGameRequest.java` |
| Unit test style | `wave/WaveServiceTest.java`, `economy/ResourceBankTest.java` |
| Full-context web test | `web/ConfigControllerTest.java` |
| Phaser scene + API fetch | `frontend/src/scenes/BootScene.ts`, `frontend/src/api/client.ts` |

## Developer 1 — map & combat (frontend)

File: `frontend/src/scenes/GameScene.ts` (placeholder board already drawn).

- Build the corridor, lines, gun slots and base out of the placeholder shapes.
- Spawn and move bombers from a wave list (`GET /api/waves/{n}` via `fetchWave`).
- Add gun range, targeting (bomber **furthest along** the corridor), reload and damage.
- Apply bomb damage and destroy lines.
- Emit events for: kill, line destroyed, base destroyed, wave cleared.
- **Done when:** a hard-coded wave can be fought to a win or a loss.

## Developer 2 — economy & buildings (backend)

Files: `economy/EconomyService.java`, `economy/BuildService.java` (+ their tests).

- Finish `EconomyService.runProductionAndUpkeep` in the spec turn order (farms → other
  buildings pay food & produce → guns pay coal), including the no-coal farm penalty and the
  shortage rules. Use `ResourceBank`/`Cost` (done).
- Finish `BuildService.sellRefund` (50%) and `BuildService.upgradeCost` (fraction of spend).
  `repairCost` is done as an example.
- Remove the `@Disabled` tags in `EconomyServiceTest` / `BuildServiceTest` and make them pass;
  add more cases for the cost and production maths.
- **Done when:** several turns can be simulated correctly without any graphics.

## Developer 3 — waves, flow & integration

Files: `web/GameSessionController.java`, `domain/ScoreEntry.java`,
`repository/ScoreEntryRepository.java`, `web/ScoreController.java`, plus frontend wiring.

- Waves 1–10 and endless generation are done in `WaveService` — use them.
- Add the session endpoints: `PATCH /api/sessions/{id}/advance`, `GET /api/sessions` (see the
  inline TODOs; `startGame`/`getGame` are done).
- Turn `ScoreEntry` into a real `@Entity`, make `ScoreEntryRepository` extend `JpaRepository`,
  and implement `ScoreController` (both endpoints return 501 today).
- Run the build↔wave loop, win (wave 10), loss (base HP 0) and restart on the client; connect
  Dev 1, 2 and 4.
- Playtest and tune numbers (in `GameConfig.java`).
- **Done when:** a full game runs from wave 1 into endless mode.

## Developer 4 — interface & art (frontend)

File: `frontend/src/scenes/GameScene.ts`, `frontend/src/config/palette.ts`.

- Build a live top bar, side panel (build/upgrade/sell/repair with costs and a reason when an
  action is unavailable), plots and controls.
- Show range circles and HP bars.
- Draw sprites for three bombers, three guns, four buildings, lines and base. Start with the
  coloured shapes already there so nobody waits on art.
- Add title and game-over screens.
- **Done when:** a new player can play without instructions.
