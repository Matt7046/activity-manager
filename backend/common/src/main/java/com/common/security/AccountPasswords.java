package com.common.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.function.Function;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

/** New credentials are one-way. Only the login path may compare legacy records. */
public final class AccountPasswords {
    // A one-way transitional verifier for accounts which have not signed in yet.
    private static final String WRAPPED = "{legacy-pbkdf2-v1}";
    private static final String PREFIX = "{pbkdf2-sha256-v1}";
    private static final Pbkdf2PasswordEncoder ENCODER = new Pbkdf2PasswordEncoder(
            "", 16, 600000, Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
    private static final SecureRandom RANDOM = new SecureRandom();

    private AccountPasswords() {}

    public static boolean supported(String raw) {
        return raw != null && !raw.isBlank() && raw.length() <= 4096;
    }

    public static String hash(String raw) {
        if (!supported(raw)) throw new IllegalArgumentException("Invalid password");
        return PREFIX + ENCODER.encode(raw);
    }

    public static boolean legacy(String stored) {
        return stored != null && !stored.isBlank() && (!stored.startsWith("{") || stored.startsWith(WRAPPED));
    }

    public static String protectLegacy(String existing) {
        if (!legacy(existing) || existing.startsWith(WRAPPED)) throw new IllegalArgumentException("Expected legacy value");
        return WRAPPED + ENCODER.encode(existing);
    }

    public static boolean matches(String raw, String stored, Function<String, String> legacyEncoder) {
        if (!supported(raw) || stored == null) return false;
        if (stored.startsWith(PREFIX)) return ENCODER.matches(raw, stored.substring(PREFIX.length()));
        if (!legacy(stored)) return false;
        if (stored.startsWith(WRAPPED))
            return ENCODER.matches(legacyEncoder.apply(raw), stored.substring(WRAPPED.length()));
        return MessageDigest.isEqual(legacyEncoder.apply(raw).getBytes(StandardCharsets.UTF_8),
                stored.getBytes(StandardCharsets.UTF_8));
    }

    public static String issueCode() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String digest(String code) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(code.getBytes(StandardCharsets.US_ASCII)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
