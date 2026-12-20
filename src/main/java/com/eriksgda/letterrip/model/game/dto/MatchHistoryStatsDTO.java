package com.eriksgda.letterrip.model.game.dto;

import java.util.List;

public record MatchHistoryStatsDTO(
        Long totalGames,
        Long wins,
        Long losses,
        Integer winRate,
        Long totalPoints,
        List<GuessDistributionDTO> distribution
) {
}
