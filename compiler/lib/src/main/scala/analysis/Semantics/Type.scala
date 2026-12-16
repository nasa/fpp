package fpp.compiler.analysis

import fpp.compiler.ast._
import fpp.compiler.util._
import java.lang

/** An FPP Type */
sealed trait Type {

  /** Get the default value */
  def getDefaultValue: Option[Value]

  /** Get the array size */
  def getArraySize: Option[Type.Array.Size] = None

  /** Get the definition node identifier, if any */
  def getDefNodeId: Option[AstNode.Id] = getDefSymbol.map(_.getNodeId)

  /** Get the definition symbol, if any */
  def getDefSymbol: Option[TypeSymbol] = None

  /** Get the underlying type */
  def getUnderlyingType: Type = this

  /** Does this type have numeric members? */
  def hasNumericMembers: Boolean = isNumeric

  /** Is this type convertible to a numeric type? */
  def isConvertibleToNumeric: Boolean = isNumeric

  /** Is this type promotable to an array type? */
  def isPromotableToArray: Boolean = isNumeric

  /** Is this type displayable? */
  def isDisplayable: Boolean = false

  /** Is this type a float type? */
  def isFloat: Boolean = false

  /** Is this type an int type? */
  def isInt: Boolean = false

  /** Is this type a primitive type? */
  def isPrimitive: Boolean = false

  /** Is this type a canonical (non-aliased) type? */
  def isCanonical: Boolean = true

  /** Is this type promotable to a struct type? */
  final def isPromotableToStruct = isPromotableToArray

  /** Is this type numeric? */
  final def isNumeric: Boolean = isInt || isFloat

  /** Is this type convertible to type t? */
  final def isConvertibleTo(t: Type): Boolean = Type.mayBeConverted(this -> t)

}

object Type {

  /** Integer types */
  sealed trait Int extends Type {
    override def isInt = true
  }

  /** Primitive types */
  sealed trait Primitive extends Type {
    override def isPrimitive = true
    def bitWidth: scala.Int
  }

  /** Primitive integer types */
  case class PrimitiveInt(kind: PrimitiveInt.Kind)
    extends Type with Primitive with Int
  {
    override def getDefaultValue = Some(Value.PrimitiveInt(0, kind))
    override def isDisplayable = true
    override def toString = kind match {
      case PrimitiveInt.I8 => "I8"
      case PrimitiveInt.I16 => "I16"
      case PrimitiveInt.I32 => "I32"
      case PrimitiveInt.I64 => "I64"
      case PrimitiveInt.U8 => "U8"
      case PrimitiveInt.U16 => "U16"
      case PrimitiveInt.U32 => "U32"
      case PrimitiveInt.U64 => "U64"
    }
    override def bitWidth = kind match {
      case PrimitiveInt.I8 => 8
      case PrimitiveInt.I16 => 16
      case PrimitiveInt.I32 => 32
      case PrimitiveInt.I64 => 64
      case PrimitiveInt.U8 => 8
      case PrimitiveInt.U16 => 16
      case PrimitiveInt.U32 => 32
      case PrimitiveInt.U64 => 64
    }
    def signedness: PrimitiveInt.Signedness = kind match {
      case PrimitiveInt.I8 => PrimitiveInt.Signed
      case PrimitiveInt.I16 => PrimitiveInt.Signed
      case PrimitiveInt.I32 => PrimitiveInt.Signed
      case PrimitiveInt.I64 => PrimitiveInt.Signed
      case PrimitiveInt.U8 => PrimitiveInt.Unsigned
      case PrimitiveInt.U16 => PrimitiveInt.Unsigned
      case PrimitiveInt.U32 => PrimitiveInt.Unsigned
      case PrimitiveInt.U64 => PrimitiveInt.Unsigned
    }
    def minValue: BigInt = signedness match {
      case PrimitiveInt.Signed => -(BigInt(1) << (bitWidth - 1))
      case PrimitiveInt.Unsigned => BigInt(0)
    }
    def maxValue: BigInt = signedness match {
      case PrimitiveInt.Signed => (BigInt(1) << (bitWidth - 1)) - 1
      case PrimitiveInt.Unsigned => (BigInt(1) << bitWidth) - 1
    }
    def isValidValue(v: BigInt) = v >= minValue && v <= maxValue
  }

