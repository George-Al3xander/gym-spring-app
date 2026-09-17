package io.github.george_al3xander.apigateway.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.common.dto.auth.CredentialsDTO;
import io.github.george_al3xander.apigateway.dto.auth.ChangeLoginRequest;
import io.github.george_al3xander.apigateway.model.Token;
import io.github.george_al3xander.apigateway.service.AuthenticationService;
import io.github.george_al3xander.apigateway.service.BruteForceProtectionService;
import io.github.george_al3xander.apigateway.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthenticationControllerTest {

    @Mock
    private AuthenticationService authenticationService;

    @Mock
    private BruteForceProtectionService bruteForceProtectionService;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthenticationController controller;

    private MockMvc mockMvc;

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setValidator(validator)
                .build();
    }

    @Test
    void login_ShouldReturn200_AndJwtToken() throws Exception {
        CredentialsDTO credentials =
                new CredentialsDTO("john", "1234567890");

        Token token = new Token();
        token.setToken("jwt-token");

        when(authenticationService.authenticate(credentials))
                .thenReturn(true);

        when(jwtService.saveToken("john"))
                .thenReturn(token);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(credentials)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"));
    }

    @Test
    void login_ShouldReturn401_WhenCredentialsInvalid() throws Exception {
        CredentialsDTO credentials =
                new CredentialsDTO("john", "1234567890");

        when(authenticationService.authenticate(credentials))
                .thenReturn(false);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(credentials)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(jwtService);
    }

    @Test
    void changeLogin_ShouldReturn200_AndChangePassword() throws Exception {
        ChangeLoginRequest request =
                new ChangeLoginRequest(
                        "john",
                        "oldPassword",
                        "abcdefghij"
                );

        mockMvc.perform(put("/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<ChangeLoginRequest> requestCaptor =
                ArgumentCaptor.forClass(ChangeLoginRequest.class);

        verify(authenticationService)
                .changePassword(requestCaptor.capture());

        assertEquals(
                "john",
                requestCaptor.getValue().getUsername()
        );
        assertEquals(
                "oldPassword",
                requestCaptor.getValue().getOldPassword()
        );
        assertEquals(
                "abcdefghij",
                requestCaptor.getValue().getNewPassword()
        );
    }

    @Test
    void login_ShouldReturn400_WhenPasswordTooShort() throws Exception {
        CredentialsDTO credentials =
                new CredentialsDTO("john", "short");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(credentials)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authenticationService);
    }

    @Test
    void changeLogin_ShouldReturn400_WhenPasswordInvalid() throws Exception {
        ChangeLoginRequest request =
                new ChangeLoginRequest(
                        "username",
                        "oldPassword",
                        "123"
                );

        mockMvc.perform(put("/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authenticationService);
    }

    @Test
    void changeLogin_ShouldReturn400_WhenOldPasswordMissing() throws Exception {
        ChangeLoginRequest request =
                new ChangeLoginRequest(
                        null,
                        null,
                        "abcdefghij"
                );

        mockMvc.perform(put("/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authenticationService);
    }

    @Test
    void logout_ShouldReturn204_AndRevokeCurrentToken() throws Exception {
        String token = "jwt-token";

        mockMvc.perform(post("/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        verify(jwtService).revokeUserToken(token);
    }

    @Test
    void logoutAll_ShouldReturn204_AndRevokeAllUserTokens() throws Exception {
        String token = "jwt-token";
        String username = "john";

        when(jwtService.extractUsername(token))
                .thenReturn(username);

        mockMvc.perform(post("/auth/logout-all")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        verify(jwtService).extractUsername(token);
        verify(jwtService).revokeAllUserTokens(username);
    }
}
