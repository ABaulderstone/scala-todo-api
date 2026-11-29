package common.db

import org.postgresql.util.PSQLException

/** Extractor objects for Postgres errors, so repositories can write `case UniqueViolation(constraint) =>`. */
object PostgresErrors {

  /** SQLSTATE 23505. `unapply` makes this object usable as a pattern; it returns the violated constraint's name. */
  object UniqueViolation {
    def unapply(t: Throwable): Option[String] = t match {
      case e: PSQLException if e.getSQLState == "23505" =>
        Some(Option(e.getServerErrorMessage).flatMap(m => Option(m.getConstraint)).getOrElse("unknown"))
      case _ => None
    }
  }
}