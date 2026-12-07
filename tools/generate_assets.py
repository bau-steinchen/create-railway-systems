#!/usr/bin/env python3
"""Generates blockstates, models, placeholder textures, loot tables and tags of the signals.

Run from the project directory:  python tools/generate_assets.py
                                    python tools/generate_assets.py --templates
Needs Pillow (pip install pillow) for the textures.

Custom signal heads from Blockbench (Java Block/Item Model) live in tools/models/<block>.json
and replace the built-in geometry; the script adds lamps, mast/brackets and overlay indicators.
--templates writes the built-in models as a starting point to tools/models/templates/.
Naming rules: see README, section "Custom models with Blockbench".
"""
import copy
import json
import math
import os
import re
import shutil
import sys
from pathlib import Path

from PIL import Image, ImageDraw

MOD_ID = "create_railway_systems"
TOOLS = Path(__file__).resolve().parent
ROOT = TOOLS.parent / "src" / "main" / "resources"
ASSETS = ROOT / "assets" / MOD_ID
DATA = ROOT / "data"
BB_DIR = TOOLS / "models"
BB_TEXTURES = BB_DIR / "textures"
BB_TEMPLATES = BB_DIR / "templates"

FACINGS = {"north": 0, "east": 90, "south": 180, "west": 270}
HP = ["hp0", "hp1", "hp2", "off"]
MOUNTS = ["none", "back", "left", "right", "mast", "mast_plate", "mast_lattice"]
# Mounted at the back: head moved back by FLUSH_SHIFT px to the block edge (like SignalMount.getFlushShift);
# centered it ends at z = 6.5. On a wall (back) without support, in front of a signal mast with two short
# bracket rods up to its surface, this far behind the block edge: light mast or edge of the
# standard mast 6.5 px, plate of the standard mast 5.5 px, braces of the lattice mast 3.25 px.
FLUSH_SHIFT = 9.5
MAST_DEPTHS = {"mast": 6.5, "mast_plate": 5.5, "mast_lattice": 3.25}
FLUSH = ("back", *MAST_DEPTHS)
MAST_MOUNTS = tuple(MAST_DEPTHS)
# signals on a rotated mast: tilt 0..3 (mast step mod 4), folded to -45..+22.5° clockwise
TILTS = ["0", "1", "2", "3"]
# NeoForge "transform" turns counterclockwise (from above) for positive y; masts and tilt
# count clockwise like blockstate "y" and MountedSignalBlock
TRANSFORM_SIGN = -1
HALVES = ["lower", "upper"]
TALL_BLOCKS = {"hv_main_signal", "hv_combined_signal", "ks_main_signal", "ks_multi_section_signal"}
VR = ["vr0", "vr1", "vr2"]

# which lamps are lit for which aspect
HP_LIT = {"hp0": {"red"}, "hp1": {"green"}, "hp2": {"green", "yellow"}, "off": set()}
VR_LIT = {"vr0": {"y_bl", "y_tr"}, "vr1": {"g_bl", "g_tr"}, "vr2": {"g_bl", "y_tr"}, "dark": set()}
SH_LIT = {"sh0": {"r_l", "r_r"}, "sh1": {"w_bl", "w_tr"}}
# Ks: lamp -> texture (flashing green as an animated texture)
KS_LIT = {"hp0": {"red": "red"}, "ks1": {"green": "green"}, "ks1_blink": {"green": "green_blink"},
          "ks2": {"yellow": "yellow"}, "off": {}}
SPEEDS = range(1, 10)
LETTERS = range(1, 27)  # Zs2/Zs2v: 1–26 = A–Z as in SignalLetterBehaviour
LAMP_COLOR = {"red": "red", "green": "green", "yellow": "yellow",
              "r_l": "red", "r_r": "red", "w_bl": "white", "w_tr": "white",
              "y_bl": "yellow", "y_tr": "yellow", "g_bl": "green", "g_tr": "green"}
# block name -> BlockbenchModel from tools/models; empty = built-in geometry
BLOCKBENCH = {}
WRITTEN = set()


def write_json(path: Path, data):
    WRITTEN.add(path.resolve())
    path.parent.mkdir(parents=True, exist_ok=True)
    # newline: otherwise CRLF on Windows, and every run changes all files
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def tex(name):
    return f"{MOD_ID}:block/{name}"


def box(frm, to, texture, north=None, name=None):
    """name only shows up in the Blockbench templates; model() removes it."""
    faces = {f: {"texture": texture} for f in ("north", "east", "south", "west", "up", "down")}
    if north:
        # own front face (lamp, digit, sign) always shows the whole texture. Without "uv"
        # Minecraft cuts out the part matching the position in the block.
        faces["north"] = {"texture": north, "uv": [0, 0, 16, 16]}
    element = {"from": frm, "to": to, "faces": faces}
    if name:
        element["name"] = name
    return element


def glow(element):
    """Face lights up regardless of ambient light."""
    element["shade"] = False
    element["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return element


def mast_sign(vx0, vx1, y0, y1, texture="#mast_sign", flush=False):
    """Sign in front of the mast; only the front carries the sign image, edges in mast color.
    flush: head sits flush against the wall or in front of the signal mast block, the sign at the back edge."""
    x0, x1 = mirror_x(vx0, vx1)
    z1 = 6.5 if flush else mast_front()
    return box([x0, y0, z1 - 1], [x1, y1, z1], "#mast", north=texture, name="mast_sign")


def mirror_x(x0, x1):
    """Viewer coordinate (x from the left, standing in front of the screen) -> model space.
    The screen faces north; the viewer looks south, their "left" is +x."""
    return 16 - x1, 16 - x0


def lamp(vx0, y0, size, color, lit, name=None):
    x0, _ = mirror_x(vx0, vx0 + size)
    element = box([x0, y0, 3.5], [x0 + size, y0 + size, 4], "#screen",
                  north=f"#lamp_{color}" if lit else "#lamp_off", name=name)
    return glow(element) if lit else element


def post(height=16):
    # congruent with the signal mast block, so that there is no offset at the joint;
    # with a custom signal mast model, fit_mast() replaces this element
    return box([6.5, 0, 6.5], [9.5, height, 9.5], "#mast", name="mast")


def plain_mast():
    """Simple pole, congruent with the mast below free-standing signals without a custom mast model."""
    return [box([6.5, 0, 6.5], [9.5, 16, 9.5], "#mast", name="mast")]


def lattice_mast():
    """Lattice mast: four corner posts (3..13 px) and on each side two 45° braces in a zigzag that meet at the
    corner posts; stacked, the zigzag continues without offset."""
    elements = [box([x, 0, z], [x + 1, 16, z + 1], "#mast", name="corner_post") for x in (3, 12) for z in (3, 12)]
    half = 4 * math.sqrt(2)  # half the length of a diagonal across 8 x 8 px
    for cy, angle in ((4, 45), (12, -45)):
        for c in (3.5, 12.5):
            # braces 0.5 px thinner than the posts, so that no face coincides with a post
            front = box([8 - half, cy - 0.5, c - 0.25], [8 + half, cy + 0.5, c + 0.25], "#mast", name="brace")
            front["rotation"] = {"angle": angle, "axis": "z", "origin": [8, cy, c]}
            side = box([c - 0.25, cy - 0.5, 8 - half], [c + 0.25, cy + 0.5, 8 + half], "#mast", name="brace")
            side["rotation"] = {"angle": angle, "axis": "x", "origin": [c, cy, 8]}
            elements += [front, side]
    return elements


# signal mast blocks -> built-in geometry; tools/models/<name>.json from Blockbench replaces it
MAST_BLOCKS = {"signal_mast": plain_mast, "signal_mast_light": plain_mast, "signal_mast_lattice": lattice_mast}


def mast_elements():
    """Elements of the custom signal mast model (tools/models/signal_mast.json) or None."""
    bb = BLOCKBENCH.get("signal_mast")
    return bb.mast + bb.body if bb else None


def mast_front():
    """Front edge (smallest z) of the mast; the mast sign sits right in front of it."""
    elements = mast_elements()
    return min([6.5] + [e["from"][2] for e in elements]) if elements else 6.5


def overlaps(a, b, axis):
    return a["from"][axis] < b["to"][axis] and b["from"][axis] < a["to"][axis]


def fit_mast(elements, covers=None):
    """Replace the built-in mast ("mast" element of post()) with the custom signal mast model.

    The model is repeated every 16 px and cut to the mast height. Where a solid part of the signal
    (screen, sign) intersects the mast in x and z, the mast is left out at that height: congruent
    back faces would flicker otherwise. Overlay boxes end in front of the mast instead (see zs_box).
    covers: these parts instead of the other elements of the list.
    """
    custom = mast_elements()
    if not custom:
        return elements
    if covers is None:
        covers = [e for e in elements if e.get("name") not in ("mast", "arm")]
    covers = [c for c in covers if "rotation" not in c]

    result = []
    for element in elements:
        if element.get("name") != "mast":
            result.append(element)
            continue
        height = element["to"][1]
        for k in range(int(-(-height // 16))):
            for part in custom:
                piece = clip_y(shift_y(part, -16 * k), 0, height)
                if piece:
                    result += uncovered(piece, covers)
    return result


def uncovered(piece, covers):
    """Parts of piece outside the y ranges in which a cover intersects it in x and z."""
    gaps = sorted((c["from"][1], c["to"][1]) for c in covers if overlaps(piece, c, 0) and overlaps(piece, c, 2))
    if "rotation" in piece:
        # rotated parts cannot be cut: remove them entirely if their center is covered
        mid = (piece["from"][1] + piece["to"][1]) / 2
        return [] if any(a <= mid < b for a, b in gaps) else [piece]
    pieces, y = [], piece["from"][1]
    for a, b in gaps + [(piece["to"][1], piece["to"][1])]:
        if a > y:
            part = clip_y(piece, y, min(a, piece["to"][1]))
            if part:
                pieces.append(shift_y(part, -y))
        y = max(y, b)
    return pieces


def support(mount, arm_heights, height=16, name="arm"):
    """Vertical mast (free-standing), nothing (flush against the wall), bracket rods from the block edge
    to the surface of the signal mast behind it, or horizontal bracket arms to the neighbouring block at the side.
    Model space: screen faces north; "left"/"right" from the view of an observer in front of the screen."""
    if mount == "none":
        return [post(height)]
    if mount == "back":
        return []
    arms = {"left": ([7, 6.5], [16, 8.5]), "right": ([0, 6.5], [9, 8.5]),
            **{m: ([7, 16], [9, 16 + depth]) for m, depth in MAST_DEPTHS.items()}}
    (x0, z0), (x1, z1) = arms[mount]
    return [box([x0, y0, z0], [x1, y1, z1], "#mast", name=name) for y0, y1 in arm_heights]


def arm_markers(arm_heights):
    """Bracket arm to the back as a named marker for the Blockbench templates."""
    return [box([7, y0, 6.5], [9, y1, 16], "#mast", name="arm") for y0, y1 in arm_heights]


def shift_z(elements, dz):
    elements = copy.deepcopy(elements)
    for e in elements:
        e["from"][2] += dz
        e["to"][2] += dz
        if "rotation" in e:
            e["rotation"]["origin"][2] += dz
    return elements


def mounted(head, mount, arm_heights, height):
    """Support and signal head; mounted at the back, the head moves to the back block edge."""
    if mount in FLUSH:
        head = shift_z(head, FLUSH_SHIFT)
    return fit_mast(support(mount, arm_heights, height) + head)


TEXTURES = {
    "particle": tex("signal_screen"),
    "screen": tex("signal_screen"),
    "mast": tex("signal_mast"),
    "mast_sign": tex("mast_sign_hp"),
    "lamp_off": tex("lamp_off"),
    "lamp_red": tex("lamp_red"),
    "lamp_green": tex("lamp_green"),
    "lamp_yellow": tex("lamp_yellow"),
    "lamp_white": tex("lamp_white"),
    "lamp_green_blink": tex("lamp_green_blink"),
    "lamp_white_blink": tex("lamp_white_blink"),
    "zs6_on": tex("zs6_on"),
    "zs8_on": tex("zs8_on"),
    "zs_box": tex("zs_box"),
    "ne2": tex("ne2"),
    "mast_sign_ms": tex("mast_sign_ms"),
    "concrete": tex("concrete"),
    "number_plate": tex("number_plate"),
}


def auto_uv(face, frm, to):
    """UV as Minecraft computes it from the position when none is given."""
    (x0, y0, z0), (x1, y1, z1) = frm, to
    return {"down": [x0, 16 - z1, x1, 16 - z0], "up": [x0, z0, x1, z1],
            "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
            "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0]}[face]


def fold(a, b):
    """Shift the range into 0..16; otherwise foreign atlas textures stick to parts beyond 16 px."""
    while min(a, b) < 0:
        a, b = a + 16, b + 16
    while max(a, b) > 16:
        a, b = a - 16, b - 16
    return max(0, min(16, a)), max(0, min(16, b))


def with_uvs(elements):
    """Give every face without UV an explicit, valid UV (important for 32 px tall models)."""
    elements = copy.deepcopy(elements)
    for e in elements:
        for name, face in e["faces"].items():
            if "uv" not in face:
                u0, v0, u1, v1 = auto_uv(name, e["from"], e["to"])
                u0, u1 = fold(u0, u1)
                v0, v1 = fold(v0, v1)
                face["uv"] = [u0, v0, u1, v1]
    return elements


def model(elements, bb=None, **extra_textures):
    """bb: Blockbench model whose elements are included (brings its own texture variables)."""
    result = {"parent": "block/block",
              "textures": {**TEXTURES, **(bb.textures if bb else {}), **extra_textures},
              "elements": [{k: v for k, v in e.items() if k != "name"} for e in with_uvs(elements)]}
    if bb:
        # custom textures may have transparent pixels
        result["render_type"] = "minecraft:cutout"
    return result


# --- Two-block-tall signals: design in 0..32 px, split into lower/upper half ---

TALL_ITEM_DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, -3.2, 0], "scale": [0.4, 0.4, 0.4]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 1, 0], "scale": [0.2, 0.2, 0.2]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, -2.5, 0], "scale": [0.3, 0.3, 0.3]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 0, 0], "scale": [0.25, 0.25, 0.25]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, -2, 0], "scale": [0.3, 0.3, 0.3]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, -2, 0], "scale": [0.3, 0.3, 0.3]},
}


