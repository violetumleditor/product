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
import math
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

def check_building(root, report, complete):
    """A house plan: a sheet per level, one for the roofs, the section and the facades, each with its own nodes and edges."""
    ids = {}
    sheets = []
    for sheet in root.find("levels") if root.find("levels") is not None else ():
        if sheet.tag != "planLevel":
            report.error(f"<levels> holds <planLevel> elements, not <{sheet.tag}>")
            continue
        sheets.append(sheet)
    if root.find("section") is not None and root.find("section").find("nodes") is not None:
        sheets.append(root.find("section"))
    for child in root:
        if child.tag not in ("levels", "basements", "roofs", "section", "facades", "site", "nodes", "edges", "resources"):
            report.error(f"unexpected <{child.tag}> under <{root.tag}>")
    levels = root.find("levels")
    if levels is None or len(levels) == 0:
        report.error("<levels> without any <planLevel>")
        return
    if root.find("nodes") is not None and len(root.find("nodes")):
        report.error("with <levels>, every element goes into the <nodes> of its <planLevel>, not under the root")
    basements = root.findtext("basements")
    if basements is not None and not (basements.strip().isdigit() and int(basements) < len(levels)):
        report.error("<basements> is the number of levels below the ground floor: less than the number of levels")
    for sheet in sheets:
        check(root, report, complete, sheet, ids)
    check_roofs(root, report, complete, ids)
    check_site(root, report, complete, ids)
    check_house(root, report)


def check_house(root, report):
    """What must hold together in a house: nothing lies upon furniture, doors stay free, windows suit the kitchen and
    line up on the facades, no roof cuts a door or a window"""
    levels = root.find("levels")
    sheets = list(levels) if levels is not None else [root]
    for sheet in sheets:
        check_furniture(sheet, report)
        check_kitchen_windows(sheet, report)
    check_facades(sheets, report)
    check_openings_under_roofs(root, sheets, report)


# Width and depth of the furniture written without its own (cm), and how far its chairs come out: behind it, before it
FURNITURE = {"TABLE": (160, 90, 32, 32), "SOFA": (210, 95, 0, 0), "BED": (140, 200, 0, 0), "STORAGE": (150, 60, 0, 0),
             "DESK": (140, 70, 0, 26), "TELEVISION": (160, 45, 0, 0), "FIREPLACE": (100, 60, 0, 0), "KITCHEN": (300, 60, 0, 0),
             "ISLAND": (180, 90, 0, 32), "WASHING_MACHINE": (60, 60, 0, 0), "BATHTUB": (170, 75, 0, 0), "SHOWER": (120, 90, 0, 0),
             "TOILET": (40, 70, 0, 0), "WASHBASIN": (80, 50, 0, 0), "CAR": (180, 450, 0, 0), "TREE": (300, 300, 0, 0),
             "POOL": (800, 400, 0, 0)}
DOORS = ("ENTRY_DOOR", "INTERIOR_DOOR", "DOORWAY", "FRENCH_WINDOW", "SLIDING_BAY")
FREE_BEFORE_A_DOOR = 60
FREE_BEFORE_A_WINDOW = 40


def enum_of(element, prop, default=""):
    child = element.find(prop)
    return child.get("name", default) if child is not None else default


def house_name(element):
    id_el = element.find("id")
    kind = enum_of(element, "kind", "TABLE" if element.tag == "furnitureNode" else "")
    return f"{element.tag}{' ' + kind if kind else ''}[{id_el.get('value') if id_el is not None else '?'}]"


