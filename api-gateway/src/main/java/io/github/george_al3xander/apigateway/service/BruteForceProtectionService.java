package io.github.george_al3xander.apigateway.service;

public interface BruteForceProtectionService {
    void loginSucceeded(String key);

    void loginFailed(String key);

    boolean isBlocked(String key);
}