  object PrimitiveInt {
    sealed trait Kind
    case object I8 extends Kind
    case object I16 extends Kind
    case object I32 extends Kind
    case object I64 extends Kind
    case object U8 extends Kind
    case object U16 extends Kind
    case object U32 extends Kind
    case object U64 extends Kind
    sealed trait Signedness
    case object Signed extends Signedness
    case object Unsigned extends Signedness
  }

  val I8: PrimitiveInt = PrimitiveInt(PrimitiveInt.I8)
  val I16: PrimitiveInt = PrimitiveInt(PrimitiveInt.I16)
  val I32: PrimitiveInt = PrimitiveInt(PrimitiveInt.I32)
  val I64: PrimitiveInt = PrimitiveInt(PrimitiveInt.I64)
  val U8: PrimitiveInt = PrimitiveInt(PrimitiveInt.U8)
  val U16: PrimitiveInt = PrimitiveInt(PrimitiveInt.U16)
  val U32: PrimitiveInt = PrimitiveInt(PrimitiveInt.U32)
  val U64: PrimitiveInt = PrimitiveInt(PrimitiveInt.U64)

  /** Floating-point types */
  case class Float(kind: Float.Kind) extends Type with Primitive {
    override def getDefaultValue = Some(Value.Float(0, kind))
    override def isFloat = true
    override def isDisplayable = true
    override def toString = kind match {
      case Float.F32 => "F32"
      case Float.F64 => "F64"
    }
    override def bitWidth = kind match {
      case Float.F32 => 32
      case Float.F64 => 64
    }
  }

  val F32: Float = Float(Float.F32)
  val F64: Float = Float(Float.F64)

  object Float {
    sealed trait Kind
    case object F32 extends Kind
    case object F64 extends Kind
  }

  /** The Boolean type */
  case object Boolean extends Type with Primitive {
    override def bitWidth = 1
    override def getDefaultValue = Some(Value.Boolean(false))
    override def toString = "bool"
    override def isPromotableToArray = true
    override def isDisplayable = true
  }

  /** The type of a string */
  case class String(size: Option[AstNode[Ast.Expr]]) extends Type {
    override def getDefaultValue = Some(Value.String(""))
    override def toString = "string"
    override def isPromotableToArray = true
    override def isDisplayable = true
  }

  object String {

    def isValidSize(size: BigInt) = size >= 0 && size <= Int.MaxValue

  }

  /** The type of arbitrary-width integers */
  case object Integer extends Type with Int {
    override def getDefaultValue = Some(Value.Integer(0))
    override def toString = "Integer"
  }

  /** An abstract type */
  case class AbsType(
    /** The AST node giving the definition */
    node: Ast.Annotated[AstNode[Ast.DefAbsType]]
  ) extends Type {
    override def getDefaultValue = Some(Value.AbsType(this))
    override def getDefSymbol = Some(Symbol.AbsType(node))
    override def toString = node._2.data.name
  }

  /** An alias type */
  case class AliasType(
    /** The AST node giving the definition */
    node: Ast.Annotated[AstNode[Ast.DefAliasType]],
    /** Type that this typedef points to */
    aliasType: Type
  ) extends Type {
    override def getDefaultValue = aliasType.getDefaultValue
    override def getDefSymbol = Some(Symbol.AliasType(node))
    override def toString = node._2.data.name
    override def isCanonical = false
    override def isDisplayable = getUnderlyingType.isDisplayable
    override def getUnderlyingType = aliasType.getUnderlyingType
    override def isConvertibleToNumeric = getUnderlyingType.isConvertibleToNumeric
  }

