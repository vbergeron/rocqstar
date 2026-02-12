(* ================================================================
   Protocol & Message Definitions
   Industrial precedent: Verdi (UW), IronFleet (Microsoft)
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

Inductive string : Type :=
  | empty_string
  | char_cons : nat -> string -> string.

Inductive pair (A B : Type) : Type :=
  | mkpair : A -> B -> pair A B.

Definition fst (A B : Type) (p : pair A B) : A :=
  match p with
  | mkpair _ _ a _ => a
  end.

Definition snd (A B : Type) (p : pair A B) : B :=
  match p with
  | mkpair _ _ _ b => b
  end.

(* --- HTTP-like Protocol --- *)

Inductive http_method : Type :=
  | GET
  | POST
  | PUT
  | DELETE
  | PATCH.

Inductive content_type : Type :=
  | JSON
  | XML
  | PlainText
  | OctetStream.

Record header : Type := mk_header {
  header_name  : string ;
  header_value : string
}.

Record http_request : Type := mk_request {
  method  : http_method ;
  path    : string ;
  headers : list header ;
  body    : option string
}.

Inductive status_code : Type :=
  | OK
  | Created
  | BadRequest
  | Unauthorized
  | NotFound
  | ServerError.

Record http_response : Type := mk_response {
  status  : status_code ;
  resp_headers : list header ;
  payload : option string
}.

Definition is_success (s : status_code) : bool :=
  match s with
  | OK => true
  | Created => true
  | _ => false
  end.

Definition is_client_error (s : status_code) : bool :=
  match s with
  | BadRequest => true
  | Unauthorized => true
  | NotFound => true
  | _ => false
  end.

Definition is_read_only (m : http_method) : bool :=
  match m with
  | GET => true
  | _ => false
  end.

Definition is_idempotent (m : http_method) : bool :=
  match m with
  | GET => true
  | PUT => true
  | DELETE => true
  | _ => false
  end.

(* --- Simple Router --- *)

Inductive route_result (A : Type) : Type :=
  | Matched : A -> route_result A
  | NoMatch.

Record route (A : Type) : Type := mk_route {
  route_method : http_method ;
  route_path   : string ;
  handler      : http_request -> A
}.

(* Theorem idempotent_methods_safe_to_retry :
     forall (r : http_request),
       is_idempotent (method r) = true ->
       forall (n : nat), replay n r = replay (S O) r. *)

(* Theorem read_only_no_side_effect :
     forall (r : http_request) (s : state),
       is_read_only (method r) = true ->
       state_after r s = s. *)
