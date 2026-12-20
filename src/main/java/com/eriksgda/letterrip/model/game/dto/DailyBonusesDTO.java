package com.eriksgda.letterrip.model.game.dto;

public record DailyBonusesDTO(
        boolean firstWinClaimed,
        Long firstWinPoints,
        boolean allDailiesClaimed,
        Long allDailiesPoints,
        Integer completedDailies,
        Integer totalDailies
) {
}
