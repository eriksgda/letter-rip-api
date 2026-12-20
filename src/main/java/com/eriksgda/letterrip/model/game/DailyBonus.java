package com.eriksgda.letterrip.model.game;

import com.eriksgda.letterrip.model.user.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "daily_bonuses")
@Entity(name = "daily_bonuses")
public class DailyBonus {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private User player;

    @Column(name = "bonus_date", nullable = false)
    private LocalDate bonusDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "bonus_type", nullable = false)
    private DailyBonusType bonusType;

    @Column(nullable = false)
    private Long points;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
