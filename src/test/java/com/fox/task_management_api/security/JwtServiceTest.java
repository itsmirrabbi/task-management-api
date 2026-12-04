package com.fox.task_management_api.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String TEST_SECRET =
            "jwt-test-secret-key-must-be-at-least-32-bytes-long";

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();

        ReflectionTestUtils.setField(
                jwtService,
                "secret",
                TEST_SECRET
        );
    }

    @Test
    void generateToken_shouldReturnValidToken() {

        String token = jwtService.generateToken("alice");

        assertNotNull(token);
        assertFalse(token.isBlank());

        assertEquals(
                "alice",
                jwtService.extractUsername(token)
        );
    }

    @Test
    void extractUsername_withInvalidSignature_shouldThrowException() {

        JwtService anotherJwtService = new JwtService();

        ReflectionTestUtils.setField(
                anotherJwtService,
                "secret",
                "another-jwt-test-secret-key-must-also-be-32-bytes"
        );

        String token = anotherJwtService.generateToken("alice");

        assertThrows(
                Exception.class,
                () -> jwtService.extractUsername(token)
        );
    }

    @Test
    void extractUsername_withExpiredToken_shouldThrowException() {

        String expiredToken = Jwts.builder()
                .subject("alice")
                .issuedAt(new Date(System.currentTimeMillis() - 7200000))
                .expiration(new Date(System.currentTimeMillis() - 3600000))
                .signWith(
                        Keys.hmacShaKeyFor(
                                TEST_SECRET.getBytes(StandardCharsets.UTF_8)
                        )
                )
                .compact();

        assertThrows(
                Exception.class,
                () -> jwtService.extractUsername(expiredToken)
        );
    }

    @Test
    void extractUsername_withMalformedToken_shouldThrowException() {

        String malformedToken = "this-is-not-a-valid-jwt";

        assertThrows(
                Exception.class,
                () -> jwtService.extractUsername(malformedToken)
        );
    }
}
