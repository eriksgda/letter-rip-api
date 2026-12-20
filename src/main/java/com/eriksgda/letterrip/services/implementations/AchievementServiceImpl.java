package com.eriksgda.letterrip.services.implementations;

import com.eriksgda.letterrip.exceptions.UserDoesNotExistException;
import com.eriksgda.letterrip.model.achievement.AchievementCode;
import com.eriksgda.letterrip.model.achievement.UserAchievement;
import com.eriksgda.letterrip.model.achievement.dto.AchievementDTO;
import com.eriksgda.letterrip.model.achievement.dto.AchievementsResponseDTO;
import com.eriksgda.letterrip.model.game.Game;
import com.eriksgda.letterrip.model.game.GameMode;
import com.eriksgda.letterrip.model.game.dto.GameStatus;
import com.eriksgda.letterrip.model.user.User;
import com.eriksgda.letterrip.repositories.GameRepository;
import com.eriksgda.letterrip.repositories.UserAchievementRepository;
import com.eriksgda.letterrip.repositories.UserRepository;
import com.eriksgda.letterrip.services.AchievementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AchievementServiceImpl implements AchievementService {

    private static final int MIN_LENGTH = 3;
    private static final int MAX_LENGTH = 12;

    private final UserRepository userRepository;
    private final GameRepository gameRepository;
    private final UserAchievementRepository userAchievementRepository;

    @Value("${api.game.daily.zone:America/Sao_Paulo}")
    private String gameZone;

    @Autowired
    public AchievementServiceImpl(
            UserRepository userRepository,
            GameRepository gameRepository,
            UserAchievementRepository userAchievementRepository
    ) {
        this.userRepository = userRepository;
        this.gameRepository = gameRepository;
        this.userAchievementRepository = userAchievementRepository;
    }

    @Override
    @Transactional
    public List<AchievementDTO> applyGameResult(User player, Game game) {
        incrementCounters(player, game);

        if (game.getStatus() == GameStatus.WIN) {
            player.setLongestStreak(Math.max(
                    safeInt(player.getLongestStreak()),
                    calculateLongestStreak(player.getId())
            ));
        }

        this.userRepository.save(player);
        return unlockEligible(player);
    }

    @Override
    @Transactional(readOnly = true)
    public AchievementsResponseDTO getAchievements(UUID playerId) {
        User player = this.userRepository.findById(playerId)
                .orElseThrow(UserDoesNotExistException::new);

        Map<AchievementCode, LocalDateTime> unlocked = this.userAchievementRepository
                .findAllByPlayerId(playerId)
                .stream()
                .collect(Collectors.toMap(
                        achievement -> achievement.getId().getCode(),
                        UserAchievement::getUnlockedAt,
                        (first, second) -> first
                ));

        List<AchievementDTO> achievements = Arrays.stream(AchievementCode.values())
                .map(code -> {
                    LocalDateTime unlockedAt = unlocked.get(code);
                    long progress = Math.min(progressFor(player, code), code.getTarget());
                    return new AchievementDTO(
                            code,
                            unlockedAt != null,
                            unlockedAt,
                            unlockedAt != null ? code.getTarget() : progress,
                            code.getTarget()
                    );
                })
                .toList();

        int unlockedCount = (int) achievements.stream().filter(AchievementDTO::unlocked).count();
        return new AchievementsResponseDTO(unlockedCount, achievements.size(), achievements);
    }

    @Override
    @Transactional
    public void backfillMissingCounters() {
        for (User player : this.userRepository.findAll()) {
            if (safeLong(player.getGamesCount()) > 0) {
                continue;
            }

            List<Game> games = this.gameRepository.findAllByPlayer_Id(player.getId());
            if (games.isEmpty()) {
                continue;
            }

            resetCounters(player);
            for (Game game : games) {
                incrementCounters(player, game);
            }
            player.setLongestStreak(calculateLongestStreak(games));

            this.userRepository.save(player);
            unlockEligible(player);
        }
    }

    private List<AchievementDTO> unlockEligible(User player) {
        Set<AchievementCode> alreadyUnlocked = this.userAchievementRepository
                .findAllByPlayerId(player.getId())
                .stream()
                .map(achievement -> achievement.getId().getCode())
                .collect(Collectors.toCollection(HashSet::new));

        List<AchievementDTO> newlyUnlocked = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (AchievementCode code : AchievementCode.values()) {
            if (alreadyUnlocked.contains(code) || progressFor(player, code) < code.getTarget()) {
                continue;
            }

            int inserted = this.userAchievementRepository.insertIfAbsent(
                    player.getId(),
                    code.name(),
                    now
            );
            if (inserted > 0) {
                newlyUnlocked.add(new AchievementDTO(code, true, now, code.getTarget(), code.getTarget()));
            }
        }

        return newlyUnlocked;
    }

    private void incrementCounters(User player, Game game) {
        player.setGamesCount(safeLong(player.getGamesCount()) + 1);

        if (game.getMode() == GameMode.DAILY) {
            player.setDailiesCount(safeLong(player.getDailiesCount()) + 1);
        }

        if (game.getStatus() != GameStatus.WIN) {
            return;
        }

        player.setWinsCount(safeLong(player.getWinsCount()) + 1);
        if (safeInt(game.getTries()) == 1) {
            player.setFirstTryWinsCount(safeLong(player.getFirstTryWinsCount()) + 1);
        }

        int wordLength = game.getWord().length();
        player.setMaxWordLengthWon(Math.max(safeInt(player.getMaxWordLengthWon()), wordLength));

        if (wordLength >= MIN_LENGTH && wordLength <= MAX_LENGTH) {
            int bit = 1 << (wordLength - MIN_LENGTH);
            player.setWonLengthsMask(safeInt(player.getWonLengthsMask()) | bit);
        }
    }

    private void resetCounters(User player) {
        player.setWinsCount(0L);
        player.setFirstTryWinsCount(0L);
        player.setGamesCount(0L);
        player.setDailiesCount(0L);
        player.setLongestStreak(0);
        player.setMaxWordLengthWon(0);
        player.setWonLengthsMask(0);
    }

    private long progressFor(User player, AchievementCode code) {
        return switch (code.getMetric()) {
            case WINS -> safeLong(player.getWinsCount());
            case FIRST_TRY_WINS -> safeLong(player.getFirstTryWinsCount());
            case LONGEST_STREAK -> safeInt(player.getLongestStreak());
            case DISTINCT_WIN_LENGTHS -> Integer.bitCount(safeInt(player.getWonLengthsMask()));
            case MAX_WORD_LENGTH_WON -> safeInt(player.getMaxWordLengthWon());
            case GAMES -> safeLong(player.getGamesCount());
            case DAILIES -> safeLong(player.getDailiesCount());
        };
    }

    private int calculateLongestStreak(UUID playerId) {
        List<Game> wins = this.gameRepository.findByPlayer_IdAndStatus(playerId, GameStatus.WIN);
        return calculateLongestStreak(wins);
    }

    private int calculateLongestStreak(List<Game> games) {
        ZoneId zone = ZoneId.of(this.gameZone);
        Set<LocalDate> winDates = games.stream()
                .filter(game -> game.getStatus() == GameStatus.WIN && game.getPlayedIn() != null)
                .map(game -> game.getPlayedIn()
                        .atZone(ZoneId.systemDefault())
                        .withZoneSameInstant(zone)
                        .toLocalDate())
                .collect(Collectors.toSet());

        if (winDates.isEmpty()) {
            return 0;
        }

        List<LocalDate> sortedDates = winDates.stream().sorted().toList();
        int longest = 1;
        int current = 1;

        for (int i = 1; i < sortedDates.size(); i++) {
            if (sortedDates.get(i).equals(sortedDates.get(i - 1).plusDays(1))) {
                current++;
            } else {
                current = 1;
            }
            longest = Math.max(longest, current);
        }
        return longest;
    }

    private long safeLong(Long value) {
        return value != null ? value : 0L;
    }

    private int safeInt(Integer value) {
        return value != null ? value : 0;
    }
}
