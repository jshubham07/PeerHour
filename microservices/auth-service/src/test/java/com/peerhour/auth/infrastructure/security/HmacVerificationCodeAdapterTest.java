package com.peerhour.auth.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HmacVerificationCodeAdapterTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void generatesSixDigitCodesAndHmacHashesBoundToTheAccount() throws Exception {
        HmacVerificationCodeAdapter adapter = adapterWithPepper(new byte[32]);

        String code = adapter.generate();

        assertTrue(code.matches("\\d{6}"));
        assertEquals(adapter.hash("account-1", code), adapter.hash("account-1", code));
        assertNotEquals(adapter.hash("account-1", code), adapter.hash("account-2", code));
        assertNotEquals(code, adapter.hash("account-1", code));
    }

    @Test
    void refusesPepperShorterThan256Bits() throws Exception {
        Path path = temporaryDirectory.resolve("short-pepper.txt");
        Files.writeString(path, Base64.getEncoder().encodeToString(new byte[31]));

        assertThrows(IllegalStateException.class, () -> new HmacVerificationCodeAdapter(new SecureRandom(), path.toString()));
    }

    private HmacVerificationCodeAdapter adapterWithPepper(byte[] pepper) throws Exception {
        Path path = temporaryDirectory.resolve("pepper.txt");
        Files.writeString(path, Base64.getEncoder().encodeToString(pepper));
        return new HmacVerificationCodeAdapter(new SecureRandom(), path.toString());
    }
}
