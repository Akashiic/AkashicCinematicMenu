#!/usr/bin/env python3
"""Recorta o cenario da arte v2 (docs/design/N14-verao-v2/source/base.png) em mascaras por profundidade.

Uso: python tools/segment_verao_v2.py     (rembg com o modelo SAM ViT-B; baixa o modelo na primeira vez)
As mascaras geradas sao versionadas; o build das camadas (build_verao_v2_layers.py) nao precisa de rede nem de IA.

Saida em masks/: arvore, portao, formandos, escola (2000x1126, branco = pertence ao plano).
Os contornos em poligono e os pontos-semente valem apenas para esta arte, em coordenadas 2000x1126.
"""
from pathlib import Path
import cv2
import numpy as np
from PIL import Image
from rembg import new_session

D = Path(__file__).resolve().parents[1] / 'docs/design/N14-verao-v2'
W, H = 2000, 1126
img = cv2.resize(cv2.imread(str(D / 'source/base.png'))[:, :, :3], (W, H), interpolation=cv2.INTER_LANCZOS4)
blue, green, red = cv2.split(img.astype(np.float32))
xs, ys = np.arange(W)[None], np.arange(H)[:, None]
session, prepared = new_session('sam'), {}
union = lambda *m: np.maximum.reduce(m)


def sam(box, points=(), rect=None):
    """Mascara de um objeto. points: (x, y, 1=dentro/0=fora); rect: caixa do objeto; box: recorte analisado."""
    x0, y0, x1, y1 = box
    if box not in prepared:
        crop = Image.fromarray(img[y0:y1, x0:x1, ::-1]).resize(((x1 - x0) * 2, (y1 - y0) * 2), Image.BICUBIC)
        prepared[box] = session.prepare_image(crop)
    prompt = [{'type': 'point', 'label': l, 'data': [(x - x0) * 2, (y - y0) * 2]} for x, y, l in points]
    if rect:
        prompt.append({'type': 'rectangle', 'data': [(v - o) * 2 for v, o in zip(rect, (x0, y0, x0, y0))]})
    out = np.zeros((H, W), np.uint8)
    out[y0:y1, x0:x1] = np.array(prepared[box].predict(sam_prompt=prompt)[0].resize((x1 - x0, y1 - y0), Image.LANCZOS))
    return out


def poly(*points):
    m = np.zeros((H, W), np.uint8)
    cv2.fillPoly(m, [np.array(points, np.int32)], 255)
    return m


def closed(m):
    """Fecha todos os furos internos."""
    n = cv2.copyMakeBorder((m > 127).astype(np.uint8) * 255, 1, 1, 1, 1, cv2.BORDER_CONSTANT, value=0)
    cv2.floodFill(n, None, (0, 0), 128)
    return np.where(n[1:-1, 1:-1] == 0, 255, m).astype(np.uint8)


def without_specks(m, area=60):
    _, labels, stats, _ = cv2.connectedComponentsWithStats((m > 40).astype(np.uint8), 8)
    keep = np.isin(labels, [i for i in range(1, len(stats)) if stats[i][cv2.CC_STAT_AREA] >= area]).astype(np.uint8)
    return np.where(cv2.dilate(keep, np.ones((3, 3), np.uint8)) > 0, m, 0).astype(np.uint8)


def ramp(a, b, v):
    t = np.clip((v - a) / (b - a), 0, 1)
    return (t * t * (3 - 2 * t) * 255).astype(np.uint8)


def inside(zone, m):
    return np.where(zone, m, 0).astype(np.uint8)


def graduates():
    box = (600, 400, 1260, 960)
    people = [(640, 535, 768, 905), (745, 540, 842, 835), (822, 583, 928, 835), (912, 508, 1040, 835),
              (985, 585, 1155, 885), (1098, 530, 1218, 835), (676, 530, 718, 590)]
    caps = [(728, 505, 795, 547), (790, 470, 855, 510), (893, 452, 965, 498), (828, 514, 902, 562),
            (946, 502, 992, 530), (1050, 494, 1112, 530)]
    return union(*[sam(box, rect=r) for r in people + caps])


def tree():
    trunk = union(sam((1500, 0, 2000, 1126), [(1960, 600, 1), (1950, 900, 1), (1920, 200, 1), (1700, 30, 1), (1800, 300, 0), (1700, 700, 0)]),
                  sam((1240, 0, 2000, 560), [(1920, 200, 1), (1750, 60, 1), (1600, 20, 1), (1400, 80, 1), (1700, 150, 0)]),
                  sam((780, 0, 1400, 300), [(1000, 20, 1), (900, 70, 1), (1300, 55, 1), (1375, 80, 1), (1180, 150, 0), (1000, 200, 0)]))
    reach = poly((760, 0), (760, 140), (1000, 140), (1290, 120), (1420, 120), (1580, 10), (1880, 330), (1960, 470), (1980, 700), (1890, 1126), (W, 1126), (W, 0))
    trunk = inside(reach > 0, closed(trunk))
    # Folhas: verde-amarelo contra o ceu azul; os vaos de ceu continuam vazados.
    leaf = ramp(4, 26, np.maximum(np.minimum(red, green) - blue, 0) + np.maximum(0, 60 - np.maximum(red, blue)) * .5)
    zone = poly((203, 0), (203, 26), (232, 36), (240, 85), (400, 85), (420, 118), (600, 118), (630, 110), (640, 175), (690, 205), (715, 215), (780, 215),
                (800, 150), (860, 145), (960, 150), (1060, 60), (1160, 75), (1165, 48), (1212, 48), (1215, 85), (1240, 85), (1260, 70), (1330, 90), (1356, 103),
                (1395, 103), (1395, 140), (1442, 140), (1478, 98), (1535, 98), (1560, 125), (1620, 105), (1690, 135), (1770, 135), (1800, 0)) > 0
    zone |= poly((1780, 0), (W, 0), (W, 70), (1880, 60), (1840, 40)) > 0
    # Sobre a palmeira o tom e o mesmo: ali quem decide e o SAM.
    over_palm = sam((560, 60, 900, 330), [(735, 197, 1), (752, 195, 1), (735, 180, 1), (700, 215, 0), (800, 215, 0), (735, 250, 0)], (712, 165, 780, 214))
    zone &= ~((ys > 178) & (xs > 640) & (over_palm < 128))
    tower = sam((1140, 20, 1460, 240), [(1285, 110, 1), (1280, 84, 1)], (1236, 70, 1332, 135))
    zone &= ~((tower > 127) | ((red - green > 20) & (xs > 1500) & (ys > 88)))
    return without_specks(union(inside(zone, leaf), trunk))


