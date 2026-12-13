#!/usr/bin/env python3
"""
Builds and checks Violet UML Editor diagram files (*.violet.html) without the application.

    python violet.py build  diagram.xml  -o "My diagram.violet.html"   # complete, check, wrap into the HTML page
    python violet.py check  file.xml|file.violet.html                  # check only, prints errors and warnings
    python violet.py extract file.violet.html                          # prints the XML content of an existing file
    python violet.py shapes <diagram>                                  # lists the shapes of a shape diagram
    python violet.py shape  <diagram> "<shape name>"                   # prints the complete XML of one shape node
    python violet.py types                                             # lists the diagram types and their root element

Only the Python standard library is used. catalog.json (next to this script) was extracted from Violet itself.

build: when Java 17 or later is installed and the skill holds Violet's jar (assets/violetumleditor.jar, added by Violet when it
hands the skill out), Violet itself writes the file, with its pictures and the version of that jar. Else the file is written
without pictures (a "no picture yet" placeholder) and a WARNING says why.
"""
import argparse
import html
import json
import re
import shutil
import subprocess
import sys
import tempfile
import uuid
import zipfile
import xml.etree.ElementTree as ET
from pathlib import Path

HERE = Path(__file__).resolve().parent
CATALOG = json.loads((HERE / "catalog.json").read_text(encoding="utf-8"))
TEMPLATE = HERE.parent / "assets" / "template.violet.html"
# Violet's jar, put in the skill by Violet when it hands the skill out (absent from Violet's sources)
VIOLET_JAR = HERE.parent / "assets" / "violetumleditor.jar"
JAVA_TIMEOUT_SECONDS = 300

TEXT_PROPS_NODE_COMMON = {"text", "title", "name"}
ENUMS = {
    "lineStyle": {"SOLID", "DOTTED", "DASHED"},
    "angleStyle": {"RAW", "ROUNDED1", "ROUNDED2", "ROUNDED3"},
    "bentStyle": {"STRAIGHT", "FREE", "HV", "VH", "HVH", "VHV", "AUTO"},
    "startArrowHead": {"NONE", "TRIANGLE", "BLACK_TRIANGLE", "V", "HALF_V", "DIAMOND", "BLACK_DIAMOND"},
    "endArrowHead": {"NONE", "TRIANGLE", "BLACK_TRIANGLE", "V", "HALF_V", "DIAMOND", "BLACK_DIAMOND"},
    "startCardinality": {"ONE", "ZERO_OR_ONE", "ONE_OR_MANY", "ZERO_OR_MANY"},
    "endCardinality": {"ONE", "ZERO_OR_ONE", "ONE_OR_MANY", "ZERO_OR_MANY"},
    "trigger": {"NONE", "MESSAGE", "TIMER", "SIGNAL", "CONDITIONAL"},
    "result": {"NONE", "MESSAGE", "SIGNAL", "ERROR", "TERMINATE"},
    "taskType": {"NONE", "USER", "MANUAL", "SERVICE", "SCRIPT", "SEND", "RECEIVE", "BUSINESS_RULE"},
    "gatewayType": {"EXCLUSIVE", "PARALLEL", "INCLUSIVE", "EVENT_BASED"},
    "flowType": {"NORMAL", "TIMER"},
    "portType": {"COPPER", "FIBER"},
    "orientation": {"HORIZONTAL", "VERTICAL"},
}
NEVER_LINKED = {"markerNode", "lineNode"}
GENERIC_ONLY = {"containerNode", "freeTextNode"}
CONTAINERS = {"containerNode", "processPoolNode", "packageNode"}


class Report:
    def __init__(self):
        self.errors = []
        self.warnings = []
        self.fixes = []

    def error(self, message):
        self.errors.append(message)

    def warn(self, message):
        self.warnings.append(message)

    def fix(self, message):
        self.fixes.append(message)

    def print(self):
        wrapped = [f for f in self.fixes if "written as plain text" in f]
        for f in self.fixes:
            if f not in wrapped:
                print("  fixed:   " + f)
        if wrapped:
            print(f"  fixed:   {len(wrapped)} plain text(s) wrapped in <text> with the default style of their property")
        for w in self.warnings:
            print("  WARNING: " + w)
        for e in self.errors:
            print("  ERROR:   " + e)
        print(f"{len(self.errors)} error(s), {len(self.warnings)} warning(s), {len(self.fixes)} automatic completion(s)")


