package rocqstar

/** Renders ScalaDecl nodes to formatted Scala 3 source using a StringBuilder. */
object ScalaPrinter:

    def print(decls: List[ScalaDecl], indentWidth: Int = 4): String =
        val sb = StringBuilder()
        val pad = " " * indentWidth
        var first = true
        for decl <- decls do
            if !first then sb.append("\n")
            first = false
            printDecl(sb, decl, pad)
        sb.toString

    // ---- Declarations ----

    private def printDecl(sb: StringBuilder, decl: ScalaDecl, pad: String): Unit = decl match
        case ScalaDecl.TraitDecl(name, typeParams, isSealed) =>
            if isSealed then sb.append("sealed ")
            sb.append("trait ").append(name)
            printTypeParams(sb, typeParams)
            sb.append("\n")

        case ScalaDecl.CaseObjectDecl(name, parent) =>
            sb.append("case object ").append(name).append(" extends ")
            printType(sb, parent)
            sb.append("\n")

        case ScalaDecl.CaseClassDecl(name, typeParams, params, parent) =>
            sb.append("case class ").append(name)
            printTypeParams(sb, typeParams)
            sb.append("(")
            printParamList(sb, params)
            sb.append(")")
            parent.foreach { p =>
                sb.append(" extends ")
                printType(sb, p)
            }
            sb.append("\n")

        case ScalaDecl.DefDecl(name, typeParams, paramLists, returnType, body) =>
            sb.append("def ").append(name)
            printTypeParams(sb, typeParams)
            paramLists.foreach: pl =>
                sb.append("(")
                printParamList(sb, pl)
                sb.append(")")
            sb.append(": ")
            printType(sb, returnType)
            sb.append(" =\n")
            printExpr(sb, body, indent = 1, pad)
            sb.append("\n")

    // ---- Type parameters ----

    private def printTypeParams(sb: StringBuilder, tps: List[String]): Unit =
        if tps.nonEmpty then
            sb.append("[")
            sb.append(tps.mkString(", "))
            sb.append("]")

    // ---- Parameter list ----

    private def printParamList(sb: StringBuilder, params: List[ScalaParam]): Unit =
        var first = true
        for p <- params do
            if !first then sb.append(", ")
            first = false
            sb.append(p.name).append(": ")
            printType(sb, p.ty)

    // ---- Types ----

    private def printType(sb: StringBuilder, ty: ScalaType): Unit = ty match
        case ScalaType.Named(name) =>
            sb.append(name)

        case ScalaType.Applied(name, args) =>
            sb.append(name).append("[")
            var first = true
            for a <- args do
                if !first then sb.append(", ")
                first = false
                printType(sb, a)
            sb.append("]")

        case ScalaType.Function(from, to) =>
            from match
                case _: ScalaType.Function =>
                    sb.append("(")
                    printType(sb, from)
                    sb.append(")")
                case _ =>
                    printType(sb, from)
            sb.append(" => ")
            printType(sb, to)

    // ---- Expressions (indented, for def body position) ----

    private def appendIndent(sb: StringBuilder, level: Int, pad: String): Unit =
        var i = 0
        while i < level do
            sb.append(pad)
            i += 1

    private def printExpr(sb: StringBuilder, expr: ScalaTerm, indent: Int, pad: String): Unit =
        expr match
            case ScalaTerm.Ref(name) =>
                appendIndent(sb, indent, pad)
                sb.append(name)

            case app: ScalaTerm.Apply =>
                appendIndent(sb, indent, pad)
                printApplyInline(sb, app)

            case ScalaTerm.Lambda(params, body) =>
                appendIndent(sb, indent, pad)
                sb.append("(")
                printParamList(sb, params)
                sb.append(") => ")
                printExprInline(sb, body)

            case ScalaTerm.Block(vals, expr) =>
                // Scala 3 indentation-based block: val defs then expression, all at same indent
                for v <- vals do
                    appendIndent(sb, indent, pad)
                    sb.append("val ").append(v.name)
                    v.ty.foreach: t =>
                        sb.append(": ")
                        printType(sb, t)
                    sb.append(" = ")
                    printExprInline(sb, v.value)
                    sb.append("\n")
                printExpr(sb, expr, indent, pad)

            case ScalaTerm.MatchExpr(scrutinee, cases) =>
                appendIndent(sb, indent, pad)
                printExprInline(sb, scrutinee)
                sb.append(" match\n")
                for c <- cases do
                    appendIndent(sb, indent + 1, pad)
                    sb.append("case ")
                    printPattern(sb, c.pattern)
                    sb.append(" => ")
                    printExprInline(sb, c.body)
                    sb.append("\n")

    // ---- Expressions (inline, no leading indent) ----

    private def printExprInline(sb: StringBuilder, expr: ScalaTerm): Unit = expr match
        case ScalaTerm.Ref(name) =>
            sb.append(name)

        case app: ScalaTerm.Apply =>
            printApplyInline(sb, app)

        case ScalaTerm.Lambda(params, body) =>
            sb.append("(")
            printParamList(sb, params)
            sb.append(") => ")
            printExprInline(sb, body)

        case ScalaTerm.Block(vals, expr) =>
            sb.append("{ ")
            for v <- vals do
                sb.append("val ").append(v.name)
                v.ty.foreach: t =>
                    sb.append(": ")
                    printType(sb, t)
                sb.append(" = ")
                printExprInline(sb, v.value)
                sb.append("; ")
            printExprInline(sb, expr)
            sb.append(" }")

        case ScalaTerm.MatchExpr(scrutinee, cases) =>
            printExprInline(sb, scrutinee)
            sb.append(" match { ")
            for c <- cases do
                sb.append("case ")
                printPattern(sb, c.pattern)
                sb.append(" => ")
                printExprInline(sb, c.body)
                sb.append("; ")
            sb.append("}")

    // ---- Apply flattening ----

    /** Flatten nested Apply into head(arg1, arg2, ...) */
    private def printApplyInline(sb: StringBuilder, app: ScalaTerm.Apply): Unit =
        val (head, args) = collectApply(app)
        printExprInline(sb, head)
        sb.append("(")
        var first = true
        for a <- args do
            if !first then sb.append(", ")
            first = false
            printExprInline(sb, a)
        sb.append(")")

    private def collectApply(expr: ScalaTerm): (ScalaTerm, List[ScalaTerm]) =
        def go(e: ScalaTerm, acc: List[ScalaTerm]): (ScalaTerm, List[ScalaTerm]) = e match
            case ScalaTerm.Apply(fn, arg) => go(fn, arg :: acc)
            case other                    => (other, acc)
        go(expr, Nil)

    // ---- Patterns ----

    private def printPattern(sb: StringBuilder, pat: ScalaPattern): Unit = pat match
        case ScalaPattern.Wildcard =>
            sb.append("_")

        case ScalaPattern.Bind(name) =>
            sb.append(name)

        case ScalaPattern.Unapply(name, args) =>
            sb.append(name).append("(")
            var first = true
            for a <- args do
                if !first then sb.append(", ")
                first = false
                printPattern(sb, a)
            sb.append(")")
