package rsa;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs the same loop as {@link SimpleRsa#modPow}, but writes down every iteration,
 * so the UI can show the calculation step by step (like the trace table on slide 17).
 */
public final class ModPowTrace {

    /** The values AFTER one iteration of the while loop, plus a sentence about what happened. */
    public record Step(long exponent, long base, long result, String explanation) {
    }

    private ModPowTrace() {
    }

    public static List<Step> trace(long base, long exponent, long modulus) {
        SimpleRsa.modPow(base, exponent, modulus); // same input checks as the real method

        List<Step> steps = new ArrayList<>();
        long result = 1 % modulus;
        base = base % modulus;
        steps.add(new Step(exponent, base, result, "Start values"));

        while (exponent > 0) {
            String explanation;
            if (exponent % 2 == 1) {
                long newResult = (result * base) % modulus;
                explanation = exponent + " is odd: result = " + result + " · " + base + " mod " + modulus
                        + " = " + newResult + ", then square the base";
                result = newResult;
            } else {
                explanation = exponent + " is even: only square the base";
            }
            base = (base * base) % modulus;
            exponent = exponent / 2;
            steps.add(new Step(exponent, base, result, explanation));
        }
        return steps;
    }
}
