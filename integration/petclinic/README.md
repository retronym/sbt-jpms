# petclinic: a pet clinic in JPMS modules

A small application split into modules that restrict each other, compiled by scalac's experimental `-Yjpms` (retronym/scala#146) and by javac. Where `scala-mixed` asks what sbt and Zinc need, this build asks whether the compiler gives a modular application what javac would: each module is there for one feature of the module system, and `break/` holds the mistakes that must be rejected.

The shape follows nipafx/demo-jpms-monitor (one application, one feature per module, one deliberate failure per case), with the domain of Spring PetClinic.

## Modules

| Module | Sources | What it is there for |
|---|---|---|
| `clinic.model` | Scala | Plain `exports`. Case classes, so every reader also needs `scala.library`, which it passes on with `requires transitive`. |
| `clinic.owners` | Scala and Java | `clinic.owners.internal` is not exported. `clinic.owners.spi` is exported to `clinic.visits` only. Java in the module uses Scala in the hidden package. |
| `clinic.vets` | Java | A module built by javac alone, read by Scala modules. Records. |
| `clinic.visits` | Scala | The one module allowed to use `clinic.owners.spi`. |
| `clinic.billing` | Scala | `uses PaymentProvider`. `clinic.billing.pricing` is exported to `clinic.reporting` only, and two exported classes extend a trait from it. |
| `clinic.billing.card` | Scala | `provides PaymentProvider`, from a package it does not export. Nothing requires it. |
| `clinic.billing.invoice` | Java | A Java provider of a service interface written in Scala. |
| `clinic.text` | Java | Prints objects by reflection, standing in for a JSON or ORM library. |
| `clinic.labels` | Java | No `module-info.java`: an automatic module, named in its jar's manifest. |
| `clinic.reporting` | Scala | `opens clinic.reporting.rows to clinic.text`, `requires static clinic.labels`, and reads `clinic.billing.pricing`. |
| `clinic.app` | Scala | Launched with `java --module`. Reads most of the clinic through `requires transitive`. |
| `clinic.acceptance` | Scala | A blackbox test: a module that sees only exports. |

`owners` also has a whitebox munit suite in `clinic.owners.internal`, patched into the module with `--patch-module`, `--add-modules` and `--add-reads clinic.owners=ALL-UNNAMED`, since munit stays on the class path.

## Running it

Publish scalac from retronym/scala#798 (the `-Yjpms` branch plus its `ct.sym` fixes):

```bash
sbt 'set Global / baseVersionSuffix := "jpms-3a3ddd2"' publishLocal
```

Then, here (sbt 1.12, JDK 17+; `-Dscala.version=...` selects another scalac):

```bash
sbt clean clinic
```

`clinic` runs `owners/test`, `acceptance/runModule`, `app/runModule` and `app/breakCases`. `runModule` launches `java --module-path … --module …` itself, because sbt's forked `run` can't.

## Break cases

Each file under `break/app` is one more source for module `clinic.app`, and its first line is the text the compiler must print. A `.scala` case goes to scalac with the module's sources; the `.java` case of the same name goes to javac, so the two explanations can be read side by side.

| Case | Mistake | scalac | javac |
|---|---|---|---|
| `HiddenPackage` | Uses `clinic.owners.internal` | "which does not export it", suggests `--add-exports` | same explanation |
| `QualifiedExport` | Uses `clinic.owners.spi`, exported to `clinic.visits` | "which does not export it to module clinic.app" | same explanation |
| `MissingRequires` | Uses `clinic.text`, which only `clinic.reporting` requires | "but module clinic.app does not read it", suggests `requires` | same explanation |
| `LeakedSupertype` | Calls a member through an inferred type from `clinic.billing.pricing` | rejected, with the wrong explanation (below) | "which does not export it to module clinic.app" |

## Findings

- **scalac explains `LeakedSupertype` wrongly.** `List(receipt, refund).map(_.amount)` infers `Product with Priced with Serializable`. scalac rejects the call, as javac does, but says "package clinic.billing is declared in the unnamed module, but module clinic.app does not read it" and suggests `--add-reads clinic.app=ALL-UNNAMED`. The package is `clinic.billing.pricing`, in module `clinic.billing`, and the fix is an export.
- **An optional automatic module is never absent while it is on the module path.** `clinic.reporting` has `requires static clinic.labels`, but once one automatic module is resolved every observable one is, and `scala.library` is automatic. `acceptance` leaves the jar off the module path to run without it.
- **No jlink image.** `jlink` refuses automatic modules, so an application that reads `scala.library` can't be linked until the library has a module declaration.
- **javac warns where scalac is silent**: `requires transitive` of an automatic module (`scala.library`), and a qualified export to a module that is not on the module path (`clinic.visits` while compiling `clinic.owners`).
- **A two-part version suffix needs `scalaBinaryVersion`.** sbt takes `2.13.19-jpms-3a3ddd2` for a full-version cross build and looks for `munit_2.13.19-jpms-3a3ddd2`.

## Not covered yet

- `--limit-modules` and `--module-source-path`, which `-Yjpms` does not implement.
- Split packages, cyclic `requires`, and a class path library read from a named module in main code (only the tests do that, for munit).
- Reflection that Scala itself needs: structural types and runtime reflection against a package that is not opened.
- Incremental compilation after an edit to a module declaration, which `scala-mixed` covers.
