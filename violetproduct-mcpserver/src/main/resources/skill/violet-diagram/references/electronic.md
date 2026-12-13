# Electronic schematic (Schéma électronique)

## Modeling

Components (resistor, capacitor, inductor, diodes, LED, transistors, op-amp, logic gates, ICs, NE555, sources, ground, power supply...) are shapes with pins; wires join pins. Name every component with its reference (`R1`, `C2`, `Q1`, `U1`) and value. One **Ground** per return to ground is clearer than long wires. `<rotation>90</rotation>` turns a component upright (texts stay readable).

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
<electronicDiagramGraph><nodes>
  <shapeNode shape="Battery"><location x="40" y="100"/><id value="bat"/><text>B1</text><text2>9 V</text2></shapeNode>
  <shapeNode shape="Resistor"><location x="160" y="40"/><id value="r1"/><text>R1</text><text2>470 Ω</text2></shapeNode>
  <shapeNode shape="LED"><location x="300" y="30"/><id value="led"/><text>D1</text></shapeNode>
  <shapeNode shape="Ground"><location x="380" y="140"/><id value="gnd"/></shapeNode>
</nodes><edges>
  <genericEdge><startNode id="bat"/><endNode id="r1"/><startLocation x="0" y="10"/><endLocation x="0" y="10"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="AUTO"/></genericEdge>
  <genericEdge><startNode id="r1"/><endNode id="led"/><startLocation x="60" y="10"/><endLocation x="0" y="20"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="AUTO"/></genericEdge>
  <genericEdge><startNode id="led"/><endNode id="gnd"/><startLocation x="60" y="20"/><endLocation x="10" y="0"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="AUTO"/></genericEdge>
  <genericEdge><startNode id="bat"/><endNode id="gnd"/><startLocation x="40" y="10"/><endLocation x="10" y="0"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="AUTO"/></genericEdge>
</edges></electronicDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `electronicDiagramGraph` (generated)

- Root element: `<electronicDiagramGraph>`
- Menu: File > New > Plans & Engineering > Electronic schematic  (FR: Fichier > Nouveau > Plans & Ingénierie > Schéma électronique)
- Preview diagram type: yes
- Side bar sections: Passive components / Composants passifs; Semiconductors / Semi-conducteurs; Integrated circuits / Circuits intégrés; Sources / Sources

### Shapes of this diagram (`<shapeNode>`, or `<rackNode>` / `<rackEquipmentNode>` for the datacenter)

Each shape node carries its own copy of the drawing in `<definition>`; with `scripts/violet.py` just write `<shapeNode shape="Name">` and the build fills `definition` and `preferredSize` (see SKILL.md). Pins are given relative to the node's location (top left) at its default size; `dx,dy` is the direction a wire leaves the pin.

