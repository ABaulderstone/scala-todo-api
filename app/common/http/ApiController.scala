package common.http


import scala.concurrent.{ExecutionContext, Future}
import play.api.mvc.*
import common.errors.ProblemDetail
import play.api.libs.json.Reads
import common.errors.AppError


// some of the functionality of @RestController - map errors to problem responses
abstract class ApiController(cc: ControllerComponents) extends AbstractController(cc) {
  
  // thread pool for Future callbacks
  protected given ec: ExecutionContext = defaultExecutionContext

  // roughly equivalent to @Valid @RequestBody
  protected def jsonBody[A: Reads]: BodyParser[A] = BodyParser("jsonBody") { request => 
        parse.json(request).map { parsed =>
            parsed.flatMap { json => 
                json.validate[A].asEither.left.map(errors => ProblemDetail.fromJsError(errors, request).toResult)
            }
        }
  }

  extension [A](outcome: Future[Either[AppError, A]]) {
    protected def toResult(onSuccess: A => Result)(using request: RequestHeader): Future[Result] = {
        outcome.map {
            case Right(value) => onSuccess(value)
            case Left(error) => ProblemDetail.fromAppError(error,request).toResult
        }
    }
  }
}
