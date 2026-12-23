# openflexo-ui — Fixed defects

Defects of openflexo-ui that are fixed: entries moved from [`KNOWN_DEFECTS.md`](./KNOWN_DEFECTS.md) once their status is `DONE`,
with what was verified, the cause and the fix. Identifiers are those of `KNOWN_DEFECTS.md`, never reused.

---

### UI-D-1 — The user interface of the FML technology adapter ships the test resources and test libraries to every application  ·  `DONE`

**GitHub:** [openflexo-team/openflexo-ui#7](https://github.com/openflexo-team/openflexo-ui/issues/7)

**Symptom.** Every application that includes `fml-technologyadapter-ui` — formod-app, the Modeller — loads the `TestResourceCenter` of `flexo-test-resources` as one of its resource centers, and logs warnings about it at the start: `makeDelegateRC not implemented for [ClasspathResourceLocatorImpl]jar:…/flexo-test-resources-…jar!/TestResourceCenter/PRJ/TestSingleInheritance.prj`, `No MigrationVM.fml in …`, `No InsideVM.fml in …`, and `Could not find org.openflexo.technologyadapter.xml.XMLModelSlot` (a fixture of that center needs a technology the application does not have).

**Verified (2026-10-09).** `./gradlew :formod:formod-app:dependencies --configuration runtimeClasspath` shows `flexo-test-resources` reached through `fml-technologyadapter-ui` <- `b-ta-ui` <- `formod-module`. `openflexo-ui/fml-technologyadapter-ui/build.gradle` declares `implementation ginaTest()`, `implementation flexoTestResources()` and `implementation flexoFoundationTest()` as production dependencies (the `testImplementation` ones are commented out above them). The log also carries 14 lines naming `TestResourceCenter`.

**Not verified.** Whether the three production sources `FIBCompilationUnitBrowser`, `FIBVirtualModelSelector` and `FIBFlexoConceptSelector` really need a class of these libraries (they mention `TestResource…` or `org.openflexo.foundation.test`; read only by `grep`), or only their `main` methods do.

**Impact.** The test center, and JUnit, are in every distribution; its fixtures are visible in the resource center browsers of the user, and compete with real ones for URIs (a test fixture already named like a user model masks it silently: see the workspace `CLAUDE.md`).

### UI-D-3 — On a Java runtime without its class library files, the application dies at startup behind its splash screen  ·  `DONE`

**GitHub:** [openflexo-team/openflexo-ui#8](https://github.com/openflexo-team/openflexo-ui/issues/8)

**Symptom.** The splash screen stays forever. The log ends with `[ERROR]: Cannot locate JRE jar in …/jre` then `Exception in thread "main" java.lang.IllegalArgumentException: info cannot be null` at `JarManager.addClassFileSource(JarManager.java:155)` ← `JarManager.addCurrentJreClassFileSource` ← `FMLTechnologyAdapterController.activate(FMLTechnologyAdapterController.java:214)` ← `DefaultTechnologyAdapterControllerService.initialize` ← `ApplicationContext.<init>` ← `Flexo.main`.

**Verified (2026-10-18).** formod-app launched by `./gradlew :formod:formod-app:run` from openflexo-dev, on the JRE that jenv selects for the workspace (`~/.jenv/versions/17` → the Eclipse JustJ JRE in `~/.p2/pool`, a JRE without `jmods`): Gradle runs the application on the JVM of its daemon. `LibraryInfo.getMainJreJarInfo()` answers `null` there, and `addClassFileSource(null)` throws. `activate()` only catches `IOException`, so the exception kills the main thread while the splash screen is up. The same launch with `JAVA_HOME` on a full JDK 17 (Homebrew 17.0.16) starts normally. Independent of the PAMELA proxy backend.

**Work-around.** Run the application on a JDK (`JAVA_HOME=<a JDK 17> ./gradlew …:run`), or point jenv's `17` to a JDK.

**Fixed (2026-10-21).** The cause was deeper than the missing JRE of jenv: a "modern" Java was recognized by its `jmods` directory, which JREs do not have and which JDK builds since Java 24 may not have either (the Temurin 25 of the workspace: same symptom on a full JDK). The `jmods` directory was also read as a directory of class files, but it holds `.jmod` archives, so the classes of the JDK were never offered on Java 9+. `ModulesLibraryInfo` now reads the runtime image through the `jrt:/` file system, found by the presence of `lib/modules`, and `addCurrentJreClassFileSource()` no longer throws when no class library is found (it warns). Verified: formod and Flexo Maintainer start on JDK 25. The code completion of JDK types was not checked by hand.

**Original proposal.** In `activate()`, skip the JRE class-file source (with a warning) when `getMainJreJarInfo()` is null, so that only the completion of Java types in the FML editor is degraded; more generally, an exception during the initialization of a service should not leave the splash screen up with a dead main thread.

### UI-D-5 — Loading a module initialized the inspectors and actions of its technologies twice  ·  `DONE`

**GitHub:** [openflexo-team/openflexo-ui#9](https://github.com/openflexo-team/openflexo-ui/issues/9)

**Symptom.** Loading the Free Modelling Editor took 15.8 s, and 47 inspectors were loaded twice (`CreateDiagram` four times).

**Cause.** A module that activates technologies in its `initModule()` reaches `TechnologyAdapterController.activate(module)` twice: through `TechnologyAdapterController.activate()`, which goes over the loaded modules (the module being loaded is already one of them), then through the `ModuleLoaded` notification. Each call initialized the inspectors, the actions and the advanced actions again.

**Fix.** Inspectors and actions are initialized once per module controller; activable plugins are still checked at each call. Loading the Free Modelling Editor now takes 13.4 s (measured under Eclipse, 2026-11-05), each inspector being loaded once.

### UI-D-9 — Browser selection highlights a shifted zone after a model edit adds lines  ·  `DONE`

**GitHub:** [openflexo-team/openflexo-ui#14](https://github.com/openflexo-team/openflexo-ui/issues/14)

**Problem.** After an edit made from the model (a wizard, the inspector) that adds or removes lines in the FML text — for example
`New > VirtualModel import`, which adds an `import` line and possibly a `namespace` line — selecting an item in the browser of the
compilation unit highlights a zone of the text shifted by the number of lines added above it. The defect existed before
`New > VirtualModel import` (CORE-F-31): any model edit that changes the number of lines shifts the highlights.

**Cause.** `FMLEditor.highlightObject` locates an object with the fragment of its pretty-print node, set by the last parsing of the
text. A model edit prints the text again (`doUpdateFMLAsText`) but leaves the nodes with their locations in the previous text. The text
was only parsed again when a concept, a property or a behaviour had no location at all (`hasObjectWithoutSource`): an added import,
`use` or `namespace` did not trigger it, nor did lines added above objects that were already located.

**Reproduce.** `TestFMLEditorModelTextParsing` (fml-technologyadapter-ui, UI test): three `CreateVirtualModelImport` in one action, then
the location of a concept must be its place in the text shown. Without the fix, the location points three lines too early.

**Fix (2026-12-11).** Whenever the text printed from the model changes, the editor parses it again (`requestParsingOfModelText`): the
locations come from a real parsing of the text shown. This parsing is not an edition (`TextUpdate`: the resource is not marked modified).
The requests are aggregated by a non-repeating Swing `Timer` restarted at each request (200 ms): the many notifications of one action
(a wizard importing many objects) give a single parsing, once the event dispatch thread is free. A parsing is skipped when the user
typed in between: the text area parses that text as any edit. The validation that followed each print is gone: the parsing validates
the unit. A closed editor (`delete()`) no longer listens to the unit, so it neither prints nor parses after a model edit (found by the
review: it parsed after each edit).

**Consequences of the fix.** Every model edit is now followed by a full merge of the text (`updateWith`, imports, bindings, validation),
as typing already was: a defect of the merge now shows after model edits too. The aggregation is by time, not by action: a background
action that pauses more than 200 ms gets several parsings. The location of a new object comes 200 ms later than before.

**Cost (measured 2026-12-11).** A parsing of a 300-line unit (`Containment.fml`) takes about 165 ms once warm (305 ms for the first),
on the event dispatch thread, as the parsing after typing already does; it does not grow with repetition. A unit of about 1500 lines
(formod `DomainModelDiagram.fml`) was not measured. If that cost matters, the alternative is to translate the locations through the
modifications that `DerivedRawSource` (p2pp) applies to the parsed text, without parsing.

**Resolution (2026-12-11).** Checked in the running application. Left, suspected by the review, not proven and not observed there: a parsing on the event dispatch thread
while a background action still edits the model (notifications dropped during the merge); an undo after a model action that also
undoes edits of the merge.

### UI-D-10 — FML editor: keywords not coloured, and a colouring rule lost by the generation  ·  `DONE`

**GitHub:** [openflexo-team/openflexo-ui#17](https://github.com/openflexo-team/openflexo-ui/issues/17)

**Symptom (found 2026-12-23 by comparing the lists of keywords).** `action`, `receive` and `unmatched` are not coloured; `define`, no longer in
the language, is. Besides, running `generateTokenMakers` would have removed the rule that leaves the names of imports uncoloured.

**Cause.** The keywords of `FMLTokenMaker.flex` are a list of its own. The rule on the imports had been written in the generated
`FMLTokenMaker.java`, not in the `.flex`.

**Fix (2026-12-23).** Keywords and rule are in the `.flex`, and the Java is generated from it without any change by hand. `TestFMLTokenMaker` checks
all the keywords of `FMLKeywords`.
