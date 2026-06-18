package ua.khpi.oop.kravets16;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for variant 7 (count occurrences of a value).
 *
 * <p>The suite verifies the Java implementation, the native implementation,
 * that both agree on identical input, and a number of boundary / special
 * cases.</p>
 */
class CounterTest {

    private final Counter javaCounter = new Counter();
    private final NativeCounter nativeCounter = new NativeCounter();

    @Test
    void javaImplementationCountsOccurrences() {
        int[] data = {5, 1, 5, 2, 5, 3};
        assertEquals(3, javaCounter.count(data, 5));
    }

    @Test
    void nativeImplementationCountsOccurrences() {
        int[] data = {5, 1, 5, 2, 5, 3};
        assertEquals(3, nativeCounter.count(data, 5));
    }

    @Test
    void javaAndNativeResultsAreEqual() {
        int[][] arrays = {
            {3, 1, 4, 1, 5, 9, 2, 6, 5, 3, 5},
            {0, 0, 0, 0},
            {-5, -5, 2, -5, 7},
            {100},
            {}
        };
        int[] values = {5, 0, -5, 100, 1};

        for (int i = 0; i < arrays.length; i++) {
            assertEquals(
                javaCounter.count(arrays[i], values[i]),
                nativeCounter.count(arrays[i], values[i]),
                "Java and native results differ for case " + i);
        }
    }

    @Test
    void valueNotPresentReturnsZero() {
        int[] data = {1, 2, 3, 4};
        assertEquals(0, javaCounter.count(data, 99));
        assertEquals(0, nativeCounter.count(data, 99));
    }

    /** Boundary case: an empty array must yield zero in both implementations. */
    @Test
    void emptyArrayReturnsZero() {
        int[] data = {};
        assertEquals(0, javaCounter.count(data, 7));
        assertEquals(0, nativeCounter.count(data, 7));
    }

    @Test
    void allElementsEqualValue() {
        int[] data = {8, 8, 8, 8, 8};
        assertEquals(5, javaCounter.count(data, 8));
        assertEquals(5, nativeCounter.count(data, 8));
        assertTrue(new CounterService().resultsMatch(data, 8));
    }

    @Test
    void negativeValuesAreCounted() {
        int[] data = {-1, -1, 0, 1, -1};
        assertEquals(3, javaCounter.count(data, -1));
        assertEquals(3, nativeCounter.count(data, -1));
    }
}
