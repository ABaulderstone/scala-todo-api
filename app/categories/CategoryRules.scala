package categories


// business rules only. No dependencies, no database
// easy to unit test
object CategoryRules {
  
  val MaxCategoriesPerUser = 5

  def checkCanCreate(existingCount: Int): Either[CategoryError, Unit] = 
        if (existingCount >= MaxCategoriesPerUser) Left(CategoryError.LimitReached(MaxCategoriesPerUser))
        else Right(())
  
}
