package rocqstar

/** AST for a subset of the Rocq language focused on Prop definitions. */

sealed trait Term

case class Ident(name: String) extends Term

case class App(fn: Term, arg: Term) extends Term // f x

enum Sort extends Term:
    case Prop, Set, SProp, Type

case class Forall(binders: List[Binder], body: Term) extends Term // forall (x : A), B

case class Fun(binders: List[Binder], body: Term) extends Term // fun (x : A) => t

case class Arrow(lhs: Term, rhs: Term) extends Term // A -> B

case class Let(name: String, ty: Option[Term], value: Term, body: Term) extends Term // let x : T := v in b

case class Match(scrutinee: Term, returnType: Option[Term], cases: List[MatchBranch])
    extends Term // match t return T with ...

case class MatchBranch(pattern: Pattern, body: Term)

enum Pattern:
    case PVar(name: String)
    case PApp(constructor: String, args: List[Pattern])
    case PWild

enum Binder:
    case Untyped(name: String)
    case Typed(names: List[String], ty: Term)

case class Constructor(name: String, binders: List[Binder], ty: Option[Term])

case class RecordField(name: String, ty: Term)

enum Command:
    case Definition(name: String, binders: List[Binder], ty: Option[Term], body: Term)
    case Fixpoint(name: String, binders: List[Binder], ty: Option[Term], body: Term)
    case Theorem(kind: String, name: String, binders: List[Binder], ty: Term, body: Option[Term])
    case Inductive(
        name: String,
        binders: List[Binder],
        arity: Option[Term],
        constructors: List[Constructor]
    )
    case Record(
        name: String,
        binders: List[Binder],
        arity: Option[Term],
        constructor: String,
        fields: List[RecordField]
    )
