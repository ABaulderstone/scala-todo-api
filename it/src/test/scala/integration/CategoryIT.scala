package integration

import org.hamcrest.Matchers.*

import scala.concurrent.duration.*
import scala.concurrent.{Await, ExecutionContext, Future}

class CategoryIT extends IntegrationSpec {

  private def create(browser: Browser, name: String) =
    browser.req().body(s"""{"name":"$name"}""").post("/api/categories")

  "Categories" should {

    "support CRUD" in {
      val browser = signedIn()

      val id = create(browser, "Work").`then`()
        .statusCode(201)
        .header("Location", matchesPattern("/api/categories/\\d+"))
        .extract().jsonPath().getLong("id")

      browser.req().get(s"/api/categories/$id").`then`().statusCode(200).body("name", equalTo("Work"))

      browser.req().body("""{"name":"Office"}""").put(s"/api/categories/$id").`then`()
        .statusCode(200).body("name", equalTo("Office"))

      browser.req().get("/api/categories").`then`().statusCode(200).body("name", contains("Office"))

      browser.req().delete(s"/api/categories/$id").`then`().statusCode(204)
      browser.req().get(s"/api/categories/$id").`then`().statusCode(404)
    }

    "allow 5 categories and reject the 6th with a problem detail" in {
      val browser = signedIn()
      (1 to 5).foreach(i => create(browser, s"c$i").`then`().statusCode(201))

      create(browser, "c6").`then`()
        .statusCode(409)
        .contentType("application/problem+json")
        .body("type", equalTo("https://todo-api.example.com/problems/category-limit-reached"))
        .body("title", equalTo("Conflict"))
        .body("status", equalTo(409))
        .body("detail", equalTo("You can have at most 5 categories"))
        .body("instance", equalTo("/api/categories"))
    }

    "hold the limit under concurrent requests" in {
      val browser = signedIn()
      given ExecutionContext = ExecutionContext.global

      val attempts = (1 to 10).map(i => Future(create(browser, s"race-$i").statusCode()))
      val statuses = Await.result(Future.sequence(attempts), 30.seconds)

      statuses.count(_ == 201) mustBe 5
      statuses.count(_ == 409) mustBe 5
    }

    "count the limit per user" in {
      val alice = signedIn("alice@example.com")
      (1 to 5).foreach(i => create(alice, s"c$i").`then`().statusCode(201))
      create(signedIn("bob@example.com"), "c1").`then`().statusCode(201)
    }

    "reject duplicate names, ignoring case" in {
      val browser = signedIn()
      create(browser, "Work").`then`().statusCode(201)
      create(browser, "WORK").`then`().statusCode(409).body("type", endsWith("/category-name-taken"))
    }


    "hide other users' categories" in {
      val id = create(signedIn("alice@example.com"), "Private").`then`().extract().jsonPath().getLong("id")
      val bob = signedIn("bob@example.com")
      bob.req().get(s"/api/categories/$id").`then`().statusCode(404)
      bob.req().delete(s"/api/categories/$id").`then`().statusCode(404)
    }

    "scope delete to ownership" in {
        val alice = signedIn("alice@example.com")
        val bob = signedIn("bob@example.com")
        val id = create(alice, "Stuff").`then`().extract().jsonPath().getLong("id")
        bob.req().delete(s"/api/categories/$id").`then`().statusCode(404)
        alice.req().get(s"/api/categories/$id").`then`().statusCode(200).body("name", equalTo("Stuff"))
    }

    "only apply unique constraint per user" in {
        val alice = signedIn("alice@example.com")
        val bob = signedIn("bob@example.com")
        create(alice, "Work").`then`().statusCode(201)
        create(bob, "Work").`then`().statusCode(201)
        create(alice, "Work").`then`().statusCode(409)
        
    }

    "validate the body" in {
      create(signedIn(), "   ").`then`().statusCode(400).body("errors", hasKey("name"))
    }
  }
}