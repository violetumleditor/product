# Organization chart (Organigramme)

## Modeling

- **Person** / **Manager** cards (avatar + three texts): `text` = name, `text2` = job title, `text3` = department. **Simple card**: `text` name, `text2` job title. **Open position**: `text` = job title of the vacancy.
- **Team** is a background shape (drawn behind, carries what lies on it): its `text` is the team name at its top; place the cards on it and give it a `preferredSize` surrounding them.
- Reporting lines: generic **Line** preset from the manager down to each report, `bentStyle` VHV (vertical, horizontal, vertical) and `<startAnchor>S:0.5</startAnchor><endAnchor>N:0.5</endAnchor>` so that every line leaves the manager from the middle of its bottom side: the classic tree look.

## Layout

Top-down tree: levels 120 px apart (cards are 70 px high), siblings 220 px apart (cards 200 px wide); center a manager above their reports.

## Shapes, in short (all shape diagrams)

- Write `<shapeNode shape="Process">` with the **shape name** of the table below (English or French); the build copies the drawing (`definition`) and the default size into the element. Without the build you must copy them yourself from `scripts/catalog.json` (`diagrams.<root>.shapes.<name>`).
- `<preferredSize width=".." height=".."/>` stretches a shape; `<rotation>` (degrees clockwise) turns it.
- Text zones: `text` is the first zone of the table, `text2`, `text3`, `text4` the next ones (a node added by the tool shows its tool name in `text`: write your own). Zones the shape lacks are ignored. Some zones are drawn outside the shape (below an icon): that is normal.
- Links between shapes are generic links (presets in references/common.md); they stop on the drawing of the shape.
- Every common element (notes, free texts, grouping areas, basic shapes) is available too.

## Example (checked in Violet)

```xml
<orgChartDiagramGraph><nodes>
  <shapeNode shape="Manager"><location x="230" y="20"/><id value="ceo"/><text>Alice Martin</text><text2>CEO</text2><text3>Direction</text3></shapeNode>
  <shapeNode shape="Person"><location x="120" y="160"/><id value="cto"/><text>Bob Lee</text><text2>CTO</text2><text3>Tech</text3></shapeNode>
  <shapeNode shape="Open position"><location x="360" y="165"/><id value="cfo"/><text>CFO</text></shapeNode>
</nodes><edges>
  <genericEdge><startNode id="ceo"/><endNode id="cto"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="VHV"/><startAnchor>S:0.5</startAnchor><endAnchor>N:0.5</endAnchor></genericEdge>
  <genericEdge><startNode id="ceo"/><endNode id="cfo"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="VHV"/><startAnchor>S:0.5</startAnchor><endAnchor>N:0.5</endAnchor></genericEdge>
</edges></orgChartDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `orgChartDiagramGraph` (generated)

- Root element: `<orgChartDiagramGraph>`
- Menu: File > New > Process & Organization > Organization chart  (FR: Fichier > Nouveau > Processus & Organisation > Organigramme)
- Preview diagram type: yes
- Side bar sections: Organization chart / Organigramme

### Shapes of this diagram (`<shapeNode>`, or `<rackNode>` / `<rackEquipmentNode>` for the datacenter)

Each shape node carries its own copy of the drawing in `<definition>`; with `scripts/violet.py` just write `<shapeNode shape="Name">` and the build fills `definition` and `preferredSize` (see SKILL.md). Pins are given relative to the node's location (top left) at its default size; `dx,dy` is the direction a wire leaves the pin.

| Shape name (`shape=`) | XML tag | FR name | Section | Size | Text zones (text, text2...) | Pins |
|---|---|---|---|---|---|---|
| Person | `shapeNode` | Personne | Organization chart / Organigramme | 200 x 70 | name, job title, department | none (links stop on the outline) |
| Manager | `shapeNode` | Responsable | Organization chart / Organigramme | 200 x 70 | name, job title, department | none (links stop on the outline) |
| Simple card | `shapeNode` | Carte simple | Organization chart / Organigramme | 160 x 60 | name, job title | none (links stop on the outline) |
| Open position | `shapeNode` | Poste à pourvoir | Organization chart / Organigramme | 160 x 60 | job title | none (links stop on the outline) |
| Team | `shapeNode` | Équipe | Organization chart / Organigramme | 440 x 200 | name | none (links stop on the outline) |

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
