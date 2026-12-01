package common.security

import common.errors.{CommonError, ProblemDetail}

import play.api.mvc.*
import javax.inject.Inject
import scala.concurrent.ExecutionContext
import scala.concurrent.Future

//pass userId into request, kinda like Spring SecurityContextHolder, much more like express adding req thru middleware
class UserRequest[A](val userId: Long, request: Request[A]) extends WrappedRequest[A](request)


/* 
    Big scary function. Injecting in much like constructor injection in Spring Boot
    Using injects the global execution context (from Guice)
    Extends action builder - can use it like Action seen in docs
    With ActionRefiner - refines the action (turns it into UserRequest or stops early with Result)
 */
class AuthenticatedAction @Inject() (
    val parser: BodyParsers.Default,
    jwtService: JwtService, 
    authCookies: AuthCookies
)(using val executionContext: ExecutionContext) extends ActionBuilder[UserRequest, AnyContent] with ActionRefiner[Request, UserRequest] {
    override protected def refine[A](request: Request[A]): Future[Either[Result, UserRequest[A]]] = Future.successful {
        val userId = for {
            cookie <- request.cookies.get(authCookies.name).toRight("Authentication required")
            id <- jwtService.verify(cookie.value)
        } yield id 

        userId match {
            case Right(id) => Right(UserRequest(id, request))
            case Left(reason) => Left(ProblemDetail.fromAppError(CommonError.Unauthorized(reason), request).toResult)
        }
    }
}