# ---------------------------------------------------------------- reading

def read_content(path):
    """The XML of the diagram: the file itself, or the CDATA of the <script id="content"> of a .violet.html"""
    raw = Path(path).read_text(encoding="utf-8")
    if raw.lstrip().startswith("<") and "<script" not in raw.lower()[:2000] and "cdata" not in raw.lower()[:2000]:
        return raw.strip()
    m = None
    for m in re.finditer(r"<script[^>]+id=[\"']content[\"'][^>]*>\s*<!\[CDATA\[(.*?)\]\]>\s*</script>", raw, re.S | re.I):
        pass
    if m is None:
        raise SystemExit(f"{path}: no <script id=\"content\"> with a CDATA section")
    return m.group(1).strip()


def diagram_of(root_tag):
    diagram = CATALOG["diagrams"].get(root_tag)
    if diagram is None:
        known = ", ".join(sorted(CATALOG["diagrams"]))
        raise SystemExit(f"Unknown root element <{root_tag}>. Known: {known}")
    return diagram


def find_diagram(name):
    for root, d in CATALOG["diagrams"].items():
        if name in (root, d["key"], d["name_en"], d["name_fr"]):
            return root, d
    raise SystemExit(f"Unknown diagram '{name}'. Use one of: " + ", ".join(d["key"] for d in CATALOG["diagrams"].values()))


# ---------------------------------------------------------------- texts

def html_block(text, style):
    """The HTML Violet keeps for a text: one block holding the style of the text as a whole"""
    body = text
    if "<" not in body:  # plain text: escape it and turn line breaks into <br>
        body = html.escape(body, quote=False).replace("\r\n", "\n").replace("\n", "<br>")
    return f'<html><div style="margin:0;padding:0;{style}">{body}</div></html>'


def default_text_style(diagram, element_tag, prop, is_edge):
    table = diagram["edges"] if is_edge else diagram["nodes"]
    info = table.get(element_tag)
    if info and prop in info.get("texts", {}):
        return info["texts"][prop]
    for d in CATALOG["diagrams"].values():
        info = (d["edges"] if is_edge else d["nodes"]).get(element_tag)
        if info and prop in info.get("texts", {}):
            return info["texts"][prop]
    return None


def normalize_texts(element, diagram, is_edge, report, path):
    """Completes the text properties written as plain text: <name>Order</name> or <name><text>Order</text></name>"""
    tag = element.tag
    info = (diagram["edges"] if is_edge else diagram["nodes"]).get(tag, {})
    text_props = set(info.get("texts", {}))
    if tag == "shapeNode":
        text_props |= {"text", "text2", "text3", "text4"}
    for child in list(element):
        if child.tag not in text_props:
            continue
        style = default_text_style(diagram, tag, child.tag, is_edge)
        if style is None:
            continue
        inner = child.find("text")
        if inner is None:
            plain = (child.text or "")
            child.text = None
            for sub in list(child):
                child.remove(sub)
            inner = ET.SubElement(child, "text")
            inner.text = html_block(plain.strip("\n"), style) if plain.strip() else ""
            report.fix(f"{path}: <{child.tag}> written as plain text, wrapped in <text> with its default style")
            continue
        value = inner.text or ""
        if value.strip() and not value.lstrip().lower().startswith("<html"):
            inner.text = html_block(value.strip("\n"), style)
            report.fix(f"{path}: <{child.tag}> plain text given its default style ({style})")
        elif value.strip() and "margin:0;padding:0;" not in value:
            report.warn(f"{path}: <{child.tag}> is HTML without the block style Violet writes; "
                        f"its alignment/size fall back to left/12pt unless the HTML tells them (default here: {style})")


# ---------------------------------------------------------------- completion

def new_id():
    return str(uuid.uuid4())


