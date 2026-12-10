package messenger;

import rsa.Factorizer;
import rsa.PublicKey;
import rsa.SimpleRsa;

/**
 * Eva listens on the network. She sees Bob's public key (n, e) and the cipher numbers,
 * but never Bob's private key.
 *
 * Her only way in is to factor n into p and q. With p and q she can rebuild d herself,
 * exactly like Bob did. That works for our small numbers, but not for a real 2048-bit n.
 */
public class Eva {

    /** What Eva figured out, step by step. */
    public record CrackResult(long p, long q, long phi, long d, long attempts, long[] numbers) {
    }

    public CrackResult crack(PublicKey bobsPublicKey, long[] interceptedCipher) {
        // 1. Factor n with trial division
        Factorizer.Factors factors = Factorizer.trialDivision(bobsPublicKey.n());

        // 2. Rebuild the key pair with the same algorithm Bob used: φ(n) and d follow from p, q and e
        SimpleRsa stolenKeys = new SimpleRsa();
        stolenKeys.generateKeys(factors.p(), factors.q(), bobsPublicKey.e());

        // 3. Decrypt every number with the stolen d
        long[] numbers = new long[interceptedCipher.length];
        for (int i = 0; i < interceptedCipher.length; i++) {
            numbers[i] = stolenKeys.decrypt(interceptedCipher[i]);
        }

        return new CrackResult(factors.p(), factors.q(), stolenKeys.getPhi(), stolenKeys.getD(),
                factors.attempts(), numbers);
    }
}
