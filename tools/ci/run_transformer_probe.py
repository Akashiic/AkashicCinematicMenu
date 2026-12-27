#!/usr/bin/env python3
"""Roda tools/SecondaryTransformerProbe.java contra as classes REAIS do Minecraft 1.7.10, usando o deps.json da CI.

* `srg_merged_minecraft.jar`: bytecode original do vanilla com nomes SRG (os que o transformer vê em runtime).
* Também roda contra o `recompiled_minecraft*.jar` (com os patches do Forge, nomes MCP): o Forge 1.7.10 tira o fundo
  da lista de `drawScreen` para `drawContainerBackground`, e é essa a estrutura que o jogo tem. As duas precisam passar.
Roda também tools/EarlyWindowTransformerProbe.java (ganchos na classe Minecraft) e confere que `Display.setIcon` só é
chamado antes de a janela existir: com ela aberta, o lwjgl3ify trava no Windows (OI-25).
Roda ainda tools/FrameRateTransformerProbe.java (limite de 30 FPS do menu no Angelica, com uma classe de mesma assinatura:
o JAR do Angelica não faz parte das dependências da CI).
Log em evidence/transformer-probe-ci.log (artifact da CI)."""
import json, subprocess, sys
from pathlib import Path
R = Path(__file__).resolve().parents[2]
deps = [Path(p) for p in json.loads((R / 'deps.json').read_text())]
pick = lambda key: next(str(p) for p in deps if key in p.name)
srg, forge = pick('srg_merged_minecraft'), pick('recompiled_minecraft')
cp = [pick('asm-tree'), next(str(p) for p in deps if p.name.startswith('asm-') and 'tree' not in p.name), pick('launchwrapper')]
out = R / 'build/transformer-probe'; out.mkdir(parents=True, exist_ok=True)
sep = ';' if sys.platform.startswith('win') else ':'
log = []
def run(args, **kw):
    r = subprocess.run(args, capture_output=True, text=True, **kw)
    log.append('$ ' + ' '.join(Path(a).name if a.endswith('.jar') else a for a in args) + '\n' + r.stdout + r.stderr)
    return r
forge_slot = run(['javap', '-p', '-classpath', forge, 'net.minecraft.client.gui.GuiSlot'])
moved = 'drawContainerBackground' in forge_slot.stdout
log.append('FORGE_GUISLOT_HAS_DRAWCONTAINERBACKGROUND=' + str(moved))
c = run(['javac', '--release', '8', '-nowarn', '-cp', sep.join(cp), '-d', str(out),
         str(R / 'src/main/java/br/com/redeakashic/cinematic/bootstrap/SecondaryThemeTransformer.java'),
         str(R / 'tools/SecondaryTransformerProbe.java')])
results = [run(['java', '-cp', sep.join([str(out)] + cp), 'SecondaryTransformerProbe', jar]) for jar in (srg, forge)] if c.returncode == 0 else []
b = 'src/main/java/br/com/redeakashic/cinematic/bootstrap/'
c2 = run(['javac', '--release', '8', '-nowarn', '-cp', sep.join(cp), '-d', str(out), *[str(R / b / (n + '.java')) for n in ('EarlyWindowTransformer', 'FrameRateTransformer', 'MenuFrameRate')],
          str(R / 'tools/EarlyWindowTransformerProbe.java'), str(R / 'tools/FrameRateTransformerProbe.java')])
if c2.returncode == 0:
    results += [run(['java', '-cp', sep.join([str(out)] + cp), 'EarlyWindowTransformerProbe', jar, kind]) for jar, kind in ((srg, 'vanilla'), (forge, 'forge'))]
    results.append(run(['java', '-cp', sep.join([str(out)] + cp), 'FrameRateTransformerProbe']))
icon_calls = [str(p.relative_to(R)) for p in sorted((R / 'src/main/java').rglob('*.java')) for _ in range(p.read_text(encoding='utf-8').count('Display.setIcon('))]
log.append('DISPLAY_SETICON_CALLS=' + ', '.join(icon_calls))
icon_ok = icon_calls == [b + 'WindowBranding.java']
text = '\n'.join(log)
print(text)
(R / 'evidence').mkdir(exist_ok=True)
(R / 'evidence/transformer-probe-ci.log').write_text(text, encoding='utf-8')
if forge_slot.returncode != 0 or c.returncode != 0 or c2.returncode != 0 or not icon_ok or len(results) != 5 or any(r.returncode != 0 for r in results):
    sys.exit(1)
