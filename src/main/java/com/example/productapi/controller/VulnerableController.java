package com.example.productapi.controller;

import com.example.productapi.security.Secrets;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.StringReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.Random;

/**
 * INTENTIONAL SAST TEST TARGETS.
 *
 * Each endpoint below embeds a well-known, statically-detectable vulnerability
 * so a SAST scan (Semgrep, SonarQube, CodeQL, SpotBugs/FindSecBugs, Snyk Code)
 * has concrete findings to report — and a fix agent has concrete things to fix.
 *
 * DO NOT ship this to production. This is a security-testing sandbox only.
 */
@RestController
@RequestMapping("/api/vuln")
public class VulnerableController {

    private static final Logger log = LoggerFactory.getLogger(VulnerableController.class);

    // -----------------------------------------------------------------------
    // 1. OS Command Injection (CWE-78)
    // -----------------------------------------------------------------------
    @GetMapping("/exec")
    public String exec(@RequestParam String cmd) throws Exception {
        // Prevent OS command injection by disallowing arbitrary shell execution.
        // Only allow a small whitelist of safe commands and invoke them
        // directly (no shell) via ProcessBuilder.
        String trimmed = cmd == null ? "" : cmd.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("No command provided");
        }

        // split into program and args (by whitespace)
        String[] parts = trimmed.split("\\s+");
        String program = parts[0];

        // minimal whitelist of allowed executables
        java.util.Set<String> allowed = java.util.Set.of("date", "whoami", "uptime");
        if (!allowed.contains(program)) {
            throw new SecurityException("Command not allowed");
        }

        ProcessBuilder pb = new ProcessBuilder(parts);
        pb.redirectErrorStream(true);
        Process process = pb.start();
        // wait for the process to finish to ensure we capture full output
        process.waitFor();
        return readStream(process.getInputStream());
    }

    // -----------------------------------------------------------------------
    // 2. Path Traversal (CWE-22)
    // -----------------------------------------------------------------------
    @GetMapping("/read")
    public String read(@RequestParam String file) throws Exception {
        // Defend against path traversal by resolving canonical paths and
        // ensuring the requested file is contained within the application's
        // data directory.
        if (file == null || file.trim().isEmpty()) {
            throw new IllegalArgumentException("No file specified");
        }

        File baseDir = new File("data").getCanonicalFile();
        File requested = new File(baseDir, file).getCanonicalFile();

        // Ensure the resolved path starts with the base directory's path
        String basePath = baseDir.getPath();
        String reqPath = requested.getPath();
        if (!reqPath.startsWith(basePath + File.separator) && !reqPath.equals(basePath)) {
            throw new SecurityException("Invalid file path");
        }

        if (!requested.exists() || !requested.isFile()) {
            throw new IllegalArgumentException("File not found");
        }

        try (FileInputStream in = new FileInputStream(requested)) {
            return readStream(in);
        }
    }

    // -----------------------------------------------------------------------
    // 3. Weak hashing algorithm (CWE-327) + weak/no salt
    // -----------------------------------------------------------------------
    @GetMapping("/hash")
    public String hash(@RequestParam String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5"); // broken hash
        byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(digest);
    }

    // -----------------------------------------------------------------------
    // 4. Weak cipher: ECB mode + hardcoded key (CWE-327, CWE-321)
    // -----------------------------------------------------------------------
    @GetMapping("/encrypt")
    public String encrypt(@RequestParam String data) throws Exception {
        SecretKeySpec key = new SecretKeySpec(Secrets.AES_KEY, "AES");
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding"); // ECB is insecure
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] out = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(out);
    }

    // -----------------------------------------------------------------------
    // 5. Insecure randomness for security token (CWE-330)
    // -----------------------------------------------------------------------
    @GetMapping("/token")
    public String token() {
        Random random = new Random(); // not cryptographically secure
        return Long.toHexString(random.nextLong());
    }

    // -----------------------------------------------------------------------
    // 6. XML External Entity (XXE) injection (CWE-611)
    // -----------------------------------------------------------------------
    @PostMapping(value = "/xml", consumes = MediaType.APPLICATION_XML_VALUE)
    public String parseXml(@RequestBody String xml) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        // External entity processing left enabled.
        DocumentBuilder builder = dbf.newDocumentBuilder();
        Document doc = builder.parse(new InputSource(new StringReader(xml)));
        return doc.getDocumentElement().getTextContent();
    }

    // -----------------------------------------------------------------------
    // 7. Server-Side Request Forgery (CWE-918)
    // -----------------------------------------------------------------------
    @GetMapping("/fetch")
    public String fetch(@RequestParam String url) throws Exception {
        // Fetches an arbitrary user-controlled URL.
        URL target = new URL(url);
        try (InputStream in = target.openStream()) {
            return readStream(in);
        }
    }

    // -----------------------------------------------------------------------
    // 8. Insecure deserialization (CWE-502)
    // -----------------------------------------------------------------------
    @PostMapping(value = "/deserialize", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public String deserialize(@RequestBody byte[] body) throws Exception {
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(body))) {
            Object obj = ois.readObject(); // deserializing untrusted data
            return String.valueOf(obj);
        }
    }

    // -----------------------------------------------------------------------
    // 9. Open Redirect (CWE-601)
    // -----------------------------------------------------------------------
    @GetMapping("/redirect")
    public void redirect(@RequestParam String url, HttpServletResponse response) throws Exception {
        response.sendRedirect(url); // unvalidated redirect target
    }

    // -----------------------------------------------------------------------
    // 10. Reflected XSS (CWE-79) — user input echoed into HTML unescaped
    // -----------------------------------------------------------------------
    @GetMapping(value = "/greet", produces = MediaType.TEXT_HTML_VALUE)
    public String greet(@RequestParam String name) {
        return "<html><body><h1>Hello, " + name + "!</h1></body></html>";
    }

    // -----------------------------------------------------------------------
    // 11. Improper certificate validation / trust-all TLS (CWE-295)
    // -----------------------------------------------------------------------
    @GetMapping("/fetch-insecure")
    public String fetchInsecure(@RequestParam String url) throws Exception {
        TrustManager[] trustAll = new TrustManager[]{
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                    public void checkClientTrusted(X509Certificate[] certs, String authType) { }
                    public void checkServerTrusted(X509Certificate[] certs, String authType) { }
                }
        };
        SSLContext sc = SSLContext.getInstance("TLS");
        sc.init(null, trustAll, new java.security.SecureRandom());
        HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());
        HostnameVerifier allHosts = new HostnameVerifier() {
            public boolean verify(String hostname, SSLSession session) { return true; }
        };
        HttpsURLConnection.setDefaultHostnameVerifier(allHosts);

        URL target = new URL(url);
        try (InputStream in = target.openStream()) {
            return readStream(in);
        }
    }

    // -----------------------------------------------------------------------
    // 12. Logging of sensitive data (CWE-532)
    // -----------------------------------------------------------------------
    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password) {
        // Credentials written to logs, and password compared against a hardcoded value.
        log.info("Login attempt user={} password={}", username, password);
        if (Secrets.DB_PASSWORD.equals(password)) {
            return "OK using key " + Secrets.API_KEY;
        }
        return "DENIED";
    }

    // -----------------------------------------------------------------------
    private String readStream(InputStream in) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }
}
