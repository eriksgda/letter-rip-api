package com.eriksgda.letterrip.services;

import com.eriksgda.letterrip.model.user.dto.*;
import com.eriksgda.letterrip.model.game.dto.MatchDetailResponseDTO;
import com.eriksgda.letterrip.model.game.dto.MatchHistoryResponseDTO;

import java.util.UUID;

public interface UserService {
    LoginResponseDTO create(RegisterAndLoginDTO data);
    LoginResponseDTO authenticate(RegisterAndLoginDTO data);
    LoginResponseDTO refreshToken(RefreshTokenDTO data);

    UpdateResponseDTO update(UpdateDTO data, UUID playerId);
    DeleteResponseDTO delete(UUID playerId);

    MatchHistoryResponseDTO getUserMatchHistory(UUID playerId, int page, int size);

    MatchDetailResponseDTO getMatchDetail(UUID playerId, UUID gameId);
    PlayerStatusDTO getPlayerStatus(UUID playerId);
}
