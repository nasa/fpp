package fpp.compiler.analysis

import fpp.compiler.ast._
import fpp.compiler.util._

import scala.annotation.tailrec

/** The analysis data structure */
case class Analysis(
  /** The set of files presented to the analyzer */
  inputFileSet: Set[File] = Set(),
  /** The recursive level of the analysis */
  level: Int = 0,
  /** The set of files on which the analysis transitively depends.
   *  Does not contain included files. */
  dependencyFileSet: Set[File] = Set(),
  /** The set of files on which the analysis directly depends.
   *  Does contain included files. */
  directDependencyFileSet: Set[File] = Set(),
  /** The set of dependency files that could not be opened */
  missingDependencyFileSet: Set[File] = Set(),
  /** The mapping from dependency files to the translation units
   *  parsed from them, with include specifiers resolved */
  dependencyTuMap: Map[File, Ast.TransUnit] = Map(),
  /** The set of files included when parsing input */
  includedFileSet: Set[File] = Set(),
  /** A map from pairs (spec loc kind, qualified name) to spec locs. */
  locationSpecifierMap: Map[(Ast.SpecLoc.Kind, Name.Qualified), AstNode[Ast.SpecLoc]] = Map(),
  /** The set of AstIds of state enums added during analysis */
  stateEnumIdSet: Set[AstNode.Id] = Set(),
  /** A list of unqualified names representing the enclosing scope names,
   *  with the innermost name at the head of the list. For exapmle, inside
   *  module B where B is inside A and A is at the top level, the module name
   *  list is [ B, A ]. */
  scopeNameList: List[Name.Unqualified] = List(),
  /** Whether dictionary generation is required */
  dictionaryGeneration: Boolean = false,
  /** Whether the dependency analysis includes dictionary dependencies */
  includeDictionaryDeps: Boolean = false,
  /** The current nested scope for symbol lookup */
  nestedScope: NestedScope = NestedScope.empty,
  /** The current parent symbol */
  parentSymbol: Option[Symbol] = None,
  /** The mapping from symbols to their parent symbols */
  parentSymbolMap: Map[Symbol,Symbol] = Map(),
  /** The mapping from symbols with scopes to their scopes */
  symbolScopeMap: Map[Symbol,Scope] = Map(),
  /** The mapping from uses (by node ID) to their definitions */
  useDefMap: Map[AstNode.Id, Symbol] = Map(),
  /** The set of symbols visited so far */
  visitedSymbolSet: Set[Symbol] = Set(),
  /** The set of symbols on the current use-def path.
   *  Used during cycle analysis. */
  useDefSymbolSet: Set[Symbol] = Set(),
  /** The list of use-def matchings on the current use-def path.
   *  Used during cycle analysis. */
  useDefMatchingList: List[UseDefMatching] = List(),
  /** The mapping from type and constant symbols, expressions,
   *  and type names to their types */
  typeMap: Map[AstNode.Id, Type] = Map(),
  /** The mapping from constant symbols and expressions to their values. */
  valueMap: Map[AstNode.Id, Value] = Map(),
  /** The set of symbols used. Used during code generation. */
  usedSymbolSet: Set[Symbol] = Set(),
  /** The framework definitions present in the model */
  frameworkDefinitions: FrameworkDefinitions = FrameworkDefinitions(),
  /** The map from component symbols to components */
  componentMap: Map[Symbol.Component, Component] = Map(),
  /** The component under construction */
  component: Option[Component] = None,
  /** The map from component instance symbols to component instances */
  componentInstanceMap: Map[Symbol.ComponentInstance, ComponentInstance] = Map(),
  /** The component instance under construction */
  componentInstance: Option[ComponentInstance] = None,
  /** The map from interface symbols to interfaces */
  interfaceMap: Map[Symbol.Interface, Interface] = Map(),
  /** The interface under construction */
  interface: Option[Interface] = None,
  /** The map from topology symbols to 'partial' topologies
   * with only port interface/instance information */
  partialTopologyMap: Map[Symbol.Topology, Topology] = Map(),
  /** The map from topology symbols to topologies */
  topologyMap: Map[Symbol.Topology, Topology] = Map(),
  /** The topology under construction */
  topology: Option[Topology] = None,
  /** The map from state machine symbols to state machines */
  stateMachineMap: Map[Symbol.StateMachine, StateMachine] = Map(),
  /** The map from topology symbols to dictionaries */
  dictionaryMap: Map[Symbol.Topology, Dictionary] = Map(),
  /** The dictionary under construction */
  dictionary: Option[Dictionary] = None,
  /** The telemetry packet set under construction */
  tlmPacketSet: Option[TlmPacketSet] = None,
  /** The mapping from nodes to implied uses */
  impliedUseMap: Map[AstNode.Id, ImpliedUse.Uses] = Map(),
  /** Node ID of the current template definition */
  templateDefId: Option[AstNode.Id] = None,
  /** The current template expansion */
  templateExpansion: Option[TemplateExpansion] = None,
  /** Node ID of the current template expansion */
  templateExpansionId: Option[AstNode.Id] = None,
  /** Mapping from template expansion nodes to their expansions */
  templateExpansionMap: Map[AstNode.Id, TemplateExpansion] = Map(),
  /** The set of symbols defined with a dictionary specifier */
  dictionarySymbolSet: Set[Symbol] = Set(),
  /** The mapping from system symbols to systems */
  systemMap: Map[Symbol.System, FppSystem] = Map(),
) {

  /** Gets the qualified name of a symbol */
  val getQualifiedName = Analysis.getQualifiedNameFromMap (parentSymbolMap)

  /** Gets the short name of a symbol
   *  When generating C++, we may need to keep the component prefix, because
   *  it is part of the symbol name */
  def getShortName(
    symbol: Symbol,
    context: Symbol,
    componentPrefix: Analysis.ComponentPrefix = Analysis.ComponentPrefix.Omit
  ): Name.Qualified = {
    val name = getQualifiedName(symbol)
    val enclosingPrefix = getEnclosingNames(context)
    val prefix = (context, componentPrefix) match {
      case (_: Symbol.Component, Analysis.ComponentPrefix.Keep) => enclosingPrefix
      case _ => enclosingPrefix :+ context.getUnqualifiedName
    }
    name.shortName(prefix)
  }

  /** Gets the list of enclosing identifiers for a symbol */
  def getEnclosingNames(s: Symbol): List[Ast.Ident] =
    parentSymbolMap.get(s) match {
      case Some(s1) => getQualifiedName(s1).toIdentList
      case None => Nil
    }

  /** Add a mapping to the type map */
  def assignType[T](mapping: (AstNode[T], Type)): Analysis = {
    val node -> t = mapping
    this.copy(typeMap = this.typeMap + (node.id -> t))
  }

  /** Add a value to the value map */
  def assignValue[T](mapping: (AstNode[T], Value)): Analysis = {
    val node -> v = mapping
    this.copy(valueMap = this.valueMap + (node.id -> v))
  }

  /** Compute the common type for a list of node Ids */
  def commonType(nodes: List[AstNode.Id], emptyListError: Error): Result.Result[Type] = {
    @tailrec
    def helper(prevNodeId: AstNode.Id, prevType: Type, nextNodes: List[AstNode.Id]): Result.Result[Type] = {
      nextNodes match {
        case Nil => Right(prevType)
        case head :: tail => {
          val currentType = this.typeMap(head)
          val loc = Locations.get(prevNodeId)
          Analysis.commonType(prevType, currentType, loc) match {
            case error @ Left(_) => error
            case Right(t) => helper(head, t, tail)
          }
        }
      }
    }
    nodes match {
      case Nil => Left(emptyListError)
      case firstNodeId :: rest => {
        val firstType = this.typeMap(firstNodeId)
        helper(firstNodeId, firstType, rest)
      }
    }
  }

  /** Compute the common type for two node Ids */
  def commonType(id1: AstNode.Id, id2: AstNode.Id, errorLoc: Location): Result.Result[Type] = {
    val t1 = this.typeMap(id1)
    val t2 = this.typeMap(id2)
    Analysis.commonType(t1, t2, errorLoc)
  }

  /** Add two noes */
  def add(id1: AstNode.Id, id2: AstNode.Id): Value = {
    val v1 = valueMap(id1)
    val v2 = valueMap(id2)
    v1 + v2 match {
      case Some(v) => v
      case None => throw InternalError("addition failed")
    }
  }

  /** Subtract one node from another */
  def sub(id1: AstNode.Id, id2: AstNode.Id): Value = {
    val v1 = valueMap(id1)
    val v2 = valueMap(id2)
    v1 - v2 match {
      case Some(v) => v
      case None => throw InternalError("subtraction failed")
    }
  }

  /** Multiply two nodes */
  def mul(id1: AstNode.Id, id2: AstNode.Id): Value = {
    val v1 = valueMap(id1)
    val v2 = valueMap(id2)
    v1 * v2 match {
      case Some(v) => v
      case None => throw InternalError("multiplication failed")
    }
  }

  /** Divide one node by another */
  def div(id1: AstNode.Id, id2: AstNode.Id): Result.Result[Value] = {
    val v1 = valueMap(id1)
    val v2 = valueMap(id2)
    if (v2.isZero) {
      val loc = Locations.get(id2)
      Left(SemanticError.DivisionByZero(loc))
    }
    else {
      v1 / v2 match {
        case Some(v) => Right(v)
        case None => throw InternalError("division failed")
      }
    }
  }

  /** Left shift an integer value */
  def lshift(id1: AstNode.Id, id2: AstNode.Id): Result.Result[Value] =
    shift(id1, id2, _ << _, "left shift")

  /** Right shift an integer value */
  def rshift(id1: AstNode.Id, id2: AstNode.Id): Result.Result[Value] =
    shift(id1, id2, _ >> _, "right shift")

  /** Helper method to shift v1 by v2, checking that v2 is a valid shift amount */
  private def shift(
    id1: AstNode.Id,
    id2: AstNode.Id,
    op: (Value, Value) => Option[Value],
    opName: String
  ): Result.Result[Value] = {
    val v1 = valueMap(id1)
    val v2 = valueMap(id2)

    val shiftAmount = v2 match {
      case Value.PrimitiveInt(v, _) => v
      case Value.Integer(v) => v
      case Value.EnumConstant((_, v), _) => v
      case _ => throw InternalError(s"$opName: shift amount is not an integer")
    }

    if (shiftAmount < 0 || shiftAmount > 255) {
      val loc = Locations.get(id2)
      Left(SemanticError.InvalidShiftAmount(loc))
    }
    else op(v1, v2) match {
      case Some(v) => Right(v)
      case None => throw InternalError(s"$opName failed")
    }
  }

  /** Negate a value */
  def neg(id: AstNode.Id): Value = {
    val v = valueMap(id)
    -v match {
        case Some(v) => v
        case None => throw InternalError("negation failed")
      }
    }

  /** Gets a component from the component map */
  def getComponent(id: AstNode.Id): Result.Result[Component] =
    this.useDefMap(id) match {
      case cs: Symbol.Component => Right(this.componentMap(cs))
      case s => Left(
        SemanticError.InvalidSymbol(
          s.getUnqualifiedName,
          Locations.get(id),
          "not a component symbol",
          s.getLoc
        )
      )
    }

  /** Gets a component instance symbol from the use-def map */
  def getComponentInstanceSymbol(id: AstNode.Id):
  Result.Result[Symbol.ComponentInstance] =
    this.useDefMap(id) match {
      case cis: Symbol.ComponentInstance => Right(cis)
      case s => Left(
        SemanticError.InvalidSymbol(
          s.getUnqualifiedName,
          Locations.get(id),
          "not a component instance symbol",
          s.getLoc
        )
      )
    }

  /** Gets a component instance from the component instance map */
  def getComponentInstance(id: AstNode.Id): Result.Result[ComponentInstance] =
    for (cis <- getComponentInstanceSymbol(id))
      yield this.componentInstanceMap(cis)

  /** Gets the use represented by a use. If the use refers to a bound template
   *  parameter, then the represented use is the use appearing in the template
   *  argument, resolved recursively. Otherwise the use represents itself. */
  def getRepresentedUse(id: AstNode.Id): AstNode.Id =
    this.useDefMap.get(id) match {
      case Some(arg: TemplateArgSymbol) => getRepresentedUse(arg.getNodeId)
      case _ => id
    }

  /** Gets the symbol represented by a use. Strips off any bound template
   *  parameters. Returns None if the represented use refers to no symbol,
   *  e.g., if the template argument is a literal value or a primitive
   *  type name. */
  def getRepresentedSymbolOpt(id: AstNode.Id): Option[Symbol] =
    this.useDefMap.get(getRepresentedUse(id))

  /** Gets the symbol represented by a symbol. See getRepresentedSymbolOpt. */
  def getRepresentedSymbolOpt(symbol: Symbol): Option[Symbol] =
    symbol match {
      case arg: TemplateArgSymbol => getRepresentedSymbolOpt(arg.getNodeId)
      case _ => Some(symbol)
    }

  /** Gets the topology symbol represented by a symbol, if there is one */
  def getRepresentedTopologySymbolOpt(symbol: Symbol): Option[Symbol.Topology] =
    getRepresentedSymbolOpt(symbol).collect { case ts: Symbol.Topology => ts }

  /** Gets the component instance represented by a use. Strip off any template args. */
  def getRepresentedComponentInstance(id: AstNode.Id):
  Result.Result[ComponentInstance] = {
    val symbol = this.useDefMap(id)
    getRepresentedSymbolOpt(id) match {
      case Some(cis: Symbol.ComponentInstance) =>
        Right(this.componentInstanceMap(cis))
      case representedOpt => Left(
        SemanticError.InvalidSymbol(
          symbol.getUnqualifiedName,
          Locations.get(id),
          "not a component instance symbol",
          representedOpt.getOrElse(symbol).getLoc
        )
      )
    }
  }

  /** Gets an interface instance symbol from the use-def map */
  def getInterfaceInstanceSymbol(id: AstNode.Id): Result.Result[InterfaceInstanceSymbol] =
    this.useDefMap(id) match {
      case cis: Symbol.ComponentInstance => Right(cis)
      case ts: Symbol.Topology => Right(ts)
      case ps: Symbol.TemplateInterfaceArg => Right(ps)
      case s => Left(
        SemanticError.InvalidSymbol(
          s.getUnqualifiedName,
          Locations.get(id),
          "not a component instance or topology symbol",
          s.getLoc
        )
      )
    }

  /** Gets an interface instance from the topology or component instance map */
  def getInterfaceInstance(id: AstNode.Id): Result.Result[InterfaceInstance] =
    for {
      iis <- getInterfaceInstanceSymbol(id)
      ii <- {
        iis match {
          case cis: Symbol.ComponentInstance => Right(InterfaceInstance.fromComponentInstance(this.componentInstanceMap(cis)))
          case top: Symbol.Topology => this.topologyMap.get(top) match {
            case Some(t) => Right(InterfaceInstance.fromTopology(t))
            case None => Left(
              SemanticError.InvalidSymbol(
                top.getUnqualifiedName,
                Locations.get(id),
                "this topology could not be resolved before it was used here",
                top.getLoc
              )
            )
          }
          case ts: Symbol.TemplateInterfaceArg =>
            for {
              ii <- getInterfaceInstance(ts.value.id)
              iface <- this.getInterface(ts.paramDef.interface.id)
            } yield InterfaceInstance.fromTemplateArg(ts.paramDef, iface, ii)
        }
      }
    } yield ii

  /** Gets an interface symbol from use-def map */
  def getInterfaceSymbol(id: AstNode.Id): Result.Result[Symbol.Interface] =
    this.useDefMap(id) match {
      case ts: Symbol.Interface => Right(ts)
      case s => Left(
        SemanticError.InvalidSymbol(
          s.getUnqualifiedName,
          Locations.get(id),
          "not a interface symbol",
          s.getLoc
        )
      )
    }

  /** Gets an interface from the interface definition map */
  def getInterface(id: AstNode.Id): Result.Result[Interface] =
    for (cis <- getInterfaceSymbol(id))
      yield this.interfaceMap(cis)

  /** Gets a template symbol from use-def map */
  def getTemplateSymbol(id: AstNode.Id): Result.Result[Symbol.Template] =
    this.useDefMap(id) match {
      case ts: Symbol.Template => Right(ts)
      case s => Left(
        SemanticError.InvalidSymbol(
          s.getUnqualifiedName,
          Locations.get(id),
          "not a template symbol",
          s.getLoc
        )
      )
    }

  /** Gets a topology symbol from use-def map */
  def getTopologySymbol(id: AstNode.Id): Result.Result[Symbol.Topology] =
    this.useDefMap(id) match {
      case ts: Symbol.Topology => Right(ts)
      case s => Left(
        SemanticError.InvalidSymbol(
          s.getUnqualifiedName,
          Locations.get(id),
          "not a topology symbol",
          s.getLoc
        )
      )
    }

  /** Gets a topology from the topology map */
  def getTopology(id: AstNode.Id): Result.Result[Topology] =
    for (ts <- getTopologySymbol(id))
      yield this.topologyMap(ts)

  /** Gets a dictionary from the dictionary map */
  def getDictionary(id: AstNode.Id): Result.Result[Dictionary] =
    for (ts <- getTopologySymbol(id))
      yield this.dictionaryMap(ts)

  /** Gets a BigInt value from an AST node */
  def getBigIntValue(id: AstNode.Id): BigInt = {
    val Value.Integer(v) = Analysis.convertValueToType(
      valueMap(id),
      Type.Integer
    ).runtimeChecked
    v
  }

  /** Gets the implied uses for an AST node */
  def getImpliedUses(kind: ImpliedUse.Kind, id: AstNode.Id): Set[ImpliedUse] =
    impliedUseMap.get(id).getOrElse(Map()).get(kind).getOrElse(Set())

  /** Gets an int value from an AST node */
  def getIntValue(id: AstNode.Id): Result.Result[Int] = {
    val v = getBigIntValue(id)
    if (v >= Int.MinValue && v <= Int.MaxValue) {
      Right(v.intValue)
    }
    else {
      val loc = Locations.get(id)
      Left(SemanticError.InvalidIntValue(loc, v, "value out of range"))
    }
  }

  /** Gets a nonnegative BigInt value from an AST node */
  def getNonnegativeBigIntValue(id: AstNode.Id): Result.Result[BigInt] = {
    val v = getBigIntValue(id)
    if (v >= 0) Right(v)
      else Left(SemanticError.InvalidIntValue(
        Locations.get(id),
        v,
        "value may not be negative"
      ))
  }

  /** Gets a nonnegative int value from an AST node */
  def getNonnegativeIntValue(id: AstNode.Id): Result.Result[Int] =
    for {
      v <- getIntValue(id)
      v <- if (v >= 0) Right(v)
           else Left(SemanticError.InvalidIntValue(
             Locations.get(id),
             v,
             "value may not be negative"
           ))
    }
    yield v

  /** Gets an optional BigInt value from an AST node */
  def getBigIntValueOpt[T](nodeOpt: Option[AstNode[T]]): Option[BigInt] =
    nodeOpt.map((node: AstNode[T]) => getBigIntValue(node.id))

  /** Gets an optional int value from an AST node */
  def getIntValueOpt[T](nodeOpt: Option[AstNode[T]]): Result.Result[Option[Int]] =
    Result.mapOpt(nodeOpt, (node: AstNode[T]) => getIntValue(node.id))

  /** Gets an optional nonnegative BigInt value from an AST node */
  def getNonnegativeBigIntValueOpt[T](nodeOpt: Option[AstNode[T]]):
    Result.Result[Option[BigInt]] =
    Result.mapOpt(nodeOpt, (node: AstNode[T]) => getNonnegativeBigIntValue(node.id))

  /** Gets an optional nonnegative int value from an AST node */
  def getNonnegativeIntValueOpt[T](nodeOpt: Option[AstNode[T]]): Result.Result[Option[Int]] =
    Result.mapOpt(nodeOpt, (node: AstNode[T]) => getNonnegativeIntValue(node.id))

  /** Gets an optional array size */
  def getArraySizeOpt[T](nodeOpt: Option[AstNode[T]]): Result.Result[Option[Int]] =
    Result.mapOpt(nodeOpt, (node: AstNode[T]) => getArraySize(node.id))

  /** Gets an array size from an AST node */
  def getArraySize(id: AstNode.Id): Result.Result[Int] =
    for {
      v <- getIntValue(id)
      size <- if (v >= 1)
        Right(v.intValue) else {
          val loc = Locations.get(id)
          Left(SemanticError.InvalidArraySize(loc, v))
        }
    }
    yield size

  /** Checks whether a port instance is the specified general port */
  def isGeneralPort(
    pi: PortInstance,
    direction: PortInstance.Direction,
    portTypeName: String
  ): Boolean = {
    (pi.getType, pi.getDirection) match {
      case (
        Some(PortInstance.Type.DefPort(s)),
        Some(d)
      ) => getQualifiedName(s).toString == portTypeName &&
           d == direction
      case _ => false
    }
  }

  /** Gets the reason for a non-displayable type at an AST node id
   *
   *  The id must identify an AST node with a non-displayable type,
   *  or the function will intentionally crash. */
  def getReasonForNonDisplayableTypeAt(id: AstNode.Id): String = {
    def getElementReason(id: AstNode.Id): String = {
      val reason = getReasonForNonDisplayableTypeAt(id)
      s"\n\n${Locations.get(id)}\nbecause this type is not displayable$reason"
    }
    this.typeMap(id) match {
      case a: Type.AliasType =>
        val id = a.node._2.data.typeName.id
        getElementReason(id)
      case a: Type.Array =>
        val id = a.node._2.data.eltType.id
        getElementReason(id)
      case v: Type.Vector =>
        val id = v.node._2.data.eltType.id
        getElementReason(id)
      case s: Type.Struct =>
        val idOpt = s.node._2.data.members.map(_._2.data.typeName.id).find(
          id => !this.typeMap(id).isDisplayable
        )
        idOpt.map(getElementReason).getOrElse(
          throw new InternalError(
            "a non-displayable struct type must have a non-displayable member type"
          )
        )
      case t =>
        t.getDefNodeId.map(id => s"\n\n${Locations.get(id)}\nType is defined here").getOrElse(
          throw new InternalError(
            "a non-displayable type at an AST node ID must have a definition"
          )
        )
    }
  }

  /** Checks for a displayable type */
  def checkDisplayableType(id: AstNode.Id, errorMsg: String): Result.Result[Unit] = {
    val loc = Locations.get(id)
    val t = this.typeMap(id)
    if (t.isDisplayable) Right(())
    else {
      val reason = getReasonForNonDisplayableTypeAt(id)
      Left(SemanticError.InvalidType(loc, s"$errorMsg$reason"))
    }
  }

  /** Checks that all parameters in a formal param list are displayable */
  def checkDisplayableParams(nodes: Ast.FormalParamList, errorMsg: String): Result.Result[Unit] = {
    Result.foldLeft (nodes) (()) ((result, aNode) =>
      checkDisplayableType(aNode._2.data.typeName.id, errorMsg)
    )
  }

}

