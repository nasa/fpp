package fpp.compiler.codegen

import fpp.compiler.analysis._
import fpp.compiler.ast._
import fpp.compiler.syntax._
import fpp.compiler.util._
import scala.language.implicitConversions

/** Write out FPP source */
class FppWriter(a: Analysis = Analysis()) extends AstVisitor with LineUtils {

  type In = Unit

  type Out = List[Line]

  private case class JoinOps(ls: Out) {

    def addSuffix(suffix: String): Out = Line.addSuffix(ls, suffix)

    def join (sep: String) (ls1: Out): Out =
      Line.joinLists (Line.Indent) (ls) (sep) (ls1)

    def joinNoIndent (sep: String) (ls1: Out): Out =
      Line.joinLists (Line.NoIndent) (ls) (sep) (ls1)

    def joinWithBreak[T] (sep: String) (ls1: Out): Out =
      (sep, ls1) match {
        case ("", Nil) => ls
        case _ => Line.addSuffix(ls, " \\") ++ Line.addPrefix(sep, ls1).map(indentIn)
      }

    def joinOpt[T] (opt: Option[T]) (sep: String) (f: T => Out): Out =
      opt match {
        case Some(t) => join (sep) (f(t))
        case None => ls
      }

    def joinOptWithBreak[T] (opt: Option[T]) (sep: String) (f: T => Out): Out =
      opt match {
        case Some(t) => joinWithBreak (sep) (f(t))
        case None => ls
      }

  }

  private implicit def lift(ls: Out): JoinOps = JoinOps(ls)

  def actionList(actions: List[AstNode[Ast.Ident]]) =
    actions match {
      case Nil => lines("")
      case _ => lines("do").join (" ") (
        List.concat(
          lines("{"),
          actions.flatMap(applyToData(identAsLines)).map(indentIn),
          lines("}")
        )
      )
    }

  def componentMember(member: Ast.ComponentMember): Out = {
    val (a1, _, a2) = member.node
    val l = matchComponentMember((), member)
    annotate(a1, l, a2)
  }

  def interfaceMember(member: Ast.InterfaceMember): Out = {
    val (a1, _, a2) = member.node
    val l = matchInterfaceMember((), member)
    annotate(a1, l, a2)
  }

  def transitionExpr(transition: Ast.TransitionExpr): Out = {
    val sep = if transition.actions.isEmpty then "enter " else " enter "
    actionList(transition.actions).
    join(sep)(qualIdent(transition.target.data))
  }

  def moduleMember(member: Ast.ModuleMember): Out = {
    val (a1, _, a2) = member.node
    val l = matchModuleMember((), member)
    annotate(a1, l, a2)
  }

  def stateMachineMember(member: Ast.StateMachineMember): Out = {
    val (a1, _, a2) = member.node
    val l = matchStateMachineMember((), member)
    annotate(a1, l, a2)
  }

  def stateMember(member: Ast.StateMember): Out = {
    val (a1, _, a2) = member.node
    val l = matchStateMember((), member)
    annotate(a1, l, a2)
  }

  def tlmPacketSetMember(member: Ast.TlmPacketSetMember): Out = {
    val (a1, _, a2) = member.node
    val l = matchTlmPacketSetMember((), member)
    annotate(a1, l, a2)
  }

  def topologyMember(member: Ast.TopologyMember): Out = {
    val (a1, _, a2) = member.node
    val l = matchTopologyMember((), member)
    annotate(a1, l, a2)
  }

  def transUnit(tu: Ast.TransUnit): Out = transUnit((), tu)

  def tuMember(tum: Ast.TUMember): Out = moduleMember(tum)

  def tuMemberList(tuml: List[Ast.TUMember]): Out =
    Line.blankSeparated (tuMember) (tuml)

  def transitionOrDo(tod: Ast.TransitionOrDo): Out =
    tod match {
      case Ast.TransitionOrDo.Transition(transition) =>
        transitionExpr(transition.data)
      case Ast.TransitionOrDo.Do(actions) => actionList(actions)
    }

