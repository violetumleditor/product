# Sequence diagram (Diagramme de séquence)

## Modeling

- **Lifelines** go in `<nodes>`, side by side on one row (`y="0"`), 180-220 px apart: `lifelineNode` (box, `name` underlined: `shop : Shop`, `: Order`) or `userLifelineNode` (stick man for a human actor, name not underlined).
- **Activation bars** (`activationBarNode`) are **never top-level**: each lives in the `<children>` of its lifeline (or of another bar for a call to itself), `location` relative to the lifeline: `x="0"`, `y` = its start below the top (first bars at about 80-100, later ones lower). Their height and x are computed from the messages: don't give a size.
- **Call** (`callEdge`, solid line, filled arrow): from the caller's bar to the callee's bar. A bar is called **once**: one bar per call received. Text in `middleLabel` (`check(item)`).
- **Return** (`returnEdge`, dotted, open arrow): from the callee's bar back to its caller's bar, only after the call between them. Optional.
- **Creation**: a `callEdge` from a bar to a **lifeline** itself (not a bar) creates it: that lifeline is drawn lower, where the message arrives; give it a `y` around the bar's start + 60, label `«create»`. A lifeline is created once.
- **Call to itself**: a bar inside the `<children>` of the calling bar (`x="0"`, `y="20"`), and a `callEdge` from the outer bar to it.
- Rules Violet enforces: no loop of calls, no generic link between lifelines or bars, calls always start from a bar.
- Order in time = vertical order: give later bars larger `y`; a callee's bar starts slightly below its caller's (`+20` to `+30`).
- Frames (alt, loop, opt): draw a grouping area (`containerNode`, dashed, `title` `loop [for each item]`, left aligned reads better) behind the messages. Lifeline heads take the top 60 px and are drawn upon the frame, so put the frame's top at y 70 or lower, its title band takes 30 px, and start the first bar inside it 50 px below the frame's top (bar `y` = 120 for a frame at 70; message labels sit about 15 px above their line); its left side 20 px left of the first lifeline's center line.

## Example (checked in Violet)

```xml
<sequenceDiagramGraph><nodes>
  <userLifelineNode><location x="40" y="0"/><id value="u"/><name>Customer</name>
    <children><activationBarNode><location x="0" y="80"/><id value="u1"/></activationBarNode></children></userLifelineNode>
  <lifelineNode><location x="240" y="0"/><id value="s"/><name>shop : Shop</name>
    <children><activationBarNode><location x="0" y="100"/><id value="s1"/></activationBarNode></children></lifelineNode>
  <lifelineNode><location x="440" y="0"/><id value="d"/><name>db : Database</name>
    <children><activationBarNode><location x="0" y="130"/><id value="d1"/></activationBarNode></children></lifelineNode>
  <lifelineNode><location x="640" y="200"/><id value="o"/><name>order : Order</name></lifelineNode>
</nodes><edges>
  <callEdge><startNode id="u1"/><endNode id="s1"/><middleLabel>buy(item)</middleLabel></callEdge>
  <callEdge><startNode id="s1"/><endNode id="d1"/><middleLabel>check(item)</middleLabel></callEdge>
  <returnEdge><startNode id="d1"/><endNode id="s1"/><middleLabel>ok</middleLabel></returnEdge>
  <callEdge><startNode id="s1"/><endNode id="o"/><middleLabel>«create»</middleLabel></callEdge>
  <returnEdge><startNode id="s1"/><endNode id="u1"/><middleLabel>confirmation</middleLabel></returnEdge>
</edges></sequenceDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `sequenceDiagramGraph` (generated)

- Root element: `<sequenceDiagramGraph>`
- Menu: File > New > Software & IT > UML diagram > Sequence diagram  (FR: Fichier > Nouveau > Logiciel & IT > Diagramme UML > Diagramme de séquence)
- Preview diagram type: no

### Elements of this diagram

| XML tag | Tool (EN / FR) | Default size (w x h) | Texts: property = default block style | Other properties |
|---|---|---|---|---|
| `userLifelineNode` | User lifeline / Ligne de vie d'un utilisateur | 80 x 99 | `name` = `text-align:center;font-size:12pt;` |  |
| `lifelineNode` | Object lifeline / Ligne de vie de l'objet | 80 x 100 | `name` = `text-align:center;font-size:12pt;text-decoration:underline;` |  |
| `activationBarNode` | Activation bar / Barre d'activation | 16 x 30 | none |  |

Default XML of each element (replace `ID`, `X`, `Y`; colors, thickness and empty texts are left out: they take their defaults):

`userLifelineNode` (User lifeline):

```xml
<userLifelineNode>
  <location x="X" y="Y" />
  <id value="ID" />
</userLifelineNode>
```

`lifelineNode` (Object lifeline):

```xml
<lifelineNode>
  <location x="X" y="Y" />
  <id value="ID" />
</lifelineNode>
```

`activationBarNode` (Activation bar):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

### Common elements available here

`noteNode`, `imageNode`, `containerNode`, `freeTextNode`, `markerNode`, `lineNode`, `basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode` (see references/common.md)

### Links

| # | XML tag | Tool (EN / FR) | Drawn as (start head / end head / line / path) | Properties that make this variant |
|---|---|---|---|---|
| 0 | `callEdge` | Call / Create message / Message d'appel / de création | NONE / BLACK_TRIANGLE / SOLID / AUTO | (none) |
| 1 | `returnEdge` | Return message / Message de retour | NONE / V / DOTTED / AUTO | (none) |
| 2 | `genericEdge` | Line / Trait | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 3 | `genericEdge` | Arrow / Flèche | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 4 | `genericEdge` | Double arrow / Double flèche | BLACK_TRIANGLE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="BLACK_TRIANGLE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 5 | `genericEdge` | Dotted line / Pointillés | NONE / NONE / DOTTED / AUTO | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 6 | `genericEdge` | Curved arrow / Flèche courbée | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="ROUNDED2" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |

Text properties of the links and their default block style:

- `callEdge`, `returnEdge`, `genericEdge`: `endLabel` = `text-align:center;font-size:12pt;`, `middleLabel` = `text-align:center;font-size:12pt;`, `startLabel` = `text-align:center;font-size:12pt;`

### Connection rules (which link may go from which element to which)

The generic links (`genericEdge`: Line, Arrow, Double arrow, Dotted line, Curved arrow) join any two elements but markers and free lines, including an element to itself. Grouping areas (`containerNode`) and free texts accept no other link. The diagram's own links follow these rules (start element -> end element : links):

- Activation bar `activationBarNode` -> User lifeline `userLifelineNode` : Call / Create message `callEdge`
- Activation bar `activationBarNode` -> Object lifeline `lifelineNode` : Call / Create message `callEdge`
- Activation bar `activationBarNode` -> Activation bar `activationBarNode` : Call / Create message `callEdge`
- Activation bar `activationBarNode` -> itself : Call / Create message `callEdge`

### Containment (elements written inside `<children>` of another, location relative to it)

- `activationBarNode` (Activation bar) holds: `activationBarNode`
- `lifelineNode` (Object lifeline) holds: `activationBarNode`
- `userLifelineNode` (User lifeline) holds: `activationBarNode`

<!-- END GENERATED -->
