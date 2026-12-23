# TASK-004 Railway free deploy prep: scope

## Goal

Prepare the API to run in production for free on Railway Free (Railway service + Railway Postgres), with the frontend hosted separately as a static site, and document the deploy steps. Render + Neon stays a documented fallback, not part of this task.

Note (22 Dec 2026): Railway is already deployed from `main` by the Planner via Railway MCP (project, Postgres, variables, domain, migrations). This task now covers the repo changes still missing for that deploy. Details in `decisions.md`.

## Acceptance criteria

- [ ] The API listens on the port Railway provides (`PORT`), still defaulting to 8080 locally.
- [ ] Runtime stays within Railway's 512 MB service limit. First deploy with JVM defaults (25% max heap) used ~390 MiB; `-XX:MaxRAMPercentage=70` is dropped unless Erik asks to keep it.
- [ ] Public `GET /health` returns 200 `ok` without auth and without touching the database; other endpoints keep their current auth rules.
- [ ] SQL logging is off in the `prod` profile.
- [ ] README and pt-BR translation document the Railway deploy steps, required env vars, `/health`, and that guest sessions reset on sleep or restart.
- [ ] Tests cover `/health` (public, 200) and that protected routes still return 401; `./mvnw test` passes.
- [ ] No secrets or Railway config committed; no new dependencies.

## Out of scope

- Railway account, project, Postgres service, domain and API variables (done 22 Dec 2026 via Railway MCP; `CORS_ALLOWED_ORIGINS` gets the frontend URL when the frontend is live).
- Frontend deploy (separate repo `letter-rip-web`, separate task).
- Render/Neon/Oracle setups, keep-alive pings, custom domain, CI/CD, Actuator dependency.
- Persisting guest sessions across restarts (still in-memory by design).
- Load testing in the 512 MB container (re-check memory after TASK-004 is live).
