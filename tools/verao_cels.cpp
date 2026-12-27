// Exporta os desenhos das palpebras da arte v2 (docs/design/N14-verao-v2/rig/eyelids.h, do dono do projeto)
// em estagios fixos de fechamento, para o atlas de efeitos do menu. Usado por build_verao_v2_layers.py.
// Le "texture" (RGB 3344x1882) da pasta atual e grava cel-0.rgb .. cel-N.rgb (1040x720).
#include <string>
#include "common.h"
#include "eyelids.h"
int main(int argc, char** argv) {
    loadArt();
    Eyes::setup();
    for (int i = 1; i < argc; i++) {
        Eyes::draw(atof(argv[i]), 0);
        FILE* f = fopen(("cel-" + to_string(i - 1) + ".rgb").c_str(), "wb");
        if (!f || fwrite(Eyes::cel.data(), 3, Eyes::sz, f) != size_t(Eyes::sz)) abort();
        fclose(f);
    }
}
