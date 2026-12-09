
package com.vyuh.auth.service;

import com.vyuh.user.AccountStatus;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;

import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private static final String SECRET =
            Encoders.BASE64.encode(new byte[32]);

    private JwtService jwtService;
    private UserRepository userRepository;
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 86400000L);

        userRepository = mock(UserRepository.class);

        filter = new JwtAuthenticationFilter(
                jwtService,
                userRepository
        );

        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validTokenForActiveUserSetsAuthentication()
            throws Exception {

        User user = new User(
                "Test User",
                "test@example.com",
                "password-hash"
        );

        ReflectionTestUtils.setField(user, "id", 42L);

        when(userRepository.findById(42L))
                .thenReturn(Optional.of(user));

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + createToken(42L)
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        var authentication = SecurityContextHolder.getContext()
                .getAuthentication();

        assertNotNull(authentication);
        assertEquals(user, authentication.getPrincipal());

        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_USER")));

        verify(userRepository).findById(42L);
    }

    @Test
    void validTokenForInactiveUserReturnsUnauthorized()
            throws Exception {

        User user = new User(
                "Inactive User",
                "inactive@example.com",
                "password-hash"
        );

        ReflectionTestUtils.setField(user, "id", 42L);

        ReflectionTestUtils.setField(
                user,
                "accountStatus",
                AccountStatus.INACTIVE
        );

        when(userRepository.findById(42L))
                .thenReturn(Optional.of(user));

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + createToken(42L)
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());

        assertNull(SecurityContextHolder.getContext()
                .getAuthentication());

        assertNull(chain.getRequest());

        verify(userRepository).findById(42L);
    }

    @Test
    void validTokenForDeletedUserDoesNotAuthenticate()
            throws Exception {

        when(userRepository.findById(42L))
                .thenReturn(Optional.empty());

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer " + createToken(42L)
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext()
                .getAuthentication());

        assertNotNull(chain.getRequest());

        verify(userRepository).findById(42L);
    }

    @Test
    void missingTokenDoesNotAuthenticate()
            throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext()
                .getAuthentication());

        assertNotNull(chain.getRequest());

        verifyNoInteractions(userRepository);
    }

    @Test
    void malformedTokenDoesNotAuthenticate()
            throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader(
                "Authorization",
                "Bearer invalid.token.value"
        );

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext()
                .getAuthentication());

        assertNotNull(chain.getRequest());

        verifyNoInteractions(userRepository);
    }

    private String createToken(Long userId) {

        SecretKey key = Keys.hmacShaKeyFor(
                io.jsonwebtoken.io.Decoders.BASE64.decode(SECRET)
        );

        Instant now = Instant.now();

        return Jwts.builder()
                .subject(userId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(
                        now.plusSeconds(300)
                ))
                .signWith(key)
                .compact();
    }
}
