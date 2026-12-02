package categories

import common.errors.{AppError, CommonError}

import java.time.Clock
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton 
class CategoryService @Inject() (repo: CategoryRepository, clock: Clock)(using ExecutionContext) {
    def list(userId: Long): Future[Seq[Category]] = repo.list(userId)

    def get(userId: Long, id: Long): Future[Either[AppError, Category]] =
        repo.find(userId, id).map(_.toRight(CommonError.NotFound("Category", id))) // toRight still feels confusing - turn optional to right or provide the left

    def create(userId: Long, request: CategoryRequest): Future[Either[AppError, Category]] =
        repo.createGuarded(userId, request.name, clock.instant())(CategoryRules.checkCanCreate) // pass in the rule here - good split of responsibility

    def rename(userId: Long, id: Long, request: CategoryRequest): Future[Either[AppError, Category]] =
        repo.rename(userId, id, request.name)

    def delete(userId: Long, id: Long): Future[Either[AppError, Unit]] =
        repo.delete(userId, id).map(deleted => if (deleted) Right(()) else Left(CommonError.NotFound("Category", id)))

    // will use in todos domain 
    def exists(userId: Long, id: Long): Future[Boolean] = repo.find(userId, id).map(_.isDefined)
}
