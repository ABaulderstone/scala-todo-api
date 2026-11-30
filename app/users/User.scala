package users

import java.time.Instant

// should never seralise a user directly, password hash
final case class User(id: Long, email: String, passwordHash: String, createdAt: Instant)

// normalisation rules live with the Model in play 

object User {
    def normalizeEmail(raw: String): String = raw.trim.toLowerCase
}
