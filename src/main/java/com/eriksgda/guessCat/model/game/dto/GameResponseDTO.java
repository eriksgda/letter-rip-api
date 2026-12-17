package com.eriksgda.guessCat.model.game.dto;

import com.eriksgda.guessCat.model.game.Game;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record GameResponseDTO(
        UUID id,
        String word,
        Long points,
        GameStatus status,
        Integer tries,
        List<String> guesses,
        LocalDateTime playedIn
) {
    public static GameResponseDTO fromEntity(Game game) {
        return new GameResponseDTO(
                game.getId(),
                game.getWord(),
                game.getPoints(),
                game.getStatus(),
                game.getTries(),
                game.getGuesses(),
                game.getPlayedIn()
        );
    }
}
