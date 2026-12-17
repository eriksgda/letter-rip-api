package com.eriksgda.guessCat.services;

import com.eriksgda.guessCat.model.cats.dto.*;
import com.eriksgda.guessCat.model.game.dto.MatchHistoryResponseDTO;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface CatService {
    LoginResponseDTO create(RegisterAndLoginDTO data);
    LoginResponseDTO authenticate(RegisterAndLoginDTO data);
    LoginResponseDTO refreshToken(RefreshTokenDTO data);

    UpdateResponseDTO update(UpdateDTO data, UUID playerId);
    DeleteResponseDTO delete(UUID playerId);

    MatchHistoryResponseDTO getUserMatchHistory(UUID playerId);
    LeaderboardPageDTO getLeaderboard(Pageable pageable);
    PlayerStatusDTO getPlayerStatus(UUID playerId);
}
