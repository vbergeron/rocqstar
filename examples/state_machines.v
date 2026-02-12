(* ================================================================
   State Machines & Embedded Systems
   Industrial precedent: Airbus (CompCert), automotive ECUs, medical devices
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

Inductive pair (A B : Type) : Type :=
  | mkpair : A -> B -> pair A B.

Definition andb (a b : bool) : bool :=
  match a with
  | true => b
  | false => false
  end.

(* ================================================================
   Example 1: Door access control
   ================================================================ *)

Inductive door_state : Type :=
  | Locked
  | Unlocked
  | Open.

Inductive door_event : Type :=
  | InsertKey
  | RemoveKey
  | TurnHandle
  | Push
  | CloseDoor.

Definition door_step (s : door_state) (e : door_event) : door_state :=
  match s with
  | Locked =>
    match e with
    | InsertKey => Unlocked
    | _ => Locked
    end
  | Unlocked =>
    match e with
    | RemoveKey => Locked
    | TurnHandle => Open
    | _ => Unlocked
    end
  | Open =>
    match e with
    | CloseDoor => Locked
    | _ => Open
    end
  end.

Definition door_is_secure (s : door_state) : bool :=
  match s with
  | Locked => true
  | _ => false
  end.

(* ================================================================
   Example 2: Elevator controller
   ================================================================ *)

Inductive direction : Type :=
  | Up
  | Down
  | Idle.

Record elevator_state : Type := mk_elevator {
  current_floor : nat ;
  target_floor  : option nat ;
  door_open     : bool ;
  moving        : direction
}.

Inductive elevator_event : Type :=
  | CallToFloor   : nat -> elevator_event
  | ReachedFloor  : nat -> elevator_event
  | OpenDoors
  | CloseDoors
  | EmergencyStop.

Definition elevator_init : elevator_state :=
  mk_elevator O (None nat) false Idle.

Definition elevator_step (s : elevator_state) (e : elevator_event) : elevator_state :=
  match e with
  | EmergencyStop =>
      mk_elevator (current_floor s) (None nat) false Idle
  | OpenDoors =>
      match moving s with
      | Idle => mk_elevator (current_floor s) (target_floor s) true Idle
      | _ => s
      end
  | CloseDoors =>
      mk_elevator (current_floor s) (target_floor s) false (moving s)
  | CallToFloor floor =>
      match door_open s with
      | true => s
      | false => mk_elevator (current_floor s) (Some nat floor) false Up
      end
  | ReachedFloor floor =>
      mk_elevator floor (None nat) false Idle
  end.

Definition elevator_is_safe (s : elevator_state) : bool :=
  match moving s with
  | Idle => true
  | _ => andb (negb (door_open s)) true
  end.

(* ================================================================
   Example 3: Traffic light controller
   ================================================================ *)

Inductive light_color : Type :=
  | LRed
  | LYellow
  | LGreen.

Record intersection : Type := mk_intersection {
  north_south : light_color ;
  east_west   : light_color ;
  tick_count  : nat
}.

Definition safe_intersection (i : intersection) : bool :=
  match north_south i with
  | LGreen =>
    match east_west i with
    | LRed => true
    | _ => false
    end
  | LYellow =>
    match east_west i with
    | LRed => true
    | _ => false
    end
  | LRed => true
  end.

Definition next_light (c : light_color) : light_color :=
  match c with
  | LRed => LGreen
  | LGreen => LYellow
  | LYellow => LRed
  end.

Definition intersection_tick (i : intersection) : intersection :=
  match tick_count i with
  | O =>
    match north_south i with
    | LGreen  => mk_intersection LYellow (east_west i) (S (S O))
    | LYellow => mk_intersection LRed (LGreen) (S (S (S (S (S O)))))
    | LRed    =>
      match east_west i with
      | LGreen  => mk_intersection (north_south i) LYellow (S (S O))
      | LYellow => mk_intersection LGreen LRed (S (S (S (S (S O)))))
      | LRed    => mk_intersection LGreen LRed (S (S (S (S (S O)))))
      end
    end
  | S n => mk_intersection (north_south i) (east_west i) n
  end.

(* ================================================================
   Generic runner: fold a state machine over a list of events
   ================================================================ *)

Fixpoint run (S E : Type) (step : S -> E -> S) (init : S) (events : list E) : S :=
  match events with
  | nil _ => init
  | cons _ e rest => run S E step (step init e) rest
  end.

Fixpoint trace (S E : Type) (step : S -> E -> S) (init : S) (events : list E) : list S :=
  match events with
  | nil _ => cons S init (nil S)
  | cons _ e rest =>
    let next := step init e in
    cons S init (trace S E step next rest)
  end.

Fixpoint all_satisfy (S : Type) (pred : S -> bool) (states : list S) : bool :=
  match states with
  | nil _ => true
  | cons _ s rest =>
    match pred s with
    | true => all_satisfy S pred rest
    | false => false
    end
  end.

(* Theorem door_lock_after_close :
     forall (events : list door_event),
       last_event events = Some door_event CloseDoor ->
       door_is_secure (run door_state door_event door_step Locked events) = true. *)

(* Theorem elevator_doors_closed_while_moving :
     forall (s : elevator_state) (e : elevator_event),
       elevator_is_safe s = true ->
       elevator_is_safe (elevator_step s e) = true. *)

(* Theorem intersection_always_safe :
     forall (i : intersection) (n : nat),
       safe_intersection i = true ->
       safe_intersection (iterate intersection_tick i n) = true. *)

(* Theorem traffic_no_dual_green :
     forall (i : intersection),
       safe_intersection i = true ->
       north_south i = LGreen -> east_west i = LRed. *)
