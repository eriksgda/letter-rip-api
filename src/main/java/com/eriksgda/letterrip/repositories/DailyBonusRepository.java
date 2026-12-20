package com.eriksgda.letterrip.repositories;

import com.eriksgda.letterrip.model.game.DailyBonus;
import com.eriksgda.letterrip.model.game.DailyBonusType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface DailyBonusRepository extends JpaRepository<DailyBonus, UUID> {

    List<DailyBonus> findAllByPlayer_IdAndBonusDate(UUID playerId, LocalDate bonusDate);

    @Modifying
    @Query(value = """
            INSERT INTO daily_bonuses (id, player_id, bonus_date, bonus_type, points)
            VALUES (:id, :playerId, :date, :type, :points)
            ON CONFLICT (player_id, bonus_date, bonus_type) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("playerId") UUID playerId,
            @Param("date") LocalDate bonusDate,
            @Param("type") String bonusType,
            @Param("points") long points
    );
}
