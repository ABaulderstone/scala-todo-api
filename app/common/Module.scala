package common

import com.google.inject.{Provides, AbstractModule}
import java.time.Clock
import play.api.Configuration
import javax.inject.Singleton

import common.security.AuthConfig
import users.{UserRepository, SlickUserRepository}

class Module extends AbstractModule {
  override def configure(): Unit = {
    // essentially a clock @Bean in Spring - means we can swap it out for fixed times in tests
    bind(classOf[Clock]).toInstance(Clock.systemUTC())

    // manually binding interfaces and impelementations, Spring does this automatically with @Repository Beans
    bind(classOf[UserRepository]).to(classOf[SlickUserRepository])
  }


  @Provides @Singleton
  def authConfig(configuration: Configuration): AuthConfig = AuthConfig.fromConfiguration(configuration)
}