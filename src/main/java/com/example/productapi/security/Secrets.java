package com.example.productapi.security;

/**
 * INTENTIONAL SAST TEST TARGET.
 *
 * Hardcoded credentials / secrets (CWE-798: Use of Hard-coded Credentials).
 * Flagged by Semgrep, SonarQube, SpotBugs/FindSecBugs, gitleaks, CodeQL.
 * All values are fake and used only to exercise a scanner.
 */
public final class Secrets {

    // Hardcoded password (CWE-259)
    public static final String DB_PASSWORD = "P@ssw0rd123";

    // Hardcoded API key (CWE-798)
    public static final String API_KEY = "FAKE_test_api_key_do_not_use_0000000000";

    // Hardcoded cryptographic key (CWE-321: Use of Hard-coded Cryptographic Key)
    public static final byte[] AES_KEY = "0123456789abcdef".getBytes();

    // Hardcoded JWT signing secret
    public static final String JWT_SECRET = "mySuperSecretJwtSigningKey1234567890";

    private Secrets() {
    }
}
