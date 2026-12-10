package messenger;

import rsa.PublicKey;
import rsa.TextCodec;

/**
 * Alice writes the secret message.
 * She only ever receives Bob's PUBLIC key, so she can lock the message but never unlock it again.
 */
public class Alice {

    public long[] encrypt(String message, PublicKey bobsPublicKey) {
        if (message.isEmpty()) {
            throw new IllegalArgumentException("Write a message first.");
        }

        long[] numbers = TextCodec.toNumbers(message);
        long[] cipher = new long[numbers.length];

        for (int i = 0; i < numbers.length; i++) {
            // RSA can only encrypt numbers smaller than n
            if (numbers[i] >= bobsPublicKey.n()) {
                throw new IllegalArgumentException("'" + Character.toString((int) numbers[i]) + "' is number "
                        + numbers[i] + ", which is not smaller than n = " + bobsPublicKey.n()
                        + ". Bob must choose bigger primes.");
            }
            cipher[i] = bobsPublicKey.encrypt(numbers[i]);
        }
        return cipher;
    }
}
