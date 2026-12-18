package com.eriksgda.letterrip.exceptions;

public class GameSessionNotFoundException extends RuntimeException {
    public GameSessionNotFoundException() {
        super("Game session not found.");
    }
}
