package users

import java.time.Instant
import play.api.libs.json.{Writes, Json}


final case class UserResponse(id: Long, email: String, createdAt: Instant)


object UserResponse {
  def from(user: User): UserResponse = UserResponse(user.id, user.email, user.createdAt)

  given Writes[UserResponse] = Json.writes[UserResponse]
}

final case class LoginResult(user: User, token: String)