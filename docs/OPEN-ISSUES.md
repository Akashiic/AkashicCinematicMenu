# Pendências, riscos e questões em aberto (a partir da 0.7.0-alpha.4)

Formato: **ID · gravidade · estado**. "Evidência" aponta para o que prova o item; "Próximo passo" é sugestão, não decisão.

| ID | Item | Grav. | Estado |
|---|---|---|---|
| OI-01 | `RawScope` × Angelica (blocos brancos) | Alta | Aberto — correção no mod inexistente |
| OI-02 | Intervalo inicial (~2,4 s) sem arte | Média | Aberto |
| OI-03 | `exit=1` inexplicado em `n07release` | Média | Aberto — causa nunca estabelecida |
| OI-04 | Latência de minimizar/foco (8,5 s no N03) | Média | Aberto — sem mudança de produto |
| OI-05 | Aprovação visual/sonora do dono (N10, N11) | Alta | Pendente do dono |
| OI-06 | N10 nunca rodou no modpack completo | Média | Coberta indiretamente pela N11 (herda), mas sem aceite próprio |
| OI-07 | Música: direitos da faixa e caminho "sem faixa" nas versões 0.5.2+ | Alta (jurídico) | Decisão do dono |
| OI-08 | Licença do repositório | Média | Não definida |
| OI-09 | Build depende de caminhos da máquina do autor | Média | Mitigado — workflow `build-jar` monta as deps no Actions (launchwrapper Mojang 1.12 no lugar do fork CrucibleMC 1.13); hash da CI pode diferir do build local |
| OI-10 | Lacuna: conversa do ChatGPT (R02→N11) fora do acervo | Info | Documentada |
| OI-11 | HTMLs R04 e S01 só existiam na conversa | Info | Hashes preservados, arquivos ausentes |
| OI-12 | `CURRENT_STATUS.json` defasado | Baixa | Corrigir ao próximo checkpoint |
| OI-13 | Nunca testado: mundo aberto, servidor real, login autenticado, Android | Média | Aberto |
| OI-14 | Pack diário divergente do manifesto homologado | Info | Registrado, não corrigido |
| OI-15 | Angelica 2.2.37: splash cinemático sumiu e o cliente crashou | Alta | Causa externa (NecroTempus); corrigida na ThePatcher 1.1.0-beta.39 — aceite no pack pendente |
| OI-16 | Sem foco, o fade do boot para o menu fica parado no último quadro do splash | Baixa | Aberto — decisão de design do dono |
| OI-17 | Edição de Natal no jogo (0.7.0-alpha.7) | Alta | **Relato do dono (17/11): funcionou** — escopo não detalhado; falta o registro do teste (pack/cópia, resoluções, com/sem mixer) |
| OI-18 | Texturas maiores na N12 (fundo 2000×1116; planos 2080×1196) — custo do 1º quadro do menu | Baixa | Aberto — medir no pack |
| OI-21 | 0.7.0-alpha.8: Multijogador, Discord e tema das telas de multijogador nunca rodaram no jogo | Média | Aberto — testar em cópia isolada |
| OI-22 | 0.7.0-alpha.9: listas com o tema (ganchos na `GuiSlot`) nunca vistas no jogo | Média | Aberto — testar em cópia isolada, com e sem Angelica |
| OI-23 | 0.7.0-alpha.11: Edição de Verão (arte, ornamentos e título novos) nunca vista no jogo | Média | Aberto — testar em cópia isolada + aprovação visual do dono |
| OI-24 | 0.7.0-alpha.12: cena animada (7 camadas em malha, ~5,9 mil células por quadro) sem medida de FPS no jogo nem com o Angelica | Média | Aberto — medir em cópia isolada; `animatedScene=false` ou F7 desligam |
| OI-19 | Perfis antigos `native/{classic,compact,hd,wide}` e `serif.png`/`body.png` não são carregados, mas vão no JAR | Info | Registrado — remoção só com o dono |
| OI-20 | 0.7.0-alpha.5/.7: BGM/SFX no AkashicMixer nunca rodaram no jogo | Média | Aberto — teste em cópia isolada + aceite sonoro do dono |

---

