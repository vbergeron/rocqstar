(* Fixpoint: recursive functions, struct annotation *)

Fixpoint plus (n m : nat) : nat :=
  match n with
  | O => m
  | S p => S (plus p m)
  end.

Fixpoint length (A : Type) (l : list A) : nat :=
  match l with
  | nil _ => O
  | cons _ _ rest => S (length A rest)
  end.

Fixpoint map (A B : Type) (f : A -> B) (l : list A) : list B :=
  match l with
  | nil _ => nil B
  | cons _ x rest => cons B (f x) (map A B f rest)
  end.

Fixpoint countdown (n : nat) {struct n} : list nat :=
  match n with
  | O => cons nat O (nil nat)
  | S p => cons nat n (countdown p)
  end.