def complete_shape(element, root_tag, diagram, report, path):
    name = element.attrib.pop("shape", None)
    if name is None:
        return
    shape = diagram["shapes"].get(name)
    if shape is None:
        for d_root, d in CATALOG["diagrams"].items():
            if name in d["shapes"]:
                shape = d["shapes"][name]
                report.warn(f"{path}: shape '{name}' belongs to {d['name_en']}, not to this diagram")
                break
    if shape is None:
        for candidate in diagram["shapes"].values():
            if candidate["name_fr"] == name:
                shape = candidate
                break
    if shape is None:
        report.error(f"{path}: unknown shape '{name}' (see: python violet.py shapes {diagram['key']})")
        return
    if shape["tag"] != element.tag:
        report.fix(f"{path}: <{element.tag} shape=...> renamed <{shape['tag']}> as the tool makes it")
        element.tag = shape["tag"]
    if element.find("definition") is None:
        definition = ET.Element("definition")
        definition.text = shape["definition"]
        insert_after(element, definition, ("borderWidth", "preferredSize", "textColor", "borderColor", "backgroundColor", "id", "location"))
    if element.find("preferredSize") is None:
        size = ET.Element("preferredSize", {"width": repr(float(shape["w"])), "height": repr(float(shape["h"]))})
        insert_after(element, size, ("textColor", "borderColor", "backgroundColor", "id", "location"))
    for tag, xml in shape.get("extra", {}).items():
        expected = ET.fromstring(xml)
        written = element.find(tag)
        if written is None:
            element.append(expected)
        elif (written.text or "").strip() != (expected.text or "").strip() or written.get("name") != expected.get("name"):
            # the drawing copied is the tool's: its properties must stay the tool's, or file and drawing disagree
            element.remove(written)
            element.append(expected)
            report.warn(f"{path}: <{tag}> set back to the value of the tool '{name}' ({ET.tostring(expected, encoding='unicode').strip()}): "
                        "only the application redraws this element for other values; choose the tool of the right size instead")
    report.fix(f"{path}: shape '{name}' completed (definition, size)")


def insert_after(element, new_child, after_tags):
    children = list(element)
    position = 0
    for i, c in enumerate(children):
        if c.tag in after_tags:
            position = i + 1
    element.insert(position, new_child)


# ---------------------------------------------------------------- geometry (approximate)

def number(value, default=0.0):
    try:
        return float(value)
    except (TypeError, ValueError):
        return default


def node_size(element, diagram):
    size = element.find("preferredSize")
    info = diagram["nodes"].get(element.tag, {})
    w, h = info.get("w", 100.0), info.get("h", 60.0)
    if element.tag == "shapeNode" and size is None:
        return w, h
    if size is not None:
        w = max(w, number(size.get("width"), w)) if element.tag not in ("shapeNode", "imageNode") else number(size.get("width"), w)
        h = max(h, number(size.get("height"), h)) if element.tag not in ("shapeNode", "imageNode") else number(size.get("height"), h)
    return w, h


# ---------------------------------------------------------------- checking

