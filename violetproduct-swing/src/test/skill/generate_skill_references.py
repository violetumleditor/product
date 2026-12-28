#!/usr/bin/env python3
"""
Regenerates the generated parts of both skills (violet and violet-home, in violetproduct-swing/src/main/resources/ai) from the
catalogs that SkillCatalogDumpTest writes. See README.md next to this file.

    python generate_skill_references.py <dump dir holding catalog-en.json and catalog-fr.json> <ai dir>
"""
import html
import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

KEYS = {
    "classDiagramGraph": "class",
    "sequenceDiagramGraph": "sequence",
    "stateDiagramGraph": "state",
    "useCaseDiagramGraph": "usecase",
    "activityDiagramGraph": "activity",
    "objectDiagramGraph": "object",
    "processDiagramGraph": "bpmn",
    "dataDiagramGraph": "data",
    "freeDiagramGraph": "free",
    "infrastructureDiagramGraph": "infrastructure",
    "mockupDiagramGraph": "mockup",
    "flowchartDiagramGraph": "flowchart",
    "orgChartDiagramGraph": "orgchart",
    "floorPlanDiagramGraph": "floorplan",
    "electricalDiagramGraph": "electrical",
    "electronicDiagramGraph": "electronic",
}

# The skill of each application, and the diagrams it draws
SKILLS = {
    "violet": [root for root in KEYS if root != "floorPlanDiagramGraph"],
    "violet-home": ["floorPlanDiagramGraph"],
}

COMMON_TAGS = ["noteNode", "imageNode", "containerNode", "freeTextNode", "markerNode", "lineNode", "basicRectangleNode",
               "basicPolygonNode", "basicEllipseNode", "basicArrowNode"]

BEGIN = "<!-- BEGIN GENERATED: do not edit below, see violetproduct-swing/src/test/skill/README.md -->"
END = "<!-- END GENERATED -->"

STYLE_RE = re.compile(r'style="margin:0;padding:0;([^"]*)"')


def strip_prefix(name):
    return re.sub(r"^\d+\.", "", name)


def path_text(path):
    return " > ".join(strip_prefix(p.strip()) for p in path.split(">")) if path else ""


def text_style(sample_html):
    """The CSS of the block a text gets by default, from the HTML of 'Sample' typed in it"""
    if sample_html in (None, "(null)") or sample_html.startswith("(error"):
        return None
    m = STYLE_RE.search(sample_html)
    return m.group(1) if m else ""


def element_of(graph_xml, kind):
    """The first node (kind 'nodes') or edge ('edges') element of a graph written by Violet"""
    if not graph_xml:
        return None
    root = ET.fromstring(graph_xml)
    # A building plan holds its elements in its levels
    container = root.find(kind) if root.find(kind) is not None else root.find("levels/planLevel/" + kind)
    return None if container is None or len(container) == 0 else container[0]


def clean_snippet(element, keep_ids=False):
    """XML of an element without the values every element gets by default"""
    element = ET.fromstring(ET.tostring(element, encoding="unicode"))
    for child in list(element):
        tag = child.tag
        if tag in ("backgroundColor", "borderColor", "textColor") and tag != "x":
            if tag == "backgroundColor" and child.attrib == {"red": "255", "green": "255", "blue": "255", "alpha": "255"}:
                element.remove(child)
            elif tag == "borderColor" and child.attrib == {"red": "191", "green": "191", "blue": "191", "alpha": "255"}:
                element.remove(child)
            elif tag == "textColor" and child.attrib == {"red": "91", "green": "91", "blue": "91", "alpha": "255"}:
                element.remove(child)
        elif tag == "borderWidth" and child.text == "1":
            element.remove(child)
        elif tag in ("startLocation", "endLocation"):
            element.remove(child)
        elif len(child) == 1 and child[0].tag == "text" and not (child[0].text or "").strip():
            element.remove(child)
        elif tag == "id" and not keep_ids:
            child.set("value", "ID")
        elif tag == "location":
            child.set("x", "X")
            child.set("y", "Y")
        elif tag in ("startNode", "endNode"):
            child.set("id", "START" if tag == "startNode" else "END")
    ET.indent(element, "  ")
    return ET.tostring(element, encoding="unicode")


def node_text(node, prop):
    sample = node["texts"].get(prop)
    return text_style(sample)


