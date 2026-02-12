package rocqstar

/**
 * Translates Rocq AST commands to Scala AST declarations.
 *
 * Only pure computational code is translated. Any command mentioning Prop or SProp is silently skipped. Theorems are
 * always skipped.
 */
object ScalaCodegen:

    // ---- Prop filter ----

    /** Returns true if the term contains Sort.Prop or Sort.SProp anywhere. */
    def containsProp(term: Term): Boolean = term match
        case Sort.Prop | Sort.SProp         => true
        case Sort.Set | Sort.Type           => false
        case Ident(_)                       => false
        case App(fn, arg)                   => containsProp(fn) || containsProp(arg)
        case Forall(binders, body)          => binders.exists(binderContainsProp) || containsProp(body)
        case Fun(binders, body)             => binders.exists(binderContainsProp) || containsProp(body)
        case Arrow(lhs, rhs)                => containsProp(lhs) || containsProp(rhs)
        case Let(_, ty, value, body)        => ty.exists(containsProp) || containsProp(value) || containsProp(body)
        case Match(scrutinee, retTy, cases) =>
            containsProp(scrutinee) ||
            retTy.exists(containsProp) ||
            cases.exists(c => containsProp(c.body))

    def binderContainsProp(binder: Binder): Boolean = binder match
        case Binder.Untyped(_)   => false
        case Binder.Typed(_, ty) => containsProp(ty)

    def constructorContainsProp(ctor: Constructor): Boolean =
        ctor.binders.exists(binderContainsProp) || ctor.ty.exists(containsProp)

    def commandContainsProp(cmd: Command): Boolean = cmd match
        case Command.Theorem(_, _, _, _, _)              => true // always skip
        case Command.Inductive(_, binders, arity, ctors) =>
            binders.exists(binderContainsProp) ||
            arity.exists(containsProp) ||
            ctors.exists(constructorContainsProp)
        case Command.Definition(_, binders, ty, body)    =>
            binders.exists(binderContainsProp) ||
            ty.exists(containsProp) ||
            containsProp(body)
        case Command.Fixpoint(_, binders, ty, body)     =>
            binders.exists(binderContainsProp) ||
            ty.exists(containsProp) ||
            containsProp(body)
        case Command.Record(_, binders, arity, _, fields) =>
            binders.exists(binderContainsProp) ||
            arity.exists(containsProp) ||
            fields.exists(f => containsProp(f.ty))

    // ---- Entry point ----

    /** Translate a list of Rocq commands to Scala declarations, skipping Prop-based and Theorems. */
    def translate(commands: List[Command]): List[ScalaDecl] =
        commands.filterNot(commandContainsProp).flatMap(translateCommand)

    def translateCommand(cmd: Command): List[ScalaDecl] = cmd match
        case Command.Theorem(_, _, _, _, _) => Nil
        case ind: Command.Inductive         => translateInductive(ind)
        case rec: Command.Record            => List(translateRecord(rec))
        case defn: Command.Definition       => List(translateDefinition(defn))
        case fp: Command.Fixpoint           =>
            List(translateDefinition(Command.Definition(fp.name, fp.binders, fp.ty, fp.body)))

    // ---- Inductive ----

    def translateInductive(ind: Command.Inductive): List[ScalaDecl] =
        val typeParams = extractTypeParams(ind.binders)
        val parentType = mkParentType(ind.name, typeParams)
        val traitDecl  = ScalaDecl.TraitDecl(ind.name, typeParams, isSealed = true)
        val ctorDecls  = ind.constructors.map(translateConstructor(_, typeParams, parentType, ind.name))
        traitDecl :: ctorDecls

    /** Binders typed as Type or Set become type parameters. */
    def extractTypeParams(binders: List[Binder]): List[String] =
        binders.flatMap:
            case Binder.Typed(names, Sort.Type | Sort.Set) => names
            case _                                         => Nil

    def mkParentType(name: String, typeParams: List[String]): ScalaType =
        if typeParams.isEmpty then ScalaType.Named(name)
        else ScalaType.Applied(name, typeParams.map(ScalaType.Named.apply))

    def translateConstructor(
        ctor: Constructor,
        typeParams: List[String],
        parentType: ScalaType,
        inductiveName: String
    ): ScalaDecl =
        val params = ctorParams(ctor, inductiveName)
        if params.isEmpty then ScalaDecl.CaseObjectDecl(ctor.name, parentType)
        else ScalaDecl.CaseClassDecl(ctor.name, typeParams, params, Some(parentType))

    /** Extract constructor parameters from binders and/or arrow-chain type annotation. */
    def ctorParams(ctor: Constructor, inductiveName: String): List[ScalaParam] =
        val fromBinders = ctor.binders.flatMap(binderToParams)
        val fromTy      = ctor.ty match
            case Some(ty) => unfoldArrowParams(ty)
            case None     => Nil
        fromBinders ++ fromTy

    /**
     * Unfold an arrow chain A -> B -> ... -> ReturnType into params, dropping the final return type. Generates
     * synthetic names v0, v1, ...
     */
    def unfoldArrowParams(ty: Term): List[ScalaParam] =
        def go(t: Term, idx: Int): List[ScalaParam] = t match
            case Arrow(lhs, rhs) => ScalaParam(s"v$idx", translateType(lhs)) :: go(rhs, idx + 1)
            case _               => Nil // final return type, drop it
        go(ty, 0)

    // ---- Record ----

    def translateRecord(rec: Command.Record): ScalaDecl =
        val typeParams = extractTypeParams(rec.binders)
        val params     = rec.fields.map(f => ScalaParam(f.name, translateType(f.ty)))
        ScalaDecl.CaseClassDecl(rec.name, typeParams, params, None)

    // ---- Definition ----

    def translateDefinition(defn: Command.Definition): ScalaDecl =
        val typeParams                   = extractTypeParams(defn.binders)
        val valueParams                  = extractValueParams(defn.binders)
        val (extraParamLists, innerBody) = flattenFun(defn.body)
        val allParamLists                =
            if valueParams.nonEmpty then valueParams :: extraParamLists
            else extraParamLists
        val totalExtraParams             = extraParamLists.map(_.length).sum
        val returnType                   = defn.ty
            .map(translateType)
            .map(peelFunctionType(_, totalExtraParams))
            .getOrElse(ScalaType.Named("Any"))
        ScalaDecl.DefDecl(defn.name, typeParams, allParamLists, returnType, translateExpr(innerBody))

    /** Extract value params (binders NOT typed as Type/Set). */
    def extractValueParams(binders: List[Binder]): List[ScalaParam] =
        binders.flatMap:
            case Binder.Typed(_, Sort.Type | Sort.Set) => Nil
            case Binder.Typed(names, ty)               => names.map(n => ScalaParam(n, translateType(ty)))
            case Binder.Untyped(name)                  => List(ScalaParam(name, ScalaType.Named("Any")))

    /** Flatten leading Fun nodes into additional param lists. */
    def flattenFun(term: Term): (List[List[ScalaParam]], Term) = term match
        case Fun(binders, body) =>
            val params                 = binders.flatMap(binderToParams)
            val (restLists, innerBody) = flattenFun(body)
            (params :: restLists, innerBody)
        case other              => (Nil, other)

    /** Peel n Function layers off a ScalaType. Used to match flattened Fun params to the return type. */
    def peelFunctionType(ty: ScalaType, n: Int): ScalaType =
        if n <= 0 then ty
        else
            ty match
                case ScalaType.Function(_, rhs) => peelFunctionType(rhs, n - 1)
                case other                      => other

    // ---- Type translation (Term -> ScalaType) ----

    def translateType(term: Term): ScalaType = term match
        case Ident(name)            => ScalaType.Named(name)
        case Arrow(lhs, rhs)        => ScalaType.Function(translateType(lhs), translateType(rhs))
        case Sort.Type | Sort.Set   => ScalaType.Named("Any")
        case Sort.Prop | Sort.SProp => ScalaType.Named("Nothing") // should not appear, but safe fallback
        case app: App               =>
            val (head, args) = collectApp(app)
            head match
                case Ident(name) => ScalaType.Applied(name, args.map(translateType))
                case _           => ScalaType.Named("Any")
        case Forall(_, body)        => translateType(body)
        case Fun(_, body)           => translateType(body)
        case Let(_, _, _, body)     => translateType(body)
        case Match(_, _, _)         => ScalaType.Named("Any")

    // ---- Expression translation (Term -> ScalaExpr) ----

    def translateExpr(term: Term): ScalaTerm = term match
        case Ident(name)                => ScalaTerm.Ref(name)
        case App(fn, arg)               => ScalaTerm.Apply(translateExpr(fn), translateExpr(arg))
        case Fun(binders, body)         =>
            val params = binders.flatMap(binderToParams)
            ScalaTerm.Lambda(params, translateExpr(body))
        case Let(name, ty, value, body) =>
            val valDef               = ScalaValDef(name, ty.map(translateType), translateExpr(value))
            val (moreVals, lastTerm) = flattenLets(body)
            ScalaTerm.Block(valDef :: moreVals, translateExpr(lastTerm))
        case Match(scrutinee, _, cases) =>
            ScalaTerm.MatchExpr(translateExpr(scrutinee), cases.map(translateCase))
        case _: Sort                    => ScalaTerm.Ref("???")
        case Arrow(_, _)                => ScalaTerm.Ref("???")
        case Forall(_, _)               => ScalaTerm.Ref("???")

    /** Flatten nested Let nodes into a flat list of val definitions. */
    def flattenLets(term: Term): (List[ScalaValDef], Term) = term match
        case Let(name, ty, value, body) =>
            val valDef                = ScalaValDef(name, ty.map(translateType), translateExpr(value))
            val (moreVals, innerBody) = flattenLets(body)
            (valDef :: moreVals, innerBody)
        case other                      => (Nil, other)

    def translateCase(branch: MatchBranch): ScalaCaseDef =
        ScalaCaseDef(translatePattern(branch.pattern), translateExpr(branch.body))

    // ---- Pattern translation ----

    def translatePattern(pattern: Pattern): ScalaPattern = pattern match
        case Pattern.PVar(name)       => ScalaPattern.Bind(name)
        case Pattern.PApp(ctor, args) => ScalaPattern.Unapply(ctor, args.map(translatePattern))
        case Pattern.PWild            => ScalaPattern.Wildcard

    // ---- Helpers ----

    /** Convert a Binder to ScalaParams. */
    def binderToParams(binder: Binder): List[ScalaParam] = binder match
        case Binder.Untyped(name)    => List(ScalaParam(name, ScalaType.Named("Any")))
        case Binder.Typed(names, ty) => names.map(n => ScalaParam(n, translateType(ty)))

    /** Collect head and args from a nested App chain: App(App(f, a), b) => (f, [a, b]). */
    def collectApp(term: Term): (Term, List[Term]) =
        def go(t: Term, acc: List[Term]): (Term, List[Term]) = t match
            case App(fn, arg) => go(fn, arg :: acc)
            case other        => (other, acc)
        go(term, Nil)
