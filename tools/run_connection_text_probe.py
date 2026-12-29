#!/usr/bin/env python3
"""Desenha a tela "Conexao perdida" com a fonte original do Minecraft, sem o Angelica (OI-27).

Uso (Linux, com Xvfb e Mesa): python3 tools/run_connection_text_probe.py JAR_DO_MOD SAIDA.png
Precisa de deps.json (tools/ci/write_deps_json.py), do setupCIWorkspace do RetroFuturaGradle, que deixa as
bibliotecas do Minecraft no cache do Gradle, e de um Java 8 (LWJGL 2). Nao abre o jogo nem conecta em servidor."""
import json, os, shutil, subprocess, sys, zipfile
from pathlib import Path
R = Path(__file__).resolve().parents[1]
jar, png = Path(sys.argv[1]).resolve(), Path(sys.argv[2]).resolve()
deps = json.loads((R / 'deps.json').read_text())
srg = next(p for p in deps if 'srg_merged_minecraft' in p)
forge = next(p for p in deps if 'recompiled_minecraft' in p)
cache = Path(os.environ.get('GRADLE_USER_HOME', Path.home() / '.gradle')) / 'caches/modules-2/files-2.1'
def lib(name): return str(sorted(cache.glob(f'**/{name}'))[0])
libs = [lib(n) for n in ('lwjgl-2.9.4*.jar', 'lwjgl_util-2.9.4*.jar', 'guava-17*.jar', 'commons-io-2.4.jar', 'commons-lang3-3.3*.jar',
        'gson-2.2.4.jar', 'log4j-api-2.0*.jar', 'log4j-core-2.0*.jar', 'authlib-*.jar', 'netty-all-*.jar', 'launchwrapper-*.jar', 'vecmath-*.jar', 'icu4j-*.jar')]
out = R / 'build/connection-text-probe'; shutil.rmtree(out, ignore_errors=True); (out / 'natives').mkdir(parents=True)
with zipfile.ZipFile(lib('lwjgl-platform-2.9.4*natives-linux.jar')) as z:
    for n in z.namelist():
        if n.endswith('.so'): (out / 'natives' / Path(n).name).write_bytes(z.read(n))
home = Path(os.environ.get('JAVA_HOME_8_X64', '/usr/lib/jvm/java-8-openjdk-amd64'))
# O Minecraft com nomes SRG vem antes: e o bytecode original, com a FontRenderer que roda sem o Angelica.
cp = os.pathsep.join([str(out), str(jar), srg, forge] + libs)
subprocess.run([home / 'bin/javac', '-nowarn', '-XDignore.symbol.file', '-encoding', 'UTF-8', '-cp', cp, '-d', out, R / 'tools/ConnectionTextProbe.java'], check=True)
sys.exit(subprocess.run(['xvfb-run', '-a', '-s', '-screen 0 1280x800x24 +extension GLX +extension RANDR', home / 'bin/java',
    '-Djavax.accessibility.assistive_technologies=', f'-Djava.library.path={out / "natives"}', '-cp', cp, 'ConnectionTextProbe', str(png)], timeout=120).returncode)
