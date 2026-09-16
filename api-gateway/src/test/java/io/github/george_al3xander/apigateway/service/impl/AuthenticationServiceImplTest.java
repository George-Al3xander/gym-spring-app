package io.github.george_al3xander.apigateway.service.impl;

import io.github.common.dto.auth.CredentialsDTO;
import io.github.common.exception.GymBadCredentialsException;
import io.github.common.exception.GymEntityNotFoundException;
import io.github.george_al3xander.apigateway.dto.auth.ChangeLoginRequest;
import io.github.george_al3xander.apigateway.model.User;
import io.github.george_al3xander.apigateway.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class AuthenticationServiceImplTest {

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @InjectMocks
    private AuthenticationServiceImpl authenticationService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        authenticationService = new AuthenticationServiceImpl(
                userRepository,
                new BCryptPasswordEncoder()
        );

    }

    @Test
    void givenValidCredentials_whenAuthenticate_thenReturnTrue() {
        String username = unique("john");
        String password = "1234567890";

        entityManager.persist(createValidUser(username, password));
        entityManager.flush();

        boolean result = authenticationService.authenticate(
                new CredentialsDTO(username, password)
        );

        assertTrue(result);
    }


    @Test
    void givenValidUsernameButWrongPassword_whenAuthenticate_thenReturnFalse() {
        String username = unique("john");

        entityManager.persist(createValidUser(username, "1234567890"));
        entityManager.flush();

        boolean result = authenticationService.authenticate(
                new CredentialsDTO(username, "0987654321")
        );

        assertFalse(result);
    }

    @Test
    void givenUnknownUsername_whenAuthenticate_thenReturnFalse() {
        boolean result = authenticationService.authenticate(
                new CredentialsDTO(
                        "unknown_user_" + UUID.randomUUID(),
                        "1234567890"
                )
        );

        assertFalse(result);
    }

    @Test
    void givenNullUsername_whenAuthenticate_thenReturnFalse() {
        boolean result = authenticationService.authenticate(
                new CredentialsDTO(null, "1234567890")
        );

        assertFalse(result);
    }

    @Test
    void givenNullPassword_whenAuthenticate_thenReturnFalse() {
        String username = unique("john");

        entityManager.persist(createValidUser(username, "1234567890"));
        entityManager.flush();

        boolean result = authenticationService.authenticate(
                new CredentialsDTO(username, null)
        );

        assertFalse(result);
    }

    @Test
    void givenBothCredentialsNull_whenAuthenticate_thenReturnFalse() {
        boolean result = authenticationService.authenticate(
                new CredentialsDTO(null, null)
        );

        assertFalse(result);
    }

    @Test
    void givenCorrectOldPassword_whenChangePassword_thenPasswordIsUpdated() {
        String username = unique("john");
        String oldPassword = "oldPass!!!";
        String newPassword = "newPass!!!";

        entityManager.persist(createValidUser(username, oldPassword));
        entityManager.flush();

        authenticationService.changePassword(
                new ChangeLoginRequest(username, oldPassword, newPassword)
        );

        entityManager.flush();
        entityManager.clear();

        User updatedUser = userRepository.findByUsername(username).orElseThrow();

        assertTrue(
                passwordEncoder.matches(
                        newPassword,
                        updatedUser.getPassword()
                )
        );
    }

    @Test
    void givenWrongOldPassword_whenChangePassword_thenThrowBadCredentialsException() {
        String username = unique("john");

        entityManager.persist(createValidUser(username, "oldPass!!!"));
        entityManager.flush();

        assertThrows(
                GymBadCredentialsException.class,
                () -> authenticationService.changePassword(
                        new ChangeLoginRequest(username, "wrongPassword", "newPass!!!")
                )
        );
    }

    @Test
    void givenUnknownUsername_whenChangePassword_thenThrowGymEntityNotFoundException() {
        String username = "unknown_user_" + UUID.randomUUID();

        assertThrows(
                GymEntityNotFoundException.class,
                () -> authenticationService.changePassword(
                        new ChangeLoginRequest(username, "oldPassword", "newPassword")
                )
        );
    }

    private User createValidUser(String username, String password) {
        User user = new User();
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setIsActive(true);

        return user;
    }

    private String unique(String base) {
        return base + "_" + UUID.randomUUID();
    }
}