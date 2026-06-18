package ua.khpi.oop.kravets16;

/**
 * Service class that provides unified access to both implementations of the
 * variant 7 operation (pure Java and native C++/JNI) and lets a caller verify
 * that they agree for the same input.
 */
public class CounterService {

    private final Counter javaCounter = new Counter();
    private final NativeCounter nativeCounter = new NativeCounter();

    /** Counts occurrences using the pure-Java implementation. */
    public int countJava(int[] data, int value) {
        return javaCounter.count(data, value);
    }

    /** Counts occurrences using the native (C++/JNI) implementation. */
    public int countNative(int[] data, int value) {
        return nativeCounter.count(data, value);
    }

    /**
     * @return {@code true} when the Java and native implementations return the
     *         same result for the given input.
     */
    public boolean resultsMatch(int[] data, int value) {
        return countJava(data, value) == countNative(data, value);
    }
}
