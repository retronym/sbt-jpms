// A pet clinic in JPMS modules, compiled by scalac's experimental -Yjpms and by javac. Like scala-mixed, it uses
// plain sbt settings and no plugin.

import java.io.File.pathSeparator

ThisBuild / scalaVersion := sys.props.getOrElse("scala.version", "2.13.19-jpms-3a3ddd2")
ThisBuild / scalaBinaryVersion := "2.13"
ThisBuild / fork := true

val runModule = taskKey[Unit]("Runs this project's main class as a module, with its runtime class path as the module path.")
val moduleMain = settingKey[String]("module/class to launch")
val runModuleWithout = settingKey[Seq[String]]("Names of projects whose jars are left off the module path of runModule")
val breakCases = taskKey[Unit]("Compiles each file of break/<project> into this module and checks that it is rejected.")

// A jar whose automatic module name can't be derived, such as `munit_2.13-1.0.0.jar`, has to stay on the class path.
def isModule(f: File): Boolean =
  try { java.lang.module.ModuleFinder.of(f.toPath).findAll(); true }
  catch { case _: java.lang.module.FindException => false }

def modulePathOf(cp: Seq[Attributed[File]]): Seq[String] = {
  val modules = cp.map(_.data).filter(isModule)
  if (modules.isEmpty) Nil else Seq("--module-path", modules.map(_.getAbsolutePath).mkString(pathSeparator))
}

// Workaround for Zinc not invalidating on module declaration changes. See scala-mixed.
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

def run(log: Logger, command: Seq[String]): (Int, String) = {
  val out = new StringBuilder
  val exit = scala.sys.process.Process(command).!(scala.sys.process.ProcessLogger(l => out.append(l).append('\n')))
  (exit, out.toString)
}

def jpmsSettings = Seq(
  Compile / scalacOptions ++= Seq("-Yjpms", s"-Xmacro-settings:jpms.module-info=${moduleInfoHash.value}") ++ modulePathOf((Compile / dependencyClasspath).value),
  Compile / javacOptions ++= modulePathOf((Compile / dependencyClasspath).value),
  moduleMain := "",
  runModuleWithout := Nil,
  runModule := {
    val command = Seq("java") ++ modulePathOf((Runtime / fullClasspath).value.filterNot(f => runModuleWithout.value.exists(n => f.data.getName.startsWith(n + "-")))) ++ Seq("--module", moduleMain.value)
    val (exit, out) = run(streams.value.log, command)
    print(out)
    if (exit != 0) sys.error(s"${moduleMain.value} exited with $exit")
  },
  // Each case is one more source file for this module, whose first line is `// error: <text the compiler must print>`.
  // A .scala case is compiled by scalac together with the module's sources. A .java case is compiled by javac against
  // the module's classes, which gives javac's wording for the same mistake.
  breakCases := {
    val log = streams.value.log
    (Compile / compile).value
    val cases = IO.listFiles((ThisBuild / baseDirectory).value / "break" / thisProject.value.id).toSeq.sortBy(_.getName)
    val sources = (Compile / unmanagedSources).value.map(_.getAbsolutePath)
    val classPath = (Compile / dependencyClasspath).value.map(_.data.getAbsolutePath).mkString(pathSeparator)
    val compilerJars = scalaInstance.value.allJars.map(_.getAbsolutePath).mkString(pathSeparator)
    val (scalac, javac, classes, id) = ((Compile / scalacOptions).value, (Compile / javacOptions).value, (Compile / classDirectory).value, thisProject.value.id)
    val failures = cases.flatMap { file =>
      val expected = IO.readLines(file).head.stripPrefix("// error:").trim
      val (exit, out) = IO.withTemporaryDirectory { tmp =>
        if (file.getName.endsWith(".scala"))
          run(log, Seq("java", "-cp", compilerJars, "scala.tools.nsc.Main") ++ scalac ++
            Seq("-classpath", classPath, "-d", tmp.getAbsolutePath) ++ sources :+ file.getAbsolutePath)
        else {
          IO.copyDirectory(classes, tmp)
          run(log, Seq("javac") ++ javac ++ Seq("-d", tmp.getAbsolutePath) ++
            sources.filter(_.endsWith(".java")) :+ file.getAbsolutePath)
        }
      }
      val ok = exit != 0 && out.contains(expected)
      log.info(s"${if (ok) "rejected" else "NOT REJECTED AS EXPECTED"}: break/$id/${file.getName}")
      out.linesIterator.filter(_.contains("error:")).foreach(l => log.info("  " + l.replace(file.getParent + "/", "")))
      if (ok) None else Some(file.getName + (if (exit == 0) " compiled" else s" failed without: $expected\n$out"))
    }
    if (failures.nonEmpty) sys.error(failures.mkString("\n"))
  },
)

def javaOnly = Seq(crossPaths := false, autoScalaLibrary := false)

lazy val model = project.settings(jpmsSettings)

lazy val owners = project.dependsOn(model).settings(
  jpmsSettings,
  // Whitebox tests: the test sources and classes are patched into module clinic.owners. munit can't be a module,
  // so it stays on the class path, which the module has to be told to read.
  libraryDependencies += "org.scalameta" %% "munit" % "1.0.0" % Test,
  Test / scalacOptions ++= Seq("-Yjpms") ++ modulePathOf((Test / dependencyClasspath).value) ++ Seq(
    s"--patch-module:clinic.owners=${(Test / scalaSource).value}", "--add-modules:clinic.owners", "--add-reads:clinic.owners=ALL-UNNAMED"),
  Test / javaOptions ++= modulePathOf((Test / dependencyClasspath).value) ++ Seq(
    "--patch-module", s"clinic.owners=${(Test / classDirectory).value}",
    "--add-modules", "clinic.owners",
    "--add-reads", "clinic.owners=ALL-UNNAMED",
    "--add-opens", "clinic.owners/clinic.owners.internal=ALL-UNNAMED"),
)

lazy val vets = project.settings(jpmsSettings, javaOnly)

lazy val visits = project.dependsOn(owners, vets).settings(jpmsSettings)

lazy val billing = project.dependsOn(model).settings(jpmsSettings)

lazy val billingCard = project.in(file("billing-card")).dependsOn(billing).settings(jpmsSettings)

lazy val billingInvoice = project.in(file("billing-invoice")).dependsOn(billing).settings(jpmsSettings, crossPaths := false)

lazy val text = project.settings(jpmsSettings, javaOnly)

// No module-info.java: an automatic module, which exists only as a jar.
lazy val labels = project.settings(
  javaOnly,
  exportJars := true,
  Compile / packageBin / packageOptions += Package.ManifestAttributes("Automatic-Module-Name" -> "clinic.labels"),
)

lazy val reporting = project.dependsOn(billing, text, labels).settings(jpmsSettings)

// The payment providers are only needed at run time, where service binding resolves them from the module path.
lazy val app = project.dependsOn(visits, reporting, billingCard % Runtime, billingInvoice % Runtime).settings(
  jpmsSettings,
  moduleMain := "clinic.app/clinic.app.Main",
)

lazy val acceptance = project.dependsOn(visits, reporting, billingCard % Runtime, billingInvoice % Runtime).settings(
  jpmsSettings,
  moduleMain := "clinic.acceptance/clinic.acceptance.Check",
  // clinic.reporting `requires static clinic.labels`, so the clinic has to work without it. Leaving the module
  // unresolved is not enough to try that: once one automatic module is resolved, and scala.library is one, every
  // automatic module on the module path is.
  runModuleWithout := Seq("labels"),
)

addCommandAlias("clinic", "; owners/test; acceptance/runModule; app/runModule; app/breakCases")
