package categories

import play.api.libs.json.*
import common.json.Validators.trimmedString
import java.time.Instant

final case class CategoryRequest(name: String)

object CategoryRequest {
    val MaxNameLength = 50;

    given Reads[CategoryRequest] = (__ \ "name").read(trimmedString(1, MaxNameLength)).map(CategoryRequest(_)) // CategoryRequest(_) is a shorthand for name => CategoryRequest(name)
}

final case class CategoryResponse(id: Long, name: String, createdAt: Instant)

object CategoryResponse {
def from(c: Category): CategoryResponse = CategoryResponse(c.id, c.name, c.createdAt)

given Writes[CategoryResponse] = Json.writes[CategoryResponse]
}
