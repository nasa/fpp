package fpp.compiler.test

import fpp.compiler.ast._
import fpp.compiler.analysis._
import org.scalatest.wordspec.AnyWordSpec

import Helpers._
import Value._
import Values._

class ValueSpec extends AnyWordSpec {

  // Integers that are too large to convert to F64
  private val hugeInteger = Integer(BigInt(1) << 1024)
  private val negHugeInteger = Integer(-(BigInt(1) << 1024))

  "getType" should {
    val pairs = List(
      (defaultI8, Type.I8),
      (defaultI16, Type.I16),
      (defaultI32, Type.I32),
      (defaultI64, Type.I64),
      (defaultU8, Type.U8),
      (defaultU16, Type.U16),
      (defaultU32, Type.U32),
      (defaultU64, Type.U64),
      (defaultInteger, Type.Integer),
      (defaultF32, Type.F32),
      (defaultF64, Type.F64),
      (defaultBoolean, Type.Boolean),
      (defaultString, Type.String(None)),
      (defaultAnonArray3U32, defaultAnonArray3U32Type),
      (array, arrayType),
      (enumeration, enumType),
      (anonStruct, anonStructType),
      (struct, structType),
    )
    pairs.foreach {
      pair => s"evaluate ${pair._1} to ${pair._2}" in
      assert(pair._1.getType == pair._2)
    }
  }

  "add" should {
    val triples = List(
      (createI8(1), createI8(2), Some(Integer(3))),
      (createI8(1), Integer(2), Some(Integer(3))),
      (createI8(1), createF32(2), Some(createF64(3))),
      (createF32(1), createF32(2), Some(createF64(3))),
      (createF32(1), createF64(2), Some(createF64(3))),
      (enumeration, createI32(1), Some(Integer(1))),
      (enumeration, createI16(1), Some(Integer(1))),
      // Integer operands are converted to F64, so there is no loss of precision
      (Integer(16777217), createF64(1), Some(createF64(16777218))),
      (createF64(1), Integer(16777217), Some(createF64(16777218))),
      (createI64(16777217), createF64(1), Some(createF64(16777218))),
      (createF64(1), createI64(16777217), Some(createF64(16777218))),
      // An Integer that is too large for F64 has no result
      (hugeInteger, createF64(1), None),
      (createF64(1), hugeInteger, None),
      (negHugeInteger, createF64(1), None),
      (createF64(1), negHugeInteger, None),
      (createI32(1), String("abc"), None),
      (createI32(1), defaultAnonArray3U32, None),
      (createI32(1), array, None),
      (createI32(1), anonStruct, None),
      (createI32(1), struct, None),
      (String("abc"), String("def"), Some(String("abcdef")))
    )
    triples.foreach {
      triple => s"${triple._1} + ${triple._2} = ${triple._3}" in
      assert(triple._1 + triple._2 == triple._3)
    }
  }

  "sub" should {
    val triples = List(
      (createI8(1), createI8(2), Some(Integer(-1))),
      (createI8(1), Integer(2), Some(Integer(-1))),
      (createI8(1), createF32(2), Some(createF64(-1))),
      (createF32(1), createF32(2), Some(createF64(-1))),
      (createF32(1), createF64(2), Some(createF64(-1))),
      (enumeration, createI32(1), Some(Integer(-1))),
      (enumeration, createI16(1), Some(Integer(-1))),
      // Integer operands are converted to F64, so there is no loss of precision
      (Integer(16777217), createF64(1), Some(createF64(16777216))),
      (createF64(1), Integer(16777217), Some(createF64(-16777216))),
      (createI64(16777217), createF64(1), Some(createF64(16777216))),
      (createF64(1), createI64(16777217), Some(createF64(-16777216))),
      // An Integer that is too large for F64 has no result
      (hugeInteger, createF64(1), None),
      (createF64(1), hugeInteger, None),
      (negHugeInteger, createF64(1), None),
      (createF64(1), negHugeInteger, None),
      (createI32(1), String("abc"), None),
      (createI32(1), defaultAnonArray3U32, None),
      (createI32(1), array, None),
      (createI32(1), anonStruct, None),
      (createI32(1), struct, None),
      (String("abc"), String("def"), None)
    )
    triples.foreach {
      triple => s"${triple._1} - ${triple._2} = ${triple._3}" in
      assert(triple._1 - triple._2 == triple._3)
    }
  }

