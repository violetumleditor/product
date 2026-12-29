# AGENTS.md: Violet UML Editor

Instructions for any coding assistant (ChatGPT, Codex...) working in this repository. The state of the work and what comes next are in [HANDOFF.md](HANDOFF.md): read it too before the first change.

## Read this first

1. This file, whole.
2. [HANDOFF.md](HANDOFF.md): where the work stands.
3. [CLAUDE.md](CLAUDE.md), **only the parts about what you change**. It is the technical memory of the project, whatever its name: how each part works, why, and what was tried and refused. It is about 200 KB with lines of up to 30,000 characters, so it is not loaded by itself and must not be read whole. Search it for a class, a behavior or a word, and cut the lines:

   ```bash
   grep -n '^#' CLAUDE.md                                       # its sections
   grep -noE '.{0,300}MoveSegmentBehavior.{0,700}' CLAUDE.md     # what it says of a class
   ```

When documents disagree: the code, then CLAUDE.md, then the rest. Known to be out of date in CLAUDE.md: the version (now `2.8.0-SNAPSHOT`, `applicationVersion` in the root `pom.xml`) and the number of tests (now about 870). `.github/copilot-instructions.md` is out of date as a whole.

## The project

An editor of diagrams in Java (Swing): UML, BPMN, database, flowchart, org chart, architecture, mockup, electrical and electronic schematics. The repository is **public**, under the GPL, version 2 or later, with the additional permission of `LICENSE-EXCEPTION.md`.

| Repository | Content |
|---|---|
| `violetumleditor/product` (this one, public, `master`) | The framework, the diagram plugins, the desktop application |
| `violethomeeditor/product` (private, `master`) | Violet Home Editor (house plans) and the web versions of both applications |

Both are named `product`: mind the organization. The other address of this one, `violetumleditor/violetumleditor`, leads to the same repository.

The second one depends on the Maven artifacts of this one. **Nothing here may depend on it, nor need it to build.** A change of the framework, of `violetproduct-common` or of the shared skill script reaches it at its next build: keep what it uses.

| Module | Content |
|---|---|
| `violet-framework` | Model, canvas, behaviors, files, themes, translations |
| `violetplugin-*` | One kind of diagram each |
| `violetproduct-common` | What both applications share: main window, menus, startup, browser bridge |
| `violetproduct-swing` | Violet UML Editor, its tests with every plugin, its AI skill (`src/main/resources/ai/violet-uml-editor`) |
| `violetproduct-exe`, `violetproduct-deb` | Packages, no Java |

## Set up, build, test

JDK 21 and Maven 3.9. The bytecode target is Java 17. The first build needs the network (Maven Central, and `violet.sourceforge.net` for a few old artifacts).

```bash
export LC_ALL=C.UTF-8        # without UTF-8, DiagramArchiveTest fails on a file name with accents

mvn -B -q install -DskipTests -pl violetproduct-swing -am       # what violethomeeditor/product needs
mvn -B test -pl violet-framework -am                            # the framework alone, a few seconds
mvn -B test -pl violetproduct-swing -am                         # every test, about 2 minutes
mvn -B test -pl violetproduct-swing -am -Dtest=NodeMagnetsTest -Dsurefire.failIfNoSpecifiedTests=false   # one class
java -jar violetproduct-swing/target/violetumleditor-2.8.0-SNAPSHOT.jar    # run it, needs a display
```

Building everything (`mvn package` without `-pl`) also makes and signs the Windows executable, which asks a timestamp server. Without access to it, the build fails at `violetproduct-exe`: "Unable to complete the timestamping". It says nothing about the code: use the commands above.

Stack traces beginning with "[Violet] Unexpected error" or about a missing file of `/tmp/violet-tests...` may show in a build that passes. Trust the result of Maven.

## Rules that must not be broken

- **Files of the users**: every `.violet.html` file saved before must still open. Run the `Legacy*CompatibilityTest`s after any change of the saving, of a node or of an edge. The BPMN diagram alone has no such history.
- **No new dependency** without asking: the look and feel, the PDF export and the texts were written here to have none. No Spring, no XStream.
- **Never an `if` on the application**: a difference between Violet UML Editor and Violet Home Editor is a method of `IVioletProduct`.
- **Texts shown to the user**: in English, French and German at least (`Foo.properties`, `Foo_fr`, `Foo_de`, beside the class).
- **The skill follows the diagrams**: when an element, link, property, rule, shape or default changes, update the AI skill as `violetproduct-swing/src/test/skill/README.md` tells.
- **`violet.py` serves both skills**: `violetproduct-swing/src/main/resources/ai/violet-uml-editor/scripts/violet.py` also builds and checks the house plans of the private repository.
- **License header** at the top of every Java file, as in its neighbors. Never copy code of Violet 0.16.
- **Style**: that of the file you edit, mostly braces on their own line and 4 spaces.
- **Public repository**: no secret, no personal data, nothing of the private repository's code or business.
- Alex decided many details after trying them, and CLAUDE.md marks them "user's choice". Don't undo one without asking.

## Git and publication

- Commit messages follow Conventional Commits (`feat:`, `fix:`, `refactor:`, `docs:`, `perf:`).
- Work on a branch and show the result. Merge or push to `master` only when Alex says so for that change.
- **Every push to `master` starts `maven-publish.yml`** (about 15 minutes): tests, then publication to GitHub Packages and SourceForge. For documentation alone, put `[skip ci]` in the commit message.
- It does **not** update the websites: `violethomeeditor/product` does (its `publish.yml`). For a change in both repositories, push this one first, wait for its action to be green, then push the other one.
- If the action fails only on the upload to SourceForge ("Software caused connection abort"), run the failed job again.
- Never rewrite the history of `master`.

## Working with Alex

- Answer in French, plainly: the result first, few technical words.
- For anything seen on the screen, show a picture before publishing.
- Say what was tested and what wasn't.
- Before ending, bring CLAUDE.md up to date with what the next person must know (how it works, why, the choices of Alex), and add a line to the journal of [HANDOFF.md](HANDOFF.md).
