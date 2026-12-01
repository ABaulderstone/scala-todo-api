package common.security

import play.api.mvc.{Cookie, DiscardingCookie}
import javax.inject.{Inject, Singleton}


@Singleton 
class AuthCookies @Inject() (config: AuthConfig) {
  def create(token: String):Cookie = Cookie(
    name = config.cookieName,
    value = token, 
    maxAge = Some(config.jwtTtl.toSeconds.toInt),
    secure = config.cookieSecure, 
    httpOnly = true, 
    sameSite = Some(Cookie.SameSite.Strict)
  )

  def discard: DiscardingCookie = DiscardingCookie(name = config.cookieName, path = "/", secure = config.cookieSecure)

  def name: String = config.cookieName
}
