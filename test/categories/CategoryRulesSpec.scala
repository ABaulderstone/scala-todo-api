package categories

import org.scalatestplus.play.PlaySpec

// unit test business logic
class CategoryRulesSpec extends PlaySpec {

  "CategoryRules.checkCanCreate" should {

    "allow creating while under the limit" in {
      (0 until CategoryRules.MaxCategoriesPerUser).foreach { existing =>
        CategoryRules.checkCanCreate(existing) mustBe Right(())
      }
    }

    "reject creating the 6th category" in {
      CategoryRules.checkCanCreate(5) mustBe Left(CategoryError.LimitReached(5))
    }

    "reject when somehow already over the limit" in {
      CategoryRules.checkCanCreate(9) mustBe Left(CategoryError.LimitReached(5))
    }
  }
}