  /** A named array type */
  case class Array(
    /** The AST node giving the definition */
    node: Ast.Annotated[AstNode[Ast.DefArray]],
    /** The structurally equivalent anonymous array */
    anonArray: AnonArray,
    /** The specified default value, if any */
    default: Option[Value.Array] = None,
    /** The specified format, if any */
    format: Option[Format] = None,
  ) extends Type {
    override def getDefaultValue: Option[Value.Array] = default
    /** Set the size */
    def setSize(size: Array.Size): Array = this.copy(anonArray = anonArray.setSize(size))
    override def getArraySize = anonArray.getArraySize
    override def getDefSymbol = Some(Symbol.Array(node))
    override def hasNumericMembers = anonArray.hasNumericMembers
    override def isDisplayable = anonArray.eltType.isDisplayable
    override def toString = "array " ++ node._2.data.name
  }

  object Array {

    type Size = scala.Int

    /** Check whether two array sizes match */
    def sizesMatch(size1: Option[Size], size2: Option[Size]): Boolean =
      (size1, size2) match {
        case (None, _) => true
        case (_, None) => true
        case (Some(n1), Some(n2)) => n1 == n2
      }

    /** Compute a common array size */
    def commonSize(size1: Option[Size], size2: Option[Size]): Option[Size] =
      (size1, size2) match {
        case (Some(n1), Some(n2)) => if (n1 == n2) Some(n1) else None
        case _ => None
      }

  }

  /** An enum type */
  case class Enum(
    /** The AST node giving the definition */
    node: Ast.Annotated[AstNode[Ast.DefEnum]],
    /** The representation type */
    repType: Type.PrimitiveInt,
    /** The default value */
    default: Option[Value.EnumConstant] = None
  ) extends Type {
    override def getDefaultValue: Option[Value.EnumConstant] = default
    override def getDefSymbol = Some(Symbol.Enum(node))
    override def isConvertibleToNumeric = true
    override def isPromotableToArray = true
    override def isDisplayable = true
    override def toString = "enum " ++ node._2.data.name
  }

  /** A named struct type */
  case class Struct(
    /** The AST node giving the definition */
    node: Ast.Annotated[AstNode[Ast.DefStruct]],
    /** The structurally equivalent anonymous struct type */
    anonStruct: AnonStruct,
    /** The default value */
    default: Option[Value.Struct] = None,
    /** The member sizes */
    sizes: Struct.Sizes = Map(),
    /** The member formats */
    formats: Struct.Formats = Map(),
  ) extends Type {
    override def getDefaultValue: Option[Value.Struct] = default
    override def getDefSymbol = Some(Symbol.Struct(node))
    override def hasNumericMembers = anonStruct.hasNumericMembers
    override def isDisplayable = anonStruct.members.values.forall(_.isDisplayable)
    override def toString = "struct " ++ node._2.data.name
  }

  object Struct {

    type Member = (Name.Unqualified, Type)

    type Members = Map[Name.Unqualified, Type]

    type Formats = Map[Name.Unqualified, Format]

    type Sizes = Map[Name.Unqualified, scala.Int]

    /** Resolve a member map, generating a new member map */
    def resolveMembers (resolver: Member => Option[Member]) (members: Members):
    Option[Members] = {
      def helper(
        in: List[Member],
        out: Members
      ): Option[Members] =
        in match {
          case Nil => Some(out)
          case head :: tail => resolver(head) match {
            case Some(member) => helper(tail, out + member)
            case None => None
          }
        }
      helper(members.toList, Map())
    }

  }

