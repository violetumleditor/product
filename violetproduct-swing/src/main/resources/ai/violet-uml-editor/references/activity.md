# Activity diagram (Diagramme d'activité)

## Modeling

- **Start** (`scenarioStartNode`) → activities (`activityNode`, rounded box, `name`: a verb) → **end** (`scenarioEndNode`). Every element goes in `<nodes>`, linked by `activityTransitionEdge` only (guards in `middleLabel`: `[in stock]`).
- **Decision / merge** (`decisionNode`, 50 px diamond, name drawn outside above right: the question): one transition in, several out each with a guard; a merge is the same element with several in, one out.
- **Fork / join** (`synchronizationBarNode`): horizontal by default (124 x 4); vertical: add `<vertical>true</vertical>`. A fork has one transition in and several out; a join several in, one out. The bar stretches itself across the elements it links, so its x and width are computed; put it roughly centered above (fork) or below (join) its branches. No transition from a decision to a bar.
- **Signals** (`signalSendingNode`, `signalReceiptNode`): text property `signal`.
- Swimlanes: draw grouping areas (`containerNode`, title = role) side by side behind the activities.

## Layout

Top to bottom: 90-110 px between levels; branches of a fork or decision 160-200 px apart horizontally. Paths are automatic.

## Example (checked in Violet)

```xml
<activityDiagramGraph><nodes>
  <scenarioStartNode><location x="200" y="20"/><id value="s"/></scenarioStartNode>
  <activityNode><location x="160" y="80"/><id value="receive"/><name>Receive order</name></activityNode>
  <decisionNode><location x="175" y="190"/><id value="d"/><name>In stock?</name></decisionNode>
  <activityNode><location x="160" y="290"/><id value="reserve"/><name>Reserve stock</name></activityNode>
  <synchronizationBarNode><location x="80" y="400"/><id value="fork"/></synchronizationBarNode>
  <activityNode><location x="40" y="450"/><id value="pack"/><name>Pack</name></activityNode>
  <activityNode><location x="240" y="450"/><id value="invoice"/><name>Invoice</name></activityNode>
  <synchronizationBarNode><location x="80" y="560"/><id value="join"/></synchronizationBarNode>
  <signalSendingNode><location x="380" y="195"/><id value="sig"/><signal>Notify supplier</signal></signalSendingNode>
  <scenarioEndNode><location x="200" y="620"/><id value="e"/></scenarioEndNode>
</nodes><edges>
  <activityTransitionEdge><startNode id="s"/><endNode id="receive"/></activityTransitionEdge>
  <activityTransitionEdge><startNode id="receive"/><endNode id="d"/></activityTransitionEdge>
  <activityTransitionEdge><startNode id="d"/><endNode id="reserve"/><middleLabel>[yes]</middleLabel></activityTransitionEdge>
  <activityTransitionEdge><startNode id="reserve"/><endNode id="fork"/></activityTransitionEdge>
  <activityTransitionEdge><startNode id="d"/><endNode id="sig"/><middleLabel>[no]</middleLabel></activityTransitionEdge>
  <activityTransitionEdge><startNode id="fork"/><endNode id="pack"/></activityTransitionEdge>
  <activityTransitionEdge><startNode id="fork"/><endNode id="invoice"/></activityTransitionEdge>
  <activityTransitionEdge><startNode id="pack"/><endNode id="join"/></activityTransitionEdge>
  <activityTransitionEdge><startNode id="invoice"/><endNode id="join"/></activityTransitionEdge>
  <activityTransitionEdge><startNode id="join"/><endNode id="e"/></activityTransitionEdge>
</edges></activityDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `activityDiagramGraph` (generated)

- Root element: `<activityDiagramGraph>`
- Menu: File > New > Software & IT > UML diagram > Activity diagram  (FR: Fichier > Nouveau > Logiciel & IT > Diagramme UML > Diagramme d'activité)
- Preview diagram type: no

### Elements of this diagram

| XML tag | Tool (EN / FR) | Default size (w x h) | Texts: property = default block style | Other properties |
|---|---|---|---|---|
| `scenarioStartNode` | Scenario start / Début du scénario | 19 x 19 | none |  |
| `activityNode` | Activity / Activité | 80 x 60 | `name` = `text-align:center;font-size:12pt;` |  |
| `decisionNode` | Decision / Branchement conditionnel | 50 x 50 | `name` = `text-align:center;font-size:12pt;` |  |
| `synchronizationBarNode` | Horizontal synchronization bar / Barre de synchronisation horizontale | 124 x 4 | none |  |
| `synchronizationBarNode` | Vertical synchronization bar / Barre de synchronisation verticale | 4 x 124 | none |  |
| `signalSendingNode` | Signal sending / Signal envoyé | 80 x 40 | `signal` = `text-align:center;font-size:12pt;` |  |
| `signalReceiptNode` | Signal receipt / Signal reçu | 80 x 40 | `signal` = `text-align:center;font-size:12pt;` |  |
| `scenarioEndNode` | Scenario end / Fin du scénario | 20 x 20 | none |  |

Default XML of each element (replace `ID`, `X`, `Y`; colors, thickness and empty texts are left out: they take their defaults):

`scenarioStartNode` (Scenario start):

```xml
<scenarioStartNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <borderColor red="91" green="91" blue="91" alpha="255" />
</scenarioStartNode>
```

`activityNode` (Activity):

```xml
<activityNode>
  <location x="X" y="Y" />
  <id value="ID" />
