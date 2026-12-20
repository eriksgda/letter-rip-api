package com.eriksgda.letterrip.controllers;

import com.eriksgda.letterrip.exceptions.GameNotFoundException;
import com.eriksgda.letterrip.exceptions.InvalidCredentialsException;
import com.eriksgda.letterrip.exceptions.InvalidHistoryRequestException;
import com.eriksgda.letterrip.exceptions.InvalidRefreshTokenException;
import com.eriksgda.letterrip.exceptions.UserDoesNotExistException;
import com.eriksgda.letterrip.exceptions.UsernameAlreadyExistException;
import com.eriksgda.letterrip.infra.security.CustomUserDetails;
import com.eriksgda.letterrip.model.user.dto.*;
import com.eriksgda.letterrip.model.game.dto.MatchDetailResponseDTO;
import com.eriksgda.letterrip.model.game.dto.MatchHistoryResponseDTO;
import com.eriksgda.letterrip.services.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("user")
public class UserController {

    private final UserService userService;

    @Autowired
    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("auth/login")
    public ResponseEntity<?> login(@RequestBody RegisterAndLoginDTO data){
        try {
            LoginResponseDTO response = this.userService.authenticate(data);
            return ResponseEntity.ok(response);
        } catch (InvalidCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error");
        }
    }

    @PostMapping("auth/register")
    public ResponseEntity<?> register(@RequestBody RegisterAndLoginDTO data){
        try {
            LoginResponseDTO newUser = this.userService.create(data);
            return ResponseEntity.ok().body(newUser);
        } catch (UsernameAlreadyExistException exception){
            return ResponseEntity.badRequest().body(exception.getMessage());
        }  catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error");
        }
    }

    @PostMapping("auth/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody RefreshTokenDTO request){
        try {
            LoginResponseDTO response = this.userService.refreshToken(request);
            return ResponseEntity.status(HttpStatus.OK).body(response);
        } catch (InvalidRefreshTokenException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
        } catch (UserDoesNotExistException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error");
        }
    }

    @PatchMapping("account/update")
    public ResponseEntity<?> update(@Valid @RequestBody UpdateDTO data){
        try {
            CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            UUID playerId = currentPlayer.getUser().getId();

            UpdateResponseDTO response = this.userService.update(data, playerId);
            return ResponseEntity.ok().body(response);
        } catch (InvalidCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
        } catch (UserDoesNotExistException exception){
            return ResponseEntity.badRequest().body(exception.getMessage());
        }  catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error");
        }
    }

    @DeleteMapping("account/delete")
    public ResponseEntity<?> delete(){
        try {
            CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            UUID playerId = currentPlayer.getUser().getId();

            DeleteResponseDTO response = this.userService.delete(playerId);
            return ResponseEntity.ok().body(response);
        } catch (InvalidCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
        }  catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error");
        }
    }

    @GetMapping("account/history")
    public ResponseEntity<?> getMatchHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        try {
            CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            UUID playerId = currentPlayer.getUser().getId();

            MatchHistoryResponseDTO response = this.userService.getUserMatchHistory(playerId, page, size);
            return ResponseEntity.ok().body(response);
        } catch (InvalidHistoryRequestException exception) {
            return ResponseEntity.badRequest().body(exception.getMessage());
        } catch (InvalidCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
        }  catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error");
        }
    }

    @GetMapping("account/history/{gameId}")
    public ResponseEntity<?> getMatchDetail(@PathVariable UUID gameId) {
        try {
            CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            UUID playerId = currentPlayer.getUser().getId();

            MatchDetailResponseDTO response = this.userService.getMatchDetail(playerId, gameId);
            return ResponseEntity.ok().body(response);
        } catch (GameNotFoundException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(exception.getMessage());
        } catch (InvalidCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
        } catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error");
        }
    }

    @GetMapping("account/status")
    public ResponseEntity<?> getStatus() {
        try {
            CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            UUID playerId = currentPlayer.getUser().getId();

            PlayerStatusDTO response = this.userService.getPlayerStatus(playerId);
            return ResponseEntity.ok().body(response);
        } catch (InvalidCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
        }  catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(exception.getMessage());
        }
    }
}
