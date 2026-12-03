package com.peerhour.auth.infrastructure.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public final class RsaKeyLoader {

    private RsaKeyLoader() {
    }

    public static RSAPrivateKey privateKey(Path path) {
        try {
            byte[] encoded = pemBytes(path, "PRIVATE KEY");
            PrivateKey key = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(encoded));
            return (RSAPrivateKey) key;
        } catch (IOException | java.security.GeneralSecurityException | ClassCastException exception) {
            throw new IllegalStateException("Could not load the configured RSA private key.", exception);
        }
    }

    public static RSAPublicKey publicKey(Path path) {
        try {
            byte[] encoded = pemBytes(path, "PUBLIC KEY");
            PublicKey key = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(encoded));
            return (RSAPublicKey) key;
        } catch (IOException | java.security.GeneralSecurityException | ClassCastException exception) {
            throw new IllegalStateException("Could not load the configured RSA public key.", exception);
        }
    }

    private static byte[] pemBytes(Path path, String type) throws IOException {
        String pem = Files.readString(path);
        String body = pem.replace("-----BEGIN " + type + "-----", "")
                .replace("-----END " + type + "-----", "")
                .replaceAll("\\s", "");
        return Base64.getDecoder().decode(body);
    }
}
