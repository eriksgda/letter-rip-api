package com.eriksgda.guessCat.controllers;

import com.eriksgda.guessCat.exceptions.InvalidCredentialsException;
import com.eriksgda.guessCat.exceptions.InvalidRefreshTokenException;
import com.eriksgda.guessCat.exceptions.UserDoesNotExistException;
import com.eriksgda.guessCat.exceptions.UsernameAlreadyExistException;
import com.eriksgda.guessCat.infra.security.CustomUserDetails;
import com.eriksgda.guessCat.model.cats.dto.*;
import com.eriksgda.guessCat.model.game.dto.MatchHistoryResponseDTO;
import com.eriksgda.guessCat.services.CatService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("cat")
public class CatController {

    private final CatService catService;

    @Autowired
    public CatController(CatService catService) {
        this.catService = catService;
    }

    @PostMapping("auth/login")
    public ResponseEntity<?> login(@RequestBody RegisterAndLoginDTO data){
        try {
            LoginResponseDTO response = this.catService.authenticate(data);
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
            LoginResponseDTO newUser = this.catService.create(data);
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
            LoginResponseDTO response = this.catService.refreshToken(request);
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
            UUID playerId = currentPlayer.getCat().getId();

            UpdateResponseDTO response = this.catService.update(data, playerId);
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
            UUID playerId = currentPlayer.getCat().getId();

            DeleteResponseDTO response = this.catService.delete(playerId);
            return ResponseEntity.ok().body(response);
        } catch (InvalidCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
        }  catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error");
        }
    }

    @GetMapping("account/history")
    public ResponseEntity<?> getMatchHistory() {
        try {
            CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            UUID playerId = currentPlayer.getCat().getId();

            MatchHistoryResponseDTO response = this.catService.getUserMatchHistory(playerId);
            return ResponseEntity.ok().body(response);
        } catch (InvalidCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
        }  catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error");
        }
    }

    @GetMapping("account/status")
    public ResponseEntity<?> getStatus() {
        try {
            CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            UUID playerId = currentPlayer.getCat().getId();

            PlayerStatusDTO response = this.catService.getPlayerStatus(playerId);
            return ResponseEntity.ok().body(response);
        } catch (InvalidCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
        }  catch (Exception exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(exception.getMessage());
        }
    }

    @GetMapping("leaderboard")
    public ResponseEntity<?> getLeaderboard(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = Pageable.ofSize(size).withPage(page);
        LeaderboardPageDTO response = this.catService.getLeaderboard(pageable);

        return ResponseEntity.ok().body(response);
    }
}
