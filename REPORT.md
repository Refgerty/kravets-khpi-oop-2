# Звіт до лабораторної роботи №16

**Тема:** Автоматизована збірка, тестування і CI для Java-проєкту
**Дисципліна:** Об'єктно-орієнтоване програмування (Java)
**Виконав:** Кравець Д. Ю., група КН-924з
**Репозиторій:** `kravets-khpi-oop-2`, гілка `lab16`

---

## 1. Варіант

**Номер варіанта: 7** (за правилом `V = ((N - 1) mod 15) + 1`).

**Тема варіанта: Підрахунок входжень значення.** Потрібно порахувати кількість
входжень заданого числа в масиві цілих чисел.

### Короткий опис операції

Мій варіант - порахувати, скільки разів задане число трапляється в масиві. На
вхід дається масив цілих чисел і одне шукане значення, а назад я повертаю
кількість елементів, що дорівнюють цьому значенню. Якщо масив порожній або
взагалі `null`, відповідь просто 0.

Саму задачу я взяв навмисно просту: тут головне не алгоритм, а те, щоб дві
реалізації - звичайна на Java і native на C++ - давали однаковий результат, і
щоб це можна було перевірити тестами.

---

## 2. Структура каталогів проєкту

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
├── native-headers/ua_khpi_oop_kravets16_NativeCounter.h
├── .github/workflows/ci.yml      # робочий процес GitHub Actions
├── build.gradle, settings.gradle
├── gradlew, gradlew.bat, gradle/ # Gradle wrapper
├── README.md
└── REPORT.md
```

---

## 3. Система збірки

Я взяв **Gradle** - ним же користувався в попередній лабі (task09), тож не
хотілося знову розбиратися з чимось новим. У `build.gradle` я підключив плагіни
`java` й `application`, репозиторій `mavenCentral` і одну залежність на тести -
`org.junit.jupiter:junit-jupiter:5.10.2`; тести йдуть через JUnit Platform.
Найважливіше тут - я окремо прописав `java.library.path`, щоб і тести, і `Main`
знаходили зібрану native-бібліотеку:

```gradle
test {
    useJUnitPlatform()
    systemProperty 'java.library.path', file('build/native').absolutePath
}
```

Ще я поклав у репозиторій Gradle wrapper, тому збірку можна повторити простою
командою `./gradlew`, навіть якщо Gradle не встановлений на машині.

---

## 4. Java-реалізація

Клас `Counter` містить еталонну реалізацію операції:

```java
public int count(int[] data, int value) {
    if (data == null) return 0;
    int result = 0;
    for (int element : data) {
        if (element == value) result++;
    }
    return result;
}
```

Клас `CounterService` надає доступ до обох реалізацій (`countJava`,
`countNative`) і метод `resultsMatch`, що перевіряє збіг їхніх результатів.
Клас `Main` демонструє роботу на тестовому масиві.

---

## 5. Native-реалізація (C++ / JNI)

Клас `NativeCounter` оголошує native-метод і завантажує бібліотеку:

```java
public class NativeCounter {
    static { System.loadLibrary("nativecount"); }
    public native int count(int[] data, int value);
}
```

Файл `native/nativecount.cpp` реалізує JNI-функцію з ім'ям, що відповідає
пакету, класу та методу. Масив отримується через `GetIntArrayElements`,
а після обробки звільняється з прапорцем `JNI_ABORT` (масив не змінювався):

```cpp
JNIEXPORT jint JNICALL
Java_ua_khpi_oop_kravets16_NativeCounter_count(
        JNIEnv* env, jobject, jintArray data, jint value) {
    if (data == nullptr) return 0;
    const jsize length = env->GetArrayLength(data);
    jint* elements = env->GetIntArrayElements(data, nullptr);
    if (elements == nullptr) return 0;
    jint result = 0;
    for (jsize i = 0; i < length; ++i)
        if (elements[i] == value) ++result;
    env->ReleaseIntArrayElements(data, elements, JNI_ABORT);
    return result;
}
```

### Команда генерації JNI header-файла

```bash
javac -h native-headers \
  -d build/classes/java/main \
  src/main/java/ua/khpi/oop/kravets16/NativeCounter.java
