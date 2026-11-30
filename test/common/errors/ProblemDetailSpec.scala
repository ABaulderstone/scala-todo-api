package common.errors

import org.scalatestplus.play.PlaySpec
import play.api.test.FakeRequest
import common.errors.CommonError.NotFound
import play.api.libs.json.*


class ProblemDetailSpec extends PlaySpec {
  //fake request doesn't need a server running, fast unit test 
  // but problem detail needs a request
  private val request = FakeRequest("POST", "/fake-endpoint")

  "ProblemDetail" should {
    "render a domain error with type URI, like spring" in {
        val json = Json.toJson(ProblemDetail.fromAppError(NotFound("FakeResource", 5), request))
        json mustBe Json.obj(
        "type"     -> "https://todo-api.example.com/problems/not-found",
        "title"    -> "Not Found",
        "status"   -> 404,
        "detail"   -> "FakeResource with id: 5 was not found",
        "instance" -> "/fake-endpoint"
        )
    }

    "put field errors in an `errors` extension member" in {
      val json = Json.toJson(
        ProblemDetail.fromAppError(CommonError.Invalid(Seq(FieldError("name", "is required"))), request)
      )
      (json \ "status").as[Int] mustBe 400
      (json \ "errors").as[JsObject] mustBe Json.obj("name" -> Json.arr("is required"))
    }

    "group several messages for the same field under one key" in {
      val errors = Seq(
        FieldError("password", "is required"),
        FieldError("email", "must be a valid email address"),
        FieldError("password", "must be at least 8 characters")
      )
      val json = Json.toJson(ProblemDetail.fromAppError(CommonError.Invalid(errors), request))
      (json \ "errors").as[JsObject] mustBe Json.obj(
        "email"    -> Json.arr("must be a valid email address"),
        "password" -> Json.arr("is required", "must be at least 8 characters")
      )
    }

    "default to about:blank for plain HTTP errors" in {
      val json = Json.toJson(ProblemDetail.forStatus(404, None, request))
      (json \ "type").as[String] mustBe "about:blank"
      (json \ "title").as[String] mustBe "Not Found"
      (json \ "detail").toOption mustBe None // absent, not null
    }

    "use the problem+json media type" in {
      ProblemDetail.forStatus(404, None, request).toResult.body.contentType mustBe Some("application/problem+json")
    }
  
  }
}
