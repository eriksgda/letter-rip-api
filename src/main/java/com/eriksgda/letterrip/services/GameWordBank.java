package com.eriksgda.letterrip.services;

import com.eriksgda.letterrip.exceptions.FileIsEmptyException;
import com.eriksgda.letterrip.exceptions.InvalidGuessException;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class GameWordBank {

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

    public List<String> getWords() {
        return this.words;
    }

    public boolean contains(String word) {
        return this.wordSet.contains(word);
    }

    public String normalizeGuess(String rawGuess, int expectedLength) {
        if (rawGuess == null) {
            throw new InvalidGuessException();
        }

        String guess = rawGuess.trim().toLowerCase();
        if (guess.length() != expectedLength || !guess.matches("[a-z]+")) {
            throw new InvalidGuessException();
        }

        return guess;
    }
}
