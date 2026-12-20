-- Store the normalized skill score (0-10000) used by free-play leaderboards.
ALTER TABLE games
    ADD COLUMN normalized_score INT NOT NULL DEFAULT 0;

UPDATE games
SET normalized_score = LEAST(10000, GREATEST(0, ROUND(
        points::numeric * 10000 / (
            125 * char_length(word) - 75 +
            CASE WHEN char_length(word) < 4 OR char_length(word) > 12 THEN 300 ELSE 0 END
        )
    )))::int;

CREATE INDEX idx_games_mode_played_in ON games (mode, played_in);
CREATE INDEX idx_games_mode_challenge_date_length ON games (mode, challenge_date, challenge_length);
