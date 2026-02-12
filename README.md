# Rocqstar

A Rocq-to-Scala 3 transpiler. Parses a subset of the [Rocq](https://rocq-prover.org/) language and generates idiomatic Scala 3 source code.

## Supported constructs

| Construct      | Status |
|----------------|--------|
| `Definition`   | done   |
| `Fixpoint`     | done   |
| `Inductive`    | done   |
| `Record`       | planned |

Prop-based definitions and theorems are silently filtered out -- only computational code is translated.

## Example

Input (`example.v`):

```coq
Inductive nat : Type :=
  | O
  | S : nat -> nat.

Fixpoint plus (n m : nat) : nat :=
  match n with
  | O => m
  | S p => S (plus p m)
  end.
```

Output:

```scala
sealed trait nat
case object O extends nat
case class S(v0: nat) extends nat

def plus(n: nat, m: nat): nat =
  n match
    case O => m
    case S(p) => S(plus(p, m))
```

## Usage

```
rocqstar --input <file.v> --output <stdout | directory> --pipeline <pprint | scala>
```

- `--input` -- Rocq source file (`.v`)
- `--output` -- `stdout` or a directory to write `.scala` files into
- `--pipeline` -- `scala` for code generation, `pprint` to dump the parsed AST
- `--log-level` -- optional: `trace`, `debug`, `info`, `warn`, `error` (default: `info`)

## Build

Requires **sbt** and **JDK 21+**.

```sh
sbt compile        # compile
sbt test           # run tests
sbt run -- --input example.v --output stdout --pipeline scala
```

A Scala Native build is also available:

```sh
sbt native/nativeLink
```

