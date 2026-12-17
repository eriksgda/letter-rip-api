package com.eriksgda.letterrip.repositories;

import com.eriksgda.letterrip.model.game.Game;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface GameRepository extends JpaRepository<Game, UUID> {
    boolean existsByPlayerIdAndWord(UUID playerId, String word);
}
