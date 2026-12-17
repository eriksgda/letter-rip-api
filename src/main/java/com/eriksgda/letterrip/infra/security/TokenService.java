package com.eriksgda.letterrip.infra.security;

import com.eriksgda.letterrip.model.user.User;

public interface TokenService {
    String generateToken(User data);
    String validateToken(String token);

    String generateRefreshToken(User data);
    String getUsernameFromRefreshToken(String token);

    boolean isRefreshTokenExpired(String token);
}
