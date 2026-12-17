package fpp.compiler.test

import fpp.compiler.ast._
import fpp.compiler.analysis._
import fpp.compiler.util.InternalError
import org.scalatest.wordspec.AnyWordSpec

import Helpers._
import Type._
import Types._

class TypeSpec extends AnyWordSpec {

  "type identity" should {
    val identicalPairs = List(
      duplicate(defaultAbsType),
      duplicate(defaultArray),
      duplicate(defaultEnum),
      duplicate(defaultStruct),
      duplicate(defaultAliasType),
      duplicate(Boolean),
      duplicate(F32),
      duplicate(F64),
      duplicate(I16),
      duplicate(I32),
      duplicate(I64),
      duplicate(I8),
      duplicate(Integer),
      duplicate(U16),
      duplicate(U32),
      duplicate(U64),
      duplicate(U8),
    )
    val distinctPairs = List(
      (absType("T0", 0), absType("T1", 1)),
      (enumeration("E0", I32, 0), enumeration("E1", U32, 1)),
      (array("A0", AnonArray(None, I32), 0), array("A1", AnonArray(None, U32), 1)),
      (struct("S0", AnonStruct(Map()), 0), struct("S1", AnonStruct(Map()), 1)),
      (array("A", AnonArray(None, I32), 0), struct("S0", AnonStruct(Map()), 1)),
      (defaultAbsType, defaultEnum),
      (defaultArray, defaultStruct),
      (Boolean,String(None)),
      duplicate(String(None)),
      (F32,F64),
      (I8,U32),
      duplicate(AnonArray(None, I32)),
      duplicate(AnonStruct(Map())),
      (aliasType("TAliasU32", U32, 0), U32),
      (aliasType("AliasE", enumeration("E", I32, 0), 1), enumeration("E", I32, 0))
    )
    identicalPairs.foreach { 
      pair => s"hold for $pair" in 
      assert(areIdentical(pair._1, pair._2)) 
    }
    distinctPairs.foreach { 
      pair => s"not hold for $pair" in
      assert(!areIdentical(pair._1, pair._2)) 
    }
  }

  "type conversion" should {
    val allowedPairs = List(
      duplicate(I32),
      I32 -> F32,
      enumeration("E") -> I32,
      duplicate(AnonArray(None, I32)),
      duplicate(AnonArray(Some(3), I32)),
      AnonArray(Some(3), I32) -> AnonArray(Some(3), AnonArray(None, U32)),
      AnonArray(None, I32) -> AnonArray(Some(3), I32),
      AnonArray(Some(3), I32) -> AnonArray(None, I32),
      AnonArray(None, enumeration("E")) -> AnonArray(None, I32),
      array("A", AnonArray(None, I32)) -> AnonArray(None, U32),
      array("A0", AnonArray(None, I32), 0) -> array("A1", AnonArray(None, U32), 1),
      String(None) -> AnonArray(None, String(None)),
      enumeration("E") -> AnonArray(None, I32),
      AnonArray(Some(3), I32) -> AnonArray(Some(3), AnonArray(Some(3), I32)),
      duplicate(AnonStruct(Map("x" -> I32))),
      AnonStruct(Map("x" -> I32)) -> AnonStruct(Map("x" -> AnonArray(None, I32))),
      AnonStruct(Map("x" -> I32)) -> AnonStruct(Map("x" -> I32, "y" -> I32)),
      struct("S", AnonStruct(Map("x" -> I32))) -> AnonStruct(Map("x" -> I32)),
      struct("S0", AnonStruct(Map("x" -> I32)), 0) -> struct("S1", AnonStruct(Map("x" -> I32)), 1),
      String(None) -> AnonStruct(Map("x" -> String(None))),
      AnonStruct(Map("x" -> I32)) -> AnonStruct(Map("x" -> AnonStruct(Map("y" -> I32)))),
      duplicate(defaultAliasType),
      enumeration("E", I32, 0) -> aliasType("AliasE", enumeration("E", I32, 0), 1),
      aliasType("AliasE", enumeration("E", I32, 0), 1) -> enumeration("E", I32, 0),
      aliasType("AliasE", enumeration("E", I32, 0), 1) -> I32,
      defaultAliasType -> defaultAbsType,
      aliasType("AliasU32", U32, 0) -> U32,
      U32 -> aliasType("AliasU32", U32, 0),
    )
    val disallowedPairs = List(
      String(None) -> Boolean,
      I32 -> enumeration("E"),
      AnonArray(None, I32) -> AnonArray(None, enumeration("E")),
      AnonArray(Some(3), I32) -> AnonArray(Some(4), I32),
      array("A", AnonArray(None, I32)) -> AnonArray(None, String(None)),
      array("A0", AnonArray(None, I32), 0) -> array("A1", AnonArray(None, String(None)), 1),
      String(None) -> AnonArray(None, I32),
      AnonStruct(Map("x" -> I32)) -> AnonStruct(Map("x" -> String(None))),
      AnonStruct(Map("x" -> I32)) -> AnonStruct(Map("y" -> I32)),
      struct("S", AnonStruct(Map("x" -> I32))) -> AnonStruct(Map("x" -> String(None))),
      struct("S0", AnonStruct(Map("x" -> I32)), 0) -> struct("S1", AnonStruct(Map("x" -> String(None))), 1),
      String(None) -> AnonStruct(Map("x" -> I32)),
      AnonArray(None, I32) -> AnonStruct(Map()),
      AnonStruct(Map()) -> AnonArray(None, I32),
      I32 -> aliasType("AliasE", enumeration("E")),
      struct("S", AnonStruct(Map("x" -> I32))) -> aliasType("U32Alias", enumeration("E", U16, 1), 2),
    )
    allowedPairs.foreach { 
      pair => s"allow ${pair._1} -> ${pair._2}" in
      assert(mayBeConverted(pair)) 
    }
    disallowedPairs.foreach { 
      pair => s"not allow ${pair._1} -> ${pair._2}" in 
      assert(!mayBeConverted(pair)) 
    }
  }