def check(root, report, complete):
    diagram = diagram_of(root.tag)
    nodes_el = root.find("nodes")
    edges_el = root.find("edges")
    if nodes_el is None:
        if complete:
            nodes_el = ET.Element("nodes")
            root.insert(0, nodes_el)
            report.fix("missing <nodes> added")
        else:
            report.error("missing <nodes>")
            return
    if edges_el is None:
        if complete:
            edges_el = ET.SubElement(root, "edges")
            report.fix("missing <edges> added")
        else:
            report.error("missing <edges>")
            return
    for child in root:
        if child.tag not in ("nodes", "edges", "resources"):
            report.error(f"unexpected <{child.tag}> under <{root.tag}>")

    known_nodes = set(diagram["nodes"])
    ids = {}
    parent_of = {}
    top_level = []

    def visit(element, parent, path):
        tag = element.tag
        here = f"{path}/{tag}"
        if complete:
            complete_shape(element, root.tag, diagram, report, here)
            tag = element.tag
        elif "shape" in element.attrib:
            name = element.get("shape")
            known = diagram["shapes"].get(name) or next(
                (sh for sh in diagram["shapes"].values() if sh["name_fr"] == name), None)
            if known is None:
                report.error(f"{here}: unknown shape '{name}' (see: python violet.py shapes {diagram['key']})")
            else:
                tag = element.tag = known["tag"]
        if tag not in known_nodes:
            report.error(f"{here}: <{tag}> is not an element of {diagram['name_en']} (known: {', '.join(sorted(known_nodes))})")
        if element.find("location") is None:
            if complete:
                insert_after(element, ET.Element("location", {"x": "0.0", "y": "0.0"}), ("children",))
                report.warn(f"{here}: no <location>, put at 0,0")
            else:
                report.error(f"{here}: no <location x=.. y=..>")
        id_el = element.find("id")
        if id_el is None or not id_el.get("value"):
            if complete:
                if id_el is None:
                    id_el = ET.Element("id")
                    insert_after(element, id_el, ("location", "children"))
                id_el.set("value", new_id())
                report.fix(f"{here}: id added")
            else:
                report.error(f"{here}: no <id value=..>")
        if id_el is not None and id_el.get("value"):
            value = id_el.get("value")
            label = text_of(element)
            here = f"{here}[{value}{' ' + repr(label) if label else ''}]"
            if value in ids:
                report.error(f"{here}: id '{value}' used twice")
            ids[value] = element
            parent_of[value] = parent
        if complete:
            normalize_texts(element, diagram, False, report, here)
        check_common_fields(element, here, report)
        if tag == "shapeNode" and element.find("definition") is None and "shape" not in element.attrib:
            report.error(f"{here}: a shapeNode needs its <definition> (write shape=\"Name\" and use 'build', or copy it from the references)")
        if tag == "entityNode":
            check_columns(element, here, report)
        children = element.find("children")
        if children is not None:
            allowed = set(diagram["children"].get(tag, []))
            for child in children:
                if child.tag not in allowed:
                    report.error(f"{here}: <{child.tag}> can't be a child of <{tag}> (allowed: {', '.join(sorted(allowed)) or 'none'})")
                visit(child, element, here + "/children")
        if parent is None:
            top_level.append(element)

    for element in nodes_el:
        visit(element, None, "nodes")
    for element in top_level:
        if element.tag == "activationBarNode":
            report.error("activationBarNode must be inside the <children> of a lifeline (or of another bar)")
        if element.tag == "fieldNode":
            report.error("fieldNode must be inside the <children> of an objectNode")

    # ---------- edges
    sequence_calls = {}
    created = set()
    for index, edge in enumerate(edges_el):
        here = f"edges/{edge.tag}#{index + 1}"
        if edge.tag not in diagram["edges"]:
            report.error(f"{here}: <{edge.tag}> is not a link of {diagram['name_en']} (known: {', '.join(sorted(diagram['edges']))})")
        start_ref = edge.find("startNode")
        end_ref = edge.find("endNode")
        if start_ref is None or end_ref is None:
            report.error(f"{here}: needs <startNode id=../> and <endNode id=../>")
            continue
        s_id, t_id = start_ref.get("id"), end_ref.get("id")
        if len(start_ref) or len(end_ref):
            report.error(f"{here}: <startNode>/<endNode> must be empty references: <startNode id=\"...\"/>")
        s, t = ids.get(s_id), ids.get(t_id)
        if s is None:
            report.error(f"{here}: startNode id '{s_id}' names no element")
        if t is None:
            report.error(f"{here}: endNode id '{t_id}' names no element")
        id_el = edge.find("id")
        if id_el is None or not id_el.get("value"):
            if complete:
                if id_el is None:
                    id_el = ET.Element("id")
                    insert_after(edge, id_el, ("startNode", "endNode", "startLocation", "endLocation"))
                id_el.set("value", new_id())
            else:
                report.warn(f"{here}: no <id value=..> (Violet gives one when it saves)")
        elif id_el.get("value") in ids:
            report.error(f"{here}: id '{id_el.get('value')}' already names an element")
        if complete:
            normalize_texts(edge, diagram, True, report, here)
        check_common_fields(edge, here, report)
        if edge.tag == "genericEdge":
            missing = [p for p in ("lineStyle", "bentStyle") if edge.find(p) is None]
            if missing:
                report.warn(f"{here}: genericEdge without {' and '.join('<' + m + '>' for m in missing)}: Violet then draws it "
                            "DOTTED and STRAIGHT (the old note link). Write the full preset of the tool you mean "
                            "(Line: lineStyle SOLID, angleStyle RAW, arrows NONE, bentStyle AUTO; see references/common.md)")
        if s is None or t is None:
            continue
        here = f"{here} ({describe(s)} -> {describe(t)})"
        if not (root.tag == "sequenceDiagramGraph" and edge.tag == "returnEdge"):
            check_rule(edge, s, t, s_id == t_id, diagram, report, here)
        if root.tag == "sequenceDiagramGraph":
            check_sequence_edge(edge, s, t, s_id, t_id, parent_of, sequence_calls, created, report, here)
        if root.tag == "processDiagramGraph":
            check_bpmn_edge(edge, s, t, top_level, diagram, report, here)
        for prop in ("startLocation", "endLocation"):
            loc = edge.find(prop)
            if loc is not None and (loc.get("x") is None or loc.get("y") is None):
                report.error(f"{here}: <{prop}> needs x and y")

    if root.tag == "sequenceDiagramGraph":
        for bar_id, callers in sequence_calls.items():
            if len(callers) > 1:
                report.error(f"activation bar '{bar_id}' is called {len(callers)} times: a bar is called once (one call = one new bar)")

    check_overlaps(top_level, diagram, report)


