# Use case diagram (Diagramme de cas d'utilisation)

## Modeling

- **Actor** (`actorNode`): stick man, name below. Put actors outside the system, on the left (primary) and right (secondary, systems).
- **Use case** (`useCaseNode`): ellipse, verb + object ("Place order"); it grows with the name.
- **System boundary**: a grouping area (`containerNode`, `title` = system name, `preferredSize`) behind the use cases; they stay top-level.
- All links are `useCaseRelationshipEdge`; the **look tells the kind**, so write the 5 properties of the variant (table below):
  - interaction: actor → use case, plain line;
  - «include»: base use case → included one (dotted, open arrow, `middleLabel` `«include»`);
  - «extend»: extending use case → extended (base) one (dotted, open arrow, `middleLabel` `«extend»`);
  - generalization: specific → general (actor → actor or use case → use case, hollow triangle).
  Write the `«include»` / `«extend»` text in `middleLabel` yourself: the line alone doesn't show it.

## Layout

Use cases in a column or grid inside the boundary, 60-80 px apart vertically; included / extending use cases to the right of their base.

## Example (checked in Violet)

```xml
<useCaseDiagramGraph><nodes>
  <actorNode><location x="40" y="100"/><id value="cust"/><name>Customer</name></actorNode>
  <containerNode><location x="160" y="20"/><id value="sys"/><preferredSize width="420" height="320"/><title>Shop</title></containerNode>
  <useCaseNode><location x="200" y="80"/><id value="buy"/><name>Buy item</name></useCaseNode>
  <useCaseNode><location x="420" y="80"/><id value="pay"/><name>Pay</name></useCaseNode>
  <useCaseNode><location x="420" y="220"/><id value="coupon"/><name>Use coupon</name></useCaseNode>
</nodes><edges>
  <useCaseRelationshipEdge><startNode id="cust"/><endNode id="buy"/><lineStyle name="SOLID"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="NONE"/><bentStyle name="STRAIGHT"/></useCaseRelationshipEdge>
  <useCaseRelationshipEdge><startNode id="buy"/><endNode id="pay"/><lineStyle name="DOTTED"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="V"/><bentStyle name="STRAIGHT"/><middleLabel>«include»</middleLabel></useCaseRelationshipEdge>
  <useCaseRelationshipEdge><startNode id="coupon"/><endNode id="pay"/><lineStyle name="DOTTED"/><angleStyle name="RAW"/><startArrowHead name="NONE"/><endArrowHead name="V"/><bentStyle name="STRAIGHT"/><middleLabel>«extend»</middleLabel></useCaseRelationshipEdge>
</edges></useCaseDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `useCaseDiagramGraph` (generated)

- Root element: `<useCaseDiagramGraph>`
- Menu: File > New > Software & IT > UML diagram > Use case diagram  (FR: Fichier > Nouveau > Logiciel & IT > Diagramme UML > Diagramme de cas d'utilisation)
- Preview diagram type: no

### Elements of this diagram

| XML tag | Tool (EN / FR) | Default size (w x h) | Texts: property = default block style | Other properties |
|---|---|---|---|---|
| `actorNode` | Actor / Acteur | 48 x 80 | `name` = `text-align:center;font-size:12pt;` |  |
| `useCaseNode` | Use case / Cas d'utilisation | 110 x 40 | `name` = `text-align:center;font-size:12pt;` |  |

Default XML of each element (replace `ID`, `X`, `Y`; colors, thickness and empty texts are left out: they take their defaults):

`actorNode` (Actor):

```xml
<actorNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <name>
    <text>&lt;html&gt;&lt;div style="margin:0;padding:0;text-align:center;font-size:12pt;"&gt;Actor&lt;/div&gt;&lt;/html&gt;</text>
  </name>
</actorNode>
```

`useCaseNode` (Use case):

```xml
<useCaseNode>
  <location x="X" y="Y" />
  <id value="ID" />
</useCaseNode>
```

### Common elements available here

`noteNode`, `imageNode`, `containerNode`, `freeTextNode`, `markerNode`, `lineNode`, `basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode` (see references/common.md)

### Links

| # | XML tag | Tool (EN / FR) | Drawn as (start head / end head / line / path) | Properties that make this variant |
|---|---|---|---|---|
| 0 | `useCaseRelationshipEdge` | Interaction / Interaction | NONE / NONE / SOLID / STRAIGHT | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="STRAIGHT" />` |
| 1 | `useCaseRelationshipEdge` | «extend» : precises the behaviour of / «extend» : précise le comportement de | NONE / V / DOTTED / STRAIGHT | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="V" /> <bentStyle name="STRAIGHT" /> <middleLabel>         <text>&lt;html&gt;&lt;div style="margin:0;padding:0;text-align:center;font-size:12pt;"&gt;«extend»&lt;/div&gt;&lt;/html&gt;</text>       </middleLabel>` |
| 2 | `useCaseRelationshipEdge` | «include» : includes call to / «include» : inclut l'appel à | NONE / V / DOTTED / STRAIGHT | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="V" /> <bentStyle name="STRAIGHT" /> <middleLabel>         <text>&lt;html&gt;&lt;div style="margin:0;padding:0;text-align:center;font-size:12pt;"&gt;«include»&lt;/div&gt;&lt;/html&gt;</text>       </middleLabel>` |
| 3 | `useCaseRelationshipEdge` | Generalization : is a more specific version of / Généralisation : est une version plus spécifique de | NONE / TRIANGLE / SOLID / STRAIGHT | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="TRIANGLE" /> <bentStyle name="STRAIGHT" />` |
| 4 | `genericEdge` | Line / Trait | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 5 | `genericEdge` | Arrow / Flèche | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 6 | `genericEdge` | Double arrow / Double flèche | BLACK_TRIANGLE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="BLACK_TRIANGLE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 7 | `genericEdge` | Dotted line / Pointillés | NONE / NONE / DOTTED / AUTO | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 8 | `genericEdge` | Curved arrow / Flèche courbée | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="ROUNDED2" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |

Text properties of the links and their default block style:

- `useCaseRelationshipEdge`, `genericEdge`: `endLabel` = `text-align:center;font-size:12pt;`, `middleLabel` = `text-align:center;font-size:12pt;`, `startLabel` = `text-align:center;font-size:12pt;`

### Connection rules (which link may go from which element to which)

The generic links (`genericEdge`: Line, Arrow, Double arrow, Dotted line, Curved arrow) join any two elements but markers and free lines, including an element to itself. Grouping areas (`containerNode`) and free texts accept no other link. The diagram's own links follow these rules (start element -> end element : links):

- Actor `actorNode` -> Actor `actorNode` : Generalization : is a more specific version of `useCaseRelationshipEdge`
- Actor `actorNode` -> itself : Generalization : is a more specific version of `useCaseRelationshipEdge`
- Actor `actorNode` -> Use case `useCaseNode` : Interaction `useCaseRelationshipEdge`
- Use case `useCaseNode` -> Actor `actorNode` : Interaction `useCaseRelationshipEdge`
- Use case `useCaseNode` -> Use case `useCaseNode` : «extend» : precises the behaviour of `useCaseRelationshipEdge`, «include» : includes call to `useCaseRelationshipEdge`, Generalization : is a more specific version of `useCaseRelationshipEdge`
- Use case `useCaseNode` -> itself : «extend» : precises the behaviour of `useCaseRelationshipEdge`, «include» : includes call to `useCaseRelationshipEdge`, Generalization : is a more specific version of `useCaseRelationshipEdge`

### Containment (elements written inside `<children>` of another, location relative to it)

- none: every element goes directly in `<nodes>`

<!-- END GENERATED -->
