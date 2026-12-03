package categories


import common.http.ApiController
import common.security.AuthenticatedAction
import play.api.libs.json.Json
import play.api.mvc.*

import javax.inject.{Inject, Singleton}

@Singleton
class CategoryController @Inject() (
    cc: ControllerComponents,
    service: CategoryService,
    authenticated: AuthenticatedAction
) extends ApiController(cc) {

  def list: Action[AnyContent] = authenticated.async { request =>
    service.list(request.userId).map(cs => Ok(Json.toJson(cs.map(CategoryResponse.from))))
  }

  def get(id: Long): Action[AnyContent] = authenticated.async { implicit request =>
    service.get(request.userId, id).toResult(c => Ok(Json.toJson(CategoryResponse.from(c))))
  }

  // body parser runs before authentication - jsonBody to parse and authenticated to check cookie
  // 400 over 401 is probably fine but there are options to do it differently like EssentialFilter or EssentialAction
  def create: Action[CategoryRequest] = authenticated.async(jsonBody[CategoryRequest]) { implicit request =>
    service.create(request.userId, request.body).toResult { c =>
      Created(Json.toJson(CategoryResponse.from(c)))
        .withHeaders(LOCATION -> routes.CategoryController.get(c.id).url)
    }
  }

  def update(id: Long): Action[CategoryRequest] = authenticated.async(jsonBody[CategoryRequest]) { implicit request =>
    service.rename(request.userId, id, request.body).toResult(c => Ok(Json.toJson(CategoryResponse.from(c))))
  }

  def delete(id: Long): Action[AnyContent] = authenticated.async { implicit request =>
    service.delete(request.userId, id).toResult(_ => NoContent)
  }
}
