package auth
import common.errors.{CommonError, ProblemDetail}
import common.http.ApiController
import common.security.{AuthCookies, AuthenticatedAction}
import play.api.libs.json.Json
import play.api.mvc.*

import javax.inject.{Inject, Singleton}
import users.UserResponse
import users.Credentials



@Singleton
class AuthController @Inject() (
    cc: ControllerComponents, 
    authService: AuthService,
    authenticated: AuthenticatedAction,
    authCookies: AuthCookies 
) extends ApiController(cc) {
  

  // see ApiController.jsonBody - parsing and validation occur here and will map directly to ProblemDetail - very cool
  def register: Action[Credentials] = Action.async(jsonBody[Credentials]) { implicit request => 
        authService.register(request.body).toResult { user => 
            Created(Json.toJson(UserResponse.from(user)))
        }   
  }

  def login: Action[Credentials] = Action.async(jsonBody[Credentials]) { implicit request => 
        authService.login(request.body).toResult { result => 
            Ok(Json.toJson(UserResponse.from(result.user))).withCookies(authCookies.create(result.token))
        }
  }

  def logout: Action[AnyContent] = Action { _ => 
        NoContent.discardingCookies(authCookies.discard)
    }

 def me: Action[AnyContent] = authenticated.async { implicit request => 
    authService.currentUser(request.userId).map {
        case Some(user) => Ok(Json.toJson(UserResponse.from(user)))
        // valid token - user deleted 
        case None => ProblemDetail.fromAppError(CommonError.Unauthorized("User no longer exists"), request).toResult 
    }
 }
}
