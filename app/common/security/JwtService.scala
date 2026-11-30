package common.security

import pdi.jwt.{JwtAlgorithm, JwtClaim, JwtJson}

import java.time.Clock
import javax.inject.{Inject, Singleton}
import scala.util.{Failure, Success}


@Singleton
class JwtService @Inject() (config: AuthConfig, clock: Clock) {

  private val algorithm = JwtAlgorithm.HS256

  // jwt-scala reads the current time from a java.time.Clock. Passing ours in makes expiry testable.
  private val jwt = JwtJson(clock)

  def issue(userId: Long): String = {
    val claim = JwtClaim(subject = Some(userId.toString), issuer = Some(config.jwtIssuer))
      .issuedNow(using clock)
      .expiresIn(config.jwtTtl.toSeconds)(using clock)
    jwt.encode(claim, config.jwtSecret, algorithm)
  }


  def verify(token: String): Either[String, Long] =
    jwt.decode(token, config.jwtSecret, Seq(algorithm)) match {
      case Failure(e) => Left(s"Invalid token: ${e.getClass.getSimpleName}")
      case Success(claim) if !claim.issuer.contains(config.jwtIssuer) => Left("Invalid token issuer")
      case Success(claim) =>
        claim.subject.flatMap(_.toLongOption).toRight("Token has no valid subject")
    }
}