# N13 — Edição de Verão / Neon Genesis Zero (0.7.0-alpha.11)

Pedido do dono (27/12/2026): trocar o fundo do menu pela nova arte, com os ornamentos e detalhes, e substituir **The End of Forbidden** por **Neon Genesis Zero**. [DOC]

## Fonte
`source/verao-source.png` — 1672×941, SHA-256 `0a4b4487eb3ff249d24c6edcaec19f61a1d9579a1b679950ae8f0f66aa93844e`, enviada pelo dono em 27/12/2026 (nome original "Imagem do ChatGPT…"). O jogo usa a arte ampliada uma vez (Lanczos) para 2000×1126.

## O que muda
| Superfície | Agora |
|---|---|
| Fundo / paralaxe | 3 planos de 2080×1206: **scene** (mar, prédio, árvore), **graduates** (formandos), **hero** (a garota) |
| Enquadramento | âncora X 82 % / Y 8 %: preserva a personagem em 4:3 e o hibisco e os óculos em 21:9 |
| Paleta | azul de beca `0A1530`/`17305C`, ouro `F2C45A`, creme `FFF6E4`, vermelho de hibisco `D82B35`, rosa de buganvília `EC5AA8`, azul do mar `35B7DC` |
| Ornamentos | varal de bandeirinhas, hibiscos, flor dourada de cinco pétalas (a do grampo e dos olhos), cantoneiras; pétalas e confete no lugar da neve (só com movimento e partículas ligados) |
| Botões | mesmas posições e tamanhos; flor dourada no foco |
| Telas secundárias | widgets e listas em azul e ouro |

## Textos
| Lugar | Agora |
|---|---|
| Título (menu, loading, transição, telas secundárias) e nome do servidor do **Jogar** | NEON GENESIS ZERO |
| Menu: lema | O verão chegou, o ano termina, / e tudo recomeça do zero. |
| Menu: frase na arte | Capelos ao alto! |
| Rodapés | EDIÇÃO DE VERÃO 2027 · BOAS FÉRIAS |
| Loading | O sol já nasceu: um novo capítulo vai começar. / PREPARANDO O NOVO CAPÍTULO / O dia está clareando. |
| Transição e conexão | A TRAVESSIA DE VERÃO |

Mantido: **FORBIDDEN SERIES / 1.7.10** (nome da série do modpack; o pedido citou só o título). No rodapé do menu o dono pediu **VERSÃO DESCONHECIDA** ao lado. No loading, a frase sobre a arte saiu porque a camiseta já traz texto ali, e "FORGE 1.7.10" foi para o rodapé esquerdo.

## Regenerar
```bash
pip install opencv-python-headless numpy pillow "rembg[cpu]"   # rembg só para --segment
python tools/build_verao_layers.py             # camadas + fundo estático + evidências (máscaras versionadas)
python tools/build_verao_gui.py                # texturas das telas secundárias
python tools/preview/run_natal_preview.py      # amostras (o nome do script ficou da edição anterior)
```
Amostras em `evidence/verao/preview/`: vêm do código real de renderização num rasterizador em software; **não** são captura do jogo.
