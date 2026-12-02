package auth

import javax.inject.{Singleton, Inject}
import users.UserRepository
import scala.concurrent.ExecutionContext
import users.Credentials
import scala.concurrent.Future
import users.LoginResult
import users.UserError
import users.User
import common.errors.AppError
import java.time.Clock
import common.security.PasswordHasher
import common.security.JwtService


@Singleton
class AuthService  @Inject()(
    usersRepo: UserRepository, 
    hasher: PasswordHasher, 
    jwt: JwtService,
    clock: Clock
)(using ExecutionContext) {
  
  // to use when email doesn't exist so timing can't sniff emails - TODO: email verification for register for the same issue. out of scope for now
  private lazy val dummyHash = hasher.hash("some-fake-value")

  def register(credentials: Credentials): Future[Either[AppError, User]] = {
    Future(hasher.hash(credentials.password)).flatMap { hash => 
            usersRepo.create(credentials.email, hash, clock.instant())
        }
  }

  def login(credentials: Credentials): Future[Either[AppError, LoginResult]] = {
    usersRepo.findByEmail(credentials.email).map {
        case Some(user) if hasher.matches(credentials.password, user.passwordHash) => 
            Right(LoginResult(user, jwt.issue(user.id)))
        case Some(_) => 
            Left(UserError.InvalidCredentials)
        case None => 
            hasher.matches(credentials.password, dummyHash) // to take the same amount of time
            Left(UserError.InvalidCredentials)
    }
  }

  def currentUser(userId: Long): Future[Option[User]] = usersRepo.findById(userId)
}
