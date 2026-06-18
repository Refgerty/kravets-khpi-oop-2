# Лабораторна робота №16 - Java + native (JNI) + CI

Невеликий Java-проєкт, що реалізує операцію **варіанта 7 - підрахунок кількості
входжень заданого значення в масиві цілих чисел** у двох версіях:

- звичайною мовою **Java** (`Counter`);
- мовою **C++** через **JNI** (`NativeCounter` + `native/nativecount.cpp`).

Обидві реалізації повертають однаковий результат для однакових вхідних даних, що
перевіряється автоматичними тестами та робочим процесом GitHub Actions.

---

## 1. Вимоги

| Інструмент            | Версія / примітка                                              |
|-----------------------|----------------------------------------------------------------|
| JDK                   | 21 (Temurin). Потрібен `javac` (для `javac -h`) і `java`.      |
| C/C++ компілятор      | `clang++` з підтримкою `-std=c++17`                            |
| Система збірки        | Gradle (у репозиторії є wrapper `./gradlew`, окремо ставити не треба) |
| Платформа             | Linux, macOS або Windows                                       |

Локальна перевірка виконувалася на **macOS** (`clang++` -> `.dylib`), а робочий
процес CI - на **Linux** (`ubuntu-latest`, `clang++` -> `.so`).

---

## 2. Збирання Java-проєкту

```bash
./gradlew classes        # тільки компіляція
./gradlew build          # повна збірка
```

Скомпільовані класи потрапляють у `build/classes/java/main`.

---

## 3. Збирання native-бібліотеки

Спочатку генерується JNI header із Java-класу, що оголошує native-метод:

```bash
javac -h native-headers \
  -d build/classes/java/main \
  src/main/java/ua/khpi/oop/kravets16/NativeCounter.java
```

Далі збирається динамічна бібліотека. Команда залежить від платформи -
відрізняються прапорці, каталог JNI-заголовків і суфікс файлу:

```bash
# Linux: shared library (.so)
mkdir -p build/native
clang++ -std=c++17 -shared -fPIC \
  -I"$JAVA_HOME/include" \
  -I"$JAVA_HOME/include/linux" \
  -Inative-headers \
  native/nativecount.cpp \
  -o build/native/libnativecount.so
```

```bash
# macOS: dynamic library (.dylib)
mkdir -p build/native
clang++ -std=c++17 -dynamiclib \
  -I"$JAVA_HOME/include" \
  -I"$JAVA_HOME/include/darwin" \
  -Inative-headers \
  native/nativecount.cpp \
  -o build/native/libnativecount.dylib
```

```powershell
# Windows (PowerShell): DLL
mkdir build\native
clang++ -std=c++17 -shared `
  -I"$env:JAVA_HOME\include" `
  -I"$env:JAVA_HOME\include\win32" `
  -Inative-headers `
  native\nativecount.cpp `
  -o build\native\nativecount.dll
```

---

## 4. Запуск тестів

```bash
./gradlew test
```

Перед запуском тестів native-бібліотека має бути зібрана у `build/native`
(див. розділ 3). Звіт про тести: `build/reports/tests/test/index.html`.

---

## 5. Як Java-програма завантажує native-бібліотеку

1. Клас `NativeCounter` у статичному блоці викликає
   `System.loadLibrary("nativecount")`.
2. JVM перетворює логічне ім'я `nativecount` на платформне ім'я файлу:
   `libnativecount.so` (Linux), `libnativecount.dylib` (macOS) або
   `nativecount.dll` (Windows).
3. Файл шукається в каталогах, перелічених у системній властивості
   **`java.library.path`**. У проєкті цей шлях вказує на `build/native`:
   - для тестів - через `build.gradle`:
     `systemProperty 'java.library.path', file('build/native').absolutePath`;
   - для запуску `Main` - через прапорець JVM `-Djava.library.path=build/native`
     (а також через `application { applicationDefaultJvmArgs }` для `./gradlew run`).

Якщо шлях або ім'я бібліотеки задано неправильно, виникає
`UnsatisfiedLinkError: no nativecount in java.library.path`.

---

## 6. Запуск проєкту і основні сценарії використання

Демонстраційний клас `Main` рахує входження значення `5` у тестовому масиві
обома реалізаціями та порівнює результати:

```bash
./gradlew run
```

або без Gradle:

```bash
java -Djava.library.path=build/native \
  -cp build/classes/java/main \
  ua.khpi.oop.kravets16.Main
```

Очікуваний вивід:

```
Array:          [3, 1, 4, 1, 5, 9, 2, 6, 5, 3, 5]
Value to count: 5
Java result:    3
Native result:  3
Results match:  true
```

Основні сценарії:

- **`countJava` / `countNative`** (клас `CounterService`) - підрахунок
  входжень окремо Java- та native-реалізацією;
- **`resultsMatch`** - перевірка, що обидві реалізації дають однаковий
  результат для однакових вхідних даних;
- **граничні випадки** - порожній масив, відсутнє значення, від'ємні
  значення, усі елементи однакові (перевіряються тестами).

---

## 7. Структура проєкту

```
kravets-khpi-oop-2/            (гілка lab16)
├── src
│   ├── main/java/ua/khpi/oop/kravets16
│   │   ├── Counter.java          # Java-реалізація операції
│   │   ├── NativeCounter.java    # клас із native-методом
│   │   ├── CounterService.java   # доступ до обох реалізацій
│   │   └── Main.java             # демонстраційний запуск
│   └── test/java/ua/khpi/oop/kravets16
│       └── CounterTest.java      # юніт-тести
├── native/nativecount.cpp        # C++ реалізація JNI-функції
├── native-headers/ua_khpi_oop_kravets16_NativeCounter.h   # згенерований javac -h
├── .github/workflows/ci.yml      # робочий процес GitHub Actions
├── build.gradle
├── settings.gradle
├── gradlew, gradlew.bat, gradle/ # Gradle wrapper
├── README.md
└── REPORT.md
```
