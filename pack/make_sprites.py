"""Writes the 9x9 skull sprites for the locator bar. '#' is white (tinted by the waypoint colour), '+' black outline.

usage: python3 -I make_sprites.py   (writes into assets/ next to this file)
"""
import json, pathlib, struct, zlib

SPRITES = {
    # near: full skull with eyes and teeth
    "grave_0": [
        ".+++++++.",
        "+#######+",
        "+#######+",
        "+#++#++#+",
        "+#++#++#+",
        "+#######+",
        ".+#+#+#+.",
        "..+#+#+..",
        "...+++...",
    ],
    # far: smaller skull
    "grave_1": [
        ".........",
        "..+++++..",
        ".+#####+.",
        ".+#+#+#+.",
        ".+#####+.",
        "..+#+#+..",
        "...+++...",
        ".........",
        ".........",
    ],
}
COLORS = {".": (0, 0, 0, 0), "#": (255, 255, 255, 255), "+": (0, 0, 0, 255)}
ROOT = pathlib.Path(__file__).resolve().parent / "assets" / "graves"


def png(path, rows):
    raw = b"".join(b"\x00" + b"".join(bytes(COLORS[c]) for c in r) for r in rows)
    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    w, h = len(rows[0]), len(rows)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


for name, rows in SPRITES.items():
    assert len(rows) == 9 and all(len(r) == 9 for r in rows), name
    png(ROOT / "textures" / "gui" / "sprites" / "hud" / "locator_bar_dot" / f"{name}.png", rows)
style = {"near_distance": 64, "far_distance": 512, "sprites": ["graves:grave_0", "graves:grave_1"]}
(ROOT / "waypoint_style").mkdir(parents=True, exist_ok=True)
(ROOT / "waypoint_style" / "grave.json").write_text(json.dumps(style, indent=2) + "\n")
print("ok")
