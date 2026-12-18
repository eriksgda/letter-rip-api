package com.eriksgda.letterrip.model.game.dto;

import java.util.List;
import java.util.UUID;

public record GameSessionResponseDTO(
        UUID sessionId,
        Integer wordLength,
        Integer attemptsTotal,
        List<SubmittedGuessDTO> guesses
) {
}