  "mul" should {
    val triples = List(
      (createI8(1), createI8(2), Some(Integer(2))),
      (createI8(1), Integer(2), Some(Integer(2))),
      (createI8(1), createF32(2), Some(createF64(2))),
      (createF32(1), createF32(2), Some(createF64(2))),
      (createF32(1), createF64(2), Some(createF64(2))),
      (enumeration, createI32(1), Some(Integer(0))),
      (enumeration, createI16(1), Some(Integer(0))),
      // Integer operands are converted to F64, so there is no loss of precision
      (Integer(16777217), createF64(1), Some(createF64(16777217))),
      (createF64(1), Integer(16777217), Some(createF64(16777217))),
      (createI64(16777217), createF64(1), Some(createF64(16777217))),
      (createF64(1), createI64(16777217), Some(createF64(16777217))),
      // An Integer that is too large for F64 has no result
      (hugeInteger, createF64(1), None),
      (createF64(1), hugeInteger, None),
      (negHugeInteger, createF64(1), None),
      (createF64(1), negHugeInteger, None),
      (createI32(1), String("abc"), None),
      (createI32(1), defaultAnonArray3U32, None),
      (createI32(1), array, None),
      (createI32(1), anonStruct, None),
      (createI32(1), struct, None),
      (String("abc"), String("def"), None)
    )
    triples.foreach {
      triple => s"${triple._1} * ${triple._2} = ${triple._3}" in
      assert(triple._1 * triple._2 == triple._3)
    }
  }

  "div" should {
    val triples = List(
      (createI8(1), createI8(2), Some(Integer(0))),
      (createI8(1), Integer(2), Some(Integer(0))),
      (createI8(1), createF32(2), Some(createF64(0.5))),
      (createF32(1), createF32(2), Some(createF64(0.5))),
      (createF32(1), createF64(2), Some(createF64(0.5))),
      (enumeration, createI32(1), Some(Integer(0))),
      (enumeration, createI16(1), Some(Integer(0))),
      // Integer operands are converted to F64, so there is no loss of precision
      (Integer(16777217), createF64(1), Some(createF64(16777217))),
      (createF64(1), Integer(16777217), Some(createF64(1.0 / 16777217.0))),
      (createI64(16777217), createF64(1), Some(createF64(16777217))),
      (createF64(1), createI64(16777217), Some(createF64(1.0 / 16777217.0))),
      // An Integer that is too large for F64 has no result
      (hugeInteger, createF64(1), None),
      (createF64(1), hugeInteger, None),
      (negHugeInteger, createF64(1), None),
      (createF64(1), negHugeInteger, None),
      (createI32(1), String("abc"), None),
      (createI32(1), defaultAnonArray3U32, None),
      (createI32(1), array, None),
      (createI32(1), anonStruct, None),
      (createI32(1), struct, None),
      (String("abc"), String("def"), None)
    )
    triples.foreach {
      triple => s"${triple._1} / ${triple._2} = ${triple._3}" in
      assert(triple._1 / triple._2 == triple._3)
    }
  }

