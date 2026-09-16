package io.github.george_al3xander.apigateway.service.impl;


import io.github.common.auth.jwt.JwtUtil;
import io.github.george_al3xander.apigateway.model.Token;
import io.github.george_al3xander.apigateway.model.TokenType;
import io.github.george_al3xander.apigateway.model.User;
import io.github.george_al3xander.apigateway.repository.TokenRepository;
import io.github.george_al3xander.apigateway.repository.UserRepository;
import io.github.george_al3xander.apigateway.service.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Transactional
@RequiredArgsConstructor
public class JwtServiceImpl implements JwtService {
    private final JwtUtil jwtUtil;

    private final UserRepository userRepository;
    private final TokenRepository tokenRepository;

    @Override
    public Token saveToken(String username) {

        Token tokenEntity = new Token();
        tokenEntity.setUser(findUser(username));
        tokenEntity.setToken(jwtUtil.generateToken(username));
        tokenEntity.setTokenType(TokenType.BEARER);
        tokenEntity.setRevoked(false);
        tokenEntity.setExpired(false);

        return tokenRepository.save(tokenEntity);
    }

    @Override
    public String extractUsername(String token) {
        return jwtUtil.extractUsername(token);
    }

    @Override
    public boolean isTokenValid(String token, String usernameFromUserDetails) {
        try {
            String usernameFromToken = jwtUtil.extractUsername(token);

            if (!usernameFromToken.equals(usernameFromUserDetails) || jwtUtil.isTokenExpired(token)) {
                return false;
            }

            Token tokenEntity = findToken(token);

            return !tokenEntity.isExpired() && !tokenEntity.isRevoked();
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void revokeUserToken(String token) {
        Token tokenEntity = findToken(token);

        tokenEntity.setExpired(true);
        tokenEntity.setRevoked(true);

        tokenRepository.save(tokenEntity);
    }

    @Override
    public void revokeAllUserTokens(String username) {
        List<Token> tokenList = tokenRepository.findAllByUserUsernameAndExpiredFalseAndRevokedFalse(username);

        if (tokenList.isEmpty()) {
            return;
        }

        tokenList.forEach(t -> {
            t.setExpired(true);
            t.setRevoked(true);
        });

        tokenRepository.saveAll(tokenList);
    }

    @Scheduled(fixedDelay = 12, timeUnit = TimeUnit.HOURS)
    void cleanTokens() {
        tokenRepository.deleteAllByExpiredTrueOrRevokedTrue();
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
    }

    private Token findToken(String token) {
        return tokenRepository.findByToken(token)
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
    }
}
