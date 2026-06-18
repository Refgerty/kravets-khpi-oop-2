package ua.khpi.oop.kravets16;

/**
 * Pure-Java reference implementation of the variant 7 operation:
 * counting the occurrences of a given value in an array of integers.
 *
 * <p>The result produced here is used as the reference (etalon) for
 * comparison with the native (C++/JNI) implementation in
 * {@link NativeCounter}.</p>
 */
public class Counter {

    /**
     * Counts how many elements of {@code data} are equal to {@code value}.
     *
     * @param data  array of integers (a {@code null} array is treated as empty)
     * @param value value whose occurrences are counted
     * @return number of elements equal to {@code value}
     */
    public int count(int[] data, int value) {
        if (data == null) {
            return 0;
        }
        int result = 0;
        for (int element : data) {
            if (element == value) {
                result++;
            }
        }
        return result;
    }
}