def edge_variant_xml(edge):
    """The properties an edge element must carry to be this variant of its class (none for most classes)"""
    element = element_of(edge["xml"], "edges")
    if element is None:
        return ""
    keep = []
    for child in element:
        if child.tag in ("lineStyle", "angleStyle", "startArrowHead", "endArrowHead", "bentStyle", "startCardinality",
                         "endCardinality", "flowType", "signal"):
            keep.append(ET.tostring(child, encoding="unicode").strip())
        elif child.tag == "middleLabel" and len(child) == 1 and (child[0].text or "").strip():
            keep.append(ET.tostring(child, encoding="unicode").strip())
    return " ".join(keep)


def shape_info(node):
    element = element_of(node["xml"], "nodes")
    definition = element.findtext("definition")
    size = element.find("preferredSize")
    name = None
    if definition:
        m = re.search(r"^=== (.*) ===\s*$", definition, re.M)
        name = m.group(1).strip() if m else None
    zones = []
    if definition:
        # zone names between brackets, in order: the first is property text, then text2...
        for m in re.finditer(r"\[\s*([^\]\s][^\]]*?)\s*\]", definition):
            zones.append(m.group(1).strip().strip("<>^").strip())
    return element, definition, size, name, zones


def md_escape(text):
    return (text or "").replace("|", "\\|").replace("\n", " ")


def write_generated(path, generated, title_if_new):
    if path.exists():
        current = path.read_text(encoding="utf-8")
        if BEGIN in current:
            head = current[:current.index(BEGIN)]
        else:
            head = current.rstrip() + "\n\n"
    else:
        head = f"# {title_if_new}\n\n"
    path.write_text(head + BEGIN + "\n\n" + generated.strip() + "\n\n" + END + "\n", encoding="utf-8", newline="\n")


def write_links(out, entry, nodes, edges, fredges, rules):
    """The links of a diagram and which elements they may join"""
    out.append("### Links\n")
    out.append("| # | XML tag | Tool (EN / FR) | Drawn as (start head / end head / line / path) | Properties that make this variant |")
    out.append("|---|---|---|---|---|")
    for i, e in enumerate(edges):
        ef = fredges[i]
        look = e.get("look", {})
        drawn = " / ".join(str(look.get(k, "-")) for k in ("StartArrowHead", "EndArrowHead", "LineStyle", "BentStyle")) if look else "fixed drawing"
        variant = edge_variant_xml(e)
        if e["tag"] not in ("genericEdge", "useCaseRelationshipEdge", "relationshipEdge"):
            variant = ""
        out.append(f"| {i} | `{e['tag']}` | {md_escape(e['tip'])} / {md_escape(ef['tip'])} | {drawn} | {('`' + md_escape(variant) + '`') if variant else '(none)'} |")
        entry["edges"].setdefault(e["tag"], {"tools": [], "texts": {}})
        entry["edges"][e["tag"]]["tools"].append(e["tip"])
        for prop, sample in e["texts"].items():
            style = text_style(sample)
            if style is not None:
                entry["edges"][e["tag"]]["texts"][prop] = style
    out.append("")
    out.append("Text properties of the links and their default block style:\n")
    groups = {}
    for tag, info in entry["edges"].items():
        groups.setdefault(json.dumps(info["texts"], sort_keys=True), []).append(tag)
    for texts, tags in groups.items():
        out.append("- " + ", ".join(f"`{t}`" for t in tags) + ": " + (", ".join(
            f"`{k}` = `{v}`" for k, v in json.loads(texts).items()) or "no text"))
    out.append("")

    # ---------- rules ----------
    def label(i):
        n = nodes[i]
        return n["tip"] if n["tag"] == "shapeNode" else f"{n['tip']} `{n['tag']}`"

    out.append("### Connection rules (which link may go from which element to which)\n")
    out.append("The generic links (`genericEdge`: Line, Arrow, Double arrow, Dotted line, Curved arrow) join any two elements "
               "but markers and free lines, including an element to itself. Grouping areas (`containerNode`) and free texts "
               "accept no other link. The diagram's own links follow these rules (start element -> end element : links):\n")
    rule_lines = []
    rule_sets = {}
    for r in rules:
        own_edges = [k for k in r["e"] if edges[k]["tag"] != "genericEdge"]
        s_tag, t_tag = nodes[r["s"]]["tag"], nodes[r["t"]]["tag"]
        rule_key = (s_tag, t_tag, r["self"])
        rule_set = rule_sets.setdefault(rule_key, set())
        rule_set.update(edges[k]["tag"] for k in r["e"])
        if own_edges:
            line = f"- {label(r['s'])} -> {'itself' if r['self'] else label(r['t'])} : " + ", ".join(
                f"{edges[k]['tip']} `{edges[k]['tag']}`" for k in own_edges)
            if line not in rule_lines:
                rule_lines.append(line)
    out.extend(rule_lines or ["- (only the generic links)"])
    entry["rules"] = [{"s": k[0], "t": k[1], "self": k[2], "e": sorted(v)} for k, v in rule_sets.items()
                      if v != {"genericEdge"}]
    out.append("")


