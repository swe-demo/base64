package base64test;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import base64.Base64;

class Base64Test {
    @Test
    void encodesAndDecodesBrandenburg() {
        byte[] original = "Brandenburg".getBytes(StandardCharsets.UTF_8);
        String encoded = Base64.getBase64(original);
        assertArrayEquals(original, Base64.getBinary(encoded));
    }
}
