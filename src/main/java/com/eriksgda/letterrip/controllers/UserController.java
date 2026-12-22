package com.eriksgda.letterrip.controllers;

import com.eriksgda.letterrip.infra.security.CustomUserDetails;
import com.eriksgda.letterrip.model.user.dto.*;
import com.eriksgda.letterrip.model.game.dto.MatchDetailResponseDTO;
import com.eriksgda.letterrip.model.game.dto.MatchHistoryResponseDTO;
import com.eriksgda.letterrip.services.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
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
    public ResponseEntity<?> login(@Valid @RequestBody RegisterAndLoginDTO data) {
        LoginResponseDTO response = this.userService.authenticate(data);
        return ResponseEntity.ok(response);
    }

    @PostMapping("auth/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterAndLoginDTO data) {
        LoginResponseDTO newUser = this.userService.create(data);
        return ResponseEntity.ok().body(newUser);
    }

    @PostMapping("auth/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody RefreshTokenDTO request) {
        LoginResponseDTO response = this.userService.refreshToken(request);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("account/update")
    public ResponseEntity<?> update(@Valid @RequestBody UpdateDTO data) {
        CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        UUID playerId = currentPlayer.getUser().getId();

        UpdateResponseDTO response = this.userService.update(data, playerId);
        return ResponseEntity.ok().body(response);
    }

    @DeleteMapping("account/delete")
    public ResponseEntity<?> delete() {
        CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        UUID playerId = currentPlayer.getUser().getId();

        DeleteResponseDTO response = this.userService.delete(playerId);
        return ResponseEntity.ok().body(response);
    }

    @GetMapping("account/history")
    public ResponseEntity<?> getMatchHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        UUID playerId = currentPlayer.getUser().getId();

        MatchHistoryResponseDTO response = this.userService.getUserMatchHistory(playerId, page, size);
        return ResponseEntity.ok().body(response);
    }

    @GetMapping("account/history/{gameId}")
    public ResponseEntity<?> getMatchDetail(@PathVariable UUID gameId) {
        CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        UUID playerId = currentPlayer.getUser().getId();

        MatchDetailResponseDTO response = this.userService.getMatchDetail(playerId, gameId);
        return ResponseEntity.ok().body(response);
    }

    @GetMapping("account/status")
    public ResponseEntity<?> getStatus() {
        CustomUserDetails currentPlayer = (CustomUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        UUID playerId = currentPlayer.getUser().getId();

        PlayerStatusDTO response = this.userService.getPlayerStatus(playerId);
        return ResponseEntity.ok().body(response);
    }
}
