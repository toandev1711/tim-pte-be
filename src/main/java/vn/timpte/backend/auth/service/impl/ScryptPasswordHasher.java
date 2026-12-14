package vn.timpte.backend.auth.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.bouncycastle.crypto.generators.SCrypt;
import org.springframework.stereotype.Component;
import vn.timpte.backend.auth.service.PasswordHasher;

/**
 * scrypt (N=16384, r=8, p=1, 32 bytes), the parameters of Node's {@code crypto.scryptSync}
 * defaults, so the accounts of the seed data keep their passwords. The salt is a random hex
 * string used as text, as in the original backend.
 */
@Component
public class ScryptPasswordHasher implements PasswordHasher {

    private static final int N = 16384;
    private static final int R = 8;
    private static final int P = 1;
    private static final int KEY_LENGTH = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public String[] hash(String password) {
        byte[] saltBytes = new byte[16];
        RANDOM.nextBytes(saltBytes);
        String salt = HexFormat.of().formatHex(saltBytes);
        return new String[] {HexFormat.of().formatHex(derive(password, salt)), salt};
    }

    @Override
    public boolean matches(String password, String hash, String salt) {
        if (hash == null || salt == null || password == null) return false;
        byte[] expected;
        try {
            expected = HexFormat.of().parseHex(hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
        return MessageDigest.isEqual(expected, derive(password, salt));
    }

    private static byte[] derive(String password, String salt) {
        return SCrypt.generate(password.getBytes(StandardCharsets.UTF_8), salt.getBytes(StandardCharsets.UTF_8), N, R, P, KEY_LENGTH);
    }
}
