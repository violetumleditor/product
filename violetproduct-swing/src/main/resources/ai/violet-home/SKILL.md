---
name: violet-home
description: Draws house plans for Violet Home Editor (*.violet.html files) from scratch, without the application - walls with their insulation, partitions, doors, windows and shutters, rooms with their surfaces, stairs, terraces, balconies, canopies, furniture, several levels, basement, rooms under the roof, roofs of any shape with dormers, roof windows and chimneys, the plot of land with its compass, driveway, fences, soakaways, parking spaces and plants - from which Violet makes the site plan, the sections, the facades, the surfaces and the volume of a French building permit, as a PDF of A4 pages. Use it whenever someone wants to draw, change or complete the plan of a house or a small building, asks for a .violet.html house plan or names Violet Home Editor, and also to read, fix or extend such a file.
---

# Violet house plans

A Violet file is an HTML page (a self-contained viewer) holding the plan as XML in `<script id="content" type="text/xml"><![CDATA[ ... ]]></script>`. Violet reads only that XML, so every tag and value must be exactly what Violet writes: the tags, defaults and sizes given in this skill were extracted from Violet itself.

You write what a person would draw (walls, openings, rooms, stairs, roofs). Violet works out the rest: joined corners, dimension chains, surfaces, holes for the stairs, guard rails, posts, sections, facades, volume, distances to the boundaries. Never write these.

## Workflow

1. **Read `references/floorplan.md`**: how each element is written, a checked example, then roofs, plot and levels. 1 unit = 1 cm.
2. **Set the program first**: outside size, levels, rooms with a target surface, entrance, orientation. Ask only what changes the plan (number of bedrooms, one storey or two, plot constraints); else take usual values and say which ones you took.
3. **Draw on paper**: choose the outside rectangle(s), then the coordinates of every partition. Inside faces lie 32 cm inside the line of an exterior wall. Check each room: width x depth against the target surface, a door to reach it, a window for a living room or bedroom, passages of 90 cm or more. Then place the furniture and check that the whole is coherent (see "A coherent house").
4. **Write the XML** in a file (e.g. `plan.xml`), with an `<id>` on every element.
5. **Build**: `python scripts/violet.py build plan.xml -o "My house.violet.html"`. It checks tags, ids, values, openings, roofs and levels, furniture lying upon something else or in the way of a door, doors and windows cut by the roof, then writes the page. Fix every ERROR and read every WARNING; build again until clean. Where Java 17 or later is installed, Violet itself (its jar, `assets/violetumleditor.jar`, put in this skill by Violet) writes the file with its picture, so the plan shows wherever the file is opened, the preview of this conversation included. Without Java, the file is written with a "no picture yet" placeholder and a WARNING says why.
6. **Look at the picture** if you can, and correct what is odd (a door opening onto a wall, a room not closed, furniture upon other furniture). The page has a tab per drawing (volume the reader can turn, plot, each level, roofs, sections, facades): look at each of them if you can open it, else check the other levels and the roof by their coordinates.
7. **Deliver** the `.violet.html`: it opens in Violet Home Editor with *File > Open*, online with *File > Import from > This device > Diagram file*, or in a browser with **Edit online**. For the permit, *File > Export to > This device > PDF file* gives one A4 page per drawing, to scale. If the build warned that the file has no picture, say so. Remind the user that the drawings help to prepare a permit file but that dimensions, local rules and structure must be checked by them or by a professional.

To change an existing file: `python scripts/violet.py extract "My house.violet.html" > plan.xml`, edit, build again. Keep the existing ids and everything you don't change, even tags this skill doesn't describe.

If you can't run Python, paste the XML in place of `${content}` in `assets/template.violet.html`, replacing `${version}` by `@VIOLET_VERSION@`, `${image}` and `${imageDark}` by an empty string, `${imageWidth}`/`${imageHeight}` by `1`; the texts must then be written in full (see Texts).

## Usual values (cm)

| What | Values |
|---|---|
| Bedroom | 9 m² at least, 10 to 12 usual, 12 to 15 for the main one; wardrobe 60 deep |
| Living room with open kitchen | 35 to 50 m² |
| Bathroom / toilet | 5 to 8 m² / 90 x 130 at least |
| Corridor | 90 to 120 wide |
| Garage | 300 x 550 at least for a car, door 240 x 200; insulated partition (14 cm) between it and the rooms |
| Entrance door | 90 x 215 |
| Interior door | 73 or 83 x 204 |
| Window / French window / bay | 120 x 115 / 140 x 215 / 240 x 215 |
| Straight stairs | 90 x 390 between two levels |
| Ceiling height | 250 |

## A coherent house

The plan must be one that could be built and lived in. Work out what each element covers, with its real size and angle, before writing it; the build warns about part of this only, so check the rest yourself.

