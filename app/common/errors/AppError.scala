package common.errors 

enum ErrorKind {
    case NotFound, Conflict, Invalid, Unauthorized, Forbidden
}

// store as {field: "", message: ""} here - reshape to {"field": ["message 1", "message 2"]} when building JSON
final case class FieldError(field: String, message: String)

trait AppError {
  def kind: ErrorKind;
  def code: String;
  def message: String; 
  def fieldErrors: Seq[FieldError] = Seq.empty
}

enum CommonError extends AppError {
  case NotFound(resource: String, id: Long)
  case Invalid(errors: Seq[FieldError])
  case Unauthorized(reason: String)
  

  def kind: ErrorKind = this.match {
      case _: NotFound => ErrorKind.NotFound  
      case _: Invalid => ErrorKind.Invalid 
      case _: Unauthorized => ErrorKind.Unauthorized 
      
  }

  def code: String = this.match {
    case _: NotFound => "not-found"
    case _: Invalid => "validation-failed"
    case _: Unauthorized => "unauthorized"
  }

  def message: String = this.match {
    case NotFound(resource, id) => s"$resource with id: $id was not found"
    case Invalid(_) => "The request contains invalid fields"
    case Unauthorized(reason) => reason  
  }

  override def fieldErrors: Seq[FieldError] = this.match {
    case Invalid(errors) => errors 
    case _               => Seq.empty
  }
  
}

