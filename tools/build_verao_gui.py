#!/usr/bin/env python3
"""Recolore as texturas das telas secundarias para a edicao de Verao (azul de beca, ouro e vermelho de hibisco),
a partir dos originais da alpha.4 (docs/design/N12-natal/source/gui-alpha4/). Deterministico e idempotente.
Layout vanilla de widgets.png: y 46-65 desabilitado, 66-85 normal, 86-105 hover (200 px de largura)."""
import hashlib, json
from pathlib import Path
import numpy as np
from PIL import Image
R = Path(__file__).resolve().parents[1]
SRC = R / 'docs/design/N12-natal/source/gui-alpha4'
OUT = R / 'src/main/resources/assets/akashiccinematic/textures/gui'
GOLD, RED = np.array([242, 196, 90]), np.array([216, 43, 53])
sha = lambda p: hashlib.sha256(Path(p).read_bytes()).hexdigest()

out = np.array(Image.open(SRC / 'widgets_forbidden.png').convert('RGBA')).astype(float)
region = out[46:106, 0:200]
rgb = region[..., :3]; lum = rgb @ np.array([.2126, .7152, .0722]); opaque = region[..., 3] > 200
goldish = opaque & (rgb[..., 0] > rgb[..., 2] + 30)
dark = opaque & (lum < 70) & ~goldish
rgb[dark] = lum[dark][:, None] * np.array([.62, 1.0, 1.95]) + np.array([2, 4, 12])  # grafite -> azul de beca
rgb[goldish] = GOLD * (lum[goldish] / 190.)[:, None]
out[87:105, 1:3, :3] = RED; out[87:105, 1:3, 3] = 255  # friso vermelho a esquerda no hover
Image.fromarray(np.clip(out + .5, 0, 255).astype('uint8')).save(OUT / 'widgets_forbidden.png', optimize=True)

surface = np.array(Image.open(SRC / 'list_surface.png').convert('RGBA')).astype(float)
surface[..., :3] *= np.array([.80, .95, 1.25])
Image.fromarray(np.clip(surface + .5, 0, 255).astype('uint8')).save(OUT / 'list_surface.png', optimize=True)
report = {p.name: {'source_sha256': sha(SRC / p.name), 'sha256': sha(p)} for p in sorted(OUT.glob('*.png'))}
(R / 'evidence/verao').mkdir(parents=True, exist_ok=True)
(R / 'evidence/verao/verao-gui.json').write_text(json.dumps(report, indent=2), encoding='utf-8')
print('VERAO_GUI', report)
