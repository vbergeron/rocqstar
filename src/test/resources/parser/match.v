(* Match: simple branches, constructor patterns, wildcard, nested *)

Definition match_example (b : mybool) : mybool :=
  match b with
  | mytrue => myfalse
  | myfalse => mytrue
  end.

Definition match_pair (p : mypair) : mypair :=
  match p with
  | mkpair x y => mkpair y x
  end.

Definition match_wildcard (b : mybool) : mybool :=
  match b with
  | _ => mytrue
  end.

Definition match_return (b : mybool) : mybool :=
  match b return mybool with
  | mytrue => myfalse
  | myfalse => mytrue
  end.