object Analysis {

  /** Adds a dictionary element mapped by ID */
  def addElementToIdMap[T](
    map: Map[BigInt, T],
    id: BigInt,
    element: T,
    getLoc: T => Location
  ): Result.Result[(Map[BigInt,T], BigInt)] = {
    map.get(id) match {
      case Some(prevElement) =>
        // Element already there: report the error
        val idValue = displayIdValue(id)
        val loc = getLoc(element)
        val prevLoc = getLoc(prevElement)
        Left(SemanticError.DuplicateIdValue(idValue, loc, prevLoc))
      case None =>
        // New element: compute the new map and the new default ID
        Right(map + (id -> element), id + 1)
    }
  }

  /** Checks for duplicate names in dictionary */
  def checkDictionaryNames[Id,Value](
    dictionary: Map[Id,Value],
    kind: String,
    getName: Value => String,
    getLoc: Value => Location
  ) = {
    val initialMap: Map[String, Location] = Map()
    Result.foldLeft (dictionary.toList) (initialMap) ((map, pair) => {
      val (_, value) = pair
      val name = getName(value)
      val loc = getLoc(value)
      map.get(name) match {
        case Some(prevLoc) =>
          Left(SemanticError.DuplicateDictionaryName(
            kind, name, loc, prevLoc
          ))
        case _ => Right(map + (name -> loc))
      }
    })
  }