def main(dump_dir, ai_dir):
    en = {p["rootTag"]: p for p in json.loads((Path(dump_dir) / "catalog-en.json").read_text(encoding="utf-8"))}
    fr = {p["rootTag"]: p for p in json.loads((Path(dump_dir) / "catalog-fr.json").read_text(encoding="utf-8"))}
    for name, roots in SKILLS.items():
        generate(en, fr, Path(ai_dir) / name, roots)


def generate(en, fr, skill, roots):
    refs = skill / "references"
    refs.mkdir(parents=True, exist_ok=True)
    # Violet writes its own version there when it hands the skill out (SkillResources.VERSION_TOKEN)
    catalog = {"version": "@VIOLET_VERSION@", "diagrams": {}}

    for root in roots:
        p, pf = en[root], fr[root]
        key = KEYS[root]
        nodes, edges = p["nodes"], p["edges"]
        frnodes, fredges = pf["nodes"], pf["edges"]
        is_shape_diagram = any(n["tag"] == "shapeNode" for n in nodes) or root == "freeDiagramGraph"
        entry = {
            "key": key,
            "name_en": strip_prefix(p["plugin"]),
            "name_fr": strip_prefix(pf["plugin"]),
            "menu_en": path_text(p["path"]),
            "menu_fr": path_text(pf["path"]),
            "preview": p["preview"],
            "nodes": {},
            "shapes": {},
            "edges": {},
            "rules": [],
            "children": {},
        }
        out = []
        out.append(f"## Catalog of `{root}` (generated)\n")
        out.append(f"- Root element: `<{root}>`")
        menu_en = entry["menu_en"] + " > " if entry["menu_en"] else ""
        menu_fr = entry["menu_fr"] + " > " if entry["menu_fr"] else ""
        out.append(f"- Menu: File > New > {menu_en}{entry['name_en']}  (FR: Fichier > Nouveau > {menu_fr}{entry['name_fr']})")
        out.append(f"- Preview diagram type: {'yes' if p['preview'] else 'no'}")
        if p["categories"]:
            cats = []
            for c, cf in zip(p["categories"], pf["categories"]):
                cats.append(f"{c['name']} / {cf['name']}")
            out.append("- Side bar sections: " + "; ".join(cats))
        out.append("")

        # ---------- nodes ----------
        shape_tags = ("shapeNode", "rackNode", "rackEquipmentNode")
        own = [i for i, n in enumerate(nodes) if n["tag"] not in COMMON_TAGS and n["tag"] not in shape_tags]
        shapes = [i for i, n in enumerate(nodes) if n["tag"] in shape_tags]
        for i, n in enumerate(nodes):
            texts = {prop: node_text(n, prop) for prop in n["texts"]}
            texts = {k: v for k, v in texts.items() if v is not None}
            entry["nodes"].setdefault(n["tag"], {"texts": texts, "w": n["w"], "h": n["h"], "tools": []})
            entry["nodes"][n["tag"]]["tools"].append(n["tip"])
        if own:
            out.append("### Elements of this diagram\n")
            out.append("| XML tag | Tool (EN / FR) | Default size (w x h) | Texts: property = default block style | Other properties |")
            out.append("|---|---|---|---|---|")
            for i in own:
                n, nf = nodes[i], frnodes[i]
                texts = "<br>".join(f"`{prop}` = `{node_text(n, prop)}`" for prop in n["texts"] if node_text(n, prop) is not None) or "none"
                props = []
                for pr in n["props"]:
                    t = pr["type"].split(".")[-1]
                    if t in ("MultiLineString", "Point2D", "INode", "IGraph", "LifelineNode", "Point2D$Double"):
                        continue
                    props.append(f"`{pr['name']}` ({t}{': ' + ', '.join(pr['values']) if pr['values'] else ''})")
                out.append(f"| `{n['tag']}` | {md_escape(n['tip'])} / {md_escape(nf['tip'])} | {n['w']:g} x {n['h']:g} | {texts} | {'; '.join(props) or ''} |")
            out.append("")
            out.append("Default XML of each element (replace `ID`, `X`, `Y`; colors, thickness and empty texts are left out: they take their defaults):\n")
            seen = set()
            for i in own:
                n = nodes[i]
                if n["tip"] in seen:
                    continue
                seen.add(n["tip"])
                element = element_of(n["xml"], "nodes")
                out.append(f"`{n['tag']}` ({n['tip']}):\n")
                if element is None:
                    out.append("(never directly in `<nodes>`: only inside the `<children>` of its parent, see Containment)\n")
                    continue
                out.append("```xml\n" + clean_snippet(element) + "\n```\n")

        if shapes:
            out.append("### Shapes of this diagram (`<shapeNode>`, or `<rackNode>` / `<rackEquipmentNode>` for the datacenter)\n")
            out.append("Each shape node carries its own copy of the drawing in `<definition>`; with `scripts/violet.py` just write "
                       "`<shapeNode shape=\"Name\">` and the build fills `definition` and `preferredSize` (see SKILL.md). "
                       "Pins are given relative to the node's location (top left) at its default size; `dx,dy` is the direction "
                       "a wire leaves the pin.\n")
            cat_of = {}
            for c, cf in zip(p["categories"], pf["categories"]):
                for item in c["items"]:
                    if item.startswith("N"):
                        cat_of[int(item[1:])] = f"{c['name']} / {cf['name']}"
            out.append("| Shape name (`shape=`) | XML tag | FR name | Section | Size | Text zones (text, text2...) | Pins |")
            out.append("|---|---|---|---|---|---|---|")
            for i in shapes:
                n, nf = nodes[i], frnodes[i]
                element, definition, size, name, zones = shape_info(n)
                w = float(size.get("width")) if size is not None else n["w"]
                h = float(size.get("height")) if size is not None else n["h"]
                pins = n.get("pins", [])
                pin_text = "; ".join(
                    f"({pt['x']:g},{pt['y']:g}){' ' + pt['name'] if pt.get('name') else ''}{' ' + pt['role'] if pt.get('role') else ''}"
                    for pt in pins) or "none (links stop on the outline)"
                shape_key = n["tip"]
                if shape_key in entry["shapes"]:
                    shape_key = cat_of.get(i, "").split(" / ")[0] + ": " + shape_key
                out.append(f"| {md_escape(shape_key)} | `{n['tag']}` | {md_escape(nf['tip'])} | {md_escape(cat_of.get(i, ''))} | {w:g} x {h:g} | "
                           f"{md_escape(', '.join(zones)) or 'none'} | {md_escape(pin_text)} |")
                entry["shapes"][shape_key] = {
                    "name_fr": nf["tip"],
                    "definition": definition,
                    "w": w,
                    "h": h,
                    "zones": zones,
                    "pins": pins,
                    "extra": {c.tag: ET.tostring(c, encoding="unicode").strip() for c in element
                              if c.tag in ("kind", "units", "ports", "uplinks", "portType", "orientation")},
                    "tag": n["tag"],
                }
            out.append("")
            special = [i for i in shapes if any(c.tag == "kind" or c.tag == "units" for c in element_of(nodes[i]["xml"], "nodes"))]
            if special:
                out.append("Rack and rack equipment carry extra fields (the build copies them from the tool):\n")
                for i in special:
                    element = element_of(nodes[i]["xml"], "nodes")
                    extras = " ".join(ET.tostring(c, encoding="unicode").strip() for c in element
                                      if c.tag in ("kind", "units", "ports", "uplinks", "portType", "orientation"))
                    out.append(f"- {nodes[i]['tip']}: `<{nodes[i]['tag']}>` with `{extras}`")
                out.append("")

        common_present = [t for t in COMMON_TAGS if any(n["tag"] == t for n in nodes)]
        out.append("### Common elements available here\n")
        out.append(", ".join(f"`{t}`" for t in common_present)
                   + (" (see references/common.md)\n" if "freeDiagramGraph" in roots else " (see SKILL.md)\n"))

        # ---------- edges ----------
        if not edges:
            out.append("### Links\n")
            out.append("None: nothing is linked on this diagram, `<edges/>` stays empty.\n")
        else:
            write_links(out, entry, nodes, edges, fredges, p["rules"])
        # ---------- children ----------
        child_lines = []
        for i, n in enumerate(nodes):
            if n["children"]:
                tags = sorted({nodes[k]["tag"] for k in n["children"]})
                entry["children"].setdefault(n["tag"], [])
                for t in tags:
                    if t not in entry["children"][n["tag"]]:
                        entry["children"][n["tag"]].append(t)
                child_lines.append(f"- `{n['tag']}` ({n['tip']}) holds: " + ", ".join(f"`{t}`" for t in tags))
        out.append("### Containment (elements written inside `<children>` of another, location relative to it)\n")
        out.extend(sorted(set(child_lines)) or ["- none: every element goes directly in `<nodes>`"])
        out.append("")

        catalog["diagrams"][root] = entry
        write_generated(refs / f"{key}.md", "\n".join(out), f"{entry['name_en']} ({entry['name_fr']})")

    scripts = skill / "scripts"
    scripts.mkdir(exist_ok=True)
    (scripts / "catalog.json").write_text(json.dumps(catalog, ensure_ascii=False, indent=1), encoding="utf-8", newline="\n")
    if "freeDiagramGraph" in roots:
        write_shared_files(en, fr, skill, refs)