### OI-01 — `RawScope` × Angelica (blocos brancos)
* **Evidência** (ThePatcher beta.10, 23/09): o `RawScope` foi carregado às 17:14:50 pelo cliente real e o LaunchWrapper registrou **2.559 B antes / 2.646 B depois** do `AngelicaRedirectorTransformer` ⇒ o Angelica 2.2.18 **está** reescrevendo as chamadas GL do menu. O `RawScope` usa `glPushAttrib(GL_ALL_ATTRIB_BITS)`, desabilita texturas em todas as unidades e confia em `glPopAttrib()`; o GLSM do Angelica mapeia essas chamadas. Hipótese: `GL_TEXTURE_2D` fica dessincronizado ⇒ geometria válida renderiza branca.
* **Mitigação existente** (externa): *state fence* da ThePatcher (`-Dakashic.cinematicAngelicaStateFence.disable=true` o desliga). Candidato técnico PASS; **aceite em GPU real pendente**.
* **Por que não é trivial:** a N01 falhava no contexto core do Angelica quando o pacote `render` estava **excluído** dos transformers; a N02 removeu a exclusão. Logo, "excluir de volta" não é solução gratuita.
* **Próximo passo:** reproduzir os blocos brancos com a N11 pura (sem a ThePatcher) e com o fence; capturar `glGetBoolean(GL_TEXTURE_2D)` por unidade antes/depois do `RawScope`; avaliar restaurar explicitamente o estado usado (em vez de `PushAttrib` global) por meio de chamadas compatíveis com o GLSM; adicionar *probe* que rode o `RawScope` sob o redirecionador do Angelica.

### OI-02 — Intervalo inicial sem arte
N04 reduziu a 1ª arte visível de 7,479 s para 2,432 s (medição pontual, amostragem 250 ms). Resta ~2,4 s **antes** de `OpenGlHelper.initializeTextures`. A tentativa N05 (pipeline programável, antes do OpenGlHelper) foi interrompida por bloqueio da ferramenta e **não** deve ser promovida. "Primeiro pixel sem preto" **não** está aprovado.

### OI-03 — `exit=1` em `n07release`
A alpha.3 da N07 encerrou cedo, sem `hs_err` nem stacktrace fatal, antes do menu. A reexecução `n07release2` (sem manipular a janela durante o boot) passou 34+10+20 verificações, mas **isso não explica** o encerramento anterior. Nunca foi atribuído ao usuário nem ao código.

### OI-04 — Foco/minimização
N03: >12 s numa tentativa e 8,501 s na repetição para observar `active=false`. N04/N07 mediram recuperação em ≤ 409 ms agindo direto no HWND, mas **o código de foco do menu não mudou** — a diferença é de método de teste. Origem (mod, driver gráfico, SO ou automação) não isolada.

### OI-05 — Aprovação do dono
Pendentes: paleta/enquadramento (N07), SFX cerimoniais, CTA carmesim, parallax (N10), Wave 2 (N11), **Edição de Natal inteira (N12)**. Nenhum agente deve marcar como aprovado.

### OI-07 — Música de terceiros (mantida)
* A faixa é *Fluxxwave (Slowed + Reverb)*; o registro antigo do projeto pedia não baixar/ripar nem substituir. **Decisão do dono em 24/10/2026: a faixa fica** no repositório (`src/main/resources/assets/akashiccinematic/sounds/bgm/menu.ogg`, SHA-256 `6e91e747…`) e nos JARs oficiais ≥ 0.5.2, porque **outro contribuinte obteve a permissão**.
* A faixa atual (0.7.0-alpha.14, `99440d2d…`) foi enviada pelo dono em 27/12/2026; autoria e licença não informadas.
* Pendente (documentação, não bloqueia): registrar em `docs/` **quem** obteve a permissão, **de quem**, o **escopo** (redistribuição pública? licença?) e anexar a prova. Este repositório é público: se o escopo da permissão não cobrir redistribuição pública, o dono deve ajustar.
* Observação histórica: durante a montagem deste repositório a faixa foi inicialmente excluída e os Releases foram publicados `-nobgm`; isso foi revertido por esta decisão.
* Não verificado: JAR 0.5.2+ **sem** a faixa em runtime.

### OI-08 — Licença
Sem arquivo `LICENSE`: por padrão, todos os direitos reservados, e terceiros **não** podem legalmente reutilizar o código. O dono deve escolher (ex.: MIT/Apache-2.0 para o código; arte e áudio podem ter licença própria). O assistente que montou o repositório **não** escolheu por ele.

### OI-09 — Build
Dependências SRG (RFG) e `launchwrapper` vêm de pastas locais (`CubicChunks-Crucible`, `.gradle`, `ThePatcher/lib`). Falta um build público (Gradle/RFG) que baixe tudo por coordenadas Maven e rode os gates em CI. Hoje o CI público só roda o **núcleo puro**. **O workflow `core-tests` está ativo desde 25/10/2026** (`.github/workflows/core-tests.yml`): roda `run_core_gates.py` e `check_docs.py` a cada push/PR. O build do JAR contra o Minecraft (SRG) continua fora do CI.

