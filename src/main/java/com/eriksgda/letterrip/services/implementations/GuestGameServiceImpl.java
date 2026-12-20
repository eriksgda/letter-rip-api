package com.eriksgda.letterrip.services.implementations;

import com.eriksgda.letterrip.exceptions.GameSessionNotFoundException;
import com.eriksgda.letterrip.exceptions.InvalidGuessException;
import com.eriksgda.letterrip.model.game.GameMode;
import com.eriksgda.letterrip.model.game.dto.GameResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameSessionResponseDTO;
import com.eriksgda.letterrip.model.game.dto.GameStatus;
import com.eriksgda.letterrip.model.game.dto.GuessLetterState;
import com.eriksgda.letterrip.model.game.dto.GuessResultDTO;
import com.eriksgda.letterrip.model.game.dto.SubmittedGuessDTO;
import com.eriksgda.letterrip.services.GameWordBank;
import com.eriksgda.letterrip.services.GuessEvaluator;
import com.eriksgda.letterrip.services.GuestGameService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GuestGameServiceImpl implements GuestGameService {

    private final GameWordBank wordBank;
    private final Random random;
    private final Map<UUID, GuestSession> sessions = new ConcurrentHashMap<>();

    @Value("${api.game.guest.ttl-hours:24}")
    private long ttlHours;

    private Duration sessionTtl;

    @Autowired
    public GuestGameServiceImpl(GameWordBank wordBank) {
        this.wordBank = wordBank;
        this.random = new Random();
    }

    @PostConstruct
    void initialize() {
        long hours = this.ttlHours > 0 ? this.ttlHours : 24L;
        this.sessionTtl = Duration.ofHours(hours);
    }

    @Override
    public GameSessionResponseDTO startGame() {
        cleanupExpired();
        List<String> words = this.wordBank.getWords();
        String word = words.get(this.random.nextInt(words.size()));
        GuestSession session = new GuestSession(UUID.randomUUID(), word);
        this.sessions.put(session.id, session);
        return toSessionResponse(session);
    }

    @Override
    public GameSessionResponseDTO getSession(UUID sessionId) {
        cleanupExpired();
        GuestSession session = this.sessions.get(sessionId);
        if (session == null) {
            throw new GameSessionNotFoundException();
        }

        synchronized (session) {
            ensureActive(sessionId, session);
            session.lastAccessedAt = Instant.now();
            return toSessionResponse(session);
        }
    }

    @Override
    public GuessResultDTO submitGuess(UUID sessionId, String rawGuess) {
        cleanupExpired();
        GuestSession session = this.sessions.get(sessionId);
        if (session == null) {
            throw new GameSessionNotFoundException();
        }

        synchronized (session) {
            ensureActive(sessionId, session);
            session.lastAccessedAt = Instant.now();

            int wordLength = session.word.length();
            String guess = this.wordBank.normalizeGuess(rawGuess, wordLength);
            if (!this.wordBank.contains(guess)) {
                throw new InvalidGuessException();
            }

            session.guesses.add(guess);
            List<GuessLetterState> letters = GuessEvaluator.evaluate(session.word, guess);
            boolean won = letters.stream().allMatch(state -> state == GuessLetterState.CORRECT);
            boolean defeated = session.guesses.size() >= wordLength;
            boolean finished = won || defeated;

            GameResponseDTO result = null;
            if (finished) {
                this.sessions.remove(sessionId);
                result = toResult(session, won ? GameStatus.WIN : GameStatus.DEFEAT);
            }

            return new GuessResultDTO(session.id, guess, letters, finished, result);
        }
    }

    @Override
    public GameResponseDTO giveUp(UUID sessionId) {
        cleanupExpired();
        GuestSession session = this.sessions.get(sessionId);
        if (session == null) {
            throw new GameSessionNotFoundException();
        }

        synchronized (session) {
            ensureActive(sessionId, session);
            this.sessions.remove(sessionId);
            return toResult(session, GameStatus.GIVE_UP);
        }
    }

    private void ensureActive(UUID sessionId, GuestSession session) {
        if (this.sessions.get(sessionId) != session || isExpired(session)) {
            this.sessions.remove(sessionId);
            throw new GameSessionNotFoundException();
        }
    }

    private void cleanupExpired() {
        if (this.sessions.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        this.sessions.entrySet().removeIf(entry -> {
            GuestSession session = entry.getValue();
            return session.lastAccessedAt.plus(this.sessionTtl).isBefore(now);
        });
    }

    private boolean isExpired(GuestSession session) {
        return session.lastAccessedAt.plus(this.sessionTtl).isBefore(Instant.now());
    }

    private GameSessionResponseDTO toSessionResponse(GuestSession session) {
        List<SubmittedGuessDTO> submitted = session.guesses.stream()
                .map(guess -> new SubmittedGuessDTO(guess, GuessEvaluator.evaluate(session.word, guess)))
                .toList();

        return new GameSessionResponseDTO(
                session.id,
                session.word.length(),
                session.word.length(),
                submitted,
                GameMode.FREE,
                null,
                null
        );
    }

    private GameResponseDTO toResult(GuestSession session, GameStatus status) {
        return new GameResponseDTO(
                session.id,
                session.word,
                0L,
                status,
                session.guesses.size(),
                List.copyOf(session.guesses),
                LocalDateTime.now(),
                GameMode.FREE,
                null,
                null,
                List.of(),
                List.of()
        );
    }

    private static final class GuestSession {
        private final UUID id;
        private final String word;
        private final List<String> guesses = new ArrayList<>();
        private volatile Instant lastAccessedAt;

        private GuestSession(UUID id, String word) {
            this.id = id;
            this.word = word;
            this.lastAccessedAt = Instant.now();
        }
    }
}