  "common types" should {
    def commonTypeOfPair(pair: (Type, Type)) = commonType(pair._1, pair._2)
    val allowedPairs = List(
      duplicate(I32) -> I32,
      duplicate(defaultAbsType) -> defaultAbsType,
      duplicate(defaultArray) -> defaultArray,
      duplicate(defaultEnum) -> defaultEnum,
      duplicate(defaultStruct) -> defaultStruct,
      (I32, I8) -> Integer,
      (F32, F64) -> F64,
      (I32, F64) -> F64,
      (F64, I32) -> F64,
      // Enums
      (enumeration("E", I32), I32) -> I32,
      (enumeration("E", I32), F64) -> F64,
      (I32, enumeration("E", I32)) -> I32,
      (F64, enumeration("E", I32)) -> F64,
      (enumeration("E0", I32, 0), enumeration("E1", I32, 1)) -> I32,
      (enumeration("E0", I32, 0), enumeration("E1", I8, 1)) -> Integer,
      // Arrays
      (AnonArray(Some(3), I32), AnonArray(Some(3), I8)) -> AnonArray(Some(3), Integer),
      (Integer, AnonArray(Some(3), Integer)) -> AnonArray(Some(3), Integer),
      (AnonArray(Some(3), Integer), Integer) -> AnonArray(Some(3), Integer),
      (AnonArray(Some(3), Integer), AnonArray(Some(3), AnonArray(Some(4), Integer))) -> 
        AnonArray(Some(3), AnonArray(Some(4), Integer)),
      (array("A0", AnonArray(Some(3), I32), 0), array("A1", AnonArray(Some(3), I8), 1)) -> 
        AnonArray(Some(3), Integer),
      (AnonArray(Some(3), I32), array("A1", AnonArray(Some(3), I8), 1)) -> 
        AnonArray(Some(3), Integer),
      (array("A0", AnonArray(Some(3), I32), 0), AnonArray(Some(3), I8)) -> 
        AnonArray(Some(3), Integer),
      // Structs
      (AnonStruct(Map("x" -> I32)), AnonStruct(Map("x" -> I32))) -> 
        AnonStruct(Map("x" -> I32)),
      (AnonStruct(Map("x" -> I32)), AnonStruct(Map("x" -> I8))) -> 
        AnonStruct(Map("x" -> Integer)),
      (AnonStruct(Map("x" -> I32)), AnonStruct(Map("y" -> I8))) -> 
        AnonStruct(Map("x" -> I32, "y" -> I8)),
      (AnonStruct(Map("x" -> I32)), AnonStruct(Map("x" -> I8, "y" -> I8))) -> 
        AnonStruct(Map("x" -> Integer, "y" -> I8)),
      (Integer, AnonStruct(Map("x" -> Integer))) -> AnonStruct(Map("x" -> Integer)),
      (AnonStruct(Map("x" -> Integer)), Integer) -> AnonStruct(Map("x" -> Integer)),
      (AnonStruct(Map("x" -> I32)), AnonStruct(Map("x" -> AnonStruct(Map("x" -> I8))))) -> 
        AnonStruct(Map("x" -> AnonStruct(Map("x" -> Integer)))),
      (struct("S0", AnonStruct(Map("x" -> I32)), 0), struct("A1", AnonStruct(Map("x" -> I8)), 1)) ->
        AnonStruct(Map("x" -> Integer)),
      (AnonStruct(Map("x" -> I32)), struct("A1", AnonStruct(Map("x" -> I8)), 1)) ->
        AnonStruct(Map("x" -> Integer)),
      (struct("S0", AnonStruct(Map("x" -> I32)), 0), AnonStruct(Map("x" -> I8))) ->
        AnonStruct(Map("x" -> Integer)),
      // (enum E, type E1 = E) -> E
      (enumeration("E", I32), aliasType("E1", enumeration("E"), 1)) -> enumeration("E"),
      // Simple common underlying type
      (aliasType("E1", enumeration("E"), 1), aliasType("E2", enumeration("E"), 2)) -> enumeration("E"),
      // Common ancestor #1
      (
        aliasType("E3", aliasType("E1", enumeration("E"), 2), 4),
        aliasType("E2", aliasType("E1", enumeration("E"), 2), 5),
      ) -> aliasType("E1", enumeration("E"), 2),
      // Common ancestor #2
      (
        aliasType("E2", aliasType("E1", enumeration("E"), 2), 5),
        aliasType("E4", aliasType("E3", aliasType("E1", enumeration("E"), 2), 4), 6),
      ) -> aliasType("E1", enumeration("E"), 2),
      // No common ancestor
      // Compute using the underlying type
      (
        aliasType("A1", enumeration("E0", I32, 0), 3),
        aliasType("A2", enumeration("E1", I32, 1), 4)
      ) -> I32
    )
    val disallowedPairs = List(
      (String(None), Boolean),
      (AnonArray(None, I32), AnonStruct(Map())),
      (AnonStruct(Map()), AnonArray(None, I32)),
      (AnonArray(Some(3), I32), AnonArray(Some(4), I8)),
      (AnonArray(Some(3), I32), AnonArray(Some(3), String(None))),
      (String(None), AnonArray(Some(3), Integer)),
      (AnonArray(Some(3), Integer), String(None)),
      (AnonArray(Some(4), Integer), AnonArray(Some(3), AnonArray(Some(4), Integer))),
      (AnonStruct(Map("x" -> Integer)), AnonStruct(Map("x" -> String(None)))),
      (String(None), AnonStruct(Map("x" -> Integer))),
      (AnonStruct(Map("x" -> Integer)), String(None)),
      (defaultArray, defaultStruct),
      (defaultStruct, defaultArray),
      (defaultArray, AnonStruct(Map())),
      (AnonStruct(Map()), defaultArray),
      (defaultStruct, AnonArray(None, I32)),
      (AnonArray(None,I32), defaultStruct),
    )
    allowedPairs.foreach { 
      pair => s"resolve ${pair._1} to ${pair._2}" in 
      assert(commonTypeOfPair(pair._1) == Some(pair._2)) 
    }
    disallowedPairs.foreach { 
      pair => s"not resolve ${pair}" in 
      assert(commonTypeOfPair(pair) == None) 
    }
  }

