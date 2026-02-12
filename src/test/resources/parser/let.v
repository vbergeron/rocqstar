(* Let-in: untyped binding, typed binding, nested let *)

Definition let_example (P : Prop) : P -> P :=
  fun (p : P) => let x := p in x.

Definition let_typed (P : Prop) : P -> P :=
  fun (p : P) => let x : P := p in x.

Definition let_nested (P : Prop) : P -> P :=
  fun (p : P) => let x := p in let y := x in y.
