"""Render the structural diagrams from PlantUML."""
from pathlib import Path
import argparse
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parent

def render(jar):
    models = sorted((ROOT / 'models').glob('*.puml'))
    subprocess.run(['java', '-Djava.awt.headless=true', '-jar', str(jar),
                    '-charset', 'UTF-8', '-checkonly', *map(str, models)], check=True)
    with tempfile.TemporaryDirectory() as work:
        for name in ('domain-classes', 'components'):
            model = ROOT / 'models' / (name + '.puml')
            subprocess.run(['java', '-Djava.awt.headless=true', '-jar', str(jar),
                            '-charset', 'UTF-8', '-tsvg', '-o', work, str(model)], check=True)
            svg = Path(work) / (name + '.svg')
            image = ROOT / 'images' / name
            shutil.copyfile(svg, image.with_suffix('.svg'))
            subprocess.run(['rsvg-convert', '-w', '2400', '-o', str(image.with_suffix('.png')), str(svg)], check=True)

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('jar', type=Path)
    render(parser.parse_args().jar.resolve())
