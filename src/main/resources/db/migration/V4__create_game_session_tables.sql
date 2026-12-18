CREATE TABLE game_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    word VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE game_session_guesses (
    session_id UUID NOT NULL,
    guess_index INT NOT NULL,
    guess VARCHAR(255) NOT NULL,
    PRIMARY KEY (session_id, guess_index),
    FOREIGN KEY (session_id) REFERENCES game_sessions(id) ON DELETE CASCADE
);
