ALTER TABLE users
    ADD COLUMN wins_count BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN first_try_wins_count BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN games_count BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN dailies_count BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN longest_streak INT NOT NULL DEFAULT 0,
    ADD COLUMN max_word_length_won INT NOT NULL DEFAULT 0,
    ADD COLUMN won_lengths_mask INT NOT NULL DEFAULT 0;

CREATE TABLE user_achievements (
    user_id UUID NOT NULL,
    code VARCHAR(40) NOT NULL,
    unlocked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, code),
    CONSTRAINT fk_user_achievements_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
