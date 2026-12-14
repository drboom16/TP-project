# Blitz Defence

A pixel-art tower-defence training project. It is the Blitz, 1940–41: German bombers follow
a road across the countryside toward London, anti-aircraft guns and supply plants sit on the
grass, and the farms, mines and mills keep the guns fed.

The battlefield (map, pixel art, command shell) lives in the frontend and runs without the
backend. Rule numbers still come from `GET /api/config` when that service is up.

See [`docs/SPEC.md`](docs/SPEC.md) for the full game design and
[`docs/TRAINEE_TASKS.md`](docs/TRAINEE_TASKS.md) for who builds what.

## Tech stack

This is a two-part monorepo. The repo foundation, the fully-worked examples and the trainee
stubs are already in place — the trainees fill in the stubs.

| Part | Stack | Folder |
| --- | --- | --- |
| Backend (authoritative game rules, economy, waves, persistence, REST API) | **Java 17 · Spring Boot 3 · Spring Web · Spring Data JPA · H2 · JUnit 5** | [`backend/`](backend/) |
| Frontend (rendering, combat, input) | **TypeScript · Phaser 3 · Vite** | [`frontend/`](frontend/) |

### Why a backend at all?

The original spec suggests a browser-only build, but this is a **training project**, so the
rules engine lives in Java where it is easy to unit-test:

- The **single source of truth for every number** in the spec is
  [`GameConfig.java`](backend/src/main/java/com/blitzdefence/config/GameConfig.java),
  served to the frontend at `GET /api/config`.
- The **economy** (resources, production, upkeep, shortages) and **wave generation** run
  server-side and are covered by JUnit — exactly the "cost and production maths" and "waves"
  tasks in the spec.
- The frontend fetches config/waves from the backend and renders the game with Phaser.

## Prerequisites

- Java 17 (`java -version` → 17)
- Maven 3.9+
- Node 18+ and npm

## Running it

### Backend

```bash
cd backend
./run.sh            # or: JAVA_HOME=$(/usr/libexec/java_home -v 17) mvn spring-boot:run
```

API comes up on `http://localhost:8080`. Try:

```bash
curl http://localhost:8080/api/config | jq
curl http://localhost:8080/api/waves/1 | jq
```

Run the tests:

```bash
cd backend
./test.sh           # or: JAVA_HOME=$(/usr/libexec/java_home -v 17) mvn test
```

### Frontend

```bash
cd frontend
npm install
npm run dev         # Vite dev server on http://localhost:5173
```

The frontend proxies `/api` to the backend, so run both at once.

## Repo layout

```
TP-project/
├── backend/     Spring Boot rules engine + REST API (Maven)
├── frontend/    Phaser 3 client (Vite + TypeScript)
└── docs/        Spec and the trainee task breakdown
```

## What is already done vs. what trainees build

Two trainees build the backend (Java/Spring Boot/JUnit) and two leads build the frontend
(TypeScript/Phaser). Look for `// DONE` (worked examples to copy the pattern from),
`// TODO(trainee N ...)` (backend work) and `// TODO(lead N ...)` (frontend work). See
[`docs/TRAINEE_TASKS.md`](docs/TRAINEE_TASKS.md).
