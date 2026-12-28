# House plan (Plan de maison)

## Modeling

Scale: **1 px = 1 cm** (a 10 m wall is 1000 px long). Plans are drawn like French building-permit plans: hatched blocks with insulation, automatic dimension chains, rooms with their surface, a section generated from the plan.

- **Walls** (`wallNode`): a straight wall between two points. `kind` = `EXTERIOR` (20 cm blocks + 12 cm insulation, traced by its **outside face**), `INTERIOR` (20 cm blocks; `insulationThickness` in cm to insulate one side, at the right of its way, `reversed` true for the other side), `PARTITION` (7 cm; `<partition name="THICK"/>` 10 cm, `<partition name="INSULATED"/>` 14 cm, between a garage and the rooms). Its two ends are `startX`, `startY`, `endX`, `endY`, **relative to its `location`**: simplest, give every wall the same `location` and write the ends in that frame. Walls whose ends meet are joined with mitered corners. Trace a closed exterior outline **clockwise** on screen (x right, y down: top side left to right, then right side downwards...), so the insulation lies inside; `insulationSide` (`INSIDE`/`OUTSIDE`), `blockThickness`, `insulationThickness`, `height` (cm, 250 by default) only when they differ. `cladding` = what covers an exterior wall outside, shown on the facades and the volume: `RENDER` (light render, default), `DARK_RENDER`, `WOOD`, `BRICK`, `STONE`, `METAL`; written on each wall, one storey or one part of the house in another material is what makes most modern houses. Exterior walls draw their dimension chains outside (pieces between openings, opening width over its height, total); `dimensions` false hides them. A partition ending on (or up to 15 cm short of) another wall goes on into it and melts into it: end it on the line of the wall it meets, no need to compute the inside face. Walls that meet are linked: moving one in Violet brings the others along (a right click on a wall links, unlinks, splits or merges it); `<startUnlinked>true</startUnlinked>` / `endUnlinked` only for an end that must touch a wall without following it.
- **Openings** (`openingNode`): inside the `<children>` of their wall (location `0 0`, placed by the wall); one written directly in `<nodes>` lies on its own, out of any wall. `kind` = `WINDOW`, `FRENCH_WINDOW`, `SLIDING_BAY`, `ENTRY_DOOR`, `INTERIOR_DOOR`, `GARAGE_DOOR`, `DOORWAY` (nothing closes it: a passage between two rooms, a porch), `PORTHOLE` (round: `width` is its diameter, 60); `width` and `height` in cm (interior doors 63, 73, 83 or 93 × 204; windows 60 × 95, 120 × 115...); `offset` = distance in cm from the wall's start to the opening's first side; `leaves` (1 to 4; doors 1 or 2, bays 2 to 4), `arch` = `<arch name="LOW"/>` or `ROUND` for an arched head (`archHeight` in cm for a low one), `TRIANGLE` for a triangular window or `SLOPED` for a head following the roof above (`height` then follows from the roof; any other opening under a slope is cut along it too, 12 cm below: choose its place, size and `sill` so that it never is), `shutters` = `<shutters name="SWINGING"/>` or `ROLLING` (built into the masonry) on the windows, French windows, bays and entry doors of exterior walls (their panels fold by themselves with 3 or 4 leaves), `hand` (`RIGHT`/`LEFT`), `outward`, `grille` (ventilation grille noted in the chain), `sill` (windows, cm above the floor; by default the top of the window is at 215). The windows and doors of an `EXTERIOR` wall lie level with its inside face, the wall showing around them outside: nothing to write; `<joinery name="MIDDLE"/>` or `<joinery name="OUTSIDE"/>` only if told otherwise.
- **Rooms** (`roomNode`): only a label (`name`) dropped inside the walls; its surface is measured by itself from the walls around it (partitions included). `garage` true for a garage: an annex, left out of the floor surface of the permit that Violet works out by itself (inside the facades, partitions included, without what is under 1.80 m nor the stairwells). `habitable` false for a cellar, storage... (annexes in the table). A room whose heights differ from its level: `floorOffset` (cm above the floor of the level, negative below: a garage, a sunken living room), `ceilingHeight` (cm from its own floor; left out, its ceiling stays in line with the level's, so a floor 20 cm higher has 20 cm less) and, on the lowest level, `crawlSpace` (0 = floor on the ground); the sections, doors and windows follow. Every room the walls enclose, labelled or not, gets its inside dimensions by itself: from each side to the side facing it (every width of an L-shaped room), and along each side holding doors or windows the piers and openings (the user drags them in Violet, nothing to write); a room's `dimensions` false hides those of its room. In Violet, a right click on one of them makes it lighter or keeps it off the printings.
- **Levels**: a plan of a single level is written directly in the `<nodes>` of the root: it is the ground floor. With several levels, each one is a sheet of its own, chosen in the panel at the right of the plan, all **at the same coordinates** (the corner of the house is at the same `x`, `y` on every level, so that the floors lie upon each other): see "Several levels" below. Never put two floors side by side on one level.
- **Surface table** (`surfaceTableNode`): lists the rooms by level with the totals, nothing to write in it; one for the building, on the ground floor. The user corrects it in Violet (double click: names, surfaces, lines added, moved or removed), what was typed being kept in `<lines>`: leave this one as it is in an existing file.
- **Section**: nothing to write for it. Violet makes one section by itself from the plans, shown with the volume in the panel at their right, with the dimensions of a building permit: walls cut with their doors and windows, slabs, crawl space, footings, ground, levels with NGF altitudes, and the volumes seen beyond. No section line to place. Altitudes are told from the **natural ground, always ±0,00**: the ground floor lies above it by its `crawlSpace` + its `floorThickness` - 10 cm buried (+0,70 by default, +0,50 with a crawl space of 40, +0,10 without). For another height, write under the root `<section><nodes><sectionNode><ground>-45</ground></sectionNode></nodes></section>`: the ground seen from the floor, so -45 for a floor at +0,45; `<ngf>` beside it is the NGF altitude of the ground, in meters. It cuts across the ridge; to cut along the house or look from the other side, write under the root (beside `<levels>` or `<nodes>`) `<section><lengthwise>true</lengthwise><fromOtherSide>true</fromOtherSide></section>`, each one left out when false. To make it go through a given room (its height, its openings), add `<through>` with the id of its `roomNode`. In the PDF and in the page of the file, both sections are shown, across and along.
- **Facades**: nothing to write either. Violet draws the four of them from the plans and the roofs, with their openings, materials, heights and altitudes. The openings that face the reader are on the facades, not on the section: the section shows only the doors and windows of the walls it cuts.
- **Roofs** (`roofNode`, `roofElementNode`): on a sheet of their own, `<roofs>` under the root, at the same coordinates as the levels: see "Roofs" below. From them Violet cuts the walls and ceilings of the section, measures the surfaces under 1.80 m of an attic, and shows the house in volume in the same panel: nothing to write for these.
- **Plot of land** (`plotNode`, `compassNode`, `drivewayNode`, `parkingNode`): on a sheet of its own, `<site>` under the root, at the same coordinates as the levels: see "The plot" below.
- **Dimension** (`dimensionNode`): extra dimension between two points (ends like a wall), `offset` from the measured line. `style`: `NORMAL` (default), `LIGHT` (grey), `SCREEN_ONLY` (blue on screen, absent from the PDF, images and printings); the same values for `dimensionStyle` of an exterior wall, for its outside chains.
- **Stairs** (`stairsNode`): `location` is the middle of the edge where one **arrives** at the top; from there the steps go down **away** from it, down the plan (y growing) with `angle` 0, to the left with 90, up the plan with 180, to the right with 270 (degrees clockwise). Everything else is worked out: inside the walls it goes up to the level above, opens the hole in its floor and shows on that level's plan, on the section and in the surfaces (write it once, on the lower level); outside, it goes from the natural ground up to the floor (or to the terrace it touches), with a landing before the door. Only to change something: `kind` = `STRAIGHT` (default), `QUARTER_TURN`, `TWO_QUARTER_TURNS` (U-shaped, a short flight between both turns), `HALF_TURN`, `SPIRAL`; `turn` = `RIGHT` (default) / `LEFT`, going up; `width` (cm: 90 inside, 120 outside, 70 for a spiral), `stepCount`, `treadDepth`, `landing` true for a flat landing instead of wedge steps, `doorLanding`, `rise` (cm), `guardRail`, `dimensions` false to hide its dimensions (by default its sides and its distances to the walls are drawn, but those against a wall). A straight one between two levels is about 90 x 390 cm, its last step level with the floor above: leave that room.
- **Fixed cupboards** (`closetNode`): `location` is the middle of its back, on the inside face of a wall (32 cm inside the line of an exterior wall), `angle` 0 when its back is at the top, 90 with its back on the right, 180 at the bottom, 270 on the left; `width` along the wall and `depth` (cm, 120 x 60). What it covers doesn't count in the habitable surface of its room, but in the one of its whole floor. A cupboard closed by partitions is a room with `habitable` false.
- **Voids** (`voidNode`): a part of a floor left open, for a living room two levels high. `location` is the middle of its top side with `angle` 0, `width` across and `depth` down the plan (cm, 400 x 300). Written on an upper level, it opens the floor of that level; with no level above the ground floor, it opens the ceiling up to the roof. Under the roof, `openCeiling` true opens the ceiling above it too. Its guard rail and the surfaces follow by themselves.
- **Posts and beams**: `postNode` (20 x 20, `width`, `depth`; `location` = the middle of its top side), from the floor up to the beam, floor or roof above it; `beamNode` (`startX`, `startY`, `endX`, `endY` along its axis, `width` 20, `height` 20 = how far it comes down), dashed on the plan, right under the floor or the roof it carries, inside or outside (the open side of a porch). A roof over an open part gets its posts by itself where there is neither.
- **Stairs around a partition**: a partition between the two flights of `HALF_TURN` stairs goes on up as the guard rail of the floor above: nothing to write there.
- **Terraces and balconies** (`platformNode`): a terrace on the ground floor, a balcony on a higher level. `location` is the middle of its side **against the facade** (a point of the outside face), `angle` as for the stairs: 0 before the bottom facade, 90 left, 180 top, 270 right. `width` along the facade and `depth` (400 x 300 for a terrace, 300 x 120 for a balcony), `offset` (cm from the floor of the level), `posts` true to hold a balcony, `name` to write something else than "Terrace" (a porch, a covered terrace...). The guard rail comes by itself from a fall of 1 m, open where steps arrive; `guardRail` only to force it.
- **Canopies and pergolas** (`canopyNode`): a light flat roof over an entrance, a terrace or a car, or open beams with `<kind name="PERGOLA"/>`. Placed like a terrace: `location` is the middle of its side **against the facade**, `angle` 0 before the bottom facade, 90 left, 180 top, 270 right; `width` along the facade, `depth` (350 x 300), `height` under it (230). The facade carries it up to 150 cm deep, posts beyond (`posts` only to force it).
- **Furniture** (`furnitureNode`), at real size, it arranges itself after its size (chairs around the table, sink, cooktop and refrigerator along the kitchen, pillows, basins). `kind`: `TABLE`, `SOFA`, `BED`, `STORAGE`, `DESK`, `TELEVISION`, `FIREPLACE`, `KITCHEN`, `ISLAND`, `WASHING_MACHINE`, `BATHTUB`, `SHOWER`, `TOILET`, `WASHBASIN`, `CAR`, `TREE` (any plant), `POOL`. `style`: `RECTANGLE` / `ROUND` (table), `STRAIGHT` / `CORNER_LEFT` / `CORNER_RIGHT` (sofa, kitchen, the kitchen also `U_SHAPED`), `WARDROBE` / `CHEST` / `BOOKCASE` (storage), `STOVE` / `HEARTH` (fireplace), `DECIDUOUS` / `CONIFER` / `SHRUB` / `HEDGE` (tree; a hedge is `width` long and `depth` thick, 600 x 80 by default); the first one is the default. `location` is the **middle of its back**, on the face of the wall it stands against, `angle` as for the cupboards: 0 back at the top, 90 on the right, 180 at the bottom, 270 on the left (a table, a car, an island...: the middle of its top side with `angle` 0). `width` and `depth` in cm, `seats` only for another number of chairs. In the default sizes of the table below, the chairs are included for tables, desks and islands. Two elements never lie upon each other, nor upon a wall, a cupboard, stairs or the way of a door: see "A coherent house" in `SKILL.md`.

Nothing is linked on a plan. Use a free text for a title.

## Example (checked in Violet)

A 10 × 8 m ground floor with two rooms, steps up to the entrance door and a terrace before the French window; Violet makes its section:

```xml
<floorPlanDiagramGraph><nodes>
  <wallNode><location x="100" y="100"/><id value="w1"/><kind name="EXTERIOR"/><startX>0.0</startX><startY>0.0</startY><endX>1000.0</endX><endY>0.0</endY>
    <children><openingNode><location x="0" y="0"/><id value="o1"/><kind name="WINDOW"/><width>120</width><height>115</height><leaves>2</leaves><offset>200.0</offset></openingNode>
      <openingNode><location x="0" y="0"/><id value="o2"/><kind name="FRENCH_WINDOW"/><width>140</width><height>215</height><leaves>2</leaves><offset>650.0</offset></openingNode></children></wallNode>
  <wallNode><location x="100" y="100"/><id value="w2"/><kind name="EXTERIOR"/><startX>1000.0</startX><startY>0.0</startY><endX>1000.0</endX><endY>800.0</endY></wallNode>
  <wallNode><location x="100" y="100"/><id value="w3"/><kind name="EXTERIOR"/><startX>1000.0</startX><startY>800.0</startY><endX>0.0</endX><endY>800.0</endY>
    <children><openingNode><location x="0" y="0"/><id value="o3"/><kind name="ENTRY_DOOR"/><width>90</width><height>215</height><offset>450.0</offset></openingNode></children></wallNode>
  <wallNode><location x="100" y="100"/><id value="w4"/><kind name="EXTERIOR"/><startX>0.0</startX><startY>800.0</startY><endX>0.0</endX><endY>0.0</endY></wallNode>
  <wallNode><location x="100" y="100"/><id value="p1"/><kind name="PARTITION"/><startX>600.0</startX><startY>32.0</startY><endX>600.0</endX><endY>768.0</endY>
    <children><openingNode><location x="0" y="0"/><id value="o4"/><kind name="INTERIOR_DOOR"/><width>73</width><height>204</height><offset>300.0</offset></openingNode></children></wallNode>
  <stairsNode><location x="605" y="900"/><id value="steps"/></stairsNode>
  <platformNode><location x="820" y="100"/><id value="terrace"/><angle>180.0</angle><width>300</width></platformNode>
  <roomNode><location x="350" y="450"/><id value="r1"/><name>Living room</name></roomNode>
  <roomNode><location x="850" y="450"/><id value="r2"/><name>Bedroom</name></roomNode>
  <surfaceTableNode><location x="1500" y="100"/><id value="table"/></surfaceTableNode>
</nodes><edges/></floorPlanDiagramGraph>
```

The partition runs between the inside faces of the exterior walls (32 cm = 20 cm blocks + 12 cm insulation).

## Roofs

`<roofs>` goes under the root, beside `<nodes>` or `<levels>`. A roof of two slopes (ridge along the long sides) with a gabled dormer, a roof window and a chimney, for the house above:

```xml
<roofs><nodes>
  <roofNode><location x="100" y="100"/><id value="roof"/><outline>0,0 1000,0 1000,800 0,800</outline><sides>s:100:50 g:100:20 s:100:50 g:100:20</sides></roofNode>
  <roofElementNode><location x="350" y="200"/><id value="dormer"/><kind name="DORMER"/><width>140</width><height>130</height></roofElementNode>
  <roofElementNode><location x="800" y="250"/><id value="window"/><kind name="SKYLIGHT"/><width>78</width><height>98</height></roofElementNode>
  <roofElementNode><location x="700" y="560"/><id value="chimney"/><kind name="CHIMNEY"/></roofElementNode>
</nodes><edges/></roofs>
```

- `outline`: the corners of the walls it covers (outside faces, without the overhangs), `x,y` from its `location`, **clockwise on the screen**, each pointing outside. An L-shaped house takes two roofs that overlap: Violet cuts them along each other, valleys included.
- A bay coming out of the facade, or a gable on a flat facade (the wall rises in a triangle), is a second roof of two slopes going into the main one: `outline` from the front wall to the ridge of the house (the middle of its depth), `g` at the front and at the back, `s` on both sides, the pitch of the main roof or less, so that it stays below its ridge. In the middle of the south facade of the house above: `<location x="435" y="500"/>`, `<outline>0,0 330,0 330,400 0,400</outline>`, `<sides>g:100:0 s:100:30 g:100:0 s:100:30</sides>`. With three slopes, as a hipped dormer, `s` at the front too, all of the same pitch, and on a flat facade `<start>` 100 cm above the one of the main roof (written on it too), so that the wall goes up straight and the third slope shows.
- `sides`: one per corner, from it to the next: `s:pitch:overhang` = a slope rising from this side, `g:pitch:overhang` = a gable (the wall rises to the roof). Pitch in percent: 100 (45°) is the default in Violet and the usual one in the northern half of France, 60 to 80 is common too, 30 to 35 only in the south, 3 or less looks flat, overhang in cm (0 for none). A fourth value, `s:30:50:120`, starts this slope alone 120 cm above the floor.
- The form follows from the sides: two opposite slopes = two-sloped, all slopes = hipped, one = lean-to, **none = flat** (`parapet` in cm, 40). A mansard: every side steep (`s:250:30`), then `breakHeight` (cm above the start, 210) and `upperPitch` (percent).
- In the file, the form, pitches and overhangs are only in `sides`: never write the `kind`, `pitch`, `overhang`, `levelChoice` or `startChoice` of the table below in a `roofNode` (they are fields of Violet's dialog).
- `start`: height in cm where the slopes start, above the floor of the roof's level (default: the top of its walls). For rooms in the roof, add a level with `attic` true (see "Rooms under the roof"): with a level below 250 cm high and a 20 cm floor, `<start>370</start>` gives slopes from a 1 m knee wall. A roof over the whole ground floor with a partial storey above: write its outline over the whole house, Violet opens it inside the walls of the storey, which gets its own roof. `level` only when it isn't the highest level whose walls lie under the whole of it (0 = ground floor, 1 = first floor, -1 = basement).
- `turn`: turns the slopes and the ridge above the same walls, which cut them, in degrees clockwise (`<turn>30.0</turn>`; default 0). Keep it between -45 and 45 on a rectangle: for a ridge across, give the slopes to the other two `sides` instead. The outline never turns.
- `openCeiling` true leaves the ceiling open up to the slopes; `thickness` (cm, 25). `covering`: `CANAL` (half round tiles, low slopes), `INTERLOCKING` (large tiles), `FLAT_TILES`, `SLATE`, `METAL`, `TERRACE` (flat); left out, Violet takes the usual one for the pitch.
- **Porches and houses with a storey coming out**: draw the roof (or the storey) over the open part. Where a corner of a roof has no wall under it, Violet stands a post by itself (`<posts>false</posts>` for none).
- **Flat and sloping roofs together**: several `roofNode`s, each over its part of the house. A flat roof on which a French window, a bay or a door of a higher storey opens becomes a terrace: its guard rail comes by itself (`guardRail` true / false only to force it).
- `roofElementNode`, lying on the slope under its `location`: the center of a `SKYLIGHT`, a `CHIMNEY` or `SOLAR_PANELS` (panels of 113 x 172 cm: `width` and `height` are multiples of these, 452 x 344 by default), the middle of the front foot of a `DORMER` (it turns by itself after the slope). `width`, `height` in cm (a chimney's depth; a dormer's front above the slope). `form` of a dormer: `GABLED` (default, 2 slopes), `HIPPED` (3), `SHED` (1), `SHED_WITH_SIDES` (1 slope with returns on both sides, for the wide ones), `INVERTED`, `FLAT`, `ARCHED` (rounded), with its `pitch`. With its foot on the line of the facade (outside face), a dormer stands on the wall and interrupts the eaves. A dormer gets its windows by itself, one per 1.5 m or so: write none; for others, `<children>` with `openingNode`s (their `offset` along the front from its left as seen from outside; without `width`, `height` nor `offset`, spread and sized by the dormer), or `<blank>true</blank>` for none. A wide raise of the roof is a dormer too: `width` 400 or more. `above`: how much higher than the ridge a chimney goes (40). The roofs sheet writes its size and its distances to the ends of the walls by itself, as for a gable of the facade; `<dimensions>false</dimensions>` hides them.

## The plot

The site plan of a permit (PCMI 2): boundaries, distances from the house to them, way to the garage, parking spaces, plants, north. `<site>` goes under the root, beside `<nodes>` or `<levels>`; write it whenever the plot is known or a garden, a parking space or the exposure is spoken of. For the house above, on a plot of 18 x 26 m, the street at the bottom, the north at the top right:

```xml
<site><nodes>
  <plotNode><location x="-300" y="-900"/><id value="plot"/><outline>0,0 1800,0 1800,2600 0,2600</outline></plotNode>
  <compassNode><location x="1720" y="-780"/><id value="north"/><angle>45.0</angle></compassNode>
  <parkingNode><location x="1100" y="1150"/><id value="parking"/><spaces>2</spaces></parkingNode>
  <fenceNode><location x="600" y="-900"/><id value="fence"/><angle>0.0</angle><width>1800</width></fenceNode>
  <groundLevelNode><location x="-300" y="-900"/><id value="back"/><height>80</height></groundLevelNode>
  <groundLevelNode><location x="1500" y="-900"/><id value="backRight"/><height>110</height></groundLevelNode>
  <groundLevelNode><location x="1500" y="1700"/><id value="street"/><height>-40</height></groundLevelNode>
  <soakawayNode><location x="1200" y="-700"/><id value="pits"/><count>3</count></soakawayNode>
  <furnitureNode><location x="600" y="-880"/><id value="hedge"/><kind name="TREE"/><style name="HEDGE"/><width>1790</width><depth>80</depth></furnitureNode>
  <furnitureNode><location x="300" y="-600"/><id value="tree"/><kind name="TREE"/><width>300</width><depth>300</depth></furnitureNode>
</nodes><edges/></site>
```

- `plotNode`, one only: `outline` = its corners, `x,y` from its `location`, clockwise, as many as the real plot has, whatever its shape (broken sides, corners going in), all around the house. `street` = what is written along the street ("Street" by default), on the side the driveway reaches, else the lowest one. Its surface, the lengths of its sides, the distances from the house, the ground covered, the planted share and the altitudes are written by Violet.
- `compassNode`, one only: `location` is its center, beside the plot; `angle` = where the north lies, in degrees clockwise from the top of the plans (0 = top, 90 = right). It names the facades (South-East...) and is on every page of the plans.
- `drivewayNode`: the way to the garage. With a garage door in an exterior wall, it goes from it to the boundary by itself: write no more than `<drivewayNode><location x="0" y="0"/><id value="way"/></drivewayNode>`. Its slope follows from the heights, a ramp down to a garage in the basement included (a warning in red beyond 18 %: then lengthen it or raise the garage by its `floorOffset`). `width` (door + 60, 300 at least), `shift` (its middle from the one of the door, in cm, to widen it on one side: positive towards the higher `x` for a door in the bottom wall), `length`, `startHeight` (height of its end at the garage above the natural ground: only to force it), `surface` = `GRAVEL` (default), `PAVERS`, `ASPHALT`, `GRASS_PAVERS`. Elsewhere than before a garage door: `<free>true</free>`, `location` the middle of its end at the house, `angle` as for a terrace.
- `parkingNode`: spaces of 250 x 500 cm side by side; `location` is the middle of their top side with `angle` 0. `spaces` (1), `accessible` true (330 wide), `spaceWidth` for another width.
- `fenceNode`: a fence 20 cm thick; `location` is the middle of its edge on the boundary, `angle` turns its thickness inward: 0 along the top boundary, 90 the right one, 180 the bottom one, 270 the left one; `width` = its length. One per side; where two meet, let the second one start 20 cm later. It stops at the house by its `width`; the gate at the driveway and the gap before the parking spaces along the street are made by Violet (`<gate>false</gate>`: no gate, left open). `kind` = `LOW_WALL_AND_PANELS` (default), `PANELS`, `WOOD`, `WALL`; `height` (160, all included), `lowWallHeight` (60). A hedge doubling it lies 20 cm inside the boundary. Told above the plot, shown in the volume, in profile on the sections and facades.
- `groundLevelNode`: how high the natural ground is at its `location`, only when the plot isn't flat: `height` in cm, 0 being the ground around the house, negative below it. Three or four are enough, at corners of the plot (their exact coordinates) or wherever the height is known: the ground slopes evenly from one to the next, and stays at 0 before the walls of the house unless a level is given within 150 cm of them. The volume, the sections, the facades, the fences and the slope of the driveway follow by themselves; the contour lines are drawn on the plot.
- `soakawayNode`: soakaways in a row, for the rain of the roofs; `location` is the middle of their top side with `angle` 0, each takes 120 x 120. `count` (1), `volume` of each in m3 (1.0). In the garden, away from the house and the trees.
- Plants, hedges, a pool or a car: `furnitureNode`, here rather than on a level. Terraces, steps, canopies and what stands outside on the ground floor show here by themselves: don't write them twice.

## Several levels

```xml
<floorPlanDiagramGraph>
  <levels>
    <planLevel><nodes>...the basement...</nodes><edges/><ceilingHeight>220</ceilingHeight></planLevel>
    <planLevel><nodes>...the ground floor, surface table...</nodes><edges/></planLevel>
    <planLevel><nodes>...the rooms under the roof...</nodes><edges/><attic>true</attic></planLevel>
  </levels>
  <basements>1</basements>
</floorPlanDiagramGraph>
```

- From the **lowest to the highest**. `<basements>` = how many of them lie below the ground floor (left out: none, the first one is the ground floor). No `<nodes>` nor `<edges>` under the root then.
- **Rooms under the roof**: the highest level with `attic` true. The roof keeps lying on the walls of the level below it and cuts the walls, partitions and windows of this one by itself. Write the same exterior walls as on the level below, then partitions and rooms; `ceilingHeight` is the height under its flat ceiling, the slopes below it (each room may have its own). It needs a steep roof (80 to 100 %) or one that starts higher (`start` of the roof, cm above the floor of the level below, 300 to 370) to be 1.80 m high. Each label then tells two surfaces: what is 1.80 m high, and the whole floor.
- A level is named by its place (Basement, Ground floor, 1st floor...); `<name>` only for another name. `ceilingHeight` (cm, 250), `technicalSpace` (between its ceiling and the floor above, for the ducts, 0), `floorThickness` (its slab, 20), `crawlSpace` (under the lowest level, 60 = 3 concrete blocks of 20, 0 = none; a building without basement goes up and down with it) only when they differ: the elevations follow from them.
- Write the exterior walls on each level, at the same coordinates, each level with its own openings. The user sees the level below in shadow while drawing one.
- Every `id` is unique in the whole file.

<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->

## Catalog of `floorPlanDiagramGraph` (generated)

- Root element: `<floorPlanDiagramGraph>`
- Menu: File > New > House plan  (FR: Fichier > Nouveau > Plan de maison)
- Preview diagram type: no
- Side bar sections: Walls / Murs; Doors and windows / Portes et fenêtres; Stairs and terraces / Escaliers et terrasses; Rooms and dimensions / Pièces et cotes; Roof / Toit; Furniture / Meubles; Kitchen and bathroom / Cuisine et salle de bains; Plot / Terrain

### Elements of this diagram

| XML tag | Tool (EN / FR) | Default size (w x h) | Texts: property = default block style | Other properties |
|---|---|---|---|---|
| `wallNode` | Exterior wall / Mur extérieur | 380 x 80 | none | `blockThickness` (Integer); `cladding` (WallCladding: RENDER, DARK_RENDER, WOOD, BRICK, STONE, METAL); `dimensionStyle` (DimensionStyle: NORMAL, LIGHT, SCREEN_ONLY); `dimensions` (Boolean); `height` (Integer); `insulationSide` (InsulationSide: INSIDE, OUTSIDE); `insulationThickness` (Integer); `length` (Double); `partition` (PartitionKind: SIMPLE, THICK, INSULATED); `reversed` (Boolean) |
| `wallNode` | Bearing wall / Mur porteur | 360 x 60 | none | `blockThickness` (Integer); `cladding` (WallCladding: RENDER, DARK_RENDER, WOOD, BRICK, STONE, METAL); `dimensionStyle` (DimensionStyle: NORMAL, LIGHT, SCREEN_ONLY); `dimensions` (Boolean); `height` (Integer); `insulationSide` (InsulationSide: INSIDE, OUTSIDE); `insulationThickness` (Integer); `length` (Double); `partition` (PartitionKind: SIMPLE, THICK, INSULATED); `reversed` (Boolean) |
| `wallNode` | Partition / Cloison | 320 x 20 | none | `blockThickness` (Integer); `cladding` (WallCladding: RENDER, DARK_RENDER, WOOD, BRICK, STONE, METAL); `dimensionStyle` (DimensionStyle: NORMAL, LIGHT, SCREEN_ONLY); `dimensions` (Boolean); `height` (Integer); `insulationSide` (InsulationSide: INSIDE, OUTSIDE); `insulationThickness` (Integer); `length` (Double); `partition` (PartitionKind: SIMPLE, THICK, INSULATED); `reversed` (Boolean) |
| `postNode` | Post / Poteau | 20 x 20 | none | `depth` (Integer); `width` (Integer) |
| `beamNode` | Beam / Poutre | 340 x 40 | none | `height` (Integer); `length` (Double); `width` (Integer) |
| `openingNode` | Window / Fenêtre | 124 x 96 | none | `arch` (ArchKind: STRAIGHT, LOW, ROUND, TRIANGLE, SLOPED); `archHeight` (Integer); `bayLeaves` (Integer); `doorLeaves` (Integer); `grille` (Boolean); `hand` (Hand: RIGHT, LEFT); `heightSize` (StandardSize); `joinery` (JoineryPosition: INSIDE, MIDDLE, OUTSIDE); `leaves` (Integer); `outward` (Boolean); `position` (Double); `shutters` (ShutterKind: NONE, SWINGING, ROLLING); `sill` (Integer); `triangleHeight` (Integer); `widthSize` (StandardSize) |
| `openingNode` | French window / Porte-fenêtre | 144 x 106 | none | `arch` (ArchKind: STRAIGHT, LOW, ROUND, TRIANGLE, SLOPED); `archHeight` (Integer); `bayLeaves` (Integer); `doorLeaves` (Integer); `grille` (Boolean); `hand` (Hand: RIGHT, LEFT); `heightSize` (StandardSize); `joinery` (JoineryPosition: INSIDE, MIDDLE, OUTSIDE); `leaves` (Integer); `outward` (Boolean); `position` (Double); `shutters` (ShutterKind: NONE, SWINGING, ROLLING); `sill` (Integer); `triangleHeight` (Integer); `widthSize` (StandardSize) |
| `openingNode` | Sliding bay / Baie vitrée | 244 x 36 | none | `arch` (ArchKind: STRAIGHT, LOW, ROUND, TRIANGLE, SLOPED); `archHeight` (Integer); `bayLeaves` (Integer); `doorLeaves` (Integer); `grille` (Boolean); `hand` (Hand: RIGHT, LEFT); `heightSize` (StandardSize); `joinery` (JoineryPosition: INSIDE, MIDDLE, OUTSIDE); `leaves` (Integer); `outward` (Boolean); `position` (Double); `shutters` (ShutterKind: NONE, SWINGING, ROLLING); `sill` (Integer); `triangleHeight` (Integer); `widthSize` (StandardSize) |
| `openingNode` | Entry door / Porte d’entrée | 94 x 126 | none | `arch` (ArchKind: STRAIGHT, LOW, ROUND, TRIANGLE, SLOPED); `archHeight` (Integer); `bayLeaves` (Integer); `doorLeaves` (Integer); `grille` (Boolean); `hand` (Hand: RIGHT, LEFT); `heightSize` (StandardSize); `joinery` (JoineryPosition: INSIDE, MIDDLE, OUTSIDE); `leaves` (Integer); `outward` (Boolean); `position` (Double); `shutters` (ShutterKind: NONE, SWINGING, ROLLING); `sill` (Integer); `triangleHeight` (Integer); `widthSize` (StandardSize) |
| `openingNode` | Interior door / Porte intérieure | 77 x 109 | none | `arch` (ArchKind: STRAIGHT, LOW, ROUND, TRIANGLE, SLOPED); `archHeight` (Integer); `bayLeaves` (Integer); `doorLeaves` (Integer); `grille` (Boolean); `hand` (Hand: RIGHT, LEFT); `heightSize` (StandardSize); `joinery` (JoineryPosition: INSIDE, MIDDLE, OUTSIDE); `leaves` (Integer); `outward` (Boolean); `position` (Double); `shutters` (ShutterKind: NONE, SWINGING, ROLLING); `sill` (Integer); `triangleHeight` (Integer); `widthSize` (StandardSize) |
| `openingNode` | Doorway / Embrasure | 94 x 36 | none | `arch` (ArchKind: STRAIGHT, LOW, ROUND, TRIANGLE, SLOPED); `archHeight` (Integer); `bayLeaves` (Integer); `doorLeaves` (Integer); `grille` (Boolean); `hand` (Hand: RIGHT, LEFT); `heightSize` (StandardSize); `joinery` (JoineryPosition: INSIDE, MIDDLE, OUTSIDE); `leaves` (Integer); `outward` (Boolean); `position` (Double); `shutters` (ShutterKind: NONE, SWINGING, ROLLING); `sill` (Integer); `triangleHeight` (Integer); `widthSize` (StandardSize) |
| `openingNode` | Garage door / Porte de garage | 244 x 36 | none | `arch` (ArchKind: STRAIGHT, LOW, ROUND, TRIANGLE, SLOPED); `archHeight` (Integer); `bayLeaves` (Integer); `doorLeaves` (Integer); `grille` (Boolean); `hand` (Hand: RIGHT, LEFT); `heightSize` (StandardSize); `joinery` (JoineryPosition: INSIDE, MIDDLE, OUTSIDE); `leaves` (Integer); `outward` (Boolean); `position` (Double); `shutters` (ShutterKind: NONE, SWINGING, ROLLING); `sill` (Integer); `triangleHeight` (Integer); `widthSize` (StandardSize) |
| `openingNode` | Porthole / Hublot | 64 x 36 | none | `arch` (ArchKind: STRAIGHT, LOW, ROUND, TRIANGLE, SLOPED); `archHeight` (Integer); `bayLeaves` (Integer); `doorLeaves` (Integer); `grille` (Boolean); `hand` (Hand: RIGHT, LEFT); `heightSize` (StandardSize); `joinery` (JoineryPosition: INSIDE, MIDDLE, OUTSIDE); `leaves` (Integer); `outward` (Boolean); `position` (Double); `shutters` (ShutterKind: NONE, SWINGING, ROLLING); `sill` (Integer); `triangleHeight` (Integer); `widthSize` (StandardSize) |
| `stairsNode` | Stairs / Escalier | 90 x 390 | none | `dimensions` (Boolean); `doorLanding` (Boolean); `guardRail` (Boolean); `kind` (StairsKind: STRAIGHT, QUARTER_TURN, TWO_QUARTER_TURNS, HALF_TURN, SPIRAL); `landing` (Boolean); `rise` (Integer); `standardWidth` (StandardSize); `stepCount` (Integer); `treadDepth` (Integer); `turn` (Hand: RIGHT, LEFT) |
| `platformNode` | Terrace / balcony / Terrasse / balcon | 400 x 300 | none | `depth` (Integer); `guardRail` (Boolean); `name` (String); `offset` (Integer); `posts` (Boolean); `width` (Integer) |
| `canopyNode` | Canopy / pergola / Auvent / pergola | 350 x 300 | none | `depth` (Integer); `height` (Integer); `kind` (CanopyKind: ROOF, PERGOLA); `name` (String); `posts` (Boolean); `width` (Integer) |
| `voidNode` | Open to below / Vide sur séjour | 400 x 300 | none | `depth` (Integer); `openCeiling` (Boolean); `width` (Integer) |
| `roomNode` | Room / Pièce | 80 x 50 | `name` = `text-align:center;font-size:16pt;font-weight:bold;` | `ceilingHeight` (Integer); `crawlSpace` (Integer); `dimensions` (Boolean); `floorOffset` (Integer); `garage` (Boolean); `habitable` (Boolean) |
| `dimensionNode` | Dimension / Cote | 440 x 140 | none | `length` (Double); `offset` (Double); `style` (DimensionStyle: NORMAL, LIGHT, SCREEN_ONLY) |
| `surfaceTableNode` | Table of surfaces / Tableau des surfaces | 350 x 48 | none | `lines` (SurfaceLines); `totals` (Boolean) |
| `closetNode` | Fixed cupboard / Placard | 120 x 60 | none | `depth` (Integer); `width` (Integer) |
| `roofNode` | Gable roof / Toit 2 pans | 1000 x 800 | none | `breakHeight` (Integer); `covering` (RoofCovering: CANAL, INTERLOCKING, FLAT_TILES, SLATE, METAL, TERRACE); `dimensions` (Boolean); `guardRail` (Boolean); `kind` (RoofKind: ONE_SLOPE, TWO_SLOPES, THREE_SLOPES, FOUR_SLOPES, MANSARD, FLAT, CUSTOM); `levelChoice` (RoofChoice); `openCeiling` (Boolean); `overhang` (Integer); `parapet` (Integer); `pitch` (Integer); `posts` (Boolean); `startChoice` (RoofChoice); `thickness` (Integer); `upperPitch` (Integer) |
| `roofNode` | Hip roof / Toit 4 pans | 1000 x 800 | none | `breakHeight` (Integer); `covering` (RoofCovering: CANAL, INTERLOCKING, FLAT_TILES, SLATE, METAL, TERRACE); `dimensions` (Boolean); `guardRail` (Boolean); `kind` (RoofKind: ONE_SLOPE, TWO_SLOPES, THREE_SLOPES, FOUR_SLOPES, MANSARD, FLAT, CUSTOM); `levelChoice` (RoofChoice); `openCeiling` (Boolean); `overhang` (Integer); `parapet` (Integer); `pitch` (Integer); `posts` (Boolean); `startChoice` (RoofChoice); `thickness` (Integer); `upperPitch` (Integer) |
| `roofNode` | Flat roof / Toit plat | 1000 x 800 | none | `breakHeight` (Integer); `covering` (RoofCovering: CANAL, INTERLOCKING, FLAT_TILES, SLATE, METAL, TERRACE); `dimensions` (Boolean); `guardRail` (Boolean); `kind` (RoofKind: ONE_SLOPE, TWO_SLOPES, THREE_SLOPES, FOUR_SLOPES, MANSARD, FLAT, CUSTOM); `levelChoice` (RoofChoice); `openCeiling` (Boolean); `overhang` (Integer); `parapet` (Integer); `pitch` (Integer); `posts` (Boolean); `startChoice` (RoofChoice); `thickness` (Integer); `upperPitch` (Integer) |
| `roofElementNode` | Roof window / Fenêtre de toit | 78 x 98 | none | `above` (Integer); `dimensions` (Boolean); `form` (DormerKind: GABLED, HIPPED, SHED, SHED_WITH_SIDES, INVERTED, FLAT, ARCHED); `pitch` (Integer); `standardHeight` (StandardSize); `standardWidth` (StandardSize); `windowCount` (Integer) |
| `roofElementNode` | Dormer / Lucarne | 140 x 150 | none | `above` (Integer); `dimensions` (Boolean); `form` (DormerKind: GABLED, HIPPED, SHED, SHED_WITH_SIDES, INVERTED, FLAT, ARCHED); `pitch` (Integer); `standardHeight` (StandardSize); `standardWidth` (StandardSize); `windowCount` (Integer) |
| `roofElementNode` | Chimney / Cheminée | 70 x 50 | none | `above` (Integer); `dimensions` (Boolean); `form` (DormerKind: GABLED, HIPPED, SHED, SHED_WITH_SIDES, INVERTED, FLAT, ARCHED); `pitch` (Integer); `standardHeight` (StandardSize); `standardWidth` (StandardSize); `windowCount` (Integer) |
| `roofElementNode` | Solar panels / Panneaux solaires | 452 x 344 | none | `above` (Integer); `dimensions` (Boolean); `form` (DormerKind: GABLED, HIPPED, SHED, SHED_WITH_SIDES, INVERTED, FLAT, ARCHED); `pitch` (Integer); `standardHeight` (StandardSize); `standardWidth` (StandardSize); `windowCount` (Integer) |
| `furnitureNode` | Table / Table | 224 x 154 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Sofa / Canapé | 210 x 95 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Bed / Lit | 140 x 200 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Storage / Rangement | 150 x 60 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Desk / Bureau | 140 x 96 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | TV unit / Meuble TV | 160 x 45 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Stove / Poêle | 100 x 60 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Kitchen / Cuisine | 300 x 60 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Island / Îlot | 180 x 122 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Washing machine / Lave-linge | 60 x 60 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Bathtub / Baignoire | 170 x 75 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Shower / Douche | 120 x 90 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Toilet / WC | 40 x 70 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Washbasin / Lavabo | 80 x 50 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `plotNode` | Plot and compass / Terrain et boussole | 2000 x 3000 | none | `depth` (Integer); `street` (String); `width` (Integer) |
| `groundLevelNode` | Ground level / Niveau du sol | 148.098 x 48 | none | `height` (Integer) |
| `drivewayNode` | Garage driveway / Accès garage | 300 x 600 | none | `length` (Integer); `startHeight` (Integer); `surface` (DrivewaySurface: GRAVEL, PAVERS, ASPHALT, GRASS_PAVERS); `width` (Integer) |
| `parkingNode` | Parking space / Stationnement | 250 x 500 | none | `accessible` (Boolean); `spaceWidth` (Integer); `spaces` (Integer) |
| `fenceNode` | Fence / Clôture | 500 x 20 | none | `gate` (Boolean); `height` (Integer); `kind` (FenceKind: LOW_WALL_AND_PANELS, PANELS, WOOD, WALL); `lowWallHeight` (Integer); `width` (Integer) |
| `soakawayNode` | Soakaway / Puisard | 120 x 120 | none | `count` (Integer); `volume` (Double) |
| `furnitureNode` | Plants / Végétation | 300 x 300 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Car / Voiture | 180 x 450 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `furnitureNode` | Pool / Piscine | 800 x 400 | none | `depth` (Integer); `fireplaceStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `kitchenStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `seats` (Integer); `sofaStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `storageStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `tableStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `treeStyle` (FurnitureStyle: RECTANGLE, ROUND, STRAIGHT, CORNER_LEFT, CORNER_RIGHT, U_SHAPED, WARDROBE, CHEST, BOOKCASE, STOVE, HEARTH, DECIDUOUS, CONIFER, SHRUB, HEDGE); `width` (Integer) |
| `compassNode` | Compass / Compass | 300 x 300 | none | `north` (Integer) |

Default XML of each element (replace `ID`, `X`, `Y`; colors, thickness and empty texts are left out: they take their defaults):

`wallNode` (Exterior wall):

```xml
<wallNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="EXTERIOR" />
</wallNode>
```

`wallNode` (Bearing wall):

```xml
<wallNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="INTERIOR" />
</wallNode>
```

`wallNode` (Partition):

```xml
<wallNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="PARTITION" />
</wallNode>
```

`postNode` (Post):

```xml
<postNode>
  <location x="X" y="Y" />
  <id value="ID" />
</postNode>
```

`beamNode` (Beam):

```xml
<beamNode>
  <location x="X" y="Y" />
  <id value="ID" />
</beamNode>
```

`openingNode` (Window):

```xml
<openingNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="WINDOW" />
  <width>120</width>
  <height>115</height>
  <leaves>2</leaves>
</openingNode>
```

`openingNode` (French window):

```xml
<openingNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="FRENCH_WINDOW" />
  <width>140</width>
  <height>215</height>
  <leaves>2</leaves>
</openingNode>
```

`openingNode` (Sliding bay):

```xml
<openingNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="SLIDING_BAY" />
  <width>240</width>
  <height>215</height>
  <leaves>2</leaves>
</openingNode>
```

`openingNode` (Entry door):

```xml
<openingNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="ENTRY_DOOR" />
  <width>90</width>
  <height>215</height>
  <leaves>1</leaves>
</openingNode>
```

`openingNode` (Interior door):

```xml
<openingNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="INTERIOR_DOOR" />
  <width>73</width>
  <height>204</height>
  <leaves>1</leaves>
</openingNode>
```

`openingNode` (Doorway):

```xml
<openingNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="DOORWAY" />
  <width>90</width>
  <height>215</height>
  <leaves>1</leaves>
</openingNode>
```

`openingNode` (Garage door):

```xml
<openingNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="GARAGE_DOOR" />
  <width>240</width>
  <height>200</height>
  <leaves>1</leaves>
</openingNode>
```

`openingNode` (Porthole):

```xml
<openingNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="PORTHOLE" />
  <width>60</width>
  <height>60</height>
  <leaves>1</leaves>
</openingNode>
```

`stairsNode` (Stairs):

```xml
<stairsNode>
  <location x="X" y="Y" />
  <id value="ID" />
</stairsNode>
```

`platformNode` (Terrace / balcony):

```xml
<platformNode>
  <location x="X" y="Y" />
  <id value="ID" />
</platformNode>
```

`canopyNode` (Canopy / pergola):

```xml
<canopyNode>
  <location x="X" y="Y" />
  <id value="ID" />
</canopyNode>
```

`voidNode` (Open to below):

```xml
<voidNode>
  <location x="X" y="Y" />
  <id value="ID" />
</voidNode>
```

`roomNode` (Room):

```xml
<roomNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <name>
    <text>&lt;html&gt;&lt;div style="margin:0;padding:0;text-align:center;font-size:16pt;font-weight:bold;"&gt;Room&lt;/div&gt;&lt;/html&gt;</text>
  </name>
</roomNode>
```

`dimensionNode` (Dimension):

```xml
<dimensionNode>
  <location x="X" y="Y" />
  <id value="ID" />
</dimensionNode>
```

`surfaceTableNode` (Table of surfaces):

```xml
<surfaceTableNode>
  <location x="X" y="Y" />
  <id value="ID" />
</surfaceTableNode>
```

`closetNode` (Fixed cupboard):

```xml
<closetNode>
  <location x="X" y="Y" />
  <id value="ID" />
</closetNode>
```

`roofNode` (Gable roof):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`roofNode` (Hip roof):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`roofNode` (Flat roof):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`roofElementNode` (Roof window):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`roofElementNode` (Dormer):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`roofElementNode` (Chimney):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`roofElementNode` (Solar panels):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`furnitureNode` (Table):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="TABLE" />
</furnitureNode>
```

`furnitureNode` (Sofa):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="SOFA" />
</furnitureNode>
```

`furnitureNode` (Bed):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="BED" />
</furnitureNode>
```

`furnitureNode` (Storage):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="STORAGE" />
</furnitureNode>
```

`furnitureNode` (Desk):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="DESK" />
</furnitureNode>
```

`furnitureNode` (TV unit):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="TELEVISION" />
</furnitureNode>
```

`furnitureNode` (Stove):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="FIREPLACE" />
</furnitureNode>
```

`furnitureNode` (Kitchen):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="KITCHEN" />
</furnitureNode>
```

`furnitureNode` (Island):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="ISLAND" />
</furnitureNode>
```

`furnitureNode` (Washing machine):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="WASHING_MACHINE" />
</furnitureNode>
```

`furnitureNode` (Bathtub):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="BATHTUB" />
</furnitureNode>
```

`furnitureNode` (Shower):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="SHOWER" />
</furnitureNode>
```

`furnitureNode` (Toilet):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="TOILET" />
</furnitureNode>
```

`furnitureNode` (Washbasin):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="WASHBASIN" />
</furnitureNode>
```

`plotNode` (Plot and compass):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`groundLevelNode` (Ground level):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`drivewayNode` (Garage driveway):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`parkingNode` (Parking space):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`fenceNode` (Fence):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`soakawayNode` (Soakaway):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

`furnitureNode` (Plants):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="TREE" />
</furnitureNode>
```

`furnitureNode` (Car):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="CAR" />
</furnitureNode>
```

`furnitureNode` (Pool):

```xml
<furnitureNode>
  <location x="X" y="Y" />
  <id value="ID" />
  <kind name="POOL" />
</furnitureNode>
```

`compassNode` (Compass):

(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)

### Common elements available here

`noteNode`, `imageNode`, `freeTextNode`, `lineNode` (see SKILL.md)

### Links

None: nothing is linked on this diagram, `<edges/>` stays empty.

### Containment (elements written inside `<children>` of another, location relative to it)

- `roofElementNode` (Dormer) holds: `openingNode`
- `wallNode` (Bearing wall) holds: `openingNode`
- `wallNode` (Exterior wall) holds: `openingNode`
- `wallNode` (Partition) holds: `openingNode`

<!-- END GENERATED -->
