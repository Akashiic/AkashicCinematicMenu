#!/usr/bin/env python3
"""HISTORICO (0.7.0-alpha.11): substituido por build_verao_v2_layers.py; nao rode sobre as camadas atuais.

Camadas de paralaxe da edicao de Verao (0.7.0-alpha.11).

Fonte unica: docs/design/N13-verao/source/verao-source.png (1672x941, arte do dono), ampliada uma vez
(Lanczos) para 2000x1126. As mascaras versionadas em masks/ dispensam rede e modelo de IA no build.

  python tools/build_verao_layers.py --segment   # refaz as mascaras (rembg + birefnet-general-lite)
  python tools/build_verao_layers.py             # camadas, vidro, fundo estatico e evidencias

Planos: 0 scene (mar, predio, arvore; opaco) - 1 graduates (formandos) - 2 hero (a garota).
"""
import argparse, hashlib, json
from pathlib import Path
import cv2
import numpy as np
from PIL import Image

R = Path(__file__).resolve().parents[1]
D = R / 'docs/design/N13-verao'
SRC, MASKS = D / 'source/verao-source.png', D / 'masks'
A = R / 'src/main/resources/assets/akashiccinematic/native'
O, E = A / 'depth', R / 'evidence/verao'
W, H, PAD = 2000, 1126, 40
HERO_CROP, GRAD_CROP = (760, 0, 2000, 1126), (600, 420, 1260, 920)
FULL_FROM_X = 1700  # a borda direita do cabelo sai melhor na mascara de quadro inteiro
DX, DY = (1.5, 4.6, 13.3), (.75, 2.3, 6.6)  # espelha DepthCamera
sha = lambda p: hashlib.sha256(Path(p).read_bytes()).hexdigest()
kernel = lambda n: cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (n, n))


def source():
    return Image.open(SRC).convert('RGB').resize((W, H), Image.LANCZOS)


def segment():
    from rembg import new_session, remove  # dependencia apenas desta fase
    src, s = source(), new_session('birefnet-general-lite')
    MASKS.mkdir(parents=True, exist_ok=True)
    remove(src, session=s, only_mask=True).save(MASKS / 'full.png')
    remove(src.crop(HERO_CROP), session=s, only_mask=True).save(MASKS / 'hero-crop.png')
    remove(src.crop(GRAD_CROP), session=s, only_mask=True).save(MASKS / 'graduates-crop.png')


def mask(name, box=None):
    m = np.array(Image.open(MASKS / name).convert('L'))
    if box is None:
        return m
    out = np.zeros((H, W), np.uint8); out[box[1]:box[3], box[0]:box[2]] = m
    return out


def components(matte, keep):
    n, labels, stats, _ = cv2.connectedComponentsWithStats((matte > 64).astype('uint8'), 8)
    ids = [i for i in range(1, n) if keep(stats[i][cv2.CC_STAT_AREA])]
    zone = cv2.dilate(np.isin(labels, ids).astype('uint8'), kernel(7))
    return np.where(zone > 0, matte, 0).astype('uint8')


def solid(matte, hole_area=300):
    """Interior opaco; so fecha furos pequenos (os vaos entre as mechas continuam vazados)."""
    b = (matte > 128).astype('uint8')
    n, labels, stats, _ = cv2.connectedComponentsWithStats(1 - b, 4)
    for i in range(1, n):
        if stats[i][cv2.CC_STAT_AREA] < hole_area:
            b[labels == i] = 1
    return np.maximum(matte, cv2.erode(b, kernel(3)) * 255).astype('uint8')


