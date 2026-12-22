package com.eriksgda.letterrip.infra.security.implementation;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.eriksgda.letterrip.model.user.User;
import com.eriksgda.letterrip.model.user.UserRoles;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenServiceImplTest {

    private static final String SECRET = "test-secret-with-enough-length";

    private User user() {
        return User.builder()
                .id(UUID.randomUUID())
                .username("player1")
                .password("encoded")
                .role(UserRoles.USER)
                .build();
    }

    private TokenServiceImpl service(String secret, String... activeProfiles) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(activeProfiles);
        TokenServiceImpl service = new TokenServiceImpl(environment);
        ReflectionTestUtils.setField(service, "secret", secret);
        service.init();
        return service;
    }

    @Test
    void accessTokenCarriesAccessTypeAndValidates() {
        TokenServiceImpl service = service(SECRET, "dev");
        User user = user();

        String accessToken = service.generateToken(user);

        assertThat(JWT.decode(accessToken).getClaim("type").asString()).isEqualTo("access");
        assertThat(service.validateToken(accessToken)).isEqualTo("player1");
    }

    @Test
    void refreshTokenIsRejectedAsAccessToken() {
        TokenServiceImpl service = service(SECRET, "dev");
        User user = user();

        String refreshToken = service.generateRefreshToken(user);

        assertThat(JWT.decode(refreshToken).getClaim("type").asString()).isEqualTo("refresh");
        assertThat(service.validateToken(refreshToken)).isEmpty();
        assertThat(service.getUsernameFromRefreshToken(refreshToken)).isEqualTo("player1");
    }

    @Test
    void accessTokenIsRejectedAsRefreshToken() {
        TokenServiceImpl service = service(SECRET, "dev");
        String accessToken = service.generateToken(user());

        assertThat(service.getUsernameFromRefreshToken(accessToken)).isNull();
    }

    @Test
    void legacyAccessTokenWithoutTypeClaimIsRejected() {
        TokenServiceImpl service = service(SECRET, "dev");
        String legacyToken = JWT.create()
                .withIssuer("letter-rip")
                .withSubject("player1")
                .withExpiresAt(Instant.now().plusSeconds(300))
                .sign(Algorithm.HMAC256(SECRET));

        assertThat(service.validateToken(legacyToken)).isEmpty();
    }

    @Test
    void expiredAccessTokenIsRejected() {
        TokenServiceImpl service = service(SECRET, "dev");
        String expiredToken = JWT.create()
                .withIssuer("letter-rip")
                .withSubject("player1")
                .withClaim("type", "access")
                .withExpiresAt(Instant.now().minusSeconds(60))
                .sign(Algorithm.HMAC256(SECRET));

        assertThat(service.validateToken(expiredToken)).isEmpty();
    }

    @Test
    void expiredRefreshTokenIsRejected() {
        TokenServiceImpl service = service(SECRET, "dev");
        String expiredToken = JWT.create()
                .withIssuer("letter-rip")
                .withSubject("player1")
                .withClaim("type", "refresh")
                .withExpiresAt(Instant.now().minusSeconds(60))
                .sign(Algorithm.HMAC256(SECRET));

        assertThat(service.getUsernameFromRefreshToken(expiredToken)).isNull();
    }

    @Test
    void prodRejectsDefaultBlankAndNullSecret() {
        for (String secret : new String[]{"default-dev-key", "", "   ", null}) {
            MockEnvironment environment = new MockEnvironment();
            environment.setActiveProfiles("prod");
            TokenServiceImpl service = new TokenServiceImpl(environment);
            ReflectionTestUtils.setField(service, "secret", secret);

            assertThatThrownBy(service::init)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("JWT secret");
        }
    }

    @Test
    void prodAcceptsCustomSecret() {
        TokenServiceImpl service = service(SECRET, "prod");

        assertThat(service.validateToken(service.generateToken(user()))).isEqualTo("player1");
    }

    @Test
    void devAcceptsDefaultSecret() {
        TokenServiceImpl service = service("default-dev-key", "dev");

        assertThat(service.validateToken(service.generateToken(user()))).isEqualTo("player1");
    }
}
