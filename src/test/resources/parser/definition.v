(* Definitions: basic, with binders, with type annotations, application, arrow *)

Definition id_prop : Prop -> Prop :=
  fun (P : Prop) => P.

Definition modus_ponens (P Q : Prop) : (P -> Q) -> P -> Q :=
  fun (f : P -> Q) (p : P) => f p.

Definition compose_prop (A B C : Prop) : (B -> C) -> (A -> B) -> A -> C :=
  fun (g : B -> C) (f : A -> B) (a : A) => g (f a).

Definition and_intro (A B : Prop) : A -> B -> A :=
  fun (a : A) (b : B) => a.

(* Computational definitions — these survive the Prop filter *)

Definition const (A : Type) (a b : A) : A := a.

Definition apply_fun (A B : Type) (f : A -> B) (a : A) : B := f a.

Definition compose (A B C : Type) : (B -> C) -> (A -> B) -> A -> C :=
  fun (g : B -> C) (f : A -> B) (a : A) => g (f a).

Definition let_example (A : Type) (a : A) : A :=
  let x := a in x.
