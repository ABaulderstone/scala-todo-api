package common.security

import com.google.inject.ImplementedBy
import org.mindrot.jbcrypt.BCrypt


@ImplementedBy(classOf[BCryptPasswordHasher])
trait PasswordHasher {
    def hash(rawPassword: String): String 
    def matches(rawPassword: String, hash: String): Boolean 
}
class BCryptPasswordHasher extends PasswordHasher {
  
  // more than Spring default 10 - it's 2026
  private val LogRounds = 12; 

  def hash(rawPassword: String): String = BCrypt.hashpw(rawPassword, BCrypt.gensalt(LogRounds))
  def matches(rawPassword: String, hash: String): Boolean = BCrypt.checkpw(rawPassword, hash)
}
