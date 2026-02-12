(* Inductive: simple, parameterized, empty, typed constructors, binder-style *)

Inductive mybool : Type :=
  | mytrue
  | myfalse.

Inductive mypair : Type :=
  | mkpair : mybool -> mybool -> mypair.

Inductive False : Prop := .

Inductive and (A B : Prop) : Prop :=
  | conj : A -> B -> and A B.

Inductive or (A B : Prop) : Prop :=
  | or_introl : A -> or A B
  | or_intror : B -> or A B.

Inductive True : Prop :=
  | I : True.
