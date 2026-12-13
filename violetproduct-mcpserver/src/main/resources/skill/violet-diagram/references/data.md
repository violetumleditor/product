# Database (ERD) (Base de données (ERD))

## Modeling

- **Table** (`entityNode`): `name` (bold header), `columns` = one string, columns separated by `;`, each `id|name|type|flags`:
  - `id`: any short identifier unique in the table (`c1`, `c2`...), kept when columns move;
  - `type`: SQL type (`INTEGER`, `BIGINT`, `VARCHAR(100)`, `TEXT`, `DATE`, `TIMESTAMP`, `BOOLEAN`, `DECIMAL(10,2)`...);
  - `flags`: letters `P` primary key, `F` foreign key, `N` not null, `U` unique (none: empty, keep the last `|`);
  - characters `%`, `;`, `|` inside a name or type are written `%25`, `%3B`, `%7C`.
  Primary keys first. Example: `c1|id|INTEGER|PN;c2|customer_id|INTEGER|FN;c3|created|DATE|`.
- **Relationship** (`relationshipEdge`, crow's foot): from the parent (referenced) table to the child table holding the foreign key. `startCardinality` / `endCardinality`: ONE, ZERO_OR_ONE, ONE_OR_MANY, ZERO_OR_MANY (write both, as in the presets). `lineStyle` DOTTED for a non-identifying relationship.
- **Attach a relationship to columns** (column to column): `startLocation` / `endLocation` relative to each table pick the row: header 30 px, then 20 px per column, so column *i* (from 0) is at `y = 40 + 20*i`; `x="0"` attaches to the left side, a large `x` (`x="1000"`) to the right side. Choose the sides facing each other. Without locations it attaches to the outline.
- **Many to many**: Violet only builds the junction table when the user draws the link; by hand, write the junction table yourself (`order_product` with two `PF` columns) and two one-to-many relationships to it.
- A column referenced by a relationship from a primary key is shown as a foreign key even without `F`; write `F` anyway.

## Layout

Table width follows its longest column (about 140-220 px), height = 30 + 20 per column. Leave 120-160 px between tables horizontally.

## Example (checked in Violet)

```xml
<dataDiagramGraph><nodes>
  <entityNode><location x="40" y="40"/><id value="customer"/><name>customer</name><columns>c1|id|INTEGER|PN;c2|name|VARCHAR(100)|N</columns></entityNode>
  <entityNode><location x="400" y="40"/><id value="order"/><name>order</name><columns>o1|id|INTEGER|PN;o2|customer_id|INTEGER|FN;o3|date|DATE|</columns></entityNode>
</nodes><edges>
  <relationshipEdge><startNode id="customer"/><endNode id="order"/><startLocation x="1000" y="40"/><endLocation x="0" y="60"/>
    <lineStyle name="SOLID"/><angleStyle name="RAW"/><bentStyle name="AUTO"/><startCardinality name="ONE"/><endCardinality name="ZERO_OR_MANY"/></relationshipEdge>
</edges></dataDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `dataDiagramGraph` (generated)

- Root element: `<dataDiagramGraph>`
- Menu: File > New > Software & IT > Database (ERD)  (FR: Fichier > Nouveau > Logiciel & IT > Base de données (ERD))
- Preview diagram type: yes

### Elements of this diagram

| XML tag | Tool (EN / FR) | Default size (w x h) | Texts: property = default block style | Other properties |
|---|---|---|---|---|
| `entityNode` | Table / Table | 140 x 50 | `name` = `text-align:center;font-size:12pt;font-weight:bold;` | `columns` (EntityColumns) |

Default XML of each element (replace `ID`, `X`, `Y`; colors, thickness and empty texts are left out: they take their defaults):

`entityNode` (Table):

```xml
<entityNode>
  <location x="X" y="Y" />
  <id value="ID" />
</entityNode>
```

### Common elements available here

`noteNode`, `imageNode`, `containerNode`, `freeTextNode`, `markerNode`, `lineNode`, `basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode` (see references/common.md)

### Links

| # | XML tag | Tool (EN / FR) | Drawn as (start head / end head / line / path) | Properties that make this variant |
|---|---|---|---|---|
| 0 | `relationshipEdge` | One to many / Un à plusieurs | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <bentStyle name="AUTO" /> <startCardinality name="ONE" /> <endCardinality name="ZERO_OR_MANY" />` |
| 1 | `relationshipEdge` | One to one / Un à un | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <bentStyle name="AUTO" /> <startCardinality name="ONE" /> <endCardinality name="ZERO_OR_ONE" />` |
| 2 | `relationshipEdge` | Many to many / Plusieurs à plusieurs | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <bentStyle name="AUTO" /> <startCardinality name="ZERO_OR_MANY" /> <endCardinality name="ZERO_OR_MANY" />` |
| 3 | `genericEdge` | Line / Trait | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 4 | `genericEdge` | Arrow / Flèche | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 5 | `genericEdge` | Double arrow / Double flèche | BLACK_TRIANGLE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="BLACK_TRIANGLE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 6 | `genericEdge` | Dotted line / Pointillés | NONE / NONE / DOTTED / AUTO | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 7 | `genericEdge` | Curved arrow / Flèche courbée | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="ROUNDED2" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |

Text properties of the links and their default block style:

- `relationshipEdge`, `genericEdge`: `endLabel` = `text-align:center;font-size:12pt;`, `middleLabel` = `text-align:center;font-size:12pt;`, `startLabel` = `text-align:center;font-size:12pt;`

### Connection rules (which link may go from which element to which)

The generic links (`genericEdge`: Line, Arrow, Double arrow, Dotted line, Curved arrow) join any two elements but markers and free lines, including an element to itself. Grouping areas (`containerNode`) and free texts accept no other link. The diagram's own links follow these rules (start element -> end element : links):

- Table `entityNode` -> Table `entityNode` : One to many `relationshipEdge`, One to one `relationshipEdge`, Many to many `relationshipEdge`
- Table `entityNode` -> itself : One to many `relationshipEdge`, One to one `relationshipEdge`, Many to many `relationshipEdge`

### Containment (elements written inside `<children>` of another, location relative to it)

- none: every element goes directly in `<nodes>`

<!-- END GENERATED -->