  /** Compute the common type for two types */
  def commonType(t1: Type, t2: Type, errorLoc: Location): Result.Result[Type] =
    Type.commonType(t1, t2) match {
      case None => {
        val msg = s"cannot compute common type of $t1 and $t2"
        Left(SemanticError.TypeMismatch(errorLoc, msg))
      }
      case Some(t) => Right(t)
    }

  /** Check for duplicate node */
  def checkForDuplicateNode[T]
    (getName: T => Name.Unqualified)
    (error: (String, Location, Location) => Error)
    (nodes: List[AstNode[T]]): Result.Result[Unit] = {
    val empty: Map[Name.Unqualified, AstNode.Id] = Map()
    for {
      _ <- Result.foldLeft (nodes) (empty) ((map, node) => {
        val name = getName(node.data)
        map.get(name) match {
          case None => Right(map + (name -> node.id))
          case Some(id) => {
            val loc = Locations.get(node.id)
            val prevLoc = Locations.get(id)
            Left(error(name, loc, prevLoc))
          }
        }
      } )
    } yield ()
  }

  /** Check for duplicate struct member */
  def checkForDuplicateStructMember[T]
    (getName: T => Name.Unqualified)
    (nodes: List[AstNode[T]]): Result.Result[Unit] =
    checkForDuplicateNode (getName) (SemanticError.DuplicateStructMember.apply) (nodes)

