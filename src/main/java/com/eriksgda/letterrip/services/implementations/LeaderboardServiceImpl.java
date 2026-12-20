package com.eriksgda.letterrip.services.implementations;

import com.eriksgda.letterrip.exceptions.InvalidLeaderboardRequestException;
import com.eriksgda.letterrip.model.game.Game;
import com.eriksgda.letterrip.model.game.GameMode;
import com.eriksgda.letterrip.model.game.dto.GameStatus;
import com.eriksgda.letterrip.model.leaderboard.dto.LeaderboardEntryDTO;
import com.eriksgda.letterrip.model.leaderboard.dto.LeaderboardMetric;
import com.eriksgda.letterrip.model.leaderboard.dto.LeaderboardPeriod;
import com.eriksgda.letterrip.model.leaderboard.dto.LeaderboardResponseDTO;
import com.eriksgda.letterrip.model.user.User;
import com.eriksgda.letterrip.model.user.dto.PageDataDTO;
import com.eriksgda.letterrip.repositories.GameRepository;
import com.eriksgda.letterrip.repositories.UserRepository;
import com.eriksgda.letterrip.services.LeaderboardService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class LeaderboardServiceImpl implements LeaderboardService {

    private static final int MAX_PAGE_SIZE = 50;

    private static final Comparator<Game> BEST_FREE_GAME = Comparator
            .comparingInt((Game game) -> normalizedOf(game))
            .thenComparingLong(Game::getPoints)
            .thenComparing(Comparator.comparingInt(Game::getTries).reversed())
            .thenComparing(Game::getPlayedIn, Comparator.nullsFirst(Comparator.naturalOrder()));

    private final GameRepository gameRepository;
    private final UserRepository userRepository;

    @Value("${api.game.daily.lengths:5,7,11,13}")
    private String dailyLengthsRaw;

    @Value("${api.game.daily.zone:America/Sao_Paulo}")
    private String dailyZone;

    private List<Integer> dailyLengths;
    private ZoneId gameZone;

    @Autowired
    public LeaderboardServiceImpl(GameRepository gameRepository, UserRepository userRepository) {
        this.gameRepository = gameRepository;
        this.userRepository = userRepository;
    }

    @PostConstruct
    void initialize() {
        this.dailyLengths = parseLengths(this.dailyLengthsRaw);
        this.gameZone = ZoneId.of(this.dailyZone);
    }

    @Override
    @Transactional(readOnly = true)
    public LeaderboardResponseDTO getLeaderboard(UUID playerId, String rawPeriod, String rawBoard, int page, int size) {
        if (page < 0) {
            throw new InvalidLeaderboardRequestException("Invalid page.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidLeaderboardRequestException("Invalid page size.");
        }

        LeaderboardPeriod period = parsePeriod(rawPeriod);
        String board = parseBoard(rawBoard, period);
        boolean freeBoard = "free".equals(board);
        Integer length = null;
        if (!"combined".equals(board) && !freeBoard) {
            length = Integer.valueOf(board);
        }

        LocalDate today = LocalDate.now(this.gameZone);
        List<BoardAccumulator> accumulators;
        if (period == LeaderboardPeriod.ALL_TIME) {
            accumulators = freeBoard ? rankAllTimeFree() : rankAllTimeCombined();
        } else if (freeBoard) {
            LocalDate start = period == LeaderboardPeriod.WEEK ? today.minusDays(6) : today;
            accumulators = rankFree(start, today);
        } else {
            LocalDate start = period == LeaderboardPeriod.WEEK ? today.minusDays(6) : today;
            accumulators = rankDailies(start, today, length);
        }

        LeaderboardMetric metric = freeBoard && period != LeaderboardPeriod.ALL_TIME
                ? LeaderboardMetric.NORMALIZED
                : LeaderboardMetric.POINTS;

        sortAccumulators(accumulators, metric == LeaderboardMetric.NORMALIZED);

        List<LeaderboardEntryDTO> allEntries = new ArrayList<>(accumulators.size());
        LeaderboardEntryDTO currentPlayerEntry = null;
        for (int i = 0; i < accumulators.size(); i++) {
            BoardAccumulator accumulator = accumulators.get(i);
            LeaderboardEntryDTO entry = accumulator.toEntry(i + 1);
            allEntries.add(entry);
            if (accumulator.playerId.equals(playerId)) {
                currentPlayerEntry = entry;
            }
        }

        int fromIndex = (int) Math.min((long) page * size, allEntries.size());
        int toIndex = Math.min(fromIndex + size, allEntries.size());
        List<LeaderboardEntryDTO> pageEntries = new ArrayList<>(allEntries.subList(fromIndex, toIndex));
        PageDataDTO pagination = PageDataDTO.of(page, size, allEntries.size());

        return new LeaderboardResponseDTO(
                period,
                board,
                metric,
                this.dailyLengths,
                pagination,
                pageEntries,
                currentPlayerEntry
        );
    }

    private List<BoardAccumulator> rankDailies(LocalDate startDate, LocalDate endDate, Integer lengthFilter) {
        List<Game> games = this.gameRepository.findDailyGamesBetween(GameMode.DAILY, startDate, endDate);
        Map<UUID, BoardAccumulator> byPlayer = new HashMap<>();

        for (Game game : games) {
            if (game.getChallengeDate() == null || game.getChallengeDate().isBefore(startDate)
                    || game.getChallengeDate().isAfter(endDate)) {
                continue;
            }
            if (lengthFilter != null && !lengthFilter.equals(game.getChallengeLength())) {
                continue;
            }

            UUID id = game.getPlayer().getId();
            BoardAccumulator accumulator = byPlayer.computeIfAbsent(
                    id, ignored -> new BoardAccumulator(id, game.getPlayer().getUsername())
            );
            accumulator.add(game.getPoints(), game.getStatus() == GameStatus.WIN);
        }

        return new ArrayList<>(byPlayer.values());
    }

    private List<BoardAccumulator> rankFree(LocalDate startDate, LocalDate endDateInclusive) {
        List<Game> games = findFreeGamesBetween(startDate, endDateInclusive);
        Map<UUID, BoardAccumulator> byPlayer = new HashMap<>();
        Map<UUID, Map<LocalDate, Game>> bestGamePerDay = new HashMap<>();

        for (Game game : games) {
            UUID id = game.getPlayer().getId();
            BoardAccumulator accumulator = byPlayer.computeIfAbsent(
                    id, ignored -> new BoardAccumulator(id, game.getPlayer().getUsername())
            );
            accumulator.add(game.getPoints(), game.getStatus() == GameStatus.WIN);

            LocalDate playedDate = playedDate(game);
            if (playedDate == null) {
                continue;
            }
            Map<LocalDate, Game> dailyBest = bestGamePerDay.computeIfAbsent(id, ignored -> new HashMap<>());
            dailyBest.merge(playedDate, game, (current, candidate) ->
                    BEST_FREE_GAME.compare(candidate, current) > 0 ? candidate : current);
        }

        for (Map.Entry<UUID, Map<LocalDate, Game>> entry : bestGamePerDay.entrySet()) {
            long normalizedTotal = entry.getValue().values().stream()
                    .mapToLong(LeaderboardServiceImpl::normalizedOf)
                    .sum();
            BoardAccumulator accumulator = byPlayer.get(entry.getKey());
            if (accumulator != null) {
                accumulator.score = normalizedTotal;
            }
        }

        return new ArrayList<>(byPlayer.values());
    }

    private List<BoardAccumulator> rankAllTimeCombined() {
        Map<UUID, int[]> gameTotals = new HashMap<>();
        for (Game game : this.gameRepository.findAllWithPlayer()) {
            int[] totals = gameTotals.computeIfAbsent(game.getPlayer().getId(), ignored -> new int[2]);
            totals[0]++;
            if (game.getStatus() == GameStatus.WIN) {
                totals[1]++;
            }
        }

        List<BoardAccumulator> accumulators = new ArrayList<>();
        for (User user : this.userRepository.findAll()) {
            int[] totals = gameTotals.getOrDefault(user.getId(), new int[2]);
            long points = user.getTotalPoints() != null ? user.getTotalPoints() : 0L;
            BoardAccumulator accumulator = new BoardAccumulator(user.getId(), user.getUsername());
            accumulator.score = points;
            accumulator.points = points;
            accumulator.games = totals[0];
            accumulator.wins = totals[1];
            accumulators.add(accumulator);
        }

        return accumulators;
    }

    private List<BoardAccumulator> rankAllTimeFree() {
        Map<UUID, BoardAccumulator> byPlayer = new HashMap<>();
        for (Game game : this.gameRepository.findAllByModeWithPlayer(GameMode.FREE)) {
            UUID id = game.getPlayer().getId();
            BoardAccumulator accumulator = byPlayer.computeIfAbsent(
                    id, ignored -> new BoardAccumulator(id, game.getPlayer().getUsername())
            );
            accumulator.add(game.getPoints(), game.getStatus() == GameStatus.WIN);
        }
        return new ArrayList<>(byPlayer.values());
    }

    private List<Game> findFreeGamesBetween(LocalDate startDate, LocalDate endDateInclusive) {
        LocalDateTime start = toSystemLocalDateTime(startDate.atStartOfDay(this.gameZone));
        LocalDateTime end = toSystemLocalDateTime(endDateInclusive.plusDays(1).atStartOfDay(this.gameZone));
        return this.gameRepository.findGamesPlayedBetween(GameMode.FREE, start, end);
    }

    private LocalDateTime toSystemLocalDateTime(ZonedDateTime zonedDateTime) {
        return zonedDateTime.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
    }

    private LocalDate playedDate(Game game) {
        if (game.getPlayedIn() == null) {
            return null;
        }
        return game.getPlayedIn()
                .atZone(ZoneId.systemDefault())
                .withZoneSameInstant(this.gameZone)
                .toLocalDate();
    }

    private void sortAccumulators(List<BoardAccumulator> accumulators, boolean normalizedBoard) {
        Comparator<BoardAccumulator> comparator = Comparator
                .comparingLong((BoardAccumulator entry) -> entry.score).reversed()
                .thenComparing(Comparator.comparingLong((BoardAccumulator entry) ->
                        normalizedBoard ? entry.points : entry.wins).reversed())
                .thenComparing(entry -> entry.playerName.toLowerCase(Locale.ROOT))
                .thenComparing(entry -> entry.playerName);
        accumulators.sort(comparator);
    }

    private LeaderboardPeriod parsePeriod(String rawPeriod) {
        if (rawPeriod == null || rawPeriod.isBlank()) {
            return LeaderboardPeriod.TODAY;
        }
        String normalized = rawPeriod.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        return switch (normalized) {
            case "today" -> LeaderboardPeriod.TODAY;
            case "week" -> LeaderboardPeriod.WEEK;
            case "all-time", "alltime" -> LeaderboardPeriod.ALL_TIME;
            default -> throw new InvalidLeaderboardRequestException("Invalid leaderboard period.");
        };
    }

    private String parseBoard(String rawBoard, LeaderboardPeriod period) {
        if (rawBoard == null || rawBoard.isBlank()) {
            return "combined";
        }
        String normalized = rawBoard.trim().toLowerCase(Locale.ROOT);
        if ("combined".equals(normalized) || "free".equals(normalized)) {
            return normalized;
        }
        Integer length = null;
        try {
            length = Integer.valueOf(normalized);
        } catch (NumberFormatException ignored) {
            // handled below
        }
        if (period != LeaderboardPeriod.ALL_TIME && length != null && this.dailyLengths.contains(length)) {
            return String.valueOf(length);
        }
        throw new InvalidLeaderboardRequestException("Invalid leaderboard board.");
    }

    private List<Integer> parseLengths(String rawLengths) {
        if (rawLengths == null) {
            return List.of();
        }
        return Arrays.stream(rawLengths.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(Integer::valueOf)
                .collect(Collectors.toCollection(LinkedHashSet::new))
                .stream()
                .sorted()
                .toList();
    }

    private static int normalizedOf(Game game) {
        return game.getNormalizedScore() != null ? game.getNormalizedScore() : 0;
    }

    private static final class BoardAccumulator {
        private final UUID playerId;
        private final String playerName;
        private long score;
        private long points;
        private int games;
        private int wins;

        private BoardAccumulator(UUID playerId, String playerName) {
            this.playerId = playerId;
            this.playerName = playerName;
        }

        private void add(long gamePoints, boolean won) {
            this.score += gamePoints;
            this.points += gamePoints;
            this.games++;
            if (won) {
                this.wins++;
            }
        }

        private LeaderboardEntryDTO toEntry(int position) {
            int winRate = this.games > 0 ? (int) Math.round(this.wins * 100.0 / this.games) : 0;
            return new LeaderboardEntryDTO(
                    position,
                    this.playerName,
                    this.score,
                    this.points,
                    this.games,
                    this.wins,
                    winRate
            );
        }
    }
}