  /** An anonymous array type */
  case class AnonArray(
    /** The array size */
    size: Option[Array.Size],
    /** The element type */
    eltType: Type
  ) extends Type {
    /** Set the size */
    def setSize(size: Array.Size): AnonArray = this.copy(size = Some(size))
    override def getDefaultValue: Option[Value.AnonArray] = for {
      size <- size
      elt <- eltType.getDefaultValue
    } yield {
      val elts = List.fill(size.toInt)(elt)
      Value.AnonArray(elts)
    }
    override def getArraySize = size
    override def hasNumericMembers = eltType.hasNumericMembers
    override def toString = size match {
      case Some(n) => "[" ++ n.toString ++ "] " ++ eltType.toString
      case None => "array of " ++ eltType.toString
    }
  }

  /** An anonymous struct type */
  case class AnonStruct(
    /** The members */
    members: Struct.Members
  ) extends Type {
    override def getDefaultValue: Option[Value.AnonStruct] = {
      def defaultMembers(
        in: List[Struct.Member],
        out: Value.Struct.Members
      ): Option[Value.Struct.Members] =
        in match {
          case Nil => Some(out)
          case (m -> t) :: tail => t.getDefaultValue match {
            case Some(v) => defaultMembers(tail, out + (m -> v))
            case None => None
          }
        }
      for (members <- defaultMembers(members.toList, Map()))
        yield Value.AnonStruct(members)
    }
    override def hasNumericMembers =
      members.values.forall(_.hasNumericMembers)
    override def toString = {
      def memberToString(member: Struct.Member) =
        member._1 ++ ": " ++ member._2.toString
      members.size match {
        case 0 => "{ }"
        case _ => "{ " ++ members.map(memberToString).mkString(", ") ++ " }"
      }
    }
  }

