package com.eriksgda.letterrip.repositories;

import com.eriksgda.letterrip.model.game.Game;
import com.eriksgda.letterrip.model.game.GameMode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GameRepository extends JpaRepository<Game, UUID> {
    boolean existsByPlayerIdAndWord(UUID playerId, String word);

    boolean existsByPlayer_IdAndModeAndChallengeDateAndChallengeLength(
            UUID playerId,
            GameMode mode,
            LocalDate challengeDate,
            Integer challengeLength
    );

    List<Game> findByPlayer_IdAndModeAndChallengeDate(UUID playerId, GameMode mode, LocalDate challengeDate);

    Optional<Game> findByPlayer_IdAndModeAndChallengeDateAndChallengeLength(
            UUID playerId,
            GameMode mode,
            LocalDate challengeDate,
            Integer challengeLength
    );
}
