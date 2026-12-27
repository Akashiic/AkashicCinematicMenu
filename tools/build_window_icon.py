"""Icone da janela do jogo (0.7.0-alpha.13): Hu Tao recortada sobre ceu de verao, com moldura dourada.

Usa a arte e as mascaras do dono em docs/design/N14-verao-v2. Tamanhos pequenos usam um corte mais fechado
no rosto, porque a barra de tarefas mostra 16 a 48 px. Uso: python tools/build_window_icon.py
"""
from pathlib import Path
import cv2
import numpy as np

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / 'docs/design/N14-verao-v2'
OUT = ROOT / 'src/main/resources/assets/akashiccinematic/icon'
SIZES = (16, 20, 24, 32, 40, 48, 64, 128, 256)
WIDE, TIGHT = (1096, 44, 440), (1128, 92, 372)   # x, y, lado
S = 1024


def rounded(margin, radius):
    m = np.zeros((S, S), np.uint8)
    a, b = margin, S - 1 - margin
    cv2.rectangle(m, (a + radius, a), (b - radius, b), 255, -1)
    cv2.rectangle(m, (a, a + radius), (b, b - radius), 255, -1)
    for x in (a + radius, b - radius):
        for y in (a + radius, b - radius):
            cv2.circle(m, (x, y), radius, 255, -1, cv2.LINE_AA)
    return m


def blend(dst, src, mask):
    a = mask[..., None].astype(np.float32) / 255
    return (dst * (1 - a) + src * a).astype(np.uint8)


def draw(art, mask, box, border):
    x, y, side = box
    girl = cv2.resize(art[y:y + side, x:x + side], (S, S), interpolation=cv2.INTER_CUBIC)
    cut = cv2.resize(mask[y:y + side, x:x + side], (S, S), interpolation=cv2.INTER_CUBIC)
    t = np.linspace(0, 1, S, dtype=np.float32)[:, None, None]
    sky = np.broadcast_to(np.array([214, 96, 22]) * (1 - t) + np.array([255, 214, 140]) * t, (S, S, 3)).astype(np.uint8)
    glow = cv2.GaussianBlur(cv2.dilate(cut, np.ones((25, 25), np.uint8)), (0, 0), 14)
    img = blend(sky, np.full_like(sky, 255), (glow * .75).astype(np.uint8))
    img = blend(img, girl, cut)
    gold = np.broadcast_to(np.array([150, 226, 255]) * (1 - t) + np.array([40, 150, 226]) * t, (S, S, 3)).astype(np.uint8)
    outer, inner = rounded(0, 190), rounded(border, 190 - border)
    img = blend(gold, img, inner)
    return np.dstack([img, outer])


def shrink(img, n):
    a = img[..., 3:].astype(np.float32) / 255
    p = cv2.resize(np.dstack([img[..., :3] * a, a]), (n, n), interpolation=cv2.INTER_AREA)
    rgb = p[..., :3] / np.maximum(p[..., 3:], 1e-4)
    if n <= 48:
        rgb += .45 * (rgb - cv2.GaussianBlur(rgb, (0, 0), .8))
    return np.dstack([rgb, p[..., 3] * 255]).clip(0, 255).round().astype(np.uint8)


def main():
    art = cv2.imread(str(SRC / 'source/arte.png'))
    mask = np.maximum(*(cv2.imread(str(SRC / f'masks/{n}.png'), 0) for n in ('corpo', 'mechas')))
    if mask.shape != art.shape[:2]:
        mask = cv2.resize(mask, art.shape[1::-1], interpolation=cv2.INTER_AREA)
    wide, tight = draw(art, mask, WIDE, 34), draw(art, mask, TIGHT, 44)
    OUT.mkdir(parents=True, exist_ok=True)
    for n in SIZES:
        cv2.imwrite(str(OUT / f'icon_{n}.png'), shrink(wide if n > 48 else tight, n))


if __name__ == '__main__':
    main()
