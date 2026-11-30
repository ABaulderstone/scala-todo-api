package common.json

import play.api.libs.json.{JsonValidationError, Reads}


object Validators {



  private val EmailRegex =
    """^[a-zA-Z0-9\.!#$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*$""".r

  def trimmedString(min: Int, max: Int): Reads[String] = {
    Reads.of[String]
        .map(_.trim)
        .filter(JsonValidationError("error.minLength", min))(_.length >= min)
        .filter(JsonValidationError("error.maxLength", max))(_.length <= max)
  }

  def normalizedEmail(normalize: String => String): Reads[String] = {
    Reads.of[String]
      .map(normalize)
      .filter(JsonValidationError("error.email"))(EmailRegex.matches)
   }


}
