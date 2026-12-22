package com.eriksgda.letterrip.controllers;

import com.eriksgda.letterrip.infra.security.CustomUserDetails;
import com.eriksgda.letterrip.model.achievement.dto.AchievementsResponseDTO;
import com.eriksgda.letterrip.services.AchievementService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("user/account/achievements")
public class AchievementController {

    private final AchievementService achievementService;

    public AchievementController(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    @GetMapping
    public ResponseEntity<?> getAchievements() {
        CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        UUID playerId = currentPlayer.getUser().getId();

        AchievementsResponseDTO response = this.achievementService.getAchievements(playerId);
        return ResponseEntity.ok(response);
    }
}
