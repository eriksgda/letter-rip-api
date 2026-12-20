package com.eriksgda.letterrip.model.leaderboard.dto;

public record LeaderboardEntryDTO(
        Integer position,
        String playerName,
        Long score,
        Long points,
        Integer games,
        Integer wins,
        Integer winRate
) {
}
