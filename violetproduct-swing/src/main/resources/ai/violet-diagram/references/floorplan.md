# Building plan (Plan de bâtiment)

## Modeling

Scale: **50 px = 1 meter** (a 4 m wall is 200 px long). Elements: **Wall** (10 px thick) and **Partition** (6 px) stretched to their length with `preferredSize` (width = length, keep the height) and turned with `<rotation>90</rotation>` for vertical ones; **Door**, **Double door**, **Sliding door**, **Window**, **Bay window** placed upon the wall (they hide the wall under them; turn them like the wall); **Stairs**; **Room** as background (`text` name, `text2` area such as `12 m²`, `preferredSize` = its inside); **Dimension** (`text` the length, `3.00 m`); furniture and kitchen / bathroom fittings at real size (sizes in the table are already in this scale).

No links are needed. Use a free text for the plan's title and scale.

## Layout

A turned element keeps its center: a vertical wall of length L at x is written with `location` (x - L/2 + 5, y + L/2 - 5) and `preferredSize` L x 10, `rotation` 90. Simpler: draw rooms as **Room** backgrounds and walls on their borders; check with the build's render if available.

## Shapes, in short (all shape diagrams)

- Write `<shapeNode shape="Process">` with the **shape name** of the table below (English or French); the build copies the drawing (`definition`) and the default size into the element. Without the build you must copy them yourself from `scripts/catalog.json` (`diagrams.<root>.shapes.<name>`).
- `<preferredSize width=".." height=".."/>` stretches a shape; `<rotation>` (degrees clockwise) turns it.
- Text zones: `text` is the first zone of the table, `text2`, `text3`, `text4` the next ones (a node added by the tool shows its tool name in `text`: write your own). Zones the shape lacks are ignored. Some zones are drawn outside the shape (below an icon): that is normal.
- Links between shapes are generic links (presets in references/common.md); they stop on the drawing of the shape.
- Every common element (notes, free texts, grouping areas, basic shapes) is available too.

## Example (checked in Violet)

