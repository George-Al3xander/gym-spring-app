package io.github.george_al3xander.apigateway.service;


import io.github.george_al3xander.apigateway.dto.auth.ChangeLoginRequest;
import io.github.george_al3xander.apigateway.dto.auth.CredentialsDTO;

public interface AuthenticationService {
    boolean authenticate(CredentialsDTO credentials);

    void changePassword(ChangeLoginRequest request);
}
