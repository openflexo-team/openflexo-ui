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

### UI-F-3 — A keyboard shortcut to comment and uncomment the selected lines of the FML editor  ·  `TODO`

**GitHub:** [openflexo-team/openflexo-ui#2](https://github.com/openflexo-team/openflexo-ui/issues/2)

**Problem.** Commenting a line or a block requires typing `//` by hand.

**Verified (2026-11-17, reading the code).** No toggle-comment action exists in the FML editor (`FMLEditor`).

**Acceptance.** A shortcut that comments or uncomments the selected lines (or the current one), listed in the localized key bindings, with a test.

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

### UI-F-5 — Improve code completion in the FML editor and in the FML language server  ·  `TODO`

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

**Acceptance criteria** (to be refined once the cases are listed).
- The listed cases are completed in the integrated editor, with only valid proposals for the context.
- The same cases are completed by the language server, as decided.
- A test covers each case (see the `TestFMLEditor*` tests), and the response time on a representative model is measured.
- The new texts are localized in English, French and Dutch.
