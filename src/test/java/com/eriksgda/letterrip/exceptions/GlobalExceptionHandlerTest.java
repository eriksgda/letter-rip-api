package com.eriksgda.letterrip.exceptions;

import com.eriksgda.letterrip.model.user.dto.RegisterAndLoginDTO;
import jakarta.validation.Valid;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @ParameterizedTest
    @CsvSource({
            "invalid-guess, 400, Invalid guess.",
            "invalid-history, 400, Invalid page.",
            "invalid-leaderboard, 400, Invalid leaderboard period.",
            "username-exists, 400, Username already exist.",
            "invalid-credentials, 401, Invalid credentials.",
            "invalid-refresh, 401, Invalid refresh token",
            "game-not-found, 404, Game not found.",
            "session-not-found, 404, Game session not found.",
            "daily-not-found, 404, Daily challenge not found.",
            "user-not-found, 404, User does nto exist.",
            "daily-played, 409, This daily challenge was already played today.",
            "data-integrity, 400, Invalid request data.",
            "resource-not-found, 404, Resource not found.",
            "method-not-allowed, 405, Method not allowed."
    })
    void mapsKnownExceptions(String kind, int expectedStatus, String expectedMessage) throws Exception {
        mockMvc.perform(get("/test/throw/{kind}", kind))
                .andExpect(status().is(expectedStatus))
                .andExpect(content().string(expectedMessage));
    }

    @Test
    void mapsValidationFailureToBadRequestWithPlainMessage() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(anyOf(
                        is("Username must be between 3 and 12 characters."),
                        is("Password must be between 6 and 80 characters.")
                )));
    }

    @Test
    void mapsMalformedJsonToBadRequest() throws Exception {
        mockMvc.perform(post("/test/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Invalid request body."));
    }

    @Test
    void mapsMissingBodyToBadRequest() throws Exception {
        mockMvc.perform(post("/test/body")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Invalid request body."));
    }

    @Test
    void mapsUnsupportedMediaTypeToUnsupportedMediaTypeStatus() throws Exception {
        mockMvc.perform(post("/test/body")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().string("Unsupported media type."));
    }

    @Test
    void mapsUnexpectedErrorToGenericServerErrorAndLogsContext(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/test/throw/{kind}", "unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(GlobalExceptionHandler.GENERIC_ERROR_MESSAGE));

        org.assertj.core.api.Assertions.assertThat(output.getAll())
                .contains("Unexpected error handling GET /test/throw/unexpected")
                .contains("database password leaked");
    }

    @RestController
    @RequestMapping("/test")
    static class ThrowingController {

        @PostMapping("/validate")
        String validate(@Valid @RequestBody RegisterAndLoginDTO data) {
            return "ok";
        }

        @PostMapping("/body")
        String body(@RequestBody Map<String, Object> body) {
            return "ok";
        }

        @GetMapping("/throw/{kind}")
        String throwException(@PathVariable String kind) throws Exception {
            switch (kind) {
                case "invalid-guess":
                    throw new InvalidGuessException();
                case "invalid-history":
                    throw new InvalidHistoryRequestException("Invalid page.");
                case "invalid-leaderboard":
                    throw new InvalidLeaderboardRequestException("Invalid leaderboard period.");
                case "username-exists":
                    throw new UsernameAlreadyExistException();
                case "invalid-credentials":
                    throw new InvalidCredentialsException();
                case "invalid-refresh":
                    throw new InvalidRefreshTokenException();
                case "game-not-found":
                    throw new GameNotFoundException();
                case "session-not-found":
                    throw new GameSessionNotFoundException();
                case "daily-not-found":
                    throw new DailyChallengeNotFoundException();
                case "user-not-found":
                    throw new UserDoesNotExistException();
                case "daily-played":
                    throw new DailyChallengeAlreadyPlayedException();
                case "data-integrity":
                    throw new DataIntegrityViolationException("duplicate key value violates unique constraint");
                case "unexpected":
                    throw new IllegalStateException("database password leaked");
                case "resource-not-found":
                    throw new NoResourceFoundException(HttpMethod.GET, "/missing");
                case "method-not-allowed":
                    throw new HttpRequestMethodNotSupportedException("PUT");
                default:
                    throw new IllegalArgumentException("Unknown kind: " + kind);
            }
        }
    }
}
