package com.eriksgda.letterrip.services;

import com.eriksgda.letterrip.model.leaderboard.dto.LeaderboardResponseDTO;

import java.util.UUID;

public interface LeaderboardService {
    LeaderboardResponseDTO getLeaderboard(UUID playerId, String period, String board, int page, int size);
}
