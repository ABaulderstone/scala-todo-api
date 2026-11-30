package common.errors
import javax.inject.{Inject, Singleton}
import play.api.Logging
import play.api.http.HttpErrorHandler
import play.api.mvc.{RequestHeader, Result}

import java.util.UUID
import scala.concurrent.Future


@Singleton
class ProblemErrorHandler @Inject() () extends HttpErrorHandler with Logging {
  
  override def onClientError(request: RequestHeader, statusCode: Int, message: String): Future[Result] = {
    val detail = Option(message).filter(_.nonEmpty).map(sanitize)
    Future.successful(ProblemDetail.forStatus(statusCode, detail, request).toResult)
  }

  override def onServerError(request: RequestHeader, exception: Throwable): Future[Result] =  {
    // log exception message, don't leak to client
    val errorId = UUID.randomUUID().toString(); 
    logger.error(s"Unhandled Error [$errorId] on ${request.method} ${request.path}", exception)
    val problem = ProblemDetail
        .forStatus(500, Some("An unexpected error occured"), request)
        .withExtension("errorId", play.api.libs.json.JsString(errorId))
    Future.successful(problem.toResult)
  }
  private def sanitize(message: String): String = if(message.startsWith("Invalid Json")) "Request body is not valid JSON" else message
}
