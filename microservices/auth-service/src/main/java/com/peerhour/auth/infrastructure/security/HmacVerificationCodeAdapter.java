package com.peerhour.auth.infrastructure.security;

import com.peerhour.auth.application.port.out.VerificationCodePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Component
public class HmacVerificationCodeAdapter implements VerificationCodePort {

    private final SecureRandom secureRandom;
    private final byte[] pepper;

    public HmacVerificationCodeAdapter(
            SecureRandom secureRandom,
            @Value("${peerhour.security.otp.pepper-path}") String pepperPath) {
        this.secureRandom = secureRandom;
        try {
            this.pepper = Base64.getDecoder().decode(Files.readString(Path.of(pepperPath)).trim());
            if (pepper.length < 32) {
                throw new IllegalStateException("The configured OTP pepper must contain at least 256 bits.");
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Could not load the configured OTP hashing key.", exception);
        }
    }

    @Override
    public String generate() {
        return String.format(Locale.ROOT, "%06d", secureRandom.nextInt(1_000_000));
    }

    @Override
    public String hash(String accountId, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(pepper, "HmacSHA256"));
            byte[] value = (accountId + ":" + code).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(mac.doFinal(value));
        } catch (Exception exception) {
            throw new IllegalStateException("HMAC-SHA256 is unavailable.", exception);
        }
    }
}