SIDES = ("north", "east", "south", "west")


def clippable(element):
    """Cutting only works without element rotation and with side faces whose v runs vertically."""
    return "rotation" not in element and all(
        element["faces"][f].get("rotation", 0) in (0, 180) for f in SIDES if f in element["faces"])


def shift_y(element, dy):
    piece = copy.deepcopy(element)
    piece["from"][1] -= dy
    piece["to"][1] -= dy
    if "rotation" in piece:
        piece["rotation"]["origin"][1] -= dy
    return piece


def clip_y(element, lo, hi):
    """Part of an element between lo and hi (px), shifted down by lo, or None."""
    y0, y1 = element["from"][1], element["to"][1]
    if not clippable(element):
        # rotated: entirely into the half in which the center lies (models may reach -16/32)
        return shift_y(element, lo) if lo <= (y0 + y1) / 2 < hi else None
    a, b = max(y0, lo), min(y1, hi)
    if b <= a:
        return None
    piece = shift_y(element, 0)
    piece["from"][1], piece["to"][1] = a - lo, b - lo
    if (a, b) != (y0, y1):
        for side in SIDES:
            face = piece["faces"].get(side)
            if face and "uv" in face:
                # cut explicit UVs proportionally (v runs top to bottom, reversed at 180°)
                u0, v0, u1, v1 = face["uv"]
                top, bottom = (y1 - b) / (y1 - y0), (y1 - a) / (y1 - y0)
                if face.get("rotation", 0) == 180:
                    top, bottom = 1 - bottom, 1 - top
                face["uv"] = [u0, v0 + top * (v1 - v0), u1, v0 + bottom * (v1 - v0)]
    return piece


PART_NAMES = {2: ("lower", "upper"), 3: ("lower", "middle", "upper")}


def split_parts(elements, count):
    """{"lower": [...], ...} from a design count·16 px tall, one model per block part."""
    return {name: [p for p in (clip_y(e, 16 * i, 16 * i + 16) for e in elements) if p]
            for i, name in enumerate(PART_NAMES[count])}


def split_tall(elements):
    """{"lower": [...], "upper": [...]} from a 32 px tall design."""
    return split_parts(elements, 2)


def hood(vx0, y0, size):
    """Hood above a lamp."""
    x0, x1 = mirror_x(vx0 - 0.25, vx0 + size + 0.25)
    return box([x0, y0 + size, 2.5], [x1, y0 + size + 0.5, 4], "#screen", name="hood")


def main_screen(lit, vx0, vx1, y0, y1, lamps):
    """Screen with lamps; all x values in viewer coordinates (see mirror_x)."""
    x0, x1 = mirror_x(vx0, vx1)
    elements = [box([x0, y0, 4], [x1, y1, 6.5], "#screen", name="screen")]
    for name, (lx, ly, size) in lamps.items():
        elements.append(lamp(lx, ly, size, lamp_color(lit, name), name in lit, name=f"lamp_{name}"))
    return elements


def lamp_color(lit, name):
    """lit: set of lit lamps or lamp -> texture (Ks)."""
    return lit[name] if isinstance(lit, dict) and name in lit else LAMP_COLOR[name]


HV_MAIN = {
    "lamps": {"green": (6.375, 25.5, 3.25), "red": (6.375, 21.25, 3.25), "yellow": (6.375, 12.5, 3.25)},
    "screen": (4.5, 11.5, 12, 30.5),
    "arms": [(26, 28), (3, 5)],
}
HV_COMBINED = {
    "lamps": {"green": (6.5, 27.5, 3), "red": (6.5, 24, 3), "yellow": (6.5, 17.25, 3)},
    "vr_lamps": {"y_bl": (3.5, 3.5, 2.5), "g_bl": (6.5, 3.5, 2.5), "g_tr": (7, 7.25, 2.5), "y_tr": (10, 7.25, 2.5)},
    "screen": (4.75, 11.25, 17, 31.5),
    "arms": [(27, 29), (4, 6)],
}
HV_VOR = {
    "lamps": {"y_bl": (3.5, 5, 2.5), "g_bl": (6.5, 5, 2.5), "g_tr": (7, 8.5, 2.5), "y_tr": (10, 8.5, 2.5)},
    "arms": [(7, 9)],
}
SH_LAMPS = {"r_l": (2.75, 7.75, 2.5), "w_tr": (8, 7.75, 2.5), "r_r": (10.75, 7.75, 2.5), "w_bl": (2.75, 4, 2.5)}


def main_signal_elements(lit, mount):
    """H/V main signal, two blocks tall. Identification light, Zs1/Zs7 and Zs6 are added as overlays."""
    spec = HV_MAIN
    bb = BLOCKBENCH.get("hv_main_signal")
    if bb:
        return bb.assemble(lit, mount, spec["arms"], 32)
    head = [mast_sign(6.5, 9.5, 1, 6, flush=mount in FLUSH)]
    head += main_screen(lit, *spec["screen"], spec["lamps"])
    head += [hood(vx, ly, size) for vx, ly, size in spec["lamps"].values()]
    return mounted(head, mount, spec["arms"], 32)


def distant_signal_elements(lit, mount):
    bb = BLOCKBENCH.get("hv_distant_signal")
    if bb:
        return bb.assemble(lit, mount, HV_VOR["arms"], 16)
    return mounted(main_screen(lit, 3, 13, 4, 12, HV_VOR["lamps"]), mount, HV_VOR["arms"], 16)


def combined_signal_elements(lit, mount):
    """H/V main signal with a distant signal on the mast, two blocks tall: main screen, mast sign, distant signal."""
    spec = HV_COMBINED
    bb = BLOCKBENCH.get("hv_combined_signal")
    if bb:
        return bb.assemble(lit, mount, spec["arms"], 32)
    head = main_screen(lit, *spec["screen"], spec["lamps"])
    head += [hood(vx, ly, size) for vx, ly, size in spec["lamps"].values()]
    head.append(mast_sign(6.5, 9.5, 10.75, 16.5, flush=mount in FLUSH))
    head += main_screen(lit, 3, 13, 2.5, 10.5, spec["vr_lamps"])
    return mounted(head, mount, spec["arms"], 32)


def shunting_signal_foot(on_mast, top=2.5):
    if on_mast:
        # mast stub congruent with the signal mast
        return [box([6.5, 0, 6.5], [9.5, top, 9.5], "#mast", name="mast")]
    # concrete base with a short bracket
    return [box([5, 0, 5], [11, 2, 11], "#concrete", name="base"),
            box([7, 2, 7], [9, 2.5, 9], "#mast", name="base")]


def shunting_signal_head(lit):
    elements = [box([4.5, 2.5, 4], [11.5, 3, 9.5], "#mast", name="bracket_plate")]  # below the screen
    elements += main_screen(lit, 2, 14, 3, 10.5, SH_LAMPS)
    x0, x1 = mirror_x(2.5, 13.5)
    elements.append(box([x0, 10.5, 4], [x1, 11, 6.5], "#screen", name="top_edge"))  # abgerundet
    for vx, ly, size in SH_LAMPS.values():
        elements.append(hood(vx, ly, size))

    x0, x1 = mirror_x(8, 11.5)
    elements.append(box([x0, 3.75, 3.5], [x1, 6.75, 4], "#screen", north="#number_plate", name="number_plate"))
    x0, x1 = mirror_x(13.5, 15)
    elements.append(box([x0, 1.5, 3.5], [x1, 7.5, 4], "#mast", north="#mast_sign", name="mast_sign"))
    return elements


def shunting_signal_model(lit, on_mast):
    """Track blocking signal modelled on the DB: wide screen, top red – gap – white/red, bottom left white,
    right number plate and white-red-white mast sign."""
    bb = BLOCKBENCH.get("sh_shunting_signal")
    if not bb:
        return model(fit_mast(shunting_signal_foot(on_mast) + shunting_signal_head(lit)))
    if not bb.base:
        foot = shunting_signal_foot(on_mast)
    elif on_mast:
        # stub reaches up to the top edge of its own base
        foot = shunting_signal_foot(True, top=max(e["to"][1] for e in bb.base))
    else:
        foot = copy.deepcopy(bb.base)
    return model(fit_mast(foot + bb.body + bb.lamps_for(lit)), bb)


# --- Ks signals (multipart: support, screen and Zs3/Zs3v indicators as separate parts) ---

KS_TYPES = {
    "ks_main_signal": {
        "tall": True,
        "arms": [(24, 26), (4, 6)],
        "screen": (4.5, 11.5, 16, 27.5),
        "lamps": {"red": (6.5, 22.5, 3), "green": (6.5, 18.75, 3)},
        "aspects": ["hp0", "ks1", "off"],
        "extras": lambda flush=False: [mast_sign(6.5, 9.5, 3, 9.5, flush=flush)],
    },
    "ks_multi_section_signal": {
        "tall": True,
        "arms": [(24, 26), (3, 5)],
        "screen": (3.5, 12.5, 17.5, 27.5),
        "lamps": {"red": (6.5, 23.5, 3), "green": (4.25, 19.5, 3), "yellow": (8.75, 19.5, 3)},
        "aspects": ["hp0", "ks1", "ks1_blink", "ks2", "off"],
        # mast sign with yellow triangle: main signal with distant signal function
        "extras": lambda flush=False: [mast_sign(6.5, 9.5, 0.5, 8, "#mast_sign_ms", flush)],
    },
    "ks_distant_signal": {
        "arms": [(11, 13), (6, 8)],
        "screen": (3.5, 12.5, 9.5, 14),
        "lamps": {"green": (4.75, 10.5, 2.5), "yellow": (8.75, 10.5, 2.5)},
        "aspects": ["ks1", "ks1_blink", "ks2"],
        "extras": lambda flush=False: [mast_sign(6.25, 9.75, 0.5, 5, "#ne2", flush)],
    },
}

# supplementary indicators per signal (viewer coordinates, 0..32 px for tall signals), drawn by the
# SignalOverlayRenderer. Lamps: (x, y, size); boxes: (x0, x1, y0, y1). The Zs8 uses the box
# of the Zs6. "zs2v_inset": Zs2v sits in a free corner of the distant signal screen and needs no box.
OVERLAYS = {
    "hv_main_signal": {
        "ident_light": (4.9, 29, 1.25),
        "zs1": [(7.25, 19.25, 1.5), (5.25, 16.75, 1.5), (9.25, 16.75, 1.5)], "zs1_blink": False,
        "zs7": [(5.25, 19.25, 1.5), (9.25, 19.25, 1.5), (7.25, 16.75, 1.5)],
        "zs2": (3, 7.75, 6.5, 11),
        "zs6": (8.25, 13, 6.5, 11),
    },
    "hv_combined_signal": {
        "ident_light": (5, 30.25, 1),
        "zs1": [(7.25, 22.25, 1.5), (5.5, 20.5, 1.5), (9, 20.5, 1.5)], "zs1_blink": False,
        "zs7": [(5.5, 22.25, 1.5), (9, 22.25, 1.5), (7.25, 20.5, 1.5)],
        "zs2": (3.25, 6.25, 10.75, 16.5),
        "zs6": (9.75, 12.75, 10.75, 16.5),
        "zs2v": (3.5, 6.5, 7, 10.25), "zs2v_inset": True,
    },
    "hv_distant_signal": {
        "zs2v": (3.5, 6.5, 8.25, 11.75), "zs2v_inset": True,
    },
    "ks_main_signal": {
        "ident_light": (5, 26.25, 1.25),
        "zs1": [(7.25, 16.5, 1.5)], "zs1_blink": True,
        "zs7": [(4.75, 19.75, 1.5), (9.75, 19.75, 1.5), (7.25, 16.5, 1.5)],
        "zs2": (3, 7.75, 10.5, 15.5),
        "zs6": (8.25, 13, 10.5, 15.5),
        "zs3": (5.5, 10.5, 28, 32),
    },
    "ks_multi_section_signal": {
        "ident_light": (4.25, 26, 1.25),
        "zs1": [(7.25, 17.75, 1.5)], "zs1_blink": True,
        "zs7": [(4.5, 23.75, 1.5), (10, 23.75, 1.5), (7.25, 17.75, 1.5)],
        "zs2": (3, 7.75, 12.75, 17),
        "zs6": (8.25, 13, 12.75, 17),
        "zs3": (5.5, 10.5, 28, 32),
        "zs3v": (3, 7.75, 8.25, 12.5),
        "zs2v": (8.25, 13, 8.25, 12.5),
    },
    "ks_distant_signal": {
        "zs3v": (3.5, 7.5, 5.5, 9),
        "zs2v": (8.5, 12.5, 5.5, 9),
    },
}
LAMP_COLOR.update({"green": "green", "yellow": "yellow", "red": "red"})


