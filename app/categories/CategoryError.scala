package categories

import common.errors.AppError
import common.errors.ErrorKind

enum CategoryError extends AppError {
  case LimitReached(max: Int)
  case DuplicateName(name: String)

  def kind: ErrorKind = ErrorKind.Conflict

  def code: String = this match {
    case LimitReached(_) => "category-limit-reached"
    case DuplicateName(_) => "category-name-taken"
 
  }
  def message: String = this match {
    case DuplicateName(name) => s"You already have a category called '$name'"
    case LimitReached(max) => s"You can have at most $max categories"
  }
}
