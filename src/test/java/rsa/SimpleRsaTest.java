package rsa;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.*;

/** The test values come from the slides (RSA part 1 and 2). */
class SimpleRsaTest {

    private SimpleRsa rsa;

    @BeforeEach
    void bobsCourseKeys() {
        rsa = new SimpleRsa();
        rsa.generateKeys(11, 13, 7);
    }

    // ---------- gcd, isPrime, modInverse ----------

    @ParameterizedTest
    @CsvSource({"120, 7, 1", "120, 8, 8", "48, 18, 6", "56, 42, 14", "35, 15, 5"})
    void gcdMatchesTheSlides(long a, long b, long expected) {
        assertEquals(expected, SimpleRsa.gcd(a, b));
    }

    @Test
    void isPrimeFindsPrimesAndNonPrimes() {
        assertTrue(SimpleRsa.isPrime(2));
        assertTrue(SimpleRsa.isPrime(13));
        assertTrue(SimpleRsa.isPrime(50021));
        assertFalse(SimpleRsa.isPrime(1));
        assertFalse(SimpleRsa.isPrime(143));
        assertFalse(SimpleRsa.isPrime(49));
    }

    @Test
    void modInverseOf7Mod120Is103() {
        assertEquals(103, SimpleRsa.modInverse(7, 120));
    }

    @Test
    void ownModInverseGivesTheSameAsBigInteger() {
        for (long modulus = 2; modulus < 300; modulus++) {
            for (long a = 1; a < modulus; a++) {
                if (SimpleRsa.gcd(a, modulus) == 1) {
                    long expected = BigInteger.valueOf(a).modInverse(BigInteger.valueOf(modulus)).longValue();
                    assertEquals(expected, SimpleRsa.modInverse(a, modulus), "a = " + a + ", modulus = " + modulus);
                }
            }
        }
    }

    @Test
    void modInverseFailsWhenGcdIsNotOne() {
        assertThrows(IllegalArgumentException.class, () -> SimpleRsa.modInverse(8, 120));
    }

    // ---------- generateKeys ----------

    @Test
    void generateKeysGivesBobsKeysFromTheSlides() {
        assertEquals(143, rsa.getN());
        assertEquals(120, rsa.getPhi());
        assertEquals(7, rsa.getE());
        assertEquals(103, rsa.getD());
        assertEquals(new PublicKey(143, 7), rsa.getPublicKey());
    }

    @Test
    void generateKeysRejectsInvalidInput() {
        SimpleRsa keys = new SimpleRsa();
        assertThrows(IllegalArgumentException.class, () -> keys.generateKeys(11, 13, 8));   // gcd(8, 120) = 8
        assertThrows(IllegalArgumentException.class, () -> keys.generateKeys(11, 11, 7));   // p = q
        assertThrows(IllegalArgumentException.class, () -> keys.generateKeys(10, 13, 7));   // 10 is not prime
        assertThrows(IllegalArgumentException.class, () -> keys.generateKeys(11, 13, 120)); // e >= φ(n)
        assertThrows(IllegalArgumentException.class, () -> keys.generateKeys(11, 13, 1));   // e <= 1
        assertThrows(IllegalArgumentException.class, () -> keys.generateKeys(3_037_000_493L, 3_037_000_453L, 7)); // too big
    }

    @Test
    void failedKeyGenerationKeepsTheOldKeys() {
        assertThrows(IllegalArgumentException.class, () -> rsa.generateKeys(11, 13, 8));
        assertEquals(103, rsa.getD());
    }

    // ---------- modPow ----------

    @ParameterizedTest
    @CsvSource({
            "2, 5, 7, 4",
            "3, 13, 17, 12",
            "7, 3, 55, 13",
            "5, 0, 13, 1",
            "10, 2, 6, 4",
            "5, 0, 1, 0",
            "9, 7, 143, 48",
            "48, 103, 143, 9",
    })
    void modPowMatchesTheTestTableOnSlide18(long base, long exponent, long modulus, long expected) {
        assertEquals(expected, SimpleRsa.modPow(base, exponent, modulus));
    }

    @Test
    void modPowGivesTheSameAsBigIntegerForBigNumbers() {
        long modulus = 10007L * 50021L;
        for (long base = 0; base < 2000; base += 37) {
            long exponent = base * 12345 + 1;
            long expected = BigInteger.valueOf(base)
                    .modPow(BigInteger.valueOf(exponent), BigInteger.valueOf(modulus)).longValue();
            assertEquals(expected, SimpleRsa.modPow(base, exponent, modulus));
        }
    }

    @Test
    void modPowRejectsNegativeInput() {
        assertThrows(IllegalArgumentException.class, () -> SimpleRsa.modPow(2, -1, 7));
        assertThrows(IllegalArgumentException.class, () -> SimpleRsa.modPow(-2, 3, 7));
        assertThrows(IllegalArgumentException.class, () -> SimpleRsa.modPow(2, 3, 0));
    }

    // ---------- encrypt and decrypt ----------

    @Test
    void knownExamplesFromTheSlides() {
        assertEquals(48, rsa.encrypt(9));
        assertEquals(9, rsa.decrypt(48));
        assertEquals(81, rsa.encrypt(42));
        assertEquals(42, rsa.decrypt(81));
    }

    @Test
    void everyMessageFrom0To142ComesBack() {
        for (long message = 0; message < 143; message++) {
            assertEquals(message, rsa.decrypt(rsa.encrypt(message)), "message " + message);
        }
    }

    @Test
    void edgeCases0And1AndNMinus1() {
        assertEquals(0, rsa.decrypt(rsa.encrypt(0)));
        assertEquals(1, rsa.decrypt(rsa.encrypt(1)));
        assertEquals(142, rsa.decrypt(rsa.encrypt(142)));
    }

    @Test
    void rejectsMessagesOutsideZeroToN() {
        assertThrows(IllegalArgumentException.class, () -> rsa.encrypt(-1));
        assertThrows(IllegalArgumentException.class, () -> rsa.encrypt(143));
        assertThrows(IllegalArgumentException.class, () -> rsa.decrypt(-1));
        assertThrows(IllegalArgumentException.class, () -> rsa.decrypt(143));
    }

    @Test
    void decryptingWithEInsteadOfDDoesNotWork() {
        assertEquals(126, SimpleRsa.modPow(48, 7, 143)); // not 9
    }

    @Test
    void mustGenerateKeysBeforeEncrypting() {
        assertThrows(IllegalStateException.class, () -> new SimpleRsa().encrypt(9));
        assertThrows(IllegalStateException.class, () -> new SimpleRsa().decrypt(48));
    }
}