def ks_screen(spec, lit):
    vx0, vx1, y0, y1 = spec["screen"]
    elements = main_screen(lit, vx0, vx1, y0, y1, spec["lamps"])
    elements += [hood(vx, ly, size) for vx, ly, size in spec["lamps"].values()]
    return elements


def zs_box(vx0, vx1, y0, y1, texture="#zs_box", name=None):
    # ends in front of a deeper custom mast: the boxes are overlays and often missing, so the mast stays whole
    x0, x1 = mirror_x(vx0, vx1)
    return [box([x0, y0, 4], [x1, y1, mast_front()], "#zs_box", north=texture, name=name)]


def zs_digit(vx0, vx1, y0, y1, texture="#digit"):
    """Lit indicator in front of the box (digit via #digit or own texture)."""
    x0, x1 = mirror_x(vx0 + 0.5, vx1 - 0.5)
    return [glow(box([x0, y0 + 0.5, 3.5], [x1, y1 - 0.5, 4], "#zs_box", north=texture))]


# overlay positions are tuples from OVERLAYS or marker elements from a Blockbench model
# (then from/to of the marker apply directly, in model space).

def overlay_places(name):
    """OVERLAYS entry of the signal; Blockbench markers replace the built-in positions."""
    spec = dict(OVERLAYS.get(name, {}))
    bb = BLOCKBENCH.get(name)
    if bb:
        for key, markers in bb.overlay.items():
            spec[key] = markers if key in ("zs1", "zs7") else markers[0]
    return spec


def overlay_box(place, texture="#zs_box"):
    if isinstance(place, dict):
        return [box(place["from"], place["to"], "#zs_box", north=texture)]
    return zs_box(*place, texture=texture)


def overlay_digit(place, texture="#digit"):
    if isinstance(place, dict):
        frm, to = place["from"], place["to"]
        return [glow(box([frm[0] + 0.5, frm[1] + 0.5, frm[2] - 0.5], [to[0] - 0.5, to[1] - 0.5, frm[2]],
                         "#zs_box", north=texture))]
    return zs_digit(*place, texture=texture)


def overlay_lamp(place, color, lit):
    if isinstance(place, dict):
        element = box(place["from"], place["to"], "#screen", north=f"#lamp_{color}" if lit else "#lamp_off")
        return glow(element) if lit else element
    return lamp(*place, color, lit)


def generate_overlays():
    """Overlay models for the SignalOverlayRenderer: block/overlay/<signal>/<part>."""
    shutil.rmtree(ASSETS / "models/block/overlay", ignore_errors=True)
    for name in OVERLAYS:
        spec = overlay_places(name)

        def out(part, elements, **extra):
            write_json(ASSETS / "models/block/overlay" / name / f"{part}.json", model(elements, **extra))

        for key in ("zs3", "zs3v"):
            if key in spec:
                out(f"{key}_box", overlay_box(spec[key]))
                for n in SPEEDS:
                    out(f"{key}_{n}", overlay_digit(spec[key]), digit=tex(f"{key}_{n}"))
        for key in ("zs2", "zs2v"):
            if key in spec:
                out(f"{key}_box", [] if spec.get(f"{key}_inset") else overlay_box(spec[key]))
                for n in LETTERS:
                    out(f"{key}_{n}", overlay_digit(spec[key]), digit=tex(f"{key}_{n}"))
        if "ident_light" in spec:
            out("ident_light_off", [overlay_lamp(spec["ident_light"], "white", False)])
            out("ident_light_on", [overlay_lamp(spec["ident_light"], "white", True)])
        if "zs1" in spec:
            color = "white_blink" if spec["zs1_blink"] else "white"
            out("zs1_off", [overlay_lamp(place, "white", False) for place in spec["zs1"]])
            out("zs1_on", [overlay_lamp(place, color, True) for place in spec["zs1"]])
            out("zs7_off", [overlay_lamp(place, "yellow", False) for place in spec["zs7"]])
            out("zs7_on", [overlay_lamp(place, "yellow", True) for place in spec["zs7"]])
        if "zs6" in spec:
            out("zs6_box", overlay_box(spec["zs6"]))
            out("zs6_on", overlay_digit(spec["zs6"], texture="#zs6_on"))
            out("zs8_on", overlay_digit(spec["zs6"], texture="#zs8_on"))


def multipart(parts):
    entries = []
    for facing, rot in FACINGS.items():
        for when, model_name_ in parts:
            apply = {"model": f"{MOD_ID}:block/{model_name_}"}
            if rot:
                apply["y"] = rot
            entries.append({"when": {**when, "facing": facing}, "apply": apply})
    return {"multipart": entries}


def write_part(parts, name, elements, when, tall, bb=None, **extra):
    """One multipart part; tall signals get their own model per half."""
    halves = split_tall(elements) if tall else {None: elements}
    for half, half_elements in halves.items():
        if not half_elements:
            continue
        model_name_ = f"{name}_{half}" if half else name
        write_json(ASSETS / "models/block" / f"{model_name_}.json", {**model(half_elements, bb, **extra), **(
            {"render_type": "minecraft:cutout"} if "mast_sign_ms" in json.dumps(half_elements) else {})})
        parts.append(({**when, "half": half} if half else when, model_name_))


def tall_item_model(elements, bb=None):
    return {**model(elements, bb), "display": bb.display if bb and bb.display else TALL_ITEM_DISPLAY}


def generate_ks():
    for name, spec in KS_TYPES.items():
        bb = BLOCKBENCH.get(name)
        tall = spec.get("tall", False)
        height = 32 if tall else 16
        parts = []
        for mount in MOUNTS:
            elements = bb.support(mount, spec["arms"], height) if bb else support(mount, spec["arms"], height)
            covers = bb.body if bb else spec["extras"]() + ks_screen(spec, set())
            elements = fit_mast(elements, covers)
            if mount in MAST_MOUNTS:
                write_tilted_part(parts, f"{name}_support_{mount}", elements, {"mount": mount}, tall, bb, [mount])
            else:
                write_part(parts, f"{name}_support_{mount}", elements, {"mount": mount}, tall, bb)
        # with a Blockbench model: solid part = everything except lamps, per aspect only the lamps
        # head centered (free, side bracket arm) or at the back block edge (wall, signal mast)
        groups = [("|".join(m for m in MOUNTS if m not in FLUSH), 0, ""), ("|".join(FLUSH), FLUSH_SHIFT, "_flush")]
        for mounts, dz, suffix in groups:
            when = {"mount": mounts}
            body = bb.body if bb else spec["extras"](dz > 0)
            # head mounted at the back: on the wall without, on the mast with tilt
            write = (lambda *args: write_tilted_part(*args, MAST_MOUNTS)) if dz else write_part
            write(parts, f"{name}_sign{suffix}", shift_z(body, dz), when, tall, bb)
            for aspect in spec["aspects"]:
                elements = bb.lamps_for(KS_LIT[aspect]) if bb else ks_screen(spec, KS_LIT[aspect])
                write(parts, f"{name}_{aspect}{suffix}", shift_z(elements, dz), {"aspect": aspect, **when}, tall, bb)
        extras = bb.body if bb else spec["extras"]()

        write_json(ASSETS / "blockstates" / f"{name}.json", multipart(parts))

        if bb:
            item_elements = bb.assemble(KS_LIT["ks1"], "none", spec["arms"], height)
        else:
            item_elements = support("none", spec["arms"], height) + extras + ks_screen(spec, KS_LIT["ks1"])
        item_elements = fit_mast(item_elements)
        places = overlay_places(name)
        if "zs3v" in places:
            item_elements += overlay_box(places["zs3v"])
        if tall:
            item = tall_item_model(item_elements, bb)
        else:
            item = model(item_elements, bb)
            if bb and bb.display:
                item["display"] = bb.display
        write_json(ASSETS / "models/item" / f"{name}.json",
                   {**item, "render_type": "minecraft:cutout"} if "mast_sign_ms" in json.dumps(item_elements) else item)


def variants(props, model_for):
    """props: list (name, values); model_for(dict) -> model name"""
    result = {}

    def rec(i, current):
        if i == len(props):
            for facing, rot in FACINGS.items():
                key = ",".join(f"{k}={v}" for k, v in sorted({**current, "facing": facing}.items()))
                entry = {"model": f"{MOD_ID}:block/{model_for(current)}"}
                if rot:
                    entry["y"] = rot
                result[key] = entry
            return
        name, values = props[i]
        for v in values:
            rec(i + 1, {**current, name: v})

    rec(0, {})
    return {"variants": result}


def model_name(base, mount):
    return base if mount == "none" else f"{base}_{mount}"


def tilt_degrees(tilt):
    """Tilt in degrees clockwise, like MountedSignalBlock.tiltSteps."""
    tilt = int(tilt)
    return (tilt - 4 if tilt >= 2 else tilt) * 22.5


def rotated_child(base, suffix, degrees, origin):
    """Small model that rotates base (model name) around the vertical axis via NeoForge "transform"."""
    name = f"{base}_{suffix}"
    write_json(ASSETS / "models/block" / f"{name}.json", {
        "parent": f"{MOD_ID}:block/{base}",
        "transform": {"rotation": {"y": TRANSFORM_SIGN * degrees}, "origin": origin}})
    return name


def tilted(base, mount, tilt):
    """Model of a signal for mounting and tilt: on the mast rotated around its center (8/24 px)."""
    if mount not in MAST_MOUNTS or tilt == "0":
        return base
    return rotated_child(base, f"t{tilt}", tilt_degrees(tilt), [0.5, 0, 1.5])


def write_tilted_part(parts, name, elements, when, tall, bb, tilt_mounts, **extra):
    """Multipart part like write_part; for mast mountings additionally one rotated child model per tilt.
    when applies to tilt 0, the child models only to the mountings in tilt_mounts."""
    start = len(parts)
    write_part(parts, name, elements, {**when, "tilt": "0"}, tall, bb, **extra)
    for part_when, base in parts[start:]:
        for tilt in TILTS[1:]:
            parts.append(({**part_when, "mount": "|".join(tilt_mounts), "tilt": tilt}, tilted(base, MAST_MOUNTS[0], tilt)))


