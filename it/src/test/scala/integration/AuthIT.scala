package integration
import org.hamcrest.Matchers.*

class AuthIT extends IntegrationSpec {

  "Registration and login" should {

    "register, log in with a hardened cookie, and read /me" in {
      val browser = new Browser().register("Alex@Example.com")

      val response = browser.req()
        .body("""{"email":"alex@example.com","password":"password123"}""")
        .post("/api/auth/login")

      response.`then`()
        .statusCode(200)
        .body("email", equalTo("alex@example.com"))
        .body("$", org.hamcrest.Matchers.not(hasKey("passwordHash"))) // not already exists in PlaySpec

      val cookie = response.detailedCookie("access_token")
      cookie.isHttpOnly mustBe true
      cookie.getSameSite mustBe "Strict"
      cookie.getPath mustBe "/"

      browser.req().get("/api/auth/me").`then`().statusCode(200).body("email", equalTo("alex@example.com"))
    }

    "reject a duplicate email, case-insensitively" in {
      new Browser().register("alex@example.com")
      new Browser().req()
        .body("""{"email":"ALEX@example.com","password":"password123"}""")
        .post("/api/auth/register")
        .`then`()
        .statusCode(409)
        .contentType("application/problem+json")
        .body("type", endsWith("/email-taken"))
    }

    "give the same answer for a wrong password and an unknown email" in {
      new Browser().register("alex@example.com")
      for (email <- Seq("alex@example.com", "nobody@example.com")) {
        new Browser().req()
          .body(s"""{"email":"$email","password":"wrong-password"}""")
          .post("/api/auth/login")
          .`then`()
          .statusCode(401)
          .body("type", endsWith("/invalid-credentials"))
      }
    }

    "return validation problems for a bad body" in {
      new Browser().req()
        .body("""{"email":"nope","password":"x"}""")
        .post("/api/auth/register")
        .`then`()
        .statusCode(400)
        .body("title", equalTo("Bad Request"))
        .body("errors", hasKey("email"))
        .body("errors.password", contains("must be at least 8 characters"))
    }

    "log out by clearing the cookie" in {
      val browser = signedIn()
      browser.req().post("/api/auth/logout").`then`().statusCode(204)
      browser.req().get("/api/auth/me").`then`().statusCode(401)
    }
  }

  "Security" should {

    "require authentication" in {
      request().get("/api/auth/me").`then`().statusCode(401).body("detail", equalTo("Authentication required"))
    }

    "reject a tampered token" in {
      request().cookie("access_token", "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.forged").get("/api/auth/me")
        .`then`().statusCode(401)
    }

    "reject unsafe requests without a CSRF token" in {
      signedIn().reqWithoutCsrfHeader()
        .post("/api/auth/logout")
        .`then`()
        .statusCode(403)
        .contentType("application/problem+json")
        .body("title", equalTo("Forbidden"))
    }

    "reject a cookie-less login without a CSRF token (login CSRF)" in {
      request().contentType("application/json")
        .body("""{"email":"alex@example.com","password":"password123"}""")
        .post("/api/auth/login")
        .`then`()
        .statusCode(403)
    }

    "reject a CSRF header that doesn't match the cookie" in {
      signedIn().reqWithoutCsrfHeader()
        .header("X-XSRF-TOKEN", "made-up-token")
        .post("/api/auth/logout")
        .`then`()
        .statusCode(403)
    }

    "send defensive headers" in {
      request().get("/api/csrf").`then`()
        .header("X-Content-Type-Options", "nosniff")
        .header("X-Frame-Options", "DENY")
        .header("Content-Security-Policy", containsString("default-src 'none'"))
    }

    "never let another origin read responses" in {
      // No CORS headers means the browser's same-origin policy keeps evil.example's JavaScript from reading anything.
      // Still true once CORS is enabled for the SPA (CorsIT), as long as the origin list stays explicit.
      request().header("Origin", "https://evil.example").get("/api/csrf")
        .`then`().header("Access-Control-Allow-Origin", nullValue())
    }

    "return problem details for unknown routes" in {
      request().get("/api/nope").`then`().statusCode(404).body("type", equalTo("about:blank"))
    }
  }
}