  "lshift" should {
    val triples = List(
      (createI8(1), createI8(2), Some(Integer(4))),
      (createI32(1), createI32(3), Some(Integer(8))),
      (createI8(-1), createI8(1), Some(Integer(-2))),
      (createI32(1), Integer(4), Some(Integer(16))),
      (Integer(1), createI32(5), Some(Integer(32))),
      (Integer(1), Integer(10), Some(Integer(1024))),
      (enumeration, createI32(3), Some(Integer(0))),
      (enumeration, Integer(3), Some(Integer(0))),
      (createI32(1), enumeration, Some(Integer(1))),
      (Integer(1), enumeration, Some(Integer(1))),
      (createI32(1), createF32(2), None),
      (createF32(1), createI32(2), None),
      (createI32(1), defaultString, None),
      (defaultString, createI32(2), None),
      (createI32(1), defaultBoolean, None),
      (defaultBoolean, createI32(2), None),
      (createI32(1), defaultAnonArray3U32, None),
      (createI32(1), array, None),
      (createI32(1), anonStruct, None),
      (createI32(1), struct, None),
    )
    triples.foreach {
      triple => s"${triple._1} << ${triple._2} = ${triple._3}" in
      assert(triple._1 << triple._2 == triple._3)
    }
  }

  "rshift" should {
    val triples = List(
      (createI8(8), createI8(1), Some(Integer(4))),
      (createI32(16), createI32(2), Some(Integer(4))),
      (createI8(-8), createI8(1), Some(Integer(-4))),
      (createI32(16), Integer(2), Some(Integer(4))),
      (Integer(32), createI32(2), Some(Integer(8))),
      (Integer(64), Integer(3), Some(Integer(8))),
      (enumeration, createI32(1), Some(Integer(0))),
      (enumeration, Integer(1), Some(Integer(0))),
      (createI32(16), enumeration, Some(Integer(16))),
      (Integer(16), enumeration, Some(Integer(16))),
      (createI32(16), createF32(2), None),
      (createF32(16), createI32(2), None),
      (createI32(16), defaultString, None),
      (defaultString, createI32(2), None),
      (createI32(16), defaultBoolean, None),
      (defaultBoolean, createI32(2), None),
      (createI32(16), defaultAnonArray3U32, None),
      (createI32(16), array, None),
      (createI32(16), anonStruct, None),
      (createI32(16), struct, None),
    )
    triples.foreach {
      triple => s"${triple._1} >> ${triple._2} = ${triple._3}" in
      assert(triple._1 >> triple._2 == triple._3)
    }
  }

  "is zero" should {
    val pairs = List(
      (createI32(1), false),
      (createI32(0), true),
      (enumeration, true),
      (createF32(1), false),
      (createF32(0), true),
      // Floating-point zero is exact: both signs of zero, and nothing else
      (createF32(-0.0), true),
      (createF64(0), true),
      (createF64(-0.0), true),
      // Nonzero values are never zero, however small
      (createF64(1e-7), false),
      (createF64(1e-8), false),
      (createF64(-1e-8), false),
      (createF64(1e-300), false),
      (createF64(java.lang.Double.MIN_VALUE), false),
      (createF32(java.lang.Float.MIN_VALUE.toDouble), false),
      // Non-finite values are not zero
      (createF64(Double.NaN), false),
      (createF64(Double.PositiveInfinity), false),
      (createF64(Double.NegativeInfinity), false),
      (array, false),
      (defaultAnonArray3U32, false),
      (struct, false),
      (anonStruct, false),
    )
    pairs.foreach {
      pair => s"evaluate ${pair._1} to ${pair._2}" in
      assert(pair._1.isZero == pair._2)
    }
  }

