# Interface mockup (Maquette d'interface)

## Modeling

A wireframe: a **Window**, **Browser** (`text` title, `text2` address), **Phone** or **Dialog box** (`text` title, `text2` message; it already draws its Cancel / OK buttons at the bottom right) as background (drawn behind, carries the controls lying on it); controls placed on it: **Button** (`text` caption), **Text field** / **Drop-down list** (`text` label, `text2` value), **Check box**, **Radio button**, **Toggle switch**, **Slider**, **Progress bar** (`text` label, drawn beside the 16 px control), **Search**, **List** (`text` to `text4`: items), **Card**, **Image** placeholder. Stretch windows and lists with `preferredSize`.

Links are rarely needed: an **Arrow** generic link from a button to the next screen shows navigation; notes explain behaviors.

## Layout

Window at (40, 40), content from 40 px below its top (title bar), 20 px margins, controls 40-50 px apart vertically; labels of check boxes and radio buttons need about 120 px to their right.

## Shapes, in short (all shape diagrams)

- Write `<shapeNode shape="Process">` with the **shape name** of the table below (English or French); the build copies the drawing (`definition`) and the default size into the element. Without the build you must copy them yourself from `scripts/catalog.json` (`diagrams.<root>.shapes.<name>`).
- `<preferredSize width=".." height=".."/>` stretches a shape; `<rotation>` (degrees clockwise) turns it.
- Text zones: `text` is the first zone of the table, `text2`, `text3`, `text4` the next ones (a node added by the tool shows its tool name in `text`: write your own). Zones the shape lacks are ignored. Some zones are drawn outside the shape (below an icon): that is normal.
- Links between shapes are generic links (presets in references/common.md); they stop on the drawing of the shape.
- Every common element (notes, free texts, grouping areas, basic shapes) is available too.

## Example (checked in Violet)

```xml
<mockupDiagramGraph><nodes>
  <shapeNode shape="Dialog box"><location x="40" y="40"/><id value="dlg"/><preferredSize width="320" height="220"/><text>Sign in</text></shapeNode>
  <shapeNode shape="Text field"><location x="70" y="100"/><id value="user"/><text>User</text><text2>alice</text2></shapeNode>
  <shapeNode shape="Check box"><location x="70" y="150"/><id value="keep"/><text>Keep me signed in</text></shapeNode>
</nodes><edges/></mockupDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `mockupDiagramGraph` (generated)

- Root element: `<mockupDiagramGraph>`
- Menu: File > New > Software & IT > Interface mockup (wireframe)  (FR: Fichier > Nouveau > Logiciel & IT > Maquette d'interface (Wireframe))
- Preview diagram type: yes
- Side bar sections: Windows / Fenêtres; Controls / Contrôles

### Shapes of this diagram (`<shapeNode>`, or `<rackNode>` / `<rackEquipmentNode>` for the datacenter)

Each shape node carries its own copy of the drawing in `<definition>`; with `scripts/violet.py` just write `<shapeNode shape="Name">` and the build fills `definition` and `preferredSize` (see SKILL.md). Pins are given relative to the node's location (top left) at its default size; `dx,dy` is the direction a wire leaves the pin.

| Shape name (`shape=`) | XML tag | FR name | Section | Size | Text zones (text, text2...) | Pins |
|---|---|---|---|---|---|---|
| Window | `shapeNode` | Fenêtre | Windows / Fenêtres | 400 x 260 | title | none (links stop on the outline) |
| Browser | `shapeNode` | Navigateur | Windows / Fenêtres | 400 x 260 | title, address | none (links stop on the outline) |
| Phone | `shapeNode` | Téléphone | Windows / Fenêtres | 180 x 340 | none | none (links stop on the outline) |
| Dialog box | `shapeNode` | Boîte de dialogue | Windows / Fenêtres | 280 x 160 | title, message | none (links stop on the outline) |
| Card | `shapeNode` | Carte | Windows / Fenêtres | 200 x 140 | title, text | none (links stop on the outline) |
| Image | `shapeNode` | Image | Windows / Fenêtres | 120 x 80 | name | none (links stop on the outline) |
| Button | `shapeNode` | Bouton | Controls / Contrôles | 100 x 30 | name | none (links stop on the outline) |
| Text field | `shapeNode` | Champ texte | Controls / Contrôles | 160 x 30 | name, value | none (links stop on the outline) |
| Check box | `shapeNode` | Case à cocher | Controls / Contrôles | 16 x 16 | name | none (links stop on the outline) |
| Radio button | `shapeNode` | Bouton radio | Controls / Contrôles | 16 x 16 | name | none (links stop on the outline) |
| Toggle switch | `shapeNode` | Interrupteur | Controls / Contrôles | 36 x 20 | name | none (links stop on the outline) |
| Drop-down list | `shapeNode` | Liste déroulante | Controls / Contrôles | 160 x 30 | name, value | none (links stop on the outline) |
| Slider | `shapeNode` | Curseur | Controls / Contrôles | 160 x 20 | name | none (links stop on the outline) |
| Progress bar | `shapeNode` | Barre de progression | Controls / Contrôles | 160 x 12 | name | none (links stop on the outline) |
| Search | `shapeNode` | Recherche | Controls / Contrôles | 160 x 30 | search | none (links stop on the outline) |
| List | `shapeNode` | Liste | Controls / Contrôles | 160 x 100 | name, item 2, item 3, item 4 | none (links stop on the outline) |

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