def text_of(element):
    for prop in ("name", "text", "title", "signal"):
        child = element.find(prop)
        if child is not None:
            inner = child.find("text")
            value = inner.text if inner is not None else child.text
            if value:
                plain = re.sub(r"<[^>]+>", " ", html.unescape(value))
                plain = " ".join(plain.split())
                return plain[:40]
    return ""


def describe(element):
    label = text_of(element)
    return f"{element.tag}{' ' + repr(label) if label else ''}"


def check_common_fields(element, here, report):
    for child in element:
        if child.tag in ENUMS:
            value = child.get("name")
            if value not in ENUMS[child.tag]:
                report.error(f"{here}: <{child.tag} name=\"{value}\"/> must be one of {', '.join(sorted(ENUMS[child.tag]))}")
        elif child.tag in ("backgroundColor", "borderColor", "textColor"):
            for channel in ("red", "green", "blue", "alpha"):
                value = child.get(channel, "255" if channel == "alpha" else None)
                if value is None or not value.isdigit() or not 0 <= int(value) <= 255:
                    report.error(f"{here}: <{child.tag}> needs red, green, blue (and alpha) between 0 and 255")
                    break
        elif child.tag == "borderWidth":
            if not (child.text or "").strip().isdigit() or not 1 <= int(child.text.strip()) <= 10:
                report.error(f"{here}: <borderWidth> is a whole number from 1 to 10")
        elif child.tag in ("location", "startLocation", "endLocation"):
            for axis in ("x", "y"):
                try:
                    float(child.get(axis))
                except (TypeError, ValueError):
                    report.error(f"{here}: <{child.tag}> needs numeric x and y")
                    break


def check_columns(element, here, report):
    columns = (element.findtext("columns") or "").strip()
    if not columns:
        return
    seen = set()
    for item in re.split(r"(?<!%);", columns):
        parts = re.split(r"(?<!%)\|", item)
        if len(parts) != 4:
            report.error(f"{here}: column '{item}' must be id|name|type|flags")
            continue
        if parts[0] in seen:
            report.error(f"{here}: column id '{parts[0]}' used twice in the table")
        seen.add(parts[0])
        if not set(parts[3]) <= set("PFNU"):
            report.error(f"{here}: column '{item}': flags are among P F N U")


