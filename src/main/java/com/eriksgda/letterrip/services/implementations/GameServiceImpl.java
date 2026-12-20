package com.eriksgda.letterrip.services.implementations;

import com.eriksgda.letterrip.exceptions.FileIsEmptyException;
import com.eriksgda.letterrip.exceptions.GameSessionNotFoundException;
import com.eriksgda.letterrip.exceptions.InvalidGuessException;
import com.eriksgda.letterrip.exceptions.UserDoesNotExistException;
import com.eriksgda.letterrip.model.game.Game;
import com.eriksgda.letterrip.model.game.GameSession;
import com.eriksgda.letterrip.model.game.dto.GameResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameSessionResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameStatus;
import com.eriksgda.letterrip.model.game.dto.GuessLetterState;
import com.eriksgda.letterrip.model.game.dto.GuessResultDTO;
import com.eriksgda.letterrip.model.game.dto.SubmittedGuessDTO;
import com.eriksgda.letterrip.model.user.User;
import com.eriksgda.letterrip.repositories.GameRepository;
import com.eriksgda.letterrip.repositories.GameSessionRepository;
import com.eriksgda.letterrip.repositories.UserRepository;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

@Service
public class GameServiceImpl implements GameService {

    private final Random random;
    private final UserRepository userRepository;
    private final GameRepository gameRepository;
    private final GameSessionRepository gameSessionRepository;

    @Value("${api.game.database.file}")
    private String file;

    private List<String> words;
    private Set<String> wordSet;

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
    }

    @Autowired
    public GameServiceImpl(
            UserRepository userRepository,
            GameRepository gameRepository,
            GameSessionRepository gameSessionRepository
    ) {
        this.userRepository = userRepository;
        this.gameRepository = gameRepository;
        this.gameSessionRepository = gameSessionRepository;
        this.random = new Random();
    }

    @Override
    @Transactional
    public GameSessionResponseDTO startNewGame(UUID playerId) {
        User player = this.userRepository.findById(playerId)
                .orElseThrow(UserDoesNotExistException::new);

        this.gameSessionRepository.findByPlayer_Id(playerId).ifPresent(session -> {
            this.gameSessionRepository.delete(session);
            this.gameSessionRepository.flush();
        });

        String word = pickRandomWord(playerId);

        GameSession session = GameSession.builder()
                .player(player)
                .word(word)
                .guesses(new ArrayList<>())
                .build();

        this.gameSessionRepository.save(session);
        return toSessionResponse(session);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GameSessionResponseDTO> getActiveSession(UUID playerId) {
        return this.gameSessionRepository.findByPlayer_Id(playerId).map(this::toSessionResponse);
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

        Game game = Game.builder()
                .player(session.getPlayer())
                .word(session.getWord())
                .points(points)
                .status(status)
                .tries(tries)
                .guesses(new ArrayList<>(session.getGuesses()))
                .build();

        Game savedGame = this.gameRepository.saveAndFlush(game);

        User player = session.getPlayer();
        player.setTotalPoints(player.getTotalPoints() + points);
        this.userRepository.save(player);

        this.gameSessionRepository.delete(session);

        return GameResponseDTO.fromEntity(savedGame);
    }

    private GameSessionResponseDTO toSessionResponse(GameSession session) {
        List<SubmittedGuessDTO> submitted = session.getGuesses().stream()
                .map(guess -> new SubmittedGuessDTO(guess, evaluateGuess(session.getWord(), guess)))
                .toList();

        return new GameSessionResponseDTO(
                session.getId(),
                session.getWord().length(),
                session.getWord().length(),
                submitted
        );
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
