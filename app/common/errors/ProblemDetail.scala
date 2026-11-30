package common.errors

import play.api.http.Status
import play.api.libs.json.* 
import play.api.mvc.{RequestHeader, Result, Results}

import scala.collection.immutable.SortedMap
import org.apache.pekko.http.scaladsl.model.headers.LinkParams.title
// Matching RFC 9457 Problem Details from Spring
final case class ProblemDetail(
    `type`: String, //type is a reserved word so need backticks
    title: String, 
    status: Int, 
    detail: Option[String], 
    instance: Option[String],
    extensions: JsObject = JsObject.empty
) {

    def withExtension(key: String, value: JsValue): ProblemDetail = copy(extensions = extensions + (key -> value))

    def toResult: Result = Results.Status(status)(Json.toJson(this)).as(ProblemDetail.ContentType)
}
// companion object for static values etc
object ProblemDetail {
    val ContentType = "application/problem+json"

    val TypeBase = "https://todo-api.example.com/problems/"
    
    // manual write to flatten extension members
    given Writes[ProblemDetail] = Writes { p =>
        val core = Json.obj(
            "type" -> p.`type`,
            "title" -> p.title, 
            "status" -> p.status
        ) ++ JsObject(
            Seq(
                p.detail.map(d => "detail" -> JsString(d)),
                p.instance.map(i => "instance" -> JsString(i))
            ).flatten // flatten seq drops None (leave out empty optional)
        )
        core ++ p.extensions
    }

    def forStatus(status: Int, detail: Option[String], request: RequestHeader): ProblemDetail = ProblemDetail(
        `type`= "about:blank", //Spring default type
        title = reasonPhrase(status), 
        status = status, 
        detail = detail, 
        instance = Some(request.path)
    )

    def fromAppError(error: AppError, request: RequestHeader): ProblemDetail = {
        val status = statusFor(error.kind)
        val base = ProblemDetail(
            `type` = TypeBase + error.code,
            title = reasonPhrase(status),
            status = status,
            detail = Some(error.message),
            instance = Some(request.path) 
        )
        if(error.fieldErrors.isEmpty) base 
        else base.withExtension("errors", fieldErrorsJson(error.fieldErrors))
    }

  
     def fromJsError(errors: collection.Seq[(JsPath, collection.Seq[JsonValidationError])], request: RequestHeader): ProblemDetail = {
        val fieldErrors = for {
            (path, validationErrors) <- errors.toSeq 
            ve                       <- validationErrors
        } yield FieldError(fieldName(path), humanize(ve))
        fromAppError(CommonError.Invalid(fieldErrors.sortBy(_.field)), request)
    }

      // from seq of field error to useful json e.g [{field: "field", message: "error one"}, {field: "field", message: "error two"}] -> {"field": ["error one", "error two"]}
    private def fieldErrorsJson(fieldErrors: Seq[FieldError]): JsValue = Json.toJson(SortedMap.from(fieldErrors.groupMap(_.field)(_.message)))


    private def fieldName(path: JsPath): String = path.toString.stripPrefix("/").replace("/", ".") match {
        case "" => "body"
        case s => s 
    }

    private def humanize(error: JsonValidationError): String = error.message match {
        case "error.path.missing" => "is required"
        case "error.expected.jsstring" => "must be a string"
        case "error.expected.jsnumber"       => "must be a number"
        case "error.expected.date.isoformat" => "must be an ISO-8601 timestamp"
        case "error.email"                   => "must be a valid email address"
        case "error.minLength"               => s"must be at least ${error.args.headOption.getOrElse("?")} characters"
        case "error.maxLength"               => s"must be at most ${error.args.headOption.getOrElse("?")} characters"
        case other                           => other
    }

    private def statusFor(kind: ErrorKind): Int = kind match {
        case ErrorKind.NotFound     => Status.NOT_FOUND
        case ErrorKind.Conflict     => Status.CONFLICT
        case ErrorKind.Invalid      => Status.BAD_REQUEST
        case ErrorKind.Unauthorized => Status.UNAUTHORIZED
        case ErrorKind.Forbidden    => Status.FORBIDDEN
    }

    private def reasonPhrase(status: Int): String = status match {
        case 400 => "Bad Request"
        case 401 => "Unauthorized"
        case 403 => "Forbidden"
        case 404 => "Not Found"
        case 405 => "Method Not Allowed"
        case 409 => "Conflict"
        case 413 => "Content Too Large"
        case 415 => "Unsupported Media Type"
        case 422 => "Unprocessable content"
        case 500 => "Internal Server Error"
        case s   => s"HTTP $s"
    }


}
