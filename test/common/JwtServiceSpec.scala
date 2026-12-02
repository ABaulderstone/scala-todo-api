package common

import common.security.{AuthConfig, JwtService}
import org.scalatestplus.play.PlaySpec

import java.time.{Clock, Instant, ZoneOffset}
import scala.concurrent.duration.* // for 1.hour

class JwtServiceSpec extends PlaySpec {

  private val config = AuthConfig(
    jwtSecret = "test-secret-that-is-at-least-32-bytes-long",
    jwtIssuer = "todo-api",
    jwtTtl = 1.hour, 
    cookieName = "access_token",
    cookieSecure = false
  )

  private val issuedAt = Instant.parse("2026-12-01T09:00:00Z")

  private def serviceAt(instant: Instant, cfg: AuthConfig = config) =
    new JwtService(cfg, Clock.fixed(instant, ZoneOffset.UTC)) // this is why we pass in clock

  "JwtService" should {

    "round-trip the user id" in {
      val token = serviceAt(issuedAt).issue(42L)
      serviceAt(issuedAt.plusSeconds(60)).verify(token) mustBe Right(42L)
    }

    "reject an expired token" in {
      val token = serviceAt(issuedAt).issue(42L)
      serviceAt(issuedAt.plusSeconds(3601)).verify(token).isLeft mustBe true
    }

    "reject a token signed with a different secret" in {
      val forged = serviceAt(issuedAt, config.copy(jwtSecret = "another-secret-that-is-also-32-bytes!!")).issue(42L)
      serviceAt(issuedAt).verify(forged).isLeft mustBe true
    }

    "reject a token from a different issuer" in {
      val other = serviceAt(issuedAt, config.copy(jwtIssuer = "someone-else")).issue(42L)
      serviceAt(issuedAt).verify(other) mustBe Left("Invalid token issuer")
    }

    "reject garbage" in {
      serviceAt(issuedAt).verify("not.a.jwt").isLeft mustBe true
    }

    "reject an unsigned ('alg: none') token" in {
      // header {"alg":"none","typ":"JWT"} . payload {"sub":"42","iss":"todo-api"} . (no signature)
      val unsigned = "eyJhbGciOiJub25lIiwidHlwIjoiSldUIn0.eyJzdWIiOiI0MiIsImlzcyI6InRvZG8tYXBpIn0."
      serviceAt(issuedAt).verify(unsigned).isLeft mustBe true
    }
  }
}