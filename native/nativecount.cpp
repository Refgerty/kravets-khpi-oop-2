// Native (C++/JNI) implementation of variant 7: counting the occurrences of a
// given value in an array of integers. The function name and signature must
// match the package, class and native method declared in
// ua.khpi.oop.kravets16.NativeCounter, otherwise the JVM raises
// UnsatisfiedLinkError at run time.
//
// The header below is generated from NativeCounter.java with `javac -h`:
//     javac -h native-headers -d build/classes/java/main \
//         src/main/java/ua/khpi/oop/kravets16/NativeCounter.java

#include "ua_khpi_oop_kravets16_NativeCounter.h"

JNIEXPORT jint JNICALL
Java_ua_khpi_oop_kravets16_NativeCounter_count(
        JNIEnv* env,
        jobject /* this */,
        jintArray data,
        jint value) {

    // A null array is treated as empty, mirroring the Java implementation.
    if (data == nullptr) {
        return 0;
    }

    const jsize length = env->GetArrayLength(data);

    // Borrow the array contents. The last argument (isCopy) is not needed.
    jint* elements = env->GetIntArrayElements(data, nullptr);
    if (elements == nullptr) {
        // OutOfMemoryError has already been thrown by the JVM.
        return 0;
    }

    jint result = 0;
    for (jsize i = 0; i < length; ++i) {
        if (elements[i] == value) {
            ++result;
        }
    }

    // JNI_ABORT: we did not modify the array, so do not copy anything back.
    env->ReleaseIntArrayElements(data, elements, JNI_ABORT);

    return result;
}
