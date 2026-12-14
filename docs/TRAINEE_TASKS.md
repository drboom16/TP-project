# Team tasks

This repo is a **foundation**: the build, the shared config, and a handful of fully-worked
examples are in place. Your job is to fill in the stubs. Search the codebase for the markers:

- `// DONE` / "DONE —" in javadoc → a finished example. **Copy its pattern.**
- `TODO(trainee N ...)` → backend work, owned by a **trainee**.
- `TODO(lead N ...)` → frontend work, owned by a **lead**.

## Who does what

Four people: **two trainees on the backend** (Java / Spring Boot / JUnit) and **two leads on
the frontend** (TypeScript / Phaser).

| Role | Area | Mainly works in |
| --- | --- | --- |
| **Trainee 1** | Economy & buildings | `backend/.../economy/` |
| **Trainee 2** | Persistence & REST API | `backend/.../web/`, `backend/.../domain/`, `backend/.../repository/` |
| **Lead 1** | Map, combat & game flow | `frontend/src/scenes/`, `frontend/src/api/` |
| **Lead 2** | Interface & art | `frontend/src/scenes/`, `frontend/src/config/palette.ts` |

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
| REST controller | `web/ConfigController.java`, `wave/WaveController.java`, `web/CombatController.java` |
| Request DTO + validation | `web/dto/NewGameRequest.java`, `web/dto/DuelRequest.java` |
| Runtime game entities + their interaction | `combat/Bomber.java`, `combat/Gun.java` |
| Interaction resolved in a service + REST + tests | `combat/DuelService.java`, `web/CombatController.java` |
| Game logic + endless scaling | `wave/WaveService.java` |
| JPA entity + repository | `domain/GameSession.java`, `repository/GameSessionRepository.java` |
| Resource maths building block | `economy/ResourceBank.java`, `economy/Cost.java` |
| One done cost calc | `economy/BuildService.repairCost(...)` |
| Unit test style | `combat/GunTest.java`, `wave/WaveServiceTest.java`, `economy/ResourceBankTest.java` |
| Full-context web test | `web/ConfigControllerTest.java`, `web/CombatControllerTest.java` |
| Phaser scene + API fetch | `frontend/src/scenes/BootScene.ts`, `frontend/src/api/client.ts` |

---

# Trainees — backend

Your workload is pure Java: create and test entities, implement the game maths, and write REST
endpoints. The `combat` package is a complete worked example of exactly this shape (entities →
interaction → service → endpoint → tests) — copy it.

## Trainee 1 — economy & buildings

Files: `economy/EconomyService.java`, `economy/BuildService.java` (+ their tests).

- Finish `EconomyService.runProductionAndUpkeep` in the spec turn order (farms → other
  buildings pay food & produce → guns pay coal), including the no-coal farm penalty (25%) and
  the shortage rules. Use `ResourceBank` / `Cost` (done).
- Implement `EconomyService.effectiveOutput` (×1.25 per Plant-efficiency level) and
  `effectiveUpkeepFood` (×1.15 per level).
- Finish `BuildService.sellRefund` (50% of total spent) and `BuildService.upgradeCost`
  (a fraction of total spent). `repairCost` is done as an example.
- Remove the `@Disabled` tags in `EconomyServiceTest` / `BuildServiceTest` and make them pass;
  add more cases for the cost and production maths.
- **Done when:** several turns can be simulated correctly without any graphics.

## Trainee 2 — persistence & REST API

Files: `web/GameSessionController.java`, `domain/ScoreEntry.java`,
`repository/ScoreEntryRepository.java`, `web/ScoreController.java`.

- Add the session endpoints (see the inline TODOs; `startGame` / `getGame` are done):
  - `PATCH /api/sessions/{id}/advance` — persist the updated wave, resource balances and
    base HP, and flip status to `WON` (wave 10 cleared) or `LOST` (base HP 0). Validate the
    body with a DTO + `@Valid`.
  - `GET /api/sessions` (optionally `?status=`). `GameSessionRepository.findByStatus(...)`
    already exists.
- Turn `ScoreEntry` into a real JPA `@Entity` (model it on `GameSession`), make
  `ScoreEntryRepository` extend `JpaRepository<ScoreEntry, Long>` with a derived query, and
  implement `ScoreController` (`GET`/`POST /api/scores` return 501 today).
- Add a full-context web test for each endpoint (model on `ConfigControllerTest` /
  `CombatControllerTest`).
- **Done when:** a game can be saved, advanced and finished, and the leaderboard reads/writes.

---

# Leads — frontend

Your workload is the Phaser client: render the game, run the turn loop, and make it playable
and good-looking. Numbers and server-side rules come from the backend — fetch them, do not
re-hardcode them. The backend `combat` package is a working reference for the combat rules you
are rendering.

## Lead 1 — map, combat & game flow

Files: `frontend/src/scenes/GameScene.ts` (placeholder board already drawn),
`frontend/src/api/client.ts`.

> **Reference:** the backend `combat` package models one bomber vs one gun end to end — damage,
> reload, range and "furthest-along" targeting (`Gun.pickTarget`), with tests. Mirror those
> rules in the Phaser simulation (or call the backend); the numbers for all three bomber/gun
> types are already in the config.

- Build the corridor, lines, gun slots and base out of the placeholder shapes.
- Spawn and move bombers from a wave list (`GET /api/waves/{n}` via `fetchWave`).
- Add gun range, targeting (bomber **furthest along** the corridor), reload and damage.
- Apply bomb damage and destroy lines.
- Emit events for: kill, line destroyed, base destroyed, wave cleared.
- Run the build↔wave turn loop, win (wave 10), loss (base HP 0), restart, and the Start/Pause/
  2× controls. Wire the client to the economy and session endpoints the trainees build.
- Playtest and tune numbers (in `GameConfig.java`, together with the trainees).
- **Done when:** a hard-coded wave can be fought to a win or a loss, and a full game runs from
  wave 1 into endless mode.

## Lead 2 — interface & art

Files: `frontend/src/scenes/GameScene.ts`, `frontend/src/config/palette.ts`.

- Build a live top bar, side panel (build/upgrade/sell/repair with costs and a reason when an
  action is unavailable), plots and controls.
- Show range circles and HP bars.
- Draw sprites for three bombers, three guns, four buildings, lines and base. Start with the
  coloured shapes already there so nobody waits on art.
- Add title and game-over screens.
- **Done when:** a new player can play without instructions.
