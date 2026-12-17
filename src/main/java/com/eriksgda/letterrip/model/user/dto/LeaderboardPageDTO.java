package com.eriksgda.letterrip.model.user.dto;

import java.util.List;

public record LeaderboardPageDTO(
        PageDataDTO pagination,
        List<LeaderboardDTO> leaderboard
) {
}

