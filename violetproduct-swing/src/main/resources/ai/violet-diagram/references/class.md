# Class diagram (Diagramme de classe)

## Modeling

- **Class** (`classNode`): `name` (16 pt centered; abstract class: `<i>Name</i>`; stereotype on a first line `«entity»<br>Order`), `attributes` (one per line: `- id : long`, `+ total : Money`, `# x`, `~ y`; static `<u>..</u>`), `methods` (`+ total() : Money`). Empty compartments are still drawn as thin bands.
- **Interface** (`interfaceNode`): name already holds `«interface»`; write `«interface»<br>Payable` to keep it. Only `methods`.
- **Package** (`packageNode`): `name` drawn in its tab, `content` text in the body; classes and interfaces placed **inside `<children>`** (location relative to the package, start at y 40 to clear the tab). Give it a `<preferredSize>` large enough for them. Packages never nest.

## Direction of the links (arrow head drawn at the end element)

| Meaning | Link | startNode → endNode |
|---|---|---|
| B inherits from A | `inheritanceEdge` | B → A |
| C implements interface I | `interfaceInheritanceEdge` | C → I |
| A uses / knows B (navigable) | `associationEdge` | A → B |
| Whole W aggregates part P | `aggregationEdge` | P → W (hollow diamond at W) |
| Whole W is composed of part P | `compositionEdge` | P → W (filled diamond at W) |
| A depends on B | `dependencyEdge` | A → B (dotted, open arrow) |

Multiplicities and roles: `startLabel` / `endLabel` (`1`, `0..*`, `1..*`), name of the association in `middleLabel`. A plain, non-navigable association: `associationEdge` with `<endArrowHead name="NONE"/>`.

## Layout

Class height grows with its lines (about 20 px per line + 30 for the name). Leave 80-120 px between classes, put parents above children (inheritance arrows going up), wholes above or left of their parts.

## Example (checked in Violet)

```xml
<classDiagramGraph><nodes>
  <classNode><location x="40" y="40"/><id value="order"/><name>Order</name>
    <attributes>- id : long
- date : Date</attributes><methods>+ total() : Money</methods></classNode>
  <classNode><location x="340" y="40"/><id value="line"/><name>OrderLine</name></classNode>
  <packageNode><location x="40" y="260"/><id value="pkg"/><preferredSize width="300" height="160"/><name>billing</name>
    <children><classNode><location x="20" y="40"/><id value="invoice"/><name>Invoice</name></classNode></children></packageNode>
</nodes><edges>
  <compositionEdge><startNode id="line"/><endNode id="order"/><startLabel>1..*</startLabel></compositionEdge>
  <dependencyEdge><startNode id="invoice"/><endNode id="order"/></dependencyEdge>
</edges></classDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `classDiagramGraph` (generated)

- Root element: `<classDiagramGraph>`
- Menu: File > New > Software & IT > UML diagram > Class diagram  (FR: Fichier > Nouveau > Logiciel & IT > Diagramme UML > Diagramme de classe)
- Preview diagram type: no

### Elements of this diagram

| XML tag | Tool (EN / FR) | Default size (w x h) | Texts: property = default block style | Other properties |
|---|---|---|---|---|
| `classNode` | Class / Classe | 100 x 60 | `name` = `text-align:center;font-size:16pt;`<br>`attributes` = `text-align:left;font-size:12pt;`<br>`methods` = `text-align:left;font-size:12pt;` |  |
| `interfaceNode` | Interface / Interface | 100 x 60 | `name` = `text-align:center;font-size:16pt;`<br>`methods` = `text-align:left;font-size:12pt;` |  |
| `packageNode` | Package / Package | 100 x 100 | `name` = `text-align:center;font-size:16pt;`<br>`content` = `text-align:center;font-size:12pt;` |  |

Default XML of each element (replace `ID`, `X`, `Y`; colors, thickness and empty texts are left out: they take their defaults):

`classNode` (Class):

```xml
<classNode>
  <location x="X" y="Y" />
  <id value="ID" />
</classNode>
```

`interfaceNode` (Interface):

```xml
<interfaceNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <name>
    <text>&lt;html&gt;&lt;div style="margin:0;padding:0;text-align:center;font-size:16pt;"&gt;«interface»&lt;/div&gt;&lt;/html&gt;</text>
  </name>
