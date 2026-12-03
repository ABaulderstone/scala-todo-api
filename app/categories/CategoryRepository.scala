package categories

import common.db.PostgresErrors
import common.errors.{AppError, CommonError}
import play.api.db.slick.DatabaseConfigProvider
import slick.jdbc.JdbcProfile
import slick.jdbc.PostgresProfile.api.*
import users.UserTable

import java.time.Instant
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}


trait CategoryRepository {
  def list(userId: Long): Future[Seq[Category]]
  def find(userId: Long, id: Long): Future[Option[Category]]

  // pass in our **rule** as a guard
  def createGuarded(userId: Long, name: String, createdAt: Instant)(guard: Int => Either[AppError, Unit]): Future[Either[AppError, Category]]

  def rename(userId: Long, id: Long, name: String): Future[Either[AppError, Category]]
  def delete(userId: Long, id: Long): Future[Boolean]
}

@Singleton
class SlickCategoryRepository @Inject()(dbConfigProvider: DatabaseConfigProvider)(using ExecutionContext) extends CategoryRepository {
    private val db = dbConfigProvider.get[JdbcProfile].db 
    private val categories = CategoryTable.query

    // can't do anything to a category you don't own
    private def owned(userId: Long) = categories.filter(_.userId === userId.bind)

    override def list(userId: Long): Future[Seq[Category]] = db.run(owned(userId).sortBy(_.name.toLowerCase).result)

    override def find(userId: Long, id: Long): Future[Option[Category]] = db.run(owned(userId).filter(_.id === id).result.headOption)



    override def createGuarded(userId: Long, name: String, createdAt: Instant)(guard: Int => Either[AppError, Unit]): Future[Either[AppError, Category]] = {

        val insert = (categories returning categories.map(_.id) into ((c, id) => c.copy(id = id))) += Category(0L, userId, name, createdAt)

        val action = for {
            _       <- UserTable.query.filter(_.id === userId).forUpdate.result // SELECT ... FROM users WHERE id = ? FOR UPDATE - locks transactions for same user until this one commits
            count   <- owned(userId).length.result // SELECT count(1) FROM categories WHERE user_id = ? - count can't change until lock is released
            result  <- guard(count) match {
                case Left(error) => DBIO.successful(Left(error)) // no op DBIO
                case Right(()) => insert.map(Right(_)) // INSERT INTO categories 
            } // run the guard with the count - wrap an error in DBIO or create one - DBIO is a **description** of database work to run in a transaction
        } yield result

        db.run(action.transactionally).recover {case PostgresErrors.UniqueViolation(_) => Left(CategoryError.DuplicateName(name))}
    }

    override def rename(userId: Long, id: Long, name: String): Future[Either[AppError, Category]] = {
        val action = for {
        updated <- owned(userId).filter(_.id === id).map(_.name).update(name) // UPDATE caetgories SET name = ? WHERE user_id = ? AND id = ? 
        row     <- if (updated == 0) DBIO.successful(None) else owned(userId).filter(_.id === id).result.headOption // if the above touched a row, read it back to me
        } yield row.toRight(CommonError.NotFound("Category", id)) // if it's not a right then it's a left with the not found error

        db.run(action.transactionally)
        .recover { case PostgresErrors.UniqueViolation(_) => Left(CategoryError.DuplicateName(name)) }
  }

    override def delete(userId: Long, id: Long): Future[Boolean] =
        db.run(owned(userId).filter(_.id === id).delete).map(_ == 1)
        
}