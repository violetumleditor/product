# Colors, texts, fonts, lines

## Colors

A node has a background, a border and a text color; a link has a line color (`borderColor`, also the color of its texts unless `textColor` is set). Write them as `<backgroundColor red=".." green=".." blue=".." alpha="255"/>` etc. Leaving them out gives the default look.

The palette the user picks from in Violet: a very light tint as background and a deep border of the same hue. Use these pairs so the diagram looks like one made in Violet; give each color one meaning (a layer, a team, a status) and say it in a note or a legend.

| Name | backgroundColor (r g b) | borderColor (r g b) |
|---|---|---|
| Default (no color) | 255 255 255 | 191 191 191 |
| Grey | 241 243 246 | 91 91 91 |
| Red | 252 233 231 | 192 57 43 |
| Red orange | 253 237 228 | 222 94 52 |
| Orange | 254 242 229 | 230 126 34 |
| Yellow | 255 248 220 | 204 153 0 |
| Pea green | 243 247 227 | 124 158 38 |
| Green | 232 245 234 | 46 125 50 |
| Green cyan | 227 244 241 | 0 137 123 |
| Cyan | 226 244 250 | 0 145 184 |
| Cyan blue | 229 240 251 | 41 121 190 |
| Blue | 233 239 250 | 47 85 151 |
| Blue violet | 237 237 250 | 84 84 170 |
| Violet | 242 236 250 | 112 48 160 |
| Violet magenta | 247 235 248 | 150 60 150 |
| Magenta | 252 234 243 | 204 51 128 |
| Magenta red | 252 233 237 | 196 60 92 |
| Black | 226 228 232 | 0 0 0 |

Variants of a color choice, as the user gets them by clicking the swatch again:

- **border only**: background `255 255 255 255`, border of the color;
- **no background** (see-through): background `255 255 255 0` (alpha 0), border of the color;
- **filled**: background = border = the deep color (e.g. `192 57 43` twice). Every text lying on a filled node is drawn white automatically.

Defaults: node text `91 91 91`; links without a color are drawn `91 91 91`. Text color of a node: `<textColor>`; leave it at the default unless asked.

Grouping areas, pools, packages and background shapes draw their background much lighter than the chosen tint, so what lies on them stands out: give them a palette color freely.

## Thickness

`<borderWidth>` 1 to 10 for node borders and link lines, drawn 1, 1.5, 2, 2.5, 3.25, 4, 5, 6.25, 8, 10 px. Arrow heads grow with it. 1 is the norm; 2-3 to stress a main path; more is rarely useful.

## Line styles, arrow heads, paths

- `lineStyle`: `SOLID`, `DOTTED` (dependencies, notes), `DASHED` (BPMN message flows; also allowed on grouping areas, basic shapes, imported shapes).
- Arrow heads (`startArrowHead`, `endArrowHead`): `NONE`, `V` (open arrow), `HALF_V` (half open arrow), `TRIANGLE` (hollow triangle: inheritance), `BLACK_TRIANGLE` (filled arrow), `DIAMOND` (hollow diamond: aggregation), `BLACK_DIAMOND` (filled diamond: composition).
- `bentStyle`: `AUTO` (automatic orthogonal path, avoids crossings; best default), `STRAIGHT`, `HV` (horizontal then vertical), `VH`, `HVH` (horizontal, vertical, horizontal: good between nodes side by side), `VHV` (good between nodes one above the other), `FREE` (straight segments through `<transitionPoints>`, absolute coordinates).
- `angleStyle`: `RAW` (sharp corners), `ROUNDED1`, `ROUNDED2`, `ROUNDED3` (more and more rounded). Also on grouping areas, rectangles and polygons (rounded corners).

## Texts

A text property holds `<text>` whose content is HTML (escaped in the XML: `<` as `&lt;`, `>` as `&gt;`, `&` as `&amp;`; quotes may stay as they are inside element text):

```
<html><div style="margin:0;padding:0;BLOCK STYLE">CONTENT</div></html>
```

- **BLOCK STYLE** = the style of the text as a whole, read by Violet from this `div` only: `text-align:left|center|right;font-size:12pt;` plus optionally `text-decoration:underline;` and `font-weight:bold;`. Start from the default style of the property (reference tables) and change only what you mean to.
- **CONTENT** = the text, with:
  - `<br>` for a new line (a line break in the HTML source is only a space);
  - `<b>`, `<i>`, `<u>` (no strikethrough);
  - `<font color="#c0392b">`, `<font face="Courier Prime">`, `<font size="1..7">` (HTML sizes 8, 10, 12, 14, 18, 24, 36 pt; `+1`/`-1` relative to 12);
  - `<span style="color:#2f5597;font-family:Lora;font-size:16pt;font-weight:bold;font-style:italic">` (pt or px);
  - entities `&amp;nbsp;`, `&amp;lt;`, `&amp;amp;`... (escaped once more inside the XML);
  - a bullet list: start each line with `•&nbsp;` (a plain bullet character and a no-break space);
  - a line aligned differently: wrap it in `<p style="text-align:right">...</p>` (blocks make lines too).
- **Fonts** (bundled, identical on every computer): `Roboto` (default), `Oswald` (condensed), `Lora` (book), `Courier Prime` (typewriter: code, values), `Comfortaa` (rounded), `Caveat` (handwritten). Another family falls back to Roboto.
- **Sizes**: 12 pt is the body text, 14-16 pt titles; any size in pt works (`font-size:48pt`).
- Texts are centered vertically in their element, at least 6 px from the sides; elements grow to fit them.

A text left empty is written `<name><text></text></name>` or simply left out.

Example, a note with a bold title and two bullets:

```xml
<text><text>&lt;html&gt;&lt;div style="margin:0;padding:0;text-align:left;font-size:12pt;"&gt;&lt;b&gt;Rules&lt;/b&gt;&lt;br&gt;•&amp;nbsp;one order per cart&lt;br&gt;•&amp;nbsp;&lt;font color="#c0392b"&gt;never&lt;/font&gt; ship unpaid&lt;/div&gt;&lt;/html&gt;</text></text>
```

(The outer `<text>` is the note's property, the inner one holds the HTML.)

With the build you may write the plain text instead (`<name>Order</name>`): it is escaped and given the default block style; line breaks become `<br>`. Inline HTML tags written escaped (`&lt;b&gt;`) in a plain text are kept as tags.
