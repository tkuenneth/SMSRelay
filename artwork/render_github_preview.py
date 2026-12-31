"""Draws the GitHub social media preview of SMS Relay.

SMS Relay forwards the messages and missed calls that reach a phone to an email address, and
the picture says so with the name itself: between the words SMS and Relay a letter travels along
a short line, from a lavender station on the sending side to an amber one on the receiving side.
The app's own phone stands oversized and faint at the right edge, drawn from artwork/app_icon.svg
rather than copied, so the icon and this picture can never drift apart.

GitHub serves the file at 1280 by 640 and asks for a solid background and less than a megabyte;
nothing that must be read comes closer to an edge than a twentieth of the width. Every run writes
the same bytes, with ImageMagick rendering the icon and Pillow drawing the rest.
"""

import pathlib
import subprocess
import sys
import tempfile

from PIL import Image, ImageDraw, ImageFont

WIDTH = 1280
HEIGHT = 640
MARGIN = 64

VIOLET_AT_THE_TOP_LEFT = (74, 31, 184)
VIOLET_AT_THE_BOTTOM_RIGHT = (41, 8, 112)
NAME_WHITE = (255, 255, 255)
SENTENCE_LAVENDER = (221, 210, 255)
PALE_LAVENDER = (233, 221, 255)
AMBER = (255, 185, 92)

NAME_HEIGHT = 150
GAP_THE_LETTER_TRAVELS = 190
SENTENCE_HEIGHT = 38
SIGNATURE_HEIGHT = 30
NAME_TOP = 196
SENTENCE_TOP = 410
SIGNATURE_TOP = 480

PHONE_HEIGHT = 760
PHONE_HANGS_OFF_THE_RIGHT_EDGE = 190
PHONE_ABOVE_THE_TOP_EDGE = 80
PHONE_FAINTNESS = 0.17

STATION_RADIUS = 11
STATION_STROKE = 5
LINE_STROKE = 6
ENVELOPE_WIDTH = 100
ENVELOPE_STROKE = 7
ENVELOPE_FLAP_DEPTH = 6
THE_GROUND_OF_THE_ICON = "#F2EEFB"

ROOT = pathlib.Path(__file__).resolve().parent.parent
ARTWORK = ROOT / "artwork"
FONTS = ARTWORK / "fonts"
ICON = ARTWORK / "app_icon.svg"
PREVIEW = ARTWORK / "GitHub social media preview.png"

FIRST_WORD = "SMS"
SECOND_WORD = "Relay"
SENTENCE = "Missed calls and messages, forwarded to your mailbox"
SIGNATURE = "tkuenneth.dev"


def bold(size):
    return ImageFont.truetype(str(FONTS / "Barlow-Bold.ttf"), size)


def medium(size):
    return ImageFont.truetype(str(FONTS / "Barlow-Medium.ttf"), size)


def violet_ground_lighter_at_the_top_left():
    """the whole picture stands on one violet, brightest in the top left corner"""
    ground = Image.new("RGB", (WIDTH, HEIGHT))
    pen = ImageDraw.Draw(ground)
    for step in range(WIDTH + HEIGHT):
        share = step / (WIDTH + HEIGHT - 1)
        pen.line(
            [(step, 0), (0, step)],
            fill=tuple(
                int(VIOLET_AT_THE_TOP_LEFT[part]
                    + (VIOLET_AT_THE_BOTTOM_RIGHT[part] - VIOLET_AT_THE_TOP_LEFT[part]) * share)
                for part in range(3)
            ),
        )
    return ground.convert("RGBA")


def the_apps_own_phone(height):
    """the phone of the app icon, rendered from the icon file and freed from its pale ground"""
    with tempfile.TemporaryDirectory() as folder:
        rendered = pathlib.Path(folder) / "icon.png"
        subprocess.run(
            ["magick", "-background", "none", str(ICON), "-resize", "1400x1400",
             "-fuzz", "8%", "-transparent", THE_GROUND_OF_THE_ICON, str(rendered)],
            check=True,
        )
        phone = Image.open(rendered).convert("RGBA")
    phone = phone.crop(phone.split()[3].getbbox())
    return phone.resize((round(phone.width * height / phone.height), height), Image.LANCZOS)


