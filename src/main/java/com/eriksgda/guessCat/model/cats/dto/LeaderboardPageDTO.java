package com.eriksgda.guessCat.model.cats.dto;

import java.util.List;

public record LeaderboardPageDTO(
        PageDataDTO pagination,
        List<LeaderboardDTO> leaderboard
) {
}

