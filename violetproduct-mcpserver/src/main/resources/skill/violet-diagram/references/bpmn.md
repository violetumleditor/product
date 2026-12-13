# Business process (BPMN) (Processus métier (BPMN))

## Modeling

Only the basic BPMN elements exist; variants are properties.

- **Start** (`processStartEventNode`, thin circle) with `trigger`: NONE, MESSAGE, TIMER, SIGNAL, CONDITIONAL. **End** (`processEndEventNode`, thick circle) with `result`: NONE, MESSAGE, SIGNAL, ERROR, TERMINATE. Their `name` is drawn below them.
- **Task** (`processTaskNode`, rounded box 100 x 80) with `taskType`: NONE, USER, MANUAL, SERVICE, SCRIPT, SEND, RECEIVE, BUSINESS_RULE. Name = verb + object.
- **Gateway** (`processGatewayNode`, diamond, name outside above right: the question) with `gatewayType`: EXCLUSIVE (default, ×), PARALLEL (+), INCLUSIVE (○), EVENT_BASED. Use a parallel gateway to split and another to join.
- **Pool** (`processPoolNode`): a participant, drawn behind its elements; `name` in its left band, `preferredSize` to surround them. **Lanes**: the `lanes` text, one line per lane (`Sales<br>Warehouse`), of equal height; put each element in the band of its lane. The elements stay **top-level** (not children of the pool).
- **Sequence flow** (`processSequenceFlowEdge`): the order of work **inside one pool**; never into a start event. Conditions in `middleLabel` (`yes`, `no`). `<flowType name="TIMER"/>` draws a clock at its start (scheduled).
- **Message flow** (`processMessageFlowEdge`, dashed): **between two pools** only; never into an end event.
- Annotations: notes linked by a dotted generic link.

## Layout

Left to right, 140-180 px between steps, one row per lane (lane height = pool height / number of lanes). Event circles are 36 px: center them on the row of the tasks (task y + 22). Paths are automatic, prefer one bend. Pools one above the other, 60-80 px apart; put the sender and the receiver of a **message flow** one above the other (same center x), so it runs as one straight vertical line instead of a detour across the other flows.

## Example (checked in Violet)

```xml
<processDiagramGraph><nodes>
  <processPoolNode><location x="20" y="20"/><id value="pool"/><preferredSize width="760" height="300"/><name>Shop</name><lanes>Sales
Warehouse</lanes></processPoolNode>
  <processStartEventNode><location x="80" y="70"/><id value="start"/><name>Order received</name><trigger name="MESSAGE"/></processStartEventNode>
  <processTaskNode><location x="170" y="50"/><id value="check"/><name>Check order</name><taskType name="USER"/></processTaskNode>
  <processGatewayNode><location x="330" y="65"/><id value="g"/><name>In stock?</name></processGatewayNode>
  <processTaskNode><location x="430" y="200"/><id value="ship"/><name>Ship</name></processTaskNode>
  <processTaskNode><location x="430" y="50"/><id value="cancel"/><name>Cancel</name><taskType name="SEND"/></processTaskNode>
  <processEndEventNode><location x="640" y="222"/><id value="done"/><name>Done</name></processEndEventNode>
  <processEndEventNode><location x="640" y="72"/><id value="cancelled"/><name>Cancelled</name><result name="TERMINATE"/></processEndEventNode>
</nodes><edges>
  <processSequenceFlowEdge><startNode id="start"/><endNode id="check"/></processSequenceFlowEdge>
  <processSequenceFlowEdge><startNode id="check"/><endNode id="g"/></processSequenceFlowEdge>
  <processSequenceFlowEdge><startNode id="g"/><endNode id="ship"/><middleLabel>yes</middleLabel></processSequenceFlowEdge>
  <processSequenceFlowEdge><startNode id="g"/><endNode id="cancel"/><middleLabel>no</middleLabel></processSequenceFlowEdge>
  <processSequenceFlowEdge><startNode id="ship"/><endNode id="done"/></processSequenceFlowEdge>
  <processSequenceFlowEdge><startNode id="cancel"/><endNode id="cancelled"/></processSequenceFlowEdge>
</edges></processDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `processDiagramGraph` (generated)

- Root element: `<processDiagramGraph>`
- Menu: File > New > Process & Organization > Business process (BPMN)  (FR: Fichier > Nouveau > Processus & Organisation > Processus métier (BPMN))
- Preview diagram type: no
- Side bar sections: Process / Processus; Links / Liens

### Elements of this diagram

| XML tag | Tool (EN / FR) | Default size (w x h) | Texts: property = default block style | Other properties |
|---|---|---|---|---|
| `processStartEventNode` | Start / Début | 36 x 36 | `name` = `text-align:center;font-size:12pt;` | `trigger` (EventTriggerType: NONE, MESSAGE, TIMER, SIGNAL, CONDITIONAL) |
| `processTaskNode` | Task / Tâche | 100 x 80 | `name` = `text-align:center;font-size:12pt;` | `taskType` (TaskType: NONE, USER, MANUAL, SERVICE, SCRIPT, SEND, RECEIVE, BUSINESS_RULE) |
| `processGatewayNode` | Decision / Décision | 50 x 50 | `name` = `text-align:center;font-size:12pt;` | `gatewayType` (GatewayType: EXCLUSIVE, PARALLEL, INCLUSIVE, EVENT_BASED) |
| `processEndEventNode` | End / Fin | 36 x 36 | `name` = `text-align:center;font-size:12pt;` | `result` (EventResultType: NONE, MESSAGE, SIGNAL, ERROR, TERMINATE) |
| `processPoolNode` | Participant / Participant | 600 x 250 | `name` = `text-align:center;font-size:12pt;`<br>`lanes` = `text-align:center;font-size:12pt;`<br>`title` = `text-align:center;font-size:14pt;font-weight:bold;` |  |

Default XML of each element (replace `ID`, `X`, `Y`; colors, thickness and empty texts are left out: they take their defaults):

`processStartEventNode` (Start):

```xml
<processStartEventNode>
  <location x="X" y="Y" />
  <id value="ID" />
