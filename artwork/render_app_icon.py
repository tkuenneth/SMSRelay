"""Draws the SMS Relay icon.

SMS Relay forwards the messages and missed calls that reach a phone to an email address, and
the icon says so: a phone, leaning to the right as in his drawing of 2015, carries a letter on
its screen, with three senders feeding it in from above and three recipients taking it on
below, each of them a small ring on a line. The phone is new, the drawing on it is his, traced from
artwork/app_icon_by_hand_2015.png and kept in app_icon_drawing.py.

The script writes the SVG of the whole icon, the single colour version the system tints, the
three launcher layers and the store icon, and every run writes the same bytes. The launcher
layers follow Google's adaptive icon: a square of 108 units of which only the middle circle of
66 is never clipped, so the phone is made small enough for all four of its corners to stay
inside that circle: 31 units wide and 58 tall in the square of 108, with lilac all around it.
The store icon follows Google's keyline, where the artwork spans 384 of its 512 pixels.
"""

import math
import pathlib
import subprocess
import sys

from app_icon_drawing import (
    THE_HOLES_THAT_LEAVE_THE_ENVELOPES_BORDER_FLAP_AND_FOLDS_AS_LINES,
    THE_BAR_LEGS_AND_RING_EDGES_OF_THE_THREE_SENDERS_ABOVE,
    THE_BAR_LEGS_AND_RING_EDGES_OF_THE_THREE_RECIPIENTS_BELOW,
    THE_BODY_OF_THE_ENVELOPE,
    THE_HOLES_THAT_OPEN_THE_THREE_RECIPIENTS_BELOW,
    THE_HOLES_THAT_OPEN_THE_THREE_SENDERS_ABOVE,
)

DARK_INDIGO = "#231167"
SCREEN_GREY = "#DEDEDE"
DRAWING_BLACK = "#000000"
PALE_LILAC_GROUND = "#F2EEFB"

PHONE_LEANS_ITS_TOP_TO_THE_RIGHT_BY_DEGREES = 14.9
CASE_WIDTH = 216.0
CASE_HEIGHT = 400.0
CASE_CORNER = 34.0
BEND_OF_A_QUARTER_CIRCLE = 0.5523
BEZEL = 11.0
CAMERA_RADIUS = 4.5
CAMERA_BELOW_THE_TOP_EDGE = 21.0
DRAWING_WIDTH = 68.81
DRAWING_HEIGHT = 100.0
DRAWING_SHARE_OF_THE_SCREEN_WIDTH = 0.88

SAFE_CIRCLE_IN_LAYER_UNITS = 66.0
LAYER_UNITS = 108.0
STORE_ICON_PIXELS = 512
KEYLINE_IN_STORE_PIXELS = 384

ROOT = pathlib.Path(__file__).resolve().parent.parent
ARTWORK = ROOT / "artwork"
DRAWABLE = ROOT / "app/src/main/res/drawable"
MIPMAP = ROOT / "app/src/main/res/mipmap-anydpi"
STORE_ICON = ROOT / "app/src/main/ic_launcher-playstore.png"

def outline_placed_by(path, place):
    """walks an outline and hands every point to the placement, which sizes and leans it"""
    pieces = path.split()
    out = []
    index = 0
    while index < len(pieces):
        letter = pieces[index]
        out.append(letter)
        count = {"M": 1, "L": 1, "C": 3, "Z": 0}[letter]
        for step in range(count):
            x = float(pieces[index + 1 + step * 2])
            y = float(pieces[index + 2 + step * 2])
            px, py = place(x, y)
            out.append(f"{px:.2f}")
            out.append(f"{py:.2f}")
        index += 1 + count * 2
    return " ".join(out)


def leaning(scale, centre_x, centre_y, offset_x, offset_y):
    """hands back a placement: it sizes a part, puts it where it belongs and tips it to the right"""
    radians = math.radians(PHONE_LEANS_ITS_TOP_TO_THE_RIGHT_BY_DEGREES)
    cos, sin = math.cos(radians), math.sin(radians)

    def place(x, y):
        x, y = x * scale + offset_x, y * scale + offset_y
        dx, dy = x - centre_x, y - centre_y
        return centre_x + dx * cos - dy * sin, centre_y + dx * sin + dy * cos

    return place


def square(side):
    """the plain square the launcher's background layer is"""
    return rounded_rectangle(0, 0, side, side, 0)


