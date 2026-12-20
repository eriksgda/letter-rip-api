package com.eriksgda.letterrip.model.game.dto;

import java.time.LocalDate;
import java.util.List;

public record DailyOverviewDTO(
        LocalDate date,
        Long challengeNumber,
        List<DailyChallengeDTO> dailies,
        DailyBonusesDTO bonuses
) {
}
