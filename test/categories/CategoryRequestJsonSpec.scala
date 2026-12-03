package categories
package categories

import org.scalatest.EitherValues
import org.scalatestplus.play.PlaySpec
import play.api.libs.json.*

class CategoryRequestJsonSpec extends PlaySpec with EitherValues {

  private def parse(json: String): JsResult[CategoryRequest] = Json.parse(json).validate[CategoryRequest]

  // errors in useful shape
  private def errorsOf(json: String): Map[String, Seq[String]] =
    parse(json).asEither.left.value.map { case (path, errs) => path.toString -> errs.map(_.message).toSeq }.toMap

  "CategoryRequest JSON" should {

    "accept a name and trim it" in {
      parse("""{ "name": "  Work  " }""") mustBe JsSuccess(CategoryRequest("Work"), __ \ "name")
    }

    "reject a missing name" in {
      errorsOf("{}") mustBe Map("/name" -> Seq("error.path.missing"))
    }

    "reject a whitespace-only name" in {
      errorsOf("""{ "name": "   " }""") mustBe Map("/name" -> Seq("error.minLength"))
    }

    "reject a name over 50 characters" in {
      errorsOf(s"""{ "name": "${"x" * 51}" }""") mustBe Map("/name" -> Seq("error.maxLength"))
    }

    "reject a name of the wrong type" in {
      errorsOf("""{ "name": 42 }""") mustBe Map("/name" -> Seq("error.expected.jsstring"))
    }
  }
}