- **Furniture never lies upon anything**: neither other furniture (chairs included: 32 cm out of a table, 26 before a desk), nor a wall, a cupboard, the stairs or the void over a living room. An element is `width` along its back and `depth` before it: with its back at the top (`angle` 0) and its middle at (x, y), it covers x - width/2 to x + width/2 and y to y + depth. Where a room is too small, take less furniture or smaller, never let it overlap.
- **People can move around**: 60 cm beside a bed and before a wardrobe, 90 between a kitchen and its island, 80 behind the chairs of a table where one passes, a way from the door to every part of the room. Nothing within the swing of a door, nor within 60 cm of it on either side; no wardrobe nor bookcase before a window.
- **Furniture is in its room**: bathtub, shower and washbasin in a bathroom, kitchen with its island in the kitchen, bed in a bedroom, car in the garage or outside; trees and pool outside, off the terraces, the steps and the way in.
- **The roof never cuts a door or a window.** Under a slope, the room for it at a point is: `start` of the roof + distance from the outside face the slope rises from x pitch / 100, less 12 cm (17 with a pitch of 100), less the floor of its level (0 on the roof's own level; in rooms under the roof, the ceiling height of the level below + 20). The top of the opening (`sill` + `height`) stays below that at **both** its sides. Else lower its `sill`, take a smaller one or a porthole, bring it nearer to the ridge, or light the room by a roof window or a dormer. `SLOPED` and `TRIANGLE` are for windows meant to follow the roof, not to hide one that doesn't fit.
- **A garage is closed off from the rooms by insulation** (required by the French RE2020): every partition between it and a room is `<partition name="INSULATED"/>` (14 cm), every bearing wall between them has an `insulationThickness`.
- **What is carried stands on something**: a beam runs from a wall or a post to another one, a post stands under a beam, never before a door nor in a passage; a wall of the upper storey without a wall below it has a beam under it.
- **Openings are free**: no partition, stairs, floor nor lower roof meets a door or a window (leave the `sill` of a window above a lower roof out: Violet places it above the tiles), and an outside door above the ground opens onto a balcony, a terrace or steps.
- **Levels agree**: bearing walls stand on each other, the stairs arrive in a corridor or a landing (not in a wall, a cupboard or a bathroom) and nothing of the upper level lies on their hole; a chimney stands above its fireplace, and goes through no window, door or bed of the levels between.
- **On the plot**, the house, the parking spaces and the plants lie inside the boundaries; the house stands on a boundary or at least 3 m from it (the usual French rule, the local plan may differ); no plant nor car on the driveway or before the entrance; the compass turned as in reality, the living room rather to the south. On a slope, a few `groundLevelNode` tell the heights of the ground; the house stays at level 0.
- **On the roof**, dormers, roof windows, solar panels and chimneys keep off each other, the ridge, the valleys and the edges, and each roof window or dormer lights a room, not a partition.

## Anatomy of the XML

```xml
<floorPlanDiagramGraph>
  <nodes>...</nodes><edges/>          <!-- one level: the ground floor -->
  <roofs><nodes>...</nodes><edges/></roofs>
  <site><nodes>...</nodes><edges/></site>   <!-- the plot, optional -->
</floorPlanDiagramGraph>
```

With several levels, `<levels>` replaces `<nodes>` and `<edges>` (see "Several levels" in the reference). Every element carries:

| Child | Meaning |
|---|---|
| `<location x=".." y=".."/>` | Required. What it stands for depends on the element (corner, middle of the back...): see the reference. |
| `<id value=".."/>` | Unique in the whole file; readable ids (`north-wall`, `kitchen`) are fine. |
| `<children>` | Only a wall (its openings) and a dormer (its windows) hold others. |
| other properties | Numbers and strings as `<width>120</width>`, enums as `<kind name="WINDOW"/>`, booleans as `<garage>true</garage>`. Leave out what keeps its default. |

Whole numbers for sizes (`<width>120</width>`), decimals for the ends of walls, offsets of openings and angles (`<startX>0.0</startX>`, `<offset>200.0</offset>`, `<angle>90.0</angle>`).

## Texts and notes

With the build, write plain texts: `<name>Kitchen</name>`; a line break becomes a new line. In full, a text is `<name><text>&lt;html&gt;&lt;div style="margin:0;padding:0;text-align:center;font-size:16pt;font-weight:bold;"&gt;Kitchen&lt;/div&gt;&lt;/html&gt;</text></name>`, its style being the default one given in the tables of the reference.

- `freeTextNode`: a text on the plan (`<text>`), `rotation` in degrees clockwise.
- `noteNode`: a comment in a colored box (`<text>`).
- `lineNode`: a line drawn on the plan, `<points>0,0 300,0</points>` from its location, `<lineStyle name="DASHED"/>`, `<startArrowHead name="V"/>`...
- `imageNode`: leave it to the user, who inserts pictures in Violet.

## Checklist

- The outside walls of each part make a closed loop, clockwise on the screen; every level uses the same coordinates.
- Partitions end on a wall, so every room is closed; one `roomNode` label inside each room, with its real use (`garage`, `habitable` false for a cellar).
- Openings fit in their wall (`offset` + `width` within its length) and don't overlap; every room has a door.
- The stairs are written once, on the lower level, with free room above and at both ends.
- The roof covers every part of the house: `outline` clockwise, one side per corner, no dormer nor roof window outside its slope.
- Nothing lies upon furniture, every door can be opened and reached, no door nor window is cut by the roof, on every level (see "A coherent house").
- With a plot: one `plotNode` around the whole house, one `compassNode`.
- Ids are unique; texts are escaped (`&amp;`, `&lt;`) and never contain `]]>`.

## Files of this skill

- `references/floorplan.md`: the elements, with a checked example, roofs, plot, levels, then the catalog of every element, size and value.
- `scripts/violet.py` + `scripts/catalog.json`: build / check / extract.
- `assets/template.violet.html`: the page Violet writes around the XML.
- `assets/violetumleditor.jar` (in the skill Violet hands out): Violet itself, which the build runs to write the file with its picture.