  /** A range type */
  case class Range(
    /** The base type */
    baseType: Type,
    /** The lower bound */
    lowerBound: Option[Range.Bound],
    /** The upper bound */
    upperBound: Option[Range.Bound]
  ) extends Type {

    /** The default value, computed according to the section Default Values
     *  in the chapter Types of the spec. The default value is the value of
     *  the range closest to zero.
     *  A bound whose value is not known is treated as no bound. */
    override def getDefaultValue: Option[Value] = {
      val lower = lowerBound.flatMap(boundValue)
      val upper = upperBound.flatMap(boundValue)
      baseType.getUnderlyingType match {
        case t @ PrimitiveInt(kind) =>
          def value(n: BigInt) = Value.PrimitiveInt(n, kind)
          def number(v: Option[Value]) = v.collect { case Value.PrimitiveInt(n, _) => n }
          def fromLower(n: BigInt) =
            if isValidValue(value(n)) || n == t.maxValue then n else n + 1
          def fromUpper(n: BigInt) =
            if isValidValue(value(n)) || n == t.minValue then n else n - 1
          val default =
            // Use zero if it is in the range
            if isValidValue(value(0)) then BigInt(0)
            else number(lower).filter(_ >= 0) match {
              // A lower bound that is not negative is closer to zero
              case Some(n) => fromLower(n)
              // Otherwise zero is above the range, and there is an upper bound
              case None => number(upper).map(fromUpper).getOrElse(
                throw InternalError(s"range type $this has no default value")
              )
            }
          Some(value(default))
        case t @ Float(kind) =>
          def value(d: Double) = Value.Float(d, kind)
          def number(v: Option[Value]) = v.collect { case Value.Float(d, _) => d }
          // The adjacent values of the base type
          def nextUp(d: Double) = kind match {
            case Float.F32 => Math.nextUp(d.toFloat).toDouble
            case Float.F64 => Math.nextUp(d)
          }
          def nextDown(d: Double) = kind match {
            case Float.F32 => Math.nextDown(d.toFloat).toDouble
            case Float.F64 => Math.nextDown(d)
          }
          def fromLower(d: Double) =
            if isValidValue(value(d)) || d.isNaN || d.isPosInfinity then d
            else nextUp(d)
          def fromUpper(d: Double) =
            if isValidValue(value(d)) || d.isNaN || d.isNegInfinity then d
            else nextDown(d)
          val default =
            // Use zero if it is in the range
            if isValidValue(value(0)) then 0.0
            else number(lower).filter(d => d.isNaN || d >= 0) match {
              // A lower bound that is NaN or not negative
              case Some(d) => fromLower(d)
              // Otherwise zero is above the range, and there is an upper bound
              case None => number(upper).map(fromUpper).getOrElse(
                throw InternalError(s"range type $this has no default value")
              )
            }
          Some(value(default))
        // The base type of a range type is a primitive numeric type
        case _ => baseType.getDefaultValue
      }
    }
    override def isConvertibleToNumeric = true
    override def isPromotableToArray = true
    override def isDisplayable = true
    override def toString =
      val baseTypeString = baseType.toString
      val lowerString = lowerBound.map(_.lowerString).getOrElse("(--")
      val upperString = upperBound.map(_.upperString).getOrElse("--)")
      s"$baseTypeString in $lowerString, $upperString"

    /** Is v a valid value of the range type, according to the section Range
     *  Types in the chapter Types of the spec?
     *  A bound whose value is not known is treated as no bound. */
    def isValidValue(v: Value): scala.Boolean = {
      /** Compare v to w. None means that the values are unordered. */
      def compareTo(w: Value): Option[scala.Int] = (v, w) match {
        case (Value.PrimitiveInt(n1, _), Value.PrimitiveInt(n2, _)) =>
          Some(n1.compare(n2))
        // Use the IEEE comparison: -0.0 equals +0.0, and NaN is unordered
        case (Value.Float(d1, _), Value.Float(d2, _)) =>
          if d1 < d2 then Some(-1)
          else if d1 > d2 then Some(1)
          else if d1 == d2 then Some(0)
          else None
        case _ => None
      }
      /** Check v against a bound. sign is 1 for a lower bound and -1 for an
       *  upper bound. */
      def satisfies(sign: scala.Int)(bound: Range.Bound) =
        boundValue(bound) match {
          case Some(w) => compareTo(w).exists(c =>
            c * sign > 0 ||
            (c == 0 && bound.kind == Ast.TypeNameRange.BoundKind.INCLUSIVE)
          )
          case None => true
        }
      areIdentical(v.getType, baseType.getUnderlyingType) &&
      lowerBound.forall(satisfies(1)) &&
      upperBound.forall(satisfies(-1))
    }

    /** The value of a bound converted to the base type, if it is known.
     *  A known bound value that cannot be converted to the base type makes
     *  the range type malformed. The type checker must report an error for
     *  such a bound before it constructs the type, so it is an internal
     *  error if we get here. */
    private def boundValue(bound: Range.Bound): Option[Value] =
      bound.valueOpt.map(v =>
        v.convertToType(baseType).getOrElse(
          throw InternalError(
            s"cannot convert range bound $v to base type $baseType"
          )
        )
      )

    // Check the bounds when the type is constructed, so that a malformed
    // range type can never exist
    lowerBound.foreach(boundValue)
    upperBound.foreach(boundValue)

  }

  object Range {

    type BoundKind = Ast.TypeNameRange.BoundKind

    /** A range bound */
    case class Bound(
      /** The kind of the bound */
      kind: BoundKind,
      /** The expression defining the bound */
      node: AstNode[Ast.Expr],
      /** The value of the expression, if known */
      valueOpt: Option[Value]
    ) {
      def valueOptString = valueOpt.map(_.toString).getOrElse("?")
      def lowerString = kind match
        case Ast.TypeNameRange.BoundKind.INCLUSIVE => s"[$valueOptString"
        case Ast.TypeNameRange.BoundKind.EXCLUSIVE => s"($valueOptString"
      def upperString = kind match
        case Ast.TypeNameRange.BoundKind.INCLUSIVE => s"$valueOptString]"
        case Ast.TypeNameRange.BoundKind.EXCLUSIVE => s"$valueOptString)"
    }

  }