def furniture_shapes(element):
    """The rectangles it covers on the plan, chairs included, each as its four corners"""
    kind = enum_of(element, "kind", "TABLE")
    style = enum_of(element, "style")
    w, d, behind, before = ((120, 60, 0, 0) if element.tag == "closetNode" else (20, 20, 0, 0) if element.tag == "postNode"
                            else FURNITURE.get(kind, (100, 60, 0, 0)))
    beside = 0
    if style == "ROUND":
        w, d, beside = 120, 120, 32
    elif style in ("SHRUB", "HEDGE"):
        w, d = (120, 120) if style == "SHRUB" else (600, 80)
    elif style in ("CORNER_LEFT", "CORNER_RIGHT", "U_SHAPED"):
        d = 170 if kind == "SOFA" else 210
    elif style in ("CHEST", "BOOKCASE"):
        d = 50 if style == "CHEST" else 35
    w, d = number(element.findtext("width"), w), number(element.findtext("depth"), d)
    if element.findtext("seats") == "0":
        behind = before = beside = 0
    boxes = [(-w / 2 - beside, -behind, w / 2 + beside, d + before)]
    arm = 95 if kind == "SOFA" else 60
    if style in ("CORNER_LEFT", "CORNER_RIGHT", "U_SHAPED") and d > arm:
        boxes = [(-w / 2, 0, w / 2, arm)]
        if style != "CORNER_RIGHT":
            boxes.append((-w / 2, 0, -w / 2 + arm, d))
        if style != "CORNER_LEFT":
            boxes.append((w / 2 - arm, 0, w / 2, d))
    location = element.find("location")
    x, y = (number(location.get("x")), number(location.get("y"))) if location is not None else (0, 0)
    angle = math.radians(number(element.findtext("angle")))
    cos, sin = math.cos(angle), math.sin(angle)
    return [[(x + px * cos - py * sin, y + px * sin + py * cos) for px, py in ((x1, y1), (x2, y1), (x2, y2), (x1, y2))]
            for x1, y1, x2, y2 in boxes]


def overlap(a, b, tolerance=2):
    """Do two convex shapes lie upon each other by more than a few cm?"""
    for shape in (a, b):
        for i in range(len(shape)):
            (x1, y1), (x2, y2) = shape[i], shape[(i + 1) % len(shape)]
            length = math.hypot(x2 - x1, y2 - y1)
            if length < 1e-6:
                continue
            nx, ny = (y2 - y1) / length, (x1 - x2) / length
            pa = [px * nx + py * ny for px, py in a]
            pb = [px * nx + py * ny for px, py in b]
            if min(max(pa), max(pb)) - max(min(pa), min(pb)) <= tolerance:
                return False
    return True


class HouseWall:
    """The line a wall was drawn on, and its faces along the normal at the right of its way"""

    def __init__(self, element):
        location = element.find("location")
        x, y = (number(location.get("x")), number(location.get("y"))) if location is not None else (0, 0)
        self.x, self.y = x + number(element.findtext("startX")), y + number(element.findtext("startY"))
        dx, dy = x + number(element.findtext("endX")) - self.x, y + number(element.findtext("endY")) - self.y
        self.length = math.hypot(dx, dy)
        self.dx, self.dy = (dx / self.length, dy / self.length) if self.length else (1, 0)
        kind = enum_of(element, "kind", "EXTERIOR")
        partition = {"THICK": 10, "INSULATED": 14}.get(enum_of(element, "partition"), 7)
        t = number(element.findtext("blockThickness"), partition if kind == "PARTITION" else 20)
        if kind == "EXTERIOR":
            t += number(element.findtext("insulationThickness"), 12)
            self.faces = (-t, 0) if element.findtext("reversed") == "true" else (0, t)
        else:
            insulation = number(element.findtext("insulationThickness")) if kind == "INTERIOR" else 0
            is_reversed = element.findtext("reversed") == "true"
            self.faces = (-t / 2 - (insulation if is_reversed else 0), t / 2 + (0 if is_reversed else insulation))
        self.is_exterior = kind == "EXTERIOR"
        self.openings = [o for o in (element.find("children") if element.find("children") is not None else ()) if o.tag == "openingNode"]

    def at(self, along, across=0):
        return self.x + self.dx * along - self.dy * across, self.y + self.dy * along + self.dx * across

    def part(self, start, end, around=0):
        near, far = self.faces[0] - around, self.faces[1] + around
        return [self.at(start, near), self.at(end, near), self.at(end, far), self.at(start, far)]


def house_nodes(sheet, *tags):
    nodes = sheet.find("nodes")
    return [n for n in (nodes if nodes is not None else ()) if n.tag in tags]


