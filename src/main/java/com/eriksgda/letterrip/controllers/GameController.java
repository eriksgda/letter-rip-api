package com.eriksgda.letterrip.controllers;

import com.eriksgda.letterrip.infra.security.CustomUserDetails;
import com.eriksgda.letterrip.model.game.dto.DailyOverviewDTO;
import com.eriksgda.letterrip.model.game.dto.GameResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameSessionResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GuessRequestDTO;
import com.eriksgda.letterrip.model.game.dto.GuessResultDTO;
import com.eriksgda.letterrip.services.GameService;
import com.eriksgda.letterrip.services.GuestGameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("game")
public class GameController {

    private final GameService gameService;
    private final GuestGameService guestGameService;

    @Autowired
    public GameController(GameService gameService, GuestGameService guestGameService) {
        this.gameService = gameService;
        this.guestGameService = guestGameService;
    }

    @PostMapping("/start")
    public ResponseEntity<?> startGame() {
        GameSessionResponseDTO result = this.gameService.startNewGame(currentPlayerId());
        return ResponseEntity.ok().body(result);
    }

    @GetMapping("/active")
    public ResponseEntity<?> getActiveSession() {
        Optional<GameSessionResponseDTO> session = this.gameService.getActiveSession(currentPlayerId());
        return session.<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<?> getSession(@PathVariable UUID sessionId) {
        return ResponseEntity.ok(this.gameService.getSession(currentPlayerId(), sessionId));
    }

    @PostMapping("/sessions/{sessionId}/guess")
    public ResponseEntity<?> submitGuess(@PathVariable UUID sessionId, @RequestBody GuessRequestDTO data) {
        GuessResultDTO result = this.gameService.submitGuess(currentPlayerId(), sessionId, data.guess());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/sessions/{sessionId}/give-up")
    public ResponseEntity<?> giveUp(@PathVariable UUID sessionId) {
        GameResponseDTO result = this.gameService.giveUp(currentPlayerId(), sessionId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/daily")
    public ResponseEntity<?> getDailyOverview() {
        DailyOverviewDTO overview = this.gameService.getDailyOverview(currentPlayerId());
        return ResponseEntity.ok(overview);
    }

    @PostMapping("/daily/{length}/start")
    public ResponseEntity<?> startDailyChallenge(@PathVariable int length) {
        GameSessionResponseDTO session = this.gameService.startDailyChallenge(currentPlayerId(), length);
        return ResponseEntity.ok(session);
    }

    @PostMapping("/guest/start")
    public ResponseEntity<?> startGuestGame() {
        GameSessionResponseDTO result = this.guestGameService.startGame();
        return ResponseEntity.ok().body(result);
    }

    @GetMapping("/guest/sessions/{sessionId}")
    public ResponseEntity<?> getGuestSession(@PathVariable UUID sessionId) {
        return ResponseEntity.ok(this.guestGameService.getSession(sessionId));
    }

    @PostMapping("/guest/sessions/{sessionId}/guess")
    public ResponseEntity<?> submitGuestGuess(@PathVariable UUID sessionId, @RequestBody GuessRequestDTO data) {
        GuessResultDTO result = this.guestGameService.submitGuess(sessionId, data.guess());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/guest/sessions/{sessionId}/give-up")
    public ResponseEntity<?> giveUpGuest(@PathVariable UUID sessionId) {
        GameResponseDTO result = this.guestGameService.giveUp(sessionId);
        return ResponseEntity.ok(result);
    }

    private UUID currentPlayerId() {
        CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return currentPlayer.getUser().getId();
    }
}
