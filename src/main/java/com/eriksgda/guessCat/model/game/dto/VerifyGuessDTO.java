package com.eriksgda.guessCat.model.game.dto;

public record VerifyGuessDTO(boolean isValid) {

    public static VerifyGuessDTO build(boolean isValid) {
        return new VerifyGuessDTO(isValid);
    }
}
