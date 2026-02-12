package rocqstar

/** Scala AST — target language for Rocq-to-Scala code generation. */

enum ScalaType:
    case Named(name: String)
    case Applied(name: String, args: List[ScalaType])
    case Function(from: ScalaType, to: ScalaType)

enum ScalaTerm:
    case Ref(name: String)
    case Apply(fn: ScalaTerm, arg: ScalaTerm)
    case Lambda(params: List[ScalaParam], body: ScalaTerm)
    case Block(vals: List[ScalaValDef], expr: ScalaTerm)
    case MatchExpr(scrutinee: ScalaTerm, cases: List[ScalaCaseDef])

case class ScalaParam(name: String, ty: ScalaType)

case class ScalaValDef(name: String, ty: Option[ScalaType], value: ScalaTerm)

case class ScalaCaseDef(pattern: ScalaPattern, body: ScalaTerm)

enum ScalaPattern:
    case Wildcard
    case Bind(name: String)
    case Unapply(name: String, args: List[ScalaPattern])

enum ScalaDecl:
    case TraitDecl(name: String, typeParams: List[String], isSealed: Boolean)
    case CaseClassDecl(
        name: String,
        typeParams: List[String],
        params: List[ScalaParam],
        parent: Option[ScalaType]
    )
    case CaseObjectDecl(name: String, parent: ScalaType)
    case DefDecl(
        name: String,
        typeParams: List[String],
        paramLists: List[List[ScalaParam]],
        returnType: ScalaType,
        body: ScalaTerm
    )
