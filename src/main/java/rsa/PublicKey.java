package rsa;

/**
 * Bob's public key (n, e). Everyone may see it, including Eva.
 * It can encrypt, but it cannot decrypt: that needs d, which is not in here.
 */
public record PublicKey(long n, long e) {

    /** c = m^e mod n */
    public long encrypt(long message) {
        if (message < 0 || message >= n) {
            throw new IllegalArgumentException("The message must be between 0 and n - 1 = " + (n - 1) + ".");
        }
        return SimpleRsa.modPow(message, e, n);
    }
}
