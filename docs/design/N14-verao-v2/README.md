# N14 — Verão v2: cena animada (0.7.0-alpha.12)

Origem: `Akashic-Verao-v2.zip`, feito e enviado pelo dono em 27/12/2026.

| Pasta | Conteúdo |
| --- | --- |
| `source/` | `arte.png` (cena completa) e `base.png` (a mesma cena sem a Hu Tao), 1672×941 |
| `masks/` | `corpo` e `mechas` (do pacote do dono); `arvore`, `portao`, `formandos`, `escola` (de `segment_verao_v2.py`) |
| `rig/` | `common.h`, `cut.h`, `eyelids.h`: desenho das pálpebras do dono, usado para exportar a piscada |

## Camadas (do fundo para a frente)

| Camada | Deslocamento máximo (px da cena, 2000×1126) | Movimento próprio |
| --- | --- | --- |
| Céu e mar | 1 | nuvens derivam |
| Escola | 4 | palmeiras, faixas, flores, luz do lampião |
| Formandos | 7 | cada capelo sobe e gira; a turma pula |
| Portão e jardim | 10,5 | flores |
| Árvore | 15 | galho cede, folhas tremem |
| Mechas e Hu Tao | 19 | respiração, leque, rosto, cabelo, manga, laço, piscada, olhos, óculos, gotas |

## Como funciona

* `core/SceneLayers` (caixas e profundidades), `core/DepthCamera` (corte), `core/SceneMotion` (pesos por vértice e ondas; pose só depende da idade do quadro).
* `render/SceneLayer` (textura em malha; células vazias não são desenhadas), `render/HeroEffects` (piscada, brilhos, gotas), `render/BackdropRenderer` (ordem e queda para a arte parada).
* O movimento da garota é o `rig.h` do dono: mesmas amplitudes, períodos e instantes de piscada. O vento nas mechas (corda amortecida) é resolvido uma vez e tabelado.
* Memória de textura das 7 camadas: 38 MB (as 3 anteriores: 30 MB).

## Refazer

```sh
python tools/segment_verao_v2.py        # só se a arte mudar (SAM, rembg)
python tools/build_verao_v2_layers.py   # texturas, fundo parado e evidências
python tools/preview/run_natal_preview.py build/film 0 300 720   # quadros do filme de 10 s
```

Se as caixas mudarem, copie `depth/layers.properties` para `core/SceneLayers` (o `SceneTests` acusa a diferença).

Aprovação visual: **pendente** (só do dono).