  override def defAliasTypeAnnotatedNode(
      in: In,
      aNode: Ast.Annotated[AstNode[Ast.DefAliasType]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(prefixWithDictionary(s"type ${ident(data.name)} = ", data.isDictionaryDef)).
      join("") (typeNameNode(data.typeName))
  }

  override def defAbsTypeAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefAbsType]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"type ${ident(data.name)}")
  }

  override def defActionAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefAction]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"action ${ident(data.name)}").
    joinOpt (data.typeName) (": ") (typeNameNode)
  }

  override def defArrayAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefArray]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(prefixWithDictionary(s"array ${ident(data.name)} = [", data.isDictionaryDef)).
      join ("") (exprNode(data.size)).
      join ("] ") (typeNameNode(data.eltType)).
      joinOpt (data.default) (" default ") (exprNode).
      joinOpt (data.format) (" format ") (applyToData(string))
  }

  override def defVectorAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefVector]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    val size = exprNode(data.size)
    // Separate the angle brackets from a size expression that starts with <
    // or ends with >, so that they don't lex as << or >>
    val open = if size.headOption.exists(_.string.startsWith("<")) then "< " else "<"
    val close = (data.lengthRepType, size.lastOption) match {
      case (None, Some(l)) if l.string.endsWith(">") => " > "
      case _ => "> "
    }
    lines(prefixWithDictionary(s"vector ${ident(data.name)} = $open", data.isDictionaryDef)).
      join ("") (size).
      joinOpt (data.lengthRepType) (": ") (typeNameNode).
      join (close) (typeNameNode(data.eltType)).
      joinOpt (data.default) (" default ") (exprNode).
      joinOpt (data.format) (" format ") (applyToData(string))
  }

  override def defChoiceAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefChoice]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"choice ${ident(data.name)} {") ++
    (lines(s"if ${data.guard.data}").
    join(" ")(transitionExpr(data.ifTransition.data))).map(indentIn).
    joinWithBreak("")(lines("else")).
    join(" ")(transitionExpr(data.elseTransition.data)) ++
    lines("}")
  }

  override def defComponentAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefComponent]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    val kind = data.kind.toString
    List(line(s"$kind component ${ident(data.name)} {"), Line.blank) ++
    (Line.blankSeparated (componentMember) (data.members)).map(indentIn) ++
    List(Line.blank, line("}"))
  }

  override def defComponentInstanceAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefComponentInstance]]
  ) = {
    def initSpecs(list: List[Ast.Annotated[AstNode[Ast.SpecInit]]]) =
      addBracesIfNonempty(list.flatMap(annotateNode(specInit)))
    val (_, node, _) = aNode
    val data = node.data
    lines(s"instance ${ident(data.name)}").
      join (": ") (qualIdent(data.component.data)).
      join (" base id ") (exprNode(data.baseId)).
      joinOptWithBreak (data.implType) ("type ") (applyToData(string)).
      joinOptWithBreak (data.file) ("at ") (applyToData(string)).
      joinOptWithBreak (data.queueSize) ("queue size ") (exprNode).
      joinOptWithBreak (data.stackSize) ("stack size ") (exprNode).
      joinOptWithBreak (data.priority) ("priority ") (exprNode).
      joinOptWithBreak (data.cpu) ("cpu ") (exprNode).
      joinWithBreak ("") (initSpecs(data.initSpecs))
  }

  override def defInterfaceAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefInterface]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    List(line(s"interface ${ident(data.name)} {"), Line.blank) ++
    (Line.blankSeparated (interfaceMember) (data.members)).map(indentIn) ++
    List(Line.blank, line("}"))
  }

  override def defConstantAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefConstant]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(prefixWithDictionary(s"constant ${ident(data.name)}", data.isDictionaryDef)).
      join (" = ") (exprNode(data.value))
  }

  override def defEnumAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefEnum]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(prefixWithDictionary(s"enum ${ident(data.name)}", data.isDictionaryDef)).
      joinOpt (data.typeName) (": ") (typeNameNode).
      joinNoIndent (" ") (
        addBraces(data.constants.flatMap(annotateNode(defEnumConstant)))
      ).
      joinOpt (data.default) (" default ") (exprNode)
  }

  override def defGuardAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefGuard]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"guard ${ident(data.name)}").
    joinOpt (data.typeName) (": ") (typeNameNode)
  }

  override def defModuleAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefModule]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    List(line(s"module ${ident(data.name)} {"), Line.blank) ++
    (Line.blankSeparated (moduleMember) (data.members)).map(indentIn) ++
    List(Line.blank, line("}"))
  }

  override def defModuleTemplateAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefModuleTemplate]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines (s"module template ${ident(data.name)}").
      join ("") (paramList (templateParam) (data.params)).
      addSuffix(" {") ++
    (Line.blank :: (Line.blankSeparated (moduleMember) (data.members)).map(indentIn)) ++
    List(Line.blank, line("}"))
  }

  override def specTemplateExpandAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecTemplateExpand]]
  ): Out = {
    val (_, node, _) = aNode
    val data = node.data
    val header =
      lines("expand").
        join(" ") (qualIdent(data.template.data)).
        join ("") (templateArgList(data.args))
    data.members match {
      case None => header
      case Some(members) =>
        header.addSuffix(" {") ++
        (Line.blank :: Line.blankSeparated (moduleMember) (members)).map(indentIn) ++
        List(Line.blank, line("}"))
    }
  }

  override def defPortAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefPort]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"port ${ident(data.name)}").
      join ("") (formalParamList(data.params)).
      joinOpt (data.returnType) (" -> ") (typeNameNode)
  }

  override def defSignalAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefSignal]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"signal ${ident(data.name)}").
    joinOpt (data.typeName) (": ") (typeNameNode)
  }

  override def defStateAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefState]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    val name = ident(data.name)
    data.members match {
      case Nil => lines(s"state $name")
      case _ =>
        List(line(s"state $name {"), Line.blank) ++
        (Line.blankSeparated (stateMember) (data.members)).map(indentIn) ++
        List(Line.blank, line("}"))
    }
  }

  override def defStateMachineAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefStateMachine]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    data.members match {
        case Some(members) =>
            // Filter out state enum members added during syntax expansion
            val members1 = members.filter {
              _.node._2 match {
                case Ast.StateMachineMember.DefEnum(node) =>
                  !a.stateEnumIdSet.contains(node.id)
                case _ => true
              }
            }
            // Write out the members
            List(line(s"state machine ${ident(data.name)} {"), Line.blank) ++
            (Line.blankSeparated(stateMachineMember)(members1)).map(indentIn) ++
            List(Line.blank, line("}"))
        case _ =>
            List(line(s"state machine ${ident(data.name)}"))
    }
  }

  override def defStructAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefStruct]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(prefixWithDictionary(s"struct ${ident(data.name)}", data.isDictionaryDef)).
    joinNoIndent (" ") (
      addBraces(data.members.flatMap(annotateNode(structTypeMember)))
    ).
    joinOpt (data.default) (" default ") (exprNode)
  }

  override def defSystemAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefSystem]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"system ${ident(data.name)}:").join(" ")(qualIdent(data.topology.data))
  }

  override def defTopologyAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.DefTopology]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    val topology = if data.isDeployment
    then "deployment topology" else "topology"
    val implementsClause = if data.implements.nonEmpty
    then Some(data.implements.map(_.data)) else None
    lines(s"$topology ${ident(data.name)} ${if (implementsClause.isDefined) "implements" else "{"}").
      joinOptWithBreak (implementsClause) ("") (q => q.flatMap(qualIdent)) ++
      (if (implementsClause.isDefined) List(line("{"), Line.blank) else List(Line.blank)) ++
      Line.blankSeparated (topologyMember) (data.members).map(indentIn) ++
      List(Line.blank, line("}"))
  }

  override def default(in: In) =
    throw new InternalError("FppWriter: Visitor not implemented")

  override def exprArrayNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprArray
  ) =
    (line("[") :: e.elts.flatMap(exprNode).map(indentIn)) :+ line("]")

  override def exprArraySubscriptNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprArraySubscript
  ) =
    exprNode(e.e1).join ("") (Line.addPrefixAndSuffix("[", exprNode(e.e2), "]"))

  override def exprBinopNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprBinop
  ) = exprNode(e.e1).join (binop(e.op)) (exprNode(e.e2))

  override def exprDotNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprDot
  ) = exprNode(e.e).join (".") (identAsLines(e.id.data))

  override def exprIdentNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprIdent
  ) = {
    val id = ident(e.value)
    lines(if e.isAbsolute then s".$id" else id)
  }

  override def exprLiteralBoolNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprLiteralBool
  ) = lines(e.value.toString)

  override def exprLiteralFloatNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprLiteralFloat
  ) = lines(e.value)

  override def exprLiteralIntNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprLiteralInt
  ) = lines(e.value)

  override def exprLiteralStringNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprLiteralString
  ) = string(e.value)

  override def exprParenNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprParen
  ) = Line.addPrefixAndSuffix("(", exprNode(e.e), ")")

  override def exprSizeOfNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprSizeOf
  ) =
    Line.addPrefixAndSuffix("sizeof(", typeNameNode(e.typeName), ")")

  override def exprStructNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprStruct
  ) = addBraces(e.members.flatMap(applyToData(structMember)))

  override def exprUnopNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprUnop
  ) = lines(unop(e.op)).join ("") (exprNode(e.e))

  override def exprVectorNode(
    in: In,
    node: AstNode[Ast.Expr],
    e: Ast.ExprVector
  ) =
    (line("<") :: e.elts.flatMap(exprNode).map(indentIn)) :+ line(">")

  override def specCommandAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecCommand]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    val kind = data.kind.toString
    lines(s"$kind command ${ident(data.name)}").
      join ("") (formalParamList(data.params)).
      joinOptWithBreak (data.opcode) ("opcode ") (exprNode).
      joinOptWithBreak (data.priority) ("priority ") (exprNode).
      joinOptWithBreak (data.queueFull) ("") (applyToData(queueFull))
  }

  override def specInstanceAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecInstance]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines("instance ").
    join ("") (qualIdent(data.instance.data))
  }

  override def specConnectionGraphAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecConnectionGraph]]
  ) = {
    val (_, node, _) = aNode
    def direct(scg: Ast.SpecConnectionGraph.Direct) =
      lines(s"connections ${ident(scg.name)}").
      joinNoIndent (" ") (
        addBraces(scg.connections.flatMap(connection))
      )
    def pattern(scg: Ast.SpecConnectionGraph.Pattern) = {
      Line.addPrefix(
        s"${scg.kind.toString} connections instance ",
        qualIdent(scg.source.data).
        joinNoIndent (" ") (
          addBracesIfNonempty(scg.targets.flatMap(applyToData(qualIdent)))
        )
      )
    }
    node.data match {
      case scg : Ast.SpecConnectionGraph.Direct => direct(scg)
      case scg : Ast.SpecConnectionGraph.Pattern => pattern(scg)
    }
  }

  override def specContainerAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecContainer]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"product container ${ident(data.name)}").
      joinOpt (data.id) (" id ") (exprNode).
      joinOpt (data.defaultPriority) (" default priority ") (exprNode)
  }

  override def specEventAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecEvent]]
  ) = {
    def eventThrottle(throttle: AstNode[Ast.EventThrottle]) = {
      Line.addPrefix("throttle ", exprNode(throttle.data.count)).
      joinOpt (throttle.data.every) (" every ") (exprNode)
    }

    val (_, node, _) = aNode
    val data = node.data
    val severity = data.severity.toString
    lines(s"event ${ident(data.name)}").
      join ("") (formalParamList(data.params)).
      joinWithBreak ("severity ") (lines(severity)).
      joinOptWithBreak (data.id) ("id ") (exprNode).
      joinWithBreak ("format ") (string(data.format.data)).
      joinOptWithBreak (data.throttle) ("") (eventThrottle)
  }

  override def specIncludeAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecInclude]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines("include").join (" ") (string(data.file.data))
  }

  override def specInitialTransitionAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecInitialTransition]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines("initial ").
    join("")(transitionExpr(data.transition.data))
  }

  override def specInternalPortAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecInternalPort]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"internal port ${ident(data.name)}").
      join ("") (formalParamList(data.params)).
      joinOptWithBreak (data.priority) ("priority ") (exprNode).
      joinOptWithBreak (data.queueFull) ("") (queueFull)
  }

  override def specLocAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecLoc]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    val kind = data.kind.toString
    lines(s"locate ${prefixWithDictionary(kind, data.isDictionaryDef)}").
      join (" ") (qualIdent(data.symbol.data)).
      join (" at ") (string(data.file.data))
  }

  override def specParamAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecParam]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    val external = (if data.isExternal then "external " else "")
    lines(s"${external}param ${ident(data.name)}").
      join (": ") (typeNameNode(data.typeName)).
      joinOpt (data.default) (" default ") (exprNode).
      joinOpt (data.id) (" id ") (exprNode).
      joinOptWithBreak (data.setOpcode) ("set opcode ") (exprNode).
      joinOptWithBreak (data.saveOpcode) ("save opcode ") (exprNode)
  }

  override def specPortInstanceAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecPortInstance]]
  ) = {
    val (_, node, _) = aNode
    def general(i: Ast.SpecPortInstance.General) = {
      val kind = i.kind.toString
      def port(portOpt: Option[AstNode[Ast.QualIdent]]) =
        portOpt match {
          case Some(qidNode) => qualIdent(qidNode.data)
          case None => lines("serial")
        }
      lines(s"$kind port ${ident(i.name)}:").
        joinOpt (i.size) (" ") (bracketExprNode).
        join (" ") (port(i.port)).
        joinOptWithBreak (i.priority) ("priority ") (exprNode).
        joinOptWithBreak (i.queueFull) ("") (applyToData(queueFull))
    }
    def special(i: Ast.SpecPortInstance.Special) = {
      val kind = i.kind.toString
      val inputKind = i.inputKind match {
        case Some(kind) => s"$kind "
        case None => ""
      }
      lines(s"${inputKind}$kind port ${ident(i.name)}").
        joinOptWithBreak (i.priority) ("priority ") (exprNode).
        joinOptWithBreak (i.queueFull) ("") (applyToData(queueFull))
    }
    node.data match {
      case i : Ast.SpecPortInstance.General => general(i)
      case i : Ast.SpecPortInstance.Special => special(i)
    }
  }

  override def specPortMatchingAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecPortMatching]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    val port1 = data.port1.data
    val port2 = data.port2.data
    lines(s"match $port1 with $port2")
  }

  override def specRecordAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecRecord]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    def recordType(
      typeName: AstNode[Ast.TypeName],
      isArray: Boolean
    ) = {
      val tn = typeNameNode(typeName)
      if isArray then Line.addSuffix(tn, " array") else tn
    }
    lines(s"product record ${ident(data.name)}").
      join (": ") (recordType(data.recordType, data.isArray)).
      joinOpt (data.id) (" id ") (exprNode)
  }

  override def specStateEntryAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecStateEntry]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines("entry ").
    join("")(actionList(data.actions))
  }

  override def specStateExitAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecStateExit]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines("exit ").
    join("")(actionList(data.actions))
  }

  override def specStateMachineInstanceAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecStateMachineInstance]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"state machine instance ${ident(data.name)}").
      join(": ") (qualIdent(data.stateMachine.data)).
      joinOptWithBreak (data.priority) ("priority ") (exprNode).
      joinOptWithBreak (data.queueFull) ("") (queueFull)
  }

  override def specStateTransitionAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecStateTransition]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"on ${ident(data.signal.data)}").
    joinOpt(data.guard)(" if ")(applyToData(identAsLines)).
    join(" ")(transitionOrDo(data.transitionOrDo))
  }

  override def specTlmChannelAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecTlmChannel]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    def update(u: Ast.SpecTlmChannel.Update) = lines(u.toString)
    def limit(l: Ast.SpecTlmChannel.Limit) = {
      val (k, en) = l
      lines(k.data.toString).join (" ") (exprNode(en))
    }
    def optList[T](l: T) = l match {
      case Nil => None
      case _ => Some(l)
    }
    def limitSeq (ls: List[Ast.SpecTlmChannel.Limit]) =
      addBraces(ls.flatMap(limit))
    lines(s"telemetry ${ident(data.name)}").
      join (": ") (typeNameNode(data.typeName)).
      joinOpt (data.id) (" id ") (exprNode).
      joinOpt (data.update) (" update ") (update).
      joinOptWithBreak (data.format) ("format ") (applyToData(string)).
      joinOptWithBreak (optList(data.low)) ("low ") (limitSeq).
      joinOptWithBreak (optList(data.high)) ("high ") (limitSeq)
  }

  override def specTlmPacketAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecTlmPacket]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"packet ${ident(data.name)}").
      joinOpt (data.id) (" id ") (exprNode).
      join (" group ") (exprNode(data.group)).
      joinNoIndent (" ") (
        addBraces(data.members.flatMap(tlmPacketMember))
      )
  }

  override def specTlmPacketSetAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecTlmPacketSet]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"telemetry packets ${ident(data.name)}").
      joinNoIndent (" ") (
        addBraces(
          Line.blank ::
          (Line.blankSeparated (tlmPacketSetMember) (data.members) :+ Line.blank)
        )
      ).
      joinNoIndent (" omit ") (
        addBracesIfNonempty(data.omitted.flatMap(applyToData(tlmChannelId)))
      )
  }

  override def specTopPortAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecTopPort]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    lines(s"port ${ident(data.name)} = ").
      join("") (portInstanceId(data.underlyingPort.data))
  }

  override def specInterfaceImportAnnotatedNode(
    in: In,
    aNode: Ast.Annotated[AstNode[Ast.SpecImport]]
  ) = {
    val (_, node, _) = aNode
    val data = node.data
    Line.addPrefix("import ", qualIdent(data.sym.data))
  }

  override def transUnit(
    in: In,
    tu: Ast.TransUnit
  ) = tuMemberList(tu.members)

  override def typeNameBoolNode(
    in: In,
    node: AstNode[Ast.TypeName]
  ) = lines("bool")

  override def typeNameFloatNode(
    in: In,
    node: AstNode[Ast.TypeName],
    tn: Ast.TypeNameFloat
  ) = lines(tn.name.toString)

  override def typeNameIntNode(
    in: In,
    node: AstNode[Ast.TypeName],
    tn: Ast.TypeNameInt
  ) = lines(tn.name.toString)

  override def typeNameQualIdentNode(
    in: In,
    node: AstNode[Ast.TypeName],
    tn: Ast.TypeNameQualIdent
  ) = qualIdent(tn.name.data)

  override def typeNameStringNode(
    in: In,
    node: AstNode[Ast.TypeName],
    tn: Ast.TypeNameString
  ) = lines("string").joinOpt (tn.size) (" size ") (exprNode)

  private def addBraces(ls: Out): Out =
    line("{") :: (ls.map(indentIn) :+ line("}"))

  private def addBracesIfNonempty(ls: Out): Out =
    ls match {
      case Nil => Nil
      case _ => addBraces(ls)
    }

  private def annotate(
    pre: List[String],
    lines: Out,
    post: List[String]
  ) = {
    val pre1 = pre.map((s: String) => line("@ " ++ s))
    val post1 = post.map((s: String) => line("@< " ++ s))
    (pre1 ++ lines).join (" ") (post1)
  }

  private def annotateNode[T](f: T => Out):
  Ast.Annotated[AstNode[T]] => Out =
    (aNode: Ast.Annotated[AstNode[T]]) => {
      val (a1, node, a2) = aNode
      annotate(a1, f(node.data), a2)
    }

  private def applyToData[A,B](f: A => B): AstNode[A] => B =
    (a: AstNode[A]) => f(a.data)

  private def binop(op: Ast.Binop) = s" ${op.toString} "

  private def bracketExprNode(en: AstNode[Ast.Expr]) =
    Line.addPrefixAndSuffix("[", exprNode(en), "]")

  private def connection(c: Ast.SpecConnectionGraph.Connection) =
    lines(if c.isUnmatched then "unmatched " else "").
      join ("") (portInstanceId(c.fromPort.data)).
      joinOpt (c.fromIndex) ("") (bracketExprNode).
      join (" -> ") (portInstanceId(c.toPort.data)).
      joinOpt (c.toIndex) ("") (bracketExprNode)

  private def defEnumConstant(dec: Ast.DefEnumConstant) =
    lines(ident(dec.name)).joinOpt (dec.value) (" = ") (exprNode)

  private def exprNode(node: AstNode[Ast.Expr]): Out =
    matchExprNode((), node)

  private def formalParam(fp: Ast.FormalParam) = {
    val prefix = fp.kind match {
      case Ast.FormalParam.Ref => "ref "
      case Ast.FormalParam.Value => ""
    }
    val name = prefix ++ ident(fp.name)
    lines(name).join (": ") (typeNameNode(fp.typeName))
  }

  private val formalParamList = paramList (formalParam)

  private def paramList[T] (f: T => List[Line]) (params: List[Ast.Annotated[AstNode[T]]]) =
    params match {
      case Nil => Nil
      case _ =>
        lines("(") ++
        params.flatMap(annotateNode(f)).map(indentIn) ++
        lines(")")
    }

  private def templateArg(arg: Ast.TemplateArg) =
    arg match {
      case Ast.TemplateArg.Constant(e) =>
        lines("constant").join(" ") (exprNode(e))
      case Ast.TemplateArg.Type(name) =>
        lines("type").join(" ") (typeNameNode(name))
      case Ast.TemplateArg.Interface(i) =>
        lines("instance").join(" ") (qualIdent(i.data))
    }

  private def argList[T] (f: T => List[Line]) (args: List[AstNode[T]]) =
    args match {
      case Nil => Nil
      case _ =>
        lines("(") ++
        args.flatMap({ case node => f(node.data) }).map(indentIn) ++
        lines(")")
    }

  private val templateArgList = argList (templateArg)

  private def ident(id: Ast.Ident) =
    if (Lexer.reservedWordSet.contains(id)) "$" ++ id else id

  private def identAsLines = lines compose ident

  private def portInstanceId(pii: Ast.PortInstanceIdentifier) =
    qualIdent(pii.interfaceInstance.data).
    addSuffix(s".${ident(pii.portName.data)}")

  private def prefixWithDictionary(s: String, isDictionaryDef: Boolean) =
    if isDictionaryDef then
      s"dictionary $s"
    else
      s

  private def qualIdent(qid: Ast.QualIdent): Out =
    lines(qualIdentString(qid))

  private def qualIdentString(qid: Ast.QualIdent): String = {
    val s = relativeQualIdentString(qid)
    if qid.isAbsolute then s".$s" else s
  }

  private def relativeQualIdentString(qid: Ast.QualIdent): String =
    qid match {
      case Ast.QualIdent.Unqualified(name, _) => ident(name)
      case Ast.QualIdent.Qualified(qualifier, name) =>
        relativeQualIdentString(qualifier.data) ++ "." ++ ident(name.data)
    }

  private def queueFull(qf: Ast.QueueFull) = lines(qf.toString)

  private def specInit(si: Ast.SpecInit) =
    Line.addPrefix("phase ", exprNode(si.phase)).
    join (" ") (string(si.code))

  private def string(s: String) =
    s.replaceAll("\\\\", "\\\\\\\\").replaceAll("\"", "\\\\\"").
      split("\n").toList match {
        case Nil => lines("\"\"")
        case s :: Nil => lines("\"" ++ s ++ "\"")
        case ss => lines("\"\"\"") ++ ss.map(line) ++ lines("\"\"\"")
      }

  private def structMember(member: Ast.StructMember) =
    lines(ident(member.name)).join (" = ") (exprNode(member.value))

  private def structTypeMember(member: Ast.StructTypeMember) =
    lines(s"${ident(member.name)}:").
      joinOpt (member.size) (" ") (bracketExprNode).
      join (" ") (typeNameNode(member.typeName)).
      joinOpt (member.format) (" format ") (applyToData(string))

  private def templateParam(tp: Ast.TemplateParam) = {
    tp match {
      case Ast.TemplateParam.Constant(name, typeName) =>
        lines(s"constant ${ident(name)}: ").
          join("") (typeNameNode(typeName))
      case Ast.TemplateParam.Type(name) =>
        lines(s"type ${ident(name)}")
      case Ast.TemplateParam.Interface(name, interface) =>
        lines(s"instance ${ident(name)}: ").
          join("") (qualIdent(interface.data))
    }
  }

  private def tlmChannelId(tci: Ast.TlmChannelIdentifier) =
    qualIdent(tci.componentInstance.data).
    addSuffix(s".${ident(tci.channelName.data)}")

  private def tlmPacketMember(member: Ast.TlmPacketMember) =
    member match {
      case Ast.TlmPacketMember.SpecInclude(node) =>
        specIncludeAnnotatedNode((), (Nil, node, Nil))
      case Ast.TlmPacketMember.TlmChannelIdentifier(node) =>
        tlmChannelId(node.data)
    }

  private def typeNameNode(node: AstNode[Ast.TypeName]) = matchTypeNameNode((), node)

  private def unop(op: Ast.Unop) = op.toString

}
