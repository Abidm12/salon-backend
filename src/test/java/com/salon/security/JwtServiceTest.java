package com.salon.security;

import com.salon.admin.AdminUser;
import com.salon.admin.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    // 48 bytes -> comfortably above the 256-bit HS256 minimum
    private static final String SECRET = Base64.getEncoder().encodeToString(new byte[48]);

    private static AdminUser admin() {
        return AdminUser.builder()
                .email("admin@salon.local")
                .passwordHash("x")
                .fullName("Admin")
                .role(Role.ADMIN)
                .build();
    }

    @Test
    void generatedTokenIsValidAndCarriesSubjectAndRole() {
        JwtService jwt = new JwtService(SECRET, 60_000);

        String token = jwt.generateToken(admin());
        Claims claims = jwt.parse(token);

        assertTrue(jwt.isValid(token));
        assertEquals("admin@salon.local", claims.getSubject());
        assertEquals("ADMIN", claims.get("role", String.class));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, -1_000);

        assertFalse(jwt.isValid(jwt.generateToken(admin())));
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, 60_000);
        String token = jwt.generateToken(admin());

        assertFalse(jwt.isValid(token + "x"));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        JwtService issuer = new JwtService(Base64.getEncoder().encodeToString(new byte[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32}), 60_000);
        JwtService verifier = new JwtService(SECRET, 60_000);

        assertFalse(verifier.isValid(issuer.generateToken(admin())));
    }

    @Test
    void weakSecretFailsFast() {
        String weak = Base64.getEncoder().encodeToString(new byte[8]);

        assertThrows(WeakKeyException.class, () -> new JwtService(weak, 60_000));
    }
}
