package vn.timpte.backend.auth.service;

/** Password hashing of admin accounts. */
public interface PasswordHasher {

    /** A new hash for {@code password}: [hash, salt] as hex strings. */
    String[] hash(String password);

    boolean matches(String password, String hash, String salt);
}
