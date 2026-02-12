(* ================================================================
   Compiler & Language Tooling — Expression compiler to stack machine
   Industrial precedent: CompCert (Airbus), CakeML
   ================================================================ *)

(* --- Prelude --- *)

Inductive bool : Type :=
  | true
  | false.

Inductive nat : Type :=
  | O
  | S : nat -> nat.

Inductive option (A : Type) : Type :=
  | None
  | Some : A -> option A.

Inductive list (A : Type) : Type :=
  | nil
  | cons : A -> list A -> list A.

Inductive string : Type :=
  | empty_string
  | char_cons : nat -> string -> string.

(* --- Source language: arithmetic expressions --- *)

Inductive binop : Type :=
  | Add
  | Sub
  | Mul.

Inductive expr : Type :=
  | Lit   : nat -> expr
  | Var   : string -> expr
  | BinOp : binop -> expr -> expr -> expr
  | LetIn : string -> expr -> expr -> expr
  | IfZero : expr -> expr -> expr -> expr.

(* --- Target language: stack machine instructions --- *)

Inductive instr : Type :=
  | IPush  : nat -> instr
  | ILoad  : string -> instr
  | IStore : string -> instr
  | IBinOp : binop -> instr
  | IJmpZ  : nat -> instr
  | IJmp   : nat -> instr
  | IHalt  : instr.

Definition program : Type := list instr.

(* --- Environments --- *)

Inductive env_entry : Type :=
  | Binding : string -> nat -> env_entry.

Definition env : Type := list env_entry.

Fixpoint lookup (x : string) (e : env) : option nat :=
  match e with
  | nil _ => None nat
  | cons _ (Binding name val_) rest =>
    match string_eq name x with
    | true => Some nat val_
    | false => lookup x rest
    end
  end.

(* --- Interpreter (source) --- *)

Fixpoint eval (e : env) (ex : expr) : option nat :=
  match ex with
  | Lit n => Some nat n
  | Var x => lookup x e
  | BinOp op l r =>
    match eval e l with
    | None _ => None nat
    | Some _ lv =>
      match eval e r with
      | None _ => None nat
      | Some _ rv => Some nat (eval_binop op lv rv)
      end
    end
  | LetIn x val_ body =>
    match eval e val_ with
    | None _ => None nat
    | Some _ v => eval (cons env_entry (Binding x v) e) body
    end
  | IfZero cond then_ else_ =>
    match eval e cond with
    | None _ => None nat
    | Some _ O => eval e then_
    | Some _ _ => eval e else_
    end
  end.

Definition eval_binop (op : binop) (a b : nat) : nat :=
  match op with
  | Add => plus a b
  | Sub => minus a b
  | Mul => mult a b
  end.

(* --- Compiler (source -> target) --- *)

Fixpoint compile (ex : expr) : program :=
  match ex with
  | Lit n => cons instr (IPush n) (nil instr)
  | Var x => cons instr (ILoad x) (nil instr)
  | BinOp op l r =>
      app instr (compile l) (app instr (compile r) (cons instr (IBinOp op) (nil instr)))
  | LetIn x val_ body =>
      app instr (compile val_) (app instr (cons instr (IStore x) (nil instr)) (compile body))
  | IfZero cond then_ else_ =>
      app instr (compile cond)
        (app instr (compile then_) (compile else_))
  end.

(* --- Size metrics --- *)

Fixpoint expr_depth (ex : expr) : nat :=
  match ex with
  | Lit _ => O
  | Var _ => O
  | BinOp _ l r => S (max (expr_depth l) (expr_depth r))
  | LetIn _ v b => S (max (expr_depth v) (expr_depth b))
  | IfZero c t e => S (max (expr_depth c) (max (expr_depth t) (expr_depth e)))
  end.

Fixpoint program_length (p : program) : nat :=
  match p with
  | nil _ => O
  | cons _ _ rest => S (program_length rest)
  end.

(* Theorem compile_correct :
     forall (e : env) (ex : expr) (n : nat),
       eval e ex = Some nat n ->
       run_program (compile ex) e = Some nat n. *)

(* Theorem compile_preserves_semantics :
     forall (e : env) (ex : expr),
       eval e ex = run_result (compile ex) e. *)

(* Theorem compile_terminates :
     forall (ex : expr),
       program_length (compile ex) > O. *)
