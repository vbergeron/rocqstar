(* ================================================================
   Verified Data Structures — Red-Black Trees
   Industrial precedent: Coq stdlib (MSet, FMap), VST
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

Inductive comparison : Type :=
  | Lt
  | Eq
  | Gt.

Definition negb (b : bool) : bool :=
  match b with
  | true => false
  | false => true
  end.

(* --- Red-Black Tree --- *)

Inductive color : Type :=
  | Red
  | Black.

Inductive rbtree (A : Type) : Type :=
  | Leaf
  | Node : color -> rbtree A -> A -> rbtree A -> rbtree A.

(* Balance after insertion: restore the red-black invariant. *)

Definition balance (A : Type) (c : color) (l : rbtree A) (v : A) (r : rbtree A) : rbtree A :=
  match c with
  | Red => Node A Red l v r
  | Black =>
    match l with
    | Node _ Red (Node _ Red a x b) y c_ =>
        Node A Red (Node A Black a x b) y (Node A Black c_ v r)
    | Node _ Red a x (Node _ Red b y c_) =>
        Node A Red (Node A Black a x b) y (Node A Black c_ v r)
    | _ =>
      match r with
      | Node _ Red (Node _ Red b y c_) z d =>
          Node A Red (Node A Black l v b) y (Node A Black c_ z d)
      | Node _ Red b y (Node _ Red c_ z d) =>
          Node A Red (Node A Black l v b) y (Node A Black c_ z d)
      | _ => Node A Black l v r
      end
    end
  end.

Fixpoint insert_aux (A : Type) (cmp : A -> comparison) (x : A) (t : rbtree A) : rbtree A :=
  match t with
  | Leaf _ => Node A Red (Leaf A) x (Leaf A)
  | Node _ c l v r =>
    match cmp v with
    | Lt => balance A c (insert_aux A cmp x l) v r
    | Gt => balance A c l v (insert_aux A cmp x r)
    | Eq => Node A c l x r
    end
  end.

Definition make_black (A : Type) (t : rbtree A) : rbtree A :=
  match t with
  | Leaf _ => Leaf A
  | Node _ _ l v r => Node A Black l v r
  end.

Definition insert (A : Type) (cmp : A -> comparison) (x : A) (t : rbtree A) : rbtree A :=
  make_black A (insert_aux A cmp x t).

Fixpoint member (A : Type) (cmp : A -> comparison) (x : A) (t : rbtree A) : bool :=
  match t with
  | Leaf _ => false
  | Node _ _ l v r =>
    match cmp v with
    | Lt => member A cmp x l
    | Gt => member A cmp x r
    | Eq => true
    end
  end.

Fixpoint size (A : Type) (t : rbtree A) : nat :=
  match t with
  | Leaf _ => O
  | Node _ _ l _ r => S (plus (size A l) (size A r))
  end.

Fixpoint to_list (A : Type) (t : rbtree A) : list A :=
  match t with
  | Leaf _ => nil A
  | Node _ _ l v r => app A (to_list A l) (cons A v (to_list A r))
  end.

(* Theorem insert_preserves_invariant :
     forall (A : Type) (cmp : A -> comparison) (x : A) (t : rbtree A),
       is_rbtree t = true -> is_rbtree (insert A cmp x t) = true. *)

(* Theorem member_insert :
     forall (A : Type) (cmp : A -> comparison) (x : A) (t : rbtree A),
       member A cmp x (insert A cmp x t) = true. *)

(* Theorem insert_size :
     forall (A : Type) (cmp : A -> comparison) (x : A) (t : rbtree A),
       member A cmp x t = false ->
       size A (insert A cmp x t) = S (size A t). *)
