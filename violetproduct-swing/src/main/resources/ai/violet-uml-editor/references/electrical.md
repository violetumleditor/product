# Electrical schematic (Schéma électrique)

## Modeling

IEC symbols of a building installation: protection (circuit breaker, residual current device, disconnector), relay coil, meter, transformer, earth, distribution board, and the room symbols (sockets, switches, two-way switch, light point, radiator). Two styles:

- **single-line diagram** of the board: meter → main RCD → breakers in a row, each breaker's `text` the circuit (`Q1`), `text2` its rating (`16 A`), wires from pin to pin;
- **installation plan**: room symbols placed on a building plan or in grouping areas per room, linked by plain or dashed lines.

## Wiring

- Components have **pins** (table: positions relative to the shape, some named). A wire is a generic link with the **Line** preset (`lineStyle` SOLID, no heads, `bentStyle` AUTO: orthogonal path leaving each pin along its leg).
- Choose the pin with `<startLocation x=".." y=".."/>` / `<endLocation>`: the pin position from the table (relative to the shape). Without it, Violet takes the free pin facing the other end.
- A wire joins two pins; for a T junction or a node joining three wires, use a **Junction** (8 px dot) and run each wire to it.
- Place components so that their pins are on the 10 px grid and facing each other: wires then stay straight.
- Labels: `text` = reference (`R1`), `text2` = value (`10 kΩ`), drawn beside the component.

## Shapes, in short (all shape diagrams)

- Write `<shapeNode shape="Process">` with the **shape name** of the table below (English or French); the build copies the drawing (`definition`) and the default size into the element. Without the build you must copy them yourself from `scripts/catalog.json` (`diagrams.<root>.shapes.<name>`).
- `<preferredSize width=".." height=".."/>` stretches a shape; `<rotation>` (degrees clockwise) turns it.
- Text zones: `text` is the first zone of the table, `text2`, `text3`, `text4` the next ones (a node added by the tool shows its tool name in `text`: write your own). Zones the shape lacks are ignored. Some zones are drawn outside the shape (below an icon): that is normal.
- Links between shapes are generic links (presets in references/common.md); they stop on the drawing of the shape.
- Every common element (notes, free texts, grouping areas, basic shapes) is available too.

## Example (checked in Violet)

```xml
<electricalDiagramGraph><nodes>
  <shapeNode shape="Meter"><location x="40" y="40"/><id value="meter"/><text>Meter</text></shapeNode>
  <shapeNode shape="Residual current device"><location x="160" y="40"/><id value="rcd"/><text>ID1</text><text2>40 A 30 mA</text2></shapeNode>
  <shapeNode shape="Circuit breaker"><location x="300" y="40"/><id value="q1"/><text>Q1</text><text2>16 A</text2></shapeNode>
  <shapeNode shape="Socket outlet"><location x="440" y="30"/><id value="s1"/><text>Kitchen</text></shapeNode>
</nodes><edges>
  <genericEdge><startNode id="meter"/><endNode id="rcd"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="AUTO"/></genericEdge>
  <genericEdge><startNode id="rcd"/><endNode id="q1"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="AUTO"/></genericEdge>
  <genericEdge><startNode id="q1"/><endNode id="s1"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="AUTO"/></genericEdge>
</edges></electricalDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `electricalDiagramGraph` (generated)

- Root element: `<electricalDiagramGraph>`
- Menu: File > New > Plans & Engineering > Electrical schematic  (FR: Fichier > Nouveau > Plans & Ingénierie > Schéma électrique)
- Preview diagram type: yes
- Side bar sections: Electrical installation / Installation électrique

### Shapes of this diagram (`<shapeNode>`, or `<rackNode>` / `<rackEquipmentNode>` for the datacenter)

Each shape node carries its own copy of the drawing in `<definition>`; with `scripts/violet.py` just write `<shapeNode shape="Name">` and the build fills `definition` and `preferredSize` (see SKILL.md). Pins are given relative to the node's location (top left) at its default size; `dx,dy` is the direction a wire leaves the pin.

| Shape name (`shape=`) | XML tag | FR name | Section | Size | Text zones (text, text2...) | Pins |
|---|---|---|---|---|---|---|
| Circuit breaker | `shapeNode` | Disjoncteur | Electrical installation / Installation électrique | 60 x 20 | name, value | (0,16); (60,16) × |
| Residual current device | `shapeNode` | Interrupteur différentiel | Electrical installation / Installation électrique | 60 x 30 | name, value | (0,17.1429); (60,17.1429) |
| Disconnector | `shapeNode` | Sectionneur | Electrical installation / Installation électrique | 60 x 20 | name, value | (0,13.3333); (60,13.3333) |
| Relay coil | `shapeNode` | Bobine de relais | Electrical installation / Installation électrique | 40 x 40 | name | (20,0); (20,40) |
| Meter | `shapeNode` | Compteur | Electrical installation / Installation électrique | 60 x 30 | name | (0,15); (60,15) |
| Transformer | `shapeNode` | Transformateur | Electrical installation / Installation électrique | 40 x 60 | name | (20,0); (20,60) |
| Earth | `shapeNode` | Terre | Electrical installation / Installation électrique | 20 x 20 | none | (10,0) |
| Distribution board | `shapeNode` | Tableau électrique | Electrical installation / Installation électrique | 60 x 40 | name | none (links stop on the outline) |
| Socket outlet | `shapeNode` | Prise de courant | Electrical installation / Installation électrique | 30 x 30 | name | none (links stop on the outline) |
| Earthed socket outlet | `shapeNode` | Prise avec terre | Electrical installation / Installation électrique | 30 x 30 | name | none (links stop on the outline) |
| Switch | `shapeNode` | Interrupteur | Electrical installation / Installation électrique | 30 x 30 | name | none (links stop on the outline) |
| Two-way switch | `shapeNode` | Va-et-vient | Electrical installation / Installation électrique | 30 x 30 | name | none (links stop on the outline) |
| Light point | `shapeNode` | Point lumineux | Electrical installation / Installation électrique | 30 x 30 | name | none (links stop on the outline) |
| Radiator | `shapeNode` | Radiateur | Electrical installation / Installation électrique | 50 x 30 | name | none (links stop on the outline) |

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
