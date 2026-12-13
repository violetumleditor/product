# Common elements and links

These elements and links exist in **every** diagram type, whatever its root element. They follow no notation: use them to annotate, group, highlight, and to draw what the notation has no element for. The diagram's own elements carry its rules; prefer them whenever they fit (a class is a `classNode`, not a rectangle).

## Elements

- **Note** (`noteNode`): a comment, folded corner. Default colors: the yellow-orange pair. Link it to what it explains with a dotted generic link (preset *Dotted line*). `text` grows the note.
- **Free text** (`freeTextNode`): a text without border nor background (titles, captions, legends). `<rotation>` in degrees clockwise (0-360) turns it around its center. Drawn upon every element. An empty free text is useless: give it a text.
- **Grouping area** (`containerNode`): a frame drawn behind the elements, with a `title` at its top inside. Give it `<preferredSize width=".." height=".."/>` large enough to surround its content; the elements stay **top-level** (not children), lying on it is enough. Title band: about 30 px, leave it free. `lineStyle` (DASHED is common for a boundary), `angleStyle` ROUNDED1-3 for rounded corners. Its background is drawn much lighter than the color chosen. Only generic links reach it.
- **Image** (`imageNode`): without an image it draws a placeholder picture. Images cannot be written by hand reliably: leave it out unless the user will insert the picture in Violet.
- **Marker** (`markerNode`): a translucent highlighter stroke. `<points>x,y x,y ...</points>` relative to its location (pairs separated by spaces). Width = 4 x `borderWidth` (4 by default), color = border color made vivid. Never linked.
- **Free line** (`lineNode`): a line not attached to anything, with the style of a link: `<points>` like the marker (two points or more, relative to its location), `lineStyle`, `angleStyle`, `startArrowHead`, `endArrowHead`, color and thickness. Never linked. Use real links between elements; a line is for what links nothing (a separator, a dimension, an axis).
- **Basic shapes** (`basicRectangleNode`, `basicPolygonNode`, `basicEllipseNode`, `basicArrowNode`): drawn shapes with a centered bold 14 pt `text`, any size (`<preferredSize width=".." height=".."/>`), `<rotation>` in degrees, `lineStyle`, `angleStyle` (not the arrow). Polygon: `<sides>` 3 to 12 (triangle by default, a corner up). Arrow: `<ends>` 1 to 8 (the first one points right; turn it with `rotation`). Handles, `<handles>k=v;k=v</handles>` in px: rectangle `t r b l` (> 0 pushes that side out into a point, < 0 pulls it in), `p q` (shift of the top left / top right corner sideways: parallelogram, trapezoid); arrow `h w` (head length, shaft width). Ellipse with equal width and height = circle.

Everything above is always top-level (never inside `<children>`).

## Links

All common links are `genericEdge`: they link **any two elements**, even of different notations or the same element twice, but carry no meaning of the notation. Write the five properties of a preset (table below) in full: a `genericEdge` without them is drawn dotted and straight. Then change what you like: colors, `borderWidth`, `bentStyle`, `transitionPoints`, labels `startLabel` / `middleLabel` / `endLabel` (texts like any other).

The common elements (note, free text, grouping area, image, basic shapes) accept **only** generic links. Markers and lines accept none.

## Placing link ends and paths

- `bentStyle` AUTO (default of the presets) finds an orthogonal path; HVH / VHV give a clean three-segment path between elements side by side / one above the other; STRAIGHT a direct line.
- FREE with `<transitionPoints><transitionPoint x=".." y=".."/>...</transitionPoints>` (absolute coordinates) passes through the given points.
- `<startAnchor>N:0.25</startAnchor>` / `<endAnchor>`: attach the end at a given point of the element's border: side `N`, `S`, `E`, `W` and a fraction along it (from left to right, top to bottom). Kept only while the other element lies beyond that side; otherwise the automatic place is used.
- Label positions: leave them automatic.

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Common elements and links (generated)

