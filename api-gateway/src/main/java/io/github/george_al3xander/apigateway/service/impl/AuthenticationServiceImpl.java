package io.github.george_al3xander.apigateway.service.impl;


import io.github.common.dto.auth.CredentialsDTO;
import io.github.common.exception.GymBadCredentialsException;
import io.github.common.exception.GymEntityNotFoundException;
import io.github.george_al3xander.apigateway.dto.auth.ChangeLoginRequest;
import io.github.george_al3xander.apigateway.model.User;
import io.github.george_al3xander.apigateway.repository.UserRepository;
import io.github.george_al3xander.apigateway.service.AuthenticationService;
import jakarta.persistence.NoResultException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

@Service
@Transactional
@RequiredArgsConstructor
public class AuthenticationServiceImpl implements AuthenticationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public boolean authenticate(CredentialsDTO credentials) {
        try {
            User user = findUser(credentials.getUsername());

            validatePassword(credentials.getPassword(), user.getPassword());

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void changePassword(ChangeLoginRequest request) {
        String username = request.getUsername();

        try {
            User user = findUser(username);

            validatePassword(request.getOldPassword(), user.getPassword());

            user.setPassword(
                    passwordEncoder.encode(request.getNewPassword())
            );

            userRepository.save(user);
        } catch (NoResultException | NoSuchElementException ex) {
            throw new GymEntityNotFoundException("User", username);
        }
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new GymEntityNotFoundException("User", username));
    }

    private void validatePassword(String rawPassword, String encodedPassword) {
        if (!passwordEncoder.matches(rawPassword, encodedPassword)) {
            throw new GymBadCredentialsException("Wrong old password");
        }
    }
}
