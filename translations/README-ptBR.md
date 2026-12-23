# Letter Rip — API

![status](https://img.shields.io/badge/status-em%20desenvolvimento-orange)
[![English](https://img.shields.io/badge/lang-en-blue?style=flat-square)](../README.md)
![license](https://img.shields.io/badge/license-MIT-blue)

API REST do **Letter Rip**, um jogo de adivinhação de palavras em português com múltiplos tamanhos, inspirado no [Termo](https://term.ooo/). O backend é construído com **Spring Boot**, persiste contas e dados de jogo em **PostgreSQL** e concentra todas as regras: escolha de palavras, avaliação de palpites, sessões, pontuação, desafios diários, rankings, conquistas, histórico de partidas e modo convidado.

A API é stateless: requisições autenticadas usam tokens JWT de acesso e refresh, enquanto o estado dos jogos fica no servidor.

---

## Índice

- [Funcionalidades](#funcionalidades)
- [Tecnologias](#tecnologias)
- [Requisitos](#requisitos)
- [Como executar](#como-executar)
- [Configuração](#configuração)
- [Regras do jogo e pontuação](#regras-do-jogo-e-pontuação)
- [Convenções da API](#convenções-da-api)
- [Referência da API](#referência-da-api)
  - [Verificação de saúde](#verificação-de-saúde)
  - [Autenticação](#autenticação)
  - [Conta](#conta)
  - [Sessões de jogo livre](#sessões-de-jogo-livre)
  - [Desafios diários](#desafios-diários)
  - [Modo convidado](#modo-convidado)
  - [Rankings](#rankings)
  - [Conquistas](#conquistas)
- [Banco de dados e migrações](#banco-de-dados-e-migrações)
- [Estrutura do projeto](#estrutura-do-projeto)
- [Desenvolvimento](#desenvolvimento)
- [Implantação (Railway, grátis)](#implantação-railway-grátis)
- [Repositórios relacionados](#repositórios-relacionados)
- [Licença](#licença)

---

## Funcionalidades

- **Contas e autenticação JWT** — cadastro, login, refresh token, atualização de perfil e exclusão de conta.
- **Jogo livre** — palavra secreta aleatória do dicionário completo; tentativas iguais ao tamanho da palavra. A sessão livre ativa é preservada até terminar ou desistir.
- **Desafios diários** — vários desafios de tamanhos fixos por dia (`5`, `7`, `11`, `13` por padrão), com as mesmas palavras para todos, além de bônus diários.
- **Modo convidado** — jogo livre sem conta por sessões públicas em memória. Partidas de convidado não geram histórico, pontos, conquistas nem entram em rankings.
- **Jogo autoritativo no servidor** — a palavra secreta não é enviada durante a partida; o servidor valida e avalia cada palpite.
- **Histórico de partidas** — histórico paginado com estatísticas agregadas e distribuição de tentativas, além dos detalhes de uma partida com avaliação colorida de cada palpite.
- **Rankings** — quadros de hoje / últimos 7 dias / todos os tempos para desafios diários, jogo livre e combinado, com paginação e pontuação normalizada de habilidade.
- **Conquistas** — nove conquistas com acompanhamento de progresso, retornadas ao finalizar partidas.
- **Listas de palavras em português (pt-BR)** — acentos são ignorados na entrada; palpites usam apenas `a-z`.

---

## Tecnologias

| Tecnologia | Versão / finalidade |
|---|---|
| Java | 21 |
| Spring Boot | 3.3.4 |
| Spring Web | Controllers REST |
| Spring Data JPA / Hibernate | Persistência |
| Spring Security | Autenticação stateless com JWT |
| Auth0 Java JWT | Tokens de acesso e refresh |
| PostgreSQL | 16 (Docker Compose) |
| Flyway | Migrações do banco |
| Lombok | Redução de boilerplate nas entidades |
| Maven | Build (wrapper incluído) |

---

## Requisitos

- **Java 21+**
- **Maven 3.8+** (ou use o `./mvnw` incluído)
- **Docker** com Compose (para o container PostgreSQL)
- Não é necessário ter PostgreSQL instalado localmente ao usar o Compose.

---

## Como executar

### 1. Clone o repositório

```bash
git clone https://github.com/eriksgda/letter-rip-api.git
cd letter-rip-api
```

### 2. Inicie o PostgreSQL

```bash
docker compose up -d
```

O container expõe o PostgreSQL em `localhost:5432` com:

- banco: `letter_rip`
- usuário: `admin`
- senha: `admin`

Esses padrões correspondem ao profile `dev` do Spring.

### 3. Execute a API

```bash
./mvnw spring-boot:run
```

Ou gere e execute o jar:

```bash
./mvnw clean package -DskipTests
java -jar target/letter-rip-api-0.0.1-SNAPSHOT.jar
```

As migrações Flyway são executadas automaticamente na inicialização.

### 4. Verifique

A API fica disponível em **http://localhost:8080**.

Um endpoint protegido deve retornar `401` sem token:

```bash
curl -i http://localhost:8080/game/active
```

O modo convidado pode ser testado imediatamente:

```bash
curl -X POST http://localhost:8080/game/guest/start
```

---

## Configuração

As propriedades principais ficam em `src/main/resources/application.properties`.

### Variáveis de ambiente

| Variável | Padrão | Descrição |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` | Profile ativo. Use `prod` para as variáveis de banco de produção. |
| `PORT` | `8080` | Porta HTTP em que a API escuta. O Railway injeta automaticamente. |
| `JWT_SECRET` | `default-dev-key` | Segredo HMAC dos tokens. **Obrigatório em `prod`; a inicialização falha se estiver ausente ou com o valor padrão.** |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` | Origens permitidas, separadas por vírgula. |
| `DAILY_CHALLENGE_LENGTHS` | `5,7,11,13` | Tamanhos dos desafios diários. Precisam existir no arquivo de palavras diárias. |
| `DAILY_CHALLENGE_ZONE` | `America/Sao_Paulo` | Fuso usado para “hoje”, sequências e virada diária. |
| `DAILY_CHALLENGE_START_DATE` | `2026-12-20` | Data usada como dia #1 dos desafios. |
| `API_GAME_GUEST_TTL_HOURS` | `24` | Tempo de vida das sessões de convidado em horas. |

### Datasource por profile

**`dev`** (`application-dev.properties`):

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/letter_rip
spring.datasource.username=admin
spring.datasource.password=admin
```

**`prod`** (`application-prod.properties`):

| Variável | Descrição |
|---|---|
| `PG_HOST` | Host do PostgreSQL |
| `PG_PORT` | Porta do PostgreSQL |
| `PG_DATABASE` | Nome do banco |
| `DATABASE_USERNAME` | Usuário do banco |
| `DATABASE_PASSWORD` | Senha do banco |

### Arquivos de palavras

As listas são carregadas do classpath na inicialização:

- `src/main/resources/db_words.txt` — dicionário completo usado no jogo livre e no modo convidado.
- `src/main/resources/daily_words_pt.txt` — pool curado usado para gerar os desafios diários.

Arquivos inválidos/vazios ou pools diários ausentes impedem a inicialização.

---

## Regras do jogo e pontuação

### Palpites

- O jogador tem **tantas tentativas quantas forem as letras da palavra**.
- A partida termina em acerto (`WIN`), ao esgotar as tentativas (`DEFEAT`) ou ao desistir (`GIVE_UP`).
- A avaliação retorna um estado por letra:

| Estado | Significado |
|---|---|
| `CORRECT` | Letra certa na posição certa |
| `PARTIAL_CORRECT` | A letra existe na palavra, mas em outra posição |
| `WRONG` | A letra não está no restante da palavra |

- Palpites usam apenas `a-z`, sem acentos ou espaços, e precisam existir no dicionário.

### Jogo livre

- `POST /game/start` cria uma sessão livre com uma palavra aleatória do dicionário completo.
- Se já existir sessão livre ativa, a API retorna essa mesma sessão em vez de resetar a palavra. Isso evita trocar palavra/tamanho saindo e começando de novo.
- Uma nova palavra livre só é sorteada depois que a sessão anterior termina ou é abandonada.

### Modo convidado

- Sessões de convidado ficam **em memória**, identificadas por um UUID.
- O TTL padrão é de **24 horas** desde o último acesso; sessões expiradas/finalizadas retornam `404`.
- O modo convidado usa o mesmo dicionário e as mesmas regras de avaliação do jogo livre, mas:
  - resultados têm `points = 0`;
  - nada é gravado em `games`, `game_sessions`, `user_achievements` ou rankings;
  - não há bônus, histórico, sequência nem conquistas.
- Os dados de convidado são perdidos quando a API reinicia.

### Desafios diários

- Os tamanhos vêm de `DAILY_CHALLENGE_LENGTHS` (padrão `5,7,11,13`).
- As palavras são determinísticas por data/tamanho, geradas do pool curado usando `DAILY_CHALLENGE_START_DATE` e o fuso configurado.
- Cada jogador tem **uma tentativa por tamanho diário por dia**; desistir conta como ter jogado aquele diário.
- As sessões diárias são separadas da sessão livre ativa e entre si.
- Os bônus diários são idempotentes, uma vez por jogador por dia:
  - **Primeira vitória do dia**: `+100` pontos (qualquer modo, ao vencer).
  - **Todos os diários concluídos**: `+150` pontos (ao concluir todos os tamanhos diários configurados no dia com `WIN` ou `DEFEAT`; `GIVE_UP` não conta para o conjunto).
- Os bônus entram apenas em `totalPoints`; **não** entram nos pontos de partida dos rankings diários/semanais.

### Pontos da partida

- Desistir (`GIVE_UP`) sempre vale `0` pontos e `normalizedScore = 0`, no jogo livre e nos desafios diários.
- Esgotar as tentativas (`DEFEAT`) mantém os pontos base.
- Para uma palavra de tamanho `L` e `tries` tentativas (`guessesLength = L`):

```text
se GIVE_UP:
    points = 0
senão:
    base = L * 25
    difficultyBonus = 300 se L < 4 ou L > 12, senão 0
    points = base + difficultyBonus

    se WIN:
        points += base
        remaining = L - tries
        se remaining > 0:
            points += round(base * (remaining / L) * 3)
```

### Pontuação normalizada de habilidade

Cada partida salva também um `normalizedScore` inteiro de `0` a `10000`:

```text
maxPoints = pontos de uma vitória na primeira tentativa para aquele tamanho
normalizedScore = clamp(round(points * 10000 / maxPoints), 0, 10000)
```

Uma vitória na primeira tentativa em qualquer tamanho vale `10000` (100%). Uma partida com `GIVE_UP` vale `0` pontos, então sua pontuação normalizada é `0`. Os rankings de jogo livre de hoje/semana usam essa métrica.

---

## Convenções da API

- URL base: `http://localhost:8080`
- Os caminhos abaixo são relativos à URL base (sem prefixo `/api`).
- Corpos JSON; envie `Content-Type: application/json`.
- Endpoints protegidos exigem:

```http
Authorization: Bearer <access_token>
```

- Apenas tokens de acesso (`type=access`) autenticam endpoints protegidos. Refresh tokens (`type=refresh`) são aceitos somente em `POST /user/auth/refresh` e retornam `401` em qualquer outro endpoint.
- Respostas de sucesso usam `200 OK`, salvo indicação contrária.
- Respostas de erro mantêm o mesmo formato de corpo com mensagem simples.
- Erros comuns:
  - `400` — corpo inválido (JSON malformado, corpo ausente ou falha de validação), palpite inválido, parâmetros inválidos de paginação/ranking, usuário já existente (incluindo usuário duplicado na atualização), dados inválidos.
  - `401` — token de acesso ausente/inválido/expirado, refresh token usado como token de acesso ou credenciais inválidas.
  - `404` — sessão, partida, desafio diário, usuário ou caminho desconhecido não encontrado.
  - `405` — método HTTP não suportado.
  - `409` — desafio diário já jogado.
  - `415` — tipo de mídia não suportado.
  - `500` — erro inesperado no servidor (mensagem genérica; detalhes ficam nos logs do servidor).
- Datas/horas em ISO-8601 (ex.: `2026-12-20T15:30:00`); datas diárias usam o fuso configurado do jogo.

### Enums principais

- `GameMode`: `FREE`, `DAILY`
- `GameStatus`: `WIN`, `DEFEAT`, `GIVE_UP`
- `GuessLetterState`: `CORRECT`, `PARTIAL_CORRECT`, `WRONG`
- `DailyState`: `AVAILABLE`, `IN_PROGRESS`, `FINISHED`
- `LeaderboardPeriod`: `TODAY`, `WEEK`, `ALL_TIME`
- `LeaderboardMetric`: `POINTS`, `NORMALIZED`

---

## Referência da API

### Verificação de saúde

#### `GET /health`

Endpoint público (não exige token). Retorna `200 OK` com o corpo em texto simples `ok`. Não acessa o banco de dados, então continua respondendo enquanto o banco acorda. Outros métodos HTTP em `/health` exigem autenticação.

---

### Autenticação

Endpoints públicos (não exigem token).

#### `POST /user/auth/register`

Cria a conta e retorna os tokens imediatamente.

Requisição:

```json
{
  "username": "player1",
  "password": "password123"
}
```

Resposta:

```json
{
  "access_token": "eyJhbGciOiJIUzI1NiIsIn...",
  "refresh_token": "eyJhbGciOiJIUzI1NiIsIn..."
}
```

Erros: `400` se o usuário já existir ou a entrada for inválida (usuário `3–12` caracteres, senha `6–80` caracteres).

#### `POST /user/auth/login`

Requisição:

```json
{
  "username": "player1",
  "password": "password123"
}
```

Resposta:

```json
{
  "access_token": "eyJhbGciOiJIUzI1NiIsIn...",
  "refresh_token": "eyJhbGciOiJIUzI1NiIsIn..."
}
```

Erros: `401` para credenciais inválidas, `400` para entrada inválida (usuário `3–12` caracteres, senha `6–80` caracteres).

#### `POST /user/auth/refresh`

Troca um refresh token válido por um novo par de tokens.

Requisição:

```json
{
  "refresh_token": "eyJhbGciOiJIUzI1NiIsIn..."
}
```

Resposta: mesmo formato do login (`access_token`, `refresh_token`).

Erros: `401` refresh token inválido, `404` usuário não existe mais.

---

### Conta

Todos os endpoints abaixo exigem `Authorization: Bearer <access_token>`.

#### `GET /user/account/status`

Retorna estatísticas e sequência do jogador.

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

Atualiza usuário e senha e retorna novos tokens. Validação da API: usuário `3–12` caracteres, senha `6–80` caracteres (o cliente web exige pelo menos `6` caracteres, com `6–12` nas configurações da conta). Manter o mesmo usuário é permitido; usar um usuário que pertence a outro jogador retorna `400`.

Requisição:

```json
{
  "newUsername": "newName",
  "newPassword": "newPassword123"
}
```

Resposta:

```json
{
  "message": "User updated successfully.",
  "token": "eyJhbGciOiJIUzI1NiIsIn...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsIn..."
}
```

#### `DELETE /user/account/delete`

Exclui a conta e remove em cascata partidas, sessões, bônus e conquistas.

```json
{
  "message": "User deleted successfully."
}
```

#### `GET /user/account/history?page=0&size=10`

Histórico paginado, do mais recente para o mais antigo.

| Parâmetro | Padrão | Regras |
|---|---|---|
| `page` | `0` | Deve ser `>= 0` |
| `size` | `10` | `1–50` |

A resposta inclui:

- `pagination` — `currentPage`, `pageSize`, `totalElements`, `totalPages`, `first`, `last`, `hasPrevious`, `hasNext`.
- `stats` — agregados de **todas** as partidas, independentes da página atual: `totalGames`, `wins`, `losses`, `winRate`, `totalPoints`, `distribution` (`[{ "tries": 1, "count": 2 }]` para vitórias).
- `matchHistory` — partidas da página solicitada.

Exemplo:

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

Campos de `GameResponseDTO`: `id`, `word`, `points`, `status`, `tries`, `guesses`, `playedIn`, `mode`, `challengeDate`, `challengeLength`, `bonuses`, `newAchievements`.

#### `GET /user/account/history/{gameId}`

Retorna os detalhes completos de uma partida do jogador autenticado.

- `guesses` contém cada palpite com o array `letters` avaliado (`CORRECT` / `PARTIAL_CORRECT` / `WRONG`).
- Retorna `404` se a partida não existir ou pertencer a outro jogador.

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

Retorna status de desbloqueio e progresso de todas as conquistas:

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

### Sessões de jogo livre

Todos os endpoints exigem autenticação.

#### `POST /game/start`

Inicia um jogo livre ou retoma a sessão livre ativa, se existir.

Resposta (`GameSessionResponseDTO`):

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

`guesses` é uma lista de `{ "guess": "string", "letters": ["CORRECT", "..."] }` com palpites já enviados.

#### `GET /game/active`

Retorna a sessão livre ativa ou `204 No Content` se não houver.

#### `GET /game/sessions/{sessionId}`

Retorna uma sessão do jogador atual. `404` se não existir ou pertencer a outro jogador.

#### `POST /game/sessions/{sessionId}/guess`

Requisição:

```json
{
  "guess": "abacateiro"
}
```

Resposta (`GuessResultDTO`):

```json
{
  "sessionId": "0f7d6f4e-8a4e-4a9d-9e1e-5b2a1c3d4e5f",
  "guess": "abacateiro",
  "letters": ["PARTIAL_CORRECT", "WRONG", "CORRECT", "WRONG"],
  "finished": false,
  "result": null
}
```

Quando `finished` é `true`, `result` traz o `GameResponseDTO` final com `bonuses` e `newAchievements`.

Erros: `400` palavra/formato inválido, `404` sessão não encontrada.

#### `POST /game/sessions/{sessionId}/give-up`

Finaliza a sessão como `GIVE_UP` (0 pontos) e retorna o `GameResponseDTO` final (revelando a palavra).

---

### Desafios diários

Todos os endpoints exigem autenticação.

#### `GET /game/daily`

Retorna os desafios de hoje para o jogador atual:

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

Inicia ou retoma o desafio diário de hoje para o tamanho informado.

- `200` — `GameSessionResponseDTO`
- `404` — tamanho não configurado como diário
- `409` — este diário já foi jogado/finalizado hoje

A sessão tem `mode = DAILY`, com `challengeDate` e `challengeLength` preenchidos. Palpites e desistência usam os mesmos endpoints `/game/sessions/{sessionId}/guess` e `/game/sessions/{sessionId}/give-up`.

---

### Modo convidado

Endpoints públicos — **não exigem autenticação**. As sessões ficam em memória, expiram após o TTL de convidado (24h por padrão) e nunca gravam no banco.

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/game/guest/start` | Inicia nova sessão livre de convidado |
| `GET` | `/game/guest/sessions/{sessionId}` | Retoma/consulta sessão de convidado |
| `POST` | `/game/guest/sessions/{sessionId}/guess` | Envia palpite (`{ "guess": "..." }`) |
| `POST` | `/game/guest/sessions/{sessionId}/give-up` | Desiste e revela a palavra |

As respostas usam os mesmos DTOs do jogo autenticado, com:

- `mode`: `FREE`
- `points`: `0`
- `bonuses`: `[]`
- `newAchievements`: `[]`
- `404` para sessões expiradas, finalizadas ou desconhecidas.

---

### Rankings

#### `GET /leaderboard` — autenticado

| Parâmetro | Padrão | Valores aceitos |
|---|---|---|
| `period` | `today` | `today`, `week`, `all-time` / `alltime` (sem diferenciar maiúsculas) |
| `board` | `combined` | `combined`, `free` ou um tamanho diário configurado (ex.: `5`, `7`, `11`, `13`) |
| `page` | `0` | `>= 0` |
| `size` | `10` | `1–50` |

Comportamento dos quadros:

| Período | Quadro | Ranking |
|---|---|---|
| `today` | `combined` | Soma dos diários de hoje |
| `today` | `<tamanho>` | Diário de hoje daquele tamanho |
| `today` | `free` | Melhor jogo livre do dia por jogador, por pontuação normalizada |
| `week` | `combined` | Diários dos últimos 7 dias |
| `week` | `<tamanho>` | Aquele tamanho diário nos últimos 7 dias |
| `week` | `free` | Soma do melhor jogo livre de cada dia nos últimos 7 dias (máx. 700%) |
| `all-time` | `combined` | Pontos totais incluindo jogo livre, diários e bônus |
| `all-time` | `free` | Pontos totais do jogo livre |

- Quadros por tamanho não são permitidos em `all-time`.
- `metric` na resposta é `NORMALIZED` para quadros `free` em `today`/`week`; nos demais é `POINTS`.

Resposta:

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

`currentPlayer` é a entrada do jogador autenticado mesmo fora da página atual (ou `null` se não estiver ranqueado).

---

### Conquistas

Os códigos abaixo aparecem em `GET /user/account/achievements` e em `newAchievements` nos resultados de partida:

| Código | Condição de desbloqueio |
|---|---|
| `FIRST_WIN` | Vencer 1 partida |
| `FIRST_TRY_WIN` | Vencer na primeira tentativa |
| `STREAK_7` | Alcançar sequência de 7 dias de vitórias |
| `STREAK_30` | Alcançar sequência de 30 dias de vitórias |
| `ALL_LENGTHS_3_12` | Vencer pelo menos uma vez em cada tamanho de 3 a 12 |
| `LONG_WORD_12` | Vencer com 12+ letras |
| `WINS_100` | Vencer 100 partidas |
| `GAMES_500` | Jogar 500 partidas |
| `DAILIES_100` | Concluir 100 desafios diários |

As conquistas são avaliadas no servidor ao finalizar partidas. Usuários existentes recebem backfill na inicialização via `AchievementBackfillRunner` quando os contadores estão ausentes.

---

## Banco de dados e migrações

O versionamento do schema é feito com **Flyway** (`src/main/resources/db/migration`):

| Migração | Conteúdo |
|---|---|
| `V1__create_user_table.sql` | `users` |
| `V2__create_game_table.sql` | `games` |
| `V3__create_guesses_table.sql` | `guesses_table` |
| `V4__create_game_session_tables.sql` | `game_sessions`, `game_session_guesses` |
| `V5__create_daily_challenge_tables.sql` | suporte a múltiplas sessões, modos, `daily_challenges`, `daily_bonuses`, índices únicos parciais |
| `V6__add_normalized_score_and_leaderboard_indexes.sql` | `games.normalized_score` + índices de ranking |
| `V7__add_achievements.sql` | contadores de conquistas do usuário, `user_achievements` |

Tabelas principais:

- `users` — conta, role, pontos totais e contadores de conquistas.
- `games` — partidas finalizadas (`word`, `points`, `normalized_score`, `status`, `tries`, `mode`, campos de desafio, `played_in`).
- `guesses_table` — palpites enviados em uma partida finalizada.
- `game_sessions` / `game_session_guesses` — sessões ativas autenticadas de jogo livre/diário.
- `daily_challenges` — palavra fixa por `(challenge_date, word_length)`.
- `daily_bonuses` — resgates idempotentes de bônus por jogador/data/tipo.
- `user_achievements` — conquistas desbloqueadas por usuário.

Sessões de convidado **não** são armazenadas no banco.

---

## Estrutura do projeto

```text
src/main/java/com/eriksgda/letterrip
├── configuration/       # Runners de backfill na inicialização
├── controllers/         # Controllers REST (user, game, leaderboard, achievements)
├── exceptions/          # Exceções de domínio mapeadas para status HTTP
├── infra/security/      # Serviço de token JWT, filtro e configuração de segurança
├── model/
│   ├── achievement/     # Entidades, códigos e DTOs de conquistas
│   ├── game/            # Entidades de partida, sessão, desafio diário e DTOs
│   ├── leaderboard/     # DTOs de ranking
│   └── user/            # Entidade User e DTOs de usuário
├── repositories/        # Repositórios Spring Data JPA
└── services/
    ├── implementations/ # Regras de negócio (jogos, convidado, usuários, rankings, conquistas)
    ├── GameWordBank.java
    ├── GuessEvaluator.java
    └── GuestGameService.java
```

---

## Desenvolvimento

### Comandos úteis

```bash
# Executar em desenvolvimento
./mvnw spring-boot:run

# Compilar sem testes
./mvnw -q -DskipTests compile

# Executar testes
./mvnw test

# Gerar jar de produção
./mvnw clean package -DskipTests
```

### Observações

- A API é stateless; sessões são identificadas por token/id de sessão, não por sessão HTTP.
- `spring.jpa.show-sql=true` está habilitado nas propriedades base para desenvolvimento; o profile `prod` define `false`.
- O CORS permite `GET`, `POST`, `PATCH`, `DELETE`, `OPTIONS` para as origens configuradas.
- As únicas rotas públicas são `GET /health`, os endpoints de autenticação e `/game/guest/**`; `/error` também é permitido para respostas de erro do framework. Todo o restante exige autenticação.

---

## Implantação (Railway, grátis)

A API roda no Railway Free com um serviço Postgres do Railway no mesmo projeto. O frontend é hospedado separadamente como site estático. O Railway faz o build com Railpack, então o `Dockerfile` do repositório não é usado e nenhum arquivo de configuração do Railway é commitado. O serviço escuta na porta `PORT` injetada pelo Railway e mantém as configurações padrão de memória da JVM.

### Variáveis de ambiente obrigatórias

| Variável | Valor |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `JWT_SECRET` | Obrigatório em `prod`; a inicialização falha se estiver ausente, em branco ou com o valor padrão. |
| `PG_HOST` | Host do PostgreSQL (pode referenciar o serviço Postgres do Railway). |
| `PG_PORT` | Porta do PostgreSQL. |
| `PG_DATABASE` | Nome do banco. |
| `DATABASE_USERNAME` | Usuário do banco. |
| `DATABASE_PASSWORD` | Senha do banco. |
| `CORS_ALLOWED_ORIGINS` | Origens permitidas, separadas por vírgula; defina a URL do frontend publicado. |
| `PORT` | Opcional. Padrão `8080`. O Railway injeta automaticamente. |

### Verificação de saúde

`GET /health` retorna `200` com corpo `ok` sem autenticação e sem acessar o banco de dados. Use `/health` como caminho de health check no Railway. As rotas protegidas continuam retornando `401` sem token (por exemplo `GET /game/active`). O log de SQL fica desligado em `prod` (`spring.jpa.show-sql=false`).

### Passos de implantação

1. Crie um projeto no Railway a partir do repositório do GitHub `eriksgda/letter-rip-api`, branch `main`. O Railway faz o build com Railpack e inicia a aplicação.
2. Adicione um serviço Postgres no mesmo projeto.
3. Defina as variáveis do serviço da API conforme a tabela acima, referenciando as variáveis do serviço Postgres nos valores `PG_*` e `DATABASE_*`.
4. Gere um domínio público para o serviço da API.
5. Defina o caminho de health check como `/health`.
6. Depois de publicar o frontend, defina `CORS_ALLOWED_ORIGINS` com a URL dele.
7. Verifique:
   - `GET https://<domínio>/health` retorna `200` e `ok`.
   - `GET https://<domínio>/game/active` retorna `401` sem token.
   - `POST https://<domínio>/game/guest/start` retorna `200`.

### Limites do plano grátis

- Os serviços dormem após 5–10 minutos ociosos e fazem cold start na próxima requisição.
- 0,5 GB de RAM por serviço. O primeiro deploy usou cerca de 390 MiB com os padrões da JVM; `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=40` pode ser definido como variável se a memória ficar apertada.
- Crédito mensal de $5. Se acabar, os serviços pausam até o próximo ciclo de cobrança.
- As sessões de convidado ficam em memória e são zeradas ou perdidas quando o serviço dorme ou reinicia.
- Pouco tráfego deve caber no crédito; não há garantia sob carga.

---

## Repositórios relacionados

- Frontend: [letter-rip-web](https://github.com/eriksgda/letter-rip-web)

---

## Licença

Este projeto está licenciado sob a licença MIT — veja o arquivo [LICENSE](../LICENSE) para detalhes.
