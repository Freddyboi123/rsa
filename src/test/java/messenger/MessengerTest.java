package messenger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import rsa.PublicKey;
import rsa.TextCodec;

import static org.junit.jupiter.api.Assertions.*;

/** The whole story: Bob makes keys, Alice sends, Eva listens, Bob reads. */
class MessengerTest {

    private final Alice alice = new Alice();
    private final Bob bob = new Bob();
    private final Eva eva = new Eva();

    private static final String SECRET = "Vi mødes kl. 14";

    @BeforeEach
    void bobMakesKeys() {
        bob.generateKeys(61, 53, 17);
    }

    @Test
    void bobReadsExactlyWhatAliceWrote() {
        long[] cipher = alice.encrypt(SECRET, bob.publicKey());
        String received = TextCodec.toText(bob.decrypt(cipher));
        assertEquals(SECRET, received);
    }

    @Test
    void whatTravelsOnTheNetworkIsNotTheMessage() {
        long[] plain = TextCodec.toNumbers(SECRET);
        long[] cipher = alice.encrypt(SECRET, bob.publicKey());
        assertEquals(plain.length, cipher.length);
        assertNotEquals(SECRET, TextCodec.toText(cipher));
    }

    @Test
    void textbookRsaGivesTheSameCipherForTheSameLetter() {
        // The weakness from Opgave 1: both L's encrypt to the same number
        long[] cipher = alice.encrypt("HALLO", bob.publicKey());
        assertEquals(cipher[2], cipher[3]);
    }

    @Test
    void aliceCannotSendCharactersThatAreNotSmallerThanN() {
        bob.generateKeys(11, 13, 7); // n = 143, but 'ø' = 248
        IllegalArgumentException error =
                assertThrows(IllegalArgumentException.class, () -> alice.encrypt("ø", bob.publicKey()));
        assertTrue(error.getMessage().contains("248"));
    }

    @Test
    void aliceCannotSendAnEmptyMessage() {
        assertThrows(IllegalArgumentException.class, () -> alice.encrypt("", bob.publicKey()));
    }

    @Test
    void aWrongPrivateKeyGivesNonsense() {
        long[] cipher = alice.encrypt(SECRET, bob.publicKey());
        String withE = TextCodec.toText(bob.decryptWithWrongKey(cipher, 17));
        assertNotEquals(SECRET, withE);
    }

    @Test
    void theRealDIsNotAWrongKey() {
        long[] cipher = alice.encrypt(SECRET, bob.publicKey());
        assertThrows(IllegalArgumentException.class, () -> bob.decryptWithWrongKey(cipher, 2753));
    }

    @Test
    void evaCanCrackSmallKeysByFactoringN() {
        PublicKey whatEvaSees = bob.publicKey();
        long[] intercepted = alice.encrypt(SECRET, whatEvaSees);

        Eva.CrackResult result = eva.crack(whatEvaSees, intercepted);

        assertEquals(53, result.p());
        assertEquals(61, result.q());
        assertEquals(3120, result.phi());
        assertEquals(2753, result.d()); // the same d as Bob's private key
        assertEquals(SECRET, TextCodec.toText(result.numbers()));
    }

    @Test
    void bobMustMakeKeysBeforeAnyoneCanUseThem() {
        Bob bobWithoutKeys = new Bob();
        assertThrows(IllegalStateException.class, bobWithoutKeys::publicKey);
        assertThrows(IllegalStateException.class, () -> bobWithoutKeys.decrypt(new long[]{1}));
    }
}
