package com.eriksgda.letterrip.services;

import com.eriksgda.letterrip.model.game.dto.GuessLetterState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GuessEvaluatorTest {

    @Test
    void marksExactGuessAsAllCorrect() {
        assertThat(GuessEvaluator.evaluate("termo", "termo"))
                .containsExactly(
                        GuessLetterState.CORRECT,
                        GuessLetterState.CORRECT,
                        GuessLetterState.CORRECT,
                        GuessLetterState.CORRECT,
                        GuessLetterState.CORRECT
                );
    }

    @Test
    void marksCorrectAndPartialLettersInDifferentPositions() {
        assertThat(GuessEvaluator.evaluate("casa", "acsa"))
                .containsExactly(
                        GuessLetterState.PARTIAL_CORRECT,
                        GuessLetterState.PARTIAL_CORRECT,
                        GuessLetterState.CORRECT,
                        GuessLetterState.CORRECT
                );
    }

    @Test
    void doesNotReuseMatchedLettersForRepeatedGuesses() {
        assertThat(GuessEvaluator.evaluate("casa", "aaab"))
                .containsExactly(
                        GuessLetterState.PARTIAL_CORRECT,
                        GuessLetterState.CORRECT,
                        GuessLetterState.WRONG,
                        GuessLetterState.WRONG
                );
    }

    @Test
    void marksLettersAbsentFromWordAsWrong() {
        assertThat(GuessEvaluator.evaluate("casa", "xyzq"))
                .isEqualTo(List.of(
                        GuessLetterState.WRONG,
                        GuessLetterState.WRONG,
                        GuessLetterState.WRONG,
                        GuessLetterState.WRONG
                ));
    }
}
