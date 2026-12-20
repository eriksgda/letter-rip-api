package com.eriksgda.letterrip.model.game.dto;

import com.eriksgda.letterrip.model.user.dto.PageDataDTO;

import java.util.List;

public record MatchHistoryResponseDTO(
        String username,
        PageDataDTO pagination,
        MatchHistoryStatsDTO stats,
        List<GameResponseDTO> matchHistory
) {
}
