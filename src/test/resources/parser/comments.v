(* Comments: nested, inline, between tokens *)

(* outer (* inner *) still outer *)
Definition commented : Prop -> Prop :=
  fun (P : Prop) => (* inline comment *) P.

(* deeply (* nested (* three levels *) back *) done *)
Definition after_deep_comment (A : Prop) : A -> A :=
  fun (a : A) => a.