def rounded_rectangle(x, y, width, height, radius):
    """a case with rounded corners, drawn as four sides and four bends"""
    r = radius
    bend = r * BEND_OF_A_QUARTER_CIRCLE
    right, bottom = x + width, y + height
    return " ".join([
        f"M {x + r:.2f} {y:.2f}",
        f"L {right - r:.2f} {y:.2f}",
        f"C {right - r + bend:.2f} {y:.2f} {right:.2f} {y + r - bend:.2f} {right:.2f} {y + r:.2f}",
        f"L {right:.2f} {bottom - r:.2f}",
        f"C {right:.2f} {bottom - r + bend:.2f} {right - r + bend:.2f} {bottom:.2f} {right - r:.2f} {bottom:.2f}",
        f"L {x + r:.2f} {bottom:.2f}",
        f"C {x + r - bend:.2f} {bottom:.2f} {x:.2f} {bottom - r + bend:.2f} {x:.2f} {bottom - r:.2f}",
        f"L {x:.2f} {y + r:.2f}",
        f"C {x:.2f} {y + r - bend:.2f} {x + r - bend:.2f} {y:.2f} {x + r:.2f} {y:.2f}",
        "Z",
    ])


def every_part_of_the_icon(size, case_height):
    """every part of the icon, each in the place it belongs, for a square of the given size:
    the case in portrait before it leans, its screen, the front camera as one dark dot that sits
    alone in the grey above the drawing,
    and his drawing, the only other thing the screen shows. The drawing is sized by the screen's
    width, so grey is left above and below it, and it leans with the phone rather than standing
    upright on the screen"""
    case_width = CASE_WIDTH / CASE_HEIGHT * case_height
    unit = case_height / CASE_HEIGHT
    case_x = (size - case_width) / 2
    case_y = (size - case_height) / 2
    bezel = BEZEL * unit
    screen_x, screen_y = case_x + bezel, case_y + bezel
    screen_width, screen_height = case_width - 2 * bezel, case_height - 2 * bezel

    drawing_scale = screen_width * DRAWING_SHARE_OF_THE_SCREEN_WIDTH / DRAWING_WIDTH
    drawing_x = screen_x + (screen_width - DRAWING_WIDTH * drawing_scale) / 2
    drawing_y = screen_y + (screen_height - DRAWING_HEIGHT * drawing_scale) / 2
    onto_the_screen = leaning(drawing_scale, size / 2, size / 2, drawing_x, drawing_y)
    onto_the_icon = leaning(1.0, size / 2, size / 2, 0.0, 0.0)

    return {
        "case": outline_placed_by(rounded_rectangle(case_x, case_y, case_width, case_height,
                                        CASE_CORNER * unit), onto_the_icon),
        "screen": outline_placed_by(rounded_rectangle(screen_x, screen_y, screen_width, screen_height,
                                          (CASE_CORNER - BEZEL) * unit), onto_the_icon),
        "camera": onto_the_icon(size / 2, case_y + CAMERA_BELOW_THE_TOP_EDGE * unit) + (CAMERA_RADIUS * unit,),
        "drawing": " ".join(outline_placed_by(part, onto_the_screen) for part in (
            THE_BAR_LEGS_AND_RING_EDGES_OF_THE_THREE_SENDERS_ABOVE,
            THE_HOLES_THAT_OPEN_THE_THREE_SENDERS_ABOVE,
            THE_BODY_OF_THE_ENVELOPE,
            THE_HOLES_THAT_LEAVE_THE_ENVELOPES_BORDER_FLAP_AND_FOLDS_AS_LINES,
            THE_BAR_LEGS_AND_RING_EDGES_OF_THE_THREE_RECIPIENTS_BELOW,
            THE_HOLES_THAT_OPEN_THE_THREE_RECIPIENTS_BELOW,
        )),
    }


def case_height_that_spans(span):
    """how tall the case may be for the leaning phone's bounding box to reach that span in its
    longer direction, which is how the store icon meets Google's keyline"""
    radians = math.radians(PHONE_LEANS_ITS_TOP_TO_THE_RIGHT_BY_DEGREES)
    cos, sin = abs(math.cos(radians)), abs(math.sin(radians))
    ratio = CASE_WIDTH / CASE_HEIGHT
    return span / max(ratio * cos + sin, ratio * sin + cos)


def case_height_that_fits_a_circle(diameter):
    """how tall the case may be for all four of its corners to stay inside a circle of that
    diameter, which is what the adaptive icon's safe zone asks: the lean does not matter, since
    a rotated rectangle keeps the same corner distance"""
    return diameter / math.hypot(CASE_WIDTH / CASE_HEIGHT, 1.0)


