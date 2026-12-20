package com.eriksgda.letterrip.model.game;

import com.eriksgda.letterrip.model.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "game_sessions")
@Entity(name = "game_sessions")
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User player;

    @Column(nullable = false)
    private String word;

    @Builder.Default
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "game_session_guesses", joinColumns = @JoinColumn(name = "session_id"))
    @OrderColumn(name = "guess_index")
    @Column(name = "guess", nullable = false)
    private List<String> guesses = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GameMode mode = GameMode.FREE;

    @Column(name = "challenge_date")
    private LocalDate challengeDate;

    @Column(name = "challenge_length")
    private Integer challengeLength;
}
