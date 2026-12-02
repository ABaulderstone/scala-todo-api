package common.security

import play.api.libs.json.Json
import play.api.mvc.{AbstractController, ControllerComponents}
import play.filters.csrf.{CSRF, CSRFAddToken}

import javax.inject.{Inject, Singleton}

// will need to add to the header in SPA - come back to this if it doesn't work
@Singleton
class CsrfController @Inject() (cc: ControllerComponents, addToken: CSRFAddToken) extends AbstractController(cc) {

  def token = addToken(Action { implicit request =>
    val token = CSRF.getToken.map(_.value).getOrElse("")
    Ok(Json.obj("token" -> token)).withHeaders(CACHE_CONTROL -> "no-store")
  })
}