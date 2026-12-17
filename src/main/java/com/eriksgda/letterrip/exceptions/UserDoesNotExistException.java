package com.eriksgda.letterrip.exceptions;

public class UserDoesNotExistException extends RuntimeException {
    public UserDoesNotExistException() {
        super("User does nto exist.");
    }
}