```xml
<floorPlanDiagramGraph><nodes>
  <shapeNode shape="Room"><location x="40" y="40"/><id value="room"/><preferredSize width="300" height="200"/><text>Bedroom</text><text2>12 m²</text2></shapeNode>
  <shapeNode shape="Wall"><location x="35" y="35"/><id value="w1"/><preferredSize width="310" height="10"/></shapeNode>
  <shapeNode shape="Window"><location x="160" y="35"/><id value="win"/></shapeNode>
  <shapeNode shape="Double bed"><location x="70" y="80"/><id value="bed"/></shapeNode>
  <shapeNode shape="Wardrobe"><location x="250" y="200"/><id value="wardrobe"/></shapeNode>
</nodes><edges/></floorPlanDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `floorPlanDiagramGraph` (generated)

- Root element: `<floorPlanDiagramGraph>`
- Menu: File > New > Plans & Engineering > Building plan (2D)  (FR: Fichier > Nouveau > Plans & Ingénierie > Plan de bâtiment (2D))
- Preview diagram type: yes
- Side bar sections: Walls and openings / Murs et ouvertures; Furniture / Mobilier; Kitchen and bathroom / Cuisine et salle d'eau

### Shapes of this diagram (`<shapeNode>`, or `<rackNode>` / `<rackEquipmentNode>` for the datacenter)

Each shape node carries its own copy of the drawing in `<definition>`; with `scripts/violet.py` just write `<shapeNode shape="Name">` and the build fills `definition` and `preferredSize` (see SKILL.md). Pins are given relative to the node's location (top left) at its default size; `dx,dy` is the direction a wire leaves the pin.

| Shape name (`shape=`) | XML tag | FR name | Section | Size | Text zones (text, text2...) | Pins |
|---|---|---|---|---|---|---|
| Wall | `shapeNode` | Mur | Walls and openings / Murs et ouvertures | 200 x 10 | none | none (links stop on the outline) |
| Partition | `shapeNode` | Cloison | Walls and openings / Murs et ouvertures | 200 x 6 | none | none (links stop on the outline) |
| Door | `shapeNode` | Porte | Walls and openings / Murs et ouvertures | 50 x 50 | none | none (links stop on the outline) |
| Double door | `shapeNode` | Porte double | Walls and openings / Murs et ouvertures | 100 x 50 | none | none (links stop on the outline) |
| Sliding door | `shapeNode` | Porte coulissante | Walls and openings / Murs et ouvertures | 100 x 20 | none | none (links stop on the outline) |
| Window | `shapeNode` | Fenêtre | Walls and openings / Murs et ouvertures | 50 x 10 | none | none (links stop on the outline) |
| Bay window | `shapeNode` | Baie vitrée | Walls and openings / Murs et ouvertures | 120 x 10 | none | none (links stop on the outline) |
| Stairs | `shapeNode` | Escalier | Walls and openings / Murs et ouvertures | 50 x 150 | none | none (links stop on the outline) |
| Room | `shapeNode` | Pièce | Walls and openings / Murs et ouvertures | 300 x 200 | name, area | none (links stop on the outline) |
| Dimension | `shapeNode` | Cote | Walls and openings / Murs et ouvertures | 200 x 20 | length | none (links stop on the outline) |
| Single bed | `shapeNode` | Lit simple | Furniture / Mobilier | 50 x 100 | none | none (links stop on the outline) |
| Double bed | `shapeNode` | Lit double | Furniture / Mobilier | 70 x 100 | none | none (links stop on the outline) |
| Sofa | `shapeNode` | Canapé | Furniture / Mobilier | 100 x 45 | none | none (links stop on the outline) |
| Armchair | `shapeNode` | Fauteuil | Furniture / Mobilier | 40 x 40 | none | none (links stop on the outline) |
| Chair | `shapeNode` | Chaise | Furniture / Mobilier | 30 x 30 | none | none (links stop on the outline) |
| Office chair | `shapeNode` | Chaise de bureau | Furniture / Mobilier | 40 x 40 | none | none (links stop on the outline) |
| Table | `shapeNode` | Table | Furniture / Mobilier | 80 x 45 | none | none (links stop on the outline) |
| Round table | `shapeNode` | Table ronde | Furniture / Mobilier | 50 x 50 | none | none (links stop on the outline) |
| Desk | `shapeNode` | Bureau | Furniture / Mobilier | 70 x 35 | none | none (links stop on the outline) |
| Wardrobe | `shapeNode` | Armoire | Furniture / Mobilier | 60 x 30 | none | none (links stop on the outline) |
| Kitchen sink | `shapeNode` | Évier | Kitchen and bathroom / Cuisine et salle d'eau | 60 x 30 | none | none (links stop on the outline) |
| Cooktop | `shapeNode` | Plaque de cuisson | Kitchen and bathroom / Cuisine et salle d'eau | 30 x 30 | none | none (links stop on the outline) |
| Refrigerator | `shapeNode` | Réfrigérateur | Kitchen and bathroom / Cuisine et salle d'eau | 30 x 30 | none | none (links stop on the outline) |
| Washing machine | `shapeNode` | Lave-linge | Kitchen and bathroom / Cuisine et salle d'eau | 30 x 30 | none | none (links stop on the outline) |
| Bathtub | `shapeNode` | Baignoire | Kitchen and bathroom / Cuisine et salle d'eau | 85 x 35 | none | none (links stop on the outline) |
| Shower | `shapeNode` | Douche | Kitchen and bathroom / Cuisine et salle d'eau | 45 x 45 | none | none (links stop on the outline) |
| Toilet | `shapeNode` | WC | Kitchen and bathroom / Cuisine et salle d'eau | 20 x 35 | none | none (links stop on the outline) |
| Washbasin | `shapeNode` | Lavabo | Kitchen and bathroom / Cuisine et salle d'eau | 30 x 25 | none | none (links stop on the outline) |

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
