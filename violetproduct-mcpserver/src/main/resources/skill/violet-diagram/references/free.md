# Blank diagram (Diagramme vierge)

A diagram with no notation: basic shapes (below), the common elements and the generic links. Use it for anything that fits no other type (concept maps, timelines, block diagrams, posters). Prefer a specialized type when one fits (flowchart, org chart, BPMN...).

The common basic shapes (`basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode`, see references/common.md) are usually the best choice here: any size, colors, bold centered text, rotation, sides and ends. The library shapes below (`shapeNode`) add a cylinder, a cloud, a speech bubble...

## Shapes, in short (all shape diagrams)

- Write `<shapeNode shape="Process">` with the **shape name** of the table below (English or French); the build copies the drawing (`definition`) and the default size into the element. Without the build you must copy them yourself from `scripts/catalog.json` (`diagrams.<root>.shapes.<name>`).
- `<preferredSize width=".." height=".."/>` stretches a shape; `<rotation>` (degrees clockwise) turns it.
- Text zones: `text` is the first zone of the table, `text2`, `text3`, `text4` the next ones (a node added by the tool shows its tool name in `text`: write your own). Zones the shape lacks are ignored. Some zones are drawn outside the shape (below an icon): that is normal.
- Links between shapes are generic links (presets in references/common.md); they stop on the drawing of the shape.
- Every common element (notes, free texts, grouping areas, basic shapes) is available too.

## Example (checked in Violet)

```xml
<freeDiagramGraph><nodes>
  <basicRectangleNode><location x="40" y="40"/><id value="idea"/><preferredSize width="160" height="70"/><angleStyle name="ROUNDED2"/><text>Idea</text>
    <backgroundColor red="233" green="239" blue="250" alpha="255"/><borderColor red="47" green="85" blue="151" alpha="255"/></basicRectangleNode>
  <shapeNode shape="Cylinder"><location x="320" y="40"/><id value="db"/><text>Data</text></shapeNode>
  <basicPolygonNode><location x="40" y="200"/><id value="hex"/><sides>6</sides><text>Plan</text></basicPolygonNode>
</nodes><edges>
  <genericEdge><startNode id="idea"/><endNode id="db"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="BLACK_TRIANGLE"/><bentStyle name="AUTO"/></genericEdge>
  <genericEdge><startNode id="idea"/><endNode id="hex"/><lineStyle name="SOLID"/><angleStyle name="ROUNDED2"/><startArrowHead name="NONE"/><endArrowHead name="BLACK_TRIANGLE"/><bentStyle name="AUTO"/></genericEdge>
</edges></freeDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `freeDiagramGraph` (generated)

- Root element: `<freeDiagramGraph>`
- Menu: File > New > Blank diagram  (FR: Fichier > Nouveau > Diagramme vierge)
- Preview diagram type: yes
- Side bar sections: Basic shapes / Formes de base

### Shapes of this diagram (`<shapeNode>`, or `<rackNode>` / `<rackEquipmentNode>` for the datacenter)

Each shape node carries its own copy of the drawing in `<definition>`; with `scripts/violet.py` just write `<shapeNode shape="Name">` and the build fills `definition` and `preferredSize` (see SKILL.md). Pins are given relative to the node's location (top left) at its default size; `dx,dy` is the direction a wire leaves the pin.

| Shape name (`shape=`) | XML tag | FR name | Section | Size | Text zones (text, text2...) | Pins |
|---|---|---|---|---|---|---|
| Rectangle | `shapeNode` | Rectangle | Basic shapes / Formes de base | 120 x 60 | name | none (links stop on the outline) |
| Rounded rectangle | `shapeNode` | Rectangle arrondi | Basic shapes / Formes de base | 120 x 60 | name | none (links stop on the outline) |
| Ellipse | `shapeNode` | Ellipse | Basic shapes / Formes de base | 120 x 70 | name | none (links stop on the outline) |
| Circle | `shapeNode` | Cercle | Basic shapes / Formes de base | 60 x 60 | name | none (links stop on the outline) |
| Diamond | `shapeNode` | Losange | Basic shapes / Formes de base | 100 x 70 | none | none (links stop on the outline) |
| Triangle | `shapeNode` | Triangle | Basic shapes / Formes de base | 80 x 70 | none | none (links stop on the outline) |
| Hexagon | `shapeNode` | Hexagone | Basic shapes / Formes de base | 120 x 60 | name | none (links stop on the outline) |
| Parallelogram | `shapeNode` | Parallélogramme | Basic shapes / Formes de base | 120 x 60 | name | none (links stop on the outline) |
| Trapezoid | `shapeNode` | Trapèze | Basic shapes / Formes de base | 120 x 60 | name | none (links stop on the outline) |
| Arrow | `shapeNode` | Flèche | Basic shapes / Formes de base | 120 x 60 | name | none (links stop on the outline) |
| Cylinder | `shapeNode` | Cylindre | Basic shapes / Formes de base | 60 x 80 | name | none (links stop on the outline) |
| Cloud | `shapeNode` | Nuage | Basic shapes / Formes de base | 120 x 70 | name | none (links stop on the outline) |
| Speech bubble | `shapeNode` | Bulle | Basic shapes / Formes de base | 140 x 70 | name | none (links stop on the outline) |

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
