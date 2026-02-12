package rocqstar

import fastparse.*

/**
 * Custom whitespace handler for Rocq: skips spaces, tabs, newlines, and nested `(* ... *)` comments.
 */
object RocqWhitespace extends Whitespace:
    def apply(ctx: ParsingRun[?]): ParsingRun[Unit] =
        implicit val ctx0: ParsingRun[?] = ctx
        import NoWhitespace.*
        CharsWhileIn(" \t\r\n", 0) ~~
            (comment ~~ CharsWhileIn(" \t\r\n", 0)).repX(0)

    private def comment[$: P]: P[Unit] =
        import NoWhitespace.*
        P("(*" ~~ (comment | (!"*)" ~~ AnyChar)).repX ~~ "*)")

/** FastParse parsers for a subset of Rocq focused on Prop. */
object RocqParser:

    given Whitespace = RocqWhitespace

    private val keywords: Set[String] = Set(
      "_",
      "Axiom",
      "CoFixpoint",
      "Definition",
      "Fixpoint",
      "Hypothesis",
      "Inductive",
      "Parameter",
      "Prop",
      "SProp",
      "Set",
      "Theorem",
      "Type",
      "Variable",
      "as",
      "at",
      "cofix",
      "else",
      "end",
      "fix",
      "for",
      "forall",
      "fun",
      "if",
      "in",
      "let",
      "match",
      "return",
      "struct",
      "then",
      "where",
      "with",
      "Lemma",
      "Fact",
      "Remark",
      "Corollary",
      "Proposition",
      "Property",
      "Record",
      "Structure"
    )

    private def isIdentStart(c: Char): Boolean =
        c.isLetter || c == '_'

    private def isIdentChar(c: Char): Boolean =
        c.isLetterOrDigit || c == '_' || c == '\''

    // ─── Lexical ─────────────────────────────────────────────

    /** Parse a raw identifier-shaped string (no keyword rejection). */
    private def identRaw[$: P]: P[String] =
        import NoWhitespace.*
        P(
          (CharPred(isIdentStart) ~~ CharsWhile(isIdentChar, 0)).!
        )

    /** Parse an identifier, rejecting keywords and bare `_`. */
    def ident[$: P]: P[String] = P(
      identRaw.filter(s => !keywords.contains(s))
    )

    /** Parse a keyword string, ensuring it's not a prefix of a longer ident. */
    private def kw[$: P](s: String): P[Unit] =
        import NoWhitespace.*
        P(s ~~ !CharPred(isIdentChar))

    /** Parse a sort keyword: Prop, SProp, Set, Type. */
    def sort[$: P]: P[Term] = P(
      kw("SProp").map(_ => Sort.SProp)
          | kw("Prop").map(_ => Sort.Prop)
          | kw("Set").map(_ => Sort.Set)
          | kw("Type").map(_ => Sort.Type)
    )

    // ─── Names and Binders ──────────────────────────────────

    /** A name is `_` or an identifier. */
    def name[$: P]: P[String] = P(
      "_".!.map(_ => "_") | ident
    )

    /** A typed binder: `( name+ : type )`. */
    private def typedBinder[$: P]: P[Binder.Typed] = P(
      "(" ~/ name.rep(1) ~ ":" ~ term ~ ")"
    ).map { case (names, ty) => Binder.Typed(names.toList, ty) }

    /** A single binder: typed `(x y : T)` or untyped `x`. */
    def binder[$: P]: P[Binder] = P(
      typedBinder | name.map(Binder.Untyped(_))
    )

    /**
     * Open binders as used in `forall` and `fun`:
     *   - `name+ : type` (all sharing one type, no parens)
     *   - `binder+`
     */
    def openBinders[$: P]: P[List[Binder]] = P(
      (name.rep(1) ~ ":" ~ term).map { case (ns, ty) =>
          List(Binder.Typed(ns.toList, ty))
      }
          | binder.rep(1).map(_.toList)
    )

    // ─── Patterns ────────────────────────────────────────────

    /** Atomic pattern: wildcard `_` or a variable/constructor name. */
    private def pattern0[$: P]: P[Pattern] = P(
      kw("_").map(_ => Pattern.PWild)
          | ident.map(Pattern.PVar(_))
          | ("(" ~/ pattern ~ ")")
    )

    /** Pattern: constructor application `C p1 p2 ...` or atomic. */
    def pattern[$: P]: P[Pattern] = P(
      (ident ~ pattern0.rep(1)).map { case (c, args) =>
          Pattern.PApp(c, args.toList)
      }
          | pattern0
    )

    /** A single match branch: `| pattern => term`. */
    private def matchCase[$: P]: P[MatchBranch] = P(
      "|" ~/ pattern ~ "=>" ~ term
    ).map { case (p, t) => MatchBranch(p, t) }

    // ─── Terms ───────────────────────────────────────────────

    /** Atomic terms: sort literals, identifiers, parenthesised terms. */
    def term0[$: P]: P[Term] = P(
      sort
          | ident.map(Ident.apply)
          | ("(" ~/ term ~ ")")
    )

    /**
     * Application and other term10-level constructs. Application: `term0 term0 ...` left-folded into App nodes. Also
     * includes forall, fun, let, match at this level.
     */
    def term10[$: P]: P[Term] = P(
      termForall | termFun | termLet | termMatch | termApp
    )

    /** Function application: `f x y z` = App(App(App(f, x), y), z). */
    private def termApp[$: P]: P[Term] = P(
      term0.rep(1).map(ts => ts.reduceLeft(App.apply))
    )

    /** `forall binders , type` */
    private def termForall[$: P]: P[Term] = P(
      kw("forall") ~/ openBinders ~ "," ~ term
    ).map { case (bs, body) => Forall(bs, body) }

    /** `fun binders => term` */
    private def termFun[$: P]: P[Term] = P(
      kw("fun") ~/ openBinders ~ "=>" ~ term
    ).map { case (bs, body) => Fun(bs, body) }

    /** `let name (: type)? := term in term` */
    private def termLet[$: P]: P[Term] = P(
      kw("let") ~/ name ~ (":" ~ term).? ~ ":=" ~ term ~ kw("in") ~ term
    ).map { case (n, ty, v, b) => Let(n, ty, v, b) }

    /** `match term (return type)? with | pattern => term ... end` */
    private def termMatch[$: P]: P[Term] = P(
      kw("match") ~/ term ~ (kw("return") ~ term).? ~ kw("with") ~
          matchCase.rep ~ kw("end")
    ).map { case (scrutinee, ret, cases) =>
        Match(scrutinee, ret, cases.toList)
    }

    /**
     * Arrow type: `A -> B -> C` is right-associative. Precedence: between term10 and the top-level term.
     */
    def termArrow[$: P]: P[Term] = P(
      term10 ~ ("->" ~/ termArrow).?
    ).map {
        case (lhs, Some(rhs)) => Arrow(lhs, rhs)
        case (lhs, None)      => lhs
    }

    /** Top-level term. */
    def term[$: P]: P[Term] = P(termArrow)

    // ─── Top-level Commands ──────────────────────────────────

    /** `Definition ident binder* (: type)? := term .` */
    def definition[$: P]: P[Command.Definition] = P(
      kw("Definition") ~/ ident ~ binder.rep ~ (":" ~ term).? ~ ":=" ~ term ~ "."
    ).map { case (name, binders, ty, body) =>
        Command.Definition(name, binders.toList, ty, body)
    }

    /** `Fixpoint ident binder* {struct ident}? (: type)? := term .` */
    def fixpoint[$: P]: P[Command.Fixpoint] = P(
      kw("Fixpoint") ~/ ident ~ binder.rep ~ ("{" ~ kw("struct") ~ ident ~ "}").? ~
          (":" ~ term).? ~ ":=" ~ term ~ "."
    ).map { case (name, binders, _, ty, body) =>
        Command.Fixpoint(name, binders.toList, ty, body)
    }

    /** `(Theorem | Lemma | ...) ident binder* : type (:= term)? .` */
    def theorem[$: P]: P[Command.Theorem] = P(
      (kw("Theorem") | kw("Lemma") | kw("Fact") | kw("Remark") |
          kw("Corollary") | kw("Proposition") | kw("Property")).! ~/
          ident ~ binder.rep ~ ":" ~ term ~ (":=" ~ term).? ~ "."
    ).map { case (kind, name, binders, ty, body) =>
        Command.Theorem(kind, name, binders.toList, ty, body)
    }

    // ─── Inductive ────────────────────────────────────────

    /** A single constructor: `ident binder* (: type)?`. */
    private def constructor[$: P]: P[Constructor] = P(
      ident ~ binder.rep ~ (":" ~ term).?
    ).map { case (name, binders, ty) => Constructor(name, binders.toList, ty) }

    /** `Inductive ident binder* (: type)? := (|? constructor (| constructor)*)? .` */
    def inductive[$: P]: P[Command.Inductive] = P(
      kw("Inductive") ~/ ident ~ binder.rep ~ (":" ~ term).? ~ ":=" ~
          ("|".? ~ constructor ~ ("|" ~ constructor).rep).? ~ "."
    ).map { case (name, binders, arity, ctorsOpt) =>
        val ctors = ctorsOpt match
            case None                => Nil
            case Some((first, rest)) => first :: rest.toList
        Command.Inductive(name, binders.toList, arity, ctors)
    }

    // ─── Record ─────────────────────────────────────────

    /** A single record field: `ident : type`. */
    private def recordField[$: P]: P[RecordField] = P(
      ident ~ ":" ~ term
    ).map { case (name, ty) => RecordField(name, ty) }

    /** `(Record | Structure) ident binder* (: type)? := ident { field (; field)* } .` */
    def record[$: P]: P[Command.Record] = P(
      (kw("Record") | kw("Structure")) ~/ ident ~ binder.rep ~
          (":" ~ term).? ~ ":=" ~ ident ~ "{" ~
          recordField ~ (";" ~ recordField).rep ~ "}" ~ "."
    ).map { case (name, binders, arity, ctor, first, rest) =>
        Command.Record(name, binders.toList, arity, ctor, first :: rest.toList)
    }

    /** A single command (Definition, Fixpoint, Theorem-like, Record, or Inductive). */
    def command[$: P]: P[Command] = P(definition | fixpoint | theorem | record | inductive)

    /**
     * A document: sequence of commands. `Pass ~` triggers leading whitespace/comment consumption.
     */
    def document[$: P]: P[Seq[Command]] = P(Pass ~ command.rep ~ End)

    // ─── Entry points ────────────────────────────────────────

    /** Parse a single term (consuming all input). */
    def parseTerm(input: String): Parsed[Term] =
        parse(input, term(using _))

    /** Parse a document (sequence of commands). */
    def parseDocument(input: String): Parsed[Seq[Command]] =
        parse(input, document(using _))
