package com.eriksgda.letterrip.model.achievement.dto;

import java.util.List;

public record AchievementsResponseDTO(
        int unlockedCount,
        int totalCount,
        List<AchievementDTO> achievements
) {
}