</interfaceNode>
```

`packageNode` (Package):

```xml
<packageNode>
  <location x="X" y="Y" />
  <id value="ID" />
</packageNode>
```

### Common elements available here

`noteNode`, `imageNode`, `containerNode`, `freeTextNode`, `markerNode`, `lineNode`, `basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode` (see references/common.md)

### Links

| # | XML tag | Tool (EN / FR) | Drawn as (start head / end head / line / path) | Properties that make this variant |
|---|---|---|---|---|
| 0 | `dependencyEdge` | Depends on / Dépend de | NONE / V / DOTTED / AUTO | (none) |
| 1 | `inheritanceEdge` | Inherits from / Hérite de | NONE / TRIANGLE / SOLID / AUTO | (none) |
| 2 | `interfaceInheritanceEdge` | Implements interface / Implémente l'interface | NONE / TRIANGLE / DOTTED / AUTO | (none) |
| 3 | `associationEdge` | Is associated with / Est associé à | NONE / V / SOLID / AUTO | (none) |
| 4 | `aggregationEdge` | Is an aggregate of / Est un agrégat de | NONE / DIAMOND / SOLID / AUTO | (none) |
| 5 | `compositionEdge` | Is composed of / Est composé de | NONE / BLACK_DIAMOND / SOLID / AUTO | (none) |
| 6 | `genericEdge` | Line / Trait | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 7 | `genericEdge` | Arrow / Flèche | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 8 | `genericEdge` | Double arrow / Double flèche | BLACK_TRIANGLE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="BLACK_TRIANGLE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 9 | `genericEdge` | Dotted line / Pointillés | NONE / NONE / DOTTED / AUTO | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 10 | `genericEdge` | Curved arrow / Flèche courbée | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="ROUNDED2" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |

Text properties of the links and their default block style:

- `dependencyEdge`, `inheritanceEdge`, `interfaceInheritanceEdge`, `associationEdge`, `aggregationEdge`, `compositionEdge`, `genericEdge`: `endLabel` = `text-align:center;font-size:12pt;`, `middleLabel` = `text-align:center;font-size:12pt;`, `startLabel` = `text-align:center;font-size:12pt;`

### Connection rules (which link may go from which element to which)

The generic links (`genericEdge`: Line, Arrow, Double arrow, Dotted line, Curved arrow) join any two elements but markers and free lines, including an element to itself. Grouping areas (`containerNode`) and free texts accept no other link. The diagram's own links follow these rules (start element -> end element : links):

- Class `classNode` -> Class `classNode` : Depends on `dependencyEdge`, Inherits from `inheritanceEdge`, Is associated with `associationEdge`, Is an aggregate of `aggregationEdge`, Is composed of `compositionEdge`
- Class `classNode` -> itself : Depends on `dependencyEdge`, Inherits from `inheritanceEdge`, Is associated with `associationEdge`, Is an aggregate of `aggregationEdge`, Is composed of `compositionEdge`
- Class `classNode` -> Interface `interfaceNode` : Depends on `dependencyEdge`, Implements interface `interfaceInheritanceEdge`, Is associated with `associationEdge`
- Class `classNode` -> Package `packageNode` : Depends on `dependencyEdge`
- Interface `interfaceNode` -> Class `classNode` : Depends on `dependencyEdge`
- Interface `interfaceNode` -> Interface `interfaceNode` : Depends on `dependencyEdge`, Inherits from `inheritanceEdge`
- Interface `interfaceNode` -> itself : Depends on `dependencyEdge`, Inherits from `inheritanceEdge`
- Interface `interfaceNode` -> Package `packageNode` : Depends on `dependencyEdge`
- Package `packageNode` -> Class `classNode` : Depends on `dependencyEdge`
- Package `packageNode` -> Interface `interfaceNode` : Depends on `dependencyEdge`
- Package `packageNode` -> Package `packageNode` : Depends on `dependencyEdge`
- Package `packageNode` -> itself : Depends on `dependencyEdge`

### Containment (elements written inside `<children>` of another, location relative to it)

- `packageNode` (Package) holds: `classNode`, `interfaceNode`

<!-- END GENERATED -->
