package com.example.productapi.security;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Secrets access helper.
 *
 * Production code must not contain hard-coded secrets. Read secrets from the
 * environment or a secure secrets provider. This class centralises accessors
 * so callers don't depend on public static fields containing sensitive data.
 */
public final class Secrets {

    // Environment variable names used to configure secrets at runtime.
    private static final String DB_PASSWORD_ENV = "DB_PASSWORD";
    private static final String API_KEY_ENV = "API_KEY";
    private static final String AES_KEY_B64_ENV = "AES_KEY_B64"; // base64-encoded key
    private static final String JWT_SECRET_ENV = "JWT_SECRET";

    private Secrets() {
    }

    /**
     * Return the configured database password, or null if not configured.
     */
    public static String getDbPassword() {
        return System.getenv(DB_PASSWORD_ENV);
    }

    /**
     * Return the configured API key, or null if not configured.
     */
    public static String getApiKey() {
        return System.getenv(API_KEY_ENV);
    }

    /**
     * Return a copy of the AES key bytes. The key is read from the AES_KEY_B64
     * environment variable (base64). If not configured or invalid, a randomly
     * generated 16-byte key is returned. Callers receive a copy to avoid
     * exposing internal mutable arrays.
     */
    public static byte[] getAesKey() {
        String b64 = System.getenv(AES_KEY_B64_ENV);
        if (b64 != null && !b64.isEmpty()) {
            try {
                byte[] decoded = Base64.getDecoder().decode(b64);
                return decoded.clone();
            } catch (IllegalArgumentException ignored) {
                // fall through to generate a random key below
            }
        }
        // Fallback: generate a random 16-byte key (not persisted) to avoid
        // embedding secrets in source. Real deployments should set AES_KEY_B64.
        SecureRandom sr = new SecureRandom();
        byte[] key = new byte[16];
        sr.nextBytes(key);
        return key;
    }

    public static String getJwtSecret() {
        return System.getenv(JWT_SECRET_ENV);
    }
}
