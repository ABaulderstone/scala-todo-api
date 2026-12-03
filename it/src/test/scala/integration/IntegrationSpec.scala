package integration

import io.restassured.RestAssured
import io.restassured.filter.cookie.CookieFilter
import io.restassured.http.ContentType
import io.restassured.specification.RequestSpecification
import org.scalatest.BeforeAndAfterEach
import org.scalatestplus.play.PlaySpec
import org.scalatestplus.play.guice.GuiceOneServerPerSuite
import play.api.Application
import play.api.inject.guice.GuiceApplicationBuilder

import java.sql.DriverManager
import scala.util.Using

// similar to  thing to `@SpringBootTest(webEnvironment = RANDOM_PORT)` + RestAssured. Real Play server, real port, postgres test container
  
abstract class IntegrationSpec extends PlaySpec with GuiceOneServerPerSuite with BeforeAndAfterEach {

// runs once per suite, evolutions set up the DB
  override def fakeApplication(): Application =
    new GuiceApplicationBuilder()
      .configure(
        "slick.dbs.default.db.url"             -> Postgres.container.getJdbcUrl,
        "slick.dbs.default.db.user"            -> Postgres.container.getUsername,
        "slick.dbs.default.db.password"        -> Postgres.container.getPassword,
        "play.evolutions.db.default.autoApply" -> true
      )
      .configure(extraConfig)
      .build()

  // just in case
  def extraConfig: Map[String, Any] = Map.empty

  // truncate so tests don't mess with each other's data
  override def beforeEach(): Unit = {
    super.beforeEach()
    Using.resource(
      DriverManager.getConnection(Postgres.container.getJdbcUrl, Postgres.container.getUsername, Postgres.container.getPassword)
    ) { conn =>
      conn.createStatement().execute("TRUNCATE users RESTART IDENTITY CASCADE") //categories and todos are delete on cascade so no need to do anything further
    }
  }

  // given is a reserved word so gotta to backticks even though it's a method on RestAssured
  def request(): RequestSpecification =
    RestAssured.`given`().baseUri("http://localhost").port(port)

  // simulate browser behavior. For more rigorous e2e we could use playwright
  // holds token and cookies
  final class Browser {
    private val cookies = new CookieFilter()

    val csrfToken: String =
      request().filter(cookies).get("/api/csrf").`then`().statusCode(200).extract().cookie("XSRF-TOKEN")

    def req(): RequestSpecification = reqWithoutCsrfHeader().header("X-XSRF-TOKEN", csrfToken)

    // mock cross site request 
    def reqWithoutCsrfHeader(): RequestSpecification = request().filter(cookies).contentType(ContentType.JSON)

    def register(email: String, password: String = "password123"): Browser = {
      req().body(s"""{"email":"$email","password":"$password"}""").post("/api/auth/register").`then`().statusCode(201)
      this
    }

    def login(email: String, password: String = "password123"): Browser = {
      req().body(s"""{"email":"$email","password":"$password"}""").post("/api/auth/login").`then`().statusCode(200)
      this
    }
  }

  /** A browser with a registered, logged-in user. */
  def signedIn(email: String = "alex@example.com"): Browser = new Browser().register(email).login(email)
}