# Maintenance of the skills `violet` and `violet-home`

Each application hands out its own skill: `violet` (Violet UML Editor, 15 diagram types) and `violet-home` (Violet Home
Editor, house plans), side by side in `violetproduct-swing/src/main/resources/ai`. The script `violet.py` and the page
template exist once, in `ai/violet`; Violet adds them to the archive of `violet-home` (`AiSkill.sharedFiles`). What this
page says of `ai/violet` is true of both; the generator writes both at once.

The skill `violetproduct-swing/src/main/resources/ai/violet` lets an AI write `.violet.html` files without the application. Most of what it
knows about the diagrams (tags, default sizes and text styles, links, connection rules, containment, shapes with their
drawings and pins) is **extracted from Violet itself**, so it must be regenerated when the diagrams change: a new
element, link, property, rule, shape or library, a renamed tag, another default.

## Any assistant, not only one

The skill follows the open Agent Skills layout (a folder named after the skill, `SKILL.md` with a `name` and a
`description` in its front matter, then `scripts/`, `references/`, `assets/`), and its script needs only Python 3 and
its standard library, so assistants other than Claude can use it, and the folder can be read as plain documentation
by those that know nothing of skills. Keep it so: no instruction meant for one assistant in it. Only the folder of the skill is handed out
(File > Artificial intelligence, `-writeSkill`, the website's `get-skill.html`): nothing meant for one assistant goes there.

## What is generated, what is written by hand

- `references/<key>.md`: the part between `<!-- BEGIN GENERATED ... -->` and `<!-- END GENERATED -->` is generated;
  the part above it (modeling notes, layout advice, checked example) is written by hand and kept by the generator.
- `references/common.md`: same.
- `scripts/catalog.json` (used by `violet.py` to complete shapes, texts and to check rules) and
  `assets/template.violet.html` (copy of `XHTMLFileTemplate.violet.html`): generated.
- `SKILL.md`, `references/style.md`, `scripts/violet.py`: written by hand. Check them when colors (`ColorChoice`),
  text styles (`MultiLineString`, `HtmlTextParser`), fonts (`DiagramFont`) or enums (`LineStyle`, `ArrowHead`,
  `BentStyle`, `AngleStyle`) change.

## Regenerate

From the root of the repository, with `S` a scratch directory:

```bash
mvn -B -q install -DskipTests
mvn -B -q test -pl violetproduct-swing -Dtest=SkillCatalogDumpTest -Dskill.out="$S" -Dskill.lang=en -Dsurefire.failIfNoSpecifiedTests=false
mvn -B -q test -pl violetproduct-swing -Dtest=SkillCatalogDumpTest -Dskill.out="$S" -Dskill.lang=fr -Dsurefire.failIfNoSpecifiedTests=false
python violetproduct-swing/src/test/skill/generate_skill_references.py "$S" violetproduct-swing/src/main/resources/ai
```

The version of Violet is not written in the skill: `catalog.json` (and SKILL.md) hold the mark `@VIOLET_VERSION@`, which
`SkillResources` replaces by the version of the running Violet when it hands the skill out (File > Artificial intelligence, `-writeSkill`, get-skill.html), so the
files the skill writes name the true version, `-SNAPSHOT` included.

`SkillCatalogDumpTest` does nothing without `-Dskill.out`, so `mvn test` doesn't run it. It builds every prototype of
every plugin and asks the graphs (`isEdgeAllowed`, `canAddChild`) rather than reading the code, and writes
`catalog-<lang>.json`.

## Check

`SkillRenderCheckTest` (nothing without `-Dskill.check`) loads every `*.violet.html` of a directory with the real
persistence service, reports links Violet would refuse now and elements it couldn't resolve, writes a `.png` of each
diagram next to it and a `render-report.txt`:

```bash
mvn -B -q test -pl violetproduct-swing -Dtest=SkillRenderCheckTest -Dskill.check="<dir>" -Dsurefire.failIfNoSpecifiedTests=false
```

After a regeneration, extract the example of each reference (the `xml` block under "Example (checked in Violet)"),
build it with `python violetproduct-swing/src/main/resources/ai/violet/scripts/violet.py build <file>.xml`, run this check on them and look
at the pictures. In a sequence diagram, "edge not allowed now" for calls is expected: a call already made can't be made
again.
