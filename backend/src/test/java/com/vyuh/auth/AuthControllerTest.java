package com.vyuh.auth;

import com.vyuh.auth.dto.RegisterRequest;
import com.vyuh.auth.service.LoginService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class AuthControllerTest {

    @Test
    void publicRegistrationIsDisabled() {
        AuthController controller = new AuthController(mock(LoginService.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.register(
                        new RegisterRequest(
                                "New User",
                                "newuser@example.com",
                                "password123",
                                "New Organization")));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        assertEquals(
                "Public sign-up is disabled. Contact your organization administrator for an account.",
                exception.getReason());
    }
}