  /** Check for type identity */
  def areIdentical(t1: Type, t2: Type): Boolean = {
    val pair = (t1, t2)

    def numeric = pair match {
      case (PrimitiveInt(kind1), PrimitiveInt(kind2)) => kind1 == kind2
      case (Float(kind1), Float(kind2)) => kind1 == kind2
      case (Integer, Integer) => true
      case _ => false
    }
    def boolean = pair match {
      case (Boolean -> Boolean) => true
      case _ => false
    }
    def sameDef = (t1.getDefNodeId, t2.getDefNodeId) match {
      case (Some(id1), Some(id2)) => id1 == id2
      case _ => false
    }
    numeric ||
    boolean ||
    sameDef
  }

  /** Check for type convertibility */
  def mayBeConverted(aliasPair: (Type, Type)): Boolean = {
    val pair = (aliasPair._1.getUnderlyingType, aliasPair._2.getUnderlyingType)
    val t1 -> t2 = pair

    assert(t1.isCanonical)
    assert(t2.isCanonical)

    def numeric = t1.isConvertibleToNumeric && t2.isNumeric
    def string = pair match {
      case (String(_) -> String(_)) => true
      case _ => false
    }
    def array = pair match {
      case Array(_, anonArray1, _, _) -> _ => anonArray1.isConvertibleTo(t2)
      case _ -> Array(_, anonArray2, _, _) => t1.isConvertibleTo(anonArray2)
      case AnonArray(size1, eltType1) -> AnonArray(size2, eltType2) =>
        Array.sizesMatch(size1, size2) &&
        eltType1.isConvertibleTo(eltType2)
      case _ -> AnonArray(_, eltType2) =>
        t1.isPromotableToArray && t1.isConvertibleTo(eltType2)
      case _ => false
    }
    def struct = {
      def memberExistsIn (members: Struct.Members) (member: Struct.Member): Boolean =
        members.get(member._1) match {
          case Some(t) => member._2.isConvertibleTo(t)
          case None => false
        }
      pair match {
        case Struct(_, anonStruct1, _, _, _) -> _ =>
          anonStruct1.isConvertibleTo(t2)
        case _ -> Struct(_, anonStruct2, _, _, _) =>
          t1.isConvertibleTo(anonStruct2)
        case AnonStruct(members1) -> AnonStruct(members2) =>
          members1.forall(memberExistsIn(members2))
        case _ -> AnonStruct(members2) =>
          t1.isPromotableToStruct &&
          members2.values.forall(t1.isConvertibleTo(_))
        case _ => false
      }
    }
    // Replace each range type with its base type
    def range = pair match {
      case Range(baseType1, _, _) -> _ => mayBeConverted(baseType1 -> t2)
      case _ -> Range(baseType2, _, _) => mayBeConverted(t1 -> baseType2)
      case _ => false
    }
    areIdentical(t1, t2) ||
    numeric ||
    string ||
    array ||
    struct ||
    range
  }
  /** Compute the common type for a pair of types */
  def commonType(t1: Type, t2: Type): Option[Type] = {
    val pair = (t1, t2)
    type Rule = () => Option[Type]
    def selectFirstMatchIn(rules: List[Rule]): Option[Type] = rules match {
      case Nil => None
      case head :: tail => head() match {
        case t @ Some(_) => t
        case _ => selectFirstMatchIn(tail)
      }
    }
    def identical() = areIdentical(t1, t2) match {
      case true => Some(t1)
      case false => None
    }
    def alias() = {
      def lca(a: Type, b: Type): Option[Type] = {
        def getAncestors(t: Type, ancs: List[Type] = List()): List[Type] = {
          t match {
            case AliasType(_, parentType) =>
              getAncestors(parentType, t :: ancs)
            case _ =>
              t :: ancs
          }
        }

        // Reverse the ancestor list since `getAncestors` returns
        // the ancestors with the oldest ancestor first.
        val ancestorsOfA = getAncestors(a).reverse
        val ancestorsOfB = getAncestors(b).reverse

        // Traverse the ancestry of 'b' until we find a common ancestor with 'a'
        ancestorsOfB.find(bi => ancestorsOfA.find(ai => areIdentical(ai, bi)).isDefined)
      }

      // Apply this rule if either of t1 and t2 is an alias type
      if (!t1.isCanonical || !t2.isCanonical)
        lca(t1, t2) match {
          // If there is a least common ancestor, then use it
          case Some(c) => Some(c)
          // Otherwise use the common type of the undelrying types
          case None => commonType(t1.getUnderlyingType, t2.getUnderlyingType)
        }
      else None
    }
    def numeric() =
      if (t1.isFloat && t2.isNumeric) Some(Float(Float.F64))
      else if (t1.isNumeric && t2.isFloat) Some(Float(Float.F64))
      else if (t1.isNumeric && t2.isNumeric) Some(Integer)
      else None
    def string() = pair match {
      case (String(_), String(_)) => Some(String(None))
      case _ => None
    }
    def enumeration() = pair match {
      case (Enum(_, repType, _), _) => commonType(repType, t2)
      case (_, Enum(_, repType, _)) => commonType(t1, repType)
      case _ => None
    }
    def array() = {
      /** Handle the case of a single anonymous array in either position */
      def singleAnonArray(anonArray: AnonArray, other: Type) = {
        if (other.isPromotableToArray)
          for (eltType <- commonType(other, anonArray.eltType))
            yield AnonArray(anonArray.size, eltType)
        else None
      }
      pair match {
        case (_, Array(_, anonArray2, _, _)) =>
          commonType(t1, anonArray2)
        case (Array(_, anonArray1, _, _), _) =>
          commonType(anonArray1, t2)
        case (AnonArray(size1, eltType1), AnonArray(size2, eltType2)) =>
          if (Array.sizesMatch(size1, size2)) {
            val size = Array.commonSize(size1, size2)
            for (eltType <- commonType(eltType1, eltType2))
              yield AnonArray(size, eltType)
          }
          else None
        case _ -> (anonArray : AnonArray) =>
          singleAnonArray(anonArray, t1)
        case (anonArray : AnonArray) -> _ =>
          singleAnonArray(anonArray, t2)
        case _ => None
      }
    }
    def struct() = {
      /** Handle the case of two anonymous structs */
      def twoAnonStructs(members1: Struct.Members, members2: Struct.Members) = {
        /** Resolve a member of t1 against the corresponding member of t2, if it exists */
        def resolveT1Member(member: Struct.Member): Option[Struct.Member] = {
          val name1 -> ty1 = member
          members2.get(name1) match {
            case Some(ty2) =>
              for (ty <- commonType(ty1, ty2))
                yield (name1 -> ty)
            case None => Some(member)
          }
        }
        /** Resolve each member of t1 against the corresponding member of t2, if it exists */
        def resolveT1Members = Struct.resolveMembers (resolveT1Member)
        for (t1ResolvedMembers <- resolveT1Members(members1))
          yield {
            def pred(member: Struct.Member) = !members1.contains(member._1)
            val t2ResolvedMembers = members2.filter(pred)
            AnonStruct(t1ResolvedMembers ++ t2ResolvedMembers)
          }
      }
      /** Handle the case of a single anonymous struct in either position */
      def singleAnonStruct(members: Struct.Members, other: Type) = {
        if (other.isPromotableToStruct) {
          /** Resolve a member of t2 against t1 */
          def resolveMember(member: Struct.Member): Option[Struct.Member] =
            for (t <- commonType(other, member._2))
              yield (member._1 -> t)
          /** Resolve all members of t2 against t1 */
          def resolveMembers = Struct.resolveMembers (resolveMember)
          for (resolvedMembers <- resolveMembers(members))
            yield AnonStruct(resolvedMembers)
        }
        else None
      }
      pair match {
        case (_, Struct(_, anonStruct2, _, _, _)) =>
          commonType(t1, anonStruct2)
        case (Struct(_, anonStruct1, _, _, _), _) =>
          commonType(anonStruct1, t2)
        case AnonStruct(members1) -> AnonStruct(members2) =>
          twoAnonStructs(members1, members2)
        case _ -> AnonStruct(members) =>
          singleAnonStruct(members, t1)
        case AnonStruct(members) -> _ =>
          singleAnonStruct(members, t2)
        case _ => None
      }
    }
    // Replace each range type with its base type
    def range() = pair match {
      case (Range(baseType1, _, _), _) => commonType(baseType1, t2)
      case (_, Range(baseType2, _, _)) => commonType(t1, baseType2)
      case _ => None
    }
    val rules: List[Rule] = List(
      identical,
      alias,
      numeric,
      string,
      enumeration,
      array,
      struct,
      range
    )
    selectFirstMatchIn(rules)
  }

