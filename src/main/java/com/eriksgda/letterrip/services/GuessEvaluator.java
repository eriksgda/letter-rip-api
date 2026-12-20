package com.eriksgda.letterrip.services;

import com.eriksgda.letterrip.model.game.dto.GuessLetterState;

import java.util.Arrays;
import java.util.List;

public final class GuessEvaluator {

    private GuessEvaluator() {
    }

    public static List<GuessLetterState> evaluate(String word, String guess) {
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
}
