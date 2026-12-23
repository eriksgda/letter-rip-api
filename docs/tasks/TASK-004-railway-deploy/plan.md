# TASK-004 Railway free deploy prep: plan

## Approach

1. Port: add `server.port=${PORT:8080}` to `application.properties` so Railway's injected `PORT` is used and local dev stays on 8080.
2. Runtime: Railway builds with Railpack, not the repo `Dockerfile`, so no Dockerfile change is needed. Keep JVM defaults; do not add `-XX:MaxRAMPercentage=70` (first deploy used ~390 MiB of the 512 MB limit with defaults). If a cap is ever needed, set `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=40` as a Railway variable.
3. Health: add `HealthController` with `GET /health` returning `200` and plain `ok`; permit `GET /health` in `SecurityConfigurations`. No database call, so a waking Postgres does not fail the check.
4. Prod logging: add `spring.jpa.show-sql=false` to `application-prod.properties`.
5. README and pt-BR translation: new "Deployment (Railway, free)" section with env vars, health check, deploy steps and free-plan limits (sleeps after 5-10 min idle, 0.5 GB RAM, $5 monthly credit, guest sessions lost on restart).
6. Tests: MockMvc test for `/health` 200 without token and `/game/active` 401 without token.

## Files to change

- `src/main/resources/application.properties`, `application-prod.properties`
- new `src/main/java/com/eriksgda/letterrip/controllers/HealthController.java`
- `src/main/java/com/eriksgda/letterrip/infra/security/SecurityConfigurations.java`
- new test under `src/test/java/com/eriksgda/letterrip/controllers/`
- `README.md`, `translations/README-ptBR.md`
- `docs/backlog.md`

## Deploy steps

Done 22 Dec 2026 via Railway MCP:

1. ~~Create a Railway account with GitHub, project and deploy from `eriksgda/letter-rip-api` branch `main`.~~ Done: project `hospitable-heart`, service `letter-rip-api`.
2. ~~Add Postgres in the same project.~~ Done: service `Postgres`, PostgreSQL 18.7.
3. ~~Set API service variables.~~ Done: `SPRING_PROFILES_ACTIVE=prod`, generated `JWT_SECRET`, `PG_HOST`, `PG_PORT`, `PG_DATABASE`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` referencing the `Postgres` service. `CORS_ALLOWED_ORIGINS` stays pending the frontend URL.
4. ~~Generate a domain.~~ Done: `https://letter-rip-api-production.up.railway.app`.
5. After TASK-004 merges to `main`, Railway redeploys automatically. Verify: `GET /health` 200, `GET /game/active` 401, `POST /game/guest/start` 200, Flyway still at V7, no SQL statements in prod logs.
6. After `/health` is live, set the Railway health check path to `/health` (Planner via MCP).
7. Frontend follows in its own repo: static host (Vercel or Cloudflare Pages), API base URL set to the Railway domain, then set `CORS_ALLOWED_ORIGINS` to that frontend URL (Planner via MCP).

## Tests and validation

- `bash mvnw -B -q -DskipTests compile`
- `bash mvnw -B test` against a throwaway Postgres on port 5433, never the dev database on 5432.
- After deploy: curl checks from step 5 against the live domain.

## Risks

- Memory: 512 MB limit per service, already ~390 MiB used with JVM defaults. Re-check after TASK-004; fallback if it gets tight: Railway Hobby at $5/month, Render + Neon, or Oracle VPS.
- Free plan sleeps after 5-10 minutes idle and cold-starts on the next request; guest sessions in progress are lost. Accepted for launch.
- If the monthly $5 credit runs out, services pause until the next billing cycle. Low traffic should fit; not guaranteed under load.
- Flyway 10.10 warns that PostgreSQL 18.7 is newer than it officially supports; V1 to V7 applied fine. Upgrade Flyway only if a later migration fails.
- Deploying with the `prod` profile fails fast if `JWT_SECRET` is missing or left at the default value (TASK-002 guard). Intended.
