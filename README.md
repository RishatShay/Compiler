# Project I compiler for the JVM

A compiler for the Project I language. It translates a source file into JVM bytecode: lexer → parser → analyzer → optimizer → code generator (Jasmin assembly) → `Program.class`.

## Requirements

JDK 17 or newer. The Jasmin assembler is included in `lib/`.

## Run a program

```sh
sh run.sh examples/1.txt
```

Arguments for `main` go after the file:

```sh
sh run.sh program.txt 4 true '[10,20]' '{"value":3.5}'
```

## Run all tests

```sh
sh check-examples.sh
```
