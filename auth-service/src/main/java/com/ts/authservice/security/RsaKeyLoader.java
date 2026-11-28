package com.ts.authservice.security;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Component
public class RsaKeyLoader {

    public RSAPrivateKey loadPrivateKey(Resource resource) {
        try {
            byte[] keyBytes = readPemBytes(resource, "PRIVATE KEY");
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
            return (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(spec);
        } catch (IOException | NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("Failed to load RSA private key from " + resource, ex);
        }
    }

    public RSAPublicKey loadPublicKey(Resource resource) {
        try {
            byte[] keyBytes = readPemBytes(resource, "PUBLIC KEY");
            X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
            return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(spec);
        } catch (IOException | NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("Failed to load RSA public key from " + resource, ex);
        }
    }

    private byte[] readPemBytes(Resource resource, String keyType) throws IOException {
        String pem = resource.getContentAsString(StandardCharsets.UTF_8);
        String sanitized = pem
                .replace("-----BEGIN " + keyType + "-----", "")
                .replace("-----END " + keyType + "-----", "")
                .replaceAll("\\s+", "");
        return Base64.getDecoder().decode(sanitized);
    }
}