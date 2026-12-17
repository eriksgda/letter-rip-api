package com.eriksgda.guessCat.services.implementations;

import com.eriksgda.guessCat.exceptions.FileIsEmptyException;
import com.eriksgda.guessCat.exceptions.UserDoesNotExistException;
import com.eriksgda.guessCat.model.cats.Cat;
import com.eriksgda.guessCat.model.game.Game;
import com.eriksgda.guessCat.model.game.dto.GameMatchDTO;
import com.eriksgda.guessCat.model.game.dto.GameResponseDTO;
import com.eriksgda.guessCat.model.game.dto.GameStatus;
import com.eriksgda.guessCat.model.game.dto.GameWordResponseDTO;
import com.eriksgda.guessCat.repositories.CatRepository;
import com.eriksgda.guessCat.repositories.GameRepository;
import com.eriksgda.guessCat.services.GameService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

@Service
public class GameServiceImpl implements GameService {

    private final Random random;
    private final CatRepository catRepository;
    private final GameRepository gameRepository;

    @Value("${api.game.database.file}")
    private String file;

    private List<String> words;

    @PostConstruct
    public void loadWords() throws IOException {
        InputStream inputStream = getClass().getClassLoader().getResourceAsStream(file);

        if (inputStream == null) {
            throw new IOException("File does not exist: " + file);
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            List<String> lines = reader.lines().map(String::trim).toList();

            if (lines.isEmpty()) {
                throw new FileIsEmptyException();
            }
            this.words = lines;
        }
    }

    @Autowired
    public GameServiceImpl(CatRepository catRepository, GameRepository gameRepository) {
        this.catRepository = catRepository;
        this.gameRepository = gameRepository;
        this.random = new Random();
    }

    @Override
    public GameWordResponseDTO startNewGame(UUID playerId) {
        String word;
        boolean notPlayable;

        do {
            int randomIndex = this.random.nextInt(words.size());
            word = words.get(randomIndex);

            notPlayable = verifyIfWordIsNotPlayable(playerId, word);
        } while (notPlayable);

        return new GameWordResponseDTO(word, word.length(), word.length());
    }

    private boolean verifyIfWordIsNotPlayable(UUID playerId, String word) {
        return this.gameRepository.existsByPlayerIdAndWord(playerId, word);
    }

    @Override
    public GameResponseDTO registerGamePlayed(GameMatchDTO data, UUID playerId) {
        Optional<Cat> currentPlayer = this.catRepository.findById(playerId);

        if (currentPlayer.isPresent()) {
            Game gameMatch = Game.builder()
                    .player(currentPlayer.get())
                    .word(data.word())
                    .points(this.generatePoints(
                            data.word().length(),
                            data.tries(),
                            data.word().length(),
                            data.status()
                    ))
                    .status(data.status())
                    .tries(data.tries())
                    .guesses(data.guesses())
                    .playedIn(data.playedIn()).build();

            Game savedGame = this.gameRepository.save(gameMatch);

            Cat playerToUpdate = currentPlayer.get();
            playerToUpdate.setTotalPoints(playerToUpdate.getTotalPoints() + savedGame.getPoints());
            this.catRepository.save(playerToUpdate);

            return GameResponseDTO.fromEntity(savedGame);
        }
        throw new UserDoesNotExistException();
    }

    @Override
    public boolean verifyGuess(String guess) {
        return words.stream()
                .anyMatch(word -> word.equalsIgnoreCase(guess.trim()));
    }

    private Long generatePoints(Integer guessesLength, Integer tries, Integer wordLength, GameStatus status) {
        long basePoints = wordLength * 10L;

        long difficultyBonus = (wordLength < 4 || wordLength > 12) ? 300L : 0L;

        long totalPoints = basePoints + difficultyBonus;

        if (status == GameStatus.WIN) {
            int remainingGuesses = guessesLength - tries;
            if (remainingGuesses > 0) {
                long efficiencyBonus = (long) (basePoints * (remainingGuesses / (double) guessesLength) * 1.5);

                return totalPoints + efficiencyBonus;
            }
        }
        return totalPoints;
    }
}
