(* Forall: open binders, parenthesised binders, nested quantifiers *)

Definition forall_open : forall P : Prop, P -> P :=
  fun (P : Prop) (p : P) => p.

Definition forall_nested : forall (A B : Prop), A -> B -> A :=
  fun (A B : Prop) (a : A) (b : B) => a.

Definition forall_multi : forall (A : Prop) (B : Prop), A -> B -> A :=
  fun (A B : Prop) (a : A) (b : B) => a.

Definition forall_arrow : forall (P Q : Prop), (P -> Q) -> P -> Q :=
  fun (P Q : Prop) (f : P -> Q) (p : P) => f p.
