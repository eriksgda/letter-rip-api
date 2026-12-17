package com.eriksgda.letterrip.controllers;

import com.eriksgda.letterrip.exceptions.FileIsEmptyException;
import com.eriksgda.letterrip.exceptions.UserDoesNotExistException;
import com.eriksgda.letterrip.infra.security.CustomUserDetails;
import com.eriksgda.letterrip.model.user.User;
import com.eriksgda.letterrip.model.game.dto.GameMatchDTO;
import com.eriksgda.letterrip.model.game.dto.GameResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameWordResponseDTO;
import com.eriksgda.letterrip.model.game.dto.VerifyGuessDTO;
import com.eriksgda.letterrip.services.GameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("game")
public class GameController {

    private final GameService gameService;

    @Autowired
    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping("/start")
    public ResponseEntity<?> getRandomWord(){
        try{
            CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            UUID playerId = currentPlayer.getUser().getId();

            GameWordResponseDTO result = this.gameService.startNewGame(playerId);
            return ResponseEntity.ok().body(result);
        } catch (IOException | FileIsEmptyException exception) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(exception);
        }
    }

    @GetMapping("/verify")
    public VerifyGuessDTO verifyGuess(@RequestParam String guess) throws IOException {
        boolean isValid =  this.gameService.verifyGuess(guess);

        return VerifyGuessDTO.build(isValid);
    }

    @PostMapping("/done")
    public ResponseEntity<?> registerGameMatch(@RequestBody GameMatchDTO data){
        try{
            CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            UUID playerId = currentPlayer.getUser().getId();

            GameResponseDTO result = this.gameService.registerGamePlayed(data, playerId);
            return ResponseEntity.ok().body(result);
        } catch (UserDoesNotExistException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error.");
        }
    }

}
