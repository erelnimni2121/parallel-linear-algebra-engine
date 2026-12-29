# Parallel Linear Algebra Engine

A Java engine for evaluating matrix-expression trees using worker threads, task scheduling and shared matrix/vector representations.

## Technical features

- JSON-based expression trees with addition, multiplication, negation and transposition.
- Dedicated worker threads and a task executor for concurrent matrix computation.
- Shared vectors and matrices with read/write locking.
- Atomic state and coordination between scheduling and computation.
- JUnit tests for shared data structures, worker threads, the executor and the engine.

## Build and run

Requirements: JDK 21 and Maven.

```bash
mvn test
mvn package
java -jar target/lga-1.0.jar 4 examples/add-matrices.json result.json
```

The arguments are the worker count, the input JSON path, and the output path.

The included synthetic example adds two 2×2 matrices; the expected result is `[[6, 8], [10, 12]]`.

## Code organization

- `memory/`: shared matrix/vector representations and synchronization.
- `scheduling/`: worker threads and executor.
- `parser/`: computation tree, input parsing and output serialization.
- `spl/lae/`: evaluation engine and CLI entry point.
- `src/test/java/`: original JUnit tests.
