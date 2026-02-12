# Rocqstar Roadmap

Goal: translate **Definitions**, **Inductive**, **Records** and **Fixpoints** from Rocq to Scala 3.

## Current State

| Construct      | AST  | Parser | Codegen | Printer | Tests           |
|----------------|------|--------|---------|---------|-----------------|
| **Definition** | done | done   | done    | done    | full end-to-end |
| **Inductive**  | done | done   | done    | done    | full end-to-end |
| **Record**     | —    | —      | —       | —       | —               |
| **Fixpoint**   | done | done   | done    | done    | full end-to-end |

## ~~Step 1 — Computational Definition end-to-end test~~ DONE

Added computational definitions (`const`, `apply_fun`, `compose`, `let_example`)
to `definition.v` and created `printer/definition.scala` with expected output.
The pipeline test passes end-to-end.

## ~~Step 2 — Fixpoint~~ DONE

Fixpoint is structurally almost identical to Definition. The only differences:
- Uses the `Fixpoint` keyword.
- May carry a `{struct x}` termination annotation (parse and discard).
- The body is recursive (Scala handles this natively with `def`).

### 2a — AST
Add `Command.Fixpoint` to `RocqAST.scala`:
```
Fixpoint(name, binders, ty, body)
```

### 2b — Parser
Add a `fixpoint` parser in `RocqParser.scala`. Syntax:
```
Fixpoint name binders* (: type)? {struct x}? := term .
```
`{struct x}` is for Rocq's termination checker — parse and ignore.
`"Fixpoint"` is already in the keyword set. Add `fixpoint` to `command`.

### 2c — Codegen
Add `Fixpoint` cases to `commandContainsProp` and `translateCommand` in
`ScalaCodegen.scala`. Translation is identical to Definition — delegate to
`translateDefinition` (or extract shared logic).

### 2d — Tests
Add `fixpoint.v` / `fixpoint.scala` test fixtures, e.g.:
```coq
Fixpoint plus (n m : nat) : nat :=
  match n with
  | O => m
  | S p => S (plus p m)
  end.
```

## Step 3 — Record

Records introduce a new syntactic form but map cleanly to a single case class.

### 3a — AST
Add `RecordField(name, ty)` and `Command.Record` to `RocqAST.scala`:
```
Record(name, binders, arity, constructorName, fields)
```

### 3b — Parser
Add a `record` parser. Syntax:
```
Record name binders* (: type)? := constructor_name? { field1 : type1 ; field2 : type2 ; ... }.
```
- Add `"Record"` to the keyword set.
- Constructor name is optional.
- Fields are separated by `;` inside `{ ... }`.
- Add `record` to `command`.

### 3c — Codegen
A Record becomes a single `CaseClassDecl`:
- Type parameters from binders typed as `Type`/`Set`.
- Record fields become case class parameters (with their real names).
- No sealed trait needed.

Extend `commandContainsProp` for the new variant.

### 3d — Scala AST / Printer
Make `parent` optional in `CaseClassDecl` (or add a standalone variant) so
Records can be printed without `extends`.

### 3e — Tests
Add `record.v` / `record.scala` test fixtures.

## Step 4 — Mutual definitions (stretch)

Both Fixpoint and Inductive support mutual definitions via `with`:
```coq
Fixpoint even (n : nat) : bool := ...
with odd (n : nat) : bool := ...
```
This requires changes across the full pipeline and can be deferred.