def check_furniture(sheet, report):
    pieces = [(n, furniture_shapes(n)) for n in house_nodes(sheet, "furnitureNode", "closetNode", "postNode")]
    walls = [(w, HouseWall(w)) for w in house_nodes(sheet, "wallNode")]

    def touches(shapes, others):
        return any(overlap(a, b) for a in shapes for b in others)

    for i, (piece, shapes) in enumerate(pieces):
        name = house_name(piece)
        for other, other_shapes in pieces[i + 1:]:
            if touches(shapes, other_shapes):
                message = f"{name} and {house_name(other)} lie upon each other (chairs included): move one, or take a smaller one"
                is_plant = "TREE" in (enum_of(piece, "kind"), enum_of(other, "kind"))  # it may spread over a table or a car
                (report.warn if is_plant else report.error)(message)
        is_tall = piece.tag == "closetNode" or enum_of(piece, "kind") == "STORAGE" and enum_of(piece, "style") != "CHEST"
        for element, wall in walls:
            if piece.tag != "postNode" and touches(shapes, [wall.part(0, wall.length)]):
                report.warn(f"{name} goes into {house_name(element)}: its back lies on the inside face of the wall (32 cm inside the "
                            "line of an exterior wall, 3.5 cm beside the line of a partition)")
            for opening in wall.openings:
                kind = enum_of(opening, "kind", "WINDOW")
                start = number(opening.findtext("offset"))
                end = start + number(opening.findtext("width"))
                if kind in DOORS and touches(shapes, [wall.part(start, end, 0 if piece.tag == "postNode" else FREE_BEFORE_A_DOOR)]):
                    report.warn(f"{name} stands in the way of {house_name(opening)}: leave {FREE_BEFORE_A_DOOR} cm free at least on both "
                                "sides of a door, and the room its leaf takes")
                if kind in ("WINDOW", "PORTHOLE", "HOPPER") and is_tall and touches(shapes, [wall.part(start, end, FREE_BEFORE_A_WINDOW)]):
                    report.warn(f"{name} stands before {house_name(opening)}: no wardrobe, bookcase nor cupboard before a window")


KITCHEN_REACH = 15  # how far from the wall a kitchen still stands against it
WORKTOP_HEIGHT = 90
REFRIGERATOR = 60


def along_wall(wall, shape):
    """From where to where a shape goes along a wall, and how near to it and far from it, across"""
    along = [(x - wall.x) * wall.dx + (y - wall.y) * wall.dy for x, y in shape]
    across = [(y - wall.y) * wall.dx - (x - wall.x) * wall.dy for x, y in shape]
    return min(along), max(along), min(across), max(across)


def check_kitchen_windows(sheet, report):
    """A window lies wholly above the worktop or wholly beside it, and never behind the refrigerator"""
    kitchens = [k for k in house_nodes(sheet, "furnitureNode") if enum_of(k, "kind") == "KITCHEN"]
    for element in house_nodes(sheet, "wallNode") if kitchens else ():
        wall = HouseWall(element)
        tops, cold = [], []
        for kitchen in kitchens:
            shapes = furniture_shapes(kitchen)
            for i, shape in enumerate(shapes):
                start, end, near, far = along_wall(wall, shape)
                if near > wall.faces[1] + KITCHEN_REACH or far < wall.faces[0] - KITCHEN_REACH or end < 0 or start > wall.length:
                    continue
                tops.append((start, end))
                (x1, y1), (x2, y2), (x3, y3), (x4, y4) = shape
                width = math.hypot(x2 - x1, y2 - y1)
                if len(shapes) == 1 and width >= 230:
                    part = REFRIGERATOR / width
                    fridge = [(x1, y1), (x1 + (x2 - x1) * part, y1 + (y2 - y1) * part),
                              (x4 + (x3 - x4) * part, y4 + (y3 - y4) * part), (x4, y4)]
                    cold.append(along_wall(wall, fridge)[:2])
        for opening in wall.openings if tops else ():
            if enum_of(opening, "kind", "WINDOW") not in ("WINDOW", "PORTHOLE", "HOPPER"):
                continue
            start = number(opening.findtext("offset"))
            width = number(opening.findtext("width"), 60)
            height = number(opening.findtext("height"), width)
            end = start + width
            covered, reached = 0, start
            for a, b in sorted(tops):
                covered += max(0, min(b, end) - max(a, reached))
                reached = max(reached, min(b, end))
            name = f"{house_name(opening)} in {house_name(element)}"
            if 5 < covered < width - 5:
                report.warn(f"{name} is partly above the kitchen worktop ({covered:.0f} cm of {width:.0f}) and partly beside it: put it wholly "
                            "above the worktop, at best above the sink, or wholly beside the kitchen")
            elif covered > 5 and number(opening.findtext("sill"), max(0, 215 - height)) < WORKTOP_HEIGHT:
                report.warn(f"{name} goes below the kitchen worktop: its <sill> is 100 or more there, with a smaller <height>")
            if any(min(b, end) - max(a, start) > 5 for a, b in cold):
                report.warn(f"{name} is behind the refrigerator, the first {REFRIGERATOR} cm of the kitchen (its left end, facing the wall): "
                            "move the window or the kitchen")