def check_rule(edge, s, t, is_self, diagram, report, here):
    if s.tag in NEVER_LINKED or t.tag in NEVER_LINKED:
        report.error(f"{here}: markers and free lines are never linked")
        return
    if edge.tag == "genericEdge":
        if diagram is CATALOG["diagrams"].get("sequenceDiagramGraph") and {s.tag, t.tag} & {"lifelineNode", "userLifelineNode", "activationBarNode"} \
                and {s.tag, t.tag} <= {"lifelineNode", "userLifelineNode", "activationBarNode"}:
            report.error(f"{here}: lifelines and bars are never joined by a generic link: use callEdge / returnEdge")
        return
    if s.tag in GENERIC_ONLY or t.tag in GENERIC_ONLY:
        report.error(f"{here}: grouping areas and free texts only take generic links (genericEdge)")
        return
    allowed = set()
    for rule in diagram["rules"]:
        if rule["s"] == s.tag and rule["t"] == t.tag and rule["self"] == is_self:
            allowed |= set(rule["e"])
    if is_self and not allowed:
        for rule in diagram["rules"]:
            if rule["s"] == s.tag and rule["t"] == t.tag:
                allowed |= set(rule["e"])
    if edge.tag not in allowed:
        options = ", ".join(sorted(allowed - {"genericEdge"})) or "only genericEdge"
        report.error(f"{here}: <{edge.tag}> is not allowed from <{s.tag}> to <{t.tag}> (allowed: {options}). "
                     "Check the direction: the arrow head is drawn at the END node.")


def check_sequence_edge(edge, s, t, s_id, t_id, parent_of, calls, created, report, here):
    if edge.tag == "callEdge":
        if s.tag != "activationBarNode":
            report.error(f"{here}: a call starts from an activation bar")
        if t.tag == "activationBarNode":
            calls.setdefault(t_id, []).append(s_id)
            if parent_of.get(t_id) is s:
                pass  # self call: nested bar
        elif t.tag in ("lifelineNode", "userLifelineNode"):
            if t_id in created:
                report.error(f"{here}: lifeline '{t_id}' created twice")
            created.add(t_id)
    elif edge.tag == "returnEdge":
        if s.tag != "activationBarNode" or t.tag != "activationBarNode":
            report.error(f"{here}: a return goes from the called bar back to its caller bar")
        elif s_id not in calls or t_id not in calls.get(s_id, []):
            report.warn(f"{here}: no callEdge from '{t_id}' to '{s_id}' was written before this return; "
                        "write the call first, then its return (from the callee bar to the caller bar)")


def center_of(element, diagram):
    loc = element.find("location")
    x, y = (number(loc.get("x")), number(loc.get("y"))) if loc is not None else (0.0, 0.0)
    w, h = node_size(element, diagram)
    return x + w / 2, y + h / 2


def check_bpmn_edge(edge, s, t, top_level, diagram, report, here):
    if edge.tag == "processSequenceFlowEdge" and t.tag == "processStartEventNode":
        report.error(f"{here}: nothing flows into a start event")
    if edge.tag == "processMessageFlowEdge" and t.tag == "processEndEventNode":
        report.error(f"{here}: no message reaches an end event")
    pools = [n for n in top_level if n.tag == "processPoolNode"]
    if not pools:
        return

    def pool_of(node):
        cx, cy = center_of(node, diagram)
        best = None
        for pool in pools:
            loc = pool.find("location")
            px, py = number(loc.get("x")), number(loc.get("y"))
            pw, ph = node_size(pool, diagram)
            if px <= cx <= px + pw and py <= cy <= py + ph and (best is None or pw * ph < best[1]):
                best = (pool, pw * ph)
        return best[0] if best else None

    same = pool_of(s) is pool_of(t)
    if edge.tag == "processSequenceFlowEdge" and not same:
        report.warn(f"{here}: a sequence flow between two participants (pools): BPMN uses a message flow there")
    if edge.tag == "processMessageFlowEdge" and same:
        report.warn(f"{here}: a message flow inside one participant (pool): BPMN uses a sequence flow there")


