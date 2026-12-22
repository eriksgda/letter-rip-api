# TASK-002 API hardening: scope

## Goal

Fix the confirmed High and low-risk Medium findings from the test and code review pass (API repo), plus Erik's rule that giving up scores 0 points.

## Acceptance criteria

- [ ] Framework errors return proper statuses: validation failure 400, malformed JSON or missing body 400, unknown path 404, wrong method 405. They no longer return 401.
- [ ] A refresh token is rejected (401) on authenticated endpoints; only access tokens authenticate.
- [ ] The API fails at startup when the prod profile uses a missing or default JWT secret.
- [ ] Register and login validate input (username 3-12 chars, password 6-80 chars), with the same rules on account update. Empty or too-short values return 400, never 500.
- [ ] Duplicate username on account update returns 400, not 500.
- [ ] Known domain exceptions map to their documented statuses. Unexpected errors return a generic 500 body and are logged with context; no raw exception text leaks and database outages do not become 401.
- [ ] A given-up game scores 0 points (free and daily), totalPoints and normalized score are 0 for it; a loss by running out of tries keeps the existing base points.
- [ ] Unused `isRefreshTokenExpired` is removed or corrected.
- [ ] README (and pt-BR translation where scoring/errors are described) matches the new behavior.
- [ ] Backend tests cover token types, input validation, error mapping, give-up scoring and the existing scoring formula. `bash mvnw test` passes against a throwaway Postgres.

## Out of scope

- Web repo changes (modals, interceptor), which go in TASK-003.
- Token rotation/revocation, refresh denylist, logout endpoint.
- Other Low findings from the review (backfill normalized score, lastPlayedAt ordering, free tie-break, midnight daily session, races, random word loop, repeated guess, 1-2 letter free words, show-sql in prod).
- Achievements/daily bonus rule changes beyond give-up scoring.
