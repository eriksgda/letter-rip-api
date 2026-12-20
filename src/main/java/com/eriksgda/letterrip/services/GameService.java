package com.eriksgda.letterrip.services;

import com.eriksgda.letterrip.model.game.dto.DailyOverviewDTO;
import com.eriksgda.letterrip.model.game.dto.GameResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameSessionResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GuessResultDTO;

import java.util.Optional;
import java.util.UUID;

public interface GameService {
    GameSessionResponseDTO startNewGame(UUID playerId);

    Optional<GameSessionResponseDTO> getActiveSession(UUID playerId);

    GameSessionResponseDTO getSession(UUID playerId, UUID sessionId);

    GuessResultDTO submitGuess(UUID playerId, UUID sessionId, String guess);

    GameResponseDTO giveUp(UUID playerId, UUID sessionId);

    DailyOverviewDTO getDailyOverview(UUID playerId);

    GameSessionResponseDTO startDailyChallenge(UUID playerId, int length);
}
