import scala.scalanative.build._

ThisBuild / scalaVersion := "3.8.1"

lazy val commonDeps = Def.setting(Seq(
  "com.lihaoyi"  %%% "fastparse" % "3.1.1",
  "com.lihaoyi"  %%% "pprint"    % "0.9.0",
  "com.monovore" %%% "decline"   % "2.5.0",
  "com.outr"     %%% "scribe"    % "3.17.0"
))

lazy val root = project
    .in(file("."))
    .settings(
      name    := "rocqstar",
      version := "0.1.0",
      libraryDependencies ++= commonDeps.value,
      libraryDependencies += "org.scalameta" %% "munit" % "1.2.2" % Test
    )

lazy val native = project
    .in(file(".native"))
    .enablePlugins(ScalaNativePlugin)
    .settings(
      Compile / unmanagedSourceDirectories += (root / Compile / scalaSource).value,
      libraryDependencies ++= commonDeps.value,
      nativeConfig ~= {
          _.withLTO(LTO.none).withGC(GC.none).withBaseName("rocqstar")
      }
    )
