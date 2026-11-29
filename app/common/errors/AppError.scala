trait AppError {
  def kind: ErrorKind;
  def code: String;
  def message: String; 
  def fieldErrors: Seq[FieldError];
}

enum ErrorKind {
    case NotFound, Conflict, Invalid, Unauthorized, Forbidden
}
