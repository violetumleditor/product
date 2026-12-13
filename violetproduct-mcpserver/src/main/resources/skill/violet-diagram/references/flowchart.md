# Flowchart (Logigramme)

## Modeling

ISO 5807 style: **Start / End** (rounded ends) at both extremities, **Process** for an action, **Decision** (diamond, no text zone: put the question in a free text or a note beside it, or on its outgoing links' `middleLabel` `yes` / `no`), **Data** (parallelogram) for input / output, **Document**, **Database**, **Subprocess**, **Preparation**, **Manual operation**, **Delay**, **Connector** / **Off-page connector** to cut long flows.

Links: generic **Arrow** preset (`endArrowHead` BLACK_TRIANGLE, `bentStyle` AUTO); answers of a decision in `middleLabel`. Loops go back up with an arrow into the side of an earlier step.

## Layout

Top to bottom, one column for the main path (x constant, about 100-120 px between rows), branches 180 px to the side.

## Shapes, in short (all shape diagrams)

- Write `<shapeNode shape="Process">` with the **shape name** of the table below (English or French); the build copies the drawing (`definition`) and the default size into the element. Without the build you must copy them yourself from `scripts/catalog.json` (`diagrams.<root>.shapes.<name>`).
- `<preferredSize width=".." height=".."/>` stretches a shape; `<rotation>` (degrees clockwise) turns it.
- Text zones: `text` is the first zone of the table, `text2`, `text3`, `text4` the next ones (a node added by the tool shows its tool name in `text`: write your own). Zones the shape lacks are ignored. Some zones are drawn outside the shape (below an icon): that is normal.
- Links between shapes are generic links (presets in references/common.md); they stop on the drawing of the shape.
- Every common element (notes, free texts, grouping areas, basic shapes) is available too.

## Example (checked in Violet)

```xml
<flowchartDiagramGraph><nodes>
  <shapeNode shape="Start / End"><location x="100" y="20"/><id value="start"/><text>Start</text></shapeNode>
  <shapeNode shape="Process"><location x="100" y="120"/><id value="read"/><text>Read order</text></shapeNode>
  <shapeNode shape="Decision"><location x="110" y="230"/><id value="ok"/></shapeNode>
  <freeTextNode><location x="240" y="250"/><id value="q"/><text>Paid?</text></freeTextNode>
  <shapeNode shape="Process"><location x="100" y="360"/><id value="ship"/><text>Ship</text></shapeNode>
  <shapeNode shape="Start / End"><location x="100" y="470"/><id value="end"/><text>End</text></shapeNode>
</nodes><edges>
  <genericEdge><startNode id="start"/><endNode id="read"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="BLACK_TRIANGLE"/><bentStyle name="AUTO"/></genericEdge>
  <genericEdge><startNode id="read"/><endNode id="ok"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="BLACK_TRIANGLE"/><bentStyle name="AUTO"/></genericEdge>
  <genericEdge><startNode id="ok"/><endNode id="ship"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="BLACK_TRIANGLE"/><bentStyle name="AUTO"/><middleLabel>yes</middleLabel></genericEdge>
  <genericEdge><startNode id="ok"/><endNode id="read"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="BLACK_TRIANGLE"/><bentStyle name="AUTO"/><middleLabel>no</middleLabel></genericEdge>
  <genericEdge><startNode id="ship"/><endNode id="end"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="BLACK_TRIANGLE"/><bentStyle name="AUTO"/></genericEdge>
</edges></flowchartDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `flowchartDiagramGraph` (generated)

- Root element: `<flowchartDiagramGraph>`
- Menu: File > New > Process & Organization > Flowchart  (FR: Fichier > Nouveau > Processus & Organisation > Logigramme (Flowchart))
- Preview diagram type: yes
- Side bar sections: Flowchart / Logigramme

### Shapes of this diagram (`<shapeNode>`, or `<rackNode>` / `<rackEquipmentNode>` for the datacenter)

Each shape node carries its own copy of the drawing in `<definition>`; with `scripts/violet.py` just write `<shapeNode shape="Name">` and the build fills `definition` and `preferredSize` (see SKILL.md). Pins are given relative to the node's location (top left) at its default size; `dx,dy` is the direction a wire leaves the pin.

| Shape name (`shape=`) | XML tag | FR name | Section | Size | Text zones (text, text2...) | Pins |
|---|---|---|---|---|---|---|
| Start / End | `shapeNode` | Début / Fin | Flowchart / Logigramme | 120 x 40 | name | none (links stop on the outline) |
| Process | `shapeNode` | Processus | Flowchart / Logigramme | 120 x 60 | name | none (links stop on the outline) |
| Decision | `shapeNode` | Décision | Flowchart / Logigramme | 120 x 70 | none | none (links stop on the outline) |
| Data | `shapeNode` | Données | Flowchart / Logigramme | 120 x 60 | name | none (links stop on the outline) |
| Subprocess | `shapeNode` | Sous-processus | Flowchart / Logigramme | 120 x 60 | name | none (links stop on the outline) |
| Document | `shapeNode` | Document | Flowchart / Logigramme | 120 x 70 | name | none (links stop on the outline) |
| Database | `shapeNode` | Base de données | Flowchart / Logigramme | 60 x 70 | name | none (links stop on the outline) |
| Preparation | `shapeNode` | Préparation | Flowchart / Logigramme | 120 x 60 | name | none (links stop on the outline) |
| Manual operation | `shapeNode` | Opération manuelle | Flowchart / Logigramme | 120 x 60 | name | none (links stop on the outline) |
| Delay | `shapeNode` | Délai | Flowchart / Logigramme | 100 x 60 | name | none (links stop on the outline) |
| Connector | `shapeNode` | Connecteur | Flowchart / Logigramme | 40 x 40 | name | none (links stop on the outline) |
| Off-page connector | `shapeNode` | Renvoi de page | Flowchart / Logigramme | 50 x 50 | name | none (links stop on the outline) |

### Common elements available here

`noteNode`, `imageNode`, `containerNode`, `freeTextNode`, `markerNode`, `lineNode`, `basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode` (see references/common.md)

### Links

| # | XML tag | Tool (EN / FR) | Drawn as (start head / end head / line / path) | Properties that make this variant |
|---|---|---|---|---|
| 0 | `genericEdge` | Line / Trait | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 1 | `genericEdge` | Arrow / Flèche | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 2 | `genericEdge` | Double arrow / Double flèche | BLACK_TRIANGLE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="BLACK_TRIANGLE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 3 | `genericEdge` | Dotted line / Pointillés | NONE / NONE / DOTTED / AUTO | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 4 | `genericEdge` | Curved arrow / Flèche courbée | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="ROUNDED2" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |

Text properties of the links and their default block style:

- `genericEdge`: `endLabel` = `text-align:center;font-size:12pt;`, `middleLabel` = `text-align:center;font-size:12pt;`, `startLabel` = `text-align:center;font-size:12pt;`

### Connection rules (which link may go from which element to which)

The generic links (`genericEdge`: Line, Arrow, Double arrow, Dotted line, Curved arrow) join any two elements but markers and free lines, including an element to itself. Grouping areas (`containerNode`) and free texts accept no other link. The diagram's own links follow these rules (start element -> end element : links):

- (only the generic links)

### Containment (elements written inside `<children>` of another, location relative to it)

- none: every element goes directly in `<nodes>`

<!-- END GENERATED -->
