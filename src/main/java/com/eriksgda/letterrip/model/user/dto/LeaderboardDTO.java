package com.eriksgda.letterrip.model.user.dto;

public record LeaderboardDTO(String playerName,
                             Long totalPoints,
                             Integer totalGames,
                             Integer wonGames,
                             Double winRate,
                             Integer position) {

    public static LeaderboardDTO build(String playerName, Long totalPoints, PlayerStatusDTO status) {
        return new LeaderboardDTO(
          playerName,
          totalPoints,
          status.totalGames(),
          status.wonGames(),
          status.winRate(),
          status.currentRanking()
        );
    }
}