def check_overlaps(top_level, diagram, report):
    if diagram["key"] == "floorplan":
        return  # openings lie upon walls, furniture upon rooms: overlapping is the rule there
    boxes = []
    for element in top_level:
        if element.tag in CONTAINERS or element.tag in NEVER_LINKED or element.tag in ("freeTextNode", "noteNode"):
            continue
        definition = element.findtext("definition") or ""
        if "background: yes" in definition or "fond: oui" in definition or element.tag == "rackNode":
            continue
        loc = element.find("location")
        if loc is None:
            continue
        x, y = number(loc.get("x")), number(loc.get("y"))
        w, h = node_size(element, diagram)
        boxes.append((x, y, w, h, element))
    for i in range(len(boxes)):
        for j in range(i + 1, len(boxes)):
            a, b = boxes[i], boxes[j]
            overlap_w = min(a[0] + a[2], b[0] + b[2]) - max(a[0], b[0])
            overlap_h = min(a[1] + a[3], b[1] + b[3]) - max(a[1], b[1])
            if overlap_w > 4 and overlap_h > 4:
                report.warn(f"{describe(a[4])} and {describe(b[4])} overlap (sizes are approximate: "
                            "leave room, elements grow with their texts)")


# ---------------------------------------------------------------- output

def to_xml(root):
    ET.indent(root, "  ")
    return ET.tostring(root, encoding="unicode")


def jar_version():
    """The version of the embedded jar, as Violet writes it in its files, or None without jar"""
    try:
        with zipfile.ZipFile(VIOLET_JAR) as jar:
            text = jar.read("properties/OtherStrings.properties").decode("latin-1")
    except (OSError, KeyError, zipfile.BadZipFile):
        return None
    match = re.search(r"^app\.version\.number\s*[=:]\s*(\S+)", text, re.M)
    return match.group(1) if match else None


def violet_version():
    """The version written in the files: the embedded jar's, else the one of the Violet that gave this skill (catalog.json); a
    skill taken from Violet's sources, where it is still a mark, writes the version of a development build."""
    version = jar_version() or str(CATALOG.get("version", "")).strip()
    return "0.0.0" if not version or version.startswith("@") else version


def write_with_violet(xml, output):
    """Has the embedded Violet write the file, pictures included. Returns None once written, else why it couldn't."""
    if not VIOLET_JAR.is_file():
        return "Violet's jar is not in this skill (assets/violetumleditor.jar: download the skill from Violet)"
    java = shutil.which("java")
    if not java:
        return "Java is not installed where this script runs"
    with tempfile.TemporaryDirectory() as folder:
        source = Path(folder) / "diagram.xml"
        written = Path(folder) / "diagram.violet.html"
        source.write_text(xml, encoding="utf-8")
        try:
            run = subprocess.run([java, "-Djava.awt.headless=true", "-jar", str(VIOLET_JAR), "-writeDiagram", str(source),
                                  str(written)], capture_output=True, text=True, timeout=JAVA_TIMEOUT_SECONDS)
        except subprocess.TimeoutExpired:
            return f"Violet took more than {JAVA_TIMEOUT_SECONDS} s"
        except OSError as error:
            return f"Java could not be run ({error})"
        if run.returncode != 0 or not written.is_file():
            lines = [line for line in (run.stderr or run.stdout or "").splitlines() if line.strip()]
            # Java older than 17 says so in an UnsupportedClassVersionError
            return "Violet could not write it: " + (lines[-1].strip() if lines else f"exit code {run.returncode}")
        shutil.copyfile(written, output)
    return None


# Shown in place of the pictures when Violet couldn't draw them here
PLACEHOLDER = (
    "data:image/svg+xml;charset=utf-8,"
    + "%3Csvg xmlns='http://www.w3.org/2000/svg' width='560' height='150' viewBox='0 0 560 150'%3E"
    + "%3Crect x='1' y='1' width='558' height='148' rx='12' fill='%23ffffff' stroke='%236C4EBE' stroke-dasharray='6 4'/%3E"
    + "%3Ctext x='280' y='62' font-family='sans-serif' font-size='17' text-anchor='middle' fill='%23333333'%3E"
    + "This diagram has no picture yet%3C/text%3E"
    + "%3Ctext x='280' y='92' font-family='sans-serif' font-size='13' text-anchor='middle' fill='%23666666'%3E"
    + "Open it in Violet (button Edit online, or the desktop app): it is drawn there,%3C/text%3E"
    + "%3Ctext x='280' y='112' font-family='sans-serif' font-size='13' text-anchor='middle' fill='%23666666'%3E"
    + "and saving it adds this preview.%3C/text%3E%3C/svg%3E"
)


