package rsa;

/**
 * Textbook RSA with small numbers, built in the course (RSA part 1 and 2).
 *
 * <pre>
 *   generateKeys(p, q, e)   n = p * q,  φ(n) = (p - 1)(q - 1),  d = e⁻¹ mod φ(n)
 *   encrypt(m)              c = m^e mod n      uses the public key  (n, e)
 *   decrypt(c)              m = c^d mod n      uses the private key (n, d)
 * </pre>
 *
 * All central calculations use our own algorithms: isPrime, gcd, modInverse and modPow.
 */
public class SimpleRsa {

    /**
     * Largest n where (n - 1)² still fits in a long, so base * base in modPow cannot overflow.
     * sqrt(Long.MAX_VALUE) ≈ 3.037.000.499
     */
    public static final long MAX_SAFE_MODULUS = 3_037_000_499L;

    private long p;
    private long q;
    private long n;
    private long phi;
    private long e;
    private long d;

    // ===================== Key generation (part 1) =====================

    public void generateKeys(long p, long q, long e) {
        if (p < 2 || q < 2 || p > MAX_SAFE_MODULUS / q) {
            throw new IllegalArgumentException(
                    "p and q must be at least 2, and n = p * q must be at most " + MAX_SAFE_MODULUS + ".");
        }
        if (!isPrime(p) || !isPrime(q) || p == q) {
            throw new IllegalArgumentException("p and q must be two different prime numbers.");
        }

        long n = p * q;
        long phi = (p - 1) * (q - 1);

        // e must satisfy 1 < e < φ(n) and gcd(e, φ(n)) = 1.
        // The gcd rule guarantees that e has an inverse d modulo φ(n).
        if (e <= 1 || e >= phi) {
            throw new IllegalArgumentException("e must be between 1 and φ(n) = " + phi + ".");
        }
        if (gcd(e, phi) != 1) {
            throw new IllegalArgumentException(
                    "gcd(e, φ(n)) = gcd(" + e + ", " + phi + ") = " + gcd(e, phi) + ", but it must be 1.");
        }

        // Find d so that (e * d) mod φ(n) = 1.
        long d = modInverse(e, phi);

        // Only save the values once everything is valid
        this.p = p;
        this.q = q;
        this.n = n;
        this.phi = phi;
        this.e = e;
        this.d = d;
    }

    /** Trial division: a number is prime if nothing from 2 up to √number divides it. */
    public static boolean isPrime(long number) {
        if (number < 2) {
            return false;
        }
        for (long divisor = 2; divisor <= number / divisor; divisor++) {
            if (number % divisor == 0) {
                return false;
            }
        }
        return true;
    }

    /** Euclid's algorithm: replace (a, b) with (b, a % b) until b = 0. */
    public static long gcd(long a, long b) {
        while (b != 0) {
            long remainder = a % b;
            a = b;
            b = remainder;
        }
        return a;
    }

    /**
     * Extended Euclid: finds d so that (a * d) mod modulus = 1.
     * It runs the same steps as gcd(), and also keeps track of how many a's each remainder is made of.
     * When the remainder reaches 1, that count is the inverse.
     */
    public static long modInverse(long a, long modulus) {
        long previousRemainder = a; 
        long remainder = modulus; 
        long previousCount = 1; // previousRemainder ≡ previousCount * a  (mod modulus)
        long count = 0;         // remainder         ≡ count * a          (mod modulus)

        while (remainder != 0) {
            long quotient = previousRemainder / remainder; //

            long nextRemainder = previousRemainder - quotient * remainder;
            previousRemainder = remainder;
            remainder = nextRemainder;

            long nextCount = previousCount - quotient * count;
            previousCount = count;
            count = nextCount;
        }

        if (previousRemainder != 1) {
            throw new IllegalArgumentException(a + " has no inverse modulo " + modulus + ", because gcd is not 1.");
        }
        // The count can be negative, so move it into the range 0 .. modulus - 1
        return ((previousCount % modulus) + modulus) % modulus;
    }

    // ===================== Encryption (part 2) =====================

    /**
     * Square-and-Multiply: base^exponent mod modulus.
     * One iteration per bit in the exponent, so O(log exponent) multiplications.
     */
    public static long modPow(long base, long exponent, long modulus) {
        if (exponent < 0) {
            throw new IllegalArgumentException("exponent must not be negative.");
        }
        if (modulus < 1 || modulus > MAX_SAFE_MODULUS) {
            throw new IllegalArgumentException("modulus must be between 1 and " + MAX_SAFE_MODULUS + ".");
        }
        if (base < 0) {
            throw new IllegalArgumentException("base must not be negative.");
        }

        long result = 1 % modulus;
        base = base % modulus;

        while (exponent > 0) {
            if (exponent % 2 == 1) {          // the last bit is 1: multiply it into the result
                result = (result * base) % modulus;
            }
            base = (base * base) % modulus;   // square the base for the next bit
            exponent = exponent / 2;          // remove the last bit
        }
        return result;
    }

    public long encrypt(long message) {
        requireKeys();
        return getPublicKey().encrypt(message);
    }

    public long decrypt(long cipher) {
        requireKeys();
        if (cipher < 0 || cipher >= n) {
            throw new IllegalArgumentException("The cipher must be between 0 and n - 1 = " + (n - 1) + ".");
        }
        return modPow(cipher, d, n);
    }

    private void requireKeys() {
        if (n == 0) {
            throw new IllegalStateException("Generate the RSA keys first.");
        }
    }

    // ===================== Getters =====================

    /** The part of the key that everyone may see. */
    public PublicKey getPublicKey() {
        requireKeys();
        return new PublicKey(n, e);
    }

    public long getP() {
        return p;
    }

    public long getQ() {
        return q;
    }

    public long getN() {
        return n;
    }

    public long getPhi() {
        return phi;
    }

    public long getE() {
        return e;
    }

    public long getD() {
        return d;
    }
}
