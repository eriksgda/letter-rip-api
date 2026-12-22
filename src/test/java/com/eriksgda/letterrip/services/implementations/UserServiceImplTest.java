package com.eriksgda.letterrip.services.implementations;

import com.eriksgda.letterrip.exceptions.InvalidCredentialsException;
import com.eriksgda.letterrip.exceptions.UsernameAlreadyExistException;
import com.eriksgda.letterrip.infra.security.TokenService;
import com.eriksgda.letterrip.model.user.User;
import com.eriksgda.letterrip.model.user.UserRoles;
import com.eriksgda.letterrip.model.user.dto.RegisterAndLoginDTO;
import com.eriksgda.letterrip.model.user.dto.UpdateDTO;
import com.eriksgda.letterrip.repositories.GameRepository;
import com.eriksgda.letterrip.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceImplTest {

    private UserRepository userRepository;
    private AuthenticationManager authenticationManager;
    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        GameRepository gameRepository = mock(GameRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        authenticationManager = mock(AuthenticationManager.class);
        TokenService tokenService = mock(TokenService.class);
        service = new UserServiceImpl(userRepository, gameRepository, passwordEncoder, authenticationManager, tokenService);
    }

    @Test
    void mapsBadCredentialsToInvalidCredentials() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> service.authenticate(new RegisterAndLoginDTO("player1", "secret1")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void propagatesWrappedDataAccessFailureInsteadOfInvalidCredentials() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new InternalAuthenticationServiceException("db down",
                        new DataAccessResourceFailureException("connection refused")));

        assertThatThrownBy(() -> service.authenticate(new RegisterAndLoginDTO("player1", "secret1")))
                .isInstanceOf(InternalAuthenticationServiceException.class)
                .isNotInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void propagatesDirectDataAccessFailureInsteadOfInvalidCredentials() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new DataAccessResourceFailureException("connection refused"));

        assertThatThrownBy(() -> service.authenticate(new RegisterAndLoginDTO("player1", "secret1")))
                .isInstanceOf(DataAccessResourceFailureException.class);
    }

    @Test
    void updateRejectsUsernameAlreadyUsedByAnotherPlayer() {
        UUID playerId = UUID.randomUUID();
        User player = User.builder()
                .id(playerId)
                .username("player1")
                .password("encoded")
                .role(UserRoles.USER)
                .build();
        when(userRepository.findById(playerId)).thenReturn(Optional.of(player));
        when(userRepository.existsByUsername("taken")).thenReturn(true);

        assertThatThrownBy(() -> service.update(new UpdateDTO("taken", "secret1"), playerId))
                .isInstanceOf(UsernameAlreadyExistException.class)
                .hasMessage("Username already exist.");
        verify(userRepository, never()).save(any(User.class));
    }
}
