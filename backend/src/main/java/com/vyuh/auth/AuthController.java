
package com.vyuh.auth;

import com.vyuh.auth.dto.LoginRequest;
import com.vyuh.auth.dto.RegisterRequest;
import com.vyuh.auth.service.LoginService;
import com.vyuh.auth.service.LoginService.InvalidCredentialsException;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final LoginService loginService;

    public AuthController(LoginService loginService) {
        this.loginService = loginService;
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register(
            @Valid @RequestBody RegisterRequest request) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Public sign-up is disabled. Contact your organization administrator for an account.");
    }

    @PostMapping("/login")
    public ResponseEntity<LoginService.LoginResult> login(
            @Valid @RequestBody LoginRequest request) {

        LoginService.LoginResult result = loginService.login(request);

        return ResponseEntity.ok(result);
    }

    @RestControllerAdvice
    public static class AuthExceptionHandler {

        public record ErrorResponse(String message) {
        }

        @ExceptionHandler(InvalidCredentialsException.class)
        public ResponseEntity<ErrorResponse> handleInvalidCredentials(
                InvalidCredentialsException exception) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse(exception.getMessage()));
        }
    }
}
