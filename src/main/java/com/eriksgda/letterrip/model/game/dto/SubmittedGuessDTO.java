package com.eriksgda.letterrip.model.game.dto;

import java.util.List;

public record SubmittedGuessDTO(String guess, List<GuessLetterState> letters) {
}
