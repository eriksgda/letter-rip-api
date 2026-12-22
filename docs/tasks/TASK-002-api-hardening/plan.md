# TASK-002 API hardening: plan

## Approach

1. Security and error dispatch:
   - Allow `/error` in `SecurityConfigurations` so framework error dispatch is not rejected with 401.
   - Add a `@RestControllerAdvice` (`GlobalExceptionHandler`) mapping: validation/malformed/missing body and `*Invalid*`/`InvalidGuess` to 400, `InvalidCredentials`/`InvalidRefreshToken` to 401, `*NotFound`/`UserDoesNotExist` to 404, `DailyChallengeAlreadyPlayed` to 409, `DataIntegrityViolation` to 400, generic `Exception` logged at error level and answered with a generic 500 message.
   - Error bodies stay plain message strings like today so the web client keeps working.
   - Remove the per-controller `catch (Exception)` blocks that answer `500 "Error."`; let domain exceptions reach the advice. Log unexpected errors with method/path context.
   - In `UserServiceImpl.authenticate`, map only authentication failures to 401; do not convert data-access errors into "invalid credentials".
2. Tokens:
   - Add `type=access` to access tokens; `validateToken` must require that claim. Refresh tokens keep `type=refresh` and must be rejected there.
   - Startup guard in `TokenServiceImpl`: fail when the active profile is prod and the secret is blank or equals the default dev value.
   - Remove the unused inverted `isRefreshTokenExpired` (or fix its comparison if kept).
3. Validation:
   - Constraints on `RegisterAndLoginDTO` and `UpdateDTO` (username 3-12, password 6-80), `@Valid` on register, login and update endpoints.
   - Duplicate username on update returns 400 through the advice.
4. Scoring rule:
   - `finishGame`/`generatePoints`: `GIVE_UP` gives 0 points and normalized score 0; `DEFEAT` unchanged.
   - Update README and pt-BR translation.
5. Tests: unit tests for token type/expiry, DTO validation, advice mappings, give-up 0 vs win/defeat points, and `GuessEvaluator`. Use Mockito where DB is not needed; keep `LetterRipApplicationTests` passing with the throwaway test DB.

## Files to change

- `src/main/java/com/eriksgda/letterrip/infra/security/SecurityConfigurations.java`
- `src/main/java/com/eriksgda/letterrip/infra/security/implementation/TokenServiceImpl.java`, `TokenService.java`
- new `src/main/java/com/eriksgda/letterrip/exceptions/GlobalExceptionHandler.java`
- `controllers/UserController.java`, `controllers/GameController.java`, `controllers/LeaderboardController.java`, `controllers/AchievementController.java`
- `services/implementations/UserServiceImpl.java`, `services/implementations/GameServiceImpl.java`
- `model/user/dto/RegisterAndLoginDTO.java`, `model/user/dto/UpdateDTO.java`
- tests under `src/test/java/com/eriksgda/letterrip/`
- `README.md`, `translations/README-ptBR.md`
- `docs/backlog.md`

## Tests and validation

- `bash mvnw -B -q -DskipTests compile`
- `bash mvnw -B test` against a throwaway Postgres 16 container on port 5433, never the dev database on 5432.
- Smoke checks for: malformed JSON and unknown path give 400/404, not 401; refresh token on `/game/active` gives 401; empty/short register gives 400; duplicate update name gives 400; give-up result points 0.
- Web build is not part of this task.

## Risks

- Existing sessions break after deploy because access tokens without `type=access` stop working; users log in again. Acceptable for this stage.
- The prod secret guard makes startup fail if `JWT_SECRET` is unset in prod; intended.
- Changing password minimum to 6 affects existing accounts with shorter passwords on login; flag if that is unwanted.
- Error body shape must stay compatible with the web client (plain message string).
