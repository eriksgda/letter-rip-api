package com.eriksgda.letterrip.exceptions;

public class GameNotFoundException extends RuntimeException {
    public GameNotFoundException() {
        super("Game not found.");
    }
}
