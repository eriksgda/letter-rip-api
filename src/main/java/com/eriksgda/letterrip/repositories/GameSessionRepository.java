package com.eriksgda.letterrip.repositories;

import com.eriksgda.letterrip.model.game.GameMode;
import com.eriksgda.letterrip.model.game.GameSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GameSessionRepository extends JpaRepository<GameSession, UUID> {
    Optional<GameSession> findByPlayer_IdAndMode(UUID playerId, GameMode mode);

    Optional<GameSession> findByPlayer_IdAndModeAndChallengeDateAndChallengeLength(
            UUID playerId,
            GameMode mode,
            LocalDate challengeDate,
            Integer challengeLength
    );

    List<GameSession> findByPlayer_IdAndModeAndChallengeDate(UUID playerId, GameMode mode, LocalDate challengeDate);

    Optional<GameSession> findByIdAndPlayer_Id(UUID id, UUID playerId);
}