NEARLY_IN_LINE = 40


def check_facades(sheets, report):
    """Openings of two storeys standing on each other that are nearly in line, but not quite, look like a mistake"""
    levels = [[(house_name(w), HouseWall(w)) for w in house_nodes(s, "wallNode") if enum_of(w, "kind", "EXTERIOR") == "EXTERIOR"]
              for s in sheets]
    for lower, upper in zip(levels, levels[1:]):
        for upper_name, wall in upper:
            below = []
            for lower_name, other in lower:
                start, end, near, far = along_wall(wall, [other.at(0), other.at(other.length)])
                if near < -5 or far > 5 or end < 0 or start > wall.length:
                    continue  # not the same facade
                for o in other.openings:
                    offset = number(o.findtext("offset"))
                    a, b, _, _ = along_wall(wall, [other.at(offset), other.at(offset + number(o.findtext("width"), 60))])
                    below.append((a, b, f"{house_name(o)} in {lower_name}"))
            for opening in wall.openings:
                start = number(opening.findtext("offset"))
                end = start + number(opening.findtext("width"), 60)
                gaps = [(min(abs(start + end - a - b) / 2, abs(start - a), abs(end - b)), (a + b - start - end) / 2, name) for a, b, name in below]
                gap, shift, name = min(gaps, default=(0, 0, ""))
                if 2 < gap and abs(shift) <= NEARLY_IN_LINE:
                    report.warn(f"{house_name(opening)} in {upper_name} is nearly in line with {name} below it, but not quite: "
                                f"add {shift:.0f} to its <offset> to center it on it, if the rooms allow it")


def structure_height(level):
    return number(level.findtext("ceilingHeight"), 250) + number(level.findtext("technicalSpace"))


class HouseRoof:
    """The underside of a simple roof (neither turned nor a mansard), above the floor of its level"""

    def __init__(self, element, levels, attic, basements):
        location = element.find("location")
        x, y = (number(location.get("x")), number(location.get("y"))) if location is not None else (0, 0)
        try:
            self.corners = [(x + float(px), y + float(py)) for px, py in
                            (pair.split(",") for pair in (element.findtext("outline") or "0,0 1000,0 1000,800 0,800").split())]
        except ValueError:
            self.corners = []
        self.sides = (element.findtext("sides") or "").split()
        self.level = self.find_level(element, levels, attic, basements)
        self.start = number(element.findtext("start"), structure_height(levels[self.level]))
        self.is_known = (len(self.sides) == len(self.corners) > 2 and all(ROOF_SIDE_RE.fullmatch(s) for s in self.sides)
                         and element.find("breakHeight") is None and element.find("upperPitch") is None
                         and not number(element.findtext("turn")))

    def find_level(self, element, levels, attic, basements):
        """The highest level, rooms under the roof aside, whose walls lie around its middle"""
        carriers = [i for i in range(len(levels)) if i != attic]
        wanted = element.findtext("level")
        if wanted is not None and int(number(wanted)) + basements in carriers:
            return int(number(wanted)) + basements
        if self.corners:
            x, y = (sum(c[i] for c in self.corners) / len(self.corners) for i in (0, 1))
            for i in reversed(carriers):
                points = [p for w in map(HouseWall, house_nodes(levels[i], "wallNode")) for p in (w.at(0), w.at(w.length))]
                if points and min(p[0] for p in points) <= x <= max(p[0] for p in points) \
                        and min(p[1] for p in points) <= y <= max(p[1] for p in points):
                    return i
        return carriers[-1] if carriers else 0

    def underside(self, point):
        """Its height at a point of the plan, None if it doesn't cover it"""
        lowest = math.inf
        for i, side in enumerate(self.sides):
            (x1, y1), (x2, y2) = self.corners[i], self.corners[(i + 1) % len(self.corners)]
            length = math.hypot(x2 - x1, y2 - y1) or 1
            inside = ((x2 - x1) * (point[1] - y1) - (y2 - y1) * (point[0] - x1)) / length
            if inside < -1:
                return None
            values = side.split(":")
            if values[0] == "s":
                start = float(values[3]) if len(values) > 3 else self.start
                pitch = float(values[1]) / 100
                lowest = min(lowest, start + inside * pitch - ROOF_GAP * math.hypot(1, pitch))
        return self.start - ROOF_GAP if lowest == math.inf else lowest


