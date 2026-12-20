package com.eriksgda.letterrip.exceptions;

public class DailyChallengeAlreadyPlayedException extends RuntimeException {
    public DailyChallengeAlreadyPlayedException() {
        super("This daily challenge was already played today.");
    }
}
