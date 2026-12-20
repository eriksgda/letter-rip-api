package com.eriksgda.letterrip.model.game.dto;

import com.eriksgda.letterrip.model.game.DailyBonusType;

public record DailyBonusAwardDTO(
        DailyBonusType type,
        Long points
) {
}
