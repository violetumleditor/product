# Violet MCP server

A [Model Context Protocol](https://modelcontextprotocol.io) server that lets an AI assistant (Claude Desktop, Claude Code, any
MCP client) write Violet diagrams, **see them rendered by Violet itself**, fix them, save them as `.violet.html` files and show
them in the Violet window.

This module is a library: it is embedded in Violet's jar (`violetproduct-swing`). It is plain Java: the JDK and Violet's own
modules, no other library (JSON-RPC, JSON and HTTP are written with the JDK alone).

## Two ways to run it

### 1. Alone, from the command line

```bash
java -jar violetumleditor-<version>.jar -mcpServer [-mcpFolder=<folder>] [-mcpPort=<port>]
```

No window opens (headless). The MCP client talks with it on the standard input and output, one JSON-RPC message per line;
whatever Violet prints goes to the error output. `-mcpFolder` is where relative paths go (default: the home folder).

If a Violet window of this computer has its MCP server on (see below, same port), each request is relayed to it: the diagrams
then show in that window (tool `show_diagram`). The window may open or close while the client is connected; the client is told
that the tools changed.

### 2. In the Violet window

File > Artificial intelligence opens a dialog that tells what an assistant does with Violet, then the two ways, side by side:

- **The skill** `violet-diagram` (see below), *without Violet*: it teaches an assistant to write Violet files with no access
  to Violet at all (any assistant reading skills); the files are then opened in Violet. Its state and
  **Download the skill**, the zip archive assistants install a skill from.
- **The MCP server**, which *goes further*: the assistant works with Violet itself, sees the diagram Violet drew right in its
  conversation (`render_diagram`), gets the rules checked (`check_diagram`) and opens the diagram in the window
  (`show_diagram`). Its state (on, with its address `http://127.0.0.1:7531/mcp`, loopback only, requests from web pages of
  other sites refused; or off), a **Start** / **Stop** button, **Start with Violet** (turns it on at each launch, remembered
  in the preferences), **Copy the address**, to add to the assistant's MCP servers as an HTTP server. An assistant connected to the server gets the skill
  too.

In the web version (a web page can't listen to a port) the server part only says so; the skill can still be downloaded.

## Claude Desktop

Claude Desktop starts its local servers itself: write the entry into `claude_desktop_config.json` (Settings > Developer >
Edit config; on Windows `%APPDATA%\Claude\claude_desktop_config.json`), then restart Claude Desktop:

```json
{
  "mcpServers": {
    "violet": {
      "command": "C:\\Program Files\\...\\bin\\java.exe",
      "args": ["-jar", "C:\\...\\violetumleditor-2.8.0-SNAPSHOT.jar", "-mcpServer"]
    }
  }
}
```

## Claude Code

```bash
claude mcp add violet -- java -jar /path/to/violetumleditor-<version>.jar -mcpServer
# or, straight to the window whose server is on:
claude mcp add --transport http violet http://127.0.0.1:7531/mcp
```

## Tools

| Tool | What it does |
|---|---|
| `list_diagram_types` | The kinds of diagrams (UML, BPMN, ERD, flowchart, org chart, IT architecture, mockup, floor plan, electrical, electronic, blank). Each `type` is the root element of its XML. |
| `describe_diagram_type` | For one type: its elements and links with their XML element names, the links its rules allow between two kinds of elements, the properties of each link, and the XML of a sample made by Violet. `elements` picks the shapes the sample holds (shape diagrams). |
| `render_diagram` | Draws the diagram (XML or a file) exactly as Violet does and returns a PNG image, with the problems found: links the rules refuse, links without ends, elements lying upon each other. `theme`: light or dark; `scale`. |
| `check_diagram` | The same problems without an image, plus the bounds of every element and the links. |
| `save_diagram` | Writes a `.violet.html` file (with its light and dark images). Refuses to replace a file unless `overwrite` is true. |
| `read_diagram` | The XML content of a `.violet.html` file, to change an existing diagram (the user's changes made in Violet included). |
| `open_diagram` | Opens a saved file with the system's default program (a browser shows the diagram). |
| `show_diagram` | Only with a Violet window: writes the diagram (if `xml` is given) and opens it in the window, in place of the one open from the same file: a live preview. Refused while the user has unsaved changes on that diagram. |

The intended loop: `describe_diagram_type` → write the XML → `render_diagram` → look, fix, render again → `save_diagram` or
`show_diagram`.

## The skill `violet-diagram`

The skill in `src/main/resources/skill/violet-diagram` (open Agent Skills layout, usable by any assistant, even without this
server: it explains every diagram type, its notation, layout, colors, texts and fonts, and has a Python script to build a
`.violet.html` file) is packaged in the jar and offered by the server:

- as **resources** `skill://violet-diagram/<path>`: `SKILL.md` (listed first), `references/<type>.md`, `references/common.md`,
  `references/style.md`, `scripts/violet.py`, `scripts/catalog.json`, `assets/template.violet.html` (`resources/list`,
  `resources/read`; an unknown uri gets the error -32002). Every file under `src/main/resources/skill` is offered, so a
  sub-folder for one assistant (e.g. `claude/`) would be too;
- as the **prompt** `violet-diagram` (argument `request`, optional: the diagram wanted): `SKILL.md`, told to read the other
  files as resources and to check with `check_diagram` / `render_diagram` and save with `save_diagram` instead of the script.

The server's instructions point the assistant to them. How the skill is regenerated: `violetproduct-swing/src/test/skill/README.md`.
