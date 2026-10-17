// Integration test for scalac's experimental JPMS support (-Yjpms), driven by plain sbt settings.
// The aim is to find out which parts need changes in sbt or Zinc, so this deliberately uses no plugin.

ThisBuild / scalaVersion := sys.props.getOrElse("scala.version", "2.13.19-jpms")
ThisBuild / fork := true

// The module path is the part of the dependency class path that can be modules: upstream projects (explicit
// modules, via their module-info.class) and jars that are explicit or automatic modules. A jar whose automatic
// module name can't be derived, such as `munit_2.13-1.0.0.jar` ("2" is not a Java identifier), has to stay on the
// class path, in the unnamed module.
def isModule(f: File): Boolean =
  try { java.lang.module.ModuleFinder.of(f.toPath).findAll(); true }
  catch { case _: java.lang.module.FindException => false }

def modulePathOf(cp: Seq[Attributed[File]]): String =
  cp.map(_.data).filter(isModule).map(_.getAbsolutePath).mkString(java.io.File.pathSeparator)

def modulePath = Def.task { modulePathOf((Compile / dependencyClasspath).value) }

// Workaround for Zinc not invalidating on module declaration changes: a hash of this project's module-info.java and
// of the module-info.class files on the class path goes into the options. Zinc recompiles everything when they change.
def moduleInfoHash = Def.task {
  val own = (Compile / javaSource).value / "module-info.java"
  val upstream = (Compile / dependencyClasspath).value.map(_.data).flatMap { f =>
    if (f.isDirectory) Some(f / "module-info.class").filter(_.exists).map(IO.readBytes).toList
    else if (f.getName.endsWith(".jar")) {
      val jar = new java.util.jar.JarFile(f)
      try Option(jar.getEntry("module-info.class")).map(e => jar.getInputStream(e).readAllBytes()).toList
      finally jar.close()
    }
    else Nil
  }
  val bytes = (if (own.exists) IO.readBytes(own) else Array.emptyByteArray) +: upstream
  Hash.toHex(Hash(bytes.map(Hash.toHex).mkString))
}

def jpmsSettings = Seq(
  Compile / scalacOptions ++= Seq("-Yjpms", "--module-path", modulePath.value, s"-Xmacro-settings:jpms.module-info=${moduleInfoHash.value}"),
  Compile / javacOptions ++= Seq("--module-path", modulePath.value),
)

lazy val alpha = project.settings(
  jpmsSettings,
  // Whitebox tests: the test sources and classes are patched into module alpha.
  Test / scalacOptions ++= Seq("-Yjpms",
    "--module-path", modulePathOf((Test / dependencyClasspath).value),
    s"--patch-module:alpha=${(Test / scalaSource).value}", "--add-modules:alpha"),
  libraryDependencies += "org.scalameta" %% "munit" % "1.0.0" % Test,
  // munit and its dependencies are automatic modules on the test module path, read by alpha when patched.
  Test / scalacOptions ++= Seq("--add-reads:alpha=ALL-UNNAMED"),
  // Forked tests: sbt's ForkMain runs on the class path, and loads the test classes by name, so they have to be in a
  // resolved module, opened to the unnamed module for reflection.
  Test / javaOptions ++= Seq(
    "--module-path", modulePathOf((Test / dependencyClasspath).value),
    "--patch-module", s"alpha=${(Test / classDirectory).value}",
    "--add-modules", "alpha",
    "--add-reads", "alpha=ALL-UNNAMED",
    "--add-opens", "alpha/alpha.internal=ALL-UNNAMED"),
  // See the comment on beta's `run` about `--module`.
  Test / run / javaOptions += "--module=alpha/alpha.internal.ImplTest",
)

lazy val beta = project.dependsOn(alpha).settings(
  jpmsSettings,
  // sbt's forked `run` is `java <javaOptions> -classpath <cp> <mainClass> <args>`. With `--module` in javaOptions,
  // everything after it becomes program arguments, so the class path and main class are ignored.
  run / javaOptions ++= Seq(
    "--module-path", (Runtime / fullClasspath).value.map(_.data.getAbsolutePath).mkString(java.io.File.pathSeparator),
    "--module", "beta/beta.Main"),
)

lazy val gamma = project.dependsOn(alpha).settings(jpmsSettings)