def generate_models():
    main_bb, combined_bb = BLOCKBENCH.get("hv_main_signal"), BLOCKBENCH.get("hv_combined_signal")
    for mount in MOUNTS:
        for a in HP:
            for half, elements in split_tall(main_signal_elements(HP_LIT[a], mount)).items():
                write_json(ASSETS / "models/block" / f"{model_name(f'hv_main_signal_{a}', mount)}_{half}.json",
                           model(elements, main_bb))
        for a in VR:
            write_json(ASSETS / "models/block" / f"{model_name(f'hv_distant_signal_{a}', mount)}.json",
                       model(distant_signal_elements(VR_LIT[a], mount), BLOCKBENCH.get("hv_distant_signal")))
        for hp in HP:
            for vr in VR + ["dark"]:
                for half, elements in split_tall(combined_signal_elements(HP_LIT[hp] | VR_LIT[vr], mount)).items():
                    write_json(ASSETS / "models/block" /
                               f"{model_name(f'hv_combined_signal_{hp}_{vr}', mount)}_{half}.json",
                               model(elements, combined_bb))
    for a in SH_LIT:
        for on_mast in (False, True):
            write_json(ASSETS / "models/block" / f"sh_shunting_signal_{a}{'_mast' if on_mast else ''}.json",
                       shunting_signal_model(SH_LIT[a], on_mast))
    for name, builtin in MAST_BLOCKS.items():
        mast_bb = BLOCKBENCH.get(name)
        if mast_bb:
            write_json(ASSETS / "models/block" / f"{name}.json",
                       model(mast_bb.mast + mast_bb.body, mast_bb, **{"particle": tex("signal_mast")}
                             if "particle" not in mast_bb.textures else {}))
        else:
            write_json(ASSETS / "models/block" / f"{name}.json",
                       {"parent": "block/block", "textures": {"particle": tex("signal_mast"), "mast": tex("signal_mast")},
                        "elements": [{k: v for k, v in e.items() if k != "name"} for e in builtin()]})
        # 16 steps of 22.5° clockwise: the blockstate rotates in 90° steps, child models do the rest
        models = [name] + [rotated_child(name, f"r{k}", k * 22.5, "center") for k in (1, 2, 3)]
        write_json(ASSETS / "blockstates" / f"{name}.json", {"variants": {
            f"rotation={n}": {"model": f"{MOD_ID}:block/{models[n % 4]}", **({"y": 90 * (n // 4)} if n >= 4 else {})}
            for n in range(16)}})

    write_json(ASSETS / "blockstates/hv_main_signal.json",
               variants([("aspect", HP), ("mount", MOUNTS), ("half", HALVES), ("tilt", TILTS)],
                        lambda s: tilted(model_name(f"hv_main_signal_{s['aspect']}", s["mount"]) + f"_{s['half']}",
                                         s["mount"], s["tilt"])))
    write_json(ASSETS / "blockstates/hv_distant_signal.json",
               variants([("aspect", VR), ("mount", MOUNTS), ("tilt", TILTS)],
                        lambda s: tilted(model_name(f"hv_distant_signal_{s['aspect']}", s["mount"]), s["mount"], s["tilt"])))
    write_json(ASSETS / "blockstates/hv_combined_signal.json",
               variants([("aspect", HP), ("distant", VR + ["dark"]), ("mount", MOUNTS), ("half", HALVES),
                         ("tilt", TILTS)],
                        lambda s: tilted(model_name(f"hv_combined_signal_{s['aspect']}_{s['distant']}", s["mount"])
                                         + f"_{s['half']}", s["mount"], s["tilt"])))
    write_json(ASSETS / "blockstates/sh_shunting_signal.json",
               variants([("aspect", list(SH_LIT)), ("mast", ["false", "true"])],
                        lambda s: f"sh_shunting_signal_{s['aspect']}{'_mast' if s['mast'] == 'true' else ''}"))

    write_json(ASSETS / "models/item/hv_main_signal.json",
               tall_item_model(main_signal_elements(HP_LIT["hp1"], "none"), main_bb))
    write_json(ASSETS / "models/item/hv_combined_signal.json",
               tall_item_model(combined_signal_elements(HP_LIT["hp1"] | VR_LIT["vr1"], "none"), combined_bb))
    items = {"hv_distant_signal": "hv_distant_signal_vr1", "sh_shunting_signal": "sh_shunting_signal_sh0", **{m: m for m in MAST_BLOCKS}}
    for item, parent in items.items():
        bb = BLOCKBENCH.get(item)
        write_json(ASSETS / "models/item" / f"{item}.json", {"parent": f"{MOD_ID}:block/{parent}", **(
            {"display": bb.display} if bb and bb.display else {})})


# --- Semaphore main signals (three blocks tall; the overlay renderer draws the arms, here mast and lanterns) ---

# block -> number of arms
SEMAPHORE_TYPES = {"semaphore_signal_1": 1, "semaphore_signal_2": 2}
# aspect -> lantern pattern: one arm has no Hp2; without identification light "off" shows like Hp0
SEMAPHORE_LANTERNS = {1: {"hp0": "hp0", "hp1": "hp1", "hp2": "hp1", "off": "hp0"},
                 2: {"hp0": "hp0", "hp1": "hp1", "hp2": "hp2", "off": "hp0"}}
# lantern per arm: bottom edge y; upper lantern red/green, lower one yellow only at Hp2
SEMAPHORE_LANTERN_Y = (39.5, 23.5)
SEMAPHORE_LIT = {"hp0": {0: "red"}, "hp1": {0: "green"}, "hp2": {0: "green", 1: "yellow"}}
# height of the wall brackets or bracket rods to the signal mast
SEMAPHORE_ARMS = [(40, 42), (24, 26), (6, 8)]
# pivots of the arms in model space (px), like SignalOverlayRenderer.ARM_PIVOTS
SEMAPHORE_PIVOTS = ((6, 42, 5), (6, 26, 5))


def semaphore_head(arms, lantern):
    """Bearings of the arms on the mast and lanterns to the left of the mast (viewer's view)."""
    elements = []
    for arm in range(arms):
        px, py, pz = SEMAPHORE_PIVOTS[arm]
        elements.append(box([px - 0.5, py - 1, pz - 0.25], [6.5, py + 1, 6.5], "#mast", name="bearing"))
        y = SEMAPHORE_LANTERN_Y[arm]
        x0, x1 = mirror_x(3, 6.5)
        elements.append(box([x0, y, 4], [x1, y + 4, 6.5], "#screen", name="lantern"))
        color = SEMAPHORE_LIT[lantern].get(arm)
        elements.append(lamp(3.5, y + 0.75, 2.5, color or "red", color is not None, name="lamp"))
    return elements


def semaphore_elements(arms, lantern, mount):
    return mounted(semaphore_head(arms, lantern), mount, SEMAPHORE_ARMS, 48)


def semaphore_arm_model():
    """Arm with pivot (8, 8, 8): blade and round end disc towards -x (right as seen from the train), bearing."""
    def blade(x0, x1, half):
        element = box([x0, 8 - half, 7.75], [x1, 8 + half, 8.25], "#mast", north="#arm")
        element["faces"]["south"] = {"texture": "#arm_back", "uv": [0, 0, 16, 16]}
        return element
    elements = [blade(-12, -7, 2.5), blade(-7, 9, 1.5),
                box([6.25, 6.25, 7.25], [9.75, 9.75, 8.75], "#mast")]
    return {"parent": "block/block",
            "textures": {"particle": tex("semaphore_arm"), "arm": tex("semaphore_arm"), "arm_back": tex("semaphore_arm_back"),
                         "mast": tex("signal_mast")},
            "elements": with_uvs(elements)}


def arm_at(arm, angle):
    """Arm as fixed elements in position 0° (horizontal) or 90° (hanging), for the item model."""
    px, py, pz = SEMAPHORE_PIVOTS[arm]
    result = []
    for e in semaphore_arm_model()["elements"]:
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        dz = pz - 8
        if angle == 0:
            frm, to = [x0 - 8 + px, y0 - 8 + py, z0 + dz], [x1 - 8 + px, y1 - 8 + py, z1 + dz]
        else:
            # (dx, dy) -> (-dy, dx): blade points down
            frm, to = [px - (y1 - 8), py + (x0 - 8), z0 + dz], [px - (y0 - 8), py + (x1 - 8), z1 + dz]
        result.append({**e, "from": frm, "to": to,
                       "faces": {f: {k: v for k, v in face.items() if k != "uv"} for f, face in e["faces"].items()}})
    return result


def scaled(elements, factor):
    """Scale elements around (8, 0, 8); the item model has to fit into -16..32 px."""
    result = []
    for e in copy.deepcopy(elements):
        for key in ("from", "to"):
            x, y, z = e[key]
            e[key] = [8 + (x - 8) * factor, y * factor, 8 + (z - 8) * factor]
        e.pop("rotation", None)
        result.append(e)
    return result


def generate_form():
    write_json(ASSETS / "models/block/semaphore_arm.json", semaphore_arm_model())
    for name, arms in SEMAPHORE_TYPES.items():
        lanterns = SEMAPHORE_LANTERNS[arms]
        for lantern in sorted(set(lanterns.values())):
            for mount in MOUNTS:
                for part, elements in split_parts(semaphore_elements(arms, lantern, mount), 3).items():
                    write_json(ASSETS / "models/block" / f"{model_name(f'{name}_{lantern}', mount)}_{part}.json",
                               model(elements))
        write_json(ASSETS / "blockstates" / f"{name}.json",
                   variants([("aspect", HP), ("mount", MOUNTS), ("part", list(PART_NAMES[3])), ("tilt", TILTS)],
                            lambda st, name=name, lanterns=lanterns: tilted(
                                model_name(f"{name}_{lanterns[st['aspect']]}", st["mount"]) + f"_{st['part']}",
                                st["mount"], st["tilt"])))
        # item: signal at Hp0 with fixed arms, scaled down to two thirds
        item_elements = semaphore_elements(arms, "hp0", "none") + arm_at(0, 0) + (arm_at(1, 90) if arms == 2 else [])
        write_json(ASSETS / "models/item" / f"{name}.json",
                   {**model(scaled(item_elements, 2 / 3), arm=tex("semaphore_arm"), arm_back=tex("semaphore_arm_back")),
                    "display": TALL_ITEM_DISPLAY})


def generate_data():
    blocks = ["hv_main_signal", "hv_distant_signal", "hv_combined_signal", "sh_shunting_signal", "ks_main_signal",
              "ks_distant_signal", "ks_multi_section_signal", *SEMAPHORE_TYPES, *MAST_BLOCKS]
    blocks += ["traffic_mast", "crosswalk_mast", "pedestrian_light", "traffic_controller"]
    blocks += ["st_andrews_cross", "crossing_light", "crossing_flasher", "crossing_barrier", "crossing_controller"]
    for b in blocks:
        conditions = [{"condition": "minecraft:survives_explosion"}]
        if b in TALL_BLOCKS or b in SEMAPHORE_TYPES:
            # only the lowest part drops the signal
            conditions.append({"condition": "minecraft:block_state_property", "block": f"{MOD_ID}:{b}",
                               "properties": {"part" if b in SEMAPHORE_TYPES else "half": "lower"}})
        write_json(DATA / MOD_ID / "loot_table/blocks" / f"{b}.json", {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD_ID}:{b}"}],
                       "conditions": conditions}],
        })
    write_json(DATA / "minecraft/tags/block/mineable/pickaxe.json",
               {"values": [f"{MOD_ID}:{b}" for b in blocks + ["traffic_mast_pole"]]})


# --- Recipes ---
# The recipes themselves live in tools/recipes.py; here they are checked and written as JSON.

JAVA = TOOLS.parent / "src" / "main" / "java" / "de" / "bausteinchen" / "railwaysystems" / "registry"


def mod_item_ids():
    """Item IDs from ModItems.java (register("...") and registerSimpleBlockItem(ModBlocks.X))."""
    blocks = dict(re.findall(r'(\w+)\s*=\s*BLOCKS\.register\w*\(\s*"([^"]+)"',
                             (JAVA / "ModBlocks.java").read_text(encoding="utf-8")))
    items_src = (JAVA / "ModItems.java").read_text(encoding="utf-8")
    ids = re.findall(r'ITEMS\.register\w*\(\s*"([^"]+)"', items_src)
    for const in re.findall(r'registerSimpleBlockItem\(\s*ModBlocks\.(\w+)', items_src):
        if const not in blocks:
            sys.exit(f"Recipes: block ModBlocks.{const} not found")
        ids.append(blocks[const])
    return set(ids)


def full_id(name):
    return name if ":" in name else f"{MOD_ID}:{name}"


def ingredient(name):
    return {"tag": name[1:]} if name.startswith("#") else {"item": full_id(name)}


def generate_recipes():
    sys.path.insert(0, str(TOOLS))
    import recipes

    errors = []
    seen = {}
    for r in recipes.RECIPES:
        name = r["result"]
        if name in seen:
            errors.append(f"{name}: more than one recipe")
        seen[name] = r
        if r["kind"] == "shaped":
            used = set("".join(r["pattern"])) - {" "}
            if len(r["pattern"]) > 3 or any(len(row) > 3 for row in r["pattern"]):
                errors.append(f"{name}: pattern larger than 3x3")
            if len({len(row) for row in r["pattern"]}) > 1:
                errors.append(f"{name}: pattern rows have different lengths")
            for c in sorted(used - set(r["key"])):
                errors.append(f"{name}: character '{c}' in the pattern has no ingredient")
            for c in sorted(set(r["key"]) - used):
                errors.append(f"{name}: ingredient '{c}' is not used in the pattern")
    items = mod_item_ids()
    for missing in sorted(items - set(seen)):
        errors.append(f"{missing}: no recipe")
    for unknown in sorted(set(seen) - items):
        errors.append(f"{unknown}: not an item of this mod")
    if errors:
        sys.exit("Errors in tools/recipes.py:\n  " + "\n  ".join(errors))

    for name, r in seen.items():
        result = {"count": r["count"], "id": full_id(name)}
        if r["kind"] == "shaped":
            parts = list(r["key"].values())
            recipe = {"type": "minecraft:crafting_shaped", "category": "redstone",
                      "key": {c: ingredient(v) for c, v in sorted(r["key"].items())},
                      "pattern": r["pattern"], "result": result}
        else:
            parts = r["ingredients"]
            recipe = {"type": "minecraft:crafting_shapeless", "category": "redstone",
                      "ingredients": [ingredient(v) for v in parts], "result": result}
        write_json(DATA / MOD_ID / "recipe" / f"{name}.json", recipe)

        unlock = r["unlock"] or next((p for p in parts if p.startswith("create:")), parts[0])
        recipe_id = full_id(name)
        write_json(DATA / MOD_ID / "advancement/recipes/redstone" / f"{name}.json", {
            "parent": "minecraft:recipes/root",
            "criteria": {
                "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": recipe_id}},
                "has_ingredient": {"trigger": "minecraft:inventory_changed",
                                   "conditions": {"items": [{"items": unlock if unlock.startswith("#")
                                                             else full_id(unlock)}]}},
            },
            "requirements": [["has_the_recipe", "has_ingredient"]],
            "rewards": {"recipes": [recipe_id]},
        })


