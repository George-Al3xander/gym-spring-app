package io.github.george_al3xander.apigateway.service;

import io.github.george_al3xander.apigateway.model.Token;

public interface JwtService {

    Token saveToken(String username);

    String extractUsername(String token);

    boolean isTokenValid(String token, String usernameFromUserDetails);

    void revokeUserToken(String token);

    void revokeAllUserTokens(String username);

}
