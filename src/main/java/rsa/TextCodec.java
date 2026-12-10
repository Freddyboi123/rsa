package rsa;

/**
 * RSA works on numbers, not text. This class turns text into numbers and back again,
 * one Unicode code point per character ('A' = 65, 'ø' = 248, '€' = 8364).
 */
public final class TextCodec {

    private TextCodec() {
    }

    public static long[] toNumbers(String text) {
        return text.codePoints().asLongStream().toArray();
    }

    /** Numbers that are not valid characters (for example after decrypting with a wrong key) become '�'. */
    public static String toText(long[] numbers) {
        StringBuilder text = new StringBuilder();
        for (long number : numbers) {
            if (isPrintableCharacter(number)) {
                text.appendCodePoint((int) number);
            } else {
                text.append('�');
            }
        }
        return text.toString();
    }

    private static boolean isPrintableCharacter(long number) {
        if (number < 0 || number > Character.MAX_CODE_POINT) {
            return false;
        }
        int type = Character.getType((int) number);
        return type != Character.SURROGATE
                && type != Character.UNASSIGNED
                && type != Character.PRIVATE_USE
                && (type != Character.CONTROL || number == '\n');
    }
}
