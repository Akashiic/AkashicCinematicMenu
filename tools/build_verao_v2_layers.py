#!/usr/bin/env python3
"""Camadas animadas da edicao de Verao v2 (0.7.0-alpha.12).

Fontes (docs/design/N14-verao-v2, arte e codigo de animacao do dono): arte.png (cena com a Hu Tao), base.png (a
mesma cena sem ela), mascaras corpo/mechas do pacote dele e mascaras de cenario de segment_verao_v2.py.

  python tools/build_verao_v2_layers.py     # exige opencv, numpy, pillow, g++ e libcairo.so.2 (so para a piscada)

Planos, do fundo para a frente: ceu, escola, formandos, portao, arvore, mechas, garota. Cada PNG e recortado na
propria caixa; core/SceneLayers.java repete caixas e deslocamentos (SceneTests confere os dois lados).
"""
import hashlib, json, subprocess, tempfile
from pathlib import Path
import cv2
import numpy as np

R = Path(__file__).resolve().parents[1]
D = R / 'docs/design/N14-verao-v2'
A = R / 'src/main/resources/assets/akashiccinematic/native'
O, E = A / 'depth', R / 'evidence/verao-v2'
W, H, PAD, GLASS = 2000, 1126, 40, 4
K = W / 1672  # escala da arte original para a cena
# deslocamento maximo de cada plano (px da cena) com o mouse no canto; espelha SceneLayers
TRAVEL = {'sky': (1, .5), 'school': (4, 2), 'graduates': (7, 3.5), 'gate': (10.5, 5), 'tree': (15, 7), 'hair': (19, 9), 'hero': (19, 9)}
BLINK = [.23, .36, .5, .63, .76, .89, 1]
EYES, CELL = (1383, 291, 288, 160), (288, 160)  # caixa dos olhos na cena e celula do atlas
DROPS = [(1357, 405), (1326, 213), (1347, 235)]
sha = lambda p: hashlib.sha256(Path(p).read_bytes()).hexdigest()
kernel = lambda n: cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (n, n))
big = lambda n: cv2.resize(cv2.imread(str(D / 'source' / n))[:, :, :3], (W, H), interpolation=cv2.INTER_LANCZOS4)
mask = lambda n: cv2.resize(cv2.imread(str(D / 'masks' / f'{n}.png'), 0), (W, H), interpolation=cv2.INTER_AREA)
grow = lambda m, n: ((cv2.dilate(m, kernel(n)) > 10) * 255).astype(np.uint8)


