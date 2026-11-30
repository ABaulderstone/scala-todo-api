package users

import common.errors.AppError
import common.db.PostgresErrors
import play.api.db.slick.DatabaseConfigProvider
import slick.jdbc.JdbcProfile
import slick.jdbc.PostgresProfile.api.*

import java.time.Instant
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

/** The port. Services depend on this trait, never on Slick, so tests can pass in an in-memory fake. */
trait UserRepository {
  def findByEmail(email: String): Future[Option[User]]
  def findById(id: Long): Future[Option[User]]
  def create(email: String, passwordHash: String, createdAt: Instant): Future[Either[AppError, User]]
}

@Singleton
class SlickUserRepository @Inject() (dbConfigProvider: DatabaseConfigProvider)(using ExecutionContext)
    extends UserRepository {

  private val db = dbConfigProvider.get[JdbcProfile].db
  private val users = UserTable.query

  override def findByEmail(email: String): Future[Option[User]] =
    db.run(users.filter(_.email.toLowerCase === email.toLowerCase).result.headOption)

  override def findById(id: Long): Future[Option[User]] =
    db.run(users.filter(_.id === id).result.headOption)

  override def create(email: String, passwordHash: String, createdAt: Instant): Future[Either[AppError, User]] = {
    val insert = (users returning users.map(_.id) into ((user, id) => user.copy(id = id))) +=
      User(0L, email, passwordHash, createdAt)

    db.run(insert)
      .map(Right(_))
      // The unique index on lower(email) 
      .recover { case PostgresErrors.UniqueViolation(_) => Left(UserError.EmailTaken) }
  }
}
