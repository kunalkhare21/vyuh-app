
package com.vyuh.auth.service;

import com.vyuh.user.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET =
            Encoders.BASE64.encode(new byte[32]);

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 86400000L);

        user = new User(
                "Test User",
                "test@example.com",
                "test-password-hash"
        );

        ReflectionTestUtils.setField(user, "id", 42L);
    }

    @Test
    void generatesTokenContainingUserIdAndEmail() {
        String token = jwtService.generateToken(user);

        assertTrue(jwtService.isTokenValid(token));
        assertEquals(42L, jwtService.extractUserId(token));

        Claims claims = jwtService.extractClaims(token);
        assertEquals("test@example.com", claims.get("email"));
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());
    }

    @Test
    void rejectsMalformedToken() {
        assertFalse(jwtService.isTokenValid("invalid.token.value"));
    }

    @Test
    void rejectsTokenSignedWithDifferentKey() {
        SecretKey differentKey =
                Keys.hmacShaKeyFor(new byte[32].clone());

        // Use a different key from the service's signing key.
        byte[] differentBytes = new byte[32];
        differentBytes[0] = 1;
        differentKey = Keys.hmacShaKeyFor(differentBytes);

        String token = Jwts.builder()
                .subject("42")
                .issuedAt(new Date())
                .expiration(Date.from(
                        Instant.now().plusSeconds(300)
                ))
                .signWith(differentKey)
                .compact();

        assertFalse(jwtService.isTokenValid(token));
    }

    @Test
    void rejectsExpiredToken() {
        SecretKey signingKey = Keys.hmacShaKeyFor(
                io.jsonwebtoken.io.Decoders.BASE64.decode(SECRET)
        );

        String token = Jwts.builder()
                .subject("42")
                .issuedAt(Date.from(
                        Instant.now().minusSeconds(120)
                ))
                .expiration(Date.from(
                        Instant.now().minusSeconds(60)
                ))
                .signWith(signingKey)
                .compact();

        assertFalse(jwtService.isTokenValid(token));
    }

    @Test
    void rejectsSecretShorterThanRequiredLength() {
        String shortSecret = Encoders.BASE64.encode(
                new byte[16]
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new JwtService(shortSecret, 86400000L)
        );
    }
}
