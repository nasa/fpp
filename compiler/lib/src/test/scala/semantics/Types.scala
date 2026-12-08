package fpp.compiler.test

import fpp.compiler.ast._
import fpp.compiler.analysis._

import Helpers._
import Type._
import fpp.compiler.ast.Ast.TypeNameQualIdent

/** Helper functions and values for types */
object Types {

  def absType(name: Ast.Ident, id: AstNode.Id = 0): AbsType = {
    val d = Ast.DefAbsType(name)
    val anode = annotatedNode(d, id)
    AbsType(anode)
  }

  def aliasType(name: Ast.Ident, ty: Type, id: AstNode.Id = 0): AliasType = {
    val typeNameNode = AstNode.create(Ast.TypeNameInt(Ast.U32), id)

    val d = Ast.DefAliasType(name, typeNameNode, false)
    val anode = annotatedNode(d, id)
    AliasType(anode, ty)
  }

  def array(name: Ast.Ident, anonArray: AnonArray = AnonArray(None, U32), id: AstNode.Id = 0): Array = {
    val size = AstNode.create(Ast.ExprLiteralInt("1"))
    val eltType = AstNode.create(Ast.TypeNameInt(Ast.U32))
    val d = Ast.DefArray(name, size, eltType, None, None, false)
    val anode = annotatedNode(d, id)
    Array(anode, anonArray)
  }

  def enumeration(name: Ast.Ident, repType: Type.PrimitiveInt = I32, id: AstNode.Id = 0): Enum = {
    val d = Ast.DefEnum(name, None, List(), None, false)
    val anode = annotatedNode(d, id)
    Enum(anode, repType)
  }

  /** The kind and value of a range bound. A value of None represents a bound
   *  whose value is not known. */
  type BoundSpec = (Range.BoundKind, Option[Value])

  /** Create a range type. A bound of None represents the bound -- */
  def range(
    baseType: Type,
    lower: Option[BoundSpec],
    upper: Option[BoundSpec]
  ): Range = {
    def bound(b: BoundSpec) =
      Range.Bound(b._1, AstNode.create(Ast.ExprLiteralInt("0")), b._2)
    Range(baseType, lower.map(bound), upper.map(bound))
  }

  def stringWithSize(size: java.lang.String, sizeNodeId: AstNode.Id) = {
    String(Some(AstNode.create(Ast.ExprLiteralInt(size), sizeNodeId)))
  }

  def struct(
    name: Ast.Ident,
    anonStruct: AnonStruct = AnonStruct(Map()),
    id: AstNode.Id = 0,
    sizes: Struct.Sizes = Map()
  ): Struct = {
    val d = Ast.DefStruct(name, List(), None, false)
    val anode = annotatedNode(d, id)
    Struct(anode, anonStruct, None, sizes)
  }

  val defaultAbsType: AbsType = absType("T", 0)
  val defaultArray: Array = array("A", AnonArray(None, I32), 1)
  val defaultEnum: Enum = enumeration("E", I32, 2)
  val defaultStruct: Struct = struct("S", AnonStruct(Map()), 3)
  val defaultAliasType: AliasType = aliasType("TAlias", defaultAbsType, 4)

}
