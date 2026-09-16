package io.github.george_al3xander.apigateway.service;


import io.github.common.dto.auth.CredentialsDTO;
import io.github.george_al3xander.apigateway.dto.auth.ChangeLoginRequest;

public interface AuthenticationService {
    boolean authenticate(CredentialsDTO credentials);

    void changePassword(ChangeLoginRequest request);
}
