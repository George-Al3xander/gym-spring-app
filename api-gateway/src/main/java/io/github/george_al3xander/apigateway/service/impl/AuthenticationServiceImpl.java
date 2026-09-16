package io.github.george_al3xander.apigateway.service.impl;


import io.github.george_al3xander.apigateway.dto.auth.ChangeLoginRequest;
import io.github.george_al3xander.apigateway.dto.auth.CredentialsDTO;
import io.github.george_al3xander.apigateway.model.User;
import io.github.george_al3xander.apigateway.repository.UserRepository;
import io.github.george_al3xander.apigateway.service.AuthenticationService;
import jakarta.persistence.NoResultException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

@Service
@Transactional
@RequiredArgsConstructor
public class AuthenticationServiceImpl implements AuthenticationService {

    private final UserRepository userDao;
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

            userDao.save(user);
        } catch (NoResultException | NoSuchElementException ex) {
            throw new BadCredentialsException("User");
        }
    }

    private User findUser(String username) {
        return userDao.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("User"));
    }

    private void validatePassword(String rawPassword, String encodedPassword) {
        if (!passwordEncoder.matches(rawPassword, encodedPassword)) {
            throw new BadCredentialsException("Wrong old password");
        }
    }
}