  "range types" should {
    import Ast.TypeNameRange.BoundKind.{EXCLUSIVE, INCLUSIVE}
    def u8(n: BigInt) = Value.PrimitiveInt(n, PrimitiveInt.U8)
    def i8(n: BigInt) = Value.PrimitiveInt(n, PrimitiveInt.I8)
    def f32(d: Double) = Value.Float(d, Float.F32)
    def f64(d: Double) = Value.Float(d, Float.F64)
    def incl(v: Value) = Some(INCLUSIVE -> Some(v))
    def excl(v: Value) = Some(EXCLUSIVE -> Some(v))
    // A bound whose value is not known yet
    def unknown = Some(INCLUSIVE -> None)
    val none = None
    // A base type, a lower bound, and an upper bound for constructing a range
    type RangeCase = (Type, Option[BoundSpec], Option[BoundSpec])

    // U8 in [2, 10]
    val u8Incl = range(U8, incl(u8(2)), incl(u8(10)))
    // U8 in (2, 10)
    val u8Excl = range(U8, excl(u8(2)), excl(u8(10)))
    // F64 in [--, 10.5)
    val f64Upper = range(F64, none, excl(f64(10.5)))

    "print bounds" in {
      assert(u8Incl.toString == "U8 in [2: U8, 10: U8]")
      assert(u8Excl.toString == "U8 in (2: U8, 10: U8)")
      assert(range(U8, none, none).toString == "U8 in (--, --)")
      assert(range(U8, unknown, unknown).toString == "U8 in [?, ?]")
    }

    "reject bounds that cannot be converted to the base type" should {
      // A malformed range type must never be constructed, so this is an
      // internal error, not a recoverable one
      val cases: List[RangeCase] = List(
        // Out of range for the base type
        (U8, incl(Value.Integer(256)), none),
        (U8, none, incl(Value.Integer(256))),
        (U8, incl(Value.Integer(-1)), none),
        (U8, excl(u8(1)), incl(i8(-1))),
        // Not finite for an integer base type
        (U8, incl(f64(Double.NaN)), none),
        (U8, none, incl(f64(Double.PositiveInfinity))),
        // Too large for the base type
        (F32, incl(f64(1e40)), none),
        (F32, none, excl(f64(-1e40))),
        (F64, incl(Value.Integer(BigInt(1) << 1024)), none),
        // Not a number
        (U8, incl(Value.Boolean(true)), none),
        (U8, none, incl(Value.String("abc"))),
      )
      cases.foreach {
        (baseType, lower, upper) => s"throw for $baseType with bounds $lower and $upper" in {
          assertThrows[InternalError](range(baseType, lower, upper))
        }
      }
    }

    "accept bounds that can be converted to the base type" should {
      val cases: List[RangeCase] = List(
        // An Integer bound has not been converted yet
        (U8, incl(Value.Integer(0)), incl(Value.Integer(255))),
        (I8, incl(Value.Integer(-128)), excl(Value.Integer(127))),
        // A value of another numeric type converts
        (U8, incl(u8(1)), incl(Value.PrimitiveInt(10, PrimitiveInt.U32))),
        (F32, incl(Value.Integer(1)), incl(f64(10.5))),
        (F64, incl(u8(1)), none),
        // Rounding to the base type is not an error
        (F32, incl(f64(0.1)), none),
        // Truncation toward zero is not an error
        (U8, incl(f64(0.5)), incl(f64(10.5))),
        // Infinite and NaN bounds of a floating-point base type
        (F32, none, incl(f64(Double.PositiveInfinity))),
        (F64, incl(f64(Double.NaN)), none),
        // Bounds whose values are not known are not checked
        (U8, unknown, unknown),
        (U8, none, none),
      )
      cases.foreach {
        (baseType, lower, upper) => s"construct $baseType with bounds $lower and $upper" in {
          assert(range(baseType, lower, upper).baseType == baseType)
        }
      }
    }

    "check valid values" should {
      val cases: List[(Range, Value, scala.Boolean)] = List(
        // Inclusive and exclusive integer bounds
        (u8Incl, u8(2), true),
        (u8Incl, u8(10), true),
        (u8Incl, u8(1), false),
        (u8Incl, u8(11), false),
        (u8Excl, u8(2), false),
        (u8Excl, u8(3), true),
        (u8Excl, u8(9), true),
        (u8Excl, u8(10), false),
        // No bounds, and bounds whose values are not known
        (range(U8, none, none), u8(0), true),
        (range(U8, none, none), u8(255), true),
        (range(U8, unknown, unknown), u8(255), true),
        // A value of another type is not a value of the range type
        (u8Incl, i8(5), false),
        (u8Incl, Value.Integer(5), false),
        // Floating-point bounds
        (f64Upper, f64(10.5), false),
        (f64Upper, f64(Math.nextDown(10.5)), true),
        (f64Upper, f64(Double.NegativeInfinity), true),
        (f64Upper, f64(Double.NaN), false),
        (range(F64, none, none), f64(Double.NaN), true),
        (range(F64, incl(f64(0)), none), f64(-0.0), true),
        (range(F64, excl(f64(0)), none), f64(-0.0), false),
        // A NaN bound is never satisfied
        (range(F64, incl(f64(Double.NaN)), none), f64(0), false),
        (range(F64, none, incl(f64(Double.NaN))), f64(0), false),
        // Infinite bounds
        (range(F64, none, excl(f64(Double.PositiveInfinity))), f64(Double.MaxValue), true),
        (range(F64, none, excl(f64(Double.PositiveInfinity))), f64(Double.PositiveInfinity), false),
      )
      cases.foreach {
        (t, v, expected) => s"evaluate $v in $t to $expected" in
        assert(t.isValidValue(v) == expected)
      }
    }

    "compute default values" should {
      val cases: List[(Range, Value)] = List(
        // Integer: zero, if it is in the range
        (range(U8, none, none), u8(0)),
        (range(U8, unknown, unknown), u8(0)),
        (range(U8, none, incl(u8(10))), u8(0)),
        (range(U8, none, excl(u8(10))), u8(0)),
        (range(I8, incl(i8(-10)), incl(i8(10))), i8(0)),
        (range(I8, excl(i8(-1)), excl(i8(1))), i8(0)),
        // Integer: otherwise a lower bound that is not negative
        (u8Incl, u8(2)),
        (u8Excl, u8(3)),
        (range(U8, excl(u8(0)), none), u8(1)),
        (range(I8, excl(i8(0)), incl(i8(5))), i8(1)),
        // Integer: otherwise the upper bound, since zero is above the range
        (range(I8, none, incl(i8(-10))), i8(-10)),
        (range(I8, none, excl(i8(-10))), i8(-11)),
        (range(I8, incl(i8(-5)), incl(i8(-1))), i8(-1)),
        (range(I8, incl(i8(-5)), excl(i8(-1))), i8(-2)),
        (range(I8, none, excl(i8(0))), i8(-1)),
        // An exclusive bound at the end of the base type stays in the base type
        (range(U8, excl(u8(255)), none), u8(255)),
        (range(U8, none, excl(u8(0))), u8(0)),
        (range(I8, excl(i8(127)), none), i8(127)),
        (range(I8, none, excl(i8(-128))), i8(-128)),
        // An empty integer range has a default value outside the range
        (range(U8, incl(u8(2)), incl(u8(1))), u8(3)),
        (range(I8, incl(i8(-1)), incl(i8(-2))), i8(-3)),
        // Floating point: zero, if it is in the range
        (range(F64, none, none), f64(0)),
        (f64Upper, f64(0)),
        (range(F32, none, excl(f32(10.5))), f32(0)),
        (range(F64, excl(f64(Double.NegativeInfinity)), none), f64(0)),
        (range(F64, incl(f64(-1.5)), incl(f64(1.5))), f64(0)),
        // Negative zero is equal to zero, so it does not exclude zero
        (range(F64, incl(f64(-0.0)), none), f64(0)),
        (range(F64, none, incl(f64(-0.0))), f64(0)),
        // Floating point: otherwise a lower bound that is not negative
        (range(F64, incl(f64(1.5)), none), f64(1.5)),
        (range(F64, excl(f64(1.5)), none), f64(Math.nextUp(1.5))),
        (range(F32, excl(f32(1.5)), none), f32(Math.nextUp(1.5f).toDouble)),
        (range(F32, excl(f32(0)), none), f32(java.lang.Float.MIN_VALUE.toDouble)),
        (range(F64, excl(f64(-0.0)), none), f64(java.lang.Double.MIN_VALUE)),
        (range(F64, excl(f64(Double.PositiveInfinity)), none), f64(Double.PositiveInfinity)),
        // Floating point: otherwise the upper bound, since zero is above the range
        (range(F64, none, incl(f64(-10.5))), f64(-10.5)),
        (range(F64, none, excl(f64(-10.5))), f64(Math.nextDown(-10.5))),
        (range(F32, none, excl(f32(-10.5))), f32(Math.nextDown(-10.5f).toDouble)),
        (range(F64, none, excl(f64(0))), f64(-java.lang.Double.MIN_VALUE)),
        (range(F64, none, excl(f64(-0.0))), f64(-java.lang.Double.MIN_VALUE)),
        (range(F64, incl(f64(-5)), incl(f64(-1))), f64(-1)),
        (range(F64, none, excl(f64(Double.NegativeInfinity))), f64(Double.NegativeInfinity)),
      )
      cases.foreach {
        (t, v) => s"compute default value $v for $t" in
        assert(t.getDefaultValue == Some(v))
      }
      // NaN is not equal to itself, so check NaN results separately
      def isNaN(t: Range) =
        t.getDefaultValue.collect { case Value.Float(d, _) => d.isNaN } == Some(true)
      "compute default value NaN for a NaN lower bound" in {
        assert(isNaN(range(F64, excl(f64(Double.NaN)), none)))
      }
      // A NaN lower bound with no upper bound uses the lower bound, so that
      // the range is reported invalid
      "compute default value NaN for an inclusive NaN lower bound and no upper bound" in {
        assert(isNaN(range(F64, incl(f64(Double.NaN)), none)))
      }
      "compute default value NaN for a NaN upper bound" in {
        assert(isNaN(range(F64, none, incl(f64(Double.NaN)))))
      }
      // A NaN lower bound with a negative upper bound uses the lower bound
      "compute default value NaN for a NaN lower bound and a negative upper bound" in {
        assert(isNaN(range(F64, incl(f64(Double.NaN)), incl(f64(-1)))))
      }
      // The default value is a value of the range if and only if the range
      // type is valid
      "compute a default value outside the range for an empty range" in {
        val t = range(F64, excl(f64(-1)), excl(f64(-1)))
        assert(t.getDefaultValue == Some(f64(Math.nextDown(-1.0))))
        assert(!t.getDefaultValue.exists(t.isValidValue))
      }
    }

    "replace range types with base types for conversion" should {
      val allowedPairs = List(
        u8Incl -> U8,
        U8 -> u8Incl,
        u8Incl -> F32,
        Integer -> u8Incl,
        F64 -> f64Upper,
        u8Incl -> u8Excl,
        u8Incl -> AnonArray(Some(3), U8),
        AnonArray(Some(3), u8Incl) -> AnonArray(Some(3), U32),
        u8Incl -> AnonStruct(Map("x" -> U32)),
        enumeration("E") -> u8Incl,
      )
      val disallowedPairs = List(
        u8Incl -> String(None),
        String(None) -> u8Incl,
        Boolean -> u8Incl,
        u8Incl -> enumeration("E"),
      )
      allowedPairs.foreach {
        pair => s"allow ${pair._1} -> ${pair._2}" in
        assert(mayBeConverted(pair))
      }
      disallowedPairs.foreach {
        pair => s"not allow ${pair._1} -> ${pair._2}" in
        assert(!mayBeConverted(pair))
      }
    }

    "replace range types with base types for common types" should {
      val allowedPairs = List(
        // Range types are never identical, but their base types may be
        (u8Incl, U8) -> U8,
        (U8, u8Incl) -> U8,
        (u8Incl, u8Excl) -> U8,
        (u8Incl, I8) -> Integer,
        (u8Incl, F32) -> F64,
        (f64Upper, Integer) -> F64,
        (u8Incl, AnonArray(Some(3), U8)) -> AnonArray(Some(3), U8),
        (u8Incl, AnonArray(Some(3), I8)) -> AnonArray(Some(3), Integer),
        (enumeration("E", I32), u8Incl) -> Integer,
      )
      val disallowedPairs = List(
        (u8Incl, String(None)),
        (String(None), u8Incl),
        (u8Incl, Boolean),
      )
      allowedPairs.foreach {
        pair => s"resolve ${pair._1} to ${pair._2}" in
        assert(commonType(pair._1._1, pair._1._2) == Some(pair._2))
      }
      disallowedPairs.foreach {
        pair => s"not resolve $pair" in
        assert(commonType(pair._1, pair._2) == None)
      }
    }
  }