| XML tag | Tool (EN / FR) | Default size | Texts: property = default block style | Other properties |
|---|---|---|---|---|
| `noteNode` | Note / Note | 60 x 40 | `text` = `text-align:left;font-size:12pt;` |  |
| `imageNode` | Image / Image | 64 x 64 | `text` = `text-align:center;font-size:12pt;` |  |
| `containerNode` | Grouping area / Zone de regroupement | 160 x 100 | `title` = `text-align:center;font-size:14pt;font-weight:bold;` | `angleStyle` (AngleStyle: RAW, ROUNDED1, ROUNDED2, ROUNDED3); `lineStyle` (LineStyle: SOLID, DOTTED, DASHED) |
| `freeTextNode` | Free text / Texte libre | 47 x 16 | `text` = `text-align:left;font-size:12pt;` |  |
| `markerNode` | Marker (highlighter) / Marqueur (surligneur) | 8 x 8 | none |  |
| `lineNode` | Free line / Ligne libre | 3.5 x 3.5 | none | `angleStyle` (AngleStyle: RAW, ROUNDED1, ROUNDED2, ROUNDED3); `endArrowHead` (ArrowHead: NONE, TRIANGLE, BLACK_TRIANGLE, V, HALF_V, DIAMOND, BLACK_DIAMOND); `lineStyle` (LineStyle: SOLID, DOTTED, DASHED); `startArrowHead` (ArrowHead: NONE, TRIANGLE, BLACK_TRIANGLE, V, HALF_V, DIAMOND, BLACK_DIAMOND) |
| `basicRectangleNode` | Rectangle (sides to push or pull, slant) / Rectangle (côtés à pousser ou rentrer, inclinaison) | 120 x 60 | `text` = `text-align:center;font-size:14pt;font-weight:bold;` | `angleStyle` (AngleStyle: RAW, ROUNDED1, ROUNDED2, ROUNDED3); `lineStyle` (LineStyle: SOLID, DOTTED, DASHED) |
| `basicPolygonNode` | Polygon (triangle, hexagon...) / Polygone (triangle, hexagone...) | 100 x 80 | `text` = `text-align:center;font-size:14pt;font-weight:bold;` | `angleStyle` (AngleStyle: RAW, ROUNDED1, ROUNDED2, ROUNDED3); `lineStyle` (LineStyle: SOLID, DOTTED, DASHED); `sides` (Integer) |
| `basicEllipseNode` | Circle or ellipse / Cercle ou ellipse | 80 x 80 | `text` = `text-align:center;font-size:14pt;font-weight:bold;` | `lineStyle` (LineStyle: SOLID, DOTTED, DASHED) |
| `basicArrowNode` | Big arrow (one end or more) / Flèche géante (une extrémité ou plus) | 140 x 70 | `text` = `text-align:center;font-size:14pt;font-weight:bold;` | `ends` (Integer); `lineStyle` (LineStyle: SOLID, DOTTED, DASHED) |

Default XML of each common element:

`noteNode` (Note):

```xml
<noteNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <backgroundColor red="254" green="242" blue="229" alpha="255" />
  <borderColor red="230" green="126" blue="34" alpha="255" />
</noteNode>
```

`imageNode` (Image):

```xml
<imageNode>
  <location x="X" y="Y" />
  <id value="ID" />
</imageNode>
```

`containerNode` (Grouping area):

```xml
<containerNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <angleStyle name="RAW" />
</containerNode>
```

`freeTextNode` (Free text):

```xml
<freeTextNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <text>
    <text>&lt;html&gt;&lt;div style="margin:0;padding:0;text-align:left;font-size:12pt;"&gt;Free text&lt;/div&gt;&lt;/html&gt;</text>
  </text>
</freeTextNode>
```

`markerNode` (Marker (highlighter)):

```xml
<markerNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <backgroundColor red="255" green="248" blue="220" alpha="255" />
  <borderColor red="204" green="153" blue="0" alpha="255" />
  <borderWidth>4</borderWidth>
</markerNode>
```

`lineNode` (Free line):

```xml
<lineNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <backgroundColor red="241" green="243" blue="246" alpha="255" />
  <borderColor red="91" green="91" blue="91" alpha="255" />
  <borderWidth>2</borderWidth>
</lineNode>
```

`basicRectangleNode` (Rectangle (sides to push or pull, slant)):

```xml
<basicRectangleNode>
  <location x="X" y="Y" />
  <id value="ID" />
</basicRectangleNode>
```

`basicPolygonNode` (Polygon (triangle, hexagon...)):

```xml
<basicPolygonNode>
  <location x="X" y="Y" />
  <id value="ID" />
</basicPolygonNode>
```

`basicEllipseNode` (Circle or ellipse):

```xml
<basicEllipseNode>
  <location x="X" y="Y" />
  <id value="ID" />
</basicEllipseNode>
```

`basicArrowNode` (Big arrow (one end or more)):

```xml
<basicArrowNode>
  <location x="X" y="Y" />
  <id value="ID" />
</basicArrowNode>
```

The five generic links (one class, `genericEdge`, five presets; every property may be changed):

| Tool (EN / FR) | Properties of the preset |
|---|---|
| Line / Trait | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| Arrow / Flèche | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| Double arrow / Double flèche | `<lineStyle name="SOLID" /> <angleStyle name="RAW" /> <startArrowHead name="BLACK_TRIANGLE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |
| Dotted line / Pointillés | `<lineStyle name="DOTTED" /> <angleStyle name="RAW" /> <startArrowHead name="NONE" /> <endArrowHead name="NONE" /> <bentStyle name="AUTO" />` |
| Curved arrow / Flèche courbée | `<lineStyle name="SOLID" /> <angleStyle name="ROUNDED2" /> <startArrowHead name="NONE" /> <endArrowHead name="BLACK_TRIANGLE" /> <bentStyle name="AUTO" />` |

<!-- END GENERATED -->
