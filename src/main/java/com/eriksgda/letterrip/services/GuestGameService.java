package com.eriksgda.letterrip.services;

import com.eriksgda.letterrip.model.game.dto.GameResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameSessionResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GuessResultDTO;

import java.util.UUID;

public interface GuestGameService {
    GameSessionResponseDTO startGame();

    GameSessionResponseDTO getSession(UUID sessionId);

    GuessResultDTO submitGuess(UUID sessionId, String guess);

    GameResponseDTO giveUp(UUID sessionId);
}
