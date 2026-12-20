package com.eriksgda.letterrip.model.user.dto;

import java.time.LocalDateTime;

public record PlayerStatusDTO(
        String playerName,
        Long totalPoints,
        Integer totalGames,
        Integer wonGames,
        Integer defeatedGames,
        Double winRate,
        Integer currentRanking,
        LocalDateTime memberSince,
        Integer averageTriesPerGame,
        Long bestScore,
        LocalDateTime lastPlayedAt,
        Integer currentStreak,
        Integer longestStreak
) {

}
