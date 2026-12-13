---
name: violet-diagram
description: Writes Violet UML Editor diagram files (*.violet.html) from scratch, without the application, for any of its 16 diagram types - UML class, sequence, state, use case, activity, object; BPMN business process; database ERD; flowchart; org chart; IT & network architecture; interface mockup (wireframe); building plan; electrical and electronic schematics; blank diagram - with elements, links, texts, fonts, colors, line styles and thicknesses that Violet opens exactly as drawn. Use it whenever someone wants a diagram "for Violet", a .violet.html file, or asks to model/draw one of these diagrams and Violet is their tool, and also to read, fix or extend an existing .violet.html.
---

# Violet diagram files

A Violet file is an HTML page (a self-contained viewer) holding the diagram as XML in `<script id="content" type="text/xml"><![CDATA[ ... ]]></script>`. Violet reads only that XML: it is a direct serialization of its Java objects, so every tag and value must be exactly what Violet writes. Everything in this skill (tags, defaults, sizes, rules) was extracted from Violet itself and checked by loading the files in it.

Without Violet you can't see the result, so coherence comes from three things: the rules in the references, a careful layout on paper (coordinates), and `scripts/violet.py`, which completes, checks and wraps the XML.

## With Violet's MCP server

Look at your tools first. If they include Violet's (`render_diagram`, `check_diagram`, `save_diagram`, `show_diagram`...), the user's Violet is reachable: it draws and checks diagrams itself, so use it on top of this skill (the references still tell what to write):

- `render_diagram` with the XML returns the picture **exactly as Violet draws it**, with the problems found (refused links, elements lying upon each other). Look at it after each draft and fix the XML until it is right: this is the preview the user sees in the conversation too.
- `check_diagram` is cheaper: the problems and the bounds of every element, to fix a layout.
- `describe_diagram_type` gives a type's elements, rules and a sample made by Violet itself.
- `save_diagram` writes the `.violet.html` (with its picture, unlike the build), `show_diagram` opens it in the user's Violet window, `read_diagram` reads a file back after the user changed it.

`scripts/violet.py build` stays useful for its completions (shortcuts, shape definitions): write with it, then render with the server. Without these tools, follow the workflow below alone; the server can't be reached from a skill, it must be added to the assistant's MCP servers by the user (Violet desktop, *File > Artificial intelligence*).

## Workflow

