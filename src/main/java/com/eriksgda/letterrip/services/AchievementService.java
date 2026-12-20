package com.eriksgda.letterrip.services;

import com.eriksgda.letterrip.model.achievement.dto.AchievementDTO;
import com.eriksgda.letterrip.model.achievement.dto.AchievementsResponseDTO;
import com.eriksgda.letterrip.model.game.Game;
import com.eriksgda.letterrip.model.user.User;

import java.util.List;
import java.util.UUID;

public interface AchievementService {
    List<AchievementDTO> applyGameResult(User player, Game game);

    AchievementsResponseDTO getAchievements(UUID playerId);

    void backfillMissingCounters();
}