  "convert to type" should {
    val triples = List(
      (createI8(1), Type.I8, Some(createI8(1))),
      (createI8(1), Type.I16, Some(createI16(1))),
      (createI8(1), Type.F32, Some(createF32(1))),
      (Integer(1), Type.I8, Some(createI8(1))),
      (createI8(1), Type.Integer, Some(Integer(1))),
      (createF64(1), Type.Integer, Some(Integer(1))),
      (createF64(1), Type.F32, Some(createF32(1))),
      (enumeration, Type.F32, Some(createF32(0))),
      (createI32(0), enumType, None),
      (createI32(42), defaultAnonArray3U32Type, Some(createAnonArray(3, createU32(42)))),
      (anonStruct, defaultAnonArray3U32Type, None),
      (array, defaultAnonArray3U32Type, Some(defaultAnonArray3U32)),
      (anonStruct, arrayType, None),
      (createAnonArray(2, createI8(1)), defaultAnonArray3U32Type, None),
      (anonStruct, anonStructType, Some(anonStruct)),
      (anonStruct, Type.AnonStruct(Map("a" -> Type.String(None))), None),
      (
        anonStruct,
        Type.AnonStruct(Map("a" -> Type.U32, "b" -> Type.String(None), "c" -> Type.I8)),
        Some(AnonStruct(anonStruct.members + ("c" -> defaultI8)))
      ),
      (
        struct,
        Type.AnonStruct(Map("a" -> Type.U32, "b" -> Type.String(None), "c" -> Type.I8)),
        Some(AnonStruct(anonStruct.members + ("c" -> defaultI8)))
      ),
      (createI32(0), anonStructType, None),
      (
        createI32(0),
        Type.AnonStruct(Map("a" -> Type.U32)),
        Some(AnonStruct(Map("a" -> defaultU32)))
      ),
    )
    triples.foreach {
      triple => s"evaluate ${triple._1} and ${triple._2} to ${triple._3}" in
      assert(triple._1.convertToType(triple._2) == triple._3)
    }
  }

  "convert numeric values" should {
    def pow2(n: Int): BigInt = BigInt(1) << n
    // The smallest integer that rounds to Inf at F32
    val f32Overflow = pow2(128) - pow2(103)
    val f32OverflowDouble = f32Overflow.doubleValue
    val f32Max = java.lang.Float.MAX_VALUE.toDouble
    val u8Enum = Types.enumeration("E", Type.U8, 5)
    val triples: List[(Value, Type, Option[Value])] = List(
      // Primitive integer to primitive integer: check bounds
      (createU16(0x1234), Type.U8, None),
      (createI16(-0x12), Type.I8, Some(createI8(-0x12))),
      (createI8(-1), Type.U16, None),
      (createI64(-1), Type.U64, None),
      (createU8(200), Type.I8, None),
      // Float to integer: truncate toward zero, then check bounds
      (createF64(2.7), Type.I8, Some(createI8(2))),
      (createF64(-2.7), Type.I8, Some(createI8(-2))),
      (createF64(255.5), Type.U8, Some(createU8(255))),
      (createF64(-0.5), Type.U8, Some(createU8(0))),
      (createF64(256.5), Type.U8, None),
      (createF64(-1.5), Type.U8, None),
      (createF64(3e9), Type.U32, Some(createU32(3000000000L))),
      (createF64(3e9), Type.I32, None),
      (createF64(1e10), Type.I32, None),
      (createF64(1e10), Type.I64, Some(createI64(10000000000L))),
      (createF64(1e10), Type.Integer, Some(Integer(10000000000L))),
      (createF64(-1e10), Type.Integer, Some(Integer(-10000000000L))),
      (createF64(math.pow(2, 63)), Type.I64, None),
      (createF64(math.pow(2, 63)), Type.U64, Some(createU64(pow2(63)))),
      (createF64(math.pow(2, 64)), Type.U64, None),
      (createF64(1e30), Type.Integer, Some(Integer(BigDecimal.exact(1e30).toBigInt))),
      // Non-finite float to integer: error
      (createF64(Double.NaN), Type.I32, None),
      (createF64(Double.PositiveInfinity), Type.U64, None),
      (createF64(Double.NegativeInfinity), Type.Integer, None),
      // Float to float
      (createF32(1.5), Type.F64, Some(createF64(1.5))),
      (createF64(0.1), Type.F32, Some(createF32(0.1f.toDouble))),
      (createF64(1e300), Type.F32, None),
      (createF64(-1e300), Type.F32, None),
      (createF64(f32OverflowDouble), Type.F32, None),
      (createF64(Math.nextDown(f32OverflowDouble)), Type.F32, Some(createF32(f32Max))),
      (
        createF64(Double.PositiveInfinity),
        Type.F32,
        Some(createF32(Double.PositiveInfinity))
      ),
      // Integer to float: round once, error if the result is not finite
      (createI8(-1), Type.F64, Some(createF64(-1))),
      (Integer(16777217), Type.F32, Some(createF32(16777216))),
      // Rounding via Double would give 2^60 here
      (
        Integer(pow2(60) + pow2(36) + 1),
        Type.F32,
        Some(createF32((pow2(60) + pow2(37)).doubleValue))
      ),
      (createU64(pow2(64) - 1), Type.F32, Some(createF32(math.pow(2, 64)))),
      (createU64(pow2(64) - 1), Type.F64, Some(createF64(math.pow(2, 64)))),
      (Integer(f32Overflow), Type.F32, None),
      (Integer(f32Overflow - 1), Type.F32, Some(createF32(f32Max))),
      (Integer(BigInt(10).pow(39)), Type.F32, None),
      (Integer(BigInt(10).pow(39)), Type.F64, Some(createF64(1e39))),
      (Integer(pow2(1024)), Type.F64, None),
      (Integer(-pow2(1024)), Type.F64, None),
      // Enum to numeric: proceed as if the value had the representation type
      (EnumConstant(("A", 3), u8Enum), Type.U16, Some(createU16(3))),
      (EnumConstant(("A", 3), u8Enum), Type.F32, Some(createF32(3))),
      (EnumConstant(("A", 3), u8Enum), Type.Integer, Some(Integer(3))),
      (EnumConstant(("B", 200), u8Enum), Type.I8, None),
    )
    triples.foreach {
      triple => s"evaluate ${triple._1} and ${triple._2} to ${triple._3}" in
      assert(triple._1.convertToType(triple._2) == triple._3)
    }
  }

