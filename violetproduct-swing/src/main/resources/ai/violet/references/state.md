# State diagram (Diagramme d'état)

## Modeling

- **Initial state** (`circularInitialStateNode`, filled dot), **final state** (`circularFinalStateNode`, ringed dot): one initial state; final states as needed.
- **State** (`stateNode`): rounded box, `name`; to show internal activities, add lines: `Running<br>entry / start()<br>do / work()` (left-aligned block style looks better then).
- **Transition** (`stateTransitionEdge`): arrow from source state to target state, a curved line; its text is `label` (not middleLabel): `event [guard] / action`. A transition from a state to itself is drawn as a loop. Two opposite transitions between the same states are drawn as two separate curves.

## Layout

States are small: leave **200 px or more** between them horizontally so the labels have room, 120 px vertically. Flow from left to right, initial state on the left.

## Example (checked in Violet)

```xml
<stateDiagramGraph><nodes>
  <circularInitialStateNode><location x="40" y="60"/><id value="i"/></circularInitialStateNode>
  <stateNode><location x="140" y="40"/><id value="idle"/><name>Idle</name></stateNode>
  <stateNode><location x="380" y="40"/><id value="run"/><name>Running</name></stateNode>
  <circularFinalStateNode><location x="620" y="60"/><id value="f"/></circularFinalStateNode>
</nodes><edges>
  <stateTransitionEdge><startNode id="i"/><endNode id="idle"/></stateTransitionEdge>
  <stateTransitionEdge><startNode id="idle"/><endNode id="run"/><label>start / init()</label></stateTransitionEdge>
  <stateTransitionEdge><startNode id="run"/><endNode id="idle"/><label>pause</label></stateTransitionEdge>
  <stateTransitionEdge><startNode id="run"/><endNode id="run"/><label>tick</label></stateTransitionEdge>
  <stateTransitionEdge><startNode id="run"/><endNode id="f"/><label>stop</label></stateTransitionEdge>
</edges></stateDiagramGraph>
```

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `stateDiagramGraph` (generated)

- Root element: `<stateDiagramGraph>`
- Menu: File > New > Software & IT > UML diagram > State diagram  (FR: Fichier > Nouveau > Logiciel & IT > Diagramme UML > Diagramme d'état)
- Preview diagram type: no

### Elements of this diagram

| XML tag | Tool (EN / FR) | Default size (w x h) | Texts: property = default block style | Other properties |
|---|---|---|---|---|
| `circularInitialStateNode` | Scenario start / Début du scénario | 20 x 20 | none | `final` (boolean) |
| `stateNode` | State / Etat | 80 x 60 | `name` = `text-align:center;font-size:12pt;` |  |
| `circularFinalStateNode` | Scenario end / Fin du scénario | 20 x 20 | none |  |

Default XML of each element (replace `ID`, `X`, `Y`; colors, thickness and empty texts are left out: they take their defaults):

`circularInitialStateNode` (Scenario start):

```xml
<circularInitialStateNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <borderColor red="91" green="91" blue="91" alpha="255" />
</circularInitialStateNode>
```

`stateNode` (State):

```xml
<stateNode>
  <location x="X" y="Y" />
  <id value="ID" />
</stateNode>
```

`circularFinalStateNode` (Scenario end):

```xml
<circularFinalStateNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <backgroundColor red="241" green="243" blue="246" alpha="255" />
  <borderColor red="91" green="91" blue="91" alpha="255" />
</circularFinalStateNode>
```

### Common elements available here

`noteNode`, `imageNode`, `containerNode`, `freeTextNode`, `markerNode`, `lineNode`, `basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode` (see references/common.md)

### Links

| # | XML tag | Tool (EN / FR) | Drawn as (start head / end head / line / path) | Properties that make this variant |
|---|---|---|---|---|
| 0 | `stateTransitionEdge` | Event / Action / Evènement / Action | fixed drawing | (none) |
| 1 | `genericEdge` | Line / Trait | NONE / NONE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 2 | `genericEdge` | Arrow / Flèche | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 3 | `genericEdge` | Double arrow / Double flèche | BLACK_TRIANGLE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="BLACK_TRIANGLE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| 4 | `genericEdge` | Dotted line / Pointillés | NONE / NONE / DOTTED / AUTO | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| 5 | `genericEdge` | Curved arrow / Flèche courbée | NONE / BLACK_TRIANGLE / SOLID / AUTO | `<lineStyle name="SOLID" /> <angleStyle name="ROUNDED2" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |

Text properties of the links and their default block style:

- `stateTransitionEdge`: `label` = `text-align:left;font-size:12pt;`
- `genericEdge`: `endLabel` = `text-align:center;font-size:12pt;`, `middleLabel` = `text-align:center;font-size:12pt;`, `startLabel` = `text-align:center;font-size:12pt;`

### Connection rules (which link may go from which element to which)

The generic links (`genericEdge`: Line, Arrow, Double arrow, Dotted line, Curved arrow) join any two elements but markers and free lines, including an element to itself. Grouping areas (`containerNode`) and free texts accept no other link. The diagram's own links follow these rules (start element -> end element : links):

- Scenario start `circularInitialStateNode` -> State `stateNode` : Event / Action `stateTransitionEdge`
- State `stateNode` -> State `stateNode` : Event / Action `stateTransitionEdge`
- State `stateNode` -> itself : Event / Action `stateTransitionEdge`
- State `stateNode` -> Scenario end `circularFinalStateNode` : Event / Action `stateTransitionEdge`

### Containment (elements written inside `<children>` of another, location relative to it)

- none: every element goes directly in `<nodes>`

<!-- END GENERATED -->
