# Rocqstar

A Rocq-to-Scala 3 transpiler. Parses a subset of the [Rocq](https://rocq-prover.org/) language and generates idiomatic Scala 3 source code.

## Support matrix

Rocqstar targets **computational** Rocq code. Anything related to `Prop`, `SProp`,
or proofs is intentionally skipped during code generation.

The tables below cover every construct from the
[Rocq 9.0 core language reference](https://rocq-prover.org/doc/V9.0.0/refman/language/core/index.html).

### Top-level commands

| Command | Parse | Codegen | Notes |
|---------|-------|---------|-------|
| `Definition` | yes | yes | Translated to `def` |
| `Fixpoint` | yes | yes | Translated to `def` (Scala `def` is recursive) |
| `Fixpoint {struct x}` | yes | yes | Annotation parsed and discarded |
| `Inductive` | yes | yes | `sealed trait` + `case class`/`case object` |
| `Record` / `Structure` | yes | yes | Translated to `case class` |
| `Theorem`, `Lemma`, `Fact`, `Remark`, `Corollary`, `Proposition`, `Property` | yes | skipped | Proof obligations -- always filtered out |
| `Example` | -- | -- | Same syntax as `Definition`, not yet wired |
| `Variant` | -- | -- | Non-recursive inductive; not yet supported |
| `Fixpoint … with …` (mutual) | -- | -- | Planned (stretch) |
| `Inductive … with …` (mutual) | -- | -- | Planned (stretch) |
| `Axiom` / `Parameter` / `Conjecture` | -- | -- | Out of scope (no computational content) |
| `Variable` / `Hypothesis` | -- | -- | Out of scope (section-local assumptions) |
| `Section` / `End` | -- | -- | Out of scope (scoping mechanism) |
| `Module` / `Module Type` / `Import` / `Export` / `Include` | -- | -- | Out of scope (module system) |
| `CoInductive` / `CoFixpoint` | -- | -- | Out of scope (coinductive types) |
| `Primitive` | -- | -- | Out of scope (kernel primitives) |

### Terms

| Construct | Parse | Codegen | Notes |
|-----------|-------|---------|-------|
| Identifiers | yes | yes | |
| Application `f x` | yes | yes | Curried apps flattened to `f(x, y)` |
| `fun (x : T) => body` | yes | yes | Leading `fun`s become `def` params; inner ones become lambdas |
| `forall (x : T), body` | yes | yes | Translated as type-level `=>` |
| `let x := v in body` | yes | yes | Translated to `val` bindings |
| `let x : T := v in body` | yes | yes | Translated to `val x: T = v` |
| Arrow `A -> B` | yes | yes | Translated to `A => B` |
| `match t with … end` | yes | yes | Scala 3 `match` |
| `match t return T with … end` | yes | yes | `return` clause parsed and discarded |
| `Prop` / `SProp` | yes | filtered | Terms containing these sorts are skipped |
| `Set` / `Type` | yes | yes | Binders typed as `Type`/`Set` become type parameters |
| `if t then a else b` | -- | -- | Not yet supported |
| `let fix f … := t in t` | -- | -- | Not yet supported |
| `let cofix f … := t in t` | -- | -- | Out of scope |
| `let (pat) := t in t` | -- | -- | Destructuring let, not yet supported |
| Type casts `t : T`, `t <: T`, `t <<: T` | -- | -- | Not yet supported |
| Number / string literals | -- | -- | Not yet supported |
| Notations / `where` clauses | -- | -- | Out of scope (elaboration feature) |

### Patterns

| Pattern form | Parse | Codegen | Notes |
|--------------|-------|---------|-------|
| Variable `x` | yes | yes | Scala `case x` |
| Wildcard `_` | yes | yes | Scala `case _` |
| Constructor `C x y` | yes | yes | Scala `case C(x, y)` |
| Parenthesised `(C x y)` | yes | yes | Nested patterns |
| Or-pattern `p₁ \| p₂` | -- | -- | Not yet supported |
| As-pattern `p as x` | -- | -- | Not yet supported |
| Explicit args `@C x y` | -- | -- | Not yet supported |

### Binders

| Form | Parse | Notes |
|------|-------|-------|
| Typed `(x y : T)` | yes | Multiple names sharing a type |
| Untyped `x` | yes | Inferred as `Any` in Scala |
| Open `x : T` (no parens) | yes | In `forall` / `fun` position |

### Other

| Feature | Status | Notes |
|---------|--------|-------|
| `(* … *)` comments | yes | Nested comments supported |
| Prop / proof filtering | yes | Commands mentioning `Prop` or `SProp` are silently dropped |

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

## Project structure

```
src/main/scala/rocqstar/
  RocqAST.scala       # Rocq AST (Terms, Commands, Binders, Patterns)
  RocqParser.scala     # FastParse-based parser for .v files
  ScalaAST.scala       # Scala 3 target AST
  ScalaCodegen.scala   # Rocq AST -> Scala AST translation
  ScalaPrinter.scala   # Scala AST -> source text
  Rocqstar.scala       # CLI entry point

src/test/
  resources/parser/    # .v fixtures (one per construct)
  resources/printer/   # expected .scala output
  scala/rocqstar/      # munit test suites
```

## License

See [LICENSE](LICENSE) if present.