# --- Traffic lights ---
# pole and base are block models; bend, arm and signal heads are drawn by the TrafficMastRenderer from
# the part models under block/traffic/ (a pipe one block long, which it rotates and stretches).

TRAFFIC_TEXTURES = {
    "particle": tex("traffic_mast"),
    "mast": tex("traffic_mast"),
    "screen": tex("signal_screen"),
    "lamp_off": tex("lamp_off"),
    "lamp_red": tex("lamp_red"),
    "lamp_yellow": tex("lamp_yellow"),
    "lamp_green": tex("lamp_green"),
    "lamp_yellow_blink": tex("lamp_yellow_blink"),
}
# vehicle signal head: lamp -> bottom edge (px); lamps 4 px in size, red on top
VEHICLE_LAMPS = {"red": 11, "yellow": 6, "green": 1}
PED_LAMPS = {"red": 9, "green": 2}  # pedestrian light, lamps 6 px in size


def traffic_model(elements, **textures):
    return {"parent": "block/block", "textures": {**TRAFFIC_TEXTURES, **textures},
            "elements": [{k: v for k, v in e.items() if k != "name"} for e in with_uvs(elements)]}


def vehicle_head():
    """Signal head without lamps: housing and hoods. Its back sits against the arm or pole."""
    elements = [box([5, 0, 4], [11, 16, 7], "#screen")]
    for y in VEHICLE_LAMPS.values():
        elements.append(box([5.5, y + 4, 2], [10.5, y + 4.5, 4], "#screen"))
    return elements


def vehicle_lamp(color, texture):
    y = VEHICLE_LAMPS[color]
    element = box([6, y, 3.5], [10, y + 4, 4], "#screen", north=texture)
    return [glow(element) if texture != "#lamp_off" else element]


def pedestrian_elements(aspect, on_mast=False):
    """Pedestrian light; on_mast: without its own mast base, housing attached at the back to the pole of the traffic light mast."""
    dz = -4 if on_mast else 0
    elements = [] if on_mast else [box([6.5, 0, 6.5], [9.5, 1, 9.5], "#signal_mast")]
    elements.append(box([4, 1, 5 + dz], [12, 16, 10 + dz], "#screen"))
    if on_mast:
        # clamps around the pole
        for y in (3, 13):
            elements.append(box([5.5, y, 5.5], [10.5, y + 1.5, 10.5], "#screen"))
    for color, y in PED_LAMPS.items():
        lit = aspect == color
        texture = f"#ped_{color}_{'on' if lit else 'off'}"
        lamp_box = box([5, y, 4.5 + dz], [11, y + 6, 5 + dz], "#screen", north=texture)
        elements.append(glow(lamp_box) if lit else lamp_box)
        elements.append(box([4.5, y + 6, 4 + dz], [11.5, y + 6.5, 5 + dz], "#screen"))
    return elements


def sign_faces(element, texture, sides=("north", "south")):
    """Whole sign texture on the given sides; the other faces keep the housing color."""
    for side in sides:
        element["faces"][side] = {"texture": texture, "uv": [0, 0, 16, 16]}
    return element


def panel(frm, to, faces):
    """Flat element that only draws the given faces (lit faces in front of the housing)."""
    return glow({"from": frm, "to": to, "faces": {f: {"texture": t, "uv": [0, 0, 16, 16]} for f, t in faces.items()}})


def zebra_lamp(lit):
    """Hamburg crosswalk lamp: box below the arm, sign 350 at the front and back, the floodlight for the
    crossing below. Unlit only the housing; the switched-on variant puts lit faces
    just in front of it."""
    if lit:
        return [panel([2.5, 0.5, 3.95], [13.5, 11.5, 4], {"north": "#zebra_sign_lit"}),
                panel([2.5, 0.5, 12], [13.5, 11.5, 12.05], {"south": "#zebra_sign_lit"}),
                panel([3, -0.05, 5], [13, 0, 11], {"down": "#zebra_light_on"})]
    housing = sign_faces(box([2, 0, 4], [14, 12, 12], "#mast"), "#zebra_sign")
    housing["faces"]["down"] = {"texture": "#zebra_light_off", "uv": [0, 0, 16, 16]}
    return [housing, box([7, 12, 7], [9, 16, 9], "#mast")]


def zebra_sign():
    """Flat sign 350 at the front and back of the pole (pole 6..10 px), held by two clamps."""
    front = sign_faces(box([3, 0, 4.75], [13, 10, 5.25], "#mast"), "#zebra_sign", ("north",))
    back = sign_faces(box([3, 0, 10.75], [13, 10, 11.25], "#mast"), "#zebra_sign", ("south",))
    return [front, back, box([5.5, 2, 5.25], [10.5, 3, 10.75], "#mast"), box([5.5, 7, 5.25], [10.5, 8, 10.75], "#mast")]


def generate_traffic():
    shutil.rmtree(ASSETS / "models/block/traffic", ignore_errors=True)
    folder = ASSETS / "models/block/traffic"
    write_json(folder / "beam.json", traffic_model([box([0, -2, -2], [16, 2, 2], "#mast")]))
    write_json(folder / "end_cap.json", traffic_model([box([-0.25, -2.5, -2.5], [0.75, 2.5, 2.5], "#mast")]))
    write_json(folder / "vehicle_head.json", traffic_model(vehicle_head()))
    for color in VEHICLE_LAMPS:
        write_json(folder / f"vehicle_{color}_off.json", traffic_model(vehicle_lamp(color, "#lamp_off")))
        write_json(folder / f"vehicle_{color}_on.json", traffic_model(vehicle_lamp(color, f"#lamp_{color}")))
    write_json(folder / "vehicle_yellow_blink.json", traffic_model(vehicle_lamp("yellow", "#lamp_yellow_blink")))
    zebra = {name: tex(name) for name in ("zebra_sign", "zebra_sign_lit", "zebra_light_on", "zebra_light_off")}
    write_json(folder / "zebra_lamp.json", traffic_model(zebra_lamp(False), **zebra))
    write_json(folder / "zebra_lamp_on.json", traffic_model(zebra_lamp(True), **zebra))
    write_json(folder / "zebra_sign.json", traffic_model(zebra_sign(), **zebra))

    pole = box([6, 0, 6], [10, 16, 10], "#mast")
    write_json(ASSETS / "models/block/traffic_mast_pole.json", traffic_model([pole]))
    write_json(ASSETS / "models/block/traffic_mast.json",
               traffic_model([box([4.5, 0, 4.5], [11.5, 1, 11.5], "#mast"), pole]))
    write_json(ASSETS / "blockstates/traffic_mast.json",
               {"variants": {"": {"model": f"{MOD_ID}:block/traffic_mast"}}})
    # crosswalk mast: same base; lamp and sign are drawn by the renderer
    write_json(ASSETS / "blockstates/crosswalk_mast.json",
               {"variants": {"": {"model": f"{MOD_ID}:block/traffic_mast"}}})
    # pole, optionally with an attached pedestrian light
    pole_parts = [{"apply": {"model": f"{MOD_ID}:block/traffic_mast_pole"}}]
    for aspect in ("off", "red", "green"):
        for facing, y in FACINGS.items():
            apply = {"model": f"{MOD_ID}:block/pedestrian_light_mast_{aspect}"}
            if y:
                apply["y"] = y
            pole_parts.append({"when": {"pedestrian": "true", "facing": facing, "aspect": aspect},
                                 "apply": apply})
    write_json(ASSETS / "blockstates/traffic_mast_pole.json", {"multipart": pole_parts})

    ped_textures = {f"ped_{c}_{s}": tex(f"ped_{c}_{s}") for c in PED_LAMPS for s in ("on", "off")}
    for aspect in ("off", "red", "green"):
        write_json(ASSETS / f"models/block/pedestrian_light_{aspect}.json",
                   traffic_model(pedestrian_elements(aspect), signal_mast=tex("signal_mast"),
                                 particle=tex("signal_screen"), **ped_textures))
        write_json(ASSETS / f"models/block/pedestrian_light_mast_{aspect}.json",
                   traffic_model(pedestrian_elements(aspect, on_mast=True),
                                 particle=tex("signal_screen"), **ped_textures))
    write_json(ASSETS / "blockstates/pedestrian_light.json",
               variants([("aspect", ["off", "red", "green"])], lambda s: f"pedestrian_light_{s['aspect']}"))

    cabinet = [box([1.5, 0, 2.5], [14.5, 1, 12.5], "#concrete"),
               box([2, 1, 3], [14, 15, 12], "#cabinet", north="#cabinet_front")]
    write_json(ASSETS / "models/block/traffic_controller.json",
               traffic_model(cabinet, concrete=tex("concrete"), cabinet=tex("traffic_cabinet"),
                             cabinet_front=tex("traffic_cabinet_front"), particle=tex("traffic_cabinet")))
    write_json(ASSETS / "blockstates/traffic_controller.json",
               variants([], lambda s: "traffic_controller"))

    write_json(ASSETS / "models/item/pedestrian_light.json", {"parent": f"{MOD_ID}:block/pedestrian_light_green"})
    write_json(ASSETS / "models/item/traffic_controller.json", {"parent": f"{MOD_ID}:block/traffic_controller"})
    for item in ("traffic_mast", "crosswalk_mast", "traffic_linker"):
        write_json(ASSETS / "models/item" / f"{item}.json",
                   {"parent": "item/generated", "textures": {"layer0": f"{MOD_ID}:item/{item}"}})


def zebra_sign_img(size, blue):
    """Sign 350 (pedestrian crossing): blue square with white border, white triangle, inside a
    pedestrian on the zebra crossing. Drawn large and scaled down so that the edges become smooth."""
    s = 128
    img = Image.new("RGBA", (s, s), (*blue, 255))
    d = ImageDraw.Draw(img)
    d.rectangle([3, 3, s - 4, s - 4], outline=(255, 255, 255, 255), width=4)
    d.polygon([(64, 14), (14, 108), (114, 108)], fill=(255, 255, 255, 255))
    black = (20, 20, 22, 255)
    # zebra crossing: slanted bars at the foot of the triangle
    for i in range(5):
        x = 34 + i * 13
        d.polygon([(x, 88), (x + 7, 88), (x + 3, 102), (x - 4, 102)], fill=black)
    # pedestrian walking to the right
    d.ellipse([60, 32, 72, 44], fill=black)
    d.line([(65, 47), (61, 70)], fill=black, width=8)
    d.line([(64, 52), (54, 64)], fill=black, width=5)
    d.line([(65, 52), (75, 61)], fill=black, width=5)
    d.line([(61, 69), (51, 86)], fill=black, width=6)
    d.line([(62, 69), (73, 84)], fill=black, width=6)
    return img.resize((size, size), Image.LANCZOS)


def generate_zebra_textures():
    save(zebra_sign_img(32, (0, 84, 166)), "zebra_sign")
    save(zebra_sign_img(32, (40, 140, 255)), "zebra_sign_lit")
    for name, base in (("zebra_light_on", (255, 246, 214)), ("zebra_light_off", (88, 90, 94))):
        img = Image.new("RGBA", (16, 16), (*base, 255))
        d = ImageDraw.Draw(img)
        # diffuser with a fine grid
        grid = tuple(max(0, c - 22) for c in base)
        for i in range(1, 16, 3):
            d.line([(i, 0), (i, 15)], fill=(*grid, 255))
        d.rectangle([0, 0, 15, 15], outline=(70, 72, 76, 255))
        save(img, name)

    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(icon)
    grey, dark = (190, 196, 202, 255), (110, 116, 122, 255)
    d.rectangle([11, 4, 12, 14], fill=grey)
    d.rectangle([9, 14, 14, 15], fill=dark)
    d.point([(10, 3), (11, 3)], fill=grey)
    d.rectangle([2, 2, 10, 2], fill=grey)
    d.point([(10, 2), (11, 2)], fill=grey)
    d.point([(4, 3)], fill=dark)
    blue, white, black = (30, 105, 210, 255), (250, 250, 250, 255), (25, 25, 28, 255)
    # lamp: blue field with white triangle and pedestrian, the floodlight below
    d.rectangle([1, 4, 7, 10], fill=blue)
    d.point([(4, 5)], fill=white)
    d.line([(3, 6), (5, 6)], fill=white)
    d.line([(3, 7), (5, 7)], fill=white)
    d.line([(2, 8), (6, 8)], fill=white)
    d.line([(2, 9), (6, 9)], fill=white)
    d.point([(4, 6), (4, 7), (3, 8), (5, 8)], fill=black)
    d.line([(2, 11), (6, 11)], fill=(255, 236, 170, 255))
    # sign on the pole
    d.rectangle([8, 9, 10, 11], fill=blue)
    d.point([(9, 10)], fill=white)
    save_item(icon, "crosswalk_mast")


