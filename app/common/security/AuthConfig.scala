package common.security

import play.api.Configuration

import scala.concurrent.duration.FiniteDuration

// Typed view of the `auth { ... }` block in application.conf. The Play equivalent of @ConfigurationProperties.
final case class AuthConfig(
    jwtSecret: String,
    jwtIssuer: String,
    jwtTtl: FiniteDuration,
    cookieName: String,
    cookieSecure: Boolean
)

object AuthConfig {
  def fromConfiguration(config: Configuration): AuthConfig =
    AuthConfig(
      jwtSecret = config.get[String]("auth.jwt.secret"),
      jwtIssuer = config.get[String]("auth.jwt.issuer"),
      jwtTtl = config.get[FiniteDuration]("auth.jwt.ttl"),
      cookieName = config.get[String]("auth.cookie.name"),
      cookieSecure = config.get[Boolean]("auth.cookie.secure")
    )
}
