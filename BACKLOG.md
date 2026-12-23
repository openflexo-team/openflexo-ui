# openflexo-ui — Backlog

Features and evolutions of the user interface of the OpenFlexo platform (flexo-ui, the technology adapter controllers, the editors). Bugs go to `KNOWN_DEFECTS.md`.

Identifiers are stable and never reused: `UI-F-<n>`. Reference them from commits and from other entries.

Status legend: `TODO` · `IN PROGRESS` · `BLOCKED` · `DONE` · `DEFERRED`.

---

### UI-F-1 — Editable colouring themes for the FML editor  ·  `DONE`

**GitHub:** [openflexo-team/openflexo-ui#10](https://github.com/openflexo-team/openflexo-ui/issues/10)

**Problem.** The FML editor loaded one hard-coded RSyntaxTextArea theme and overrode the annotation colour with a constant. The user could not change any colour.

**Done.**
- A theme gives a colour, bold and italic to each token type of `FMLTokenMaker` (`FMLTokenKind`), plus the editor background and the current-line highlight. It is a PAMELA entity (`FMLEditorTheme`, `FMLTokenStyle`) in `fml-technologyadapter-ui`, outside the preferences model.
- One file per theme, in the RSyntaxTextArea format (`theme.dtd`, readable by `Theme.load`), in `<application data directory>/FMLThemes`. The shipped themes `default` (with the gold annotation colour), `eclipse` and `dark` are bundled in `FMLThemes/`; they are read-only, cannot be deleted or renamed, and can be duplicated.
- `FMLPreferences` (the preferences of the FML technology adapter) keeps only the name of the active theme, and offers the page "FML editor" (`Fib/Prefs/FMLPreferences.fib`), at the top of the preferences tree (a technology adapter controller contributes such a page with `getApplicationPreferencesClass()`): list of themes (new, duplicate, delete, use, import, export; a check mark shows the used theme, which the open editors take when the preferences are applied: `PreferencesContainer.applyPreferences()`, called by the Apply button), details of the selected theme with the colour of each token in the table, and a live preview.
- `FMLEditor` follows the active theme, live, and no longer holds a colour of its own.

**Left.**
- Sharing the themes with the B editors of formod (`b-ta-ui`): out of scope for now.
- Checking the page in the running application.

**Acceptance.** Creating, duplicating, editing and deleting a theme works from the preferences; a change of the active theme or of its colours is seen at once in every open FML editor; the shipped themes cannot be altered.

**Resolution (2026-11-24).** Closed by decision of the user. Accepted as left: sharing the themes with the B editors of formod (`b-ta-ui`), out of scope; the check of the preferences page in the running application is not recorded.

---

### UI-F-2 — Faster startup and linear progress bars for long tasks  ·  `IN PROGRESS`

**GitHub:** [openflexo-team/openflexo-ui#11](https://github.com/openflexo-team/openflexo-ui/issues/11)

**Problem.** Long tasks (startup, module loading, project loading, resource center and technology activation, validation, FML creation actions) show progress bars that jump back, stop early or stay indeterminate:
- `Progress` only acts when the current thread is a `FlexoTaskThread`: the whole startup (23 s on `main`, before the Welcome) reports nothing, and the splash is a still image;
- steps are counted, not weighted, and `setExpectedProgressSteps` resets the current progress, so nested phases make the bar jump back;
- announced counts are wrong: a module announces 150 steps (`Module.getExpectedProgressLoadingSteps`) for about twenty reported ones.

**Measured** (Eclipse, Free Modelling Editor, JFR + log timestamps, 2026-11-05):
- before the Welcome: about 8 s building the GINA FIB editor (palettes, inspectors) that nobody asked for, about 4.7 s activating the FML technology (resource center scan);
- Welcome → module opened: 12.3 s in `LoadModuleTask`, 78 % of it in `TechnologyAdapterController.activate`, mostly the Diana inspectors built in advance by the Diagram technology adapter controller.

**Inventory of the long tasks** (2026-11-06). How to measure and treat one: the `long-task-progress` Claude skill. *Timed* = progress replayed from the previous execution; *counted* = the former counted steps.

| Long task | Where | Runs on | Progress now | State |
|---|---|---|---|---|
| Startup, before the Welcome | `Flexo.main`, `ApplicationContext` | main | timed, on the splash (`Startup`) | DONE (24 s → 15 s) |
| Loading a module | `LoadModuleTask` | task | timed (`LoadModule.<module>`) | DONE (FME 15.8 s → 13.2 s) |
| Loading a project | `LoadProjectTask`, `ProjectLoader` | task | timed (`LoadProject.<module>.<project>`) | DONE (FME 9.0 s → 6.2 s) |
| Opening a project from the menus / a module welcome panel | `FileMenu`, `FlexoModule.WelcomePanelImpl` | was EDT, now task | timed | DONE |
| Validation of loaded FML / FML-RT resources | `FMLTechnologyAdapterController`, `FMLRTTechnologyAdapterController` | background task (hidden) | none (hidden) | DONE |
| Opening a free model diagram (fme-diagram) | `DiagramFMEExtension.createModuleView` | EDT (Swing/Diana) | none possible | DEFERRED: ~2.5 s fixed cost for 4 shapes (editor, tools, palettes) |
| Opening a slideshow / a PowerPoint free model | `PowerpointSlideshowView` | EDT (Swing/Diana) | none possible | DONE by removing waste (PPTX-F-7, 7.6 s → 3.7 s) |
| Adding / removing / refreshing a resource center | `AddResourceCenterTask`, `RemoveResourceCenterTask`, `RefreshResourceCenterTask` | task | counted (announced steps wrong) | TODO |
| Activating / deactivating a technology adapter | `ActivateTechnologyAdapterTask`, `DisactivateTechnologyAdapterTask` | task | counted | TODO |
| Creating a project, giving it a nature | `NewProjectTask`, `Gives*NatureInitializer` (FME, EA, formod, xxx) | task | counted | TODO |
| Restoring an auto-saved project | `AutoSaveService` | ? | counted | TODO (check the thread) |
| Validating on demand, revalidating | `ValidationTask`, `RevalidationTask`, `ValidateProject` | task | counted (from validation events) | TODO |
| FML creation actions | `CreateTopLevelVirtualModel`, `CreateContainedVirtualModel`, `AbstractCreateFlexoConcept`, `CreateFlexoBehaviour`, the VirtualModel templates (`FMLControlledDiagramVirtualModelTemplate`, `JDBCVirtualModelTemplate`, CORE-F-30), formod `ImportDocXDocument` (`LongRunningAction`) | task | counted | TODO |
| FML long-running action schemes | `LongRunningActionSchemeAction`, `NotifyProgressAction` (user FML) | task | counted, driven by the FML | TODO (keep driven by FML) |
| Loading a resource on demand | `LoadResourceAction`; pdf, docx, markdown resources | task | one step | TODO |
| Opening a FML unit (double-click), with its dependencies and their technologies | `LoadResourceAction`, `CompilationUnitResourceImpl`, `FMLEditor` | task, then EDT (view) | one task per technology to activate and per unit to load (timed), technologies activated in the background | IN PROGRESS (17.5 s → 11.8 s) |
| Opening the FIB editor of a component / of a FML-controlled view | `LoadFIBEditor` (gina-ta-ui, `FMLGINAPlugin`), `OpenFIBEditor` | task | indeterminate | TODO |
| Loading the editor of a selector widget | `LoadEditor` (doc image / fragment / table selectors, `FIBCellRangeSelector`) | task | indeterminate | TODO |
| Selecting and focusing an object | `SelectAndFocusObjectTask` | task | indeterminate | TODO (probably to hide) |
| Bug report service, sending a report | `ActivateBugReportServiceTask`, `SendBugReportServiceTask` | task | counted | TODO |
| Retrieving REST objects | `RestObjectRetrieverTask` (rest-ta) | task | indeterminate | TODO |
| Saving, closing, unloading a project | save actions, `InteractiveProjectLoader` | probably EDT, no task | none | TODO (measure first) |

**Done.**
- The application FIB editor is built on first use (Tools menu, Alt+click on a component), no longer at startup: the Welcome appears after 15 s instead of 24 s.
- Progress linear in time, replayed from the previous execution (flexo-foundation, `ProgressHistory`): a `FlexoTask` that returns a `getProgressHistoryKey()` records its milestones (its `Progress.progress(name)` calls) with their times, in `<application data directory>/ProgressHistory/<key>.properties`. The next execution sets its bar, at each milestone reached again, at the fraction of the total duration it had the previous time, and moves it with time in between; the bar never goes back and stays below 99 % until the end. Without history, the bar tends towards 100 % along `getDefaultExpectedDuration()`. Tasks without a key keep their counted steps.
- Used by the loading of a module (one history per module; 220 milestones for the Free Modelling Editor) and by the loading of a project (one history per module and project directory, since the module decides what is loaded with the project). The task panel shows these bars with a percentage, refreshed every 100 ms.
- Loading a project no longer freezes the user interface in the Free Modelling Editor: its views loaded and validated the virtual models and instances of the project in the event dispatch thread (8 s for `TestNewFME5`). A module now loads, in the loading task and before the project is shown, what it will display (`FlexoModule.loadProjectContents`, called through the hook `ProjectLoader.loadProjectContents`; nothing by default, virtual models and instances for the Free Modelling Editor).
- The 8 Diana inspector dialogs of the Diagram controller are built when first opened (Window menu, `WindowMenuItem` with a window supplier), no longer at module loading: 13.4 s → 13.2 s for the Free Modelling Editor, less than the 2.9 s JFR suggested.
- The FML and FML-RT controllers validate a loaded resource in a background task (`TechnologyAdapterController.validateInBackground`, not shown in the task panel) instead of during its loading; the controller service then fires `VALIDATION_REPORT_AVAILABLE` and the FIB controllers refresh their view. Loading `TestNewFME5` in the Free Modelling Editor: 9.0 s → 6.2 s, the last validation ending 3.4 s after the project is shown.
- A task can stay out of the task panel (`FlexoTask.isShownInTaskPanel()`): the selection of the default object of a module no longer shows a bar.
- File → Open, File → Recent projects and the "Open" button of a module welcome panel loaded the project in the event dispatch thread, without a task: they now go through a loading task (`ApplicationContext.openProject`), as the Welcome dialog does, and `LoadProjectTask` reports a project that cannot be opened.
- The splash screen shows the progress of the startup: a thin bar at its bottom and the name of the current step. The startup is a task that no task manager executes (`FlexoTask.begin()`/`end()`), bound to the main thread (`Progress.bindToCurrentThread`), replayed from the previous startup like the other timed tasks (history `Startup`), and ended when the splash screen closes, just before the Welcome. Its milestones are the initialization of each service (`FlexoServiceManager.registerService`) and the existing steps of resource centers and technology adapters.
- Measured on `TestNewFME5`: 9.1 s in the Free Modelling Editor (virtual models and instances preloaded and validated), 2.1 s in the Openflexo Modeller (nothing preloaded, nothing heavy left to the event dispatch thread).
- Opening a FML unit (2026-11-27, `SatAlpha` of mom-challenge in the Openflexo Modeller, first opening of the session, double-click to idle window): 17.5 s → 15 s. Measured before: 1.7 s parsing the file only to read its dependencies, 2.8 s parsing it, 2.8 s for its 5 dependencies and the JSON, DocX and CSV technologies, 3.3 s activating OWL (its resource center scan loads the standard ontologies, 2 s for `rdf-schema`), then about 6 s of the event dispatch thread building the view, validating the unit twice and parsing its text again.
  - The dependencies of a unit are read from its metadata when they were written for its current contents (the modification time of the `.fml` is now stored with them). At the first opening of a session the gain is small: the parser tables and the PAMELA proxies of the FML classes, built on first use, are then paid by the real parsing.
  - The FML editor no longer parses again, nor validates again, the text its unit was loaded from, when the unit was not changed since: the event dispatch thread works about 3 s after the view is created instead of 6.5 s. An edited unit, or a source that does not parse, is still parsed when the editor opens.
  - What loading a unit requires is computed first, from the metadata and without parsing (`ResourceLoadingPlan`, flexo-foundation): the technology adapters to activate, then the units it imports, in dependency order, the unit itself last. Each one is then a task of its own, shown in the task panel from the start and run in the thread of the loading (tasks "followed" by the task manager, `FlexoTask.beginInCurrentThread`), with a bar replayed from the previous loading (`LoadResource.<uri>`, `ActivateTechnologyAdapter.<id>`); the task of the action itself is no longer shown. Units that import each other are no step of their own (loaded alone first, one of them became the root of the loading of the cycle and left references unresolved, see `TestCrossImportsLoadingPlan`): they are loaded within the step of the first unit outside the cycle that needs them. Used by the double-click (`LoadResourceAction`) and by the preloading of a project in the Free Modelling Editor; selecting a resource does not load it, so it needed nothing. No gain in time (12.9 s of loading for `SatAlpha`, 2026-11-28): the steps run one after the other, as before.
  - The technologies are then activated in the background while the units load (2026-11-28): a hidden task of the task manager runs the activations in the order the units need them; before each unit, the loading runs itself an activation nobody started yet, or waits for one already running (a unit never waits for a task queued behind it, and holds no lock while it waits). A unit that imports a resource not registered yet waits for all the technologies of the plan. Loading `SatAlpha`: 12.9 s → 9.1 s; double-click to idle window 15 s → 11.8 s (the first unit parsed while DocX, CSV and OWL are activated). A first design held a lock per technology during its activation: rejected, it could deadlock with the lock of a resource center held by a scan.
  - The figures above were measured on an x86_64 JDK run under Rosetta on an arm64 Mac. On an arm64 JDK (Temurin 17, 2026-11-28), same scenario: Welcome after 5.7 s (about 19 s before); loading `SatAlpha` 2.2 s (9.1 s), double-click to idle window about 2.9 s (11.8 s); OWL activated in 0.65 s (3.8 s), the first unit parsed in 1.2 s (5 s). The activations still overlap the first parsing.

**Left.**
- Work done on the event dispatch thread still reports nothing (`Progress` follows the task thread, or a task bound to the current thread).
- Other modules (Openflexo Modeller, the EA editor, formod): check what their views load in the event dispatch thread when a project is shown, and override `loadProjectContents` if needed.
- A project opened from the command line (`Flexo.main`) may start loading before its module is active: no preloading then, and a history without module.
- Default histories shipped with the application, for the first execution (not through `ResourceLocator.locateResource`, which prints a stack trace for every resource it does not find).
- The rows `TODO` of the inventory.
- Opening a FML unit, still 11.8 s for `SatAlpha` (2026-11-28):
  - an activation started outside a plan (the directory watcher, the opening of a project, the Tools menu) while a plan activates the same technology is not coordinated with it (an older race);
  - the FML editor, `FMLFIBController` and the `load` command of fml-cli still load a unit without its steps;
  - building the PAMELA proxies of a class is quadratic in its methods (`ByteBuddyProxyBackend.generate`: one matcher per method, tried on every method), about 2 s at the first opening of a session;
  - activating OWL loads the standard ontologies during the resource center scan (about 3 s);
  - a unit modified then saved before its FML editor opens shows the validation report of its loading;
  - the validation report of a unit is kept by `FMLTechnologyAdapterController` and does not follow every edition of the model.
- The Diana inspector panel of the Diagram controller (`JDianaInspectors`, shown at the bottom right of diagram views) is still built at module loading: most of the 4.7 s spent before the first Diagram inspector (13.2 s for the whole loading of the Free Modelling Editor). Building it on demand would move this cost to the opening of the first diagram, in the event dispatch thread.

**Acceptance.** Between the Welcome and the opened module, and while a project loads, the bar moves forward without going back, and in near-linear time from the second execution on.

### UI-F-3 — A keyboard shortcut to comment and uncomment the selected lines of the FML editor  ·  `DONE`

**GitHub:** [openflexo-team/openflexo-ui#2](https://github.com/openflexo-team/openflexo-ui/issues/2)

**Problem.** Commenting a line or a block requires typing `//` by hand.

**Verified (2026-11-17, reading the code).** No toggle-comment action exists in the FML editor (`FMLEditor`).

**Acceptance.** A shortcut that comments or uncomments the selected lines (or the current one), listed in the localized key bindings, with a test.

**Done (2026-12-14, commit `b4cb39e`).**
- Cmd+/ was already bound by RSyntaxTextArea, but on macOS and Windows only, and it never fires on a keyboard where `/` needs Shift
  (AZERTY, QWERTZ): Java does not see a `/` key there (checked on an AZERTY Mac: nothing happens).
- `FMLRSyntaxTextArea` binds the RSyntaxTextArea toggle-comment action (`//`, given by `FMLTokenMaker`) to Cmd+7 (Ctrl+7 elsewhere,
  the key of Eclipse for such keyboards) and to Cmd+/ (Ctrl+/), on every system.
- The contextual menu of the editor has "Comment / uncomment", next to "Re-indent", with Cmd+7 shown (key `toggle_comment` of the
  `FMLEditor` dictionary, English, French, Dutch).
- Test `TestToggleComment` (a UI test: the text area cannot be loaded headless): both shortcuts reach the action; the line of the
  caret and the selected lines are commented then uncommented; lines not all commented are commented.

**Where to start.** `FMLEditor` (`openflexo-ui/fml-technologyadapter-ui`, package `org.openflexo.fml.controller.widget.fmleditor`) is built on
RSyntaxTextArea 3.6.3, which already provides `RSyntaxTextAreaEditorKit.rstaToggleCommentAction` (`"RSTA.ToggleCommentAction"`): bind it to a key in the
input map of the text area (no key binding is set there today) and check that the FML language style gives it the `//` comment marker.

**Original report** by `chamomile93`, 2026-08-11 (issue openflexo-ui#2):

> Hi, 
> 
> I'm suggesting a feature : keyboard shortcut to comment a line instead of typing "//"
> Perhaps I missed this feature in 3.0.0
> 
> Kindly,

### UI-F-4 — Choosing the container of a concept applies the containment rule of inheritance  ·  `DONE`

**GitHub:** [openflexo-team/openflexo-ui#12](https://github.com/openflexo-team/openflexo-ui/issues/12)

**Problem.** Choosing the container of a concept (the container mode of `FIBFlexoConceptSelector` in the FlexoConcept inspector, the
creation wizard, drag and drop in the browser) goes through `FMLFIBController.isAcceptableContainer`. That rule only keeps the concept
inside its own VirtualModel and out of itself and of its nested concepts. It does not apply the containment rule of inheritance
(`ContainerFlexoConceptMustBeConsistentWithParents`, openflexo-core `CORE-D-95` / `CORE-D-96`): a concept extending a nested concept
must be declared in the container of its parent, or in a specialization of it. So the editor offers moves that the validation then
reports as an error (for instance moving `Novel extends Book`, nested in `Shelf`, to the root).

Left open by openflexo-core `CORE-F-19` (phase 3b, "not decided").

**Options.**
- Filter: offer only the containers satisfying the rule (the concept's ancestors decide).
- Allow but warn: keep every candidate, and show the ones breaking the rule as such (greyed, or with the validation message).
- Leave as is: the validation reports the error after the move.

**Acceptance criteria.** The selector, the creation wizard and drag and drop apply one and the same rule (`isAcceptableContainer`),
covered by `TestAcceptableContainer` with a concept extending a nested one and one extending a root one.

**Progress (2026-11-23).** Decided with the user: filter (a container breaking the rule is neither offered nor accepted by a drop),
check the ancestors and the descendants of the moved concept, and in the creation wizard filter by the parents chosen so far and block
(error, no Finish) when a parent added afterwards makes the container incompatible. The rule lives in openflexo-core, next to the
validation it mirrors: `ContainerFlexoConceptMustBeConsistentWithParents.isAcceptableContainer(concept, container)` (ancestors and
descendants) and `isAcceptableContainerForParents(parents, container)` (a concept still to be created); `applyValidation` uses the same
code. `FMLFIBController.isAcceptableContainer` (inspector selector, drag and drop) and `isAcceptableContainerForParents` (wizard)
apply it after the structural checks; `FIBFlexoConceptSelector` has a `parentConcepts` parameter, and the wizard page follows the
parent entries. Tests: `TestAcceptableContainer` (test5, test6), `TestConceptContainment.theRuleTellsWhichContainersAreAcceptable`.

**Resolution (2026-11-23).** Done as described above (core `0b53cbd69`, ui `68fde0e`), checked by the user in the Maintainer
(inspector selector, drag and drop to the root, wizard error when a root parent is added).

Accepted (decided with the user after the review, 2026-11-23): the Reset button of the container selector still makes the concept a
root concept without applying the rule (the validation then reports it); the default container of the creation wizard stays the
focused concept, so "create a child of" a nested concept opens the wizard in error until the container is chosen. Known limits: only
the loaded concepts extending the moved one are checked (`getChildFlexoConcepts`); the parent selector of the wizard is not filtered by
the container (the page reports the incompatibility).

### UI-F-5 — Improve code completion in the FML editor and in the FML language server  ·  `DONE`

**GitHub:** [openflexo-team/openflexo-ui#13](https://github.com/openflexo-team/openflexo-ui/issues/13)

**Problem.** The code completion of the FML editor is rudimentary. It proposes little and mostly independently of the context, so that writing FML still requires knowing the names, the types and the syntax by heart. The same holds for the language server.

Verified on the current `3.0` branch: there are two completion mechanisms.
- The integrated FML editor of `fml-technologyadapter-ui`, in the package `org.openflexo.fml.rstasupport` (`FMLCompletionProvider`, `FMLSourceCompletionProvider`, `BindingVariableCompletionFactory`, `BindingPathElementCompletionFactory`, template and shorthand completions), built on the RSyntaxTextArea auto-completion.
- The language server `fml-lsp` of `openflexo-core` (`CompletionProvider`), used by external editors.

Entries `CORE-F-20` and `CORE-F-21` of `openflexo-core` already list completion as tooling of the syntax they introduce.

**Goal.** Improve the completion in both the integrated FML editor and the FML language server, so that it proposes what is valid at the cursor, with the information needed to choose.

**Open questions.** Nothing is decided yet; the design is part of this entry.
- Cases to cover: after a dot in a binding path, types, behaviours and their arguments, `select … where`, imported concepts, annotations, keywords by context. The current state has not been inventoried, and a list of what is missing or wrong is to be established first.
- Quality: completion aware of the context and of the type (only valid proposals), documentation shown with a proposal, parameters of behaviours, automatic import, relevance ordering, response time.
- Architecture: whether the integrated editor and the language server share one completion engine (where it lives, and how each front end uses it), or stay separate.
- Repository split: a single entry for both targets, or two linked entries (`openflexo-ui` and `openflexo-core`).
- Relation with the syntax tracked in `CORE-F-20` (lambdas) and `CORE-F-21` (anonymous element of `where`), which add things to complete.
- Impacts to inventory: localization, performance on large models, the state of an incomplete or invalid document while it is being typed.

**Decided (2026-12-21).** One completion engine shared by the editor and the language server, in `fml-completion` of `openflexo-core`
(`CORE-F-42`, which holds the design and its progress); this entry is the editor side: the adapter, and the cleanup of what it replaces.

**Progress (2026-12-21).** The editor completes through the engine (`EngineCompletions`, `EngineCompletion`, `EngineTemplateCompletion` in
`org.openflexo.fml.rstasupport`): members after a dot, the names that begin a path, the types, the keywords valid at the caret. What the engine does
not know yet stays with the editor, chosen by the place of the caret: the `use` declarations, the Java
classes of an import, the templates. Removed: the position-based context of the editor and its path-element and variable completion classes.
The templates are the engine's too (`CORE-F-42`), the declarations of a model slot or of a role included: the two shorthand caches of the editor only keep the comment completions. All completions of the editor now come from the engine, Java imports and comments included. The Java-source support code of `rstasupport` that nothing reached is removed (2026-12-23): 104 files, about 20 000 lines (class file reader, Java
parser, jar manager, link generator, parameter choices, javadoc link handler), and the indexing of the JDK classes at the activation of the FML
technology adapter, which only served them. Links and parameter choices worked on a Java syntax tree that was always null. Tried in the
application: completion, parameter assistance and the added import work; hovering a word showed no tooltip (the completions have none), and
Cmd+Shift+O raised a NullPointerException (a Java outline with no outline class): both wirings are removed. A tooltip with the type and the
documentation of what is hovered, and a "go to concept" for FML, would be new features, to be written on the completion engine.

**Resolution (2026-12-23).** The completion of the editor and of the language server is the one engine of `fml-completion` (`CORE-F-42`, done, with its
measure of the response time and its localized texts). Completion, parameter assistance and the added imports were checked in the application. The
former Java editing support of `rstasupport` is removed. Accepted as it is: no test drives a real editor for the completion (`TestFMLEditor*` need a
display); the tests of the adapter ask its provider without one. New features, to be opened if wanted: a tooltip on what is hovered and a "go to
concept", both on the engine.

**Acceptance criteria** (to be refined once the cases are listed).
- The listed cases are completed in the integrated editor, with only valid proposals for the context.
- The same cases are completed by the language server, as decided.
- A test covers each case (see the `TestFMLEditor*` tests), and the response time on a representative model is measured.
- The new texts are localized in English, French and Dutch.

### UI-F-6 — One contextual menu in the FML editor, for the text and for the FML objects  ·  `DONE`

**GitHub:** [openflexo-team/openflexo-ui#15](https://github.com/openflexo-team/openflexo-ui/issues/15)

**Problem.** The FML editor shows two unrelated right-click menus. In the text (`FMLRSyntaxTextArea`), the menu of RSyntaxTextArea:
undo/redo, cut/copy/paste, select all, folding, re-indent. On an object of a browser, the menu of `ContextualMenuManager`: the
`FlexoAction`s of that object. No FML action can be reached from the text, and the two menus mean different things for the same
command (copy, undo).

**Verified (2026-12-14, reading the code).**
- The text maps to objects through `FMLObjectNode.getFMLObjectAtLocation(row, col)`, used only by the triple-click. The locations are
  those of the last parsed text (`FMLEditor.lastParsedText`).
- Two undo stacks: keystrokes go to the `RUndoManager` of the text area; a `FlexoAction` goes to `FlexoUndoManager`, then the model is
  printed again over the whole text (`setTextNoParsingAnalysis`, a `JTextComponent.setText`), which is also recorded by the
  `RUndoManager`. The model edits done by a parse (`updateWith`) reach `FlexoUndoManager` as an unidentified recording: the FML
  factory has the editing context, and its ignore handler is only active while deserializing.
- Copy/paste: Cmd+C in the text is taken by the text area (text); Edit ▸ Copy of the menu bar runs `CopyAction` on the focused object
  (FML). `FlexoClipboard` never touches the system clipboard.
- An FML action run while the text holds unparsed edits works on a model that does not match the text; printing the model then
  overwrites those edits.

**Decided with the user (2026-12-14).**
- Context: on a right-click, the caret goes to the click unless it is inside the selection. The designated object is the one whose
  name (highlight fragment) holds the caret, else the innermost object around the caret; the enclosing objects go up to the
  compilation unit.
- The caret drives the global selection: the inspector follows the text.
- One menu: the actions of the designated object, one submenu per enclosing object, then the text commands (edit), then the source
  commands (re-indent, folding).
- Text edited but not parsed yet: it is parsed before the menu shows; when it does not parse, the FML part is disabled.
- Copy/paste: the focus decides. In the text it is always text; in a browser it is FML. An FML copy also puts the FML text of the
  objects on the system clipboard, so that pasting it in the text gives FML, turned into objects by the parse.
- Undo: in the FML editor the text is the reference. The model is printed into the text as a minimal edit (common prefix and suffix
  kept), the model edits of a parse are not recorded by `FlexoUndoManager`, and Edit ▸ Undo follows the focused text area.

**Acceptance criteria.**
- A right-click on a concept name shows the actions of that concept, submenus for the enclosing objects, and the text and source
  commands; the same in a behaviour body gives the behaviour.
- The inspector follows the caret.
- Undo after an FML action run from the text menu restores the text and the model in one step, and Edit ▸ Undo does the same as Cmd+Z.
- Tests on the context resolution and on the minimal edit; new texts localized in English, French and Dutch.

**Progress (2026-12-14).** Implemented.
- Context: `FMLObjectNode.getFMLObjectsAtLocation` (fml-parser) gives the objects holding a position; `FMLEditor.getContextAt` builds an
  `FMLTextContext` from it. The locations are those of the text last parsed (`locatedText`), which is not always the text in sync with
  the model: a text printed from the model is only located once parsed again (UI-D-9). The designated object is the innermost one that
  is not a statement (in a behaviour body, the behaviour); an annotation designates the object it annotates.
- Menu: `FMLRSyntaxTextArea.configurePopupMenu` puts in front of the text menu the FML part built by `FMLEditor.makeFMLMenu`, through
  `ContextualMenuManager.addActionsTo` and `makeSubMenu`. The global selection of a submenu is its own object, so that an action of the
  container (Delete) does not act on the object under the caret.
  The FML Copy, Cut, Paste and Select all are not offered in the menu of the text (found by the user in the application, 2026-12-14:
  the menu showed them twice): in the text these commands are those of the text, the FML ones stay in the browsers.
  An FML deletion in the menu of the text names its object ("Delete Concept Book") and does not show the Delete key: in the text that
  key deletes the next character.
  The text commands of the menu (undo, redo, cut, copy, paste, delete, select all) have the labels (platform dictionary), icons and shown
  shortcuts of the FML ones; RSyntaxTextArea showed no icon and no shortcut.
- The caret drives the selection (after 300 ms, only when the text has the focus and its objects are located), without scrolling the text.
  The editor removes only its own highlights (it removed those of the text area too: the selection, the marked occurrences).
- Undo: the model is printed into the text as a minimal edit (`replaceTextNoParsingAnalysis`). A parsing of an edited text is one step of
  the undo history of the application, named "FML text edit"; a parsing of the same text records nothing. An unidentified recording
  open before (edits outside any action) is closed first and stays a step of its own: renaming it would add it twice to the history,
  which then stops at it once undone.
- Edit menu: `FocusedEditCommands` (flexo-ui) lets a component holding the focus run the commands of the Edit menu; the FML text area
  gives its own (undo, redo, clipboard, select all). Undo and redo read the history of that text area, not the actions shared by every
  RSyntaxTextArea.
- Clipboard: Copy and Cut of FML objects also put their FML text on the system clipboard (`FMLTextTransfer`).
- Tests: `TestFMLTextContext`, `TestFMLEditorUndo` (fml-technologyadapter-ui).

**Decided during the implementation, confirmed by the user (2026-12-14).** The edits of a text parsing are not left out of the undo history of the application, as
first planned, but recorded as one named step: both histories then hold every change, in order, and the focus picks the one used. Left
out, an undo of an earlier action from a browser would run on a model changed by the text since.

**To check in the application.** With the macOS screen menu bar, that Cmd+Z, C, X, V in the text run once, not also through the menu.
A right-click on an edited text parses it (one undo step) and selects the designated object.

**Known limits.** An undo from one history is recorded as a new step in the other one (the two histories are logs, not one shared
history). The FML part of the menu needs the application (no menu for an editor used alone).

**Resolution (2026-12-14).** Done as described above (core `e0ef66dc4`, ui `6ebb611`), checked by the user in the application: one
menu in the text, labels, icons and shortcuts aligned, the Edit menu and the keys acting once on the text, copy of an object in a
browser pasted as FML in the text. Decided with the user: a parsing that changes the model is one undo step named "FML text edit".
Accepted: the two undo histories (the text, the application) are logs of every change, the focus picks the one used; a right-click
on edited text parses it.

### UI-F-7 — The folder selector hides the directories of resources  ·  `DONE`

**GitHub:** [openflexo-team/openflexo-ui#16](https://github.com/openflexo-team/openflexo-ui/issues/16)

**Problem.** The folder selector (`FIBRepositoryFolderSelector`), used to choose where to create or move something (the folder of a
new VirtualModel instance with `Instantiate`, CORE-F-33), lists folders that are the directory of a resource: `Foo.fml/`,
`Foo.fml.rt/`, their sub-directories (`Localized/`), the directory of a project. A technology adapter creates a repository folder for
every directory it explores and does not ignore those of the resources of the other technologies. They are not places to put
something.

**Decision (2026-12-14).** An option of the selector, not a change of the repositories: `hideResourceDirectories`, true by default for
every use of the selector. A folder is hidden when its directory, or the directory of one of its parent folders, is the directory of a
resource of its resource center (an IO delegate based on a directory, in a file system or in a jar). A directory named like a resource
but holding none stays shown.
A project (user's decision, 2026-12-14): its directory `Foo.prj/` is hidden in the resource center that holds it (choosing it wrote
into the project behind its back), but when the project is open the selector shows, in its place, the root folder of the project (the
same root as at the top level of the tree, labelled with the name of the project); choosing it chooses the project. A closed project
is not shown: choosing a folder never opens a project.

**Done.**
- `FIBRepositoryFolderSelector`: parameter `hideResourceDirectories`, `isShownFolder(folder)` used by the `visible` binding of the
  folder element of `RepositoryFolderSelector.fib` and by the text search; the directories are computed once per resource center and
  selector (`collectResourceDirectories`, `isInResourceDirectory`).
- `showResources` (user's decision, 2026-12-14): the resources a folder holds are listed under it, greyed out, to tell what is
  already there (unchanged default); false shows folders only. The `Instantiate` wizard sets it to false.
- Open projects: `getOpenProjectRootFolders(folder)`, a second `Children` of the folder element; a project is open when its resource is
  loaded and it is still registered as a resource center (the resource stays loaded after `close()`).
- Tests: `TestRepositoryFolderSelectorResourceDirectories` (flexo-ui-test: every folder of the FML and FML-RT repositories of the test
  resource centers, jars included, against an expectation computed otherwise; fails when the filter is disabled);
  `TestRepositoryFolderSelectorOpenProjects` (a project created in a resource center is offered by its root while open, not once
  closed; fails without the registration check; the root of a project opened on its own stays shown).
- The root folder of a resource center is never hidden. Seen in the running application (2026-12-14, a probe attached to it): a
  project opened on its own, outside any resource center, lists its own project resource, whose directory is the project root, so
  the first version of the filter hid the project entirely.

**Resolution (2026-12-14).** Done in openflexo-ui (09ab213); checked in the running application. Left, accepted:
- the repositories still hold a folder for every directory of a resource: only the selector filters them;
- an open project inside a resource center appears twice, at the top level and in place of its directory, under the name of the
  project (not `Foo.prj`);
- the folder preselected by the `Instantiate` wizard (root of the instance repository) is not the object of the tree (root of the
  global repository), so it may not be highlighted when the selector opens.
