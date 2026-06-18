package ua.khpi.oop.kravets16;

/**
 * Java class that declares the native counterpart of the variant 7 operation.
 *
 * <p>The actual implementation lives in {@code native/nativecount.cpp} and is
 * compiled into a platform-dependent shared library
 * ({@code libnativecount.so} / {@code .dylib} / {@code nativecount.dll}).
 * The static initializer loads that library through
 * {@link System#loadLibrary(String)}; the JVM resolves the file using
 * {@code java.library.path}.</p>
 */
public class NativeCounter {

    static {
        // Loads libnativecount.so / libnativecount.dylib / nativecount.dll
        // from one of the directories listed in java.library.path.
        System.loadLibrary("nativecount");
    }

    /**
     * Native (C++/JNI) implementation of the occurrence-counting operation.
     * Must return the same result as {@link Counter#count(int[], int)} for
     * identical input.
     *
     * @param data  array of integers
     * @param value value whose occurrences are counted
     * @return number of elements equal to {@code value}
     */
    public native int count(int[] data, int value);
}
