-- Allow multiple active sessions per player (one free + one per daily length).
ALTER TABLE game_sessions DROP CONSTRAINT game_sessions_user_id_key;

ALTER TABLE game_sessions
    ADD COLUMN mode VARCHAR(10) NOT NULL DEFAULT 'FREE',
    ADD COLUMN challenge_date DATE,
    ADD COLUMN challenge_length INT;

CREATE UNIQUE INDEX uq_game_sessions_free_player
    ON game_sessions (user_id)
    WHERE mode = 'FREE';

CREATE UNIQUE INDEX uq_game_sessions_daily_player
    ON game_sessions (user_id, challenge_date, challenge_length)
    WHERE mode = 'DAILY';

CREATE INDEX idx_game_sessions_player ON game_sessions (user_id);

ALTER TABLE games
    ADD COLUMN mode VARCHAR(10) NOT NULL DEFAULT 'FREE',
    ADD COLUMN challenge_date DATE,
    ADD COLUMN challenge_length INT;

CREATE UNIQUE INDEX uq_games_daily_player
    ON games (player_id, challenge_date, challenge_length)
    WHERE mode = 'DAILY';

CREATE INDEX idx_games_player_mode_date ON games (player_id, mode, challenge_date);

CREATE TABLE daily_challenges (
    id UUID PRIMARY KEY,
    challenge_date DATE NOT NULL,
    word_length INT NOT NULL,
    word VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_daily_challenges_date_length UNIQUE (challenge_date, word_length)
);

CREATE TABLE daily_bonuses (
    id UUID PRIMARY KEY,
    player_id UUID NOT NULL,
    bonus_date DATE NOT NULL,
    bonus_type VARCHAR(32) NOT NULL,
    points BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_daily_bonuses_player_date_type UNIQUE (player_id, bonus_date, bonus_type),
    FOREIGN KEY (player_id) REFERENCES users(id) ON DELETE CASCADE
);
