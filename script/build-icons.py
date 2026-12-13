#!/usr/bin/env python3
# TrackTwo - icons generated from the logo (docs/grafica), GPLv3 like the rest of the project.
"""
Generates every icon of TrackTwo from the logo SVGs in docs/grafica (PB-003):

- adaptive launcher icon: foreground (drawing reduced into the safe zone), background, monochrome
  layer for the themed icons, for each density;
- the same background in another colour for the variant installed by hand, `dev` (PB-008);
- the 512x512 icon for Google Play;
- the notification icon, a simplified single-colour drawing that stays readable at 24 dp;
- the round logo shown in the app (splash screen, intro, About).

Rendering by rsvg-convert, so that gradients, clip paths and masks of the logo are kept exactly.
Run from the root of the repository: python3 -I script/build-icons.py
"""
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LOGO = ROOT / "docs/grafica/tracktwo-logo.svg"
MONO = ROOT / "docs/grafica/tracktwo-logo-monocromatico.svg"
MAIN_RES = ROOT / "app/src/main/res"
DEV_RES = ROOT / "app/src/dev/res"
PLAY_ICON = ROOT / "app/src/main/ic_launcher-playstore.png"
# Logo shown in the app (splash screen, intro, About): round, 128 dp drawn at xxxhdpi
APP_LOGO = MAIN_RES / "drawable-xxxhdpi/icon_web.png"

# Adaptive icons: 108 dp layers, of which only a centred circle of 66 dp is always visible
DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}
LAYER_DP = 108
SAFE_RADIUS_DP = 33

# Cassette of the logo: rectangle 48,120 416x272 with rounded corners of 26, centred on 256,256.
# The farthest point from the centre is on a corner arc: centre of the arc + radius
CORNER_REACH = ((256 - 74) ** 2 + (256 - 146) ** 2) ** 0.5 + 26
# A small margin inside the safe zone, so that the round mask does not touch the shell
SCALE = SAFE_RADIUS_DP * 0.97 / CORNER_REACH
OFFSET = LAYER_DP / 2 - 256 * SCALE

NOTIFICATION_DP = 24


def svg_parts(path):
    text = path.read_text(encoding="utf-8")
    defs = re.search(r"<defs>.*?</defs>", text, re.S)
    body_start = defs.end() if defs else text.index(">", text.index("<svg")) + 1
    body = text[body_start:text.rindex("</svg>")]
    return (defs.group(0) if defs else ""), body


def layer_svg(defs, body):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{LAYER_DP}" height="{LAYER_DP}" '
            f'viewBox="0 0 {LAYER_DP} {LAYER_DP}">{defs}'
            f'<g transform="translate({OFFSET:.4f} {OFFSET:.4f}) scale({SCALE:.6f})">{body}</g></svg>')


def background_svg(inner, outer):
    # Same radial gradient as the background of the logo, at the scale of a 108 dp layer
    k = LAYER_DP / 512
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{LAYER_DP}" height="{LAYER_DP}" '
            f'viewBox="0 0 {LAYER_DP} {LAYER_DP}"><defs>'
            f'<radialGradient id="g" cx="{256 * k:.2f}" cy="{230 * k:.2f}" r="{380 * k:.2f}" gradientUnits="userSpaceOnUse">'
            f'<stop offset="0" stop-color="{inner}"/><stop offset="1" stop-color="{outer}"/></radialGradient></defs>'
            f'<rect width="{LAYER_DP}" height="{LAYER_DP}" fill="url(#g)"/></svg>')


# Notification icon: only the shell, the crack and the two round holes (reel, platter with its hub).
# Thicker than the monochrome logo, so that it stays readable in the status bar
NOTIFICATION_SVG = """<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
  <defs>
    <mask id="m">
      <rect width="512" height="512" fill="#FFFFFF"/>
      <polyline points="270,96 256,140 280,184 252,228 278,272 250,316 274,360 262,416"
                fill="none" stroke="#000000" stroke-width="30" stroke-linejoin="miter"/>
      <circle cx="152" cy="250" r="54" fill="#000000"/>
      <circle cx="152" cy="250" r="20" fill="#FFFFFF"/>
      <circle cx="372" cy="250" r="82" fill="#000000"/>
      <circle cx="372" cy="250" r="26" fill="#FFFFFF"/>
    </mask>
  </defs>
  <rect x="24" y="112" width="464" height="288" rx="36" fill="#FFFFFF" mask="url(#m)"/>
</svg>"""


def round_logo(svg_text):
    # The whole logo in a circle, as the launcher shows it with a round mask
    clip = '<clipPath id="tondo"><circle cx="256" cy="256" r="256"/></clipPath>'
    svg_text = svg_text.replace("<defs>", "<defs>" + clip, 1)
    start = svg_text.index("</defs>") + len("</defs>")
    end = svg_text.rindex("</svg>")
    return svg_text[:start] + '<g clip-path="url(#tondo)">' + svg_text[start:end] + "</g></svg>"


def render(svg_text, out_png, size, tmp):
    src = Path(tmp) / "in.svg"
    src.write_text(svg_text, encoding="utf-8")
    out_png.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(["rsvg-convert", "-w", str(size), "-h", str(size), "-o", str(out_png), str(src)], check=True)


def main():
    if shutil.which("rsvg-convert") is None:
        sys.exit("rsvg-convert is needed (librsvg2-tools)")
    logo_defs, logo_body = svg_parts(LOGO)
    # The background of the logo is a separate layer of the adaptive icon
    logo_body = logo_body.replace('<rect width="512" height="512" fill="url(#sfondo)"/>', "", 1)
    mono_defs, mono_body = svg_parts(MONO)

    foreground = layer_svg(logo_defs, logo_body)
    monochrome = layer_svg(mono_defs, mono_body)
    background = background_svg("#1B6B75", "#0A2C33")
    background_prova = background_svg("#F08A24", "#7A2E0B")

    with tempfile.TemporaryDirectory() as tmp:
        for density, factor in DENSITIES.items():
            size = round(LAYER_DP * factor)
            render(foreground, MAIN_RES / f"mipmap-{density}/ic_launcher_foreground.png", size, tmp)
            render(background, MAIN_RES / f"mipmap-{density}/ic_launcher_background.png", size, tmp)
            render(monochrome, MAIN_RES / f"mipmap-{density}/ic_launcher_monochrome.png", size, tmp)
            render(background_prova, DEV_RES / f"mipmap-{density}/ic_launcher_background.png", size, tmp)
            render(NOTIFICATION_SVG, MAIN_RES / f"drawable-{density}/ic_notification.png",
                   round(NOTIFICATION_DP * factor), tmp)
        render(LOGO.read_text(encoding="utf-8"), PLAY_ICON, 512, tmp)
        render(round_logo(LOGO.read_text(encoding="utf-8")), APP_LOGO, 512, tmp)

    print(f"scale {SCALE:.4f}: cassette {416 * SCALE:.1f} dp wide in the {LAYER_DP} dp layer, "
          f"safe circle {2 * SAFE_RADIUS_DP} dp")


if __name__ == "__main__":
    main()
