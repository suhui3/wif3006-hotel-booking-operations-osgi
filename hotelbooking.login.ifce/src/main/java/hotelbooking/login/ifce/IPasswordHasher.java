package hotelbooking.login.ifce;

/**
 * Turns passwords into hashes. A password itself is never stored.
 */
public interface IPasswordHasher {

    /**
     * A new hash with a new random salt, so the same password gives a different hash each time.
     */
    String hash(String password);

    /**
     * Whether the hash was made from this password.
     */
    boolean matches(String password, String hash);

}
