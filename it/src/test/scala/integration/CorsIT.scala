package integration

import io.restassured.filter.cookie.CookieFilter
import io.restassured.http.ContentType
import io.restassured.specification.RequestSpecification
import org.hamcrest.Matchers.*
import play.api.{Configuration, Environment}


class CorsIT extends IntegrationSpec { 
  //same domain but different subdomain
  private val SpaOrigin = "https://app.example.com"
  private val OtherOrigin = "https://evil.example"

  override def extraConfig: Map[String, Any] = {
    //CORS must run before CSRF so a CSRF 403 still carries CORS headers.
    val defaultFilters = Configuration.load(Environment.simple()).get[Seq[String]]("play.filters.enabled")
    Map(
      "play.filters.enabled"                       -> ("play.filters.cors.CORSFilter" +: defaultFilters),
      "play.filters.cors.allowedOrigins"           -> Seq(SpaOrigin),
      "play.filters.cors.supportsCredentials"      -> true,
      "play.filters.csrf.bypassCorsTrustedOrigins" -> false
    )
  }

  final class SpaClient {
    private val cookies = new CookieFilter()

    val csrfToken: String =
      fromSpa().get("/api/csrf").`then`()
        .statusCode(200)
        .header("Access-Control-Allow-Origin", SpaOrigin) // without this the browser hides the body from the SPA
        .extract().path[String]("token")

    def fromSpa(): RequestSpecification =
      request().filter(cookies).header("Origin", SpaOrigin).contentType(ContentType.JSON)

    def withToken(): RequestSpecification = fromSpa().header("X-XSRF-TOKEN", csrfToken)
  }

  "CORS for the SPA's origin" should {

    "answer the preflight for a JSON request with a CSRF header" in {
      request()
        .header("Origin", SpaOrigin)
        .header("Access-Control-Request-Method", "POST")
        .header("Access-Control-Request-Headers", "content-type,x-xsrf-token")
        .options("/api/auth/login")
        .`then`()
        .statusCode(200)
        .header("Access-Control-Allow-Origin", SpaOrigin) // the exact origin: `*` is never allowed with credentials
        .header("Access-Control-Allow-Credentials", "true")
        .header("Access-Control-Allow-Headers", containsString("x-xsrf-token"))
    }

    "let the SPA register, log in and read /me cross-origin" in {
      val spa = new SpaClient()
      val credentials = """{"email":"alex@example.com","password":"password123"}"""

      spa.withToken().body(credentials).post("/api/auth/register").`then`().statusCode(201)
      spa.withToken().body(credentials).post("/api/auth/login").`then`()
        .statusCode(200)
        .header("Access-Control-Allow-Origin", SpaOrigin)
        .header("Access-Control-Allow-Credentials", "true") // without this the browser ignores the Set-Cookie

      spa.fromSpa().get("/api/auth/me").`then`()
        .statusCode(200)
        .header("Access-Control-Allow-Origin", SpaOrigin)
        .body("email", equalTo("alex@example.com"))
    }

    "still check the CSRF token, and let the SPA read the 403" in {
      new SpaClient().fromSpa()
        .body("""{"email":"alex@example.com","password":"password123"}""")
        .post("/api/auth/login")
        .`then`()
        .statusCode(403)
        .header("Access-Control-Allow-Origin", SpaOrigin) // only there because CORSFilter runs first
        .contentType("application/problem+json")
        .body("detail", containsString("CSRF"))
    }
  }

  "CORS for any other origin" should {

    "refuse the preflight" in {
      request()
        .header("Origin", OtherOrigin)
        .header("Access-Control-Request-Method", "POST")
        .options("/api/auth/login")
        .`then`()
        .statusCode(403)
        .header("Access-Control-Allow-Origin", nullValue())
    }

    "reject the request itself, before it reaches CSRF or a controller" in {
      request()
        .header("Origin", OtherOrigin)
        .get("/api/csrf")
        .`then`()
        .statusCode(403)
        .header("Access-Control-Allow-Origin", nullValue())
    }
  }
}