</activityNode>
```

`decisionNode` (Decision):

```xml
<decisionNode>
  <location x="X" y="Y" />
  <id value="ID" />
</decisionNode>
```

`synchronizationBarNode` (Horizontal synchronization bar):

```xml
<synchronizationBarNode>
  <location x="X" y="Y" />
  <id value="ID" />
</synchronizationBarNode>
```

`synchronizationBarNode` (Vertical synchronization bar):

```xml
<synchronizationBarNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <vertical>true</vertical>
</synchronizationBarNode>
```

`signalSendingNode` (Signal sending):

```xml
<signalSendingNode>
  <location x="X" y="Y" />
  <id value="ID" />
</signalSendingNode>
```

`signalReceiptNode` (Signal receipt):

```xml
<signalReceiptNode>
  <location x="X" y="Y" />
  <id value="ID" />
</signalReceiptNode>
```

`scenarioEndNode` (Scenario end):

```xml
<scenarioEndNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <backgroundColor red="241" green="243" blue="246" alpha="255" />
  <borderColor red="91" green="91" blue="91" alpha="255" />
</scenarioEndNode>
```

### Common elements available here

`noteNode`, `imageNode`, `containerNode`, `freeTextNode`, `markerNode`, `lineNode`, `basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode` (see references/common.md)

### Links

| # | XML tag | Tool (EN / FR) | Drawn as (start head / end head / line / path) | Properties that make this variant |
|---|---|---|---|---|
| 0 | `activityTransitionEdge` | Transition / Transition | NONE / V / SOLID / AUTO | (none) |
| 1 | `genericEdge` | Line / Trait | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 2 | `genericEdge` | Arrow / Flèche | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 3 | `genericEdge` | Double arrow / Double flèche | BLACK_TRIANGLE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="BLACK_TRIANGLE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 4 | `genericEdge` | Dotted line / Pointillés | NONE / NONE / DOTTED / AUTO | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 5 | `genericEdge` | Curved arrow / Flèche courbée | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="ROUNDED2" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |

Text properties of the links and their default block style:

- `activityTransitionEdge`, `genericEdge`: `endLabel` = `text-align:center;font-size:12pt;`, `middleLabel` = `text-align:center;font-size:12pt;`, `startLabel` = `text-align:center;font-size:12pt;`

### Connection rules (which link may go from which element to which)

The generic links (`genericEdge`: Line, Arrow, Double arrow, Dotted line, Curved arrow) join any two elements but markers and free lines, including an element to itself. Grouping areas (`containerNode`) and free texts accept no other link. The diagram's own links follow these rules (start element -> end element : links):

- Scenario start `scenarioStartNode` -> Activity `activityNode` : Transition `activityTransitionEdge`
- Scenario start `scenarioStartNode` -> Decision `decisionNode` : Transition `activityTransitionEdge`
- Scenario start `scenarioStartNode` -> Horizontal synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Scenario start `scenarioStartNode` -> Vertical synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Scenario start `scenarioStartNode` -> Signal sending `signalSendingNode` : Transition `activityTransitionEdge`
- Scenario start `scenarioStartNode` -> Signal receipt `signalReceiptNode` : Transition `activityTransitionEdge`
- Activity `activityNode` -> Activity `activityNode` : Transition `activityTransitionEdge`
- Activity `activityNode` -> itself : Transition `activityTransitionEdge`
- Activity `activityNode` -> Decision `decisionNode` : Transition `activityTransitionEdge`
- Activity `activityNode` -> Horizontal synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Activity `activityNode` -> Vertical synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Activity `activityNode` -> Signal sending `signalSendingNode` : Transition `activityTransitionEdge`
- Activity `activityNode` -> Signal receipt `signalReceiptNode` : Transition `activityTransitionEdge`
- Activity `activityNode` -> Scenario end `scenarioEndNode` : Transition `activityTransitionEdge`
- Decision `decisionNode` -> Activity `activityNode` : Transition `activityTransitionEdge`
- Decision `decisionNode` -> Decision `decisionNode` : Transition `activityTransitionEdge`
- Decision `decisionNode` -> itself : Transition `activityTransitionEdge`
- Decision `decisionNode` -> Signal sending `signalSendingNode` : Transition `activityTransitionEdge`
- Decision `decisionNode` -> Signal receipt `signalReceiptNode` : Transition `activityTransitionEdge`
- Decision `decisionNode` -> Scenario end `scenarioEndNode` : Transition `activityTransitionEdge`
- Horizontal synchronization bar `synchronizationBarNode` -> Activity `activityNode` : Transition `activityTransitionEdge`
- Horizontal synchronization bar `synchronizationBarNode` -> Decision `decisionNode` : Transition `activityTransitionEdge`
- Horizontal synchronization bar `synchronizationBarNode` -> Horizontal synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Horizontal synchronization bar `synchronizationBarNode` -> itself : Transition `activityTransitionEdge`
- Horizontal synchronization bar `synchronizationBarNode` -> Vertical synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Horizontal synchronization bar `synchronizationBarNode` -> Signal sending `signalSendingNode` : Transition `activityTransitionEdge`
- Horizontal synchronization bar `synchronizationBarNode` -> Signal receipt `signalReceiptNode` : Transition `activityTransitionEdge`
- Horizontal synchronization bar `synchronizationBarNode` -> Scenario end `scenarioEndNode` : Transition `activityTransitionEdge`
- Vertical synchronization bar `synchronizationBarNode` -> Activity `activityNode` : Transition `activityTransitionEdge`
- Vertical synchronization bar `synchronizationBarNode` -> Decision `decisionNode` : Transition `activityTransitionEdge`
- Vertical synchronization bar `synchronizationBarNode` -> Horizontal synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Vertical synchronization bar `synchronizationBarNode` -> Vertical synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Vertical synchronization bar `synchronizationBarNode` -> itself : Transition `activityTransitionEdge`
- Vertical synchronization bar `synchronizationBarNode` -> Signal sending `signalSendingNode` : Transition `activityTransitionEdge`
- Vertical synchronization bar `synchronizationBarNode` -> Signal receipt `signalReceiptNode` : Transition `activityTransitionEdge`
- Vertical synchronization bar `synchronizationBarNode` -> Scenario end `scenarioEndNode` : Transition `activityTransitionEdge`
- Signal sending `signalSendingNode` -> Activity `activityNode` : Transition `activityTransitionEdge`
- Signal sending `signalSendingNode` -> Decision `decisionNode` : Transition `activityTransitionEdge`
- Signal sending `signalSendingNode` -> Horizontal synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Signal sending `signalSendingNode` -> Vertical synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Signal sending `signalSendingNode` -> Signal sending `signalSendingNode` : Transition `activityTransitionEdge`
- Signal sending `signalSendingNode` -> itself : Transition `activityTransitionEdge`
- Signal sending `signalSendingNode` -> Signal receipt `signalReceiptNode` : Transition `activityTransitionEdge`
- Signal sending `signalSendingNode` -> Scenario end `scenarioEndNode` : Transition `activityTransitionEdge`
- Signal receipt `signalReceiptNode` -> Activity `activityNode` : Transition `activityTransitionEdge`
- Signal receipt `signalReceiptNode` -> Decision `decisionNode` : Transition `activityTransitionEdge`
- Signal receipt `signalReceiptNode` -> Horizontal synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Signal receipt `signalReceiptNode` -> Vertical synchronization bar `synchronizationBarNode` : Transition `activityTransitionEdge`
- Signal receipt `signalReceiptNode` -> Signal sending `signalSendingNode` : Transition `activityTransitionEdge`
- Signal receipt `signalReceiptNode` -> Signal receipt `signalReceiptNode` : Transition `activityTransitionEdge`
- Signal receipt `signalReceiptNode` -> itself : Transition `activityTransitionEdge`
- Signal receipt `signalReceiptNode` -> Scenario end `scenarioEndNode` : Transition `activityTransitionEdge`

### Containment (elements written inside `<children>` of another, location relative to it)

- none: every element goes directly in `<nodes>`

<!-- END GENERATED -->
