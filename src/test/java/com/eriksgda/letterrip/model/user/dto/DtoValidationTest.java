package com.eriksgda.letterrip.model.user.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DtoValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    private void assertInvalid(Object dto, String property, String message) {
        Set<ConstraintViolation<Object>> violations = validator.validate(dto);
        assertThat(violations)
                .anySatisfy(violation -> {
                    assertThat(violation.getPropertyPath().toString()).isEqualTo(property);
                    assertThat(violation.getMessage()).isEqualTo(message);
                });
    }

    private void assertValid(Object dto) {
        assertThat(validator.validate(dto)).isEmpty();
    }

    @Test
    void registerAndLoginAcceptsValidBoundaryValues() {
        assertValid(new RegisterAndLoginDTO("abc", "123456"));
        assertValid(new RegisterAndLoginDTO("abcdefghijkl", "a".repeat(80)));
    }

    @Test
    void registerAndLoginRejectsBlankUsername() {
        assertInvalid(new RegisterAndLoginDTO("", "123456"), "username", "Username cannot be blank.");
    }

    @Test
    void registerAndLoginRejectsShortAndLongUsername() {
        assertInvalid(new RegisterAndLoginDTO("ab", "123456"), "username",
                "Username must be between 3 and 12 characters.");
        assertInvalid(new RegisterAndLoginDTO("abcdefghijklm", "123456"), "username",
                "Username must be between 3 and 12 characters.");
    }

    @Test
    void registerAndLoginRejectsBlankPassword() {
        assertInvalid(new RegisterAndLoginDTO("player1", ""), "password", "Password cannot be blank.");
    }

    @Test
    void registerAndLoginRejectsShortAndLongPassword() {
        assertInvalid(new RegisterAndLoginDTO("player1", "12345"), "password",
                "Password must be between 6 and 80 characters.");
        assertInvalid(new RegisterAndLoginDTO("player1", "a".repeat(81)), "password",
                "Password must be between 6 and 80 characters.");
    }

    @Test
    void updateAcceptsValidBoundaryValues() {
        assertValid(new UpdateDTO("abc", "123456"));
        assertValid(new UpdateDTO("abcdefghijkl", "a".repeat(80)));
    }

    @Test
    void updateRejectsInvalidUsername() {
        assertInvalid(new UpdateDTO("ab", "123456"), "newUsername",
                "Username must be between 3 and 12 characters.");
        assertInvalid(new UpdateDTO("", "123456"), "newUsername", "Username cannot be blank.");
    }

    @Test
    void updateRejectsInvalidPassword() {
        assertInvalid(new UpdateDTO("player1", "12345"), "newPassword",
                "Password must be between 6 and 80 characters.");
        assertInvalid(new UpdateDTO("player1", "a".repeat(81)), "newPassword",
                "Password must be between 6 and 80 characters.");
        assertInvalid(new UpdateDTO("player1", ""), "newPassword", "Password cannot be blank.");
    }
}
