(* Theorem-like commands: Theorem, Lemma, Fact, Corollary, etc. *)

Theorem arrow_trans (P Q R : Prop) : (P -> Q) -> (Q -> R) -> P -> R :=
  fun (f : P -> Q) (g : Q -> R) (p : P) => g (f p).

Lemma nested (A B C : Prop) : (A -> B -> C) -> (A -> B) -> A -> C :=
  fun (f : A -> B -> C) (g : A -> B) (a : A) => f a (g a).

Fact trivial (P : Prop) : P -> P :=
  fun (p : P) => p.

Corollary mp_flip (A B : Prop) : A -> (A -> B) -> B :=
  fun (a : A) (f : A -> B) => f a.
