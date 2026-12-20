package com.eriksgda.letterrip.repositories;

import com.eriksgda.letterrip.model.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);

    @Query("""
            select count(u) from users u
            where u.totalPoints > :points
               or (u.totalPoints = :points and lower(u.username) < :usernameLower)
               or (u.totalPoints = :points and lower(u.username) = :usernameLower and u.username < :username)
            """)
    long countRankedAhead(
            @Param("points") Long points,
            @Param("usernameLower") String usernameLower,
            @Param("username") String username
    );
}