  /** Computes the serialized size of a type as an optional BigInt
   *  The result is an option because only displayable types have a serialized size
   *  Assumes that FinalizeTypeDefs has been run on analysis */
  object SerializedSize extends TypeVisitor {

    type In = Analysis

    type Out = Option[BigInt]

    override def default(a: Analysis, t: Type) = None

    override def aliasType(a: Analysis, t: Type.AliasType) =
      ty(a, t.getUnderlyingType)

    override def array(a: Analysis, t: Type.Array) = {
      val n = BigInt(t.getArraySize.get)
      for (eltSize <- ty(a, t.anonArray.eltType))
        yield n * eltSize
    }

    override def boolean(a: Analysis) = Some(1)

    override def enumeration(a: Analysis, t: Type.Enum) =
      ty(a, t.repType)

    override def float(a: Analysis, t: Type.Float) =
      t.kind match {
        case Type.Float.F32 => Some(4)
        case Type.Float.F64 => Some(8)
      }

    override def primitiveInt(a: Analysis, t: Type.PrimitiveInt) =
      t.kind match {
        case Type.PrimitiveInt.I8  | Type.PrimitiveInt.U8  => Some(1)
        case Type.PrimitiveInt.I16 | Type.PrimitiveInt.U16 => Some(2)
        case Type.PrimitiveInt.I32 | Type.PrimitiveInt.U32 => Some(4)
        case Type.PrimitiveInt.I64 | Type.PrimitiveInt.U64 => Some(8)
      }

