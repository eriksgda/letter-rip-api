package com.eriksgda.letterrip.model.game.dto;

import java.time.LocalDateTime;
import java.util.List;

public record GameMatchDTO(
        String word,
        GameStatus status,
        Integer tries,
        List<String> guesses,
        LocalDateTime playedIn
) {
}
