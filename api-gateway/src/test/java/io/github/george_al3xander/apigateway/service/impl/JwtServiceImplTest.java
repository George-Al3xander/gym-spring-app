package io.github.george_al3xander.apigateway.service.impl;

import io.github.common.auth.jwt.JwtUtil;
import io.github.george_al3xander.apigateway.model.Token;
import io.github.george_al3xander.apigateway.model.User;
import io.github.george_al3xander.apigateway.repository.TokenRepository;
import io.github.george_al3xander.apigateway.repository.UserRepository;
import io.github.george_al3xander.apigateway.service.JwtService;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TokenRepository tokenRepository;

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtUtil jwtUtil = new JwtUtil(
                "VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdTZWN1cmVTZWNyZXRLZXk=",
                Duration.ofMinutes(30)
        );

        jwtService = new JwtServiceImpl(jwtUtil, userRepository, tokenRepository);
    }

    @Test
    void givenValidUsername_whenSaveToken_thenReturnsValidJwtToken() {

        String username = "john.doe";

        User user = new User();
        user.setUsername(username);

        when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(user));

        when(tokenRepository.save(any(Token.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Token token = jwtService.saveToken(username);

        assertNotNull(token);
        assertNotNull(token.getToken());
        assertFalse(token.getToken().isBlank());

        verify(userRepository).findByUsername(username);
        verify(tokenRepository).save(any(Token.class));
    }

    @Test
    void givenGeneratedToken_whenExtractUsername_thenReturnsOriginalUsername() {

        String username = "john.doe";

        User user = new User();
        user.setUsername(username);

        when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(user));

        when(tokenRepository.save(any(Token.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Token token = jwtService.saveToken(username);

        String extractedUsername =
                jwtService.extractUsername(token.getToken());

        assertEquals(username, extractedUsername);
    }

    @Test
    void givenMalformedToken_whenExtractUsername_thenThrowsException() {

        String invalidToken = "invalid.jwt.token";

        assertThrows(
                Exception.class,
                () -> jwtService.extractUsername(invalidToken)
        );
    }

    @Test
    void givenMatchingUsernameAndValidToken_whenIsTokenValid_thenReturnsTrue() {

        String username = "john.doe";

        User user = new User();
        user.setUsername(username);

        when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(user));

        when(tokenRepository.save(any(Token.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Token token = jwtService.saveToken(username);

        when(tokenRepository.findByToken(token.getToken()))
                .thenReturn(Optional.of(token));

        boolean result =
                jwtService.isTokenValid(
                        token.getToken(),
                        username
                );

        assertTrue(result);
    }

    @Test
    void givenDifferentUsernameAndValidToken_whenIsTokenValid_thenReturnsFalse() {

        String username = "john.doe";

        User user = new User();
        user.setUsername(username);

        when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(user));

        when(tokenRepository.save(any(Token.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Token token = jwtService.saveToken(username);

        boolean result =
                jwtService.isTokenValid(
                        token.getToken(),
                        "jane.doe"
                );

        assertFalse(result);

        verify(tokenRepository, never()).findByToken(anyString());
    }

    @Test
    void givenExpiredToken_whenIsTokenValid_thenReturnsFalse() {

        String username = "john.doe";


        String expiredToken =
                Jwts.builder()
                        .subject(username)
                        .issuedAt(
                                new Date(
                                        System.currentTimeMillis() - 20000
                                )
                        )
                        .expiration(
                                new Date(
                                        System.currentTimeMillis() - 10000
                                )
                        )
                        .compact();

        boolean result =
                jwtService.isTokenValid(
                        expiredToken,
                        username
                );

        assertFalse(result);

        verify(tokenRepository, never()).findByToken(anyString());
    }

    @Test
    void givenTamperedToken_whenExtractUsername_thenThrowsException() {

        String username = "john.doe";

        User user = new User();
        user.setUsername(username);

        when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(user));

        when(tokenRepository.save(any(Token.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Token token = jwtService.saveToken(username);

        String tamperedToken =
                token.getToken().substring(
                        0,
                        token.getToken().length() - 2
                ) + "ab";

        assertThrows(
                Exception.class,
                () -> jwtService.extractUsername(tamperedToken)
        );
    }

    @Test
    void givenValidToken_whenRevokeUserToken_thenMarksTokenAsExpiredAndRevoked() {
        String username = "john.doe";

        User user = new User();
        user.setUsername(username);

        when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(user));

        when(tokenRepository.save(any(Token.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Token token = jwtService.saveToken(username);

        when(tokenRepository.findByToken(token.getToken()))
                .thenReturn(Optional.of(token));

        jwtService.revokeUserToken(token.getToken());

        assertTrue(token.isExpired());
        assertTrue(token.isRevoked());

        verify(tokenRepository).findByToken(token.getToken());
        verify(tokenRepository, times(2)).save(token);
    }

    @Test
    void givenUnknownToken_whenRevokeUserToken_thenThrowsException() {
        String token = "unknown-token";

        when(tokenRepository.findByToken(token))
                .thenReturn(Optional.empty());

        assertThrows(
                Exception.class,
                () -> jwtService.revokeUserToken(token)
        );

        verify(tokenRepository).findByToken(token);
        verify(tokenRepository, never()).save(any(Token.class));
    }

    @Test
    void givenActiveUserTokens_whenRevokeAllUserTokens_thenRevokesAllTokens() {
        String username = "john.doe";

        Token token1 = new Token();
        token1.setToken("token-1");
        token1.setExpired(false);
        token1.setRevoked(false);

        Token token2 = new Token();
        token2.setToken("token-2");
        token2.setExpired(false);
        token2.setRevoked(false);

        List<Token> tokens = List.of(token1, token2);

        when(tokenRepository.findAllByUserUsernameAndExpiredFalseAndRevokedFalse(username))
                .thenReturn(tokens);

        when(tokenRepository.saveAll(tokens))
                .thenReturn(tokens);

        jwtService.revokeAllUserTokens(username);

        assertTrue(token1.isExpired());
        assertTrue(token1.isRevoked());

        assertTrue(token2.isExpired());
        assertTrue(token2.isRevoked());

        verify(tokenRepository)
                .findAllByUserUsernameAndExpiredFalseAndRevokedFalse(username);

        verify(tokenRepository)
                .saveAll(tokens);
    }

    @Test
    void givenNoActiveUserTokens_whenRevokeAllUserTokens_thenDoesNotSaveAnything() {
        String username = "john.doe";

        when(tokenRepository.findAllByUserUsernameAndExpiredFalseAndRevokedFalse(username))
                .thenReturn(List.of());

        jwtService.revokeAllUserTokens(username);

        verify(tokenRepository)
                .findAllByUserUsernameAndExpiredFalseAndRevokedFalse(username);

        verify(tokenRepository, never()).saveAll(anyList());
    }

    @Test
    void givenRevokedAndExpiredTokens_whenRevokeAllUserTokens_thenOnlyActiveTokensAreProcessed() {
        String username = "john.doe";

        Token activeToken = new Token();
        activeToken.setToken("active-token");
        activeToken.setExpired(false);
        activeToken.setRevoked(false);

        when(tokenRepository.findAllByUserUsernameAndExpiredFalseAndRevokedFalse(username))
                .thenReturn(List.of(activeToken));

        jwtService.revokeAllUserTokens(username);

        assertTrue(activeToken.isExpired());
        assertTrue(activeToken.isRevoked());

        verify(tokenRepository)
                .saveAll(List.of(activeToken));
    }
}
