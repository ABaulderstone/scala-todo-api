package categories

import java.time.Instant

final case class Category(id: Long, userId: Long, name: String, createdAt: Instant)