ROOF_THICKNESS = 25
ROOF_GAP = 12  # what Violet keeps between the head of an opening and the roof, across it


def head_points(opening, width, height):
    """Points of its outline, from its first side and its bottom, that a roof meets first"""
    kind, arch = enum_of(opening, "kind", "WINDOW"), enum_of(opening, "arch")
    steps = [i * math.pi / 8 for i in range(9)]
    if kind == "PORTHOLE":
        return [(width / 2 * (1 - math.cos(a)), width / 2 * (1 + math.sin(a))) for a in steps]
    if arch == "ROUND":
        return [(width / 2 * (1 - math.cos(a)), height - width / 2 * (1 - math.sin(a))) for a in steps]
    if arch == "LOW":
        low = height - number(opening.findtext("archHeight"), width * 0.15)
        return [(0, low), (width / 2, height), (width, low)]
    return [(0, height), (width / 2, height), (width, height)]


def check_window_above_roofs(root, levels, index, roofs, wall, element, report):
    """A window of a storey standing on a lower part of the house lies above the roof of that part"""
    outside = 2 if wall.faces[0] < 0 else -2
    for opening in wall.openings if wall.is_exterior else ():
        if opening.findtext("sill") is None or enum_of(opening, "kind", "WINDOW") not in ("WINDOW", "PORTHOLE", "HOPPER"):
            continue  # Violet places it above the roof by itself
        offset = number(opening.findtext("offset"))
        for roof in roofs:
            if roof.level >= index or not roof.is_known:
                continue
            floor = sum(structure_height(levels[i]) + number(levels[i + 1].findtext("floorThickness"), 20) for i in range(roof.level, index))
            tops = [roof.underside(wall.at(offset + along, outside)) for along in (0, number(opening.findtext("width")))]
            tops = [top + ROOF_THICKNESS + ROOF_GAP - floor for top in tops if top is not None]
            if tops and number(opening.findtext("sill")) < max(tops):
                report.warn(f"{house_name(opening)} in {house_name(element)} goes into the roof of the lower part of the house: leave its "
                            f"<sill> out, Violet places it above, or write {int(max(tops)) + 10} at least")


def check_openings_under_roofs(root, levels, report):
    sheet = root.find("roofs")
    if sheet is None or not levels:
        return
    attic = len(levels) - 1 if len(levels) > 1 and levels[-1].findtext("attic") == "true" else None
    roofs = [HouseRoof(r, levels, attic, int(number(root.findtext("basements")))) for r in house_nodes(sheet, "roofNode")]
    for index, level in enumerate(levels):
        for element in house_nodes(level, "wallNode"):
            wall = HouseWall(element)
            if index != attic:
                check_window_above_roofs(root, levels, index, roofs, wall, element, report)
            above = [r for r in roofs if r.level == index or index == attic and r.level == index - 1]
            if not above or not all(r.is_known for r in above):
                continue
            floor = structure_height(levels[index - 1]) + number(level.findtext("floorThickness"), 20) if above[0].level != index else 0
            for opening in wall.openings:
                if enum_of(opening, "arch") in ("SLOPED", "TRIANGLE"):
                    continue  # its head follows the roof
                is_round = enum_of(opening, "kind") == "PORTHOLE"
                width = number(opening.findtext("width"), 60 if is_round else 0)
                height = width if is_round else number(opening.findtext("height"))
                if not width or not height:
                    continue
                offset = number(opening.findtext("offset"))
                has_sill = enum_of(opening, "kind", "WINDOW") in ("WINDOW", "PORTHOLE", "HOPPER")
                room = math.inf  # the highest sill leaving it whole
                for along, up in head_points(opening, width, height):
                    heights = [u for u in (r.underside(wall.at(offset + along)) for r in above) if u is not None]
                    if heights:
                        room = min(room, max(heights) - floor - up)
                sill = number(opening.findtext("sill"), max(0, 215 - height)) if has_sill else 0
                if room < sill - 1:
                    how = f"write <sill>{int(room)}</sill> at most" if has_sill and room >= 0 else \
                        "there is no room for it at any height: a smaller one, nearer to the ridge, or a dormer or roof window"
                    report.warn(f"{house_name(opening)} in {house_name(element)} is cut by the roof: {how}")


