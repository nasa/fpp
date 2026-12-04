package fpp.compiler.analysis

import fpp.compiler.ast._
import fpp.compiler.util._

/** Compute the values of constants symbols and expressions */
object EvalConstantExprs extends UseAnalyzer {

  override def constantUse(a: Analysis, node: AstNode[Ast.Expr], use: Name.Qualified) = {
    val symbol = a.useDefMap(node.id)
    for {
      a <- symbol match {
        case Symbol.EnumConstant(node) => defEnumConstantAnnotatedNode(a, node)
        case Symbol.Constant(node) => defConstantAnnotatedNode(a, node)
        // Template constant argument symbol: evaluate the bound argument to
        // ensure that it has a value
        case arg @ Symbol.TemplateConstantArg(_, value) =>
          if (a.valueMap.contains(value.id)) Right(a)
          else templateConstantArg(a, arg)
        case _ => throw InternalError(s"invalid constant use symbol ${symbol} (${symbol.getClass.getName()})")
      }
    } yield {
      val v = a.valueMap(symbol.getNodeId)
      a.assignValue(node -> v)
    }
  }

  override def defConstantAnnotatedNode(a: Analysis, aNode: Ast.Annotated[AstNode[Ast.DefConstant]]) = {
    val (_, node,_) = aNode
    if (!a.valueMap.contains(node.id)) {
      val data = node.data
      for (a <- super.defConstantAnnotatedNode(a, aNode))
        yield {
          val v = a.valueMap(data.value.id)
          a.assignValue(node -> v)
        }
    }
    else Right(a)
  }

  override def defEnumAnnotatedNode(a: Analysis, aNode: Ast.Annotated[AstNode[Ast.DefEnum]]) = {
    def checkForDuplicateValue(
      a: Analysis,
      ids: List[AstNode.Id],
      values: Map[Value,AstNode.Id]
    ): Result.Result[Unit] = ids match {
      case Nil => Right(())
      case id :: tail => {
        val v = Analysis.convertValueToTypeUnchecked(a.valueMap(id), Type.Integer)
        values.get(v) match {
          case None => checkForDuplicateValue(a, tail, values + (v -> id))
          case Some(prevId) => {
            val loc = Locations.get(id)
            val prevLoc = Locations.get(prevId)
            Left(SemanticError.DuplicateEnumValue(v.toString, loc, prevLoc))
          }
        }
      }
    }
    for {
      a <- super.defEnumAnnotatedNode(a, aNode)
      _ <- checkForDuplicateValue(a, aNode._2.data.constants.map(_._2.id), Map())
    } yield a
  }

  override def defEnumConstantAnnotatedNode(a: Analysis, aNode: Ast.Annotated[AstNode[Ast.DefEnumConstant]]) = {
    val (_, node, _) = aNode
    val id = node.id
    if (!a.valueMap.contains(node.id)) {
      node.data.value match {
        case Some(e) => 
          for {
            a <- super.defEnumConstantAnnotatedNode(a, aNode)
            enumType = a.typeMap(node.id) match {
              case enumType : Type.Enum => enumType
              case _ => throw InternalError("type of enum constant definition should be enum type")
            }
            v <- {
              val loc = Locations.get(e.id)
              val v = a.valueMap(e.id)
              Analysis.convertValueToType(loc, v -> enumType.repType)
            }
          }
          yield {
            val intValue = v match {
              case Value.PrimitiveInt(intValue, _) => intValue
              case _ => throw InternalError("conversion to representation type should yield primitive integer value")
            }
            val value = (node.data.name, intValue)
            val enumValue = Value.EnumConstant(value, enumType)
            a.assignValue(node -> enumValue)
          }
        case None => throw InternalError("implied enum constants should already be evaluated")
      }
    }
    else Right(a)
  }