```

Згенеровано файл `native-headers/ua_khpi_oop_kravets16_NativeCounter.h` із
сигнатурою `([II)I` для функції `Java_ua_khpi_oop_kravets16_NativeCounter_count`.

### Команда збирання native-бібліотеки

Локально (macOS):

```bash
clang++ -std=c++17 -dynamiclib \
  -I"$JAVA_HOME/include" \
  -I"$JAVA_HOME/include/darwin" \
  -Inative-headers \
  native/nativecount.cpp \
  -o build/native/libnativecount.dylib
```

У CI (Linux, `ubuntu-latest`):

```bash
clang++ -std=c++17 -shared -fPIC \
  -I"$JAVA_HOME/include" \
  -I"$JAVA_HOME/include/linux" \
  -Inative-headers \
  native/nativecount.cpp \
  -o build/native/libnativecount.so
```

### Завантаження native-бібліотеки

`System.loadLibrary("nativecount")` змушує JVM знайти платформний файл
бібліотеки (`libnativecount.so` / `libnativecount.dylib` / `nativecount.dll`)
у каталогах із властивості `java.library.path`. У проєкті цей шлях указує на
`build/native` (через `build.gradle` для тестів і через `-Djava.library.path`
для запуску `Main`).

---

## 6. Юніт-тести

Файл `CounterTest.java` (JUnit 5) містить **7 тестів**:

| Тест | Що перевіряє |
|------|--------------|
| `javaImplementationCountsOccurrences` | коректність Java-реалізації |
| `nativeImplementationCountsOccurrences` | коректність native-реалізації |
| `javaAndNativeResultsAreEqual` | збіг результатів Java- і native-версій на 5 наборах даних |
| `valueNotPresentReturnsZero` | значення відсутнє в масиві -> 0 |
| `emptyArrayReturnsZero` | **граничний випадок**: порожній масив -> 0 |
| `allElementsEqualValue` | усі елементи дорівнюють шуканому значенню |
| `negativeValuesAreCounted` | коректний підрахунок від'ємних значень |

Тести охоплюють усі обов'язкові вимоги: окремо Java-реалізацію, окремо
native-реалізацію, збіг результатів обох версій на однакових вхідних даних і
граничний випадок (порожній масив).

---

## 7. Кроки workflow (GitHub Actions)

Файл `.github/workflows/ci.yml`, тригери - `push` і `pull_request`,
середовище - `ubuntu-latest`:

1. **Checkout repository** - отримання коду (`actions/checkout@v4`).
2. **Set up JDK** - встановлення Temurin JDK 21 (`actions/setup-java@v4`).
3. **Generate JNI headers** - `javac -h` генерує заголовок із `NativeCounter.java`.
4. **Build native library** - `clang++` збирає `libnativecount.so` у `build/native`.
5. **Run tests** - `./gradlew test` компілює проєкт і запускає юніт-тести
   (із `java.library.path`, що вказує на `build/native`).
6. **Upload test report** - збереження HTML-звіту тестів як артефакту.

Workflow відтворює саме ті локальні перевірки, які виконуються вручну, тому
успіх локального запуску й успіх CI означають те саме.

---

## 8. Результат запуску

### Локальна перевірка (виконана)

Команди розділів 5 і `./gradlew test` виконані локально успішно:

```
> Task :compileJava
> Task :compileTestJava
> Task :test
BUILD SUCCESSFUL
```

Звіт тестів: `tests="7" skipped="0" failures="0" errors="0"` - **усі 7 тестів
пройдено**. Запуск `Main` дав збіг результатів:

```
Java result:    3
Native result:  3
Results match:  true
```

**Середовище локальної перевірки:**

- ОС: macOS 26.5.1 (Darwin 25.5.0, arch arm64);
- JDK: Eclipse Temurin `openjdk 21.0.11 2026-04-21 LTS`;
- компілятор: `Apple clang version 21.0.0 (clang-2100.1.1.101)`;
- Gradle: 8.10.2.

### Перевірка в GitHub Actions

Після пушу гілки `lab16` workflow «Java JNI CI» запустився автоматично і
завершився успішно (`conclusion: success`). Збірка йшла на `ubuntu-latest` з
JDK 21: згенеровано JNI-заголовок, зібрано `libnativecount.so`, скомпільовано
Java-проєкт і пройшли всі 7 тестів - так само, як у мене локально.

Прогон: https://github.com/Refgerty/kravets-khpi-oop-2/actions/runs/27744430610
(дата: 18.06.2026).

*(сюди вставити скріншот зеленого запуску з вкладки Actions)*

---

## 9. Технічна проблема та її усунення

**Проблема.** Спочатку я просто взяв команду збирання бібліотеки з методички, а
вона написана під Linux: `-shared -fPIC`, заголовки з `include/linux`, файл
`.so`. На моєму macOS вона не зібралася. По-перше, компілятор не знайшов
`jni_md.h` - на маку платформні заголовки лежать у `include/darwin`, а не в
`include/linux`. По-друге, навіть якби `.so` зібрався, Java його б не підхопила:
`System.loadLibrary("nativecount")` на macOS шукає файл `libnativecount.dylib`.
Тобто я б отримав класичну `UnsatisfiedLinkError: no nativecount in
java.library.path`.

**Як виправив.** Для локальної збірки я перейшов на macOS-варіант команди:
`-dynamiclib`, заголовки з `include/darwin` і файл
`build/native/libnativecount.dylib`, а `java.library.path` направив на
`build/native`. У workflow для CI я залишив Linux-варіант (`-shared -fPIC`,
`include/linux`, `.so`) - там і так ubuntu. Зручно, що в коді ім'я бібліотеки
логічне (`nativecount`), і JVM сама добудовує потрібний суфікс під кожну
систему, тому Java-частину міняти не довелося. Після цього і локально, і в
тестах усе запрацювало.

---

## 10. Висновки

Поки я робив цю лабораторну, добре зрозумів, навіщо взагалі потрібен CI для
проєкту з native-кодом. Локально в мене все збиралося і тести зеленіли, але це
ще нічого не доводить: на іншому комп'ютері може стояти інший JDK, інша система
чи не та команда збирання - і все розвалиться. А native-частина якраз дуже
прив'язана до платформи: відрізняється і команда `clang++`, і каталог
заголовків (`linux`, `darwin`, `win32`), і навіть назва файлу бібліотеки.

Тому автоматичний прогон на `ubuntu-latest` тут реально корисний - він щоразу з
нуля збирає і Java, і бібліотеку в чистому середовищі та перевіряє, що обидві
реалізації дають однаковий результат. По суті я пройшов увесь ланцюжок від
початку до кінця: оголосив native-метод, згенерував заголовок через `javac -h`,
написав функцію на C++, зібрав динамічну бібліотеку, підключив її через
`java.library.path` і перевірив усе спочатку тестами, а потім ще й у GitHub
Actions.

---

## Додаток. Відповіді на контрольні запитання

1. **Навіщо система збірки?** Керує залежностями, компілює код, запускає тести,
   формує артефакти й забезпечує відтворюваність збирання.
2. **Роль CI?** Автоматично виконує перевірки після кожної зміни, швидко
   виявляє помилки збірки й падіння тестів, документує технічний стан проєкту.
3. **Що таке workflow у GitHub Actions?** Описаний у YAML набір тригерів, робіт
   (jobs) і кроків (steps), що виконуються у заданому середовищі.
4. **Мінімальні кроки Java pipeline з JNI?** Checkout, встановлення JDK,
   генерація JNI-заголовків, збирання native-бібліотеки, збирання Java-коду,
   запуск тестів.
5. **Чому недостатньо локального запуску?** Локальний успіх не гарантує
   відтворюваності: інша ОС, версія JDK чи відсутні залежності можуть зламати
   збірку в іншого учасника команди.
6. **Типові причини падіння CI?** Помилки збірки, падіння тестів, неправильні
   шляхи/залежності, несумісність версій JDK, помилки у YAML, розбіжність
   локального й віддаленого середовищ.
7. **Чому проєкт має містити тести?** Тести фіксують очікувану поведінку й
   автоматично виявляють регресії після змін.
8. **Локальне vs віддалене середовище?** Віддалене - «чисте» й однакове для
   всіх (фіксовані ОС, JDK, інструменти); локальне залежить від налаштувань
   конкретної машини.
9. **Що означає native-метод?** Метод Java, оголошений ключовим словом
   `native`, реалізація якого міститься в зовнішній бібліотеці (C/C++) і
   викликається через JNI.
10. **Навіщо `javac -h`?** Генерує C/C++ header із точними сигнатурами
    JNI-функцій для оголошених native-методів.
11. **Роль `clang++`?** Компілює C++ реалізацію JNI-функції у платформну
    динамічну бібліотеку (`.so` / `.dylib` / `.dll`).
12. **Чому ізолювати native-шар?** Він платформно залежний і крихкий; ізоляція
    спрощує тестування, заміну й перенесення основної Java-логіки.
13. **Навіщо тестувати на однакових даних?** Щоб довести, що native-реалізація
    еквівалентна еталонній Java-реалізації.
14. **Які частини JNI-проєкту платформно залежні?** Команда збирання
    бібліотеки, каталог JNI-заголовків (`linux`/`darwin`/`win32`), ім'я та
    суфікс файлу бібліотеки і значення `java.library.path`.