def fill(rgb, hole):
    """Reconstrucao: interior grosso em 1/8 (nunca visivel) + Telea fino na faixa revelada pelo movimento."""
    size = (W // 8, H // 8)
    hs = cv2.dilate(cv2.resize(hole, size, interpolation=cv2.INTER_NEAREST), np.ones((3, 3), np.uint8))
    coarse = cv2.inpaint(cv2.resize(rgb, size, interpolation=cv2.INTER_AREA), hs, 6, cv2.INPAINT_TELEA)
    out = rgb.copy(); coarse = cv2.resize(coarse, (W, H), interpolation=cv2.INTER_CUBIC)
    out[hole > 0] = coarse[hole > 0]
    band = hole & ~cv2.erode(hole, kernel(61))
    fine = cv2.inpaint(out, band, 7, cv2.INPAINT_TELEA)
    out[band > 0] = fine[band > 0]
    return out


def glass(img):
    a = cv2.resize(img.astype(np.float32) / 255., (img.shape[1] // 2, img.shape[0] // 2), interpolation=cv2.INTER_AREA)
    if a.shape[2] == 3:
        return np.uint8(np.clip(cv2.GaussianBlur(a, (0, 0), 6.5), 0, 1) * 255 + .5)
    pa = cv2.GaussianBlur(a[:, :, 3], (0, 0), 6.5)
    rgb = cv2.GaussianBlur(a[:, :, :3] * a[:, :, 3:4], (0, 0), 6.5) / np.maximum(pa[:, :, None], 1 / 65535)
    return np.uint8(np.clip(np.dstack([rgb, pa]), 0, 1) * 255 + .5)


def build():
    E.mkdir(parents=True, exist_ok=True)
    src = source(); rgb = np.array(src)
    full = mask('full.png'); full[:, :FULL_FROM_X] = 0
    hero = np.maximum(mask('hero-crop.png', HERO_CROP), full)
    hero = solid(components(hero, lambda area: area > 50000))
    hero_hole = ((cv2.dilate(hero, kernel(9)) > 10) * 255).astype('uint8')
    behind = fill(rgb, hero_hole)  # tudo o que esta atras da garota
    grads = mask('graduates-crop.png', GRAD_CROP)
    grads[hero_hole > 0] = 0
    grads = solid(components(grads, lambda area: area > 400))
    # Os formandos continuam por baixo do cabelo, para o movimento nao abrir um vao entre os dois planos.
    under = (cv2.dilate(grads, kernel(41)) > 128) & (hero_hole > 0)
    grads[under] = 255
    scene = fill(behind, ((cv2.dilate(grads, kernel(9)) > 10) * 255).astype('uint8'))

    for old in ['room.jpg', 'room-blur.jpg', 'chasers.png', 'chasers-blur.png']:
        (O / old).unlink(missing_ok=True)
    pad = lambda a, mode: cv2.copyMakeBorder(a, PAD, PAD, PAD, PAD, mode)
    # Texels transparentes levam a cor do fundo: filtragem bilinear sem franja.
    def layer(colour, under_, m):
        out = np.where(m[..., None] > 0, colour, under_)
        out[cv2.dilate(m, kernel(9)) == 0] = 0  # longe da borda a cor nunca e amostrada: PNG menor
        return pad(np.dstack([out, m]), cv2.BORDER_REPLICATE)
    planes = {'scene': pad(scene, cv2.BORDER_REFLECT_101), 'graduates': layer(behind, scene, grads), 'hero': layer(rgb, behind, hero)}
    Image.fromarray(planes['scene']).save(O / 'scene.jpg', quality=93, subsampling=0)
    Image.fromarray(glass(planes['scene'])).save(O / 'scene-blur.jpg', quality=92)
    for name in ['graduates', 'hero']:
        Image.fromarray(planes[name]).save(O / f'{name}.png', optimize=True)
        Image.fromarray(glass(planes[name])).save(O / f'{name}-blur.png', optimize=True)
    (O / 'layers.properties').write_text(
        f'sourceWidth={W}\nsourceHeight={H}\npad={PAD}\nplanes=scene,graduates,hero\nmaxRelativeTravelX={DX[2]-DX[0]:.2f}\nmaxRelativeTravelY={DY[2]-DY[0]:.2f}\n', encoding='ascii')
    src.save(A / 'backdrop.jpg', quality=94, subsampling=0)
    Image.fromarray(glass(rgb)).save(A / 'backdrop-blur.jpg', quality=92)

    plates = [Image.fromarray(p).convert('RGBA') for p in planes.values()]

    def compose(mx, my):
        out = Image.new('RGBA', (W, H))
        for p, dx, dy in zip(plates, DX, DY):
            out.alpha_composite(p.transform((W, H), Image.AFFINE, (1, 0, PAD - dx * mx, 0, 1, PAD - dy * my), Image.BILINEAR))
        return out.convert('RGB')
    delta = np.abs(np.array(compose(0, 0)).astype('int16') - rgb)
    strip = Image.new('RGB', (W, H))
    for i, (x, y) in enumerate([(-1, -1), (1, -1), (-1, 1), (1, 1)]):
        strip.paste(compose(x, y).resize((W // 2, H // 2)), ((i % 2) * W // 2, (i // 2) * H // 2))
    strip.save(E / 'extremes.jpg', quality=90)
    report = {
        'source': SRC.relative_to(R).as_posix(), 'source_sha256': sha(SRC), 'source_size': Image.open(SRC).size, 'scaled_to': [W, H],
        'author': 'dono do projeto (arquivo "Imagem do ChatGPT", enviado em 27/12/2026)',
        'mask_model': 'birefnet-general-lite (rembg)', 'masks': {p.name: sha(p) for p in sorted(MASKS.glob('*.png'))},
        'planes': list(planes), 'pad': PAD, 'max_offset_source_px': {'x': DX, 'y': DY},
        'neutral_mean_abs_rgb': delta.mean(axis=(0, 1)).tolist(), 'neutral_changed_pixels_gt8': float(np.mean(delta.max(axis=2) > 8)),
        'files': {p.relative_to(A).as_posix(): {'bytes': p.stat().st_size, 'sha256': sha(p)} for p in sorted(O.glob('*')) + [A / 'backdrop.jpg', A / 'backdrop-blur.jpg']},
        'visual_gate': 'PENDENTE (aprovacao exclusiva do dono)'}
    (E / 'verao-layers.json').write_text(json.dumps(report, indent=2, ensure_ascii=False), encoding='utf-8')
    print('VERAO_LAYERS', report['neutral_changed_pixels_gt8'], {k: v['bytes'] for k, v in report['files'].items()})


if __name__ == '__main__':
    ap = argparse.ArgumentParser(); ap.add_argument('--segment', action='store_true')
    segment() if ap.parse_args().segment else build()
