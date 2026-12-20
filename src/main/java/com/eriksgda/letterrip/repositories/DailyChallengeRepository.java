package com.eriksgda.letterrip.repositories;

import com.eriksgda.letterrip.model.game.DailyChallenge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DailyChallengeRepository extends JpaRepository<DailyChallenge, UUID> {
    Optional<DailyChallenge> findByChallengeDateAndWordLength(LocalDate challengeDate, Integer wordLength);

    List<DailyChallenge> findAllByChallengeDate(LocalDate challengeDate);

    @Modifying
    @Query(value = """
            INSERT INTO daily_challenges (id, challenge_date, word_length, word)
            VALUES (:id, :date, :length, :word)
            ON CONFLICT (challenge_date, word_length) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("date") LocalDate date,
            @Param("length") int length,
            @Param("word") String word
    );
}