  "displayable type" should {
    val displayable = List(
      I32,
      F32,
      Boolean,
      String(None),
      defaultEnum,
      defaultArray,
      defaultStruct,
      array("A1", AnonArray(None, array("A2", AnonArray(None, I32)))),
      struct("S1", AnonStruct(Map("x" -> I32)))
    )
    val notDisplayable = List(
      Integer,
      AnonArray(None, I32),
      AnonStruct(Map()),
      defaultAbsType,
      array("A3", AnonArray(None, defaultAbsType)),
      array("A4", AnonArray(None, array("A5", AnonArray(None, defaultAbsType)))),
      struct("S2", AnonStruct(Map("x" -> defaultAbsType))),
      struct(
        "S3",
        AnonStruct(
          Map("x" -> struct("S4", AnonStruct(Map("x" -> defaultAbsType))))
        )
      )
    )
    displayable.foreach {
      ty => s"be true for $ty" in
      assert(ty.isDisplayable)
    }
    notDisplayable.foreach {
      ty => s"be false for $ty" in
      assert(!ty.isDisplayable)
    }
  }

  "size of" should {
    // Types and constants used in test
    val enum1 = enumeration("E", U16, 0)
    val enumAlias = aliasType("EnumAlias", enum1, 1)
    val array1 = array("A", AnonArray(Some(3), I64), 2)
    val array2 = array("A2", AnonArray(Some(2), array1), 3)
    val stringAlias = aliasType("StringAlias", stringWithSize("100", 4))
    val stringSize10 = stringWithSize("10", 5)
    val fwSizeStoreType = aliasType("FwSizeStoreType", U16, 6)
    val fwFixedLengthStringSize = annotate(
      AstNode.create(
        Ast.DefConstant(
          "FW_FIXED_LENGTH_STRING_SIZE",
          AstNode.create(Ast.ExprLiteralInt("256"), 7),
          false
        ), 8
      )
    )
    // Create analysis data structure and fill in the framework definitions, types, and values 
    // required for computing the serialized size of a type
    val a = Analysis(
      frameworkDefinitions = FrameworkDefinitions(
        constantMap = Map(
          "FW_FIXED_LENGTH_STRING_SIZE" -> Symbol.Constant(fwFixedLengthStringSize)
        ),
        typeMap = Map(
          "FwSizeStoreType" -> Symbol.AliasType(fwSizeStoreType.node)
        )
      ),
      typeMap = Map(6 -> fwSizeStoreType),
      valueMap = Map(
        8 -> Value.Integer(256),
        4 -> Value.Integer(100),
        5 -> Value.Integer(10)
      )
    )

    "compute the size of primitives" in {
        assert(SerializedSize.ty(a, U8) == Some(1))
        assert(SerializedSize.ty(a, U16) == Some(2))
        assert(SerializedSize.ty(a, U32) == Some(4))
        assert(SerializedSize.ty(a, U64) == Some(8))
        assert(SerializedSize.ty(a, I8) == Some(1))
        assert(SerializedSize.ty(a, I16) == Some(2))
        assert(SerializedSize.ty(a, I32) == Some(4))
        assert(SerializedSize.ty(a, I64) == Some(8))
        assert(SerializedSize.ty(a, F32) == Some(4))
        assert(SerializedSize.ty(a, F64) == Some(8))
        assert(SerializedSize.ty(a, Boolean) == Some(1))
      }

      "compute the size of alias types" in {
        assert(SerializedSize.ty(a, stringAlias) == Some(102))
        assert(
          SerializedSize.ty(
            a,
            aliasType("StringDefaultAlias", String(None))
          ) == Some(258)
        )
        assert(SerializedSize.ty(a, enumAlias) == Some(2))
      }

      "compute the size of arrays" in {
        assert(SerializedSize.ty(a, array1) == Some(24))
        assert(SerializedSize.ty(a, array2) == Some(48))
      }

      "compute the size of enums" in {
        assert(SerializedSize.ty(a, enum1) == Some(2))
      }

      "compute the size of structs" in {
        val struct1 = struct(
          "S",
          AnonStruct(
            Map(
              "m1" -> array1,
              "m2" -> F64,
              "m3" -> enumAlias,
              "m4" -> stringSize10
            )
          ),
          0,
          Map("m1" -> 2, "m3" -> 1, "m4" -> 3)
        )
        val struct2 = struct(
          "S2",
          AnonStruct(
            Map(
              "m1" -> array2,
              "m2" -> stringAlias,
              "m3" -> struct1
            )
          ),
          0,
          Map("m3" -> 2)
        )
        assert(SerializedSize.ty(a, struct1) == Some(94))
        assert(SerializedSize.ty(a, struct2) == Some(338))
      }

      "compute the size of types with no size" in {
        assert(SerializedSize.ty(a, defaultAbsType) == None)
        val A = array("A", AnonArray(Some(3), defaultAbsType))
        assert(SerializedSize.ty(a, A) == None)
        val S = struct(
          "S",
          AnonStruct(Map("m1" -> I32, "m2" -> defaultAbsType))
        )
        assert(SerializedSize.ty(a, S) == None)
        val X = aliasType("X", defaultAbsType)
        assert(SerializedSize.ty(a, X) == None)
      }

    }

}
