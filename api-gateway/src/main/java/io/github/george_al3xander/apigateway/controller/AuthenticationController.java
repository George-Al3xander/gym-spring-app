package io.github.george_al3xander.apigateway.controller;

import io.github.george_al3xander.apigateway.dto.auth.ChangeLoginRequest;
import io.github.george_al3xander.apigateway.dto.auth.CredentialsDTO;
import io.github.george_al3xander.apigateway.dto.auth.LoginResponse;
import io.github.george_al3xander.apigateway.model.Token;
import io.github.george_al3xander.apigateway.service.AuthenticationService;
import io.github.george_al3xander.apigateway.service.BruteForceProtectionService;
import io.github.george_al3xander.apigateway.service.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor

public class AuthenticationController {

    private final AuthenticationService authenticationService;
    private final JwtService jwtService;
    private final BruteForceProtectionService bruteForceProtectionService;

    @PostMapping("/login")

    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody CredentialsDTO credentials,
            HttpServletRequest httpRequest
    ) {
        String key = credentials.getUsername() + ":" + httpRequest.getRemoteAddr();


        if (bruteForceProtectionService.isBlocked(key)) {

            return ResponseEntity
                    .status(HttpStatus.TOO_MANY_REQUESTS)
                    .build();
        }

        boolean authenticated =
                authenticationService.authenticate(credentials);

        if (!authenticated) {
            bruteForceProtectionService.loginFailed(key);
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .build();
        } else {
            bruteForceProtectionService.loginSucceeded(key);
        }

        Token token = jwtService.saveToken(credentials.getUsername());

        return ResponseEntity.ok(
                new LoginResponse(token.getToken())
        );
    }


    @PutMapping("/change-password")
    public ResponseEntity<Void> changeLogin(
            @Valid @RequestBody ChangeLoginRequest request
    ) {

        authenticationService.changePassword(request);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        jwtService.revokeUserToken(getToken(request));

        return ResponseEntity.noContent().build();
    }


    @PostMapping("/logout-all")
    public ResponseEntity<Void> logoutAll(HttpServletRequest request) {
        String username = jwtService.extractUsername(getToken(request));

        jwtService.revokeAllUserTokens(username);

        return ResponseEntity.noContent().build();
    }

    private String getToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");

        return authHeader.substring(7);
    }
}