def svg(size, case_height, ground):
    """the whole icon; the drawing is filled with evenodd, which is what opens the rings
    and leaves the envelope as lines instead of a black slab"""
    picture = every_part_of_the_icon(size, case_height)
    camera_x, camera_y, camera_r = picture["camera"]
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{size:g}" height="{size:g}" viewBox="0 0 {size:g} {size:g}">
<rect width="{size:g}" height="{size:g}" fill="{ground}"/>
<path d="{picture['case']}" fill="{DARK_INDIGO}"/>
<path d="{picture['screen']}" fill="{SCREEN_GREY}"/>
<circle cx="{camera_x:.2f}" cy="{camera_y:.2f}" r="{camera_r:.2f}" fill="{DARK_INDIGO}"/>
<path d="{picture['drawing']}" fill="{DRAWING_BLACK}" fill-rule="evenodd"/>
</svg>
"""


def monochrome_svg():
    """one colour for the system to tint: no screen and no camera, the case and his drawing in
    one path. Even-odd then counts the case, a ring and its hole as three coverings, so a ring's
    inside and the envelope's panels come back solid: this layer is a silhouette with the lines
    knocked out, not the line art of the colour version"""
    picture = every_part_of_the_icon(LAYER_UNITS, case_height_that_fits_a_circle(SAFE_CIRCLE_IN_LAYER_UNITS))
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="{LAYER_UNITS:g}" height="{LAYER_UNITS:g}" viewBox="0 0 {LAYER_UNITS:g} {LAYER_UNITS:g}">
<path d="{picture['case']} {picture['drawing']}" fill="{DRAWING_BLACK}" fill-rule="evenodd"/>
</svg>
"""


def vector_drawable(paths):
    body = "\n".join(
        f'    <path\n        android:fillColor="{colour}"\n'
        f'        android:fillType="{rule}"\n        android:pathData="{data}" />'
        for data, colour, rule in paths
    )
    return f"""<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{LAYER_UNITS:g}dp"
    android:height="{LAYER_UNITS:g}dp"
    android:viewportWidth="{LAYER_UNITS:g}"
    android:viewportHeight="{LAYER_UNITS:g}">
{body}
</vector>
"""


def circle_path(x, y, r):
    """a dot drawn as four bends, because a vector drawable knows no circles; each quarter is a
    cubic Bezier whose handles reach out by BEND_OF_A_QUARTER_CIRCLE of the radius"""
    bend = r * BEND_OF_A_QUARTER_CIRCLE
    return " ".join([
        f"M {x - r:.2f} {y:.2f}",
        f"C {x - r:.2f} {y - bend:.2f} {x - bend:.2f} {y - r:.2f} {x:.2f} {y - r:.2f}",
        f"C {x + bend:.2f} {y - r:.2f} {x + r:.2f} {y - bend:.2f} {x + r:.2f} {y:.2f}",
        f"C {x + r:.2f} {y + bend:.2f} {x + bend:.2f} {y + r:.2f} {x:.2f} {y + r:.2f}",
        f"C {x - bend:.2f} {y + r:.2f} {x - r:.2f} {y + bend:.2f} {x - r:.2f} {y:.2f}",
        "Z",
    ])


def write(path, text):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8", newline="\n")
    print(f"wrote {path.relative_to(ROOT)}")


def main():
    picture = every_part_of_the_icon(LAYER_UNITS, case_height_that_fits_a_circle(SAFE_CIRCLE_IN_LAYER_UNITS))
    camera_x, camera_y, camera_r = picture["camera"]

    write(ARTWORK / "app_icon.svg", svg(STORE_ICON_PIXELS, case_height_that_spans(KEYLINE_IN_STORE_PIXELS), PALE_LILAC_GROUND))
    write(ARTWORK / "app_icon_monochrome.svg", monochrome_svg())
    write(DRAWABLE / "ic_launcher_background.xml", vector_drawable([
        (square(LAYER_UNITS), PALE_LILAC_GROUND, "nonZero"),
    ]))
    write(DRAWABLE / "ic_launcher_foreground.xml", vector_drawable([
        (picture["case"], DARK_INDIGO, "nonZero"),
        (picture["screen"], SCREEN_GREY, "nonZero"),
        (circle_path(camera_x, camera_y, camera_r), DARK_INDIGO, "nonZero"),
        (picture["drawing"], DRAWING_BLACK, "evenOdd"),
    ]))
    write(DRAWABLE / "ic_launcher_monochrome.xml", vector_drawable([
        (f"{picture['case']} {picture['drawing']}", DRAWING_BLACK, "evenOdd"),
    ]))
    for name in ("ic_launcher.xml", "ic_launcher_round.xml"):
        write(MIPMAP / name, """<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
""")

    source = ARTWORK / "app_icon.svg"
    subprocess.run(["magick", "-background", "none", str(source),
                    "-resize", f"{STORE_ICON_PIXELS}x{STORE_ICON_PIXELS}", "-strip",
                    f"PNG32:{STORE_ICON}"], check=True)
    print(f"wrote {STORE_ICON.relative_to(ROOT)}")


if __name__ == "__main__":
    sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
    main()
