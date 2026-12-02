package auth
import play.api.libs.functional.syntax.*
import play.api.libs.json.*
import play.api.libs.json.Reads.*  // built-in validators: minLength, maxLength, email, min, max, ...

import common.json.Validators.normalizedEmail
import users.User


final case class Credentials(email: String, password: String)

object Credentials {

  val MinPasswordLength = 8
  //bcrypt only looks at the first 72 bytes of a password
  val MaxPasswordLength = 72


  given Reads[Credentials] = (
    (__ \ "email").read(normalizedEmail(User.normalizeEmail)) and
      (__ \ "password").read[String](minLength[String](MinPasswordLength) keepAnd maxLength[String](MaxPasswordLength))
  )(Credentials.apply)
}



