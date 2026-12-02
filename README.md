# Toy Language Interpreter

An interpreter for a small toy language, written in Java for the Advanced Programming Methods
(MAP) course at UBB. The project is built step by step across the lab assignments, and each
assignment is tagged in Git (`A2`, `A3`, `A4`, `A5`).

From A5 on, the language is concurrent: `fork(stmt)` starts a new thread. Each thread is a
`PrgState` with its own execution stack and a copy of the symbol table. The heap, the file
table and the output are shared by all the threads. The controller runs one step of every
thread in parallel, using an `ExecutorService`.

## Requirements

- A JDK and an internet connection on the first build. The project uses a Java 25 toolchain;
  if Java 25 is not installed, Gradle downloads it automatically.
- Nothing else: Gradle itself comes with the project (`./gradlew`).

On Windows, use `gradlew.bat` instead of `./gradlew`.

## Build and test

```
./gradlew build
```

This compiles the code, runs all the JUnit tests and runs Checkstyle. To run only the tests:

```
./gradlew test
```

The test report is at `app/build/reports/tests/test/index.html`.

## Run the interpreter

```
./gradlew run
```

A text menu lists the example programs:

- `1`–`11` run the examples Ex1–Ex11. Ex11 is the `fork` example of A5.
- `0` exits.

Each example can be run once per start of the program. While it runs, every program state is
printed on the screen, and it is also written to a log file in the project root:
`log1.txt` for Ex1, `log2.txt` for Ex2, and so on. Every state starts with `Id: <n>`, the id of
its thread, so in `log11.txt` you can follow the main thread and the thread created by `fork`.

The log files are appended to, not overwritten. Delete them before a new run if you want a
clean log. They are ignored by Git.

Ex4 reads the file `test.in` from the project root.

## Code formatting (Spotless)

The code is formatted with google-java-format in the AOSP style (4-space indentation).

Check the formatting, without changing any file:

```
./gradlew spotlessCheck
```

Format all the files:

```
./gradlew spotlessApply
```

Run `spotlessApply` before every commit and check the result with `git diff`.

## Style checks (Checkstyle)

The rules are in `config/checkstyle/checkstyle.xml`. Checkstyle runs as part of
`./gradlew build`; to run only Checkstyle, on the main code and on the tests:

```
./gradlew checkstyleMain checkstyleTest
```

The warnings are printed in the terminal, and the full reports are at
`app/build/reports/checkstyle/main.html` and `app/build/reports/checkstyle/test.html`.

If Gradle prints nothing because the task is "up-to-date", force it to run again:

```
./gradlew checkstyleMain checkstyleTest --rerun-tasks
```

## Everything before a commit

```
./gradlew spotlessApply build
```

## Project structure

```
app/src/main/java/interpreter/
  Main.java        the menu with the examples
  controller/      Controller (the scheduler) and GarbageCollector
  exceptions/      MyException and its subclasses
  model/           PrgState (one thread of the program)
    adt/           stack, dictionary, list and heap (the shared ones are thread-safe)
    exp/           expressions
    stmt/          statements, including ForkStmt
    type/          types
    value/         values
  repository/      the list of program states and the log file
  view/            the text menu and the example programs
app/src/test/java/ the JUnit tests
```
