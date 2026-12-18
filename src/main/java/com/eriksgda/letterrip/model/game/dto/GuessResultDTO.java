package com.eriksgda.letterrip.model.game.dto;

import java.util.List;
import java.util.UUID;

public record GuessResultDTO(
        UUID sessionId,
        String guess,
        List<GuessLetterState> letters,
        boolean finished,
        GameResponseDTO result
) {
}
