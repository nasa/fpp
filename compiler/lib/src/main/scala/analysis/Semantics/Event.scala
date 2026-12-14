package fpp.compiler.analysis

import fpp.compiler.ast._
import fpp.compiler.util._

/** An FPP event */
final case class Event(
  aNode: Ast.Annotated[AstNode[Ast.SpecEvent]],
  format: Format,
  throttle: Option[Event.Throttle]
) {

  /** Gets the name of the event */
  def getName = aNode._2.data.name

  /** Gets the location of the event */
  def getLoc: Location = Locations.get(aNode._2.id)

}

object Event {

  case class TimeInterval(
    seconds: Long,
    useconds: Int,
  )

  case class Throttle(
    count: Int,
    every: Option[TimeInterval]
  )

  type Id = BigInt

  /** Creates a event from an event specifier */
  def fromSpecEvent(a: Analysis, aNode: Ast.Annotated[AstNode[Ast.SpecEvent]]):
    Result.Result[Event] = {
      val node = aNode._2
      val data = node.data
      val loc = Locations.get(node.id)
      def checkRefParams(params: Ast.FormalParamList) = {
        val numRefParams = Analysis.getNumRefParams(params)
        if (numRefParams != 0) Left(
          SemanticError.InvalidEvent(loc, "event may not have ref parameters")
        )
        else Right(())
      }
      def getEveryIntervalValue(every: AstNode[Ast.Expr]) = {
        val id = every.id
        val loc = Locations.get(id)
        def getMember(member: String, maxValue: BigInt) = {
          def getAnonStructValue =
            val v = a.valueMap(id)
            val usecondsType = {
              def getBound(intValue: Int) =
                val expr = Ast.ExprLiteralInt(intValue.toString)
                val exprNode = AstNode.create(expr, id)
                val boundValue = Value.PrimitiveInt(intValue, Type.PrimitiveInt.U32)
                Type.Range.Bound(
                  Ast.TypeNameRange.BoundKind.INCLUSIVE,
                  exprNode,
                  Some(boundValue)
                )
              val lowerBound = getBound(0)
              val upperBound = getBound(999999)
              Type.Range(Type.U32, Some(lowerBound), Some(upperBound))
            }
            val members = Map(
              ("seconds", Type.U32),
              ("useconds", usecondsType)
              //("useconds", Type.U32)
            )
            val t = Type.AnonStruct(members)
            Analysis.convertValueToType(loc, v -> t)
          def getIntervalValue(asv: Value) =
            val Value.AnonStruct(intervalValue) = asv.runtimeChecked
            val v = intervalValue(member)
            Analysis.convertValueToType(loc, v -> Type.U32)
          def getPrimitiveIntValue(v: Value) =
            val Value.PrimitiveInt(piv, Type.PrimitiveInt.U32) = v.runtimeChecked
            piv
          def checkRange(v: BigInt) =
            if v < 0 || v > maxValue
            then
              val msg = s"$member must be in the range [0, $maxValue]"
              Left(SemanticError.InvalidIntValue(loc, v, msg))
            else Right(v.longValue)
          for {
            v <- getAnonStructValue
            v <- getIntervalValue(v)
            //_ <- Right(System.out.println(s"value=$v"))
            v <- Right(getPrimitiveIntValue(v))
            v <- checkRange(v)
          }
          yield v
        }
        for {
          seconds <- getMember("seconds", UInt.MaxValue)
          useconds <- getMember("useconds", 999_999)
        } yield TimeInterval(seconds, useconds.toInt)
      }
      def checkEventThrottle(throttle: AstNode[Ast.EventThrottle]) = {
        for {
          count <- a.getNonnegativeIntValue(throttle.data.count.id)
          _ <- {
            if count > 0 then Right(())
            else Left(SemanticError.InvalidEvent(
              loc, s"event throttle count must be greater than zero"
            ))
          }
          every <- Result.mapOpt(throttle.data.every, getEveryIntervalValue)
        } yield Throttle(count, every)
      }
      for {
        _ <- checkRefParams(data.params)
        _ <- a.checkDisplayableParams(data.params, "type of event is not displayable")
        format <- Analysis.computeFormat(
          data.format,
          data.params.map(aNode => a.typeMap(aNode._2.data.typeName.id))
        )
        throttle <- Result.mapOpt(data.throttle, checkEventThrottle)
      }
      yield Event(aNode, format, throttle)
   }

}