  override def templateConstantArg(
    a: Analysis,
    arg: Symbol.TemplateConstantArg
  ) = {
    val Symbol.TemplateConstantArg(paramDef, value) = arg
    val loc = Locations.get(arg.value.id)
    for {
      a <- super.templateConstantArg(a, arg)
      a <- FinalizeType.finalizeIfNeeded(a, a.typeMap(paramDef.typeName.id))
      a <- FinalizeTypeDefs.typeNameNode(a, paramDef.typeName)
      ty <- Right(a.typeMap(paramDef.typeName.id))
      v <- Right(a.valueMap(value.id))
      valTy <- Right(a.typeMap(value.id))
      newVal <- Analysis.convertValueToType(loc, v -> ty)
    } yield a.assignType(value -> ty).assignValue(value -> newVal)
  }

  override def exprArrayNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprArray) =
    for {
      a <- super.exprArrayNode(a, node, e)
      elts <- {
        val eltType = a.typeMap(node.id) match {
          case Type.AnonArray(_, eltType) => eltType
          case Type.Array(_, Type.AnonArray(_, eltType), _, _) => eltType
          case _ => throw InternalError("element type of array expression should be AnonArray or Array")
        }
        def f(node: AstNode[Ast.Expr]) = {
          val id = node.id
          val loc = Locations.get(id)
          val v = a.valueMap(id)
          Analysis.convertValueToType(loc, v -> eltType)
        }
        Result.map(e.elts, f)
      }
    }
    yield {
      val v = Value.AnonArray(elts)
      a.assignValue(node -> v)
    }

  override def exprArraySubscriptNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprArraySubscript) = {
    for {
      a <- super.exprNode(a, e.e1)
      a <- super.exprNode(a, e.e2)

      anonArray <- {
        a.valueMap(e.e1.id) match {
          case anonArray : Value.AnonArray => Right(anonArray)
          case Value.Array(anonArray, _) => Right(anonArray)
          case _ => throw InternalError("expected array value")
        }
      }

      index <- {
        a.valueMap(e.e2.id) match {
          case Value.PrimitiveInt(value, _) => Right(value)
          case Value.Integer(value) => Right(value)
          case _ => throw InternalError("type of index should be an integer type")
        }
      }

      // Check if the index is in bounds
      // If the size of the array is not yet known, then we can check only the
      // lower bound here
      _ <- {
        if index < 0
        then Left(SemanticError.InvalidIntValue(
          Locations.get(e.e2.id),
          index,
          "value may not be negative"
        ))
        else if anonArray.scalar.isEmpty && index >= anonArray.elements.length
        then Left(SemanticError.InvalidIntValue(
          Locations.get(e.e2.id),
          index,
          s"index value is not in the range [0, ${anonArray.elements.length-1}]"
        ))
        else Right(None)
      }
    } yield {
      val v = anonArray.scalar.getOrElse(anonArray.elements(index.toInt))
      a.assignValue(node -> v)
    }
  }

  override def exprBinopNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprBinop) =
    for {
      a <- super.exprBinopNode(a, node, e)
      id1 = e.e1.id
      id2 = e.e2.id
      t = a.typeMap(node.id)
      v1 = a.valueMap(id1)
      loc1 = Locations.get(id1)
      v2 = a.valueMap(id2)
      loc2 = Locations.get(id2)
      _ <- Analysis.convertValueToType(loc1, (v1, t))
      _ <- Analysis.convertValueToType(loc2, (v2, t))
      v <- e.op match {
        case Ast.Binop.Add => Right(add(v1, v2))
        case Ast.Binop.Div => div(v1, v2, loc2)
        case Ast.Binop.Mul => Right(mul(v1, v2))
        case Ast.Binop.Sub => Right(sub(v1, v2))
        case Ast.Binop.LShift => lshift(v1, v2, loc2)
        case Ast.Binop.RShift => rshift(v1, v2, loc2)
      }
    } yield a.assignValue(node -> v)

  override def exprLiteralBoolNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprLiteralBool) = {
    val b = e.value match {
      case Ast.LiteralBool.True => true
      case Ast.LiteralBool.False => false
    }
    val v = Value.Boolean(b)
    Right(a.assignValue(node -> v))
  }

  override def exprLiteralFloatNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprLiteralFloat) = {
    val v = Value.Float(e.value.toDouble, Type.Float.F64)
    Right(a.assignValue(node -> v))
  }

  override def exprLiteralIntNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprLiteralInt) = {
    val bigInt = if e.value.length > 2 then e.value.substring(0, 2) match {
      case "0x" | "0X" => BigInt(e.value.substring(2, e.value.length), 16)
      case _ => BigInt(e.value)
    } else BigInt(e.value)

    Right(a.assignValue(node -> Value.Integer(bigInt)))
  }
  
  override def exprLiteralStringNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprLiteralString) = {
    val v = Value.String(e.value)
    Right(a.assignValue(node -> v))
  }

  override def exprNode(a: Analysis, node: AstNode[Ast.Expr]) =
    // If we've already visited the expression, don't analyze it again
    if !a.valueMap.contains(node.id) then super.exprNode(a, node) else Right(a)

  override def exprParenNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprParen) = {
    for (a <- super.exprParenNode(a, node, e))
      yield a.assignValue(node -> a.valueMap(e.e.id))
  }

  override def exprSizeOfNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprSizeOf) = {
    val t = a.typeMap(e.typeName.id)
    for {
      a <- super.typeNameNode(a, e.typeName)
      // Finalize the type so we can compute the size
      a <- FinalizeType.finalizeIfNeeded(a, t)
    } yield {
      // Get the finalized type
      val tFin = FinalizeType.getFinalizedType(a, t)
      // Use the finalized type to compute the size
      val size = Type.SerializedSize.ty(a, tFin).get
      val v = Value.Integer(size)
      a.assignValue(node -> v)
    }
  }

  override def exprStructNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprStruct) =
    for (a <- super.exprStructNode(a, node, e))
      yield {
        def visitor(members: Value.Struct.Members, node: AstNode[Ast.StructMember]): Value.Struct.Members = {
          val data = node.data
          val v = a.valueMap(data.value.id)
          members + (data.name -> v)
        }
        val empty: Value.Struct.Members = Map()
        val members = e.members.foldLeft(empty)(visitor)
        val v = Value.AnonStruct(members)
        a.assignValue(node -> v)
      }

  override def exprUnopNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprUnop) = {
    for (a <- super.exprUnopNode(a, node, e))
      yield {
        val v = neg(a.valueMap(e.e.id))
        a.assignValue(node -> v)
      }
  }

  override def exprDotNode(a: Analysis, node: AstNode[Ast.Expr], e: Ast.ExprDot) = {
    for {
      // Ensure that the parent selector has a type
      a <- super.exprDotNode(a, node, e)

      // Get the value of the selected member
      v <- {
        if (a.valueMap.contains(node.id)) {
          // If the entire dot expression was already resolved by
          // a constantUse, the value will already be in this map
          Right(a.valueMap(node.id))
        } else {
          // The value is not already resolved, this is some sort of
          // member selection.
          a.valueMap(e.e.id) match {
            case Value.AnonStruct(members) =>
              Right(members(e.id.data))
            case Value.Struct(v, ty) =>
              Right(v.members(e.id.data))
            case x => Left(SemanticError.InvalidTypeForMemberSelection(
              e.id.data,
              Locations.get(e.id.id),
              x.getType.toString(),
            ))
          }
        }
      }
    } yield {
      a.assignValue(node -> v)
    }
  }

  // Visit nodes and member types, and finalize type defs
  // The FinalizeTypeDefs methods update the visited symbol set
  private object FinalizeType extends TypeVisitor {

    type In = Analysis

    type Out = Result.Result[Analysis]

    override def default(a: Analysis, t: Type) = Right(a)

    override def aliasType(a: Analysis, t: Type.AliasType) =
      for {
        a <- defAliasTypeAnnotatedNode(a, t.node)
        a <- finalizeIfNeeded(a, t.aliasType)
        a <- FinalizeTypeDefs.defAliasTypeAnnotatedNode(a, t.node)
      } yield a

    override def array(a: Analysis, t: Type.Array) =
      for {
        a <- defArrayAnnotatedNode(a, t.node)
        a <- finalizeIfNeeded(a, t.anonArray.eltType)
        a <- FinalizeTypeDefs.defArrayAnnotatedNode(a, t.node)
      } yield a

    override def enumeration(a: Analysis, t: Type.Enum) =
      for {
        a <- defEnumAnnotatedNode(a, t.node)
        a <- FinalizeTypeDefs.defEnumAnnotatedNode(a, t.node)
      } yield a

    override def struct(a: Analysis, t: Type.Struct) =
      for {
        a <- defStructAnnotatedNode(a, t.node)
        a <- Result.foldLeft (t.anonStruct.members.toList) (a) {
          case (a1, (_ -> t1)) => finalizeIfNeeded(a1, t1)
        }
        a <- FinalizeTypeDefs.defStructAnnotatedNode(a, t.node)
      } yield a

    // Query whether a type is finalized
    // A type is finalized if (1) it has a definition symbol S
    // and S is in the visited symbol set; or (2)
    // it has no definition symbol
    private def typeIsFinalized(a: Analysis, t: Type) =
      t.getDefSymbol match {
        case Some(sym) => a.visitedSymbolSet.contains(sym)
        case _ => true
      }

    // Finalize a type if not already finalized
    def finalizeIfNeeded(a: Analysis, t: Type) =
      if !typeIsFinalized(a, t) then ty(a, t) else Right(a)

    // Get the finalized type for a type
    // For a type with a definition, the finalized type
    // is mapped to the definition in the type map
    // Otherwise the type is the finalized type
    def getFinalizedType(a: Analysis, t: Type) =
      t.getDefNodeId.map(a.typeMap(_)).getOrElse(t)

  }

  /** Add two values */
  private def add(v1: Value, v2: Value): Value =
    (v1 + v2).getOrElse(throw InternalError("addition failed"))

  /** Subtract one value from another */
  private def sub(v1: Value, v2: Value): Value =
    (v1 - v2).getOrElse(throw InternalError("subtraction failed"))

  /** Multiply two values */
  private def mul(v1: Value, v2: Value): Value =
    (v1 * v2).getOrElse(throw InternalError("multiplication failed"))

  /** Divide one value by another */
  def div(v1: Value, v2: Value, loc2: Location): Result.Result[Value] = {
    if (v2.isZero)
      Left(SemanticError.DivisionByZero(loc2))
    else
      val v = (v1 / v2).getOrElse(throw InternalError("division failed"))
      Right(v)
  }

  /** Left shift an integer value */
  def lshift(v1: Value, v2: Value, loc2: Location): Result.Result[Value] =
    shift(v1, v2, loc2, _ << _, "left shift")

  /** Right shift an integer value */
  def rshift(v1: Value, v2: Value, loc2: Location): Result.Result[Value] =
    shift(v1, v2, loc2, _ >> _, "right shift")

  /** Helper method to shift v1 by v2, checking that v2 is a valid shift amount */
  private def shift(
    v1: Value,
    v2: Value,
    loc2: Location,
    op: (Value, Value) => Option[Value],
    opName: String
  ): Result.Result[Value] = {
    val shiftAmount = v2 match {
      case Value.PrimitiveInt(v, _) => v
      case Value.Integer(v) => v
      case Value.EnumConstant((_, v), _) => v
      case _ => throw InternalError(s"$opName: shift amount is not an integer")
    }
    if (shiftAmount < 0 || shiftAmount > 255)
      Left(SemanticError.InvalidShiftAmount(loc2))
    else 
      val v = op(v1, v2).getOrElse(throw InternalError(s"$opName failed"))
      Right(v)
  }

  /** Negate a value */
  private def neg(v: Value): Value =
    (-v).getOrElse(throw InternalError("negation failed"))


}
