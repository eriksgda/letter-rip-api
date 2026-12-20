package com.eriksgda.letterrip.repositories;

import com.eriksgda.letterrip.model.game.Game;
import com.eriksgda.letterrip.model.game.GameMode;
import com.eriksgda.letterrip.model.game.dto.GameStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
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

    List<Game> findAllByPlayer_Id(UUID playerId);

    Page<Game> findByPlayer_Id(UUID playerId, Pageable pageable);

    List<Game> findByPlayer_IdAndStatus(UUID playerId, GameStatus status);

    Optional<Game> findByIdAndPlayer_Id(UUID id, UUID playerId);

    Optional<Game> findByPlayer_IdAndModeAndChallengeDateAndChallengeLength(
            UUID playerId,
            GameMode mode,
            LocalDate challengeDate,
            Integer challengeLength
    );

    @Query("select g from games g join fetch g.player where g.mode = :mode and g.challengeDate between :startDate and :endDate")
    List<Game> findDailyGamesBetween(
            @Param("mode") GameMode mode,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("select g from games g join fetch g.player where g.mode = :mode and g.playedIn >= :start and g.playedIn < :end")
    List<Game> findGamesPlayedBetween(
            @Param("mode") GameMode mode,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    @Query("select g from games g join fetch g.player where g.mode = :mode")
    List<Game> findAllByModeWithPlayer(@Param("mode") GameMode mode);

    @Query("select g from games g join fetch g.player")
    List<Game> findAllWithPlayer();
}
