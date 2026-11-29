ThisBuild / scalaVersion := "3.3.9"
ThisBuild / version      := "0.1.0-SNAPSHOT"
ThisBuild / organization := "dev.example"

lazy val root = (project in file("."))
  .enablePlugins(PlayScala)
  .settings(
    name := "todo-api",
    libraryDependencies ++= Seq(
      guice,
      "org.playframework"    %% "play-slick"            % "6.2.0",
      "org.playframework"    %% "play-slick-evolutions" % "6.2.0",
      "org.postgresql"        % "postgresql"            % "42.7.15",
      "com.github.jwt-scala" %% "jwt-play-json"         % "11.0.4",
      "org.mindrot"           % "jbcrypt"               % "0.4",
      "org.scalatestplus.play" %% "scalatestplus-play"  % "7.0.2" % Test
    ),
    Compile / doc / sources := Seq.empty,
    Compile / packageDoc / publishArtifact := false,
    scalacOptions ++= Seq(
      "-feature",
      "-Wunused:imports",
      "-Wconf:src=routes/.*:s" // silence warnings in code generated from conf/*.routes
    )
  )

/** Integration tests live in their own subproject (the approach sbt recommends since 1.9 deprecated the
  * `IntegrationTest` configuration). `sbt test` stays fast and Docker-free; `sbt it/test` runs the slow suite.
  */
lazy val it = (project in file("it"))
  .dependsOn(root % "compile->compile;test->test")
  .settings(
    publish / skip := true,
    libraryDependencies ++= Seq(
      "io.rest-assured"    % "rest-assured"              % "6.3.0" % Test,
      "org.testcontainers" % "testcontainers-postgresql" % "2.0.5" % Test
    ),
    Test / fork := true // own JVM, so the Play server and the container are cleaned up when the suite ends
  )