</processStartEventNode>
```

`processTaskNode` (Task):

```xml
<processTaskNode>
  <location x="X" y="Y" />
  <id value="ID" />
</processTaskNode>
```

`processGatewayNode` (Decision):

```xml
<processGatewayNode>
  <location x="X" y="Y" />
  <id value="ID" />
</processGatewayNode>
```

`processEndEventNode` (End):

```xml
<processEndEventNode>
  <location x="X" y="Y" />
  <id value="ID" />
</processEndEventNode>
```

`processPoolNode` (Participant):

```xml
<processPoolNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <lineStyle name="SOLID" />
</processPoolNode>
```

### Common elements available here

`noteNode`, `imageNode`, `containerNode`, `freeTextNode`, `markerNode`, `lineNode`, `basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode` (see references/common.md)

### Links

| # | XML tag | Tool (EN / FR) | Drawn as (start head / end head / line / path) | Properties that make this variant |
|---|---|---|---|---|
| 0 | `processSequenceFlowEdge` | Flow / Enchaînement | NONE / BLACK_TRIANGLE / SOLID / AUTO | (none) |
| 1 | `processMessageFlowEdge` | Message / Message | NONE / TRIANGLE / DASHED / AUTO | (none) |
| 2 | `genericEdge` | Line / Trait | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 3 | `genericEdge` | Arrow / Flèche | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 4 | `genericEdge` | Double arrow / Double flèche | BLACK_TRIANGLE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="BLACK_TRIANGLE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 5 | `genericEdge` | Dotted line / Pointillés | NONE / NONE / DOTTED / AUTO | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 6 | `genericEdge` | Curved arrow / Flèche courbée | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="ROUNDED2" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |

Text properties of the links and their default block style:

- `processSequenceFlowEdge`, `processMessageFlowEdge`, `genericEdge`: `endLabel` = `text-align:center;font-size:12pt;`, `middleLabel` = `text-align:center;font-size:12pt;`, `startLabel` = `text-align:center;font-size:12pt;`

### Connection rules (which link may go from which element to which)

The generic links (`genericEdge`: Line, Arrow, Double arrow, Dotted line, Curved arrow) join any two elements but markers and free lines, including an element to itself. Grouping areas (`containerNode`) and free texts accept no other link. The diagram's own links follow these rules (start element -> end element : links):

- Start `processStartEventNode` -> Task `processTaskNode` : Flow `processSequenceFlowEdge`
- Start `processStartEventNode` -> Decision `processGatewayNode` : Flow `processSequenceFlowEdge`
- Start `processStartEventNode` -> End `processEndEventNode` : Flow `processSequenceFlowEdge`
- Task `processTaskNode` -> Start `processStartEventNode` : Message `processMessageFlowEdge`
- Task `processTaskNode` -> Task `processTaskNode` : Flow `processSequenceFlowEdge`
- Task `processTaskNode` -> itself : Flow `processSequenceFlowEdge`
- Task `processTaskNode` -> Decision `processGatewayNode` : Flow `processSequenceFlowEdge`
- Task `processTaskNode` -> End `processEndEventNode` : Flow `processSequenceFlowEdge`
- Decision `processGatewayNode` -> Task `processTaskNode` : Flow `processSequenceFlowEdge`
- Decision `processGatewayNode` -> Decision `processGatewayNode` : Flow `processSequenceFlowEdge`
- Decision `processGatewayNode` -> itself : Flow `processSequenceFlowEdge`
- Decision `processGatewayNode` -> End `processEndEventNode` : Flow `processSequenceFlowEdge`
- End `processEndEventNode` -> Start `processStartEventNode` : Message `processMessageFlowEdge`
- End `processEndEventNode` -> Task `processTaskNode` : Message `processMessageFlowEdge`

### Containment (elements written inside `<children>` of another, location relative to it)

- none: every element goes directly in `<nodes>`

<!-- END GENERATED -->
