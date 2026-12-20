package com.eriksgda.letterrip.repositories;

import com.eriksgda.letterrip.model.achievement.UserAchievement;
import com.eriksgda.letterrip.model.achievement.UserAchievementId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface UserAchievementRepository extends JpaRepository<UserAchievement, UserAchievementId> {

    @Query("select ua from user_achievements ua where ua.player.id = :playerId")
    List<UserAchievement> findAllByPlayerId(@Param("playerId") UUID playerId);

    @Modifying
    @Query(value = """
            insert into user_achievements (user_id, code, unlocked_at)
            values (:playerId, :code, :unlockedAt)
            on conflict (user_id, code) do nothing
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("playerId") UUID playerId,
            @Param("code") String code,
            @Param("unlockedAt") LocalDateTime unlockedAt
    );
}
