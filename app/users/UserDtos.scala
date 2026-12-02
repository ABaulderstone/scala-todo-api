package users


import play.api.libs.functional.syntax.*
import play.api.libs.json.*
import play.api.libs.json.Reads.*  // built-in validators: minLength, maxLength, email, min, max, ...

import java.time.Instant
import common.json.Validators.normalizedEmail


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


final case class UserResponse(id: Long, email: String, createdAt: Instant)


object UserResponse {
  def from(user: User): UserResponse = UserResponse(user.id, user.email, user.createdAt)

  given Writes[UserResponse] = Json.writes[UserResponse]
}

final case class LoginResult(user: User, token: String)