def fill(rgb, hole):
    """Pinta o que a camada da frente escondia: grosso em 1/8 no miolo (nunca aparece) e fino na faixa que o movimento revela."""
    size = (W // 8, H // 8)
    hs = cv2.dilate(cv2.resize(hole, size, interpolation=cv2.INTER_NEAREST), np.ones((3, 3), np.uint8))
    coarse = cv2.resize(cv2.inpaint(cv2.resize(rgb, size, interpolation=cv2.INTER_AREA), hs, 6, cv2.INPAINT_TELEA), (W, H), interpolation=cv2.INTER_CUBIC)
    out = np.where(hole[..., None] > 0, coarse, rgb).astype(np.uint8)
    band = hole & ~cv2.erode(hole, kernel(51))
    fine = cv2.inpaint(out, band, 6, cv2.INPAINT_TELEA)
    return np.where(band[..., None] > 0, fine, out).astype(np.uint8)


def soft(m):
    return cv2.GaussianBlur(m, (0, 0), .7)


def bleed(rgb, m):
    """Texels da borda levam a cor de dentro da camada (sem franja do fundo); os distantes zeram, para o PNG ficar pequeno."""
    out, known = rgb.astype(np.float32), (m > 235).astype(np.float32)
    out *= known[..., None]
    for _ in range(4):
        s, n = cv2.blur(out, (3, 3)), cv2.blur(known, (3, 3))
        new = (known == 0) & (n > 0)
        out[new] = s[new] / n[new][:, None]
        known[new] = 1
    far = known == 0
    out[far] = np.where((m > 0)[..., None], rgb, 0)[far]  # traco fino, sem miolo opaco por perto: fica a cor da arte
    return np.uint8(np.clip(out, 0, 255) + .5)


def glass(img):
    a = cv2.resize(img.astype(np.float32) / 255., (img.shape[1] // GLASS, img.shape[0] // GLASS), interpolation=cv2.INTER_AREA)
    if a.shape[2] == 3:
        return np.uint8(np.clip(cv2.GaussianBlur(a, (0, 0), 13. / GLASS), 0, 1) * 255 + .5)
    pa = cv2.GaussianBlur(a[:, :, 3], (0, 0), 13. / GLASS)
    rgb = cv2.GaussianBlur(a[:, :, :3] * a[:, :, 3:], (0, 0), 13. / GLASS) / np.maximum(pa[..., None], 1 / 65535)
    return np.uint8(np.clip(np.dstack([rgb, pa]), 0, 1) * 255 + .5)


def over(base, rgb, m):
    a = m[..., None].astype(np.float32) / 255
    return np.uint8(base * (1 - a) + rgb * a + .5)


def without_drops(rgb):
    """Tira as gotas de suor da arte (vao voltar animadas) e devolve cada gota recortada."""
    clean, cut = rgb.copy(), []
    for x, y in DROPS:
        cx, cy, wide, tall = round(x * K), round(y * K), 9, 20
        box = (slice(cy - tall, cy + tall), slice(cx - wide - 3, cx + wide + 3))
        yy, xx = np.mgrid[-tall:tall, -wide - 3:wide + 3].astype(np.float32)
        m = np.clip(1.35 - np.hypot((xx - .08 * yy) / wide, (yy + 3) / (tall - 4)) ** 3, 0, 1)
        hole = np.zeros((H, W), np.uint8); hole[box] = (m > .1) * 255
        clean = cv2.inpaint(clean, hole, 5, cv2.INPAINT_TELEA)
        cut.append(np.dstack([rgb[box], np.uint8(m * 255)]))
    return clean, cut


def blink_cels(art):
    with tempfile.TemporaryDirectory() as t:
        t = Path(t)
        lib = next(p for p in ['/usr/lib/x86_64-linux-gnu/libcairo.so.2', '/lib/x86_64-linux-gnu/libcairo.so.2'] if Path(p).exists())
        subprocess.run(['g++', '-std=c++17', '-O2', '-I', str(D / 'rig'), str(R / 'tools/verao_cels.cpp'), lib, '-o', str(t / 'cels')], check=True)
        tex = cv2.resize(cv2.imread(str(D / 'source/arte.png'))[:, :, ::-1], (3344, 1882), interpolation=cv2.INTER_LANCZOS4)
        (t / 'texture').write_bytes(tex.tobytes())
        subprocess.run([str(t / 'cels')] + [str(b) for b in BLINK], cwd=t, check=True)
        x, y, w, h = EYES
        # centro do pixel (x,y) da cena -> desenho das palpebras (4 amostras por pixel da arte, origem 1136,200)
        M = np.float32([[4 / K, 0, ((x + .5) / K - .5 - 1136) * 4], [0, 4 / K, ((y + .5) / K - .5 - 200) * 4]])
        ref = art[y:y + h, x:x + w].astype(np.int16)
        for i in range(len(BLINK)):
            cel = np.frombuffer((t / f'cel-{i}.rgb').read_bytes(), np.uint8).reshape(720, 1040, 3)[:, :, ::-1]
            cel = cv2.warpAffine(cv2.GaussianBlur(cel, (0, 0), 1.2), M, (w, h), flags=cv2.INTER_LINEAR | cv2.WARP_INVERSE_MAP, borderMode=cv2.BORDER_REPLICATE)
            changed = (np.abs(cel.astype(np.int16) - ref).max(axis=2) > 14).astype(np.uint8) * 255
            changed = cv2.morphologyEx(changed, cv2.MORPH_OPEN, kernel(3))
            changed[140:] = 0; changed[:, 268:] = 0  # fora do desenho das palpebras
            changed = cv2.morphologyEx(changed, cv2.MORPH_CLOSE, kernel(15))
            _, labels, stats, _ = cv2.connectedComponentsWithStats(changed, 8)
            changed = np.isin(labels, [k for k in range(1, len(stats)) if stats[k][cv2.CC_STAT_AREA] > 800]).astype(np.uint8) * 255
            a = cv2.GaussianBlur(cv2.dilate(changed, kernel(7)), (0, 0), 2)
            a[:, :2] = 0
            yield np.dstack([cel, a])


def effects(art, drops):
    """Atlas 1152x384: sete estagios da piscada (4x2 celulas), gotas, brilho redondo e estrela."""
    atlas = np.zeros((384, 1152, 4), np.uint8)
    for i, cel in enumerate(blink_cels(art)):
        x, y = i % 4 * CELL[0], i // 4 * CELL[1]
        atlas[y:y + CELL[1], x:x + CELL[0]] = cel
    for i, d in enumerate(drops):
        atlas[328:328 + d.shape[0], 8 + i * 32:8 + i * 32 + d.shape[1]] = d
    yy, xx = np.mgrid[-32:32, -32:32].astype(np.float32) + .5
    glow = np.exp(-(xx ** 2 + yy ** 2) / 11. ** 2)
    star = np.clip(np.exp(-(xx / 5) ** 2 - (yy / 5) ** 2) + np.exp(-(xx / 15) ** 2 - (yy / 1.9) ** 2) + np.exp(-(xx / 1.9) ** 2 - (yy / 15) ** 2), 0, 1)
    for x, a in [(128, glow), (192, star)]:
        atlas[320:384, x:x + 64, :3] = 255
        atlas[320:384, x:x + 64, 3] = np.uint8(a * 255 + .5)
    return atlas


def main():
    E.mkdir(parents=True, exist_ok=True)
    art, base = big('arte.png'), big('base.png')
    body, locks = mask('corpo'), mask('mechas')
    body[:, :700] = 0  # residuo de um pixel na borda esquerda da mascara
    tree, gate, grads, school = (mask(n) for n in ['arvore', 'portao', 'formandos', 'escola'])
    clean, drops = without_drops(art)
    front = {'tree': grow(tree, 7), 'gate': grow(gate, 5), 'graduates': grow(grads, 7), 'school': grow(school, 9)}
    # Cada camada continua por baixo da que esta na frente dela.
    behind = lambda *names: np.maximum.reduce([front[n] for n in names])
    unseen = np.maximum(grow(np.maximum(tree, school), 17), behind('gate', 'graduates'))
    unseen[150:330, 640:880] = 255  # pontas finas da palmeira do fundo
    sky = fill(base, unseen)
    hidden = behind('tree', 'gate', 'graduates')
    school_rgb = fill(np.where(school[..., None] > 0, base, sky).astype(np.uint8), hidden & grow(school, 3))
    gate_rgb = fill(base, front['tree'] & grow(gate, 3))
    pieces = {'sky': (sky, None), 'school': (school_rgb, soft(school)), 'graduates': (base, soft(grads)), 'gate': (gate_rgb, soft(gate)),
              'tree': (base, soft(tree)), 'hair': (art, locks), 'hero': (clean, body)}
    boxes, planes = {}, {}
    for name, (rgb, m) in pieces.items():
        if m is None:
            box, img = (0, 0, W + 2 * PAD, H + 2 * PAD), cv2.copyMakeBorder(rgb, PAD, PAD, PAD, PAD, cv2.BORDER_REFLECT_101)
        else:
            m = np.where(m < 6, 0, m).astype(np.uint8)
            img = cv2.copyMakeBorder(np.dstack([bleed(rgb, m), m]), PAD, PAD, PAD, PAD, cv2.BORDER_REFLECT_101)
            ys, xs = np.where(img[:, :, 3] > 0)
            x0, y0 = max(0, xs.min() - 4) // 8 * 8, max(0, ys.min() - 4) // 8 * 8
            x1, y1 = min(W + 2 * PAD, -(-(xs.max() + 5) // 8) * 8), min(H + 2 * PAD, y0 + -(-(ys.max() + 5 - y0) // 8) * 8)
            y1 -= (y1 - y0) % GLASS
            box = (int(x0), int(y0), int(x1 - x0), int(y1 - y0)); img = img[y0:y1, x0:x1]
        boxes[name], planes[name] = box, img
        ext = 'jpg' if m is None else 'png'
        if m is None:
            img = img[:img.shape[0] // GLASS * GLASS]; box = boxes[name] = (0, 0, img.shape[1], img.shape[0]); planes[name] = img
        for suffix, value in [('', img), ('-blur', glass(img))]:
            cv2.imwrite(str(O / f'{name}{suffix}.{ext}'), value, [cv2.IMWRITE_JPEG_QUALITY, 93] if ext == 'jpg' else [cv2.IMWRITE_PNG_COMPRESSION, 9])
    cv2.imwrite(str(O / 'effects.png'), effects(clean, drops), [cv2.IMWRITE_PNG_COMPRESSION, 9])
    still = over(over(base, art, locks), art, body)
    cv2.imwrite(str(A / 'backdrop.jpg'), still, [cv2.IMWRITE_JPEG_QUALITY, 94])
    half = cv2.resize(still, (W // 2, H // 2), interpolation=cv2.INTER_AREA)
    cv2.imwrite(str(A / 'backdrop-blur.jpg'), cv2.GaussianBlur(half, (0, 0), 6.5), [cv2.IMWRITE_JPEG_QUALITY, 92])
    (O / 'layers.properties').write_text(''.join(f'{n}={",".join(map(str, b))},{TRAVEL[n][0]},{TRAVEL[n][1]}\n' for n, b in boxes.items()), encoding='ascii')

    def compose(mx, my, names=boxes):
        out = np.zeros((H, W, 3), np.uint8)
        for n in names:
            (x, y, _, _), (dx, dy) = boxes[n], TRAVEL[n]
            p = planes[n] if planes[n].shape[2] == 4 else np.dstack([planes[n], np.full(planes[n].shape[:2], 255, np.uint8)])
            p = cv2.warpAffine(p, np.float32([[1, 0, x - PAD + dx * mx], [0, 1, y - PAD + dy * my]]), (W, H), flags=cv2.INTER_LINEAR,
                               borderMode=cv2.BORDER_CONSTANT if n != 'sky' else cv2.BORDER_REPLICATE)
            out = over(out, p[:, :, :3], p[:, :, 3])
        return out
    neutral = np.abs(compose(0, 0).astype(np.int16) - still).max(axis=2)
    corners = [cv2.resize(compose(x, y), (W // 2, H // 2), interpolation=cv2.INTER_AREA) for x, y in [(-1, -1), (1, -1), (-1, 1), (1, 1)]]
    cv2.imwrite(str(E / 'extremes.jpg'), np.vstack([np.hstack(corners[:2]), np.hstack(corners[2:])]), [cv2.IMWRITE_JPEG_QUALITY, 90])
    chess = np.where((np.add.outer(np.arange(H) // 25, np.arange(W) // 25) % 2)[..., None], 205, 170).astype(np.uint8)
    sheet = []
    for n in boxes:
        p = planes[n]; x, y, w, h = boxes[n]
        canvas = np.zeros((H + 2 * PAD, W + 2 * PAD, 4), np.uint8); canvas[y:y + h, x:x + w] = p if p.shape[2] == 4 else np.dstack([p, np.full(p.shape[:2], 255, np.uint8)])
        c = canvas[PAD:PAD + H, PAD:PAD + W]
        sheet.append(cv2.resize(over(np.repeat(chess, 3, 2) if chess.shape[2] == 1 else chess, c[:, :, :3], c[:, :, 3]), (W // 2, H // 2), interpolation=cv2.INTER_AREA))
    sheet.append(corners[0])
    cv2.imwrite(str(E / 'layers.jpg'), np.vstack([np.hstack(sheet[i:i + 2]) for i in range(0, 8, 2)]), [cv2.IMWRITE_JPEG_QUALITY, 88])
    report = {'sources': {p.relative_to(D).as_posix(): sha(p) for p in sorted(D.glob('*/*')) if p.is_file()},
              'author': 'dono do projeto (Akashic-Verao-v2.zip, enviado em 27/12/2026); recortes do cenario: SAM ViT-B + cor',
              'boxes': boxes, 'travel_px': TRAVEL, 'texture_bytes_rgba': sum(b[2] * b[3] * 4 for b in boxes.values()),
              'neutral_changed_pixels_gt12': float((neutral > 12).mean()),
              'files': {p.relative_to(A).as_posix(): {'bytes': p.stat().st_size, 'sha256': sha(p)} for p in sorted(O.glob('*')) + [A / 'backdrop.jpg', A / 'backdrop-blur.jpg']},
              'visual_gate': 'PENDENTE (aprovacao exclusiva do dono)'}
    (E / 'verao-v2-layers.json').write_text(json.dumps(report, indent=2, ensure_ascii=False), encoding='utf-8')
    print('VERAO_V2', report['neutral_changed_pixels_gt12'], report['texture_bytes_rgba'], boxes, {k: v['bytes'] for k, v in report['files'].items()})


if __name__ == '__main__':
    main()
