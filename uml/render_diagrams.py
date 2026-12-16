"""Refresh report images from the print-layout SVGs in uml/images."""
from pathlib import Path
import shutil
import subprocess
from xml.etree import ElementTree

IMAGES = Path(__file__).resolve().parent / "images"
SEQUENCE = "sequence-complete-today-a3"


def render():
    for path in sorted(IMAGES.glob("*.svg")):
        if path.stem in {"domain-classes", "components"}:
            continue
        subprocess.run(["rsvg-convert", "-w", "2100", "-o",
                        str(path.with_suffix(".png")), str(path)], check=True)

    source = IMAGES / f"{SEQUENCE}.svg"
    _, _, width, height = map(float, ElementTree.parse(source).getroot().get("viewBox").split())
    scale = min(389 / width, 275 / height)
    pdf = source.with_suffix(".pdf")
    subprocess.run(["rsvg-convert", "-f", "pdf", "--page-width", "420mm",
                    "--page-height", "297mm", "--left", f"{(420-width*scale)/2}mm",
                    "--top", f"{(297-height*scale)/2}mm", "-w", f"{width*scale}mm",
                    "-o", str(pdf), str(source)], check=True)
    shutil.copyfile(pdf, IMAGES / "приложение-Б.pdf")


if __name__ == "__main__":
    render()
