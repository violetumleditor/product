# Object diagram (Diagramme d'objets)

## Modeling

- **Object** (`objectNode`): `name` underlined 16 pt, `instance : Class` (`alice : Customer`, `: Order` for an anonymous one).
- **Field** (`fieldNode`): one slot of an object, **only inside the object's `<children>`**, in display order; their `location` is ignored (write `x="0" y="0"`). `name` and `value` (`"Alice"`, `42`); `equalSeparator` holds ` = `, leave it out.
- **Object reference** (`objectReferenceEdge`): from a **field** (startNode = the field's id) to the object it refers to; leave that field's `value` empty (the arrow is the value).
- **Association between objects** (`objectRelationshipEdge`): object → object, straight line, name in `middleLabel`, roles in `startLabel` / `endLabel`.

Ids of fields are needed only when a reference starts from them.

## Example (checked in Violet)

```xml
<objectDiagramGraph><nodes>
  <objectNode><location x="40" y="40"/><id value="alice"/><name>alice : Customer</name>
    <children>
      <fieldNode><location x="0" y="0"/><id value="f1"/><name>name</name><value>"Alice"</value></fieldNode>
      <fieldNode><location x="0" y="0"/><id value="f2"/><name>address</name></fieldNode>
    </children></objectNode>
  <objectNode><location x="340" y="40"/><id value="home"/><name>home : Address</name>
    <children><fieldNode><location x="0" y="0"/><id value="f3"/><name>city</name><value>Paris</value></fieldNode></children></objectNode>
</nodes><edges>
  <objectReferenceEdge><startNode id="f2"/><endNode id="home"/></objectReferenceEdge>
  <objectRelationshipEdge><startNode id="alice"/><endNode id="home"/><middleLabel>lives at</middleLabel></objectRelationshipEdge>
</edges></objectDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `objectDiagramGraph` (generated)

- Root element: `<objectDiagramGraph>`
- Menu: File > New > Software & IT > UML diagram > Object diagram  (FR: Fichier > Nouveau > Logiciel & IT > Diagramme UML > Diagramme d'objet)
- Preview diagram type: no

### Elements of this diagram

| XML tag | Tool (EN / FR) | Default size (w x h) | Texts: property = default block style | Other properties |
|---|---|---|---|---|
| `objectNode` | Object / Objet | 80 x 30 | `name` = `text-align:center;font-size:16pt;text-decoration:underline;` |  |
| `fieldNode` | Field / Champ | 97 x 20 | `name` = `text-align:center;font-size:12pt;`<br>`value` = `text-align:center;font-size:12pt;`<br>`equalSeparator` = `text-align:center;font-size:12pt;` |  |

Default XML of each element (replace `ID`, `X`, `Y`; colors, thickness and empty texts are left out: they take their defaults):

`objectNode` (Object):

```xml
<objectNode>
  <location x="X" y="Y" />
  <id value="ID" />
</objectNode>
```

`fieldNode` (Field):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

### Common elements available here

`noteNode`, `imageNode`, `containerNode`, `freeTextNode`, `markerNode`, `lineNode`, `basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode` (see references/common.md)

### Links

| # | XML tag | Tool (EN / FR) | Drawn as (start head / end head / line / path) | Properties that make this variant |
|---|---|---|---|---|
| 0 | `objectReferenceEdge` | Object reference (from field) / Référence à l'objet (depuis un champ) | fixed drawing | (none) |
| 1 | `objectRelationshipEdge` | Association between objects / Association entre objets | NONE / NONE / SOLID / STRAIGHT | (none) |
| 2 | `genericEdge` | Line / Trait | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 3 | `genericEdge` | Arrow / Flèche | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 4 | `genericEdge` | Double arrow / Double flèche | BLACK_TRIANGLE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="BLACK_TRIANGLE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 5 | `genericEdge` | Dotted line / Pointillés | NONE / NONE / DOTTED / AUTO | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 6 | `genericEdge` | Curved arrow / Flèche courbée | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="ROUNDED2" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |

Text properties of the links and their default block style:

- `objectReferenceEdge`: no text
- `objectRelationshipEdge`, `genericEdge`: `endLabel` = `text-align:center;font-size:12pt;`, `middleLabel` = `text-align:center;font-size:12pt;`, `startLabel` = `text-align:center;font-size:12pt;`

### Connection rules (which link may go from which element to which)

The generic links (`genericEdge`: Line, Arrow, Double arrow, Dotted line, Curved arrow) join any two elements but markers and free lines, including an element to itself. Grouping areas (`containerNode`) and free texts accept no other link. The diagram's own links follow these rules (start element -> end element : links):

- Object `objectNode` -> Object `objectNode` : Association between objects `objectRelationshipEdge`
- Object `objectNode` -> itself : Association between objects `objectRelationshipEdge`
- Object `objectNode` -> Field `fieldNode` : Association between objects `objectRelationshipEdge`
- Field `fieldNode` -> Object `objectNode` : Object reference (from field) `objectReferenceEdge`, Association between objects `objectRelationshipEdge`
- Field `fieldNode` -> Field `fieldNode` : Association between objects `objectRelationshipEdge`
- Field `fieldNode` -> itself : Association between objects `objectRelationshipEdge`

### Containment (elements written inside `<children>` of another, location relative to it)

- `objectNode` (Object) holds: `fieldNode`

<!-- END GENERATED -->
