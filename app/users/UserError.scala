package users

import common.errors.AppError
import common.errors.ErrorKind

enum UserError extends AppError {
  case EmailTaken
  case InvalidCredentials

  def kind: ErrorKind = this match {
    case EmailTaken => ErrorKind.Conflict
    case InvalidCredentials => ErrorKind.Unauthorized
  }

    def code: String = this match {
      case EmailTaken => "email-taken"
      case InvalidCredentials => "invalid-credentials"
    }
    def message: String = this match {
      case EmailTaken => "An account with that email already exists"
      case InvalidCredentials => "Email or password is incorrect"
    }

  

}
