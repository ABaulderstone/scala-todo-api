package integration

import org.testcontainers.postgresql.PostgreSQLContainer


object Postgres {
    // lazy won't be started till a test uses it 
  lazy val container: PostgreSQLContainer = {
    val c = new PostgreSQLContainer("postgres:17")
    c.start()
    sys.addShutdownHook(c.stop())
    c
  }
}