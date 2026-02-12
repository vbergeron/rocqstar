(* ================================================================
   Financial & Business Logic — Transactions and validation
   Industrial precedent: Tezos, smart contracts, trading systems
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

Definition andb (a b : bool) : bool :=
  match a with
  | true => b
  | false => false
  end.

Definition orb (a b : bool) : bool :=
  match a with
  | true => true
  | false => b
  end.

Definition negb (b : bool) : bool :=
  match b with
  | true => false
  | false => true
  end.

(* --- Domain types --- *)

Inductive currency : Type :=
  | USD
  | EUR
  | GBP
  | JPY
  | CHF.

Record amount : Type := mk_amount {
  value : nat ;
  curr  : currency
}.

Inductive account_type : Type :=
  | Checking
  | Savings
  | Investment.

Record account : Type := mk_account {
  account_id   : string ;
  account_type_ : account_type ;
  balance      : amount ;
  is_frozen    : bool
}.

Inductive tx_type : Type :=
  | Deposit
  | Withdrawal
  | Transfer.

Inductive tx_status : Type :=
  | Pending
  | Approved
  | Rejected
  | Settled.

Record transaction : Type := mk_tx {
  tx_id       : string ;
  tx_kind     : tx_type ;
  from_acct   : string ;
  to_acct     : string ;
  tx_amount   : amount ;
  status      : tx_status
}.

(* --- Validation rules --- *)

Definition same_currency (a b : amount) : bool :=
  match curr a with
  | USD => match curr b with | USD => true | _ => false end
  | EUR => match curr b with | EUR => true | _ => false end
  | GBP => match curr b with | GBP => true | _ => false end
  | JPY => match curr b with | JPY => true | _ => false end
  | CHF => match curr b with | CHF => true | _ => false end
  end.

Definition leb (n m : nat) : bool :=
  match minus n m with
  | O => true
  | _ => false
  end.

Definition exceeds_limit (limit : nat) (tx : transaction) : bool :=
  negb (leb (value (tx_amount tx)) limit).

Definition can_withdraw (acct : account) (amt : amount) : bool :=
  andb (negb (is_frozen acct))
       (andb (same_currency (balance acct) amt)
             (leb (value amt) (value (balance acct)))).

Definition validate_transfer (from to_ : account) (amt : amount) : bool :=
  andb (can_withdraw from amt)
       (andb (negb (is_frozen to_))
             (same_currency (balance to_) amt)).

(* --- Batch processing --- *)

Fixpoint count_by_status (s : tx_status) (txs : list transaction) : nat :=
  match txs with
  | nil _ => O
  | cons _ tx rest =>
    match status tx with
    | Pending =>   match s with | Pending => S (count_by_status s rest) | _ => count_by_status s rest end
    | Approved =>  match s with | Approved => S (count_by_status s rest) | _ => count_by_status s rest end
    | Rejected =>  match s with | Rejected => S (count_by_status s rest) | _ => count_by_status s rest end
    | Settled =>   match s with | Settled => S (count_by_status s rest) | _ => count_by_status s rest end
    end
  end.

Fixpoint total_value (txs : list transaction) : nat :=
  match txs with
  | nil _ => O
  | cons _ tx rest => plus (value (tx_amount tx)) (total_value rest)
  end.

Fixpoint filter_pending (txs : list transaction) : list transaction :=
  match txs with
  | nil _ => nil transaction
  | cons _ tx rest =>
    match status tx with
    | Pending => cons transaction tx (filter_pending rest)
    | _ => filter_pending rest
    end
  end.

Fixpoint approve_all (txs : list transaction) : list transaction :=
  match txs with
  | nil _ => nil transaction
  | cons _ tx rest =>
    match status tx with
    | Pending => cons transaction (set_status tx Approved) (approve_all rest)
    | _ => cons transaction tx (approve_all rest)
    end
  end.

(* --- Ledger --- *)

Record ledger_entry : Type := mk_ledger_entry {
  entry_tx   : transaction ;
  running_total : nat
}.

Fixpoint build_ledger (txs : list transaction) (running : nat) : list ledger_entry :=
  match txs with
  | nil _ => nil ledger_entry
  | cons _ tx rest =>
    let new_total := plus running (value (tx_amount tx)) in
    cons ledger_entry
      (mk_ledger_entry tx new_total)
      (build_ledger rest new_total)
  end.

(* Theorem validate_transfer_sufficient_funds :
     forall (from to_ : account) (amt : amount),
       validate_transfer from to_ amt = true ->
       leb (value amt) (value (balance from)) = true. *)

(* Theorem total_value_approved_leq_total :
     forall (txs : list transaction),
       leb (total_value (filter_by_status Approved txs)) (total_value txs) = true. *)

(* Theorem approve_all_no_pending :
     forall (txs : list transaction),
       count_by_status Pending (approve_all txs) = O. *)

(* Theorem ledger_running_total_monotonic :
     forall (txs : list transaction) (n : nat),
       is_sorted_ascending (map running_total (build_ledger txs n)). *)