  "convert integer bounds" should {
    // The minimum and maximum value of each primitive integer type.
    // These are written out as decimal literals so that the test does not
    // depend on the code that computes the bounds.
    val bounds: List[(Type, BigInt => Value, BigInt, BigInt)] = List(
      (Type.I8, createI8, BigInt("-128"), BigInt("127")),
      (Type.I16, createI16, BigInt("-32768"), BigInt("32767")),
      (Type.I32, createI32, BigInt("-2147483648"), BigInt("2147483647")),
      (
        Type.I64,
        createI64,
        BigInt("-9223372036854775808"),
        BigInt("9223372036854775807")
      ),
      (Type.U8, createU8, BigInt("0"), BigInt("255")),
      (Type.U16, createU16, BigInt("0"), BigInt("65535")),
      (Type.U32, createU32, BigInt("0"), BigInt("4294967295")),
      (Type.U64, createU64, BigInt("0"), BigInt("18446744073709551615")),
    )
    // At each end of the range, the end value converts and the value just
    // outside the range is an error
    val triples: List[(Value, Type, Option[Value])] = bounds.flatMap {
      (t, create, min, max) => List(
        (Integer(min), t, Some(create(min))),
        (Integer(max), t, Some(create(max))),
        (Integer(min - 1), t, None),
        (Integer(max + 1), t, None),
      )
    }
    triples.foreach {
      triple => s"evaluate ${triple._1} and ${triple._2} to ${triple._3}" in
      assert(triple._1.convertToType(triple._2) == triple._3)
    }
  }

