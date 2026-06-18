package ua.khpi.oop.kravets16;

import java.util.Arrays;

/**
 * Small demo entry point that runs both implementations of the variant 7
 * operation on the same data and reports whether their results agree.
 *
 * <p>Run with:</p>
 * <pre>
 * java -Djava.library.path=build/native \
 *      -cp build/classes/java/main \
 *      ua.khpi.oop.kravets16.Main
 * </pre>
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        int[] data = {3, 1, 4, 1, 5, 9, 2, 6, 5, 3, 5};
        int value = 5;

        CounterService service = new CounterService();
        int javaResult = service.countJava(data, value);
        int nativeResult = service.countNative(data, value);

        System.out.println("Array:          " + Arrays.toString(data));
        System.out.println("Value to count: " + value);
        System.out.println("Java result:    " + javaResult);
        System.out.println("Native result:  " + nativeResult);
        System.out.println("Results match:  " + service.resultsMatch(data, value));
    }
}
