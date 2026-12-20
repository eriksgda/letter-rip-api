package com.eriksgda.letterrip.model.game.dto;

import java.util.UUID;

public record DailyChallengeDTO(
        Integer length,
        DailyState state,
        UUID sessionId,
        GameResponseDTO result
) {
}
