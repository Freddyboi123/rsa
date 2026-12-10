package messenger;

import rsa.PublicKey;
import rsa.SimpleRsa;

/**
 * Bob makes the key pair, gives the public key away and keeps the private key (d) to himself.
 */
public class Bob {

    private final SimpleRsa keys = new SimpleRsa();

    /** Returns all the values (p, q, n, φ(n), e, d) so the UI can show how the keys were made. */
    public SimpleRsa generateKeys(long p, long q, long e) {
        keys.generateKeys(p, q, e);
        return keys;
    }

    public PublicKey publicKey() {
        return keys.getPublicKey();
    }

    /** m = c^d mod n for every number. Gives the original code points back. */
    public long[] decrypt(long[] cipher) {
        long[] numbers = new long[cipher.length];
        for (int i = 0; i < cipher.length; i++) {
            numbers[i] = keys.decrypt(cipher[i]);
        }
        return numbers;
    }

    /** The same calculation, but with a wrong d: shows that only the right private key works. */
    public long[] decryptWithWrongKey(long[] cipher, long wrongD) {
        if (wrongD == keys.getD()) {
            throw new IllegalArgumentException(wrongD + " is Bob's real d. Pick another number to see what happens.");
        }
        if (wrongD < 1) {
            throw new IllegalArgumentException("The wrong d must be a positive number.");
        }

        long n = publicKey().n(); // throws if Bob has no keys yet
        long[] numbers = new long[cipher.length];
        for (int i = 0; i < cipher.length; i++) {
            if (cipher[i] < 0 || cipher[i] >= n) {
                throw new IllegalArgumentException("The cipher must be between 0 and n - 1 = " + (n - 1) + ".");
            }
            numbers[i] = SimpleRsa.modPow(cipher[i], wrongD, n);
        }
        return numbers;
    }
}
