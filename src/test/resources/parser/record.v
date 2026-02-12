(* Record: simple, parameterized, Structure synonym, Prop-filtered *)

Inductive nat : Type :=
  | O
  | S : nat -> nat.

Inductive bool : Type :=
  | T
  | F.

Inductive list (A : Type) : Type :=
  | nil
  | cons : A -> list A -> list A.

Record point : Type := mk_point {
  x : nat ;
  y : nat
}.

Record labeled (A : Type) : Type := mk_labeled {
  label : nat ;
  value : A
}.

Structure color_point : Type := mk_color_point {
  cp_x : nat ;
  cp_y : nat ;
  cp_color : bool
}.

Record prop_record : Prop := mk_prop_record {
  witness : nat
}.
