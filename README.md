# Letter Rip — API

![status](https://img.shields.io/badge/status-in%20development-orange)
[![Portuguese](https://img.shields.io/badge/lang-pt-brightgreen?style=flat-square)](translations/README-ptBR.md)
![license](https://img.shields.io/badge/license-MIT-blue)

REST API for **Letter Rip**, a multi-length Portuguese word guessing game inspired by [Termo](https://term.ooo/). The backend is built with **Spring Boot**, persists accounts and game data in **PostgreSQL**, and owns all game rules: word selection, guess evaluation, sessions, scoring, daily challenges, leaderboards, achievements, match history and guest play.

The API is stateless: authenticated requests use JWT access tokens and refresh tokens, while game state is kept on the server.

---

## Table of contents

- [Features](#features)
- [Tech stack](#tech-stack)
- [Requirements](#requirements)
- [Getting started](#getting-started)
- [Configuration](#configuration)
- [Game rules and scoring](#game-rules-and-scoring)
- [API conventions](#api-conventions)
- [API reference](#api-reference)
  - [Health check](#health-check)
  - [Authentication](#authentication)
  - [Account](#account)
  - [Free play sessions](#free-play-sessions)
  - [Daily challenges](#daily-challenges)
  - [Guest play](#guest-play)
  - [Leaderboards](#leaderboards)
  - [Achievements](#achievements)
- [Database and migrations](#database-and-migrations)
- [Project structure](#project-structure)
- [Development](#development)
- [Deployment (Railway, free)](#deployment-railway-free)
- [Related repositories](#related-repositories)
- [License](#license)

---

## Features

- **Accounts and JWT authentication** — registration, login, refresh tokens, profile update and account deletion.
- **Free play** — random secret word from the full dictionary; attempts equal the word length. An active free session is preserved until the game is finished or given up.
- **Daily challenges** — multiple fixed-length challenges per day (`5`, `7`, `11`, `13` by default), the same words for every player, with daily bonuses.
- **Guest play** — play free games without an account through public, in-memory sessions. Guest games do not create history, points, achievements or leaderboard entries.
- **Server-authoritative gameplay** — the secret word never leaves the server while a game is in progress; guesses are validated and evaluated by the API.
- **Match history** — paginated history with aggregate stats and guess distribution, plus a detailed view for a single match with color-coded guess evaluation.
- **Leaderboards** — today / last 7 days / all-time boards for daily challenges, free play and combined scores, with pagination and normalized skill scoring.
- **Achievements** — nine unlockable achievements with progress tracking, returned on game completion.
- **Portuguese (pt-BR) word lists** — accents are ignored during input; guesses must use `a-z`.

---

## Tech stack

| Technology | Version / purpose |
|---|---|
| Java | 21 |
| Spring Boot | 3.3.4 |
| Spring Web | REST controllers |
| Spring Data JPA / Hibernate | Persistence |
| Spring Security | Stateless JWT authentication |
| Auth0 Java JWT | Access and refresh tokens |
| PostgreSQL | 16 (Docker Compose) |
| Flyway | Database migrations |
| Lombok | Entity boilerplate |
| Maven | Build tool (wrapper included) |

---

## Requirements

- **Java 21+**
- **Maven 3.8+** (or use the included `./mvnw`)
- **Docker** with Compose (for the PostgreSQL container)
- No local PostgreSQL installation is required when using the provided Compose file.

---

## Getting started

### 1. Clone the repository

```bash
git clone https://github.com/eriksgda/letter-rip-api.git
cd letter-rip-api
```

### 2. Start PostgreSQL

```bash
docker compose up -d
```

The container exposes PostgreSQL on `localhost:5432` with:

- database: `letter_rip`
- user: `admin`
- password: `admin`

These defaults match the `dev` Spring profile.

### 3. Run the API

```bash
./mvnw spring-boot:run
```

Or build and run the packaged application:

```bash
./mvnw clean package -DskipTests
java -jar target/letter-rip-api-0.0.1-SNAPSHOT.jar
```

Flyway migrations run automatically on startup.

### 4. Verify

The API is available at **http://localhost:8080**.

A protected endpoint should return `401` without a token:

```bash
curl -i http://localhost:8080/game/active
```

Public guest play can be tested immediately:

```bash
curl -X POST http://localhost:8080/game/guest/start
```

---

## Configuration

Main properties live in `src/main/resources/application.properties`.

### Environment variables

| Variable | Default | Description |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` | Active profile. Use `prod` for production datasource variables. |
| `PORT` | `8080` | HTTP port the API listens on. Railway injects it automatically. |
| `JWT_SECRET` | `default-dev-key` | HMAC secret used to sign tokens. **Required in `prod`; startup fails if it is missing or left at the default value.** |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` | Comma-separated allowed origins. |
| `DAILY_CHALLENGE_LENGTHS` | `5,7,11,13` | Daily challenge word lengths. Must exist in the daily word file. |
| `DAILY_CHALLENGE_ZONE` | `America/Sao_Paulo` | Timezone used to define “today”, streaks and daily reset. |
| `DAILY_CHALLENGE_START_DATE` | `2026-12-20` | Date used as challenge day #1. |
| `API_GAME_GUEST_TTL_HOURS` | `24` | Guest session TTL in hours. |

### Profile-specific datasource

**`dev`** (`application-dev.properties`):

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/letter_rip
spring.datasource.username=admin
spring.datasource.password=admin
```

**`prod`** (`application-prod.properties`):

| Variable | Description |
|---|---|
| `PG_HOST` | PostgreSQL host |
| `PG_PORT` | PostgreSQL port |
| `PG_DATABASE` | Database name |
| `DATABASE_USERNAME` | Database user |
| `DATABASE_PASSWORD` | Database password |

### Word files

Word lists are loaded from the classpath at startup:

- `src/main/resources/db_words.txt` — full dictionary used by free play and guest play.
- `src/main/resources/daily_words_pt.txt` — curated pool used to generate daily challenges.

Invalid/empty files or missing daily pools fail startup fast.

---

## Game rules and scoring

### Guessing

- The player has **as many attempts as the word has letters**.
- A game ends on an exact guess (`WIN`), when all attempts are used (`DEFEAT`), or when the player gives up (`GIVE_UP`).
- Guess evaluation returns one state per letter:

| State | Meaning |
|---|---|
| `CORRECT` | Right letter in the right position |
| `PARTIAL_CORRECT` | Letter exists in the word, but in another position |
| `WRONG` | Letter is not in the remaining word |

- Guesses must contain only `a-z`, no accents or spaces, and must exist in the dictionary.

### Free play

- `POST /game/start` creates a free session with a random word from the full dictionary.
- If the player already has an active free session, the API returns that same session instead of resetting the word. This prevents rerolling words/lengths by leaving and starting again.
- A new free word is only selected after the previous session is finished or given up.

### Guest play

- Guest sessions are stored **in memory** and keyed by a UUID session id.
- Default TTL is **24 hours** since the last access; expired/finished sessions return `404`.
- Guest games use the same dictionary and evaluation rules as free play, but:
  - results have `points = 0`;
  - nothing is written to `games`, `game_sessions`, `user_achievements` or leaderboards;
  - no bonuses, history, streak or achievements are awarded.
- Guest data is lost on API restart.

### Daily challenges

- Daily challenge lengths come from `DAILY_CHALLENGE_LENGTHS` (default `5,7,11,13`).
- Words are deterministic per date/length, generated from the curated pool using `DAILY_CHALLENGE_START_DATE` and the configured timezone.
- Each player has **one attempt per daily length per day**; giving up counts as playing that daily.
- Daily challenge sessions are separate from the active free session and from each other.
- Daily bonuses are idempotent, once per player per day:
  - **First win of the day**: `+100` points (any mode, awarded on a `WIN`).
  - **All dailies completed**: `+150` points (when every configured daily length is completed that day with a `WIN` or `DEFEAT`; a `GIVE_UP` does not count toward the set).
- Bonus points are added to `totalPoints` only; they are **not** included in game points shown on daily/weekly leaderboards.

### Game points

- Giving up (`GIVE_UP`) always scores `0` points and `normalizedScore = 0`, in free play and daily challenges.
- Running out of tries (`DEFEAT`) keeps the base points.
- For a word of length `L` and `tries` attempts (`guessesLength = L`):

```text
if GIVE_UP:
    points = 0
else:
    base = L * 25
    difficultyBonus = 300 if L < 4 or L > 12, else 0
    points = base + difficultyBonus

    if WIN:
        points += base
        remaining = L - tries
        if remaining > 0:
            points += round(base * (remaining / L) * 3)
```

### Normalized skill score

Each saved game also stores an integer `normalizedScore` from `0` to `10000`:

```text
maxPoints = points of a first-try win for that word length
normalizedScore = clamp(round(points * 10000 / maxPoints), 0, 10000)
```

A first-try win at any word length scores `10000` (100%). A `GIVE_UP` game scores `0` points, so its normalized score is `0`. Free-play leaderboards for today/week use this normalized metric.

---

## API conventions

- Base URL: `http://localhost:8080`
- Paths below are relative to the base URL (no `/api` prefix).
- JSON request/response bodies; send `Content-Type: application/json`.
- Protected endpoints require:

```http
Authorization: Bearer <access_token>
```

- Only access tokens (`type=access`) authenticate protected endpoints. Refresh tokens (`type=refresh`) are accepted only by `POST /user/auth/refresh` and return `401` everywhere else.
- Successful responses use `200 OK` unless noted.
- Error responses keep the same plain message body shape.
- Common errors:
  - `400` — invalid request body (malformed JSON, missing body or validation failure), invalid guess, invalid pagination/leaderboard params, username already exists (including duplicate username on update), invalid data.
  - `401` — missing/invalid/expired access token, refresh token used as access token, or invalid credentials.
  - `404` — session, game, daily challenge, user or unknown path not found.
  - `405` — HTTP method not supported.
  - `409` — daily challenge already played.
  - `415` — unsupported media type.
  - `500` — unexpected server error (generic message; details stay in server logs).
- Dates/times are ISO-8601 (e.g. `2026-12-20T15:30:00`); daily dates use the configured game timezone.

### Key enums

- `GameMode`: `FREE`, `DAILY`
- `GameStatus`: `WIN`, `DEFEAT`, `GIVE_UP`
- `GuessLetterState`: `CORRECT`, `PARTIAL_CORRECT`, `WRONG`
- `DailyState`: `AVAILABLE`, `IN_PROGRESS`, `FINISHED`
- `LeaderboardPeriod`: `TODAY`, `WEEK`, `ALL_TIME`
- `LeaderboardMetric`: `POINTS`, `NORMALIZED`

---

## API reference

### Health check

#### `GET /health`

Public endpoint (no token required). Returns `200 OK` with the plain text body `ok`. It does not touch the database, so it still responds while the database is waking up. Other HTTP methods on `/health` require authentication.

---

### Authentication

Public endpoints (no token required).

#### `POST /user/auth/register`

Creates an account and returns tokens immediately.

Request:

```json
{
  "username": "player1",
  "password": "password123"
}
```

Response:

```json
{
  "access_token": "eyJhbGciOiJIUzI1NiIsIn...",
  "refresh_token": "eyJhbGciOiJIUzI1NiIsIn..."
}
```

Errors: `400` if the username is already taken or the input is invalid (username `3–12` characters, password `6–80` characters).

#### `POST /user/auth/login`

Request:

```json
{
  "username": "player1",
  "password": "password123"
}
```

Response:

```json
{
  "access_token": "eyJhbGciOiJIUzI1NiIsIn...",
  "refresh_token": "eyJhbGciOiJIUzI1NiIsIn..."
}
```

Errors: `401` on invalid credentials, `400` on invalid input (username `3–12` characters, password `6–80` characters).

#### `POST /user/auth/refresh`

Exchanges a valid refresh token for a new token pair.

Request:

```json
{
  "refresh_token": "eyJhbGciOiJIUzI1NiIsIn..."
}
```

Response: same shape as login (`access_token`, `refresh_token`).

Errors: `401` invalid refresh token, `404` user no longer exists.

---

### Account

All endpoints below require `Authorization: Bearer <access_token>`.

#### `GET /user/account/status`

Returns player stats and streak data.

```json
{
  "playerName": "player1",
  "totalPoints": 2875,
  "totalGames": 5,
  "wonGames": 2,
  "defeatedGames": 3,
  "winRate": 40.0,
  "currentRanking": 1,
  "memberSince": "2026-12-20T12:00:00",
  "averageTriesPerGame": 4,
  "bestScore": 800,
  "lastPlayedAt": "2026-12-20T15:30:00",
  "currentStreak": 1,
  "longestStreak": 3
}
```

#### `PATCH /user/account/update`

Updates username and password and returns fresh tokens. Validation in the API: username `3–12` characters, password `6–80` characters (the web client requires at least `6` characters, with `6–12` in account settings). Keeping the same username is allowed; using a username that belongs to another player returns `400`.

Request:

```json
{
  "newUsername": "newName",
  "newPassword": "newPassword123"
}
```

Response:

```json
{
  "message": "User updated successfully.",
  "token": "eyJhbGciOiJIUzI1NiIsIn...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsIn..."
}
```

#### `DELETE /user/account/delete`

Deletes the account and cascades its games, sessions, bonuses and achievements.

```json
{
  "message": "User deleted successfully."
}
```

#### `GET /user/account/history?page=0&size=10`

Paginated match history, newest first.

| Query param | Default | Rules |
|---|---|---|
| `page` | `0` | Must be `>= 0` |
| `size` | `10` | `1–50` |

Response includes:

- `pagination` — `currentPage`, `pageSize`, `totalElements`, `totalPages`, `first`, `last`, `hasPrevious`, `hasNext`.
- `stats` — aggregate values across **all** matches, independent of the current page: `totalGames`, `wins`, `losses`, `winRate`, `totalPoints`, `distribution` (`[{ "tries": 1, "count": 2 }]` for wins).
- `matchHistory` — games on the requested page.

Example:

```json
{
  "username": "player1",
  "pagination": {
    "currentPage": 0,
    "pageSize": 10,
    "totalElements": 12,
    "totalPages": 2,
    "first": true,
    "last": false,
    "hasPrevious": false,
    "hasNext": true
  },
  "stats": {
    "totalGames": 12,
    "wins": 7,
    "losses": 5,
    "winRate": 58,
    "totalPoints": 3420,
    "distribution": [
      { "tries": 1, "count": 2 },
      { "tries": 3, "count": 5 }
    ]
  },
  "matchHistory": [
    {
      "id": "8f64c1f4-7f6a-4c6e-9d1e-2a8b1c3d4e5f",
      "word": "bombardeou",
      "points": 0,
      "status": "GIVE_UP",
      "tries": 0,
      "guesses": [],
      "playedIn": "2026-12-20T18:43:00",
      "mode": "FREE",
      "challengeDate": null,
      "challengeLength": null,
      "bonuses": [],
      "newAchievements": []
    }
  ]
}
```

`GameResponseDTO` fields: `id`, `word`, `points`, `status`, `tries`, `guesses`, `playedIn`, `mode`, `challengeDate`, `challengeLength`, `bonuses`, `newAchievements`.

#### `GET /user/account/history/{gameId}`

Returns full details for one match owned by the authenticated player.

- `guesses` contains each guess with its evaluated `letters` array (`CORRECT` / `PARTIAL_CORRECT` / `WRONG`).
- Returns `404` if the game does not exist or belongs to another player.

```json
{
  "id": "8f64c1f4-7f6a-4c6e-9d1e-2a8b1c3d4e5f",
  "word": "imaginarei",
  "status": "GIVE_UP",
  "tries": 1,
  "points": 0,
  "playedIn": "2026-12-20T18:43:00",
  "mode": "FREE",
  "challengeDate": null,
  "challengeLength": null,
  "guesses": [
    {
      "guess": "abacateiro",
      "letters": [
        "PARTIAL_CORRECT",
        "WRONG",
        "CORRECT",
        "WRONG",
        "WRONG",
        "WRONG",
        "PARTIAL_CORRECT",
        "PARTIAL_CORRECT",
        "PARTIAL_CORRECT",
        "WRONG"
      ]
    }
  ]
}
```

#### `GET /user/account/achievements`

Returns unlock status and progress for all achievements:

```json
{
  "unlockedCount": 2,
  "totalCount": 9,
  "achievements": [
    {
      "code": "FIRST_WIN",
      "unlocked": true,
      "unlockedAt": "2026-12-20T14:10:00",
      "progress": 1,
      "target": 1
    },
    {
      "code": "WINS_100",
      "unlocked": false,
      "unlockedAt": null,
      "progress": 7,
      "target": 100
    }
  ]
}
```

---

### Free play sessions

All endpoints require authentication.

#### `POST /game/start`

Starts a free game, or resumes the active free session if one exists.

Response (`GameSessionResponseDTO`):

```json
{
  "sessionId": "0f7d6f4e-8a4e-4a9d-9e1e-5b2a1c3d4e5f",
  "wordLength": 7,
  "attemptsTotal": 7,
  "guesses": [],
  "mode": "FREE",
  "challengeDate": null,
  "challengeLength": null
}
```

`guesses` is a list of `{ "guess": "string", "letters": ["CORRECT", "..."] }` for already submitted guesses.

#### `GET /game/active`

Returns the active free session, or `204 No Content` if there is none.

#### `GET /game/sessions/{sessionId}`

Returns a session owned by the current player. `404` if not found or owned by someone else.

#### `POST /game/sessions/{sessionId}/guess`

Request:

```json
{
  "guess": "abacateiro"
}
```

Response (`GuessResultDTO`):

```json
{
  "sessionId": "0f7d6f4e-8a4e-4a9d-9e1e-5b2a1c3d4e5f",
  "guess": "abacateiro",
  "letters": ["PARTIAL_CORRECT", "WRONG", "CORRECT", "WRONG"],
  "finished": false,
  "result": null
}
```

When `finished` is `true`, `result` contains the final `GameResponseDTO` with `bonuses` and `newAchievements`.

Errors: `400` invalid word/format, `404` session not found.

#### `POST /game/sessions/{sessionId}/give-up`

Finishes the session as `GIVE_UP` (0 points) and returns the final `GameResponseDTO` (revealing the word).

---

### Daily challenges

All endpoints require authentication.

#### `GET /game/daily`

Returns today's challenges for the current player:

```json
{
  "date": "2026-12-20",
  "challengeNumber": 1,
  "dailies": [
    {
      "length": 5,
      "state": "AVAILABLE",
      "sessionId": null,
      "result": null
    },
    {
      "length": 7,
      "state": "IN_PROGRESS",
      "sessionId": "0f7d6f4e-8a4e-4a9d-9e1e-5b2a1c3d4e5f",
      "result": null
    },
    {
      "length": 11,
      "state": "FINISHED",
      "sessionId": null,
      "result": { "id": "...", "word": "...", "points": 275, "...": "..." }
    }
  ],
  "bonuses": {
    "firstWinClaimed": true,
    "firstWinPoints": 100,
    "allDailiesClaimed": false,
    "allDailiesPoints": 150,
    "completedDailies": 1,
    "totalDailies": 4
  }
}
```

#### `POST /game/daily/{length}/start`

Starts or resumes today's daily challenge for the given length.

- `200` — `GameSessionResponseDTO`
- `404` — length not configured as a daily
- `409` — this daily was already played/finished today

The session's `mode` is `DAILY`; `challengeDate` and `challengeLength` are set. Guesses/give-up use the same `/game/sessions/{sessionId}/guess` and `/game/sessions/{sessionId}/give-up` endpoints.

---

### Guest play

Public endpoints — **no authentication required**. Sessions are in memory, expire after the guest TTL (24h by default) and never touch the database.

| Method | Path | Description |
|---|---|---|
| `POST` | `/game/guest/start` | Start a new guest free session |
| `GET` | `/game/guest/sessions/{sessionId}` | Resume/inspect a guest session |
| `POST` | `/game/guest/sessions/{sessionId}/guess` | Submit a guess (`{ "guess": "..." }`) |
| `POST` | `/game/guest/sessions/{sessionId}/give-up` | Give up and reveal the word |

Responses use the same DTOs as authenticated play, with:

- `mode`: `FREE`
- `points`: `0`
- `bonuses`: `[]`
- `newAchievements`: `[]`
- `404` for expired, finished or unknown guest sessions.

---

### Leaderboards

#### `GET /leaderboard` — authenticated

| Query param | Default | Accepted values |
|---|---|---|
| `period` | `today` | `today`, `week`, `all-time` / `alltime` (case-insensitive) |
| `board` | `combined` | `combined`, `free`, or a configured daily length (e.g. `5`, `7`, `11`, `13`) |
| `page` | `0` | `>= 0` |
| `size` | `10` | `1–50` |

Board behavior:

| Period | Board | Ranking |
|---|---|---|
| `today` | `combined` | Sum of today's dailies |
| `today` | `<length>` | Today's daily for that length |
| `today` | `free` | Best free game of the day per player, by normalized score |
| `week` | `combined` | Dailies from the last 7 days |
| `week` | `<length>` | That daily length over the last 7 days |
| `week` | `free` | Sum of each day's best free game over 7 days (max 700%) |
| `all-time` | `combined` | Total points including free play, dailies and bonuses |
| `all-time` | `free` | Total points from free play |

- Length boards are not allowed for `all-time`.
- `metric` in the response is `NORMALIZED` for `free` boards in `today`/`week`; otherwise `POINTS`.

Response:

```json
{
  "period": "TODAY",
  "board": "combined",
  "metric": "POINTS",
  "lengths": [5, 7, 11, 13],
  "pagination": {
    "currentPage": 0,
    "pageSize": 10,
    "totalElements": 4,
    "totalPages": 1,
    "first": true,
    "last": true,
    "hasPrevious": false,
    "hasNext": false
  },
  "entries": [
    {
      "position": 1,
      "playerName": "player1",
      "score": 1825,
      "points": 1825,
      "games": 4,
      "wins": 1,
      "winRate": 25
    }
  ],
  "currentPlayer": {
    "position": 1,
    "playerName": "player1",
    "score": 1825,
    "points": 1825,
    "games": 4,
    "wins": 1,
    "winRate": 25
  }
}
```

`currentPlayer` is the authenticated player's entry even when they are outside the current page (or `null` if not ranked).

---

### Achievements

The following codes are returned by `GET /user/account/achievements` and in `newAchievements` on game results:

| Code | Unlock condition |
|---|---|
| `FIRST_WIN` | Win 1 game |
| `FIRST_TRY_WIN` | Win a game on the first try |
| `STREAK_7` | Reach a 7-day win streak |
| `STREAK_30` | Reach a 30-day win streak |
| `ALL_LENGTHS_3_12` | Win at least once at every length from 3 to 12 |
| `LONG_WORD_12` | Win a word with 12+ letters |
| `WINS_100` | Win 100 games |
| `GAMES_500` | Play 500 games |
| `DAILIES_100` | Complete 100 daily challenges |

Achievements are evaluated server-side when a game finishes. Existing users are backfilled on startup via `AchievementBackfillRunner` when counters are missing.

---

## Database and migrations

Schema versioning is managed by **Flyway** (`src/main/resources/db/migration`):

| Migration | Contents |
|---|---|
| `V1__create_user_table.sql` | `users` |
| `V2__create_game_table.sql` | `games` |
| `V3__create_guesses_table.sql` | `guesses_table` |
| `V4__create_game_session_tables.sql` | `game_sessions`, `game_session_guesses` |
| `V5__create_daily_challenge_tables.sql` | multi-session support, modes, `daily_challenges`, `daily_bonuses`, unique partial indexes |
| `V6__add_normalized_score_and_leaderboard_indexes.sql` | `games.normalized_score` + leaderboard indexes |
| `V7__add_achievements.sql` | user achievement counters, `user_achievements` |

Core tables:

- `users` — account, role, total points and achievement counters.
- `games` — finished games (`word`, `points`, `normalized_score`, `status`, `tries`, `mode`, challenge fields, `played_in`).
- `guesses_table` — guesses submitted for a finished game.
- `game_sessions` / `game_session_guesses` — active authenticated free/daily sessions.
- `daily_challenges` — fixed word per `(challenge_date, word_length)`.
- `daily_bonuses` — idempotent daily bonus claims per player/date/type.
- `user_achievements` — unlocked achievements per user.

Guest sessions are **not** stored in the database.

---

## Project structure

```text
src/main/java/com/eriksgda/letterrip
├── configuration/       # Startup backfill runners
├── controllers/         # REST controllers (user, game, leaderboard, achievements)
├── exceptions/          # Domain exceptions mapped to HTTP statuses
├── infra/security/      # JWT token service, security filter and configuration
├── model/
│   ├── achievement/     # Achievement entities, codes and DTOs
│   ├── game/            # Game, session, daily challenge entities and game DTOs
│   ├── leaderboard/     # Leaderboard DTOs
│   └── user/            # User entity and user DTOs
├── repositories/        # Spring Data JPA repositories
└── services/
    ├── implementations/ # Business logic (games, guest sessions, users, leaderboards, achievements)
    ├── GameWordBank.java
    ├── GuessEvaluator.java
    └── GuestGameService.java
```

---

## Development

### Useful commands

```bash
# Run in development mode
./mvnw spring-boot:run

# Compile without tests
./mvnw -q -DskipTests compile

# Run tests
./mvnw test

# Build production jar
./mvnw clean package -DskipTests
```

### Notes

- The API is stateless; sessions are identified by token/session id, not HTTP sessions.
- `spring.jpa.show-sql=true` is enabled in the base properties for development visibility; the `prod` profile sets it to `false`.
- CORS allows `GET`, `POST`, `PATCH`, `DELETE`, `OPTIONS` for configured origins.
- Public routes are only `GET /health`, auth endpoints and `/game/guest/**`; `/error` is also allowed for framework error responses. Everything else requires authentication.

---

## Deployment (Railway, free)

The API runs on Railway Free with a Railway Postgres service in the same project. The frontend is hosted separately as a static site. Railway builds the app with Railpack, so the repository `Dockerfile` is not used and no Railway config file is committed. The service listens on the `PORT` Railway injects and keeps the JVM default memory settings.

### Required environment variables

| Variable | Value |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `JWT_SECRET` | Required in `prod`; startup fails if missing, blank or left at the default value. |
| `PG_HOST` | PostgreSQL host (can reference the Railway Postgres service). |
| `PG_PORT` | PostgreSQL port. |
| `PG_DATABASE` | Database name. |
| `DATABASE_USERNAME` | Database user. |
| `DATABASE_PASSWORD` | Database password. |
| `CORS_ALLOWED_ORIGINS` | Comma-separated allowed origins; set it to the deployed frontend URL. |
| `PORT` | Optional. Defaults to `8080`. Railway injects it automatically. |

### Health check

`GET /health` returns `200` with body `ok` without authentication and without touching the database. Use `/health` as the Railway health check path. Protected routes still return `401` without a token (for example `GET /game/active`). SQL logging is disabled in `prod` (`spring.jpa.show-sql=false`).

### Deploy steps

1. Create a Railway project from the GitHub repository `eriksgda/letter-rip-api`, branch `main`. Railway builds with Railpack and starts the app.
2. Add a Postgres service in the same project.
3. Set the API service variables from the table above, referencing the Postgres service variables for the `PG_*` and `DATABASE_*` values.
4. Generate a public domain for the API service.
5. Set the health check path to `/health`.
6. After the frontend is deployed, set `CORS_ALLOWED_ORIGINS` to its URL.
7. Verify:
   - `GET https://<domain>/health` returns `200` and `ok`.
   - `GET https://<domain>/game/active` returns `401` without a token.
   - `POST https://<domain>/game/guest/start` returns `200`.

### Free plan limits

- Services sleep after 5–10 minutes idle and cold-start on the next request.
- 0.5 GB RAM per service. The first deploy used about 390 MiB with JVM defaults; `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=40` can be set as a variable if memory ever gets tight.
- $5 monthly credit. If it runs out, services pause until the next billing cycle.
- Guest sessions are kept in memory and reset or get lost when the service sleeps or restarts.
- Low traffic should fit the credit; it is not guaranteed under load.

---

## Related repositories

- Frontend: [letter-rip-web](https://github.com/eriksgda/letter-rip-web)

---

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
