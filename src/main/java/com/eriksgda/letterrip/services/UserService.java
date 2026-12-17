package com.eriksgda.letterrip.services;

import com.eriksgda.letterrip.model.user.dto.*;
import com.eriksgda.letterrip.model.game.dto.MatchHistoryResponseDTO;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserService {
    LoginResponseDTO create(RegisterAndLoginDTO data);
    LoginResponseDTO authenticate(RegisterAndLoginDTO data);
    LoginResponseDTO refreshToken(RefreshTokenDTO data);

    UpdateResponseDTO update(UpdateDTO data, UUID playerId);
    DeleteResponseDTO delete(UUID playerId);

    MatchHistoryResponseDTO getUserMatchHistory(UUID playerId);
    LeaderboardPageDTO getLeaderboard(Pageable pageable);
    PlayerStatusDTO getPlayerStatus(UUID playerId);
}
