package com.eriksgda.letterrip.exceptions;

public class InvalidHistoryRequestException extends RuntimeException {
    public InvalidHistoryRequestException(String message) {
        super(message);
    }
}
