# TASK-004 Railway free deploy prep: decisions

## Branch

`feat/railway-deploy`

## Decisions (Erik's words)

- Free hosting only: "I want a free way".
- First setup approved: "Let's do the first setup, but i can change my mind to second later". Railway Free (API + Postgres) now; Render Free + Neon kept as a fallback only.
- Render keep-alive ping and restart/suspension rules explained in chat on 22 Dec 2026; no Render code in this task.
- No OpenBot integration needed at first; Railway deploys from GitHub. Superseded 22 Dec 2026.
- 22 Dec 2026: Erik created the Railway project and connected Railway to OpenBot: "I create the project and connect the account, i connect the railway account here too, i think you can use it". Planner now manages the Railway project through the Railway MCP instead of dashboard clicks.
- Start work on the repo changes: "Run task-004 please" (22 Dec 2026).

## Done on Railway (22 Dec 2026, Planner via Railway MCP, Erik's account)

- Project `hospitable-heart` (production environment), API service `letter-rip-api` from `eriksgda/letter-rip-api` branch `main`.
- Postgres service added from the official `postgres` template (PostgreSQL 18.7).
- API service variables: `SPRING_PROFILES_ACTIVE=prod`, generated random `JWT_SECRET` (not stored in the repo), `PG_HOST=${{Postgres.PGHOST}}`, `PG_PORT=${{Postgres.PGPORT}}`, `PG_DATABASE=${{Postgres.PGDATABASE}}`, `DATABASE_USERNAME=${{Postgres.PGUSER}}`, `DATABASE_PASSWORD=${{Postgres.PGPASSWORD}}`.
- Public domain: `https://letter-rip-api-production.up.railway.app` (Railway auto-detected port 8080).
- First boot on prod: Flyway applied migrations V1 to V7, app started in ~30 s. Checked: `GET /game/active` 401, `GET /leaderboard` 401, `POST /game/guest/start` 200, `POST /user/auth/login` with a fake user 401, CORS preflight for `http://localhost:4200` 200.
- Still missing until TASK-004 is merged: public `GET /health` (today returns 401), `server.port=${PORT:8080}`, SQL logging off in prod, README deploy docs.
- `CORS_ALLOWED_ORIGINS` not set yet, so the app default `http://localhost:4200` applies; set it to the deployed frontend URL later.

## Findings from the first live deploy

- Railway builds with Railpack, not the repo `Dockerfile`. The Dockerfile memory change planned for TASK-004 would not be used by Railway.
- Memory: ~390 MiB used of the 512 MB service limit with JVM defaults (25% max heap). The planned `-XX:MaxRAMPercentage=70` would allow a heap of ~358 MB plus non-heap memory, risking an out-of-memory kill. Planner proposes dropping that change and keeping JVM defaults unless a later measurement shows a need; if a cap is wanted, `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=40` on the Railway service is the safe lever.
- Flyway 10.10 logs a warning that PostgreSQL 18.7 is newer than the version it officially supports. All 7 migrations applied fine. No action now; upgrade Flyway only if a later migration fails.

## Approvals

- [x] Scope and plan (approved in chat: "Let's do the first setup, but i can change my mind to second later")
- [x] Railway setup done by Planner via MCP (Erik connected the account: "i think you can use it")
- [x] Drop `MaxRAMPercentage=70` from TASK-004 (Erik: "Ok", 22 Dec 2026)
- [x] Diff before commit (Code Reviewer approved; Erik: "OK", 22 Dec 2026)
- [x] Push / PR / merge (Erik: "OK", 22 Dec 2026)
