package fpp.compiler.ast

import fpp.compiler.util._

/** Transform an AST */
trait AstTransformer {

  type In

  type Out

  type Result[T] = Result.Result[(Out, T)]

  type ResultNode[T] = Result[AstNode[T]]

  type ResultAnnotatedNode[T] = Result[Ast.Annotated[AstNode[T]]]

  def default(in: In): Out

  def defaultNode[T](
      in: In,
      node: AstNode[T]
  ): ResultNode[T] =
    Right(default(in), node)

  def defaultAnnotatedNode[T](
    in: In,
    aNode: Ast.Annotated[AstNode[T]]
  ): ResultAnnotatedNode[T] =
    Right(default(in), aNode)

  def defAbsTypeAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefAbsType]]
  ): ResultAnnotatedNode[Ast.DefAbsType] =
    defaultAnnotatedNode(in, node)

  def defAliasTypeAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefAliasType]]
  ): ResultAnnotatedNode[Ast.DefAliasType] =
    defaultAnnotatedNode(in, node)

  def defArrayAnnotatedNode(in: In, node: Ast.Annotated[AstNode[Ast.DefArray]]): ResultAnnotatedNode[Ast.DefArray] =
    defaultAnnotatedNode(in, node)

  def defComponentAnnotatedNode(in: In, node: Ast.Annotated[AstNode[Ast.DefComponent]]): ResultAnnotatedNode[Ast.DefComponent] =
    defaultAnnotatedNode(in, node)

  def defComponentInstanceAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefComponentInstance]]
  ): ResultAnnotatedNode[Ast.DefComponentInstance] =
    defaultAnnotatedNode(in, node)

  def defConstantAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefConstant]]
  ): ResultAnnotatedNode[Ast.DefConstant] =
    defaultAnnotatedNode(in, node)

  def defEnumAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefEnum]]
  ): ResultAnnotatedNode[Ast.DefEnum] =
    defaultAnnotatedNode(in, node)

  def defInterfaceAnnotatedNode(in: In, node: Ast.Annotated[AstNode[Ast.DefInterface]]): ResultAnnotatedNode[Ast.DefInterface] =
    defaultAnnotatedNode(in, node)

  def defModuleAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefModule]]
  ): ResultAnnotatedNode[Ast.DefModule] =
    defaultAnnotatedNode(in, node)

  def defModuleTemplateAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefModuleTemplate]]
  ): ResultAnnotatedNode[Ast.DefModuleTemplate] =
    defaultAnnotatedNode(in, node)

  def defPortAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefPort]]
  ): ResultAnnotatedNode[Ast.DefPort] =
    defaultAnnotatedNode(in, node)

  def defStateMachineAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefStateMachine]]
  ): ResultAnnotatedNode[Ast.DefStateMachine] =
    node._2.data.members match {
      case Some(members) => defStateMachineAnnotatedNodeInternal(in, node, members)
      case None => defStateMachineAnnotatedNodeExternal(in, node)
    }

  def defStateMachineAnnotatedNodeExternal(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefStateMachine]]
  ): ResultAnnotatedNode[Ast.DefStateMachine] =
    defaultAnnotatedNode(in, node)

  def defStateMachineAnnotatedNodeInternal(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefStateMachine]],
    members: List[Ast.StateMachineMember]
  ): ResultAnnotatedNode[Ast.DefStateMachine] =
      defaultAnnotatedNode(in, node)

  def defActionAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefAction]]
  ): ResultAnnotatedNode[Ast.DefAction] =
    defaultAnnotatedNode(in, node)

  def defChoiceAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefChoice]]
  ): ResultAnnotatedNode[Ast.DefChoice] =
    defaultAnnotatedNode(in, node)

  def defGuardAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefGuard]]
  ): ResultAnnotatedNode[Ast.DefGuard] =
    defaultAnnotatedNode(in, node)

  def defSignalAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefSignal]]
  ): ResultAnnotatedNode[Ast.DefSignal] =
    defaultAnnotatedNode(in, node)

  def defStateAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefState]]
  ): ResultAnnotatedNode[Ast.DefState] =
    defaultAnnotatedNode(in, node)

  def specInitialTransitionAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecInitialTransition]]
  ): ResultAnnotatedNode[Ast.SpecInitialTransition] =
    defaultAnnotatedNode(in, node)

  def specStateEntryAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecStateEntry]]
  ): ResultAnnotatedNode[Ast.SpecStateEntry] =
    defaultAnnotatedNode(in, node)

  def specStateExitAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecStateExit]]
  ): ResultAnnotatedNode[Ast.SpecStateExit] =
    defaultAnnotatedNode(in, node)

  def specStateMachineInstanceAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecStateMachineInstance]]
  ): ResultAnnotatedNode[Ast.SpecStateMachineInstance] =
    defaultAnnotatedNode(in, node)

  def specStateTransitionAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecStateTransition]]
  ): ResultAnnotatedNode[Ast.SpecStateTransition] =
    defaultAnnotatedNode(in, node)

  def defStructAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefStruct]]
  ): ResultAnnotatedNode[Ast.DefStruct] =
    defaultAnnotatedNode(in, node)

  def defSystemAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefSystem]]
  ): ResultAnnotatedNode[Ast.DefSystem] =
    defaultAnnotatedNode(in, node)

  def defTopologyAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefTopology]]
  ): ResultAnnotatedNode[Ast.DefTopology] =
    defaultAnnotatedNode(in, node)

  def defVectorAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.DefVector]]
  ): ResultAnnotatedNode[Ast.DefVector] =
    defaultAnnotatedNode(in, node)

  def exprArrayNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprArray): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprArraySubscriptNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprArraySubscript): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprBinopNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprBinop): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprDotNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprDot): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprIdentNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprIdent): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprLiteralBoolNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprLiteralBool): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprLiteralFloatNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprLiteralFloat): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprLiteralIntNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprLiteralInt): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprLiteralStringNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprLiteralString): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprParenNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprParen): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprSizeOfNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprSizeOf): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprStructNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprStruct): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprUnopNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprUnop): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def exprVectorNode(in: In, node: AstNode[Ast.Expr], e: Ast.ExprVector): ResultNode[Ast.Expr] =
    defaultNode(in, node)

  def specCommandAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecCommand]]
  ): ResultAnnotatedNode[Ast.SpecCommand] =
    defaultAnnotatedNode(in, node)

  def specInstanceAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecInstance]]
  ): ResultAnnotatedNode[Ast.SpecInstance] =
    defaultAnnotatedNode(in, node)

  def specConnectionGraphAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecConnectionGraph]]
  ): ResultAnnotatedNode[Ast.SpecConnectionGraph] =
    defaultAnnotatedNode(in, node)

  def specContainerAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecContainer]]
  ): ResultAnnotatedNode[Ast.SpecContainer] =
    defaultAnnotatedNode(in, node)

  def specEventAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecEvent]]
  ): ResultAnnotatedNode[Ast.SpecEvent] =
    defaultAnnotatedNode(in, node)

  def specIncludeAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecInclude]]
  ): ResultAnnotatedNode[Ast.SpecInclude] =
    defaultAnnotatedNode(in, node)

  def specInitAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecInit]]
  ): ResultAnnotatedNode[Ast.SpecInit] =
    defaultAnnotatedNode(in, node)

  def specInterfaceImportAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecImport]]
  ): ResultAnnotatedNode[Ast.SpecImport] =
    defaultAnnotatedNode(in, node)

  def specInternalPortAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecInternalPort]]
  ): ResultAnnotatedNode[Ast.SpecInternalPort] =
    defaultAnnotatedNode(in, node)

  def specLocAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecLoc]]
  ): ResultAnnotatedNode[Ast.SpecLoc] =
    defaultAnnotatedNode(in, node)

  def specTemplateExpandAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecTemplateExpand]]
  ): ResultAnnotatedNode[Ast.SpecTemplateExpand] =
    node._2.data.members match {
      case Some(members) => specTemplateExpandAnnotatedNodeExpanded(in, node, members)
      case None => specTemplateExpandAnnotatedNodeUnexpanded(in, node)
    }

  def specTemplateExpandAnnotatedNodeUnexpanded(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecTemplateExpand]]
  ): ResultAnnotatedNode[Ast.SpecTemplateExpand] =
    defaultAnnotatedNode(in, node)

  def specTemplateExpandAnnotatedNodeExpanded(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecTemplateExpand]],
    members: List[Ast.ModuleMember]
  ): ResultAnnotatedNode[Ast.SpecTemplateExpand] =
    defaultAnnotatedNode(in, node)

  def specParamAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecParam]]
  ): ResultAnnotatedNode[Ast.SpecParam] =
    defaultAnnotatedNode(in, node)

  def specPortInstanceAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecPortInstance]]
  ): ResultAnnotatedNode[Ast.SpecPortInstance] =
    defaultAnnotatedNode(in, node)

  def specPortMatchingAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecPortMatching]]
  ): ResultAnnotatedNode[Ast.SpecPortMatching] =
    defaultAnnotatedNode(in, node)

  def specRecordAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecRecord]]
  ): ResultAnnotatedNode[Ast.SpecRecord] =
    defaultAnnotatedNode(in, node)

  def specTlmChannelAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecTlmChannel]]
  ): ResultAnnotatedNode[Ast.SpecTlmChannel] =
    defaultAnnotatedNode(in, node)

  def specTlmPacketAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecTlmPacket]]
  ): ResultAnnotatedNode[Ast.SpecTlmPacket] =
    defaultAnnotatedNode(in, node)

  def specTopPortAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecTopPort]]
  ): ResultAnnotatedNode[Ast.SpecTopPort] =
    defaultAnnotatedNode(in, node)

  def specTlmPacketSetAnnotatedNode(
    in: In,
    node: Ast.Annotated[AstNode[Ast.SpecTlmPacketSet]]
  ): ResultAnnotatedNode[Ast.SpecTlmPacketSet] =
    defaultAnnotatedNode(in, node)

  def typeNameBoolNode(in: In, node: AstNode[Ast.TypeName]): ResultNode[Ast.TypeName] =
    defaultNode(in, node)

  def typeNameFloatNode(in: In, node: AstNode[Ast.TypeName], tn: Ast.TypeNameFloat): ResultNode[Ast.TypeName] =
    defaultNode(in, node)

  def typeNameIntNode(in: In, node: AstNode[Ast.TypeName], tn: Ast.TypeNameInt): ResultNode[Ast.TypeName] =
    defaultNode(in, node)

  def typeNameQualIdentNode(in: In, node: AstNode[Ast.TypeName], tn: Ast.TypeNameQualIdent): ResultNode[Ast.TypeName] =
    defaultNode(in, node)

  def typeNameStringNode(in: In, node: AstNode[Ast.TypeName], tn: Ast.TypeNameString): ResultNode[Ast.TypeName] =
    defaultNode(in, node)

  def transUnit(in: In, tu: Ast.TransUnit): Result[Ast.TransUnit] =
    Right(default(in), tu)

  final def matchComponentMember(in: In, member: Ast.ComponentMember): Result[List[Ast.ComponentMember]] = {
    def transform[T](
      result: ResultAnnotatedNode[T],
      f: AstNode[T] => Ast.ComponentMember.Node
    ) = {
      for { pair <- result } yield {
        val (out, (pre, node, post)) = pair
        (out, List(Ast.ComponentMember(pre, f(node), post)))
      }
    }
    val (pre, node, post) =  member.node
    node match {
      case Ast.ComponentMember.DefAbsType(node1) =>
        transform(defAbsTypeAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.DefAbsType(_))
      case Ast.ComponentMember.DefAliasType(node1) =>
        transform(defAliasTypeAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.DefAliasType(_))
      case Ast.ComponentMember.DefArray(node1) =>
        transform(defArrayAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.DefArray(_))
      case Ast.ComponentMember.DefConstant(node1) =>
        transform(defConstantAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.DefConstant(_))
      case Ast.ComponentMember.DefEnum(node1) =>
        transform(defEnumAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.DefEnum(_))
      case Ast.ComponentMember.DefStateMachine(node1) =>
        transform(defStateMachineAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.DefStateMachine(_))
      case Ast.ComponentMember.DefStruct(node1) =>
        transform(defStructAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.DefStruct(_))
      case Ast.ComponentMember.DefVector(node1) =>
        transform(defVectorAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.DefVector(_))
      case Ast.ComponentMember.SpecCommand(node1) =>
        transform(specCommandAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecCommand(_))
      case Ast.ComponentMember.SpecContainer(node1) =>
        transform(specContainerAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecContainer(_))
      case Ast.ComponentMember.SpecEvent(node1) =>
        transform(specEventAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecEvent(_))
      case Ast.ComponentMember.SpecInclude(node1) =>
        transform(specIncludeAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecInclude(_))
      case Ast.ComponentMember.SpecInternalPort(node1) =>
        transform(specInternalPortAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecInternalPort(_))
      case Ast.ComponentMember.SpecParam(node1) =>
        transform(specParamAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecParam(_))
      case Ast.ComponentMember.SpecPortInstance(node1) =>
        transform(specPortInstanceAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecPortInstance(_))
      case Ast.ComponentMember.SpecPortMatching(node1) =>
        transform(specPortMatchingAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecPortMatching(_))
      case Ast.ComponentMember.SpecRecord(node1) =>
        transform(specRecordAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecRecord(_))
      case Ast.ComponentMember.SpecStateMachineInstance(node1) =>
        transform(specStateMachineInstanceAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecStateMachineInstance(_))
      case Ast.ComponentMember.SpecTlmChannel(node1) =>
        transform(specTlmChannelAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecTlmChannel(_))
      case Ast.ComponentMember.SpecImportInterface(node1) =>
        transform(specInterfaceImportAnnotatedNode(in, (pre, node1, post)), Ast.ComponentMember.SpecImportInterface(_))
    }
  }

  final def matchInterfaceMember(in: In, member: Ast.InterfaceMember): Result[Ast.InterfaceMember] = {
    def transform[T](
      result: ResultAnnotatedNode[T],
      f: AstNode[T] => Ast.InterfaceMember.Node
    ) = {
      for { pair <- result } yield {
        val (out, (pre, node, post)) = pair
        (out, Ast.InterfaceMember(pre, f(node), post))
      }
    }
    val (pre, node, post) =  member.node
    node match {
      case Ast.InterfaceMember.SpecPortInstance(node1) =>
        transform(specPortInstanceAnnotatedNode(in, (pre, node1, post)), Ast.InterfaceMember.SpecPortInstance(_))
      case Ast.InterfaceMember.SpecImportInterface(node1) =>
        transform(specInterfaceImportAnnotatedNode(in, (pre, node1, post)), Ast.InterfaceMember.SpecImportInterface(_))
    }
  }

  final def matchExprNode(in: In, node: AstNode[Ast.Expr]): ResultNode[Ast.Expr] =
    node.data match {
      case e : Ast.ExprArray => exprArrayNode(in, node, e)
      case e : Ast.ExprArraySubscript => exprArraySubscriptNode(in, node, e)
      case e : Ast.ExprBinop => exprBinopNode(in, node, e)
      case e : Ast.ExprDot => exprDotNode(in, node, e)
      case e : Ast.ExprIdent => exprIdentNode(in, node, e)
      case e : Ast.ExprLiteralBool => exprLiteralBoolNode(in, node, e)
      case e : Ast.ExprLiteralFloat => exprLiteralFloatNode(in, node, e)
      case e : Ast.ExprLiteralInt => exprLiteralIntNode(in, node, e)
      case e : Ast.ExprLiteralString => exprLiteralStringNode(in, node, e)
      case e : Ast.ExprParen => exprParenNode(in, node, e)
      case e : Ast.ExprSizeOf => exprSizeOfNode(in, node, e)
      case e : Ast.ExprStruct => exprStructNode(in, node, e)
      case e : Ast.ExprUnop => exprUnopNode(in, node, e)
      case e : Ast.ExprVector => exprVectorNode(in, node, e)
    }

  final def matchStateMember(in: In, member: Ast.StateMember): Result[List[Ast.StateMember]] = {
    def transform[T](
      result: ResultAnnotatedNode[T],
      f: AstNode[T] => Ast.StateMember.Node
    ) = {
      for { pair <- result } yield {
        val (out, (pre, node, post)) = pair
        (out, List(Ast.StateMember(pre, f(node), post)))
      }
    }
    val (pre, node, post) =  member.node
    node match {
      case Ast.StateMember.DefChoice(node1) =>
        transform(defChoiceAnnotatedNode(in, (pre, node1, post)), Ast.StateMember.DefChoice(_))
      case Ast.StateMember.DefState(node1) =>
        transform(defStateAnnotatedNode(in, (pre, node1, post)), Ast.StateMember.DefState(_))
      case Ast.StateMember.SpecInclude(node1) =>
        transform(specIncludeAnnotatedNode(in, (pre, node1, post)), Ast.StateMember.SpecInclude(_))
      case Ast.StateMember.SpecInitialTransition(node1) =>
        transform(specInitialTransitionAnnotatedNode(in, (pre, node1, post)), Ast.StateMember.SpecInitialTransition(_))
      case Ast.StateMember.SpecStateEntry(node1) =>
        transform(specStateEntryAnnotatedNode(in, (pre, node1, post)), Ast.StateMember.SpecStateEntry(_))
      case Ast.StateMember.SpecStateExit(node1) =>
        transform(specStateExitAnnotatedNode(in, (pre, node1, post)), Ast.StateMember.SpecStateExit(_))
      case Ast.StateMember.SpecStateTransition(node1) =>
        transform(specStateTransitionAnnotatedNode(in, (pre, node1, post)), Ast.StateMember.SpecStateTransition(_))
    }
  }

  final def matchStateMachineMember(in: In, member: Ast.StateMachineMember): Result[List[Ast.StateMachineMember]] = {
    def transform[T](
      result: ResultAnnotatedNode[T],
      f: AstNode[T] => Ast.StateMachineMember.Node
    ) = {
      for { pair <- result } yield {
        val (out, (pre, node, post)) = pair
        (out, List(Ast.StateMachineMember(pre, f(node), post)))
      }
    }
    val (pre, node, post) =  member.node
    node match {
      case Ast.StateMachineMember.DefAbsType(node1) =>
        transform(defAbsTypeAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefAbsType(_))
      case Ast.StateMachineMember.DefAction(node1) =>
        transform(defActionAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefAction(_))
      case Ast.StateMachineMember.DefAliasType(node1) =>
        transform(defAliasTypeAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefAliasType(_))
      case Ast.StateMachineMember.DefArray(node1) =>
        transform(defArrayAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefArray(_))
      case Ast.StateMachineMember.DefChoice(node1) =>
        transform(defChoiceAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefChoice(_))
      case Ast.StateMachineMember.DefConstant(node1) =>
        transform(defConstantAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefConstant(_))
      case Ast.StateMachineMember.DefEnum(node1) =>
        transform(defEnumAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefEnum(_))
      case Ast.StateMachineMember.DefGuard(node1) =>
        transform(defGuardAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefGuard(_))
      case Ast.StateMachineMember.DefSignal(node1) =>
        transform(defSignalAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefSignal(_))
      case Ast.StateMachineMember.DefState(node1) =>
        transform(defStateAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefState(_))
      case Ast.StateMachineMember.DefStruct(node1) =>
        transform(defStructAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefStruct(_))
      case Ast.StateMachineMember.DefVector(node1) =>
        transform(defVectorAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.DefVector(_))
      case Ast.StateMachineMember.SpecInclude(node1) =>
        transform(specIncludeAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.SpecInclude(_))
      case Ast.StateMachineMember.SpecInitialTransition(node1) =>
        transform(specInitialTransitionAnnotatedNode(in, (pre, node1, post)), Ast.StateMachineMember.SpecInitialTransition(_))
    }
  }

  final def matchModuleMember(in: In, member: Ast.ModuleMember): Result[List[Ast.ModuleMember]] = {
    def transform[T](
      result: ResultAnnotatedNode[T],
      f: AstNode[T] => Ast.ModuleMember.Node
    ) = {
      for { pair <- result } yield {
        val (out, (pre, node, post)) = pair
        (out, List(Ast.ModuleMember(pre, f(node), post)))
      }
    }
    val (pre, node, post) =  member.node
    node match {
      case Ast.ModuleMember.DefAbsType(node1) =>
        transform(defAbsTypeAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefAbsType(_))
      case Ast.ModuleMember.DefAliasType(node1) =>
        transform(defAliasTypeAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefAliasType(_))
      case Ast.ModuleMember.DefArray(node1) =>
        transform(defArrayAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefArray(_))
      case Ast.ModuleMember.DefComponent(node1) =>
        transform(defComponentAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefComponent(_))
      case Ast.ModuleMember.DefComponentInstance(node1) =>
        transform(defComponentInstanceAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefComponentInstance(_))
      case Ast.ModuleMember.DefInterface(node1) =>
        transform(defInterfaceAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefInterface(_))
      case Ast.ModuleMember.DefConstant(node1) =>
        transform(defConstantAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefConstant(_))
      case Ast.ModuleMember.DefEnum(node1) =>
        transform(defEnumAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefEnum(_))
      case Ast.ModuleMember.DefModule(node1) =>
        transform(defModuleAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefModule(_))
      case Ast.ModuleMember.DefModuleTemplate(node1) =>
        transform(defModuleTemplateAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefModuleTemplate(_))
      case Ast.ModuleMember.DefPort(node1) =>
        transform(defPortAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefPort(_))
      case Ast.ModuleMember.DefStateMachine(node1) =>
        transform(defStateMachineAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefStateMachine(_))
      case Ast.ModuleMember.DefStruct(node1) =>
        transform(defStructAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefStruct(_))
      case Ast.ModuleMember.DefSystem(node1) =>
        transform(defSystemAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefSystem(_))
      case Ast.ModuleMember.DefTopology(node1) =>
        transform(defTopologyAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefTopology(_))
      case Ast.ModuleMember.DefVector(node1) =>
        transform(defVectorAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.DefVector(_))
      case Ast.ModuleMember.SpecInclude(node1) =>
        transform(specIncludeAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.SpecInclude(_))
      case Ast.ModuleMember.SpecLoc(node1) =>
        transform(specLocAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.SpecLoc(_))
      case Ast.ModuleMember.SpecTemplateExpand(node1) =>
        transform(specTemplateExpandAnnotatedNode(in, (pre, node1, post)), Ast.ModuleMember.SpecTemplateExpand(_))
    }
  }

  final def matchTlmPacketSetMember(in: In, member: Ast.TlmPacketSetMember): Result[List[Ast.TlmPacketSetMember]] = {
    def transform[T](
      result: ResultAnnotatedNode[T],
      f: AstNode[T] => Ast.TlmPacketSetMember.Node
    ) = {
      for (pair <- result) yield {
        val (out, (pre, node, post)) = pair
        (out, List(Ast.TlmPacketSetMember(pre, f(node), post)))
      }
    }
    val (pre, node, post) =  member.node
    node match {
      case Ast.TlmPacketSetMember.SpecInclude(node1) =>
        transform(specIncludeAnnotatedNode(in, (pre, node1, post)), Ast.TlmPacketSetMember.SpecInclude(_))
      case Ast.TlmPacketSetMember.SpecTlmPacket(node1) =>
        transform(specTlmPacketAnnotatedNode(in, (pre, node1, post)), Ast.TlmPacketSetMember.SpecTlmPacket(_))
    }
  }

  final def matchTopologyMember(in: In, member: Ast.TopologyMember): Result[List[Ast.TopologyMember]] = {
    def transform[T](
      result: ResultAnnotatedNode[T],
      f: AstNode[T] => Ast.TopologyMember.Node
    ) = {
      for (pair <- result) yield {
        val (out, (pre, node, post)) = pair
        (out, List(Ast.TopologyMember(pre, f(node), post)))
      }
    }
    val (pre, node, post) =  member.node
    node match {
      case Ast.TopologyMember.SpecInstance(node1) =>
        transform(specInstanceAnnotatedNode(in, (pre, node1, post)), Ast.TopologyMember.SpecInstance(_))
      case Ast.TopologyMember.SpecConnectionGraph(node1) =>
        transform(specConnectionGraphAnnotatedNode(in, (pre, node1, post)), Ast.TopologyMember.SpecConnectionGraph(_))
      case Ast.TopologyMember.SpecInclude(node1) =>
        transform(specIncludeAnnotatedNode(in, (pre, node1, post)), Ast.TopologyMember.SpecInclude(_))
      case Ast.TopologyMember.SpecTopPort(node1) =>
        transform(specTopPortAnnotatedNode(in, (pre, node1, post)), Ast.TopologyMember.SpecTopPort(_))
      case Ast.TopologyMember.SpecTlmPacketSet(node1) =>
        transform(specTlmPacketSetAnnotatedNode(in, (pre, node1, post)), Ast.TopologyMember.SpecTlmPacketSet(_))
    }
  }

  final def matchTuMember(in: In, member: Ast.TUMember): Result[List[Ast.TUMember]] =
    matchModuleMember(in, member)

  final def matchTypeName(in: In, node: AstNode[Ast.TypeName]): ResultNode[Ast.TypeName] =
    node.data match {
      case Ast.TypeNameBool => typeNameBoolNode(in, node)
      case tn : Ast.TypeNameFloat => typeNameFloatNode(in, node, tn)
      case tn : Ast.TypeNameInt => typeNameIntNode(in, node, tn)
      case tn : Ast.TypeNameQualIdent => typeNameQualIdentNode(in, node, tn)
      case tn : Ast.TypeNameString => typeNameStringNode(in, node, tn)
    }

}
