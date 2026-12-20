package com.eriksgda.letterrip.services.implementations;

import com.eriksgda.letterrip.exceptions.DailyChallengeAlreadyPlayedException;
import com.eriksgda.letterrip.exceptions.DailyChallengeNotFoundException;
import com.eriksgda.letterrip.exceptions.FileIsEmptyException;
import com.eriksgda.letterrip.exceptions.GameSessionNotFoundException;
import com.eriksgda.letterrip.exceptions.InvalidGuessException;
import com.eriksgda.letterrip.exceptions.UserDoesNotExistException;
import com.eriksgda.letterrip.model.game.DailyBonus;
import com.eriksgda.letterrip.model.game.DailyBonusType;
import com.eriksgda.letterrip.model.game.DailyChallenge;
import com.eriksgda.letterrip.model.game.Game;
import com.eriksgda.letterrip.model.game.GameMode;
import com.eriksgda.letterrip.model.game.GameSession;
import com.eriksgda.letterrip.model.game.dto.DailyBonusAwardDTO;
import com.eriksgda.letterrip.model.game.dto.DailyBonusesDTO;
import com.eriksgda.letterrip.model.game.dto.DailyChallengeDTO;
import com.eriksgda.letterrip.model.game.dto.DailyOverviewDTO;
import com.eriksgda.letterrip.model.game.dto.DailyState;
import com.eriksgda.letterrip.model.game.dto.GameResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameSessionResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameStatus;
import com.eriksgda.letterrip.model.game.dto.GuessLetterState;
import com.eriksgda.letterrip.model.game.dto.GuessResultDTO;
import com.eriksgda.letterrip.model.game.dto.SubmittedGuessDTO;
import com.eriksgda.letterrip.model.achievement.dto.AchievementDTO;
import com.eriksgda.letterrip.model.user.User;
import com.eriksgda.letterrip.repositories.DailyBonusRepository;
import com.eriksgda.letterrip.repositories.DailyChallengeRepository;
import com.eriksgda.letterrip.repositories.GameRepository;
import com.eriksgda.letterrip.repositories.GameSessionRepository;
import com.eriksgda.letterrip.repositories.UserRepository;
import com.eriksgda.letterrip.services.AchievementService;
import com.eriksgda.letterrip.services.GameService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class GameServiceImpl implements GameService {

    public static final long FIRST_WIN_POINTS = 100L;
    public static final long ALL_DAILIES_POINTS = 150L;

    private final Random random;
    private final UserRepository userRepository;
    private final GameRepository gameRepository;
    private final GameSessionRepository gameSessionRepository;
    private final DailyChallengeRepository dailyChallengeRepository;
    private final DailyBonusRepository dailyBonusRepository;
    private final AchievementService achievementService;

    @Value("${api.game.database.file}")
    private String file;

    @Value("${api.game.daily.word-file:daily_words_pt.txt}")
    private String dailyWordFile;

    @Value("${api.game.daily.lengths:5,7,11,13}")
    private String dailyLengthsRaw;

    @Value("${api.game.daily.zone:America/Sao_Paulo}")
    private String dailyZone;

    @Value("${api.game.daily.start-date:2026-12-20}")
    private String dailyStartDateRaw;

    private List<String> words;
    private Set<String> wordSet;
    private List<Integer> dailyLengths;
    private Map<Integer, List<String>> dailyWordPools;
    private ZoneId gameZone;
    private LocalDate dailyStartDate;

    @PostConstruct
    public void loadWords() throws IOException {
        InputStream inputStream = getClass().getClassLoader().getResourceAsStream(file);

        if (inputStream == null) {
            throw new IOException("File does not exist: " + file);
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            List<String> lines = reader.lines()
                    .map(String::trim)
                    .map(String::toLowerCase)
                    .filter(line -> !line.isEmpty())
                    .toList();

            if (lines.isEmpty()) {
                throw new FileIsEmptyException();
            }
            this.words = lines;
            this.wordSet = new HashSet<>(lines);
        }

        this.dailyLengths = Arrays.stream(this.dailyLengthsRaw.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(Integer::valueOf)
                .collect(Collectors.toCollection(LinkedHashSet::new))
                .stream()
                .sorted()
                .toList();
        if (this.dailyLengths.isEmpty()) {
            throw new IllegalStateException("At least one daily challenge length must be configured.");
        }

        this.gameZone = ZoneId.of(this.dailyZone);
        this.dailyStartDate = LocalDate.parse(this.dailyStartDateRaw);
        this.dailyWordPools = loadDailyWordPools();

        for (Integer length : this.dailyLengths) {
            List<String> pool = this.dailyWordPools.get(length);
            if (pool == null || pool.isEmpty()) {
                throw new IllegalStateException("Daily word pool is empty for length " + length);
            }
        }
    }

    private Map<Integer, List<String>> loadDailyWordPools() throws IOException {
        InputStream inputStream = getClass().getClassLoader().getResourceAsStream(dailyWordFile);
        if (inputStream == null) {
            throw new IOException("File does not exist: " + dailyWordFile);
        }

        Map<Integer, List<String>> pools = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            reader.lines()
                    .map(String::trim)
                    .map(String::toLowerCase)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .distinct()
                    .forEach(word -> {
                        if (wordSet.contains(word) && word.matches("[a-z]+")) {
                            pools.computeIfAbsent(word.length(), key -> new ArrayList<>()).add(word);
                        }
                    });
        }

        if (pools.values().stream().allMatch(List::isEmpty)) {
            throw new FileIsEmptyException();
        }

        for (Map.Entry<Integer, List<String>> entry : pools.entrySet()) {
            Collections.shuffle(entry.getValue(), new Random(0x1E77E2L + entry.getKey()));
        }

        return pools;
    }

    @Autowired
    public GameServiceImpl(
            UserRepository userRepository,
            GameRepository gameRepository,
            GameSessionRepository gameSessionRepository,
            DailyChallengeRepository dailyChallengeRepository,
            DailyBonusRepository dailyBonusRepository,
            AchievementService achievementService
    ) {
        this.userRepository = userRepository;
        this.gameRepository = gameRepository;
        this.gameSessionRepository = gameSessionRepository;
        this.dailyChallengeRepository = dailyChallengeRepository;
        this.dailyBonusRepository = dailyBonusRepository;
        this.achievementService = achievementService;
        this.random = new Random();
    }

    @Override
    @Transactional
    public GameSessionResponseDTO startNewGame(UUID playerId) {
        User player = this.userRepository.findById(playerId)
                .orElseThrow(UserDoesNotExistException::new);

        Optional<GameSession> activeSession = this.gameSessionRepository
                .findByPlayer_IdAndMode(playerId, GameMode.FREE);
        if (activeSession.isPresent()) {
            return toSessionResponse(activeSession.get());
        }

        String word = pickRandomWord(playerId);

        GameSession session = GameSession.builder()
                .player(player)
                .word(word)
                .guesses(new ArrayList<>())
                .mode(GameMode.FREE)
                .build();

        this.gameSessionRepository.save(session);
        return toSessionResponse(session);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GameSessionResponseDTO> getActiveSession(UUID playerId) {
        return this.gameSessionRepository.findByPlayer_IdAndMode(playerId, GameMode.FREE)
                .map(this::toSessionResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public GameSessionResponseDTO getSession(UUID playerId, UUID sessionId) {
        return this.gameSessionRepository.findByIdAndPlayer_Id(sessionId, playerId)
                .map(this::toSessionResponse)
                .orElseThrow(GameSessionNotFoundException::new);
    }

    @Override
    @Transactional
    public GuessResultDTO submitGuess(UUID playerId, UUID sessionId, String rawGuess) {
        GameSession session = this.gameSessionRepository.findByIdAndPlayer_Id(sessionId, playerId)
                .orElseThrow(GameSessionNotFoundException::new);

        int wordLength = session.getWord().length();
        String guess = normalizeGuess(rawGuess, wordLength);

        if (!this.wordSet.contains(guess)) {
            throw new InvalidGuessException();
        }

        session.getGuesses().add(guess);
        List<GuessLetterState> letters = evaluateGuess(session.getWord(), guess);

        boolean won = letters.stream().allMatch(state -> state == GuessLetterState.CORRECT);
        boolean defeated = session.getGuesses().size() >= wordLength;
        boolean finished = won || defeated;

        GameResponseDTO result = null;
        if (finished) {
            GameStatus status = won ? GameStatus.WIN : GameStatus.DEFEAT;
            result = finishGame(session, status);
        } else {
            this.gameSessionRepository.save(session);
        }

        return new GuessResultDTO(session.getId(), guess, letters, finished, result);
    }

    @Override
    @Transactional
    public GameResponseDTO giveUp(UUID playerId, UUID sessionId) {
        GameSession session = this.gameSessionRepository.findByIdAndPlayer_Id(sessionId, playerId)
                .orElseThrow(GameSessionNotFoundException::new);

        return finishGame(session, GameStatus.GIVE_UP);
    }

    @Override
    @Transactional
    public DailyOverviewDTO getDailyOverview(UUID playerId) {
        LocalDate date = today();
        ensureDailyChallenges(date);

        List<Game> dailyGames = this.gameRepository
                .findByPlayer_IdAndModeAndChallengeDate(playerId, GameMode.DAILY, date);
        List<GameSession> dailySessions = this.gameSessionRepository
                .findByPlayer_IdAndModeAndChallengeDate(playerId, GameMode.DAILY, date);

        Map<Integer, Game> gamesByLength = dailyGames.stream()
                .filter(game -> game.getChallengeLength() != null)
                .collect(Collectors.toMap(Game::getChallengeLength, game -> game, (first, second) -> first));
        Map<Integer, GameSession> sessionsByLength = dailySessions.stream()
                .filter(session -> session.getChallengeLength() != null)
                .collect(Collectors.toMap(GameSession::getChallengeLength, session -> session, (first, second) -> first));

        List<DailyChallengeDTO> dailies = new ArrayList<>();
        for (Integer length : this.dailyLengths) {
            Game game = gamesByLength.get(length);
            GameSession session = sessionsByLength.get(length);

            if (game != null) {
                dailies.add(new DailyChallengeDTO(length, DailyState.FINISHED, null, GameResponseDTO.fromEntity(game)));
            } else if (session != null) {
                dailies.add(new DailyChallengeDTO(length, DailyState.IN_PROGRESS, session.getId(), null));
            } else {
                dailies.add(new DailyChallengeDTO(length, DailyState.AVAILABLE, null, null));
            }
        }

        Set<Integer> playedLengths = gamesByLength.keySet().stream()
                .filter(this.dailyLengths::contains)
                .collect(Collectors.toSet());
        Map<DailyBonusType, DailyBonus> bonusesByType = this.dailyBonusRepository
                .findAllByPlayer_IdAndBonusDate(playerId, date)
                .stream()
                .collect(Collectors.toMap(DailyBonus::getBonusType, bonus -> bonus, (first, second) -> first));

        DailyBonus firstWin = bonusesByType.get(DailyBonusType.FIRST_WIN);
        DailyBonus allDailies = bonusesByType.get(DailyBonusType.ALL_DAILIES);

        DailyBonusesDTO bonuses = new DailyBonusesDTO(
                firstWin != null,
                firstWin != null ? firstWin.getPoints() : FIRST_WIN_POINTS,
                allDailies != null,
                allDailies != null ? allDailies.getPoints() : ALL_DAILIES_POINTS,
                playedLengths.size(),
                this.dailyLengths.size()
        );

        return new DailyOverviewDTO(date, challengeNumber(date), dailies, bonuses);
    }

    @Override
    @Transactional
    public GameSessionResponseDTO startDailyChallenge(UUID playerId, int length) {
        if (!this.dailyLengths.contains(length)) {
            throw new DailyChallengeNotFoundException();
        }

        User player = this.userRepository.findById(playerId)
                .orElseThrow(UserDoesNotExistException::new);

        LocalDate date = today();
        ensureDailyChallenges(date);

        if (this.gameRepository.existsByPlayer_IdAndModeAndChallengeDateAndChallengeLength(
                playerId, GameMode.DAILY, date, length)) {
            throw new DailyChallengeAlreadyPlayedException();
        }

        Optional<GameSession> existingSession = this.gameSessionRepository
                .findByPlayer_IdAndModeAndChallengeDateAndChallengeLength(playerId, GameMode.DAILY, date, length);
        if (existingSession.isPresent()) {
            return toSessionResponse(existingSession.get());
        }

        DailyChallenge challenge = this.dailyChallengeRepository
                .findByChallengeDateAndWordLength(date, length)
                .orElseThrow(DailyChallengeNotFoundException::new);

        GameSession session = GameSession.builder()
                .player(player)
                .word(challenge.getWord())
                .guesses(new ArrayList<>())
                .mode(GameMode.DAILY)
                .challengeDate(date)
                .challengeLength(length)
                .build();

        this.gameSessionRepository.save(session);
        return toSessionResponse(session);
    }

    private void ensureDailyChallenges(LocalDate date) {
        for (Integer length : this.dailyLengths) {
            String word = wordForDate(date, length);
            this.dailyChallengeRepository.insertIfAbsent(UUID.randomUUID(), date, length, word);
        }
    }

    private String wordForDate(LocalDate date, int length) {
        List<String> pool = this.dailyWordPools.get(length);
        if (pool == null || pool.isEmpty()) {
            throw new DailyChallengeNotFoundException();
        }

        long dayIndex = ChronoUnit.DAYS.between(this.dailyStartDate, date);
        int poolIndex = (int) Math.floorMod(dayIndex, (long) pool.size());
        return pool.get(poolIndex);
    }

    private long challengeNumber(LocalDate date) {
        long dayIndex = ChronoUnit.DAYS.between(this.dailyStartDate, date);
        return Math.max(0L, dayIndex) + 1L;
    }

    private LocalDate today() {
        return LocalDate.now(this.gameZone);
    }

    private String pickRandomWord(UUID playerId) {
        String word;
        boolean notPlayable;

        do {
            int randomIndex = this.random.nextInt(words.size());
            word = words.get(randomIndex);
            notPlayable = this.gameRepository.existsByPlayerIdAndWord(playerId, word);
        } while (notPlayable);

        return word;
    }

    private String normalizeGuess(String rawGuess, int expectedLength) {
        if (rawGuess == null) {
            throw new InvalidGuessException();
        }

        String guess = rawGuess.trim().toLowerCase();
        if (guess.length() != expectedLength || !guess.matches("[a-z]+")) {
            throw new InvalidGuessException();
        }

        return guess;
    }

    private List<GuessLetterState> evaluateGuess(String word, String guess) {
        char[] wordChars = word.toCharArray();
        char[] guessChars = guess.toCharArray();
        GuessLetterState[] states = new GuessLetterState[guess.length()];
        Arrays.fill(states, GuessLetterState.WRONG);

        for (int i = 0; i < guess.length(); i++) {
            if (guessChars[i] == wordChars[i]) {
                states[i] = GuessLetterState.CORRECT;
                wordChars[i] = 0;
                guessChars[i] = 0;
            }
        }

        for (int i = 0; i < guess.length(); i++) {
            if (guessChars[i] == 0) {
                continue;
            }

            for (int j = 0; j < wordChars.length; j++) {
                if (wordChars[j] != 0 && wordChars[j] == guessChars[i]) {
                    states[i] = GuessLetterState.PARTIAL_CORRECT;
                    wordChars[j] = 0;
                    break;
                }
            }
        }

        return Arrays.asList(states);
    }

    private GameResponseDTO finishGame(GameSession session, GameStatus status) {
        int tries = session.getGuesses().size();
        Long points = generatePoints(session.getWord().length(), tries, session.getWord().length(), status);
        GameMode mode = session.getMode() != null ? session.getMode() : GameMode.FREE;

        Game game = Game.builder()
                .player(session.getPlayer())
                .word(session.getWord())
                .points(points)
                .normalizedScore(calculateNormalizedScore(points, session.getWord().length()))
                .status(status)
                .tries(tries)
                .guesses(new ArrayList<>(session.getGuesses()))
                .mode(mode)
                .challengeDate(session.getChallengeDate())
                .challengeLength(session.getChallengeLength())
                .build();

        Game savedGame = this.gameRepository.saveAndFlush(game);

        User player = session.getPlayer();
        LocalDate bonusDate = today();
        long totalAdded = points;
        List<DailyBonusAwardDTO> awardedBonuses = new ArrayList<>();

        if (status == GameStatus.WIN) {
            boolean awarded = this.dailyBonusRepository.insertIfAbsent(
                    UUID.randomUUID(), player.getId(), bonusDate,
                    DailyBonusType.FIRST_WIN.name(), FIRST_WIN_POINTS) > 0;
            if (awarded) {
                totalAdded += FIRST_WIN_POINTS;
                awardedBonuses.add(new DailyBonusAwardDTO(DailyBonusType.FIRST_WIN, FIRST_WIN_POINTS));
            }
        }

        List<Game> todayDailies = this.gameRepository
                .findByPlayer_IdAndModeAndChallengeDate(player.getId(), GameMode.DAILY, bonusDate);
        Set<Integer> completedLengths = todayDailies.stream()
                .map(Game::getChallengeLength)
                .filter(length -> length != null && this.dailyLengths.contains(length))
                .collect(Collectors.toSet());

        if (completedLengths.containsAll(this.dailyLengths)) {
            boolean awarded = this.dailyBonusRepository.insertIfAbsent(
                    UUID.randomUUID(), player.getId(), bonusDate,
                    DailyBonusType.ALL_DAILIES.name(), ALL_DAILIES_POINTS) > 0;
            if (awarded) {
                totalAdded += ALL_DAILIES_POINTS;
                awardedBonuses.add(new DailyBonusAwardDTO(DailyBonusType.ALL_DAILIES, ALL_DAILIES_POINTS));
            }
        }

        player.setTotalPoints(player.getTotalPoints() + totalAdded);
        List<AchievementDTO> newAchievements = this.achievementService.applyGameResult(player, savedGame);

        this.gameSessionRepository.delete(session);

        return GameResponseDTO.fromEntity(savedGame)
                .withBonuses(awardedBonuses)
                .withNewAchievements(newAchievements);
    }

    private GameSessionResponseDTO toSessionResponse(GameSession session) {
        List<SubmittedGuessDTO> submitted = session.getGuesses().stream()
                .map(guess -> new SubmittedGuessDTO(guess, evaluateGuess(session.getWord(), guess)))
                .toList();

        return new GameSessionResponseDTO(
                session.getId(),
                session.getWord().length(),
                session.getWord().length(),
                submitted,
                session.getMode() != null ? session.getMode() : GameMode.FREE,
                session.getChallengeDate(),
                session.getChallengeLength()
        );
    }

    private int calculateNormalizedScore(long points, int wordLength) {
        long maxPoints = generatePoints(wordLength, 1, wordLength, GameStatus.WIN);
        if (maxPoints <= 0) {
            return 0;
        }
        long normalized = Math.round(points * 10000.0 / maxPoints);
        return (int) Math.max(0L, Math.min(10000L, normalized));
    }

    private Long generatePoints(Integer guessesLength, Integer tries, Integer wordLength, GameStatus status) {
        long basePoints = wordLength * 25L;

        long difficultyBonus = (wordLength < 4 || wordLength > 12) ? 300L : 0L;

        long totalPoints = basePoints + difficultyBonus;

        if (status == GameStatus.WIN) {
            totalPoints += basePoints;

            int remainingGuesses = guessesLength - tries;
            if (remainingGuesses > 0) {
                long efficiencyBonus = Math.round(basePoints * (remainingGuesses / (double) guessesLength) * 3.0);

                totalPoints += efficiencyBonus;
            }
        }
        return totalPoints;
    }
}