def wrap(xml, version):
    """The page Violet writes around the XML, with the placeholder in place of the pictures"""
    page = TEMPLATE.read_text(encoding="utf-8")
    for key, value in (("${version}", version), ("${image}", PLACEHOLDER), ("${imageDark}", PLACEHOLDER),
                       ("${imageWidth}", "560"), ("${imageHeight}", "150")):
        page = page.replace(key, value)
    return page.replace("${content}", xml)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="command", required=True)
    b = sub.add_parser("build")
    b.add_argument("input")
    b.add_argument("-o", "--output", required=True)
    b.add_argument("--version", default=violet_version())
    b.add_argument("--force", action="store_true", help="write the file even with errors")
    b.add_argument("--no-picture", action="store_true", help="don't run Violet: placeholder instead of the pictures")
    c = sub.add_parser("check")
    c.add_argument("input")
    e = sub.add_parser("extract")
    e.add_argument("input")
    s = sub.add_parser("shapes")
    s.add_argument("diagram")
    s1 = sub.add_parser("shape")
    s1.add_argument("diagram")
    s1.add_argument("name")
    sub.add_parser("types")
    args = parser.parse_args()

    if args.command == "types":
        for root, d in CATALOG["diagrams"].items():
            print(f"{d['key']:15} <{root}>  {d['name_en']} / {d['name_fr']}  (File > New > {d['menu_en']})")
        return
    if args.command == "shapes":
        root, d = find_diagram(args.diagram)
        for name, shape in d["shapes"].items():
            pins = len(shape["pins"])
            print(f"{name} / {shape['name_fr']}  {shape['w']:g}x{shape['h']:g}  zones={','.join(shape['zones']) or '-'}  pins={pins}")
        return
    if args.command == "shape":
        root, d = find_diagram(args.diagram)
        shape = d["shapes"].get(args.name)
        if shape is None:
            raise SystemExit(f"No shape '{args.name}' in {d['name_en']}")
        element = ET.Element(shape["tag"], {"shape": args.name})
        ET.SubElement(element, "location", {"x": "0.0", "y": "0.0"})
        ET.SubElement(element, "id", {"value": "ID"})
        report = Report()
        complete_shape(element, root, d, report, "shape")
        print(to_xml(element))
        return
    if args.command == "extract":
        print(read_content(args.input))
        return

    xml = read_content(args.input)
    try:
        root = ET.fromstring(xml)
    except ET.ParseError as error:
        raise SystemExit(f"{args.input}: the XML is not well formed: {error}")
    report = Report()
    check(root, report, complete=(args.command == "build"))
    report.print()
    if args.command == "check":
        sys.exit(1 if report.errors else 0)
    if report.errors and not args.force:
        raise SystemExit("Not written: fix the errors (or --force)")
    output = Path(args.output)
    if not output.name.endswith(".violet.html"):
        output = output.with_name(output.name + ".violet.html") if not output.suffix else output.with_suffix(".violet.html")
    xml = to_xml(root)
    if "]]>" in xml:
        raise SystemExit("The diagram contains ']]>', which would end the CDATA section: change that text")
    reason = "--no-picture given" if args.no_picture else write_with_violet(xml, output)
    if reason is None:
        print(f"Written by Violet {violet_version()}, pictures included: {output}")
        return
    output.write_text(wrap(xml, args.version), encoding="utf-8", newline="\n")
    print(f"Written: {output}")
    print(f"WARNING: the file has no picture of the diagram ({reason}). It shows a 'no picture yet' placeholder: tell the "
          "user to open it in Violet (desktop: File > Open; online: File > Import from > This device > Diagram file; or the "
          "file's Edit online button), which draws it and adds the picture when it saves the file.")


if __name__ == "__main__":
    main()