ROOF_SIDE_RE = re.compile(r"[sg]:\d+:\d+(:\d+)?")


SITE_NODES = ("plotNode", "compassNode", "drivewayNode", "parkingNode", "fenceNode", "soakawayNode", "groundLevelNode")


def check_site(root, report, complete, ids):
    """The plot of land, on a sheet of its own: one plot around the whole house, one compass, nothing upon the walls"""
    sheet = root.find("site")
    if sheet is None:
        return
    check(root, report, complete, sheet, ids)
    for tag in ("plotNode", "compassNode"):
        if len(house_nodes(sheet, tag)) != 1:
            report.error(f"<site> needs one <{tag}>, it has {len(house_nodes(sheet, tag))}")
    plots = house_nodes(sheet, "plotNode")
    if len(plots) != 1:
        return
    location = plots[0].find("location")
    x, y = (number(location.get("x")), number(location.get("y"))) if location is not None else (0, 0)
    try:
        plot = [(x + float(px), y + float(py)) for px, py in (pair.split(",") for pair in (plots[0].findtext("outline") or "").split())]
    except ValueError:
        plot = []
    if len(plot) < 3:
        report.error('plotNode: <outline> gives its corners from its location, as "0,0 2000,0 2000,3000 0,3000"')
        return
    levels = root.find("levels")
    if levels is not None and len(levels):
        ground = levels[min(int(number(root.findtext("basements"))), len(levels) - 1)]
    else:
        ground = root
    walls = [HouseWall(w) for w in house_nodes(ground, "wallNode")]
    walls = [w for w in walls if w.is_exterior and w.length]
    if any(not is_inside(w.at(along), plot) for w in walls for along in (0, w.length)):
        report.warn("the house goes out of its plot: the plot lies at the same coordinates as the levels")
    for element in house_nodes(sheet, "parkingNode", "fenceNode", "soakawayNode", "furnitureNode"):
        shapes = site_shapes(element)
        if any(overlap(a, w.part(0, w.length)) for a in shapes for w in walls):
            report.warn(f"{house_name(element)} goes into a wall of the house: leave it beside")
        if any(not is_inside(point, plot) for a in shapes for point in a):
            report.warn(f"{house_name(element)} goes out of the plot")
    for element in house_nodes(sheet, "groundLevelNode"):
        location = element.find("location")
        if location is None or not is_inside((number(location.get("x")), number(location.get("y"))), plot):
            report.warn(f"{house_name(element)} lies out of the plot: the ground is only known inside")
        if element.findtext("height") is None:
            report.warn(f"{house_name(element)} has no <height>: it tells nothing")
        elif abs(number(element.findtext("height"))) > 1000:
            report.warn(f"{house_name(element)}: <height> is in cm from the ground around the house")


def site_shapes(element):
    depth = {"parkingNode": 500, "fenceNode": 20, "soakawayNode": 120}.get(element.tag)
    if depth is None:
        return furniture_shapes(element)
    if element.tag == "fenceNode":
        size = number(element.findtext("width"), 500)
    elif element.tag == "soakawayNode":
        size = number(element.findtext("count"), 1) * 120
    else:
        width = number(element.findtext("spaceWidth"), 330 if element.findtext("accessible") == "true" else 250)
        size = number(element.findtext("spaces"), 1) * width
    location = element.find("location")
    x, y = (number(location.get("x")), number(location.get("y"))) if location is not None else (0, 0)
    angle = math.radians(number(element.findtext("angle")))
    cos, sin = math.cos(angle), math.sin(angle)
    half = size / 2
    return [[(x + px * cos - py * sin, y + px * sin + py * cos) for px, py in ((-half, 0), (half, 0), (half, depth), (-half, depth))]]


