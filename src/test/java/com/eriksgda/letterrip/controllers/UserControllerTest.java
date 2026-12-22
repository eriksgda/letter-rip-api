package com.eriksgda.letterrip.controllers;

import com.eriksgda.letterrip.exceptions.GlobalExceptionHandler;
import com.eriksgda.letterrip.exceptions.UsernameAlreadyExistException;
import com.eriksgda.letterrip.infra.security.CustomUserDetails;
import com.eriksgda.letterrip.model.user.User;
import com.eriksgda.letterrip.model.user.UserRoles;
import com.eriksgda.letterrip.model.user.dto.UpdateDTO;
import com.eriksgda.letterrip.services.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserControllerTest {

    private UserService userService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registerRejectsInvalidUsernameBeforeCallingService() throws Exception {
        mockMvc.perform(post("/user/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"password\":\"123456\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Username must be between 3 and 12 characters."));

        verifyNoInteractions(userService);
    }

    @Test
    void loginRejectsInvalidPasswordBeforeCallingService() throws Exception {
        mockMvc.perform(post("/user/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"player1\",\"password\":\"12345\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Password must be between 6 and 80 characters."));

        verifyNoInteractions(userService);
    }

    @Test
    void updateReturnsBadRequestWhenUsernameAlreadyExists() throws Exception {
        User user = User.builder()
                .id(java.util.UUID.randomUUID())
                .username("player1")
                .password("encoded")
                .role(UserRoles.USER)
                .build();
        CustomUserDetails currentPlayer = new CustomUserDetails(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(currentPlayer, null, currentPlayer.getAuthorities()));
        when(userService.update(any(UpdateDTO.class), eq(user.getId())))
                .thenThrow(new UsernameAlreadyExistException());

        mockMvc.perform(patch("/user/account/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newUsername\":\"taken\",\"newPassword\":\"secret1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Username already exist."));
    }
}