  "convert to range types" should {
    import Ast.TypeNameRange.BoundKind.{EXCLUSIVE, INCLUSIVE}
    def incl(v: Value) = Some(INCLUSIVE -> Some(v))
    def excl(v: Value) = Some(EXCLUSIVE -> Some(v))
    val none = None
    // A bound whose value is not known
    val unknown = Some(INCLUSIVE -> None)
    // U8 in [0, 10]
    val u8Range = Types.range(Type.U8, incl(createU8(0)), incl(createU8(10)))
    // U8 in (0, 10)
    val u8Excl = Types.range(Type.U8, excl(createU8(0)), excl(createU8(10)))
    // F32 in [0.0, 10.0]
    val f32Range = Types.range(Type.F32, incl(createF32(0)), incl(createF32(10)))
    // F64 in [--, 10.5)
    val f64Upper = Types.range(Type.F64, none, excl(createF64(10.5)))
    // U8 in [2, --]
    val u8Lower = Types.range(Type.U8, incl(createU8(2)), none)
    // A range type whose base type is an alias
    val aliasBase = Types.range(
      Types.aliasType("TU8", Type.U8, 7), incl(createU8(0)), incl(createU8(10))
    )
    // An alias of a range type
    val aliasOfRange = Types.aliasType("R", u8Range, 6)
    val u8Enum = Types.enumeration("E", Type.U8, 5)
    val arrayOfRange = Type.AnonArray(Some(3), u8Range)
    val structOfRange = Type.AnonStruct(Map("a" -> u8Range))
    val triples: List[(Value, Type, Option[Value])] = List(
      // The examples in the spec
      (Integer(5), u8Range, Some(createU8(5))),
      (Integer(11), u8Range, None),
      (Integer(300), u8Range, None),
      (createF64(2.5), f32Range, Some(createF32(2.5))),
      (createU8(5), Type.Integer, Some(Integer(5))),
      (createU8(5), Type.F32, Some(createF32(5))),
      // Inclusive and exclusive bounds
      (Integer(0), u8Range, Some(createU8(0))),
      (Integer(10), u8Range, Some(createU8(10))),
      (Integer(-1), u8Range, None),
      (Integer(0), u8Excl, None),
      (Integer(1), u8Excl, Some(createU8(1))),
      (Integer(9), u8Excl, Some(createU8(9))),
      (Integer(10), u8Excl, None),
      (Integer(1), u8Lower, None),
      (Integer(255), u8Lower, Some(createU8(255))),
      // The source value already has the base type
      (createU8(10), u8Range, Some(createU8(10))),
      (createU8(11), u8Range, None),
      // Convert to the base type first, then check the range
      (createI64(5), u8Range, Some(createU8(5))),
      (createI64(-1), u8Range, None),
      (createU16(5), u8Range, Some(createU8(5))),
      (createU16(300), u8Range, None),
      (createF64(10.5), u8Range, Some(createU8(10))),
      (createF64(-0.5), u8Range, Some(createU8(0))),
      (createF64(11), u8Range, None),
      (createF64(Double.NaN), u8Range, None),
      (createF64(Double.PositiveInfinity), u8Range, None),
      (createU8(5), f32Range, Some(createF32(5))),
      (createU8(11), f32Range, None),
      (createF64(1e40), f32Range, None),
      // 10.0000001 rounds to 10.0 at F32, which is in range
      (createF64(10.0000001), f32Range, Some(createF32(10))),
      // Floating-point ranges
      (Integer(10), f64Upper, Some(createF64(10))),
      (Integer(11), f64Upper, None),
      (createF64(10.5), f64Upper, None),
      (createF64(Math.nextDown(10.5)), f64Upper, Some(createF64(Math.nextDown(10.5)))),
      (createF64(Double.NegativeInfinity), f64Upper, Some(createF64(Double.NegativeInfinity))),
      (createF64(Double.NaN), f64Upper, None),
      // A bound whose value is not known is treated as no bound
      (Integer(5), Types.range(Type.U8, unknown, unknown), Some(createU8(5))),
      (Integer(300), Types.range(Type.U8, unknown, unknown), None),
      // Aliases
      (Integer(5), aliasOfRange, Some(createU8(5))),
      (Integer(11), aliasOfRange, None),
      (Integer(5), aliasBase, Some(createU8(5))),
      (Integer(11), aliasBase, None),
      // Enums are converted through the representation type
      (EnumConstant(("A", 3), u8Enum), u8Range, Some(createU8(3))),
      (EnumConstant(("B", 200), u8Enum), u8Range, None),
      // Range types as array element types and struct member types
      (Integer(5), arrayOfRange, Some(createAnonArray(3, createU8(5)))),
      (Integer(11), arrayOfRange, None),
      (Integer(5), structOfRange, Some(AnonStruct(Map("a" -> createU8(5))))),
      (Integer(11), structOfRange, None),
      (
        AnonArray(List(Integer(1), Integer(2), Integer(3))),
        arrayOfRange,
        Some(AnonArray(List(createU8(1), createU8(2), createU8(3))))
      ),
      (AnonArray(List(Integer(1), Integer(2), Integer(11))), arrayOfRange, None),
      (
        AnonStruct(Map("a" -> Integer(5))),
        structOfRange,
        Some(AnonStruct(Map("a" -> createU8(5))))
      ),
      (AnonStruct(Map("a" -> Integer(11))), structOfRange, None),
      // A missing struct member gets the default value of its type
      (
        AnonStruct(Map()),
        Type.AnonStruct(Map("a" -> u8Lower)),
        Some(AnonStruct(Map("a" -> createU8(2))))
      ),
      // Values that cannot be converted to a number cannot be converted to a range
      (defaultBoolean, u8Range, None),
      (defaultString, u8Range, None),
      (defaultAnonArray3U32, u8Range, None),
      (array, u8Range, None),
      (anonStruct, u8Range, None),
      (struct, u8Range, None),
    )
    triples.foreach {
      triple => s"evaluate ${triple._1} and ${triple._2} to ${triple._3}" in
      assert(triple._1.convertToType(triple._2) == triple._3)
    }
    // NaN is not equal to itself, so check this case separately
    "convert NaN to a range type with no bounds" in {
      val t = Types.range(Type.F32, none, none)
      val result = createF64(Double.NaN).convertToType(t)
      assert(result.collect { case Float(d, Type.Float.F32) => d.isNaN } == Some(true))
    }
  }

