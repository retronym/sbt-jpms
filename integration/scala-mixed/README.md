# scala-mixed: sbt integration test for scalac's `-Yjpms`

A three-module build that drives scalac's experimental JPMS support (scala/scala branch `claude/jpms-scala-rebase-2-13-b0428d`, retronym/scala#146) through plain sbt settings, without this plugin. The point is to find out what sbt and Zinc have to change, as opposed to what a plugin can configure.

- `alpha`: mixed Scala and Java. Its `module-info.java` exports `alpha.api` and not `alpha.internal`. Java code in `alpha.api` calls Scala code in `alpha.internal`. It has a whitebox munit suite, patched into module `alpha`.
- `beta`: Scala, `requires alpha`, run as a module.
- `gamma`: Scala only, apart from its `module-info.java`.

## Running it

Publish scalac from the scala/scala branch as version `2.13.19-jpms`:

```bash
sbt 'set Global / baseVersionSuffix := "jpms"' publishLocal
```

Then, here (sbt 1.12, JDK 17+):

```bash
sbt clean beta/compile gamma/compile alpha/test alpha/Test/run beta/run
```

A different scalac can be selected with `-Dscala.version=...`.

## What works with sbt 1.12 and Zinc 1.12 as they are

- Joint compilation of `module-info.java` with Scala and Java sources (Zinc's `Mixed` order). Zinc hands `module-info.java` to both compilers. javac compiles it, and also compiles Java sources that use Scala classes of the same module, which it finds in the output directory as part of the module being compiled. No `--patch-module` is needed for that. javac's `module-info.class` overwrites the one scalac wrote.
- Separate compilation against upstream projects on the module path, whether as class directories or with `exportJars := true` as jars. Access to unexported packages is rejected (`beta` using `alpha.internal`).
- Incremental compilation of Scala sources without `module-info.java`. scalac takes the module from the `module-info.class` in the output directory. Zinc's API-based invalidation across projects works through the new class path.
- Whitebox tests: test sources patched into the module at compile time (`--patch-module`, `--add-modules`), and test classes patched into it at run time, in a forked `test` run, with `--add-opens` for the test framework's reflection.

All module options travel in `scalacOptions`, `javacOptions` and `javaOptions`. The module path is always a subset of the dependency class path, which Zinc still passes as `-classpath`. That is why Zinc's class path hashing and lookup keep working without knowing about the module path.

## What does not work

1. **Zinc: `module-info.java` edits are not propagated.** If `alpha` stops exporting `alpha.api`, Zinc recompiles only `module-info.java`. `beta` is not invalidated, compiles successfully, and then fails at run time with `IllegalAccessError: ... module alpha does not export alpha.api to module beta`. Within one project, removing a `requires` that the Scala sources rely on likewise recompiles only `module-info.java`. In both cases only a clean build reports the error. (This build now has the workaround described below, `moduleInfoHash`, which makes both cases report the error. Remove it from `jpmsSettings` to reproduce the problem.)
2. **Zinc: `module-info.class` is not a product.** Delete `module-info.java` and recompile: the old `module-info.class` stays in the output directory, so the project is still a named module for downstream compilation and at run time. Zinc's `JavaAnalyze` skips `module-info`, and the compiler bridge only records classes that come from symbols.
3. **sbt: forked `run` can't launch a module.** `ForkRun` always runs `java <javaOptions> -classpath <cp> <mainClass> <args>`. Putting `--module m/Main` in `javaOptions` launches the module, but the class path and main class arrive as program arguments: `beta` prints `args: [-classpath, ..., beta.Main]`.
4. **Module path policy: not every jar can be a module.** Scala library jars without `Automatic-Module-Name`, like `munit_2.13-1.0.0.jar`, can't be automatic modules, because the derived name `munit.2.13` is invalid. They have to stay on the class path, and a named module that uses them needs `--add-reads <module>=ALL-UNNAMED`. scalac used to crash on such a jar on the module path; it now reports an error, as javac does. This build filters the module path with `ModuleFinder`.

## What this means for sbt, Zinc and this plugin

- **Zinc needs changes, for incremental correctness only.** A change to a project's `module-info.java`, or to an upstream `module-info.class`, has to invalidate the whole module and its dependents, since readability and exports affect every source. `module-info.class` has to be recorded as a product of `module-info.java`, so that it is deleted with it. Until then a plugin can force the right result coarsely: put a hash of the project's `module-info.java` and of the `module-info.class` files on its class path into the compiler options. Zinc treats changed options as a reason to recompile everything. `moduleInfoHash` in this build does that, and I checked that both cases in item 1 then fail as they should. The cost is a full recompile of the project, and of its dependents, whenever a module declaration changes. For `requires` and `exports` that is the right scope anyway; for a new `uses` it is more than needed. The plugin can also delete a `module-info.class` that has no `module-info.java`. A first-class module path input in Zinc is not needed as long as the module path stays a subset of the class path.
- **sbt core: no change is strictly needed.** A module-aware forked `run` would be welcome, but the plugin can provide its own `run` built on `Fork.java`. Forked tests work through `javaOptions`. Non-forked `run` and `test` use class loaders and can't do modules, so the plugin has to require forking, as it already does.
- **This plugin needs to:**
  - drive scalac (`-Yjpms` and the module options in `scalacOptions`) as well as javac;
  - pick the module path from the class path with `ModuleFinder`, instead of using the whole class path;
  - patch, add-reads and add-opens for whitebox tests in both compilers and at run time;
  - provide a module-aware `run`, and the Zinc workarounds above;
  - move to sbt 1.12.