    override def range(a: Analysis, t: Type.Range) =
      ty(a, t.baseType)

    override def string(a: Analysis, t: Type.String) = {
      for {
        lengthSize <- {
          val fwStoreSizeSymbol = a.frameworkDefinitions.typeMap("FwSizeStoreType")
          val storeSizeType = a.typeMap(fwStoreSizeSymbol.getNodeId)
          ty(a, storeSizeType)
        }
      } yield {
        // We have run FinalizeTypeDefs, so if t.size is present, then its
        // value must be convertible to Integer
        val dataSize = a.getBigIntValueUncheckedOpt(t.size) match {
          case Some(v) => v
          case _ =>
            val defaultStringSizeSymbol =
              a.frameworkDefinitions.constantMap("FW_FIXED_LENGTH_STRING_SIZE")
            val Value.Integer(value) =
              a.valueMap(defaultStringSizeSymbol.getNodeId).runtimeChecked
            value
        }
        lengthSize + dataSize
      }
    }

    override def struct(a: Analysis, t: Type.Struct) = {
      val sizes = t.sizes
      val members = t.anonStruct.members
      val initialValue: Option[BigInt] = Some(BigInt(0))
      members.foldLeft(initialValue) { (sizeOpt, entry) =>
        val (m -> t1) = entry
        (sizeOpt, ty(a, t1)) match {
          case (Some(s1), Some(s2)) =>
            Some(s1 + (s2 * sizes.getOrElse(m, 1)))
          case _ => None
        }
      }
    }

  }

}