def is_inside(point, polygon, tolerance=15):
    """Is a point in a polygon, or within a few cm of its sides?"""
    x, y = point
    inside = False
    for i, (x1, y1) in enumerate(polygon):
        x2, y2 = polygon[(i + 1) % len(polygon)]
        length = (x2 - x1) ** 2 + (y2 - y1) ** 2
        t = max(0, min(1, ((x - x1) * (x2 - x1) + (y - y1) * (y2 - y1)) / length)) if length else 0
        if math.hypot(x - x1 - t * (x2 - x1), y - y1 - t * (y2 - y1)) <= tolerance:
            return True
        if (y1 > y) != (y2 > y) and x < x1 + (y - y1) * (x2 - x1) / (y2 - y1):
            inside = not inside
    return inside


def check_roofs(root, report, complete, ids):
    """The roofs of a house plan, on a sheet of their own: corners clockwise, each pointing outside, one side per corner"""
    sheet = root.find("roofs")
    if sheet is None:
        return
    check(root, report, complete, sheet, ids)
    for element in sheet.find("nodes") if sheet.find("nodes") is not None else ():
        id_el = element.find("id")
        here = f"roofs/{element.tag}[{id_el.get('value') if id_el is not None else '?'}]"
        if element.tag != "roofNode":
            continue
        corners = []
        for pair in (element.findtext("outline") or "0,0 1000,0 1000,800 0,800").split():
            try:
                x, y = (float(v) for v in pair.split(","))
                corners.append((x, y))
            except ValueError:
                report.error(f"{here}: <outline> is 'x,y x,y ...' from the roof's location, not '{pair}'")
                return
        n = len(corners)
        for i in range(n):
            (ax, ay), (bx, by), (cx, cy) = corners[i], corners[(i + 1) % n], corners[(i + 2) % n]
            if n < 3 or (bx - ax) * (cy - by) - (by - ay) * (cx - bx) < -0.01:
                report.error(f"{here}: the corners of <outline> go clockwise on the screen and each points outside; "
                             "an L-shaped house takes two roofs, Violet cuts them along each other")
                break
        sides = (element.findtext("sides") or "").split()
        for side in sides:
            if not ROOF_SIDE_RE.fullmatch(side):
                report.error(f"{here}: side '{side}' isn't s:pitch:overhang[:start] (slope) nor g:pitch:overhang (gable)")
        if sides and len(sides) != n:
            report.error(f"{here}: {len(sides)} <sides> for {n} corners: one side per corner, from it to the next one")


def check(root, report, complete, sheet=None, ids=None):
    diagram = diagram_of(root.tag)
    if sheet is None and root.find("levels") is not None:
        check_building(root, report, complete)
        return
    holder = root if sheet is None else sheet
    nodes_el = holder.find("nodes")
    edges_el = holder.find("edges")
    if nodes_el is None:
        if complete:
            nodes_el = ET.Element("nodes")
            holder.insert(0, nodes_el)
            report.fix("missing <nodes> added")
        else:
            report.error("missing <nodes>")
            return
    if edges_el is None:
        if complete:
            edges_el = ET.Element("edges")
            holder.insert(list(holder).index(nodes_el) + 1, edges_el)
            report.fix("missing <edges> added")
        else:
            report.error("missing <edges>")
            return
    for child in root if sheet is None else ():
        if child.tag not in ("nodes", "edges", "resources") and not (child.tag in ("roofs", "section", "facades", "site") and diagram["key"] == "floorplan"):
            report.error(f"unexpected <{child.tag}> under <{root.tag}>")

    known_nodes = set(diagram["nodes"])
    ids = {} if ids is None else ids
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
        if element.tag in ("roofNode", "roofElementNode") and holder.tag != "roofs":
            report.error(f"{describe(element)}: roofs, roof windows, dormers and chimneys go into <roofs><nodes>, not on a level")
        if element.tag in SITE_NODES and holder.tag != "site":
            report.error(f"{describe(element)}: the plot, its compass, the driveway and the parking spaces go into <site><nodes>, not on a level")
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
    if sheet is None:
        check_roofs(root, report, complete, ids)
        if diagram["key"] == "floorplan":
            check_site(root, report, complete, ids)
            check_house(root, report)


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
        return  # openings lie upon walls, furniture upon rooms: see check_house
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
                       ("${imageWidth}", "560"), ("${imageHeight}", "150"), ("${views}", "")):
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