# --- Level crossing ---
# St. Andrew's cross and crossing lights stand on a mast congruent with the signal mast block
# (6.5..9.5 px), so that they can be stacked with signal masts and with each other.

CROSSING_TEXTURES = {
    "particle": tex("signal_mast"),
    "mast": tex("signal_mast"),
    "screen": tex("signal_screen"),
    "backplate": tex("crossing_backplate"),
    "lamp_off": tex("lamp_off"),
    "lamp_red": tex("lamp_red"),
    "lamp_yellow": tex("lamp_yellow"),
    "lamp_red_blink": tex("lamp_red_blink"),
    "st_andrews_cross": tex("st_andrews_cross"),
    "housing": tex("traffic_mast"),
    "concrete": tex("concrete"),
    "boom": tex("crossing_boom"),
}
# crossing light: lamp -> bottom edge (px); lamps 5 px in size, yellow above red
CROSSING_LAMPS = {"yellow": 9, "red": 2.5}


def crossing_model(elements):
    return {"parent": "block/block", "textures": CROSSING_TEXTURES,
            "elements": [{k: v for k, v in e.items() if k != "name"} for e in with_uvs(elements)]}


def crossing_post(height=16):
    return box([6.5, 0, 6.5], [9.5, height, 9.5], "#mast")


def cross_board(angle, z0):
    """One bar of the St. Andrew's cross, rotated around the viewing axis; front and back show the
    sign texture (white with red border)."""
    element = box([-2, 7, z0], [18, 10, z0 + 0.75], "#st_andrews_cross")
    for side in ("north", "south"):
        element["faces"][side] = {"texture": "#st_andrews_cross", "uv": [0, 0, 16, 16]}
    element["rotation"] = {"origin": [8, 8.5, z0], "axis": "z", "angle": angle}
    return element


def st_andrews_cross_elements():
    # two bars slightly offset one behind the other, so that the faces do not overlap in the middle
    return [cross_board(45, 5.25), cross_board(-45, 6)]


def crossing_lamp(vy0, size, texture, lit):
    element = box([8 - size / 2, vy0, 5], [8 + size / 2, vy0 + size, 5.5], "#screen", north=texture)
    hood = box([7.5 - size / 2, vy0 + size, 3.5], [8.5 + size / 2, vy0 + size + 0.5, 5.5], "#screen")
    return [glow(element) if lit else element, hood]


def crossing_light_elements(phase):
    elements = [box([3, 1, 5.5], [13, 15, 6.5], "#screen", north="#backplate")]
    for color, y in CROSSING_LAMPS.items():
        lit = phase == color
        elements += crossing_lamp(y, 5, f"#lamp_{color}" if lit else "#lamp_off", lit)
    return elements


def crossing_flasher_elements(phase):
    lit = phase == "red"
    return [box([3.5, 3, 5.5], [12.5, 13, 6.5], "#screen", north="#backplate"),
            *crossing_lamp(5, 6, "#lamp_red_blink" if lit else "#lamp_off", lit)]


# on a signal mast (CrossingMount): without post, moved to the back block edge, with bracket rods
# up to the mast. Back centered: screen at z = 6.5, St. Andrew's cross at z = 6.75.
CROSSING_MOUNTS = ["none", *MAST_MOUNTS]


def crossing_mounted(elements, mount, post_height, back, arm_heights):
    """Level crossing block free on its own post or flush in front of a signal mast."""
    if mount == "none":
        return [crossing_post(post_height)] + elements
    return support(mount, arm_heights) + shift_z(elements, 16 - back)


# barrier: pivot of the boom like CrossingBarrierBlock.PIVOT_Y/PIVOT_Z
BARRIER_PIVOT = (8, 10, 3.25)


def barrier_housing():
    px, py, pz = BARRIER_PIVOT
    return [box([3, 0, 3], [13, 1, 13], "#concrete"),
            box([4, 1, 4], [12, 14, 13], "#housing"),
            box([5, 14, 5], [11, 14.5, 12], "#housing"),
            # bearing of the boom at the front of the housing
            box([px - 1.5, py - 1.5, 2], [px + 1.5, py + 1.5, 4], "#mast")]


def boom_segment():
    """One block of boom, pivot at the origin: x 0..16, centered on y = 0 and z = 0. Red and white striped on
    all long sides."""
    element = box([0, -1.25, -0.75], [16, 1.25, 0.75], "#boom")
    for side in ("north", "south", "up", "down"):
        element["faces"][side] = {"texture": "#boom", "uv": [0, 0, 16, 16]}
    element["faces"]["west"] = {"texture": "#boom", "uv": [0, 0, 2, 2]}
    element["faces"]["east"] = {"texture": "#boom", "uv": [0, 0, 2, 2]}
    return element


def boom_tip():
    """End cap with red light on both sides (the boom can point left or right)."""
    cap = box([0, -1.5, -1], [1, 1.5, 1], "#boom")
    lamp_box = {"from": [0.1, -1, -1.05], "to": [0.9, 1, 1.05],
                "faces": {f: {"texture": "#lamp_red", "uv": [4, 4, 12, 12]} for f in ("north", "south")}}
    return [cap, glow(lamp_box)]


def controller_elements(active):
    """Control box like the traffic light controller, a status light at the top front (red when switched on)."""
    lamp_box = box([6.5, 12, 2.5], [9.5, 14, 3], "#housing", north="#lamp_red" if active else "#lamp_off")
    return [box([1.5, 0, 2.5], [14.5, 1, 12.5], "#concrete"),
            box([2, 1, 3], [14, 15, 12], "#cabinet", north="#cabinet_front"),
            glow(lamp_box) if active else lamp_box]