  "decimal string" should {
    val pairs: List[(Value.Float, java.lang.String)] = List(
      // Exactly representable at F32: same text as the Double
      (createF32(1.5), "1.5"),
      (createF32(0), "0.0"),
      // Not representable: the F32 text must not show the widened Double digits
      (createF32(0.1f.toDouble), "0.1"),
      (createF32(16777216), "1.6777216E7"),
      // F64 values print as the Double
      (createF64(0.1), "0.1"),
      (createF64(0.1f.toDouble), "0.10000000149011612"),
    )
    pairs.foreach {
      pair => s"evaluate ${pair._1} to ${pair._2}" in
      assert(pair._1.decimalString == pair._2)
    }
    "convert F64 0.1 to F32" in {
      val v = createF64(0.1).convertToType(Type.F32)
      assert(v == Some(createF32(0.1f.toDouble)))
      assert(v.get.asInstanceOf[Value.Float].decimalString == "0.1")
    }
  }

  "negate" should {
    val pairs = List(
      (createI8(1), Some(Integer(-1))),
      (createF32(1), Some(createF64(-1))),
      (Integer(1), Some(Integer(-1))),
      (defaultString, None),
      (defaultAnonArray3U32, None),
      (anonStruct, None),
      (EnumConstant(("X", 1), Types.defaultEnum), Some(Integer(-1))),
    )
    pairs.foreach {
      pair => s"evaluate ${pair._1} to ${pair._2}" in
      assert(- pair._1 == pair._2)
    }
  }

  "truncate" should {
    val pairs = List(
      (createU8(256), createU8(0)),
      (createI8(256), createI8(0)),
      (createU8(257), createU8(1)),
      (createI8(257), createI8(1)),
      (createU8(-1), createU8(255)),
      (createAnonArray(3, createU8(256)), createAnonArray(3, createU8(0))),
      (createAnonArray(3, createI8(256)), createAnonArray(3, createI8(0))),
      (createAnonArray(3, createU8(257)), createAnonArray(3, createU8(1))),
      (createAnonArray(3, createI8(257)), createAnonArray(3, createI8(1))),
      (createAnonArray(3, createU8(-1)), createAnonArray(3, createU8(255))),
    )
    pairs.foreach {
      pair => s"evaluate ${pair._1} to ${pair._2}" in
      assert(pair._1.truncate == pair._2)
    }
  }

}
