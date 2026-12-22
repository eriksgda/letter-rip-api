package com.eriksgda.letterrip.controllers;

import com.eriksgda.letterrip.infra.security.CustomUserDetails;
import com.eriksgda.letterrip.model.leaderboard.dto.LeaderboardResponseDTO;
import com.eriksgda.letterrip.services.LeaderboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("leaderboard")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    @Autowired
    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping
    public ResponseEntity<?> getLeaderboard(
            @RequestParam(defaultValue = "today") String period,
            @RequestParam(defaultValue = "combined") String board,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        LeaderboardResponseDTO response = this.leaderboardService.getLeaderboard(
                currentPlayer.getUser().getId(), period, board, page, size
        );
        return ResponseEntity.ok(response);
    }
}
