package com.eriksgda.letterrip.controllers;

import com.eriksgda.letterrip.exceptions.DailyChallengeAlreadyPlayedException;
import com.eriksgda.letterrip.exceptions.DailyChallengeNotFoundException;
import com.eriksgda.letterrip.exceptions.GameSessionNotFoundException;
import com.eriksgda.letterrip.exceptions.InvalidGuessException;
import com.eriksgda.letterrip.infra.security.CustomUserDetails;
import com.eriksgda.letterrip.model.game.dto.DailyOverviewDTO;
import com.eriksgda.letterrip.model.game.dto.GameResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameSessionResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GuessRequestDTO;
import com.eriksgda.letterrip.model.game.dto.GuessResultDTO;
import com.eriksgda.letterrip.services.GameService;
import com.eriksgda.letterrip.services.GuestGameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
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
        try {
            GameSessionResponseDTO result = this.gameService.startNewGame(currentPlayerId());
            return ResponseEntity.ok().body(result);
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

    @GetMapping("/active")
    public ResponseEntity<?> getActiveSession() {
        try {
            Optional<GameSessionResponseDTO> session = this.gameService.getActiveSession(currentPlayerId());
            return session.<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.noContent().build());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<?> getSession(@PathVariable UUID sessionId) {
        try {
            return ResponseEntity.ok(this.gameService.getSession(currentPlayerId(), sessionId));
        } catch (GameSessionNotFoundException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

    @PostMapping("/sessions/{sessionId}/guess")
    public ResponseEntity<?> submitGuess(@PathVariable UUID sessionId, @RequestBody GuessRequestDTO data) {
        try {
            GuessResultDTO result = this.gameService.submitGuess(currentPlayerId(), sessionId, data.guess());
            return ResponseEntity.ok(result);
        } catch (InvalidGuessException exception) {
            return ResponseEntity.badRequest().body(exception.getMessage());
        } catch (GameSessionNotFoundException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

    @PostMapping("/sessions/{sessionId}/give-up")
    public ResponseEntity<?> giveUp(@PathVariable UUID sessionId) {
        try {
            GameResponseDTO result = this.gameService.giveUp(currentPlayerId(), sessionId);
            return ResponseEntity.ok(result);
        } catch (GameSessionNotFoundException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

    @GetMapping("/daily")
    public ResponseEntity<?> getDailyOverview() {
        try {
            DailyOverviewDTO overview = this.gameService.getDailyOverview(currentPlayerId());
            return ResponseEntity.ok(overview);
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

    @PostMapping("/daily/{length}/start")
    public ResponseEntity<?> startDailyChallenge(@PathVariable int length) {
        try {
            GameSessionResponseDTO session = this.gameService.startDailyChallenge(currentPlayerId(), length);
            return ResponseEntity.ok(session);
        } catch (DailyChallengeNotFoundException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
        } catch (DailyChallengeAlreadyPlayedException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

    @PostMapping("/guest/start")
    public ResponseEntity<?> startGuestGame() {
        try {
            GameSessionResponseDTO result = this.guestGameService.startGame();
            return ResponseEntity.ok().body(result);
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

    @GetMapping("/guest/sessions/{sessionId}")
    public ResponseEntity<?> getGuestSession(@PathVariable UUID sessionId) {
        try {
            return ResponseEntity.ok(this.guestGameService.getSession(sessionId));
        } catch (GameSessionNotFoundException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

    @PostMapping("/guest/sessions/{sessionId}/guess")
    public ResponseEntity<?> submitGuestGuess(@PathVariable UUID sessionId, @RequestBody GuessRequestDTO data) {
        try {
            GuessResultDTO result = this.guestGameService.submitGuess(sessionId, data.guess());
            return ResponseEntity.ok(result);
        } catch (InvalidGuessException exception) {
            return ResponseEntity.badRequest().body(exception.getMessage());
        } catch (GameSessionNotFoundException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

    @PostMapping("/guest/sessions/{sessionId}/give-up")
    public ResponseEntity<?> giveUpGuest(@PathVariable UUID sessionId) {
        try {
            GameResponseDTO result = this.guestGameService.giveUp(sessionId);
            return ResponseEntity.ok(result);
        } catch (GameSessionNotFoundException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

    private UUID currentPlayerId() {
        CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return currentPlayer.getUser().getId();
    }
}