  /** Check for duplicate parameter */
  def checkForDuplicateParameter(nodes: Ast.FormalParamList): Result.Result[Unit] = {
    def getName(param: Ast.FormalParam) = param.name
    checkForDuplicateNode (getName) (SemanticError.DuplicateParameter.apply) (nodes.map(_._2))
  }

  /** Check that int value is nonnegative */
  def checkForNegativeValue(id: AstNode.Id, v: Int): Result.Result[Int] = {
    val loc = Locations.get(id)
    if (v >= 0) Right(v) else
    Left(SemanticError.InvalidIntValue(loc, v, "value may not be negative"))
  }

  /** Compute a format from a format string and a list of types */
  def computeFormat(node: AstNode[String], ts: List[Type]): Result.Result[Format] = {
    val loc = Locations.get(node.id)
    def checkSize(format: Format) =
      if (format.fields.size < ts.size)
        Left(SemanticError.InvalidFormatString(loc, "missing replacement field"))
      else if (format.fields.size > ts.size)
        Left(SemanticError.InvalidFormatString(loc, "too many replacement fields"))
      else Right(())
    def checkNumericField(pair: (Type, Format.Field)) = {
      val (t, field) = pair
      val loc = Locations.get(node.id)
      for {
        _ <- if (field.isInteger && !t.getUnderlyingType.isInt)
               Left(SemanticError.InvalidFormatString(loc, s"$t is not an integer type"))
             else Right(())
        _ <- field match {
               case Format.Field.Rational(Some(precision), _) =>
                 if (precision > Format.Field.Rational.maxPrecision)
                   Left(
                     SemanticError.InvalidFormatString(
                       loc,
                       s"precision value $precision is out of range"
                     )
                   )
                 else Right(())
               case _ => Right(())
             }
        _ <- if (field.isRational && !t.getUnderlyingType.isFloat)
               Left(SemanticError.InvalidFormatString(loc, s"$t is not a floating-point type"))
             else Right(())
      }
      yield ()
    }
    for {
      format <- Format.Parser.parseNode(node)
      _ <- checkSize(format)
      _ <- Result.map(ts zip format.fields.map(_._1), checkNumericField)
    } yield format
  }

