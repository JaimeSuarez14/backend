package com.incidencia.backend;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordEncoderTest {

    @Test
    void debeEncriptarYVerificarPassword() {

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String password = "MiClave123";

        String hash = encoder.encode(password);

        assertNotEquals(password, hash);
        assertTrue(encoder.matches(password, hash));
        assertFalse(encoder.matches("OtraClave", hash));
    }
}