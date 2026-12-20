package com.eriksgda.letterrip.model.user;

import com.eriksgda.letterrip.model.game.Game;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "users")
@Entity(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 12)
    private String username;

    @Column(nullable = false, length = 80)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRoles role;

    @OneToMany(mappedBy = "player", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Game> historic;

    @Builder.Default
    @Column(name="total_points" ,nullable = false)
    private Long totalPoints = 0L; //default

    @Builder.Default
    @Column(name = "wins_count", nullable = false)
    private Long winsCount = 0L;

    @Builder.Default
    @Column(name = "first_try_wins_count", nullable = false)
    private Long firstTryWinsCount = 0L;

    @Builder.Default
    @Column(name = "games_count", nullable = false)
    private Long gamesCount = 0L;

    @Builder.Default
    @Column(name = "dailies_count", nullable = false)
    private Long dailiesCount = 0L;

    @Builder.Default
    @Column(name = "longest_streak", nullable = false)
    private Integer longestStreak = 0;

    @Builder.Default
    @Column(name = "max_word_length_won", nullable = false)
    private Integer maxWordLengthWon = 0;

    @Builder.Default
    @Column(name = "won_lengths_mask", nullable = false)
    private Integer wonLengthsMask = 0;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