| Shape name (`shape=`) | XML tag | FR name | Section | Size | Text zones (text, text2...) | Pins |
|---|---|---|---|---|---|---|
| Resistor | `shapeNode` | Résistance | Passive components / Composants passifs | 60 x 20 | name, value | (0,10); (60,10) |
| Resistor (US) | `shapeNode` | Résistance (US) | Passive components / Composants passifs | 60 x 20 | name, value | (0,10); (60,10) |
| Potentiometer | `shapeNode` | Potentiomètre | Passive components / Composants passifs | 60 x 30 | name, value | (30,0); (0,20); (60,20) |
| Capacitor | `shapeNode` | Condensateur | Passive components / Composants passifs | 40 x 20 | name, value | (0,10); (40,10) |
| Polarized capacitor | `shapeNode` | Condensateur polarisé | Passive components / Composants passifs | 40 x 20 | name, value | (0,10); (40,10) |
| Inductor | `shapeNode` | Bobine | Passive components / Composants passifs | 60 x 20 | name, value | (0,13.3333); (60,13.3333) |
| Fuse | `shapeNode` | Fusible | Passive components / Composants passifs | 60 x 20 | name, value | (0,10); (60,10) |
| Switch | `shapeNode` | Interrupteur | Passive components / Composants passifs | 60 x 20 | name | (0,11.4286); (60,11.4286) |
| Push button | `shapeNode` | Bouton poussoir | Passive components / Composants passifs | 60 x 30 | name | (0,20); (60,20) |
| Crystal | `shapeNode` | Quartz | Passive components / Composants passifs | 60 x 20 | name, value | (0,10); (60,10) |
| Diode | `shapeNode` | Diode | Semiconductors / Semi-conducteurs | 60 x 20 | name | (0,10); (60,10) |
| Zener diode | `shapeNode` | Diode Zener | Semiconductors / Semi-conducteurs | 60 x 20 | name | (0,10); (60,10) |
| LED | `shapeNode` | LED | Semiconductors / Semi-conducteurs | 60 x 30 | name | (0,20); (60,20) |
| NPN transistor | `shapeNode` | Transistor NPN | Semiconductors / Semi-conducteurs | 40 x 40 | name | (40,0); (0,20); (40,40) |
| PNP transistor | `shapeNode` | Transistor PNP | Semiconductors / Semi-conducteurs | 40 x 40 | name | (40,0); (0,20); (40,40) |
| Op-amp | `shapeNode` | Ampli-op | Integrated circuits / Circuits intégrés | 60 x 40 | name | (0,10) −; (60,20); (0,30) + |
| AND gate | `shapeNode` | Porte ET | Integrated circuits / Circuits intégrés | 60 x 40 | name | (0,10); (60,20); (0,30) |
| OR gate | `shapeNode` | Porte OU | Integrated circuits / Circuits intégrés | 60 x 40 | name | (0,10); (60,20); (0,30) |
| NOT gate | `shapeNode` | Porte NON | Integrated circuits / Circuits intégrés | 60 x 40 | name | (0,20); (60,20) |
| NAND gate | `shapeNode` | Porte NON-ET | Integrated circuits / Circuits intégrés | 60 x 40 | name | (0,10); (60,20); (0,30) |
| XOR gate | `shapeNode` | Porte OU exclusif | Integrated circuits / Circuits intégrés | 60 x 40 | name | (0,10); (60,20); (0,30) |
| 8-pin IC | `shapeNode` | Circuit 8 broches | Integrated circuits / Circuits intégrés | 60 x 50 | name | (0,10) 1; (60,10) 8; (0,20) 2; (60,20) 7; (0,30) 3; (60,30) 6; (0,40) 4; (60,40) 5 |
| NE555 | `shapeNode` | NE555 | Integrated circuits / Circuits intégrés | 100 x 50 | name | (0,10) 1 GND; (100,10) 8 VCC; (0,20) 2 TRIG; (100,20) 7 DIS; (0,30) 3 OUT; (100,30) 6 THR; (0,40) 4 RESET; (100,40) 5 CV |
| Battery | `shapeNode` | Pile | Sources / Sources | 40 x 20 | name, value | (0,10) +; (40,10) |
| Voltage source | `shapeNode` | Source de tension | Sources / Sources | 40 x 40 | name | (20,0); (20,40) |
| AC source | `shapeNode` | Source alternative | Sources / Sources | 40 x 40 | name | (20,0); (20,40) |
| Ground | `shapeNode` | Masse | Sources / Sources | 20 x 20 | none | (10,0) |
| Power supply | `shapeNode` | Alimentation | Sources / Sources | 20 x 20 | name | (10,20) |
| Lamp | `shapeNode` | Lampe | Sources / Sources | 40 x 20 | name | (0,10); (40,10) |
| Motor | `shapeNode` | Moteur | Sources / Sources | 40 x 20 | name | (0,10); (40,10) |
| Junction | `shapeNode` | Jonction | Sources / Sources | 8 x 8 | none | none (links stop on the outline) |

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
