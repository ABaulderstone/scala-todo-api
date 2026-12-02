package auth


import org.scalatestplus.play.PlaySpec
import play.api.libs.json.*

class CredentialsJsonSpec extends PlaySpec {

  private def parse(json: String) = Json.parse(json).validate[Credentials]

  "Credentials JSON" should {
    "normalize the email" in {
      parse("""{ "email": "  Alex@Example.COM ", "password": "password123" }""").asOpt.map(_.email) mustBe
        Some("alex@example.com")
    }
    "reject an invalid email" in {
      parse("""{ "email": "not-an-email", "password": "password123" }""").isError mustBe true
    }
    "reject a short password" in {
      parse("""{ "email": "a@b.com", "password": "short" }""").isError mustBe true
    }
    "reject a password longer than bcrypt can hash" in {
      parse(s"""{ "email": "a@b.com", "password": "${"x" * 73}" }""").isError mustBe true
    }
    "not trim the password (spaces are legitimate characters)" in {
      parse("""{ "email": "a@b.com", "password": " pass word " }""").asOpt.map(_.password) mustBe Some(" pass word ")
    }
  }
}