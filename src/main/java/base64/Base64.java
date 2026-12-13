package base64;

/**
 * Encodes and decodes bytes using the standard Base64 alphabet.
 */
public final class Base64 {

    private static final int BASE64MASK = (1 << 6) - 1;

    private static final char[] SYMBOLS = {
        'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L', 'M', 'N', 'O', 'P',
        'Q', 'R', 'S', 'T', 'U', 'V', 'W', 'X', 'Y', 'Z', 'a', 'b', 'c', 'd', 'e', 'f',
        'g', 'h', 'i', 'j', 'k', 'l', 'm', 'n', 'o', 'p', 'q', 'r', 's', 't', 'u', 'v',
        'w', 'x', 'y', 'z', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '+', '/'};

    /**
     * Maps the low six bits of a byte to a Base64 character.
     *
     * @param binary byte containing the six-bit value
     * @return the corresponding Base64 character
     */
    private static char getSymbol(final byte binary) {
        return SYMBOLS[binary & BASE64MASK];
    }

    static private final Object LOCK = new Object();

    static private byte[] invSymbols = null;

    /**
     * Looks up the six-bit value for a Base64 character.
     *
     * @param symbol Base64 character
     * @return the corresponding six-bit value
     */
    private static int getBinary(final char symbol) {
        synchronized (LOCK) {
            if (invSymbols == null) {
                invSymbols = new byte[256];
                for (int i = 0; i < SYMBOLS.length; ++i) {
                    invSymbols[SYMBOLS[i]] = (byte) i;
                }
            }
        }
        return invSymbols[symbol & 0xff] & BASE64MASK;
    }

    /** Padding character, which is not part of the encoding alphabet. */
    private static final char PADDING = '=';

    /**
     * Encodes bytes as a padded Base64 string.
     *
     * @param raw bytes to encode
     * @return the encoded string, or an empty string for an empty input
     * @throws NullPointerException if {@code raw} is null
     */
    public static String getBase64(final byte[] raw) {
        String result = "";
        for (int i = 0; i < raw.length; i += 3) {
            int remaining = raw.length - i;
            if (remaining >= 3) {
                int buffer = ((raw[i] & 0xff) << 16)
                    | ((raw[i + 1] & 0xff) << 8)
                    | (raw[i + 2] & 0xff);
                result += getSymbol((byte) (buffer >> 18));
                result += getSymbol((byte) (buffer >> 12));
                result += getSymbol((byte) (buffer >> 6));
                result += getSymbol((byte) (buffer));
            } else if (remaining == 2) {
                int buffer = ((raw[i] & 0xff) << 16) | ((raw[i + 1] & 0xff) << 8);
                result += getSymbol((byte) (buffer >> 18));
                result += getSymbol((byte) (buffer >> 12));
                result += getSymbol((byte) (buffer >> 6));
                result += PADDING;
            } else if (remaining == 1) {
                int buffer = ((raw[i] & 0xff) << 16);
                result += getSymbol((byte) (buffer >> 18));
                result += getSymbol((byte) (buffer >> 12));
                result += PADDING;
                result += PADDING;
            }
        }
        return result;
    }

    /**
     * Decodes a nonempty Base64 string.
     *
     * @param base64 Base64 string to decode
     * @return the decoded bytes
     * @throws NullPointerException if {@code base64} is null
     */
    public static byte[] getBinary(final String base64) {
        int outlen = base64.length() / 4 * 3;
        if (base64.charAt(base64.length() - 1) == PADDING) {
            --outlen;
        }
        if (base64.charAt(base64.length() - 2) == PADDING) {
            --outlen;
        }
        byte[] result = new byte[outlen];
        int resultIndex = 0;

        for (int i = 0; i < base64.length(); i += 4, resultIndex += 3) {
            int raw = getBinary(base64.charAt(i)) << 18;
            raw |= getBinary(base64.charAt(i + 1)) << 12;
            result[resultIndex] = (byte) ((raw >> 16) & 0xff);
            if (base64.charAt(i + 2) != PADDING) {
                raw |= getBinary(base64.charAt(i + 2)) << 6;
                result[resultIndex + 1] = (byte) ((raw >> 8) & 0xff);
            }
            if (base64.charAt(i + 3) != PADDING) {
                raw |= getBinary(base64.charAt(i + 3));
                result[resultIndex + 2] = (byte) ((raw) & 0xff);
            }
        }

        return result;
    }
}
