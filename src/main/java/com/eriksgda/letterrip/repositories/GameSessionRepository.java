package com.eriksgda.letterrip.repositories;

import com.eriksgda.letterrip.model.game.GameSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface GameSessionRepository extends JpaRepository<GameSession, UUID> {
    Optional<GameSession> findByPlayer_Id(UUID playerId);

    Optional<GameSession> findByIdAndPlayer_Id(UUID id, UUID playerId);
}