def oversized_and_faint_at_the_right_edge(picture):
    """the phone leans into the picture from the right, far too large and barely there"""
    phone = the_apps_own_phone(PHONE_HEIGHT)
    phone.putalpha(phone.split()[3].point(lambda shade: int(shade * PHONE_FAINTNESS)))
    picture.alpha_composite(
        phone,
        (WIDTH - phone.width + PHONE_HANGS_OFF_THE_RIGHT_EDGE, -PHONE_ABOVE_THE_TOP_EDGE),
    )


def a_station(pen, x, y, colour):
    """one stop on the way, drawn as a ring"""
    pen.ellipse(
        [x - STATION_RADIUS, y - STATION_RADIUS, x + STATION_RADIUS, y + STATION_RADIUS],
        outline=colour,
        width=STATION_STROKE,
    )


def the_letter(pen, x, y):
    """the letter itself, an amber envelope with its flap folded to the middle"""
    height = round(ENVELOPE_WIDTH * 0.66)
    left, top = x - ENVELOPE_WIDTH // 2, y - height // 2
    right, bottom = x + ENVELOPE_WIDTH // 2, y + height // 2
    pen.rectangle([left, top, right, bottom], outline=AMBER, width=ENVELOPE_STROKE)
    pen.line([left, top, x, y + height // ENVELOPE_FLAP_DEPTH, right, top],
             fill=AMBER, width=ENVELOPE_STROKE)


def the_name_with_the_letter_travelling_between_its_two_words(picture):
    """SMS and Relay, far enough apart for the letter to make its way from one to the other"""
    pen = ImageDraw.Draw(picture)
    letters = bold(NAME_HEIGHT)
    first = pen.textlength(FIRST_WORD, font=letters)
    second = pen.textlength(SECOND_WORD, font=letters)
    left = (WIDTH - (first + GAP_THE_LETTER_TRAVELS + second)) / 2
    pen.text((left, NAME_TOP), FIRST_WORD, font=letters, fill=NAME_WHITE)
    pen.text((left + first + GAP_THE_LETTER_TRAVELS, NAME_TOP), SECOND_WORD,
             font=letters, fill=NAME_WHITE)

    middle = left + first + GAP_THE_LETTER_TRAVELS / 2
    height = NAME_TOP + NAME_HEIGHT * 0.56
    sending = left + first + 24
    receiving = left + first + GAP_THE_LETTER_TRAVELS - 24
    pen.line([sending + 10, height, middle - 52, height], fill=PALE_LAVENDER, width=LINE_STROKE)
    pen.line([middle + 52, height, receiving - 10, height], fill=PALE_LAVENDER, width=LINE_STROKE)
    a_station(pen, sending, height, PALE_LAVENDER)
    a_station(pen, receiving, height, AMBER)
    the_letter(pen, middle, height)


def one_sentence_and_the_signature_under_the_name(picture):
    """what the app does, and whose it is, both centred under the name"""
    pen = ImageDraw.Draw(picture)
    words = medium(SENTENCE_HEIGHT)
    pen.text((WIDTH / 2 - pen.textlength(SENTENCE, font=words) / 2, SENTENCE_TOP),
             SENTENCE, font=words, fill=SENTENCE_LAVENDER)
    signature = medium(SIGNATURE_HEIGHT)
    pen.text((WIDTH / 2 - pen.textlength(SIGNATURE, font=signature) / 2, SIGNATURE_TOP),
             SIGNATURE, font=signature, fill=PALE_LAVENDER)


def preview():
    """the finished picture, drawn in the order a hand would draw it"""
    picture = violet_ground_lighter_at_the_top_left()
    oversized_and_faint_at_the_right_edge(picture)
    the_name_with_the_letter_travelling_between_its_two_words(picture)
    one_sentence_and_the_signature_under_the_name(picture)
    return picture.convert("RGB")


def main():
    PREVIEW.parent.mkdir(parents=True, exist_ok=True)
    preview().save(PREVIEW, format="PNG", optimize=True)
    print("wrote", PREVIEW.relative_to(ROOT), PREVIEW.stat().st_size, "bytes")


if __name__ == "__main__":
    sys.exit(main())
