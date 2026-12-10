package rsa;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for the small helper classes: ModPowTrace, Factorizer and TextCodec. */
class HelpersTest {

    // ---------- ModPowTrace ----------

    @Test
    void traceOf3Power13Mod17MatchesSlide17() {
        List<ModPowTrace.Step> steps = ModPowTrace.trace(3, 13, 17);

        // {exponent, base, result} after each iteration
        long[][] expected = {
                {13, 3, 1},  // start
                {6, 9, 3},   // 13 is odd
                {3, 13, 3},  // 6 is even
                {1, 16, 5},  // 3 is odd
                {0, 1, 12},  // 1 is odd
        };
        assertEquals(expected.length, steps.size());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i][0], steps.get(i).exponent(), "exponent in row " + i);
            assertEquals(expected[i][1], steps.get(i).base(), "base in row " + i);
            assertEquals(expected[i][2], steps.get(i).result(), "result in row " + i);
        }
    }

    @Test
    void traceEndsWithTheSameAnswerAsModPow() {
        List<ModPowTrace.Step> steps = ModPowTrace.trace(48, 103, 143);
        assertEquals(SimpleRsa.modPow(48, 103, 143), steps.get(steps.size() - 1).result());
        assertEquals(1 + 7, steps.size()); // start row + 7 iterations, because 103 = 1100111 has 7 bits (slide 20)
    }

    // ---------- Factorizer ----------

    @Test
    void trialDivisionFindsTheFactors() {
        assertEquals(new Factorizer.Factors(11, 13, 10), Factorizer.trialDivision(143)); // tried 2..11
        assertEquals(new Factorizer.Factors(5, 11, 4), Factorizer.trialDivision(55));    // tried 2..5
        assertEquals(new Factorizer.Factors(53, 61, 52), Factorizer.trialDivision(3233));
    }

    @Test
    void trialDivisionCannotSplitAPrime() {
        assertThrows(IllegalArgumentException.class, () -> Factorizer.trialDivision(1009));
    }

    // ---------- TextCodec ----------

    @Test
    void textBecomesCodePointsAndBack() {
        String text = "Vi mødes kl. 14";
        long[] numbers = TextCodec.toNumbers(text);
        assertEquals(86, numbers[0]);  // 'V'
        assertEquals(248, numbers[4]); // 'ø'
        assertEquals(text, TextCodec.toText(numbers));
    }

    @Test
    void invalidNumbersBecomeAReplacementCharacter() {
        assertEquals("A�B", TextCodec.toText(new long[]{65, 0xD800, 66})); // 0xD800 is not a character
        assertEquals("�", TextCodec.toText(new long[]{Character.MAX_CODE_POINT + 1L}));
    }
}
