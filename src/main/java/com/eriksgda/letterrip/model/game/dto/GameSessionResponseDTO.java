package com.eriksgda.letterrip.model.game.dto;

import com.eriksgda.letterrip.model.game.GameMode;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record GameSessionResponseDTO(
        UUID sessionId,
        Integer wordLength,
        Integer attemptsTotal,
        List<SubmittedGuessDTO> guesses,
        GameMode mode,
        LocalDate challengeDate,
        Integer challengeLength
) {
}
