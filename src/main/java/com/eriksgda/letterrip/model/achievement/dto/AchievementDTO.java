package com.eriksgda.letterrip.model.achievement.dto;

import com.eriksgda.letterrip.model.achievement.AchievementCode;

import java.time.LocalDateTime;

public record AchievementDTO(
        AchievementCode code,
        boolean unlocked,
        LocalDateTime unlockedAt,
        long progress,
        long target
) {
}