  /** Convert one type to another */
  def convertTypes(loc: Location, pair: (Type, Type)): Result.Result[Type] = {
    val (t1 -> t2) = pair
    t1.isConvertibleTo(t2) match {
      case true => Right(t2)
      case false => Left(SemanticError.TypeMismatch(loc, s"cannot convert $t1 to $t2"))
    }
  }

  /** Convert a value to a type */
  def convertValueToType(v: Value, t: Type): Value =
    v.convertToType(t) match {
      case Some(v) => v
      case None => throw InternalError(s"cannot convert value $v to type $t")
    }

  /** Convert a value to a type */
  def convertValueToType(loc: Location, pair: (Value, Type)): Result.Result[Value] =
    val (v -> t) = pair
    v.convertToType(t) match {
      case Some(v) => Right(v)
      case None => Left(SemanticError.TypeMismatch(loc, s"cannot convert value $v to type $t"))
    }

  /** Gets the number of ref params in a formal param list */
  def getNumRefParams(params: Ast.FormalParamList): Int =
    params.filter(aNode => {
      val param = aNode._2.data
      param.kind == Ast.FormalParam.Ref
    }).size

  /** Gets a queue full behavior from an AST node */
  def getQueueFull(queueFullOpt: Option[Ast.QueueFull]): Ast.QueueFull =
    queueFullOpt.getOrElse(Ast.QueueFull.Assert)

  /** Displays an ID value */
  def displayIdValue(value: BigInt): String = {
    val dec = value.toString
    val hex = value.toString(16).toUpperCase
    s"($dec dec, $hex hex)"
  }

  /** Gets the qualified name of a symbol from a parent-symbol map */
  def getQualifiedNameFromMap[S <: SymbolInterface]
    (parentSymbolMap: Map[S,S]) (s: S):
  Name.Qualified = {
    def getIdentList(so: Option[S], out: List[Ast.Ident]): List[Ast.Ident] =
      so match {
        case Some(s) =>
          val so1 = parentSymbolMap.get(s)
          getIdentList(so1, s.getUnqualifiedName :: out)
        case None => out
      }
    Name.Qualified.fromIdentList(getIdentList(Some(s), Nil))
  }

  sealed trait ComponentPrefix
  object ComponentPrefix {
    case object Keep extends ComponentPrefix
    case object Omit extends ComponentPrefix
  }

}