def gate():
    left, right, low = (330, 500, 780, 1010), (1340, 480, 2000, 1126), (0, 860, 480, 1100)
    pillar = closed(union(sam(left, [(515, 800, 1), (510, 900, 1), (535, 535, 1), (420, 700, 0)], (445, 512, 595, 1000)),
                          sam(left, [(440, 700, 1), (430, 830, 1), (400, 930, 1)], (338, 610, 550, 1000))))
    garden = union(sam(right, [(1530, 525, 1), (1530, 600, 1), (1520, 900, 1)], (1468, 498, 1602, 1020)),
                   sam(right, [(1560, 700, 1), (1600, 780, 1)], (1488, 612, 1760, 970)),
                   sam(right, [(1800, 700, 1)], (1650, 550, 1966, 760)))
    garden[:640, 1604:1680] = 0
    garden[:640, 1720:1812] = 0  # floreira da janela: pertence ao predio
    garden = closed(union(garden, poly((1500, 1015), (1500, 700), (1640, 770), (1950, 760), (1960, 1050), (1930, 1066), (1580, 1012))))
    # Grades: ferro escuro, vazado entre as barras.
    bars = (255 - ramp(70, 105, np.maximum(np.maximum(red, green), blue * .8))).astype(np.uint8)
    gold = np.minimum(ramp(50, 95, red - blue), ramp(110, 150, red))
    iron_left = inside(union(poly((543, 640), (560, 630), (600, 600), (640, 570), (646, 570), (646, 990), (543, 998)), poly((590, 560), (646, 560), (646, 620), (590, 640))) > 0, bars)
    iron_right = inside(poly((1366, 545), (1392, 545), (1450, 600), (1490, 600), (1490, 1012), (1366, 1000)) > 0, union(bars, gold))
    lilies = union(sam(left, rect=(590, 680, 630, 768)), sam(right, rect=(1392, 678, 1440, 762)))
    pot = closed(sam(left, [(670, 790, 1), (660, 840, 1)], (640, 755, 703, 864)))
    flowers = sam(low, [(30, 930, 1)], (0, 886, 84, 1005))
    ground = union(poly((0, 912), (345, 900), (345, 1000), (0, 1015)), poly((0, 1000), (330, 980), (345, 940), (560, 990), (642, 959), (1372, 959), (1500, 1010), (W, 1060), (W, H), (0, H)))
    return union(pillar, garden, iron_left, iron_right, lilies, pot, flowers, ground)


def school(tree_mask):
    warm = ramp(2, 22, np.maximum(red, green) - blue)
    palms = poly((480, 240), (560, 240), (640, 170), (700, 150), (870, 150), (990, 200), (990, 480), (620, 480), (590, 560), (545, 560), (545, 470), (590, 440), (500, 460), (485, 340)) > 0
    bush = poly((1450, 98), (1575, 98), (1600, 150), (1440, 170)) > 0
    walls = sam((660, 40, 1960, 620), [(850, 380, 1), (1100, 220, 1), (1185, 185, 1), (1600, 220, 1), (1600, 430, 1), (850, 250, 1), (700, 120, 0), (900, 100, 0)])
    solid = closed(union(inside((ys > 168) | (xs > 990), walls),
                         poly((598, 560), (625, 480), (705, 440), (720, 330), (990, 250), (1450, 230), (1800, 160), (W, 190), (W, 1010), (555, 1010), (555, 560)),
                         poly((547, 474), (580, 444), (634, 440), (652, 470), (610, 575), (547, 575))))
    for x, y, r in [(1004, 182, 17), (1378, 125, 17)]:
        cv2.circle(solid, (x, y), r, 255, -1)
    out = union(inside(palms | bush, warm), solid)
    return without_specks(np.where((tree_mask > 90) & (ys < 215) & (xs < 1000), 0, out).astype(np.uint8))


if __name__ == '__main__':
    t = tree()
    for name, m in {'arvore': t, 'portao': gate(), 'formandos': graduates(), 'escola': school(t)}.items():
        cv2.imwrite(str(D / f'masks/{name}.png'), m)
        print('MASK', name, float((m > 127).mean()))
