package categories

import common.errors.AppError
import org.scalatest.concurrent.ScalaFutures
import org.scalatestplus.play.PlaySpec

import java.time.{Clock, Instant, ZoneOffset}
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

class CategoryServiceSpec extends PlaySpec with ScalaFutures {

  private val clock = Clock.fixed(Instant.parse("2026-12-01T09:00:00Z"), ZoneOffset.UTC)

  // unlike Mockito we have to provide the fake
  private class InMemoryCategoryRepository extends CategoryRepository {
    @volatile var rows = Vector.empty[Category]

    def list(userId: Long) = Future.successful(rows.filter(_.userId == userId))
    def find(userId: Long, id: Long) = Future.successful(rows.find(c => c.id == id && c.userId == userId))
    def createGuarded(userId: Long, name: String, createdAt: Instant)(guard: Int => Either[AppError, Unit]) =
      Future.successful(synchronized { // works like the row lock
        guard(rows.count(_.userId == userId)).map { _ =>
          val c = Category(rows.size + 1L, userId, name, createdAt)
          rows = rows :+ c
          c
        }
      })
    def rename(userId: Long, id: Long, name: String) = ???
    def delete(userId: Long, id: Long) = ???
  }

  "CategoryService.create" should {
    "enforce the per-user limit, independently for each user" in {
      val repo    = new InMemoryCategoryRepository
      val service = new CategoryService(repo, clock) // pass in our fakes - roughly equivalent to @InjectMocks

      (1 to 5).foreach(i => service.create(1L, CategoryRequest(s"c$i")).futureValue.isRight mustBe true)

      service.create(1L, CategoryRequest("c6")).futureValue mustBe Left(CategoryError.LimitReached(5))
      service.create(2L, CategoryRequest("c1")).futureValue.isRight mustBe true // another user is unaffected
    }
  }
}