### OI-13 — Cobertura nunca exercitada
Mundo aberto/criado/apagado, servidor `br2.xmxcloud.net:10542` (até 17/11/2026: porta 10511) em conexão real e retorno após desconexão real, login autenticado, jogabilidade prolongada, *stress*, outros drivers/GPUs, Android (o launcher mobile entrega a apresentação ao mod, mas isso é outro repositório/ciclo).

### OI-14 — Pack diário
Observado: JAR extra `mods/akashicindex-tablet-music-online-r2.jar` (`55f26820…`), 20 de 898 entradas do manifesto com hash diferente (18 configs + 2 mcdata) e a pasta diária contendo, em momentos distintos, N07 alpha.3, 0.5.0-alpha.1, 0.5.2-alpha.1 e 0.6.0-alpha.3. Autoria/momento das cópias não foi atribuído.

### OI-15 — Angelica 2.2.37 (25/10/2026)
* **Sintoma no pack:** ao atualizar o Angelica para a 2.2.37, o splash cinemático não apareceu e o cliente crashou com `NoClassDefFoundError: com/gtnewhorizons/angelica/client/font/BatchingFontRenderer`.
* **Causa:** o Angelica 2.2.24+ trocou `ResourceLocation` por id de textura GL na API de fontes; o mixin obrigatório do NecroTempus 2.0.0/2.1.0 deixou de encaixar, o `BatchingFontRenderer` não carrega e a thread de splash do Forge morre no construtor do `SplashFontRenderer`, antes do primeiro `SplashHooks.frame()`.
* **Este mod:** testado num cliente real *headless* A/B (Angelica 2.2.18 × 2.2.37): splash e menu iguais, nenhum erro GL, `splash.properties` intacto. **Nenhuma mudança de código necessária.** Evidência: `evidence/angelica-2.2.37-20261025/`.
* **Correção:** ThePatcher **1.1.0-beta.39** (a beta.38 é inerte no cliente real por causa do Mixingasm). Correção-fonte para o NecroTempus preparada no repositório da ThePatcher.
* **`splash.properties`:** o Forge grava `enabled=false` quando a thread de splash morre e o carregamento termina; se isso aconteceu no pack, volte para `enabled=true`.
* **Próximo passo:** aceite no pack completo (Windows/Intel) com beta.39.

### OI-16 — Fade do boot congela sem foco
Com a janela sem foco quando o carregamento termina (alt-tab, ou um ambiente sem gerenciador de janelas), o `CinematicMenu` abre, mas `FrameClock.tick(Display.isActive())` não avança, `visitAge` fica em 0 e o quadro de fade do boot (último estado do splash, "Loading 100%", cronômetro parado) continua na tela até a janela receber foco. Observado igual com Angelica 2.2.18 e 2.2.37 (`evidence/angelica-2.2.37-20261025/`). O relógio pausar sem foco é proposital ("no background catch-up"); a dúvida é só se o **fade de entrada** deveria usar tempo real. Decisão visual do dono; não alterado.

