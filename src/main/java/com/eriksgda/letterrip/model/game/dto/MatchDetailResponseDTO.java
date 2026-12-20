package com.eriksgda.letterrip.model.game.dto;

import com.eriksgda.letterrip.model.game.GameMode;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record MatchDetailResponseDTO(
        UUID id,
        String word,
        GameStatus status,
        Integer tries,
        Long points,
        LocalDateTime playedIn,
        GameMode mode,
        LocalDate challengeDate,
        Integer challengeLength,
        List<SubmittedGuessDTO> guesses
) {
}
