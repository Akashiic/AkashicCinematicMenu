"""Icone da janela do jogo: o fantasminha de chapeu, escolhido pelo dono (0.7.0-alpha.15).

Rasteriza docs/design/icone-janela/fantasma.svg em cada tamanho. Abaixo de 32 px o desenho e aproximado,
para os olhos nao sumirem na barra de tarefas. Uso: python tools/build_window_icon.py (precisa de cairosvg)
"""
from pathlib import Path
import cairosvg

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / 'docs/design/icone-janela/fantasma.svg'
OUT = ROOT / 'src/main/resources/assets/akashiccinematic/icon'
SIZES = (16, 20, 24, 32, 40, 48, 64, 128, 256)
BACKGROUND = '<rect width="512" height="512" fill="#d8232f"/>'


def main():
    svg = SRC.read_text(encoding='utf-8')
    if BACKGROUND not in svg:
        raise SystemExit('Fundo do SVG mudou: ajuste BACKGROUND')
    zoom = '<g transform="translate(256 262) scale(1.2) translate(-256 -262)">'
    small = svg.replace(BACKGROUND, BACKGROUND + zoom).replace('</g></svg>', '</g></g></svg>')
    OUT.mkdir(parents=True, exist_ok=True)
    for n in SIZES:
        cairosvg.svg2png(bytestring=(small if n < 32 else svg).encode(), write_to=str(OUT / f'icon_{n}.png'),
                         output_width=n, output_height=n)


if __name__ == '__main__':
    main()