def write_shared_files(en, fr, skill, refs):
    # ---------- common.md: common elements and generic edges, from the blank diagram ----------
    p, pf = en["freeDiagramGraph"], fr["freeDiagramGraph"]
    out = ["## Common elements and links (generated)\n",
           "| XML tag | Tool (EN / FR) | Default size | Texts: property = default block style | Other properties |",
           "|---|---|---|---|---|"]
    for i, n in enumerate(p["nodes"]):
        if n["tag"] not in COMMON_TAGS:
            continue
        nf = pf["nodes"][i]
        texts = "<br>".join(f"`{prop}` = `{node_text(n, prop)}`" for prop in n["texts"] if node_text(n, prop) is not None) or "none"
        props = []
        for pr in n["props"]:
            t = pr["type"].split(".")[-1]
            if t in ("MultiLineString", "Image", "Rectangle2D", "CropInsets"):
                continue
            props.append(f"`{pr['name']}` ({t}{': ' + ', '.join(pr['values']) if pr['values'] else ''})")
        out.append(f"| `{n['tag']}` | {md_escape(n['tip'])} / {md_escape(nf['tip'])} | {n['w']:g} x {n['h']:g} | {texts} | {'; '.join(props)} |")
    out.append("")
    out.append("Default XML of each common element:\n")
    for i, n in enumerate(p["nodes"]):
        if n["tag"] in COMMON_TAGS:
            out.append(f"`{n['tag']}` ({n['tip']}):\n")
            out.append("```xml\n" + clean_snippet(element_of(n["xml"], "nodes")) + "\n```\n")
    out.append("The five generic links (one class, `genericEdge`, five presets; every property may be changed):\n")
    out.append("| Tool (EN / FR) | Properties of the preset |")
    out.append("|---|---|")
    for i, e in enumerate(p["edges"]):
        out.append(f"| {md_escape(e['tip'])} / {md_escape(pf['edges'][i]['tip'])} | `{md_escape(edge_variant_xml(e))}` |")
    out.append("")
    write_generated(refs / "common.md", "\n".join(out), "Common elements and links")

    # the page Violet writes around the XML, for those who wrap a diagram without the script; the other skill
    # takes it from this one
    template = Path(__file__).resolve().parents[4] / "violet-framework/src/main/java/com/horstmann/violet/framework/file/persistence/XHTMLFileTemplate.violet.html"
    assets = skill / "assets"
    assets.mkdir(exist_ok=True)
    (assets / "template.violet.html").write_text(template.read_text(encoding="utf-8"), encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
