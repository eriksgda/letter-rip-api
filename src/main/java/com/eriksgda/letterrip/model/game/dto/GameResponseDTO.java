package com.eriksgda.letterrip.model.game.dto;

import com.eriksgda.letterrip.model.achievement.dto.AchievementDTO;
import com.eriksgda.letterrip.model.game.Game;
import com.eriksgda.letterrip.model.game.GameMode;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record GameResponseDTO(
        UUID id,
        String word,
        Long points,
        GameStatus status,
        Integer tries,
        List<String> guesses,
        LocalDateTime playedIn,
        GameMode mode,
        LocalDate challengeDate,
        Integer challengeLength,
        List<DailyBonusAwardDTO> bonuses,
        List<AchievementDTO> newAchievements
) {
    public static GameResponseDTO fromEntity(Game game) {
        return new GameResponseDTO(
                game.getId(),
                game.getWord(),
                game.getPoints(),
                game.getStatus(),
                game.getTries(),
                game.getGuesses(),
                game.getPlayedIn(),
                game.getMode() != null ? game.getMode() : GameMode.FREE,
                game.getChallengeDate(),
                game.getChallengeLength(),
                List.of(),
                List.of()
        );
    }

    public GameResponseDTO withBonuses(List<DailyBonusAwardDTO> awardedBonuses) {
        return new GameResponseDTO(
                this.id,
                this.word,
                this.points,
                this.status,
                this.tries,
                this.guesses,
                this.playedIn,
                this.mode,
                this.challengeDate,
                this.challengeLength,
                awardedBonuses == null ? List.of() : List.copyOf(awardedBonuses),
                this.newAchievements
        );
    }

    public GameResponseDTO withNewAchievements(List<AchievementDTO> awardedAchievements) {
        return new GameResponseDTO(
                this.id,
                this.word,
                this.points,
                this.status,
                this.tries,
                this.guesses,
                this.playedIn,
                this.mode,
                this.challengeDate,
                this.challengeLength,
                this.bonuses,
                awardedAchievements == null ? List.of() : List.copyOf(awardedAchievements)
        );
    }
}