def generate_crossing():
    for mount in CROSSING_MOUNTS:
        # one bracket rod at the crossing point of the bars
        write_json(ASSETS / f"models/block/{model_name('st_andrews_cross', mount)}.json",
                   crossing_model(crossing_mounted(st_andrews_cross_elements(), mount, 10, 6.75, [(7.5, 9.5)])))
    write_json(ASSETS / "blockstates/st_andrews_cross.json",
               variants([("mount", CROSSING_MOUNTS)], lambda s: model_name("st_andrews_cross", s["mount"])))
    write_json(ASSETS / "models/item/st_andrews_cross.json", {"parent": f"{MOD_ID}:block/st_andrews_cross"})

    for block, phases, elements, arms in (
            ("crossing_light", ["off", "yellow", "red"], crossing_light_elements, [(3, 5), (11, 13)]),
            ("crossing_flasher", ["off", "red"], crossing_flasher_elements, [(4.5, 6.5), (9.5, 11.5)])):
        for phase in phases:
            for mount in CROSSING_MOUNTS:
                write_json(ASSETS / f"models/block/{model_name(f'{block}_{phase}', mount)}.json",
                           crossing_model(crossing_mounted(elements(phase), mount, 16, 6.5, arms)))
        write_json(ASSETS / f"blockstates/{block}.json",
                   variants([("phase", phases), ("mount", CROSSING_MOUNTS)],
                            lambda s, b=block: model_name(f"{b}_{s['phase']}", s["mount"])))
        write_json(ASSETS / f"models/item/{block}.json", {"parent": f"{MOD_ID}:block/{block}_red"})

    # controller: control box with status light
    cabinet = {"cabinet": tex("traffic_cabinet"), "cabinet_front": tex("crossing_controller_front")}
    for active in ("false", "true"):
        write_json(ASSETS / f"models/block/crossing_controller_{'on' if active == 'true' else 'off'}.json",
                   {**crossing_model(controller_elements(active == "true")),
                    "textures": {**CROSSING_TEXTURES, **cabinet, "particle": tex("traffic_cabinet")}})
    write_json(ASSETS / "blockstates/crossing_controller.json",
               variants([("active", ["false", "true"])],
                        lambda s: f"crossing_controller_{'on' if s['active'] == 'true' else 'off'}"))
    write_json(ASSETS / "models/item/crossing_controller.json", {"parent": f"{MOD_ID}:block/crossing_controller_off"})

    # barrier: drive as block model, the CrossingBarrierRenderer draws the boom from segments
    write_json(ASSETS / "models/block/crossing_barrier.json", crossing_model(barrier_housing()))
    write_json(ASSETS / "blockstates/crossing_barrier.json",
               variants([("side", ["left", "right"]), ("closed", ["false", "true"])], lambda s: "crossing_barrier"))
    write_json(ASSETS / "models/block/crossing_boom.json", crossing_model([boom_segment()]))
    write_json(ASSETS / "models/block/crossing_boom_end.json", crossing_model(boom_tip()))
    # collision under the closed boom: invisible, model only for particles
    write_json(ASSETS / "models/block/crossing_boom_collision.json",
               {"textures": {"particle": tex("crossing_boom")}})
    write_json(ASSETS / "blockstates/crossing_boom_collision.json",
               {"variants": {"": {"model": f"{MOD_ID}:block/crossing_boom_collision"}}})
    # item: drive with a short horizontal boom to the left
    px, py, pz = BARRIER_PIVOT
    item_boom = box([px, py - 1.25, pz - 0.75], [px + 16, py + 1.25, pz + 0.75], "#boom")
    for side in ("north", "south", "up", "down"):
        item_boom["faces"][side] = {"texture": "#boom", "uv": [0, 0, 16, 16]}
    write_json(ASSETS / "models/item/crossing_barrier.json",
               {**crossing_model(barrier_housing() + [item_boom]),
                "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]}}})


def generate_crossing_textures(lamp_img, off, colors):
    r, g, b = colors["red"]
    blink = Image.new("RGBA", (16, 32))
    blink.paste(lamp_img((r, g, b, 255), (r // 2, g // 2, b // 2, 255),
                         (min(255, r + 120), min(255, g + 120), min(255, b + 120), 255)), (0, 0))
    blink.paste(off, (0, 16))
    save(blink, "lamp_red_blink")
    # about 1 Hz like a real flashing light
    write_json(ASSETS / "textures/block/lamp_red_blink.png.mcmeta", {"animation": {"frametime": 10}})

    # contrast screen behind crossing light and flashing light: black with white border
    plate = Image.new("RGBA", (16, 16), (16, 16, 18, 255))
    ImageDraw.Draw(plate).rectangle([0, 0, 15, 15], outline=(235, 235, 235, 255))
    save(plate, "crossing_backplate")

    # St. Andrew's cross bar: white with red border; the texture is stretched to 20 x 3 px,
    # hence wider borders at the top and bottom than at the ends
    cross = Image.new("RGBA", (16, 16), (240, 240, 236, 255))
    d = ImageDraw.Draw(cross)
    d.rectangle([0, 0, 15, 3], fill=(205, 25, 30, 255))
    d.rectangle([0, 12, 15, 15], fill=(205, 25, 30, 255))
    d.rectangle([0, 0, 0, 15], fill=(205, 25, 30, 255))
    d.rectangle([15, 0, 15, 15], fill=(205, 25, 30, 255))
    save(cross, "st_andrews_cross")

    # barrier boom: red and white fields, two per block
    boom = Image.new("RGBA", (16, 16), (240, 240, 236, 255))
    d = ImageDraw.Draw(boom)
    d.rectangle([0, 0, 3, 15], fill=(205, 25, 30, 255))
    d.rectangle([8, 0, 11, 15], fill=(205, 25, 30, 255))
    save(boom, "crossing_boom")

    # front of the level crossing controller: door with a small St. Andrew's cross
    with Image.open(ASSETS / "textures/block/traffic_cabinet_front.png") as base:
        front = base.convert("RGBA")
    d = ImageDraw.Draw(front)
    d.line([(4, 6), (11, 12)], fill=(205, 25, 30, 255), width=2)
    d.line([(4, 12), (11, 6)], fill=(205, 25, 30, 255), width=2)
    save(front, "crossing_controller_front")


def save_item(img, name):
    path = ASSETS / "textures/item" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.exists():
        with Image.open(path) as old:
            if old.size == img.size and old.convert("RGBA").tobytes() == img.convert("RGBA").tobytes():
                return
    img.save(path)


def generate_traffic_textures(lamp_img, off, colors):
    mast = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            v = 168 + (x * 7 + y * 3) % 4 * 3
            mast.putpixel((x, y), (v - 4, v, v + 4, 255))
    save(mast, "traffic_mast")


    r, g, b = colors["yellow"]
    blink = Image.new("RGBA", (16, 32))
    blink.paste(lamp_img((r, g, b, 255), (r // 2, g // 2, b // 2, 255),
                         (min(255, r + 120), min(255, g + 120), min(255, b + 120), 255)), (0, 0))
    blink.paste(off, (0, 16))
    save(blink, "lamp_yellow_blink")
    write_json(ASSETS / "textures/block/lamp_yellow_blink.png.mcmeta", {"animation": {"frametime": 16}})

    # pedestrian symbols: red standing, green walking (pixel figures on black background)
    standing = ["0000001100000000", "0000001100000000", "0000000000000000", "0000011110000000",
                "0000111111000000", "0001011110100000", "0001011110100000", "0001011110100000",
                "0000011110000000", "0000011110000000", "0000010010000000", "0000010010000000",
                "0000010010000000", "0000010010000000", "0000110011000000", "0000000000000000"]
    walking = ["0000000110000000", "0000000110000000", "0000000000000000", "0000001111000000",
               "0000011111100000", "0000101111010000", "0001001111001000", "0000001111000100",
               "0000001111000000", "0000010001000000", "0000100000100000", "0000100000010000",
               "0001000000010000", "0001000000001000", "0011000000001100", "0000000000000000"]
    for color, rows, on in (("red", standing, (255, 45, 35)), ("green", walking, (60, 255, 120))):
        for state, fill in (("on", on), ("off", tuple(c // 5 + 30 for c in on))):
            img = Image.new("RGBA", (16, 16), (14, 14, 16, 255))
            for y, row in enumerate(rows):
                for x, bit in enumerate(row):
                    if bit == "1":
                        img.putpixel((x + 1, y), (*fill, 255))
            save(img, f"ped_{color}_{state}")

    cabinet = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            v = 150 + (x * 3 + y * 5) % 4 * 2
            cabinet.putpixel((x, y), (v - 10, v - 2, v - 6, 255))
    save(cabinet, "traffic_cabinet")
    front = cabinet.copy()
    d = ImageDraw.Draw(front)
    d.rectangle([1, 1, 14, 14], outline=(105, 112, 108, 255))  # door
    d.line([(8, 2), (8, 13)], fill=(105, 112, 108, 255))  # two leaves
    d.rectangle([6, 7, 6, 9], fill=(60, 60, 60, 255))  # handles
    d.rectangle([10, 7, 10, 9], fill=(60, 60, 60, 255))
    for y in (3, 5):
        d.line([(3, y), (6, y)], fill=(110, 118, 112, 255))  # ventilation
        d.line([(10, y), (13, y)], fill=(110, 118, 112, 255))
    save(front, "traffic_cabinet_front")

    generate_zebra_textures()

    # item images
    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(icon)
    grey, dark = (190, 196, 202, 255), (110, 116, 122, 255)
    d.rectangle([11, 4, 12, 14], fill=grey)
    d.rectangle([9, 14, 14, 15], fill=dark)
    d.point([(10, 3), (11, 3)], fill=grey)
    d.rectangle([2, 2, 10, 2], fill=grey)
    d.point([(10, 2), (11, 2)], fill=grey)
    d.rectangle([3, 3, 3, 3], fill=dark)
    d.rectangle([2, 4, 4, 11], fill=(20, 20, 22, 255))
    for y, c in ((5, (230, 40, 30)), (7, (240, 190, 30)), (9, (40, 220, 90))):
        d.point([(3, y)], fill=(*c, 255))
    save_item(icon, "traffic_mast")

    tool = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(tool)
    d.line([(11, 0), (11, 3)], fill=(60, 60, 64, 255))
    d.rectangle([4, 3, 12, 15], fill=(235, 180, 40, 255), outline=(120, 85, 20, 255))
    d.rectangle([5, 4, 11, 8], fill=(18, 22, 26, 255))
    d.line([(6, 5), (8, 5)], fill=(220, 50, 40, 255))
    d.line([(6, 6), (9, 6)], fill=(240, 190, 30, 255))
    d.line([(6, 7), (10, 7)], fill=(40, 210, 90, 255))
    for x, y in ((6, 10), (8, 10), (10, 10), (6, 12), (8, 12), (10, 12)):
        d.point([(x, y)], fill=(70, 70, 74, 255))
    save_item(tool, "traffic_linker")


# --- Custom models from Blockbench (tools/models/<block>.json, format "Java Block/Item") ---

# element names (or group names) with a special role; an appended number is allowed ("arm2", "lamp_red3")
OVERLAY_MARKERS = ("ident_light", "zs1", "zs7", "zs2v", "zs2", "zs6", "zs3v", "zs3")
ROLE = re.compile(r"^(mast|arm|base|" + "|".join(OVERLAY_MARKERS) + r")\d*$")
LAMP = re.compile(r"^lamp_([a-z_]*[a-z])\d*$")
ANGLES = {-45, -22.5, 0, 22.5, 45}


def signal_lamps():
    """Block -> allowed lamp names."""
    lamps = {"hv_main_signal": set(HV_MAIN["lamps"]), "hv_distant_signal": set(HV_VOR["lamps"]),
             "hv_combined_signal": set(HV_COMBINED["lamps"]) | set(HV_COMBINED["vr_lamps"]), "sh_shunting_signal": set(SH_LAMPS)}
    lamps.update({name: set(spec["lamps"]) for name, spec in KS_TYPES.items()})
    lamps.update({name: set() for name in MAST_BLOCKS})  # signal mast blocks: solid body only
    return lamps


def role_of(label):
    """("lamp", key), (role, None) or None."""
    if m := LAMP.match(label):
        return "lamp", m.group(1)
    if m := ROLE.match(label):
        return m.group(1), None
    return None


class BlockbenchModel:
    """Exported Blockbench model. The screen faces north, as with the built-in models.

    Roles via the element or group name:
      lamp_<name>  lamp; the north face becomes the lamp texture (on/off) per aspect
      mast         only visible when free-standing (otherwise brackets); if missing, the built-in mast is used
      arm          marker: height of the wall brackets, not drawn itself
      base         light shunting signal only: base, if it does not stand on a signal mast
      ident_light, zs1, zs7, zs2, zs2v, zs6, zs3, zs3v
                   marker: position of the overlay indicator; the script draws lamp or box
                   and symbol there (zs1/zs7: one element per lamp)
    Everything else is solid signal body.
    """

    def __init__(self, path, block, lamp_names):
        self.path = path
        data = json.loads(path.read_text(encoding="utf-8"))
        self.display = data.get("display")
        self.textures = {key: self.texture_ref(value) for key, value in data.get("textures", {}).items()}
        self.body, self.lamps, self.mast, self.arm_heights, self.base = [], [], [], [], []
        self.overlay = {}  # marker -> elements
        group_role = {}
        self.collect_groups(data.get("groups", []), None, group_role)

        tall = block in TALL_BLOCKS
        for i, raw in enumerate(data.get("elements", [])):
            label = raw.get("name", f"#{i}")
            role = role_of(raw.get("name", "")) or group_role.get(i)
            element = self.clean(raw, label)
            if role is None:
                self.body.append(element)
            elif role[0] == "lamp":
                if role[1] not in lamp_names:
                    self.fail(f"Lamp '{label}' does not exist on {block}. Allowed: "
                              + ", ".join(f"lamp_{n}" for n in sorted(lamp_names)))
                if "north" not in element["faces"]:
                    self.fail(f"Lamp '{label}' needs a north face (the screen side)")
                self.lamps.append((role[1], element))
            elif role[0] == "mast":
                self.mast.append(element)
            elif role[0] == "arm":
                self.arm_heights.append((element["from"][1], element["to"][1]))
            elif role[0] == "base":
                self.base.append(element)
            else:
                self.overlay.setdefault(role[0], []).append(element)

        missing = lamp_names - {key for key, _ in self.lamps}
        if missing:
            self.warn("no lamp for " + ", ".join(f"lamp_{n}" for n in sorted(missing))
                      + " – aspects with these lamps stay dark there")
        if block == "sh_shunting_signal" and (self.mast or self.arm_heights):
            self.warn("mast/arm are not used by the light shunting signal (its base is 'base')")
        if block != "sh_shunting_signal" and self.base:
            self.warn("'base' only exists for the light shunting signal; these elements are ignored")
        allowed = {k for k in OVERLAYS.get(block, {}) if k in OVERLAY_MARKERS}
        for key in sorted(set(self.overlay) - allowed):
            self.warn(f"{block} has no indicator '{key}'; marker is ignored")
            del self.overlay[key]
        for key in sorted(allowed - set(self.overlay)):
            self.warn(f"no marker '{key}' – the indicator sits where the built-in model has it")
        for key, markers in self.overlay.items():
            if key not in ("zs1", "zs7") and len(markers) > 1:
                self.warn(f"several markers '{key}' – only the first one counts")
        head = self.body + [e for _, e in self.lamps]
        if block != "sh_shunting_signal" and block not in MAST_BLOCKS and head and max(e["to"][2] for e in head) > 6.5:
            self.warn("signal head reaches behind z = 6.5 – on a wall or signal mast it sticks out over the block edge")
        top = 32 if tall else 16
        if any(e["to"][1] > top for e in self.body + self.mast + [e for _, e in self.lamps]):
            self.warn(f"elements reach beyond {top} px" + ("" if tall else
                      " – the signal is only one block tall, the block above may hide them."))

    def fail(self, message):
        sys.exit(f"Error in {self.path.name}: {message}")

    def warn(self, message):
        print(f"Note on {self.path.name}: {message}")

    def collect_groups(self, nodes, inherited, result):
        """Group names pass their role on to all contained elements (innermost group wins)."""
        for node in nodes:
            if isinstance(node, dict):
                self.collect_groups(node.get("children", []), role_of(node.get("name", "")) or inherited, result)
            elif inherited:
                result[node] = inherited

    def texture_ref(self, value):
        """Translate a texture path from the export into a mod reference; foreign paths -> file name."""
        if isinstance(value, dict):  # {"sprite": ..., "force_translucent": true}
            value = value["sprite"]
        if value.startswith("#") or (":" in value and not re.match(r"^[A-Za-z]:[\\/]", value)):
            ref = value
        else:
            ref = tex(re.split(r"[\\/]", value)[-1].removesuffix(".png"))
        if ref.startswith(f"{MOD_ID}:block/"):
            name = ref.split("/", 1)[1]
            if not any((d / f"{name}.png").exists() for d in (ASSETS / "textures/block", BB_TEXTURES)):
                self.warn(f"texture '{name}.png' not found – put it into tools/models/textures/")
        return ref

    def clean(self, raw, label):
        element = {k: copy.deepcopy(v) for k, v in raw.items() if k not in ("name", "color", "light_emission")}
        if raw.get("light_emission"):
            # vanilla field only from 1.21.2; NeoForge 1.21.1 only understands neoforge_data
            element.setdefault("neoforge_data", {"block_light": raw["light_emission"],
                                                 "sky_light": raw["light_emission"]})
        rotation = element.get("rotation")
        if rotation is not None and rotation.get("angle") == 0 and not rotation.get("rescale"):
            # Blockbench writes the pivot even without rotation; without rotation the element can be cut
            del element["rotation"]
            rotation = None
        if rotation is not None:
            if "angle" not in rotation:
                self.fail(f"'{label}' is rotated around several axes; Minecraft 1.21.1 only allows one")
            if rotation["angle"] not in ANGLES:
                self.fail(f"'{label}' is rotated by {rotation['angle']}°; allowed are -45, -22.5, 0, 22.5, 45")
        if any(not -16 <= c <= 32 for c in element["from"] + element["to"]):
            self.fail(f"'{label}' lies outside of -16..32 px")
        for side, face in element.get("faces", {}).items():
            ref = face.get("texture", "")
            if ref.startswith("#") and ref[1:] not in self.textures and ref[1:] not in TEXTURES:
                self.warn(f"'{label}' ({side}) uses unknown texture variable {ref}")
        return element

    def lamps_for(self, lit):
        """Lamps for an aspect; lit as in main_screen."""
        result = []
        for key, element in self.lamps:
            element = copy.deepcopy(element)
            on = key in lit
            face = element["faces"]["north"]
            face["texture"] = f"#lamp_{lamp_color(lit, key)}" if on else "#lamp_off"
            face["uv"] = [0, 0, 16, 16]  # whole lamp texture, regardless of the UV in Blockbench
            if not on:
                # a dark lamp is shaded normally, even if it is set up as lit in Blockbench
                element.pop("shade", None)
                element.pop("neoforge_data", None)
            result.append(glow(element) if on else element)
        return result

    def support(self, mount, arm_heights, height):
        if mount == "none":
            return copy.deepcopy(self.mast) if self.mast else [post(height)]
        return support(mount, self.arm_heights or arm_heights, height)

    def assemble(self, lit, mount, arm_heights, height):
        head = copy.deepcopy(self.body) + self.lamps_for(lit)
        return fit_mast(self.support(mount, arm_heights, height) + shift_z(head, FLUSH_SHIFT if mount in FLUSH else 0))


def load_blockbench():
    lamps = signal_lamps()
    models = {}
    for path in sorted(BB_DIR.glob("*.json")):
        if path.stem not in lamps:
            print(f"Note: {path.name} matches no signal ({', '.join(sorted(lamps))}) – ignored")
            continue
        models[path.stem] = BlockbenchModel(path, path.stem, lamps[path.stem])
        print(f"Blockbench model: {path.name}")
    return models


def copy_bb_textures():
    """Custom textures (also replacements for placeholders like lamp_red.png) into the resource directory."""
    for path in sorted(BB_TEXTURES.glob("*.png")) + sorted(BB_TEXTURES.glob("*.png.mcmeta")):
        target = ASSETS / "textures/block" / path.name
        if not target.exists() or target.read_bytes() != path.read_bytes():
            shutil.copyfile(path, target)


def template_texture(name):
    # Blockbench loads absolute Windows paths directly and exports them as create_railway_systems:block/...
    if os.name == "nt":
        return (ASSETS / "textures/block" / f"{name}.png").resolve().as_posix()
    return tex(name)


def overlay_markers(name):
    """Overlay indicators of a built-in signal as named markers for the template."""
    elements = []
    for key, place in OVERLAYS.get(name, {}).items():
        if key == "ident_light":
            elements.append(lamp(*place, "white", True, name=key))
        elif key in ("zs1", "zs7"):
            elements += [lamp(*p, "white" if key == "zs1" else "yellow", True, name=key) for p in place]
        elif key in OVERLAY_MARKERS:
            elements += zs_box(*place, name=key)
    return elements


def write_templates():
    """Built-in signals as a Blockbench starting point, all lamps on, markers named."""
    every = {name: set(lamps) for name, lamps in signal_lamps().items()}
    templates = {
        "hv_main_signal": main_signal_elements(every["hv_main_signal"], "none")
        + arm_markers(HV_MAIN["arms"]),
        "hv_distant_signal": distant_signal_elements(every["hv_distant_signal"], "none") + arm_markers(HV_VOR["arms"]),
        "hv_combined_signal": combined_signal_elements(every["hv_combined_signal"], "none")
        + arm_markers(HV_COMBINED["arms"]),
        "sh_shunting_signal": shunting_signal_foot(False) + shunting_signal_head(every["sh_shunting_signal"]),
        **{name: builtin() for name, builtin in MAST_BLOCKS.items()},
    }
    for name, spec in KS_TYPES.items():
        height = 32 if spec.get("tall") else 16
        elements = support("none", spec["arms"], height) + arm_markers(spec["arms"])
        templates[name] = elements + spec["extras"]() + ks_screen(spec, every[name])

    for name, elements in templates.items():
        elements = elements + overlay_markers(name)
        used = sorted({f["texture"][1:] for e in elements for f in e["faces"].values()})
        template = {"textures": {"particle": template_texture("signal_screen"),
                                 **{key: template_texture(TEXTURES[key].split("/", 1)[1]) for key in used}},
                    "elements": [{k: v for k, v in e.items() if k != "neoforge_data"} for e in elements]}
        if name in TALL_BLOCKS:
            template["display"] = TALL_ITEM_DISPLAY
        write_json(BB_TEMPLATES / f"{name}.json", template)
    print("Templates written to", BB_TEMPLATES)


# --- Textures (16x16 placeholder pixel art) ---

def save(img, name):
    path = ASSETS / "textures/block" / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.exists():
        with Image.open(path) as old:
            # do not rewrite identical pixels: other Pillow versions encode PNGs differently
            if old.size == img.size and old.convert("RGBA").tobytes() == img.convert("RGBA").tobytes():
                return
    img.save(path)


DIGITS = {
    1: ["010", "110", "010", "010", "111"], 2: ["111", "001", "111", "100", "111"],
    3: ["111", "001", "011", "001", "111"], 4: ["101", "101", "111", "001", "001"],
    5: ["111", "100", "111", "001", "111"], 6: ["111", "100", "111", "101", "111"],
    7: ["111", "001", "010", "010", "010"], 8: ["111", "101", "111", "101", "111"],
    9: ["111", "101", "111", "001", "111"],
}


# letters of the route indicators Zs2/Zs2v in the same 3x5 grid
LETTER_GLYPHS = {
    "A": ["010", "101", "111", "101", "101"], "B": ["110", "101", "110", "101", "110"],
    "C": ["011", "100", "100", "100", "011"], "D": ["110", "101", "101", "101", "110"],
    "E": ["111", "100", "110", "100", "111"], "F": ["111", "100", "110", "100", "100"],
    "G": ["011", "100", "101", "101", "011"], "H": ["101", "101", "111", "101", "101"],
    "I": ["111", "010", "010", "010", "111"], "J": ["001", "001", "001", "101", "010"],
    "K": ["101", "101", "110", "101", "101"], "L": ["100", "100", "100", "100", "111"],
    "M": ["101", "111", "111", "101", "101"], "N": ["110", "101", "101", "101", "101"],
    "O": ["010", "101", "101", "101", "010"], "P": ["110", "101", "110", "100", "100"],
    "Q": ["010", "101", "101", "110", "011"], "R": ["110", "101", "110", "101", "101"],
    "S": ["011", "100", "010", "001", "110"], "T": ["111", "010", "010", "010", "010"],
    "U": ["101", "101", "101", "101", "111"], "V": ["101", "101", "101", "101", "010"],
    "W": ["101", "101", "111", "111", "101"], "X": ["101", "101", "010", "101", "101"],
    "Y": ["101", "101", "010", "010", "010"], "Z": ["111", "001", "010", "100", "111"],
}


def glyph_img(rows, color):
    """Symbol of a light indicator (3x5 grid, scaled three times) on a dark background."""
    img = Image.new("RGBA", (16, 16), (18, 18, 20, 255))
    for row, bits in enumerate(rows):
        for col, bit in enumerate(bits):
            if bit == "1":
                x, y = 4 + col * 3, 1 + row * 3
                ImageDraw.Draw(img).rectangle([x, y, x + 2, y + 2], fill=color)
    return img


def generate_textures():
    # borderless, so that screens split at block borders show no seam
    screen = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            v = 21 + (x * 5 + y * 3) % 3
            screen.putpixel((x, y), (v, v, v + 2, 255))
    save(screen, "signal_screen")

    mast = Image.new("RGBA", (16, 16))
    for x in range(16):
        shade = 120 + int(30 * (1 - abs(x - 6) / 8))
        for y in range(16):
            mast.putpixel((x, y), (shade, shade + 4, shade + 8, 255))
    save(mast, "signal_mast")

    # mast sign white-red-white: three equally sized fields
    sign = Image.new("RGBA", (16, 16), (240, 240, 240, 255))
    d = ImageDraw.Draw(sign)
    d.rectangle([0, 5, 15, 10], fill=(200, 20, 30, 255))
    d.rectangle([0, 0, 15, 15], outline=(20, 20, 20, 255))
    save(sign, "mast_sign_hp")

    # mast sign with a yellow triangle pointing down below it (multi-section signal)
    ms = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(ms)
    d.rectangle([0, 0, 15, 11], fill=(240, 240, 240, 255), outline=(20, 20, 20, 255))
    d.rectangle([1, 4, 14, 7], fill=(200, 20, 30, 255))
    d.polygon([(2, 12), (13, 12), (8, 15), (7, 15)], fill=(250, 200, 30, 255))
    save(ms, "mast_sign_ms")

    concrete = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            v = 150 + ((x * 7 + y * 13) % 5) * 6 - (8 if (x + y * 3) % 7 == 0 else 0)
            concrete.putpixel((x, y), (v, v, v - 6, 255))
    save(concrete, "concrete")

    plate = Image.new("RGBA", (16, 16), (245, 245, 245, 255))
    d = ImageDraw.Draw(plate)
    d.rectangle([0, 0, 15, 15], outline=(20, 20, 20, 255))
    for x0 in (3, 7, 11):  # stylized digits
        d.rectangle([x0, 5, x0 + 2, 10], outline=(20, 20, 20, 255))
    save(plate, "number_plate")

    colors = {"red": (255, 40, 30), "green": (40, 255, 110), "yellow": (255, 200, 40), "white": (225, 230, 255)}

    def lamp_img(core, ring, highlight):
        img = Image.new("RGBA", (16, 16), (21, 21, 23, 255))
        d = ImageDraw.Draw(img)
        d.ellipse([0, 0, 15, 15], fill=ring)
        d.ellipse([2, 2, 13, 13], fill=core)
        if highlight:
            d.ellipse([4, 4, 8, 8], fill=highlight)
        return img

    off = lamp_img((48, 48, 52, 255), (30, 30, 33, 255), None)
    save(off, "lamp_off")

    # flashing green: two frames (on/off) as an animated texture
    r, g, b = colors["green"]
    blink = Image.new("RGBA", (16, 32))
    blink.paste(lamp_img((r, g, b, 255), (r // 2, g // 2, b // 2, 255),
                         (min(255, r + 120), min(255, g + 120), min(255, b + 120), 255)), (0, 0))
    blink.paste(off, (0, 16))
    save(blink, "lamp_green_blink")
    write_json(ASSETS / "textures/block/lamp_green_blink.png.mcmeta", {"animation": {"frametime": 10}})

    r, g, b = colors["white"]
    white_blink = Image.new("RGBA", (16, 32))
    white_blink.paste(lamp_img((r, g, b, 255), (r // 2, g // 2, b // 2, 255), (255, 255, 255, 255)), (0, 0))
    white_blink.paste(off, (0, 16))
    save(white_blink, "lamp_white_blink")
    write_json(ASSETS / "textures/block/lamp_white_blink.png.mcmeta", {"animation": {"frametime": 10}})

    # Zs6: white row of light dots from top left to bottom right
    zs6 = Image.new("RGBA", (16, 16), (18, 18, 20, 255))
    d = ImageDraw.Draw(zs6)
    for i in range(6):
        x, y = 2 + i * 2, 1 + i * 2.5
        d.rectangle([x, int(y), x + 1, int(y) + 1], fill=(240, 240, 255, 255))
    save(zs6, "zs6_on")

    # Zs8: row of light dots of the Zs6, flashing (two frames on/off)
    zs8 = Image.new("RGBA", (16, 32), (18, 18, 20, 255))
    zs8.paste(zs6, (0, 0))
    save(zs8, "zs8_on")
    write_json(ASSETS / "textures/block/zs8_on.png.mcmeta", {"animation": {"frametime": 10}})

    zs = Image.new("RGBA", (16, 16), (18, 18, 20, 255))
    ImageDraw.Draw(zs).rectangle([0, 0, 15, 15], outline=(50, 50, 54, 255))
    save(zs, "zs_box")
    for n in SPEEDS:
        save(glyph_img(DIGITS[n], (240, 240, 240, 255)), f"zs3_{n}")
        save(glyph_img(DIGITS[n], (255, 200, 40, 255)), f"zs3v_{n}")
    for n in LETTERS:
        rows = LETTER_GLYPHS[chr(ord("A") + n - 1)]
        save(glyph_img(rows, (240, 240, 240, 255)), f"zs2_{n}")
        save(glyph_img(rows, (255, 200, 40, 255)), f"zs2v_{n}")

    ne2 = Image.new("RGBA", (16, 16), (245, 245, 245, 255))
    d = ImageDraw.Draw(ne2)
    d.rectangle([0, 0, 15, 15], outline=(15, 15, 15, 255), width=2)
    d.line([(2, 2), (8, 8), (13, 2)], fill=(15, 15, 15, 255), width=2)
    d.line([(2, 13), (8, 8), (13, 13)], fill=(15, 15, 15, 255), width=2)
    save(ne2, "ne2")

    # semaphore arm: red with white border at the front, white with dark border at the back
    arm = Image.new("RGBA", (16, 16), (196, 24, 32, 255))
    ImageDraw.Draw(arm).rectangle([0, 0, 15, 15], outline=(240, 240, 240, 255), width=2)
    save(arm, "semaphore_arm")
    arm_back = Image.new("RGBA", (16, 16), (232, 232, 228, 255))
    ImageDraw.Draw(arm_back).rectangle([0, 0, 15, 15], outline=(40, 40, 44, 255))
    save(arm_back, "semaphore_arm_back")
    for name, (r, g, b) in colors.items():
        save(lamp_img((r, g, b, 255), (r // 2, g // 2, b // 2, 255),
                      (min(255, r + 120), min(255, g + 120), min(255, b + 120), 255)), f"lamp_{name}")
    generate_traffic_textures(lamp_img, off, colors)
    generate_crossing_textures(lamp_img, off, colors)


if __name__ == "__main__":
    if "--templates" in sys.argv[1:]:
        write_templates()
        sys.exit()
    BLOCKBENCH.update(load_blockbench())
    generate_models()
    generate_ks()
    generate_form()
    generate_overlays()
    generate_traffic()
    generate_crossing()
    generate_data()
    generate_recipes()
    generate_textures()
    copy_bb_textures()
    # remove models of earlier runs (e.g. after switching between Blockbench and built-in model);
    # block/overlay is cleaned up by generate_overlays() itself
    folders = [ASSETS / f for f in ("blockstates", "models/block", "models/item")]
    folders += [DATA / MOD_ID / "recipe", DATA / MOD_ID / "advancement/recipes/redstone"]
    for folder in folders:
        for path in folder.glob("*.json"):
            if path.resolve() not in WRITTEN:
                path.unlink()
    print("Assets generated in", ROOT)