### OI-17 — N12 sem JAR e sem jogo
A 0.7.0-alpha.6 existe só como código e recursos. Gates PASSOU: núcleo, 10 suítes, compilação do `render` contra stubs, sintaxe dos 62 `.java`, amostras pelo código real (`evidence/natal/`). NÃO EXECUTADO: probes de bytecode/GPU, runtime no pack. `build_native.py`: FALHOU no ambiente do agente (sem deps SRG; `evidence/natal/build-native-attempt.log`) e **PASSOU na CI** `build-jar` → `AkashicCinematicMenu-0.7.0-alpha.6.jar`, `dcc69230…`, 16.226.074 B, 81 classes ([execução](https://github.com/Akashiic/AkashicCinematicMenu/actions/runs/44073307002)). A BGM nova (225,79 s) também precisa ser ouvida no jogo: início, loop e corte ao entrar no mundo. As classes `client/*` alteradas (`TransitionTheme`, `ConnectionScreenTheme`) só passaram pela análise sintática. **Próximo passo:** compilar com `--classpath-json`, registrar o SHA em `LINEAGE.md` e testar splash → menu → Opções → conexão → Sair numa cópia isolada.

### OI-18 — Custo das texturas da N12
A memória de GPU estimada fica parecida (planos: 33,6 → 35,6 MB; fundo estático: 3,8 → 8,5 MB), mas cada plano tem 2,5 M pixels lidos por `getRGB` no 1º quadro do menu (antes 1,1 M). **Próximo passo:** medir a duração do 1º quadro no pack; se houver engasgo perceptível, reduzir a fonte para ~1600 px de largura.

### OI-19 — Perfis antigos não usados
Desde a N07 o layout é responsivo por pixels (`PixelLayout`); `native/{classic,compact,hd,wide}/` (boot/panel/scene/botões) e os atlas `serif.png`/`body.png` não são lidos por nenhuma classe, mas continuam no JAR com a arte da catedral. Não removidos na N12 para não misturar limpeza com a troca de tema.

### OI-20 — BGM/SFX controlados pelo AkashicMixer (0.7.0-alpha.5, integrado na alpha.7)
*Numerado OI-17 no branch `claude/focused-tesla-4haxh8` e na evidência `evidence/alpha5-mixer-20261102/` (preservada como está); renumerado ao integrar porque a OI-17 já era a da N12.*
* **Feito (implementado, núcleo testado):** `MixerLink`/`MixerChannels` registram **Música do Menu** e **Sons do Menu** no AkashicMixer e roteiam `akashiccinematic:bgm.*` e `akashiccinematic:ui.*` (`AkashicMixerApi.routeSounds`); o mixin do mixer em `SoundManager.getNormalizedVolume` troca o slider de categoria pelo nível do canal. `MenuVolumeSource` decide quando o menu é audível (`MenuVolumeTests`, 11 checagens).
* **Não executado:** nenhum cliente real ou de desenvolvimento rodou esta combinação. A conclusão de que o slider *Música* do Minecraft deixa de parar a BGM vem da leitura do `SoundManager` 1.7.10 (`setSoundCategoryVolume` recalcula `getNormalizedVolume` e só para o som em 0), não de observação.
* **Testar (cópia isolada):** com Música do Minecraft = 0 e Música do Menu = 100 % a BGM toca; mover Música do Menu muda o volume ao vivo; mutar para a BGM e os SFX; voltar retoma; Opções → Música e Sons → Akashic Sounds Mixer não corta a BGM; sem o AkashicMixer o menu se comporta como a alpha.4; com o AkashicMixer `bab631d` (sem `routeSounds`) o log diz `MIXER_WITHOUT_ROUTING` e nada muda.

### Relato de 17/11/2026 (OI-17 / OI-20)
O dono escreveu "Funcionou essa versão" depois de baixar o JAR **0.7.0-alpha.7** (`bc7fdbee…`). É um relato do dono, registrado como tal: não diz onde rodou (pack diário ou cópia isolada), em quais resoluções, nem se o AkashicMixer estava instalado e com que build. Para fechar OI-17/OI-20 com evidência: anotar esse escopo e, se possível, guardar o `latest.log` (sem dados pessoais) da execução.

### OI-21 — Multijogador e Discord (0.7.0-alpha.8)
* **Feito (implementado, núcleo testado):** `MULTIPLAYER` → `GuiMultiplayer`; `DISCORD` abre `MenuLinks.DISCORD` sem sair do menu; telas de multijogador nas allow-lists do tema e da BGM; tela de conexão com o endereço real.
* **Não executado:** nada disso rodou num cliente. Em especial: (1) a lista de servidores com o tema (fundo, lista e botões) nunca foi vista; (2) `java.awt.Desktop` dentro do Minecraft — em macOS o vanilla usa o mesmo caminho, mas não foi testado aqui; o fallback é `Sys.openURL` do LWJGL; (3) a BGM continuar na lista de servidores e parar ao conectar.
* **Testar (cópia isolada):** clicar Multijogador → lista aparece com tema, música continua; adicionar/editar servidor e conexão direta; conectar num servidor da lista → "Conectando" mostra o endereço dele; clicar Discord (e Enter com foco nele) → abre o convite uma vez, o menu fica; clique duplo rápido não abre duas abas.

### OI-22 — Listas com o tema (0.7.0-alpha.9)
* **Estrutura Forge:** no jogo a `GuiSlot` tem o fundo em `drawContainerBackground` (sonda da CI, execução 44096295935); o transformer trata vanilla e Forge, e a sonda roda contra os dois.
* **Feito:** ganchos `listBackgroundDrawn`/`listOverlayDrawn` na `GuiSlot` (âncoras exatas; se divergirem, só a troca de textura antiga é aplicada e o log diz `GuiSlot repaint anchors diverged`). Testado contra `GuiSlot` sintética com `-Xverify:all`; sonda contra a real roda na CI.
* **Riscos:** (1) mais desenho por quadro nas telas com lista (o painel é repintado em até 3 recortes); (2) `RawScope` + scissor sob o Angelica (mesma família da OI-01); (3) a seleção da linha continua o quadro preto do vanilla; (4) o cabeçalho "REDE AKASHIC / seção" fica sob a superfície translúcida quando a lista começa acima dele.
* **Testar (cópia isolada):** Singleplayer, Multijogador (lista e adicionar servidor), Idiomas, Pacotes de recursos, Controles e Vídeo: fundo visível pela lista, faixas sem linhas vazando ao rolar, nenhum bloco branco; repetir com o Angelica.

### OI-25 — Tela preta ao abrir (alpha.13 a alpha.15; corrigida na alpha.16, falta confirmar no pack)
* **Relato do dono (27/12/2026):** o modpack abriu e ficou em tela preta. Ambiente: Windows 10, Java 21, lwjgl3ify 3.1.2, Angelica 2.2.57, Intel UHD, alpha.15.
* **[LOG]** O gancho gráfico foi instalado, mas `EARLY_GRAPHICS_READY` nunca saiu e a *Client thread* parou às 02:14:20, sem exceção. A última classe carregada (`SplashProgress`, pelo `TextureUtil`) é o último passo do Angelica dentro de `initializeTextures`; a instrução seguinte é o nosso gancho, que começava por `WindowBranding.apply()`. Trecho: `evidence/tela-preta/client-thread.log`.
* **[DOC]** Com a janela aberta, o `Display.setIcon` do lwjgl3ify chama `SDL_SetWindowIcon` na *Client thread*. No Windows o SDL usa `SendMessage(WM_SETICON)`, que espera a thread dona da janela tratar mensagens; ela está parada aguardando tarefas do lwjgl3ify. Antes de a janela existir, o mesmo `setIcon` só guarda as imagens, e a thread dona as aplica ao criá-la.
* **[INF]** Essa espera sem fim é a causa. Não foi reproduzida: o ambiente do agente não tem Windows e o Wine não executou nele.
* **Correção:** `WindowBranding.beforeWindow()` antes de `ForgeHooksClient.createDisplay()`; nenhuma chamada depois.
* **Fechar quando:** o dono confirmar que a alpha.16 abre no pack, com o título e o ícone certos. O log deve trazer `Window title and icon ready before the window opens` e depois `EARLY_GRAPHICS_READY`.

### OI-26 — Queda de FPS do loading para o menu (corrigida na alpha.17, falta confirmar no pack)
* **Relato do dono (27/12/2026):** ao sair do loading para o menu o FPS cai e fica instável.
* **Medido (Linux, sem Minecraft):** o primeiro quadro do menu levava mais de 1 s lendo cerca de 25 imagens, e cada volta ao menu repetia cerca de meio segundo ou mais. O menu usava 524 `glBegin/glEnd` por quadro. Ver `evidence/fps-menu/medicoes.log`.
* **[DOC]** `Minecraft.getLimitFramerate()` devolve 30 fora de um mundo; o `FpsReducer` do Angelica aplica o mesmo 30 por padrão (`limitMenuFrameRate`). O loading roda a até 100.
* **Correção:** `MenuAssets`/`MenuPreload` (carga no `FMLLoadCompleteEvent`), `NativeTexture.of` (reaproveita), `Quads` (agrupa) e `MenuFrameRate` (limite).
* **Limites:** outros mods ainda podem pesar nos primeiros segundos. A sonda da CI usa uma classe com a assinatura do Angelica; a classe real foi conferida só localmente.
* **Fechar quando:** o dono confirmar no pack. O log deve trazer `Menu preloaded during loading in … ms` e `Menu frame limit hook installed in Angelica`.

### OI-27 — Letras em blocos na tela de conexão (corrigida na alpha.18, falta confirmar no pack)
* **Relato do dono (28/12/2026):** print da tela "Conexão perdida" com todas as letras como blocos sólidos.
* **[DOC]** `RawScope` e `NativeVisuals.rect` deixam `GL_TEXTURE_2D` desligado, e o texto era desenhado em seguida. A `FontRenderer` original do 1.7.10 não liga a textura; a do Angelica 2.2.57 liga. Por isso o defeito só aparece sem a fonte do Angelica.
* **[LOG]** Reproduzido com o JAR da alpha.17 e a fonte original; corrigido na alpha.18: `evidence/texto-em-blocos/`.
* **[INF]** O jogo do print estava sem o Angelica (modo compatibilidade do launcher). Falta o log para confirmar.
* **[INF]** As larguras dos blocos do print correspondem a `Internal Exception: java.net.SocketException: Connection reset`. A queda é outro problema, fora deste mod.
* **Fechar quando:** o dono confirmar o texto legível no pack, com e sem o Angelica.
