package com.eriksgda.letterrip.exceptions;

public class DailyChallengeNotFoundException extends RuntimeException {
    public DailyChallengeNotFoundException() {
        super("Daily challenge not found.");
    }
}
