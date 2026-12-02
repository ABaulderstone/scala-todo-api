package categories

import slick.jdbc.PostgresProfile.api.*
import users.UserTable

import java.time.Instant

class CategoryTable(tag: Tag) extends Table[Category](tag, "categories") {
  
  def id        = column[Long]("id", O.PrimaryKey, O.AutoInc)
  def userId    = column[Long]("user_id")
  def name      = column[String]("name")
  def createdAt = column[Instant]("created_at")

  def * = (id, userId, name, createdAt).mapTo[Category]
   
  // like a @ManyToOne in hibernate
  def user = foreignKey("categories_user_id_fkey", userId, UserTable.query)(_.id)
}

object CategoryTable {
    val query = TableQuery[CategoryTable]
}
