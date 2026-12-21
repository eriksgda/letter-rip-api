# Letter Rip API: agent rules

This file is the source of truth for coding agents working in this repository. Read it fully before any work. Erik is the owner and decides everything.

## Project

REST API for Letter Rip, a multi-length Portuguese word guessing game. Spring Boot owns accounts, JWT auth, game rules, daily challenges, leaderboards, achievements, match history, and guest play.

## Stack and structure

- Java 21, Spring Boot 3.3.4, Maven wrapper (`./mvnw`).
- PostgreSQL 16 via Docker Compose (`letter_rip_db`, `localhost:5432`, db `letter_rip`, user/password `admin/admin`, dev profile).
- Flyway migrations in `src/main/resources/db/migration/`; Hibernate `ddl-auto=none`.
- JWT access/refresh tokens (Auth0 java-jwt), Spring Security, Spring Data JPA, Lombok, Bean Validation.
- Code under `src/main/java/com/eriksgda/letterrip/`: `controllers/`, `services/` and `services/implementations/`, `repositories/`, `model/`, `exceptions/`, `infra/security/`, `configuration/`.
- Config in `src/main/resources/application.properties`, `application-dev.properties`, `application-prod.properties`.
- Word lists: `db_words.txt` (free play) and `daily_words_pt.txt` (daily challenges).

## Commands

| What | Command |
|---|---|
| Start database | `docker compose up -d` |
| Run API (dev) | `./mvnw spring-boot:run` |
| Compile only | `./mvnw -q -DskipTests compile` |
| Run tests | `./mvnw test` |
| Build jar | `./mvnw clean package -DskipTests` |
| Check API | `curl -i http://localhost:8080/game/active` |

The API runs on `http://localhost:8080`. Flyway runs on startup.

## Conventions

- Follow the existing package and layer structure. Keep controllers thin; business rules live in services; persistence goes through repositories.
- Code, identifiers, comments, and error messages are in English.
- Comments are short, human, and only where they help explain code or a business rule. No hyphen as punctuation.
- Validate input at the edge. Domain errors use the existing exception classes and handlers with clear messages.
- Use transactions for dependent writes. Never swallow errors.
- Never print or commit secrets. `.env` and local config stay out of Git.
- Keep changes inside the task scope. Do not refactor unrelated code, add dependencies, or change configuration without Erik's explicit OK.
- Do not add third-party APIs or paid services without Erik's explicit OK. Tests must not call real external services.
- Never change or delete real local data without a backup and Erik's OK. Use test data or a separate test database.

## Workflow (3 roles)

Use one thread per task and a Git worktree/branch for changes. The roles are modes, not separate bots:

1. **Planner**: for unclear or larger tasks. Understand the request, ask only what is missing, define scope, acceptance criteria, and a short technical plan in `docs/tasks/TASK-<nnn>-<name>/plan.md`. Does not edit code. For small, clear fixes, skip the planner and summarize the plan in 2-3 lines in the thread.
2. **Builder**: implement exactly the approved scope. Read the existing code first. Write or update tests for changed behavior. Run compile/tests. Show the diff and what was validated.
3. **Reviewer**: read-only review of the diff against the scope. Check correctness, security, regression risk, missing tests, and adherence to conventions. Report issues by severity. Does not edit code.

Task docs live in the repo under `docs/tasks/TASK-<nnn>-<name>/`:

- `scope.md`: what will be done, acceptance criteria, out of scope.
- `plan.md`: technical plan (can be short).
- `decisions.md`: Erik's decisions in his words, branch name, approvals.

Templates are in `docs/tasks/_template/`. Backlog and task list live in `docs/backlog.md`. Only create the files the task needs. Small fixes may use only a short `decisions.md`.

## Approval gates

Erik approves each step explicitly before moving on:

1. Scope and plan (skip for trivial fixes).
2. The diff before any commit.
3. Any push, PR, or merge.
4. Any change to configuration, dependencies, database schema, or data.

A question is not an order. "Can you do X?" wants an answer, not execution. If Erik rejects an idea, do not bring it back. If his alternative has a risk, show only the risk. Do not invent requirements; ask instead.

## Git rules

- Default branch: `main`. Branch naming: `<type>/<short-name>` (for example `feat/daily-streak`).
- Agents may inspect Git (`status`, `diff`, `log`, `show`, `blame`, `branch`).
- Commit, push, and PR only after Erik's explicit approval of the diff.
- Always commit with Erik's existing Git identity. Never change `user.name` or `user.email`, never use `--author`.
- Commit message: conventional commit, one line, English, lowercase, no body and no co-author trailer, for example `feat(game): add win streak bonus`. After committing, check that no `Co-authored-by` trailer was added; if one was added, amend it out.
- Push only the task branch. Never force push. Merge and PR creation require Erik's explicit OK.
- Tests and task docs belong in Git. Never commit `.env`, secrets, build output, or local data.

## When finishing

Report briefly: what changed, which commands ran and their results, what was not validated, and any open questions. Do not claim success without evidence.
