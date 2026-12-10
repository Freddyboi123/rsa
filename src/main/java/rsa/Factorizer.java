package rsa;

/**
 * Trial division: try 2, 3, 4, ... until something divides n.
 * O(√n) modulo operations: instant for our small n, hopeless for a real 2048-bit n.
 */
public final class Factorizer {

    /** n = p * q, and how many divisors we had to try to find p. */
    public record Factors(long p, long q, long attempts) {
    }

    private Factorizer() {
    }

    public static Factors trialDivision(long n) {
        if (n < 4) {
            throw new IllegalArgumentException("n must be at least 4 to have two factors.");
        }

        long attempts = 0;
        for (long candidate = 2; candidate <= n / candidate; candidate++) {
            attempts++;
            if (n % candidate == 0) {
                return new Factors(candidate, n / candidate, attempts);
            }
        }
        throw new IllegalArgumentException(n + " is a prime number, so it cannot be split into p * q.");
    }
}
