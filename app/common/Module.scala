package common

import com.google.inject.AbstractModule
import java.time.Clock
import users.UserRepository
import users.SlickUserRepository

class Module extends AbstractModule {
  override def configure(): Unit = {
    // essentially a clock @Bean in Spring - means we can swap it out for fixed times in tests
    bind(classOf[Clock]).toInstance(Clock.systemUTC())

    // manually binding interfaces and impelementations, Spring does this automatically with @Repository Beans
    bind(classOf[UserRepository]).to(classOf[SlickUserRepository])
  }
}
