# Handoff: Violet UML Editor

State on 29 December 2026, written by Claude for ChatGPT, which goes on with the work. The rules are in [AGENTS.md](AGENTS.md).

## Where it stands

- `master` is at `2a5292cf` (version `2.8.0-SNAPSHOT`), built, tested and published by its action. No pull request is open and no work is half done.
- On that commit, on a fresh Linux machine: 128 tests pass in `violet-framework`; in `violetproduct-swing`, 745 tests run, one skipped, and the only failure came from a machine without UTF-8 (it passes with `LC_ALL=C.UTF-8`).

## What changed last

| Commit | What |
|---|---|
| `2a5292cf` (PR 103) | `violet.py` checks the house plans better: furniture upon furniture, kitchen windows, openings nearly in line on a facade, light wells and hopper windows |
| `8dfe2f57` | `IEditorPart.showCentered(bounds)`: a view can be shown in the middle of the editor and stays there. Used by the house plan |
| `d554dd18`, `d8530def` | The last parts coming from Violet 0.16 rewritten from their behavior |
| `83ca9813` | Licenses and headers of every file |
| end of December | The house plan and the web version moved to `violethomeeditor/product`; `violetproduct-common` holds what both applications share |

## Open points

None is urgent, and none was asked for by Alex yet: ask before starting one.

- The README still speaks of FlatLaf and of a View menu, both gone.
- The issues of GitHub are mostly old, and may be solved already: try them on the present version first.
- Exports to draw.io and Visio were tested here only, never opened in those two programs.
- Kept for later in the menus: mind map, Gantt, SWOT, SysML, P&ID.

The branches `perf/*`, `preview/*`, `refactor/*`, `feat/*` and `claude/*` are finished or abandoned work: start from `master`, never from them.

## First message to give to ChatGPT

> Lis AGENTS.md puis HANDOFF.md. Cherche dans CLAUDE.md ce qui concerne la partie que tu vas modifier. Travaille sur une branche, lance les tests, montre-moi le résultat, et ne pousse rien sur master sans mon accord.

## Journal

One line per piece of work, the latest first: date, what changed, commit or pull request, what is left to do. It lets the next assistant, Claude included, take over.

- 2026-12-30: feat/universal-skill-logo – universal plugin archive, application icons and shared multi-view HTML viewer. Publish packages before the dependent web build.
- 2026-12-29: the AI skill is named `violet-uml-editor` (it was `violet`), at Alex's request: folder `ai/violet-uml-editor`, what one types in the assistant. The name of its .zip doesn't change. One already installed keeps its former name: install the new one, remove the former one.
- 2026-12-29: handoff written, nothing changed in the code.
