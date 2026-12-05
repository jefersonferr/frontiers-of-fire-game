# Motor desktop — libGDX

Porte de *Fronteiras de Fogo* para jogo de PC em Java. Este diretório é o
começo dele, e existe para ser medido, não para ser acreditado.

## Por que libGDX

O jogo é 2D isométrico desenhado em vetor, com toda a arte gerada em
código. Isso elimina quase tudo:

- **Unity** não tem desenho imediato 2D. As 1.165 chamadas de desenho
  virariam malha construída à mão ou um pacote pago. Fora que não é aberto.
- **jMonkeyEngine** é grafo de cena 3D. Daria para usar, lutando contra
  ele o tempo todo para fazer 2D chapado.
- **libGDX** tem `ShapeRenderer`, que é o equivalente direto do
  `Phaser.Graphics`, e `Lwjgl3Application`, que é o empacotamento desktop.
  Apache-2.0.

Cadeia inteira aberta: libGDX (Apache-2.0), LWJGL3 (BSD-3), OpenJDK,
Maven, e `jpackage` — que vem no próprio JDK — para os instaladores de
Windows, macOS e Linux. Nenhuma licença paga para compilar ou distribuir.

## O que já está provado

Medido neste repositório, não estimado:

| | |
|---|---|
| Métodos do `Phaser.Graphics` usados em todo o `art.js` | **19** (1.165 chamadas; 10 deles são 96%) |
| Linhas do adaptador que cobre os 19 | **229** (`Pincel.java`) |
| Diferença de pixel entre navegador e Java, mesma cena | **0,049%** acima do limiar de suavização |
| fps, 1600×900, **sem GPU** (Mesa llvmpipe sob Xvfb) | **263–278** |

A diferença de 0,049% é contorno de um pixel na silhueta: antisserrilhado
do canvas contra MSAA 8x. Nenhuma região preenchida diverge.

## As duas decisões que fazem o port caber

**1. O eixo Y não é convertido.** O Phaser cresce Y para baixo e a libGDX
para cima. Converter obrigaria a mexer em cada um dos milhares de pontos
do `art.js`. Em vez disso a câmera é montada invertida
(`camera.setToOrtho(true, …)`) e as coordenadas originais valem como
estão.

**2. O adaptador imita o Phaser, não o contrário.** `Pincel` expõe
`fillStyle`, `beginPath`, `moveTo`, `lineTo`, `fillPath`, `strokePath`
com as mesmas assinaturas. Cada função do `art.js` vira transliteração
linha a linha, preservando a ordem dos preenchimentos — que é o que
define o que fica por cima.

## O espelho

`tools/espelho-arte.mjs` desenha a mesma cena nos dois motores e falha se
a diferença passar de 0,2%. É o análogo visual do `EspelhamentoTest`, que
já guarda os números da batalha. Sem ele, uma coordenada trocada na
tradução não quebra nada — só muda o desenho, em silêncio.

```
npm pack phaser@3.70.0          # o build usa CDN; o espelho precisa local
node tools/espelho-arte.mjs
```

## O que falta

Por tamanho medido, em ordem de risco:

| Peça | Linhas | Situação |
|---|---|---|
| `src/shared/art.js` | 2.292 | **1 de 33 funções** traduzida (`drawCapela`) |
| `cenas/06-batalha-atalaia.html` | 6.155 | lógica já espelhada em `sim-java`; falta a tela |
| `cenas/11-trajeto-…` (Fase 1) | ~2.400 | nada, e **não** tem espelho em Java |
| 5 cenas narrativas | ~3.250 | nada |
| `src/i18n/en.js` | 999 | vira dado; o mecanismo não |
| Áudio | — | libGDX toca mp3/ogg; falta ligar a preferência de mudo |
| Texto | — | ainda nenhuma fonte carregada (`BitmapFont`/FreeType) |

**A dívida que mais importa:** todo o balanceamento da Fase 1 foi medido
no navegador (firme 10,1–11,2 min, ferraduras −4,2 a −4,9%, 34 fps no pior
caso). Esses números não sobrevivem sozinhos ao port. A Sonda existe para
que possam ser medidos de novo aqui — sob Xvfb, sem GPU, no renderer de
verdade — em vez de virarem palpite.
