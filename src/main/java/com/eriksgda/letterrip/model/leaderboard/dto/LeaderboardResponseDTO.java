package com.eriksgda.letterrip.model.leaderboard.dto;

import com.eriksgda.letterrip.model.user.dto.PageDataDTO;

import java.util.List;

public record LeaderboardResponseDTO(
        LeaderboardPeriod period,
        String board,
        LeaderboardMetric metric,
        List<Integer> lengths,
        PageDataDTO pagination,
        List<LeaderboardEntryDTO> entries,
        LeaderboardEntryDTO currentPlayer
) {
}
