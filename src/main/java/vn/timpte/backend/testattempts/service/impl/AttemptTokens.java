package vn.timpte.backend.testattempts.service.impl;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Secrets of an attempt, in the original formats: access and report tokens are 24 random bytes
 * in base64url (32 characters); the access token is stored as its SHA-256 hex digest and
 * compared in constant time; attempt codes are "KT" + 6 random digits.
 */
final class AttemptTokens {

    private static final SecureRandom RANDOM = new SecureRandom();

    private AttemptTokens() {
    }

    /** {@code randomBytes(24).toString('base64url')}. */
    static String newToken() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** {@code KT} + {@code randomInt(0, 1_000_000)} padded to 6 digits. */
    static String newAttemptCode() {
        return "KT" + String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    /** SHA-256 of the UTF-8 text, as lower-case hex. */
    static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Whether {@code given} is the token whose hash is {@code expectedHash}: an empty token never
     * matches; the digests are compared in constant time (timingSafeEqual).
     */
    static boolean matches(String expectedHash, String given) {
        if (given == null || given.isEmpty()) return false;
        byte[] expected = hexBytes(expectedHash == null ? "" : expectedHash);
        byte[] actual = hexBytes(hash(given));
        return expected.length == actual.length && MessageDigest.isEqual(expected, actual);
    }

    /** {@code Buffer.from(value, 'hex')}: pairs of hex digits up to the first invalid one. */
    static byte[] hexBytes(String value) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int i = 0; i + 1 < value.length(); i += 2) {
            int high = hexDigit(value.charAt(i));
            int low = hexDigit(value.charAt(i + 1));
            if (high < 0 || low < 0) break;
            out.write(high * 16 + low);
        }
        return out.toByteArray();
    }

    private static int hexDigit(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c >= 'a' && c <= 'f') return c - 'a' + 10;
        if (c >= 'A' && c <= 'F') return c - 'A' + 10;
        return -1;
    }
}
