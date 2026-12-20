package com.eriksgda.letterrip.exceptions;

public class InvalidLeaderboardRequestException extends RuntimeException {
    public InvalidLeaderboardRequestException(String message) {
        super(message);
    }
}