1. **Pick the diagram type** in the table below and read its reference file (`references/<key>.md`): the hand-written part explains the notation and how to model it; the generated part lists every element, link, property, default size, connection rule and containment rule. Read `references/common.md` if you use notes, grouping areas, free texts, images, lines or basic shapes, and `references/style.md` for colors, texts and fonts.
2. **Model before drawing.** List the elements and the links. For each link, check in the reference's "Connection rules" that this link kind may go from this start element to this end element. **The arrow head (triangle, diamond, V) is always drawn at the END node**, so the direction matters (table below).
3. **Lay it out**: give every element a `location` (top left corner, in pixels, x to the right, y down) from its size in the reference. Leave 60-100 px between elements (labels need room), align rows and columns on multiples of 10, keep the main flow left to right or top down. Elements grow with their texts: count about 7 px per character at 12 pt.
4. **Write the XML** in a file (e.g. `diagram.xml`), with the shortcuts below.
5. **Build**: `python scripts/violet.py build diagram.xml -o "Name.violet.html"`. It completes the shortcuts, checks everything it can (tags, ids, references, connection rules, containment, enum values, colors, overlaps, sequence and BPMN rules) and writes the page. Fix every ERROR and read every WARNING; build again until clean. Where Java 17 or later is installed, the build has Violet itself (its jar, `assets/violetumleditor.jar`, put in this skill by Violet) write the file, with the pictures of the diagram, so it shows the diagram wherever it is opened, the preview of this conversation included. Without Java (or without the jar), the file is written with a "no picture yet" placeholder and a WARNING says why.
6. **Deliver** the `.violet.html` (with Violet's MCP server: render it first, then `save_diagram` / `show_diagram`). Tell the user how to open it: Violet desktop, *File > Open*; Violet online, *File > Import from > This device > Diagram file*; or open the file in a browser and click **Edit online**. If the build warned that the file has no picture, say so: the page shows a "no picture yet" placeholder until Violet opens the file and saves it once (Violet draws the picture).

To change an existing file: `python scripts/violet.py extract file.violet.html > diagram.xml`, edit, build again. Keep the existing ids.

If you can't run Python, write the complete form yourself (HTML texts with their block style, a `<definition>` copied from the reference for each shape, an `<id>` on every element and link) and paste the XML in place of `${content}` in `assets/template.violet.html`, replacing `${version}` by `@VIOLET_VERSION@` (the version of Violet that gave this skill) and `${image}`, `${imageDark}` by an empty string, `${imageWidth}`/`${imageHeight}` by `1` (no picture: Violet adds it when it saves the file).

## Diagram types

| key | Root element | Diagram (EN / FR) | Reference |
|---|---|---|---|
| class | `classDiagramGraph` | UML class / Diagramme de classe | references/class.md |
| object | `objectDiagramGraph` | UML object / Diagramme d'objet | references/object.md |
| usecase | `useCaseDiagramGraph` | UML use case / Cas d'utilisation | references/usecase.md |
| state | `stateDiagramGraph` | UML state machine / Diagramme d'état | references/state.md |
| activity | `activityDiagramGraph` | UML activity / Diagramme d'activité | references/activity.md |
| sequence | `sequenceDiagramGraph` | UML sequence / Diagramme de séquence | references/sequence.md |
| bpmn | `processDiagramGraph` | Business process (BPMN) / Processus métier | references/bpmn.md |
| data | `dataDiagramGraph` | Database (ERD, crow's foot) / Base de données | references/data.md |
| flowchart | `flowchartDiagramGraph` | Flowchart / Logigramme | references/flowchart.md |
| orgchart | `orgChartDiagramGraph` | Organization chart / Organigramme | references/orgchart.md |
| infrastructure | `infrastructureDiagramGraph` | IT & network architecture, datacenter racks / Architecture IT & Réseau | references/infrastructure.md |
| mockup | `mockupDiagramGraph` | Interface mockup (wireframe) / Maquette d'interface | references/mockup.md |
| floorplan | `floorPlanDiagramGraph` | Building plan 2D / Plan de bâtiment | references/floorplan.md |
| electrical | `electricalDiagramGraph` | Electrical installation schematic / Schéma électrique | references/electrical.md |
| electronic | `electronicDiagramGraph` | Electronic schematic / Schéma électronique | references/electronic.md |
| free | `freeDiagramGraph` | Blank diagram (basic shapes) / Diagramme vierge | references/free.md |

Choose the most specific type: a UML class model goes in `class`, not in `free`. Every type also offers the common elements and the generic links.

## Anatomy of the XML

```xml
<classDiagramGraph>
  <nodes>
    <classNode>
      <location x="40.0" y="40.0"/>
      <id value="order"/>
      <name><text>&lt;html&gt;&lt;div style="margin:0;padding:0;text-align:center;font-size:16pt;"&gt;Order&lt;/div&gt;&lt;/html&gt;</text></name>
      <attributes><text>&lt;html&gt;&lt;div style="margin:0;padding:0;text-align:left;font-size:12pt;"&gt;- id : long&lt;br&gt;- date : Date&lt;/div&gt;&lt;/html&gt;</text></attributes>
    </classNode>
    <classNode> ... <id value="line"/> ... </classNode>
  </nodes>
  <edges>
    <compositionEdge>
      <startNode id="line"/>
      <endNode id="order"/>
      <id value="order-lines"/>
      <startLabel><text>...1..*...</text></startLabel>
    </compositionEdge>
  </edges>
</classDiagramGraph>
```

**Nodes** (`<nodes>`, in drawing order: later ones are drawn on top; grouping areas and background shapes are always drawn behind):

| Child | Meaning |
|---|---|
| `<location x=".." y=".."/>` | Top left corner. On the diagram: absolute. Inside a parent's `<children>`: relative to the parent. Required. |
| `<id value=".."/>` | Unique string among nodes and links. Readable ids (`order`, `t1`) are fine. Required (the build adds missing ones). |
| `<children>` | Child nodes, only where the reference's "Containment" allows it (package > class, lifeline > activation bar, object > field). |
| `<preferredSize width=".." height=".."/>` | Size wanted. For boxes it is a minimum (they grow to fit their texts); for shapes, grouping areas, pools and images it is the size. |
| `<backgroundColor .../>`, `<borderColor .../>`, `<textColor .../>` | `red green blue alpha` 0-255. Leave them out for the default look (white, grey 191 border, grey 91 text). See references/style.md. |
| `<borderWidth>` | Thickness 1-10 (drawn 1, 1.5, 2, 2.5, 3.25, 4, 5, 6.25, 8, 10 px). |
| text properties (`<name>`, `<text>`, `<title>`, `<attributes>`...) | See Texts below. Which ones exist depends on the element (reference tables). |
| `<group>` | Optional group name: nodes of the same group are selected and moved together. |
| other properties | Enums as `<taskType name="USER"/>`, numbers and strings as `<sides>6</sides>`. See the reference. |

**Links** (`<edges>`, after all nodes):

| Child | Meaning |
|---|---|
| `<startNode id=".."/>`, `<endNode id=".."/>` | Empty references to node ids. Required. Start = where the link leaves, end = where the arrow head is. |
| `<id value=".."/>` | Unique. |
| `<startLocation x y/>`, `<endLocation x y/>` | Optional point relative to the node's location. Only needed to choose a **pin** of a component (electronic/electrical/rack, nearest pin wins), a **column** of a database table (row y), or a call's height in a sequence. Leave out elsewhere. |
| `<lineStyle name=".."/>` | `SOLID`, `DOTTED`, `DASHED`. |
| `<startArrowHead name=".."/>`, `<endArrowHead name=".."/>` | `NONE`, `V` (open), `HALF_V`, `TRIANGLE` (hollow), `BLACK_TRIANGLE` (filled), `DIAMOND` (hollow), `BLACK_DIAMOND` (filled). |
| `<bentStyle name=".."/>` | Path: `AUTO` (routed automatically, orthogonal, the usual choice), `STRAIGHT`, `HV`, `VH` (one bend), `HVH`, `VHV` (two bends), `FREE` (through `<transitionPoints>`). |
| `<angleStyle name=".."/>` | Corners: `RAW` (sharp), `ROUNDED1`, `ROUNDED2`, `ROUNDED3` (more rounded). |
| `<startLabel>`, `<middleLabel>`, `<endLabel>` | Texts at the start, middle, end (state transitions have a single `<label>`). Multiplicities go in start/end labels. |
| `<borderWidth>`, `<borderColor>` (line and text color), `<textColor>` | Thickness and color, as for nodes. |
| `<transitionPoints><transitionPoint x=".." y=".."/>...</transitionPoints>` | Absolute points the line goes through, with `bentStyle` `FREE`. |
| `<startAnchor>N:0.25</startAnchor>`, `<endAnchor>` | Optional fixed attachment: side `N`/`S`/`E`/`W` + fraction along it (from left/top). Kept only while the other node faces that side. |

The diagram-specific links have a fixed look (a dependency is always dotted with a V): write only the properties shown in the reference. **A `genericEdge` must carry its whole preset** (`lineStyle`, `angleStyle`, both arrow heads, `bentStyle`), else Violet draws it dotted and straight (its former default).

### Direction of links (arrow head at the END)

| Link | start -> end |
|---|---|
| inheritance / generalization (class, use case) | child -> parent |
| interface implementation | class -> interface |
| composition / aggregation (diamond) | part -> whole |
| dependency | client (user) -> supplier (used) |
| association with arrow | from the class that knows the other -> the class known |
| «include» | including (base) use case -> included use case |
| «extend» | extending use case -> extended (base) use case |
| actor - use case interaction | actor -> use case |
| call / return (sequence) | caller bar -> callee; return: callee bar -> caller bar |
| transitions, flows, sequence flows | in the order of execution |
| message flow (BPMN) | sender -> receiver |
| object reference | field -> referenced object |
| database relationship | parent (the "one" side, holding the primary key) -> child (holding the foreign key) |

## Texts

Every text is a rich text, written as an element holding a `<text>` whose content is HTML, escaped for XML:

```xml
<name><text>&lt;html&gt;&lt;div style="margin:0;padding:0;text-align:center;font-size:16pt;"&gt;Order&lt;/div&gt;&lt;/html&gt;</text></name>
```

The `div` style carries the alignment, default size, underline and bold of the text as a whole, and Violet reads them **only** from there: without it a text falls back to left aligned 12 pt, so a class name would no longer be centered and large. Each property has its own default style, listed in the reference tables (e.g. class name `text-align:center;font-size:16pt;`, lifeline name `...;text-decoration:underline;`, grouping area title `...;font-size:14pt;font-weight:bold;`).

**Shortcut** (with the build): write the plain text, `<name>Order</name>` or `<name><text>Order</text></name>`; a line break in it becomes a new line. The build wraps it with the default style of that property. Write the full HTML yourself only for inline styling (bold words, colors, fonts): see references/style.md (`<b>`, `<i>`, `<u>`, `<font color face size>`, `<span style>`, `<br>`, bullets `•&nbsp;`, 6 fonts: Roboto (default), Oswald, Lora, Courier Prime, Comfortaa, Caveat).

## Shapes

Shape diagrams (flowchart, org chart, IT architecture, mockup, building plan, electrical, electronic, blank) use `<shapeNode>`, which keeps its own copy of the drawing in `<definition>`. With the build, write `<shapeNode shape="Decision">` (English name from the reference table, or the French one) and it fills the definition and size. Texts go in `<text>`, `<text2>`, ... in the order of the zones listed for the shape (e.g. resistor: `text` = name "R1", `text2` = value "10 kΩ"). Give each shape a `<text>` when it has a zone: Violet names a shape after its tool only when the user drops it. `python scripts/violet.py shapes <key>` lists the shapes; `shape <key> "<name>"` prints one complete.

Components with **pins** (electronic, electrical, rack equipment): links attach to the pin nearest to `startLocation`/`endLocation` (relative to the component, pin coordinates in the reference). Without a location Violet picks the free pin facing the other end. Wires are `genericEdge` "Line" (SOLID, AUTO): they leave each pin along its leg and run orthogonally.

## Coherence checklist

- Every link kind is allowed between its two elements (reference rules) and points the right way.
- Children are inside the right parent (`<children>`), with locations relative to it; nothing else nests.
- Ids are unique; every `startNode`/`endNode` names an existing node; nodes come before edges.
- No two elements overlap unless one is a container meant to surround the other (grouping area, pool, package, background shape); the container's bounds really surround them.
- Texts have their block style (or are plain and built); special characters are escaped (`&amp;`, `&lt;`); the content never contains `]]>`.
- Colors come from the palette (references/style.md) unless the user asks otherwise; one meaning per color.
- The notation is respected: read the "Modeling" section of the reference for the diagram (e.g. sequence calls and returns pair up; BPMN sequence flows stay inside a pool, message flows cross pools).

## Files of this skill

- `references/<key>.md`: one per diagram type (modeling notes, example, generated catalog).
- `references/common.md`: common elements (note, image, grouping area, free text, marker, free line, rectangle, polygon, ellipse, big arrow) and the five generic links.
- `references/style.md`: colors, texts, fonts, line styles, thickness, arrow heads, paths.
- `scripts/violet.py` + `scripts/catalog.json`: build / check / extract / list shapes.
- `assets/template.violet.html`: the page Violet writes around the XML.
- `assets/violetumleditor.jar` (in the skill Violet hands out, not in its sources): Violet itself, which the build runs to write the files with their pictures (`java -jar assets/violetumleditor.jar -writeDiagram diagram.xml "Name.violet.html"`, Java 17 or later).
