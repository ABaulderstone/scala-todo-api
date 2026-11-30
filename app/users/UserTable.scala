package users

import slick.jdbc.PostgresProfile.api.*

import java.time.Instant

class UserTable(tag: Tag) extends Table[User](tag, "users") {
  def id           = column[Long]("id", O.PrimaryKey, O.AutoInc)
  def email        = column[String]("email")
  def passwordHash = column[String]("password_hash")
  def createdAt    = column[Instant]("created_at")

  def * = (id, email, passwordHash, createdAt).mapTo[User]
}

object UserTable {
  val query = TableQuery[UserTable]
}