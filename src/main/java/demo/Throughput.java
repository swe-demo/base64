package demo;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.Locale;
import java.util.function.Supplier;
import base64.Base64;

/** Measures Base64 throughput for several input sizes. */
public class Throughput {
    /** Retains measured results so they remain observable. */
    private static volatile Object sink;

    /**
     * Runs the measurements.
     *
     * @param args ignored
     */
    public static void main(final String[] args) {
        measureThroughput(32, 1000, System.out);
        measureThroughput(1024, 100, System.out);
        measureThroughput(128 * 1024, 1, System.out);
    }

    static void measureThroughput(final int size, final int iterations, final PrintStream out) {
        byte[] input = new byte[size];
        for (int i = 0; i < input.length; i++) {
            input[i] = (byte) i;
        }
        Measurement<String> encoding = measure(() -> Base64.getBase64(input), iterations);
        Measurement<byte[]> decoding = measure(
            () -> Base64.getBinary(encoding.result()), iterations);
        java.util.Base64.Encoder encoder = java.util.Base64.getEncoder();
        java.util.Base64.Decoder decoder = java.util.Base64.getDecoder();
        Measurement<String> referenceEncoding = measure(
            () -> encoder.encodeToString(input), iterations);
        Measurement<byte[]> referenceDecoding = measure(
            () -> decoder.decode(encoding.result()), iterations);
        if (!encoding.result().equals(referenceEncoding.result())
            || !Arrays.equals(input, decoding.result())
            || !Arrays.equals(input, referenceDecoding.result())) {
            throw new IllegalStateException(
                "Base64 results disagree or round trip failed for " + size + " bytes");
        }
        printResult(out, size, "custom encode", iterations, encoding.elapsedNanos());
        printResult(out, size, "custom decode", iterations, decoding.elapsedNanos());
        printResult(out, size, "java.util encode", iterations, referenceEncoding.elapsedNanos());
        printResult(out, size, "java.util decode", iterations, referenceDecoding.elapsedNanos());
    }

    private static <T> Measurement<T> measure(final Supplier<T> operation, final int iterations) {
        long start = System.nanoTime();
        T result = null;
        for (int i = 0; i < iterations; i++) {
            result = operation.get();
            sink = result;
        }
        long elapsed = System.nanoTime() - start;
        return new Measurement<>(result, elapsed);
    }

    static void printResult(final PrintStream out, final int size, final String operation,
                            final int iterations, final long elapsedNanos) {
        double throughput = (double) size * iterations * 1_000_000_000
            / elapsedNanos / (1024 * 1024);
        out.printf(Locale.ROOT, "%d bytes %s: %.2f MiB/s%n", size, operation, throughput);
    }

    private record Measurement<T>(T result, long elapsedNanos) { }
}
