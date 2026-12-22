# Motor desktop — libGDX

## Jogar no PC

Precisa só de Java 21 (OpenJDK serve). Da raiz do repositório:

```
mvn -q package                           # núcleo + motor + testes, e monta o jogo
java -jar motor/target/fronteiras-de-fogo.jar
```

O jar (26 MB, 7,6 deles da abertura) leva o núcleo, o motor, a libGDX e as bibliotecas nativas
de Windows, macOS e Linux — o mesmo arquivo roda nos três.

| Entrada | |
|---|---|
| clique numa unidade sua | seleciona (Ctrl soma ou tira; Alt ou duplo clique pega todas do tipo) |
| arrastar | seleciona na caixa (Ctrl soma) |
| clique, com seleção | no inimigo: atacar; no lobo: caçar; numa frente: colher; numa árvore: colher pinhão ou derrubar (botões Pinhão e Madeira); na água: pescar; no chão: ir em formação (vira o posto) |
| clique no portão, ou P | abre e fecha o portão |
| botão direito | limpa a seleção e desarma o modo |
| 1, 2, X | com um prédio seu selecionado: encomenda a 1ª ou a 2ª receita, cancela |
| R, C, U | arma plantar (trabalhador), catequese (capelão), cura (capelão ou pajé): o próximo clique escolhe |
| ponteiro na borda, setas | rola o mapa |
| espaço | pausa |
| M | liga e desliga a música (a escolha fica guardada) |
| A, no menu | revê a abertura |
| F11 | tela cheia |
| Esc | larga a batalha e volta ao mapa da campanha |

**O que esta versão é, e o que ainda não é.** É a batalha do Fortim
Atalaia jogável **dos dois lados** — a tela inicial escolhe a dificuldade,
o terreno tático (Decisão 5) e o lado (Decisão 6), como o painel do jogo;
Enter, no fim, volta a ela —, com o núcleo que reproduz o `update()`
do jogo **bit a bit** (ver as seções de espelho abaixo): economia, coleta,
combate, a coluna do assalto marchando escondida e aparecendo, a produção
da aldeia mandando reforço, padre, pajé, civis, roças. A seleção e as
ordens são as do jogo (`Comando`, traduzido dos handlers de ponteiro), e
o HUD é o da cena 06 desenhado (`Hud`): a barra de cima (combatentes,
trabalhadores, inimigos à vista, muralha, madeira, alimento — que pulsa
em brasa na fome —, sementes, pausa, tempo) e o rodapé da seleção, com a
ficha e os botões que o `atualizarBotoes` do jogo mostra, habilitados
pelas mesmas regras: catequese, tratar, 2ª torre, muralha, torre, roça,
quartel, as receitas do prédio e o cancelamento, e a postura (atacar ou
esperar). As fontes são as do jogo, IM Fell English SC e EB Garamond
(OFL, com as licenças em `motor/src/main/resources/fontes/`), pela
FreeType do libGDX. A névoa é pintada como no `draw()` do jogo (um
losango escuro por célula de 90 ainda não vista, sobre o mundo), e o
minimapa é o `drawMinimapa` do jogo no canto de cima à direita — chão,
água, névoa, frentes, gente e o quadro da câmera — e o clique nele leva a
câmera para lá. Na primeira vez que abre, o jogo mostra a **abertura**
(as dez pranchas da web, com a música dela), e depois toca a música da
partida no menu e na batalha. Ainda **não** há: as cenas narrativas, a
Fase 1 e o mapa da campanha, e os idiomas.

## Versão para quem joga (Linux e Windows)

`tools/empacotar.sh <versão>` monta o jogo com o Java dentro: o `jlink`
recorta um Java só com os três módulos que o jogo usa (`java.base`,
`java.desktop`, `jdk.unsupported`, ~54 MB) e o `jpackage` gera, no Linux,
um `.tar.gz` (~52 MB, qualquer distribuição x64) e um `.deb` (~49 MB; as
dependências são as do Ubuntu 24.04, então serve dele em diante); no
Windows, um `.zip` portátil e, com o WiX no PATH, um `.msi` com atalho e
menu. Cada sistema empacota no próprio sistema — o `jpackage` não faz
pacote cruzado. O pacote leva `AVISOS-DE-TERCEIROS.txt` e a pasta
`licencas/` (libGDX, LWJGL com GLFW, OpenAL Soft, jemalloc e stb,
FreeType, as duas fontes), e o `LICENSE` do jogo quando existir.

O ícone é a torre de vigia diante de uma araucária, desenhada pela
própria arte do jogo: a cena está em `motor/pacote/icone.json`, a `Sonda`
a renderiza, e `java tools/icone/Icone.java <png> motor/pacote` recorta e
grava os tamanhos e o `.ico`.

O executável aceita `--nome=valor` no lugar de `-Djogo.nome=valor`
(`--foto=saida.png --adiantar=60`, `--lado=kaingang`, `--direto`).

`.github/workflows/release.yml` faz isso nos dois sistemas: uma tag `v*`
publica uma Release com os pacotes; um push que mexa no empacotamento, ou
o disparo manual, só gera e testa. O teste de fumaça abre o executável
empacotado numa partida adiantada 60 s e grava a foto — no Windows com o
Mesa para Windows (llvmpipe) posto só na cópia de teste.

## CI

`.github/workflows/ci.yml` roda a cada push e pull request, em três
trabalhos no `ubuntu-24.04`:

- **nucleo** — `mvn -B package`: todos os testes, inclusive os espelhos bit
  a bit do núcleo contra as gravações commitadas; guarda o jar como
  artefato.
- **espelhos** — regrava no jogo real (Chromium via Playwright, Phaser
  3.70.0 baixado por `npm pack`) o mapa, o caminho, a coleta, o combate, a
  guerra e as nove partidas, e falha se algo diferir do commitado: é o
  aviso de que o jogo web mudou e o núcleo tem de acompanhar.
- **pixels** — o espelho da arte e do campo (motor sob Xvfb com Mesa
  llvmpipe contra o navegador, nos tetos de pixel), e o jar abrindo de
  verdade numa partida adiantada 60 s, com a foto guardada como artefato.

As ferramentas acham o Playwright do projeto (`npm install playwright`)
ou o global do ambiente de desenvolvimento, por `tools/pw.mjs`.

Para conferir sem ninguém na frente, o jogo tem um modo de foto:
`-Djogo.foto=saida.png -Djogo.adiantar=45` adianta a partida 45 s, grava um
quadro e sai, imprimindo as chamadas de desenho. `-Djogo.alvo=x,y` centra
a câmera num ponto do mundo; `-Djogo.selecionar=soldado` pré-seleciona um
tipo (para a foto mostrar os anéis); `-Djogo.lado=kaingang` joga do outro
lado; `-Djogo.direto=true` pula a tela inicial, e `-Djogo.menu=true` com a
foto fotografa a tela inicial; `-Djogo.telaCheia=true` abre em tela
cheia; `-Djogo.semNevoa=true` desliga a névoa. A entrada é conferida sem janela pelo `ComandoTest`: clique, duplo
clique, caixa, ir em formação, colher, atacar, portão, plantar, encomendar
e o botão direito.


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
| Diferença de pixel, 6 cenas de arte + 5 câmeras do campo + 5 retratos da partida | **≤ 0,058%** de borda; **≤ 6 px** em regiões (régua de 16 amostras) |
| fps, 1600×900, **sem GPU**, MSAA 4x em software | **63–75** |

O fps em software é piso, não estimativa de jogo: multiamostragem em CPU
é cara, e numa GPU o mesmo quadro custa uma fração disso. Sem MSAA, o
mesmo renderer fazia 263–278.

### Duas correções que o espelho forçou

**O MSAA pedido à janela não vinha.** Configurado no back buffer, foi
ignorado em silêncio sob Xvfb: as bordas saíam em escada e a vegetação
divergia 0,49%. Agora o quadro é desenhado num framebuffer multiamostrado
próprio (`Tela.java`) e copiado para a janela. Montado com GL 3.0 direto
e não com o construtor da libGDX, que exige OpenGL 4.3 — o macOS para no
4.1.

**O traço tinha juntas redondas inventadas.** O canvas usa quina (miter,
limite 10) e ponta reta; a primeira versão punha um círculo de 8 lados
em cada junta, e os galhos da araucária saíam com calombos. Junto com
círculos de mais segmentos, as duas correções derrubaram a divergência
10× nas duas cenas — sem mexer no teto do teste.

### E um furo que o espelho tinha

A primeira cena de vegetação mandava **argumentos diferentes para cada
motor**: o `opts` da araucária tinha sido desdobrado em argumentos soltos
no Java, e o JS recebia um número no lugar do objeto. O tronco saiu
`0x5a4126` de um lado e `0x4a3626` do outro — delta 16 por canal, abaixo
do limiar de 24. O teste aprovou.

Duas correções. `Opcoes.java` espelha o `opts` do JS, e a assinatura Java
passa a ser a do JS argumento por argumento. E o espelho ganhou uma
segunda métrica: pixels cuja vizinhança 3×3 *inteira* diverge acima de 6.
Suavização de borda tem um ou dois pixels de largura e nunca enche uma
vizinhança; cor errada numa área enche.

**Prova por mutação:** com o erro antigo reintroduzido no Java, a métrica
de borda dá 0,045% — a mesma da versão correta, aprovaria de novo. A de
regiões dá **8.115 px contra teto de 72**, e reprova.

### O traço translúcido

No riacho, o brilho da corrente é um traço largo com alfa 0,5. O Pincel
desenha traço como retângulos e cunhas, que se sobrepõem nas juntas — e
com alfa a sobreposição acumula: cada curva do rio ganhava um quadrado
mais claro, 0,75 em vez de 0,5. O canvas pinta a *união* da forma. O
espelho passou raspando (67 px de região contra teto de 72), e passar
raspando foi tratado como sinal, não como aprovação: as regiões estavam
todas nos vértices do riacho.

Agora o traço translúcido com junta é pintado sob stencil: cada pixel uma
vez por traço. Terreno caiu de 67 para 6 px.

### A elipse do Phaser não é elipse

`fillEllipse` e `strokeEllipse` do Phaser 3.70 fazem
`new Ellipse(...).getPoints(32)` e preenchem o polígono: são 32-ágonos.
Só o círculo é arco de verdade. O desenho foi afinado em cima disso, então
o Pincel faz o mesmo. Medido: a cena de terreno, que é a das elipses
grandes, caiu de 0,039% para 0,009%; a capela, de 8 px de região para 0.

### O limite conhecido do espelho

Os 20 px de região da cena de figuras estão todos no cocar dos arqueiros:
penas de 3 px com nervura de **0,56 px**, translúcida. Abaixo de um pixel o
canvas calcula cobertura analítica e o MSAA amostra pontos — com 4 amostras
(o máximo do llvmpipe) a nervura sai mais cheia ou mais rala conforme cai.
Não é tradução: mesmas penas, mesmas cores, mesmas posições. Numa GPU a
Tela pede 8 amostras.

## O campo da batalha

`Campo.java` desenha o chão e o cenário da cena 06 — tabuleiro, grade,
relevo, araucárias de fundo, piso do fortim, rio, lagoa, vaus e 569 itens
de mata e pedra em ordem de profundidade.

**O mapa é dado, não código.** O cenário da batalha não sai de uma função
só: depois de semeada, a mata perde as árvores que caíram no leito do rio,
abre clareira para as frentes, recebe o vau. Copiar esse encadeamento para
Java seria a segunda cópia que apodrece. Então ele é exportado do jogo
real para `src/main/resources/mapa-batalha.json`, e o
`tools/espelho-campo.mjs` reexporta a cada rodada e **falha se o arquivo
commitado divergir do que o jogo gera hoje** (provado por mutação: uma
árvore 5 px mais alta reprova).

O mesmo espelho carrega a cena 06 de verdade, começa uma partida, esconde
tudo menos as duas camadas de fundo e compara com o Java em cinco
câmeras — início (o fortim), aldeia, lagoa, meio do rio e o canto do mapa,
onde a câmera bate no limite:

| câmera | visíveis | regiões |
|---|---|---|
| início (fortim) | 0,022% | 0 |
| aldeia | 0,021% | 0 |
| lagoa | 0,008% | 0 |
| meio do rio | 0,034% | 0 |
| canto | 0,020% | 0 |

(Com a régua de 16 amostras; ver "A paliçada e a régua".)

**Desempenho, ainda não resolvido:** o campo inteiro sai a 12–19 fps sob
llvmpipe com MSAA 4x. É CPU fazendo o trabalho de GPU, mas também é
desenho refeito à toa — chão e cenário não mudam de um quadro para o
outro. O jogo no navegador já repinta o cenário só quando a câmera anda
260 px; aqui o caminho é pintar as duas camadas uma vez numa textura e só
deslocá-la. Fica para o sprint da janela.

## O mundo dinâmico

`Mundo.java` traduz o `draw()` da cena 06: dano e fogo da paliçada,
frentes de trabalho (roça, pinhão, caça, pesca, madeira, fruta), aldeia,
paiol e abarracamento, lobos, e a lista única ordenada por profundidade
com gente, prédios, peças da paliçada e portão — barras de vida, munição
dos canhões, formação nos prédios, seleção.

Ele desenha um **Retrato** (`Retrato.java`): o estado de um quadro, do
jeito que o desenho precisa. No espelho o retrato é exportado do jogo real;
no jogo, vai ser preenchido pelo núcleo. É o que permite conferir o
desenho antes de o núcleo ter combate — as unidades do JS nascem com
`Math.random`, e nenhum motor reproduziria as mesmas posições.

O espelho adianta a partida com o laço do Phaser dormindo e `update()`
chamado à mão, e tira cinco retratos: 0 s, 45 s (no fortim e na aldeia),
100 s e 135 s, com 70–78 unidades à vista e paliçada ferida. Todos passam:
borda ≤ 0,058%, regiões ≤ 3 px.

### Três erros que o espelho do mundo pegou

**`save()` guardava um nível só.** O canvas usa pilha. O Mundo faz
`save()` para deslocar a câmera; o lobo andando para a direita faz o seu
para se espelhar — e sobrescrevia o do Mundo. O deslocamento se somava a
cada quadro e o mundo saía da tela: **tela preta, sem erro nenhum**. Agora
é pilha, e `novoQuadro()` acusa `save()` sem `restore()` pelo nome.

**O tempo da partida andava sozinho.** O laço do jogo seguia em tempo real
enquanto a Sonda rodava, e o retrato "t0" saiu aos 106 s. Agora o laço
dorme assim que a partida começa, e cada quadro é renderizado à mão.

**A paliçada e a régua.** Todas as vistas do fortim falhavam com ~140 px
de região, e a da aldeia, sem paliçada, passava com 3. As estacas têm
3,9 px: com as duas bordas parcialmente cobertas, quatro amostras de MSAA
e a cobertura analítica do canvas discordam na estaca inteira. Antes de
mudar a régua, a hipótese foi **testada**: com 16 amostras por pixel
(superamostragem 2× com MSAA 4×), regiões 137 → 0 e borda 0,220% →
0,059%. Era amostragem, não tradução. Os espelhos passaram a medir com 16
amostras — e a prova por mutação foi refeita com a régua nova: o tronco
`0x5a4126` ainda reprova, com 7.848 px. O jogo, numa GPU, usa MSAA 8×.

## A janela

`Jogo.java` é o laço de um RTS determinístico: a tela roda no ritmo do
monitor, e o núcleo anda em passos fixos de 1/60 s, quantos couberem no
tempo que passou (no máximo 12 por quadro, para quem atrasa não entrar em
espiral). `Camera.java` traduz o `updateCamera` — rolagem de borda a
0,65 px/ms, setas 35% mais rápidas, a faixa do HUD que não rola, limite do
tabuleiro com folga de 120 px. `RetratoDoNucleo.java` monta o retrato do
quadro a partir da `Batalha`; o que o núcleo não modela vem do mapa.

### Dois achados que só a janela mostrou

**Tela preta ao redimensionar.** Numa tela de 1600×900 a janela abre em
90%, e copiar de um framebuffer multiamostrado mudando o tamanho é
`GL_INVALID_OPERATION`. O `GLProfiler` acusou na primeira foto do jogo —
a Sonda nunca acusaria, porque a janela dela tem o tamanho do quadro.
Agora as amostras são resolvidas num quadro do mesmo tamanho, e só a
cópia seguinte escala, em letterbox (testado em tela cheia 5:4).

**2.988 chamadas de desenho por quadro, 2.117 do campo** — chão e mata
que não mudam. `CamadaFixa.java` pinta o campo numa textura com 420 px de
folga e só repinta quando a câmera anda 260 px, os números do jogo no
navegador. Quadro: **2.988 → 872 chamadas**. E o cache desenha igual ao
direto: 0 pixel acima do limiar visível e 0 de região, no fortim e na
aldeia.

## O movimento, no núcleo

`sim-java/.../Caminho.java` traduz a pilha de movimento da cena 06 —
`moveToward`, `planWaypoint` (vau, contorno do fortim, portão e brecha),
`rumoLivre` (desvio com memória do lado), `resolverColisao`,
`respeitarPalicada`, `separarUnidades`. O terreno vem do jogo em texto
(`terreno-batalha.txt`: 775 obstáculos de mata, pedra, água e estrutura),
porque o núcleo não tem dependência nenhuma, e é guardado pelo espelho do
campo como o mapa.

**Conferido por trajetória.** `tools/espelho-caminho.mjs` faz caminhantes
andarem com o `moveToward` do próprio jogo e grava a posição passo a
passo; o `CaminhoTest` reproduz no Java. Nove cenários de 20 s — campo
aberto, mata, contorno do fortim, portão aberto e fechado, saída pelo
portão, rio pelo vau, lagoa, multidão de dez —, erro máximo **10⁻¹³ px**
(7,5·10⁻⁸ na multidão; hoje zero em todos — ver a coleta, abaixo). Daí em diante o `mvn test` confere comportamento
contra o jogo, sem navegador. Mutação: 0,26 → 0,27 rad no desvio reprova
em três cenários, apontando o passo.

## Quem nasce onde

`Batalha.povoar()` é a tradução do `spawnUnits` da cena 06: mesma ordem de
ids, mesmas formações, sorteios na mesma ordem de chamadas (com a semente
do núcleo). O `PovoarTest` confere contra o povo exportado do jogo antes do
primeiro quadro: **60 unidades em posição exata até o último bit** (a
guarnição inteira, os prédios, os coletores da aldeia) e 46 conferidas pela
regra onde o jogo sorteia (a coluna do assalto e os civis da aldeia).

Duas coisas o núcleo fazia errado, e ninguém via: os **dois canhões** não
nasciam, e a coluna do assalto tinha **12 de mãos e 23 arqueiros**, quando o
`EFETIVO` do jogo diz 20 e 15. O total batia (35). Pior: o `BatalhaTest`
afirmava 23, porque tinha sido escrito a partir do núcleo e não do jogo.

### A referência que venceu

Eu esperava que o povo no lugar certo corrigisse a coleta do fortim. Não
corrigiu — e a investigação mostrou outra coisa: a referência do
`ColetaTest` (13,44/s no fortim, 11,39/s na aldeia) tinha sido cronometrada
numa versão anterior da economia. `tools/medir-coleta.mjs` remede no jogo
de hoje: **18,00/s** no fortim (com 19,2 trabalhadores, porque a máquina
passou a formar gente) e **9,24/s** na aldeia. O núcleo dá 16,64 e 9,60.

Por coletor, que é o que separa regra de produção:

| | jogo | núcleo |
|---|---|---|
| fortim | 0,94/s | 1,11/s (+18%) |
| aldeia | 1,82/s | 3,20/s (+76%) |

O total da aldeia batia por coincidência — menos coletores, cada um mais
rápido. A causa é a **regra de coleta**: o `passoColeta` do núcleo tem ~40
linhas, o `stepVillager` do jogo, 157. Foi o sprint seguinte:

## A coleta do jogo no núcleo

O `passoColeta` saiu; entrou a tradução do ramo de coletor do `stepUnit`
e do `stepVillager`: `procurarTrabalho` com a mesma conta de custo (260 por
ocupante, 620 no quintal dos outros, −700 no que falta), `alcancavel`
(mesmo lado da paliçada, portão aberto ou brecha), recarga `gatherCd` que
começa em zero, espera junto ao portão com carga quando ele fecha, e os
trabalhadores do jogador parados no portão sem ordem. As frentes também
vêm do jogo agora: as 35, com quantidade e maturação, exportadas no
nascimento (linhas `frente` do `terreno-batalha.txt`) — o sorteio
`Geometria.semear` do núcleo saiu.

`tools/espelho-coleta.mjs` grava, no jogo, oito cenários isolados de 60 s
(aldeia com e sem comida; trabalhadores da máquina com portão aberto,
fechado, fechando no meio, sem comida, começando junto à aldeia; e os do
jogador). O `ColetaEspelhoTest` refaz cada um com `Batalha.passoIsolado`
e compara posição, carga e frente em cada amostra, e o estoque no fim.

**Resultado: bit a bit.** Erro 0 em todas as amostras, e a tolerância do
teste é zero. Para chegar lá foi preciso uma descoberta: o `Math.hypot` do
Java (fdlibm) e o do V8 (divide pelo maior, soma com Kahan) diferem no
último bit. Sozinho isso some; numa multidão de quinze em volta de uma
frente, o espaço pessoal amplifica — 2e-6 px no passo 810 viraram 197 px
no fim. Com `Caminho.hypot` reproduzindo o do V8, o erro foi a zero aqui
**e** no `CaminhoTest`, cuja multidão tinha 7,5e-8 px e agora também tem
tolerância zero.

Provado por mutação: penalidade do outro lado 620 → 310, custo de
ocupante 260 → 130, sem urgência, espera fora do portão 46 → 40, e o
alcance ignorando o portão — todos reprovam. Um ajuste fino, 260 → 250,
passa: nenhum cenário fica tão perto de um empate. É o limite honesto da
fixture.

**O que isso diz das taxas.** Isolados, os três coletores da aldeia rendem
no jogo exatamente o que rendem no núcleo: 576 em 60 s, **3,20/s cada**.
Então os 1,82/s por coletor medidos na partida inteira não são regra de
coleta — são o resto da partida: mais gente coletando (5,1 em média),
padre e pajé interrompendo, ordens, plantio, produção da IA. No fortim, os
quinze trabalhadores isolados rendem 15,5/s (portão aberto) a 16,7/s
(fechado); o núcleo na partida dá 16,54/s, e o jogo inteiro 18,00/s com
19,2 trabalhadores. A distância que sobra é do que o núcleo ainda não tem.

## O combate, no núcleo

`Batalha.stepUnit` é agora a tradução do `stepUnit` da cena 06 na mesma
ordem de ramos, e o combate inteiro dele: marcar o inimigo visível mais
próximo sem sair da guarda (`foraDaGuarda`, com a exceção do pátio rompido
e a reação a quem atirou), golpe com `reducaoDeDano` (bônus do terreno +
`COBERTURA_PALICADA`), revide de quem apanha, arma de mão barrada pela
cerca e arco atirando por cima dela (`pontoDeTiro`), o atacante sem
caminho ou travado (`SEM_ACERTAR`) que derruba o trecho escolhido longe da
torre até abrir brecha, a postura de espera, ordens de ir e de atacar, e
torre e canhão (`stepStructure`, com `CANHAO_TIROS` contados).

`tools/espelho-combate.mjs` grava oito cenários no jogo — assalto à face
oeste com portão fechado e aberto, dragões no campo, canhão sem pólvora,
espera e ordens, atacante travado (mão e arco cortando a cerca), reação
ao tiro e a aldeia que larga o serviço para se defender. O
`CombateEspelhoTest` refaz cada um e compara posição, vida, viva ou morta,
alvo e a vida de cada trecho da paliçada: **bit a bit, tolerância zero**,
inclusive a brecha aberta no assalto.

**O que o espelho achou.** O `moveToward` do jogo começa perguntando pela
guarda — ponto fora do posto, a unidade não vai, e é isso que segura a
guarnição na muralha. O `Caminho` do núcleo não sabe de posto, e um dragão
do pátio com o portão aberto saía atrás do alvo no núcleo e ficava no
jogo. A pergunta foi para `Batalha.mover`, antes do `Caminho`.

Mutação: doze reprovam, cada uma no cenário que a exercita. Duas passam e
estão registradas no teste: `REACAO_TEMPO` (nenhum cenário tem pausa de 5
a 7 s entre golpes) e o teto de 0,8 da redução, inerte no jogo inteiro —
o melhor terreno (0,28) mais a cerca (0,42) dá 0,70.

Na partida completa do núcleo o combate quase não acontecia: a coluna do
assalto nasce escondida, e quem a traz à luta é a IA da marcha. Foi o
sprint seguinte:

## A IA do assalto e a névoa, no núcleo

`Batalha.vigiar()` é a parte do `update()` que decide quem se vê e quando
o assalto marcha, na ordem do jogo: a vista em volta de cada unidade do
jogador (`revealAround`, células de 90 pelo centro, torre 300, quem não
combate 150, o resto 205 × visão da herança), o alarme da paliçada
(`ALARME_PERTO`, `ALARME_RAIO`), quem foi avistado sai da névoa, e a
impaciência (`IMPACIENCIA` depois da última onda) com a ordem de assalto e
o `pontoLivre`. No `stepUnit`, o escondido da máquina marcha
(`avancarEscondido`: espera a hora, anda ao ponto de reunião, aparece ao
chegar — `CHEGOU_MARCHA` — ou quando o prazo vence).

**O sorteio do jogo, reproduzido.** O assalto nasce sorteado e a ordem de
assalto espalha destinos com `Math.random`. O `abrirBatalha` agora aceita
uma semente e troca o `Math.random` da página por um gerador semeado antes
de qualquer script; o que o jogo sorteia durante a gravação vai na
fixture, e o núcleo consome a mesma sequência (`Batalha.aleatorio`).

`tools/espelho-guerra.mjs` grava três partidas inteiras de 240 s — do
nascimento (o povo do instante zero, com hora de saída, ponto de reunião e
prazo de marcha de cada atacante) à derrota da coluna — rodando a parte
guerreira do `update()`: duas com o fortim completo (sementes diferentes) e
uma sem guarnição, em que só o alarme, a chegada à marcha e a impaciência
tiram o assalto da névoa. O `GuerraEspelhoTest` refaz as três: 93, 93 e 55
unidades, **erro zero em todas as amostras**, com células exploradas,
alarme, ordens de assalto e muralha conferidos. Ficam fora a economia e
padre, pajé e civis, que saem da partida gravada.

Uma armadilha da gravação: um prédio da aldeia podia começar a formar
alguém nos milissegundos em tempo real antes de o laço dormir, e essa
pessoa nascia no meio da gravação num instante diferente a cada execução.
O reset zera a formação.

Mutação: alarme (perto e raio), chegada à marcha, impaciência, vista da
torre, quem é avistado sair da névoa, o relógio da saída e a marcha do
escondido — todas reprovam. Passa uma: o espalho da ordem de assalto
(240 → 200). E isso mostra um comportamento do jogo: nas três partidas, a
única ordem de impaciência cai nos coletores da aldeia — o
`ordenarAssalto` os conta como combatentes, mas o ramo de coleta do
`stepUnit` vem antes do destino, e eles seguem colhendo. O espalho nunca
chega a ser andado. Mudar isso é decisão de jogo.

**O que a guerra no núcleo diz.** Com o jogador parado, o fortim derrota
a coluna em 125–138 s em quatro de cinco sementes (na quinta a batalha
se arrasta e termina pela fome). Não é o "disputado" que a calibração da
`COBERTURA_PALICADA` mediu no jogo — e não deveria ser ainda: falta a
economia, a produção da máquina (reforços da aldeia) e a cura do pajé. É
o que vem.

**O que o movimento real fez com a calibração.** Os fatores 0,39 (pátio)
e 0,90 (campo), que descontavam o que a linha reta não simulava, saíram.
Taxa de entrega contra o medido no navegador: aldeia de −23% para −13%;
fortim de −12% para +22%. O congestionamento do pátio agora depende de
onde a tropa está — e o núcleo ainda a põe em pontos de agrupamento. As
posições iniciais do jogo são determinísticas (só a coluna do assalto é
sorteada), e exportá-las é o próximo passo.

**Dois comportamentos do jogo que as trajetórias mostraram**, e que o
núcleo reproduz porque a tradução é fiel:

- um dragão mandado contornar o fortim emperra a ~12 px do canto
  noroeste da paliçada e fica ali;
- um trabalhador mandado atravessar a lagoa emperra na margem oeste — o
  desvio é local e não contorna um corpo d'água de 400 px.

Corrigir é decisão de jogo, e se for tomada, é nos dois.

O núcleo com movimento real roda a ~15 mil passos por segundo, 250× o
tempo real: uma batalha de 3 minutos em 0,7 s.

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

## A partida inteira, no núcleo

O `Batalha.passo()` agora é o `update()` da cena 06, na mesma ordem: a
vista e a IA do assalto, as fogueiras, a ração e a fome
(`consumirAlimento`), a produção da máquina (`iaProducao`: a cada 3 s cada
prédio parado encomenda a próxima receita que o lado paga duas vezes), o
`stepUnit` de todos — com o prédio entregando gente ali dentro
(`stepPredio`: porta giratória, `pontoLivre`, id = maior + 1, e o
combatente da máquina já sai mandado para diante do portão) —, o espaço
pessoal e o desfecho do jogo (depois de 400 ms, só depois de algum
kaingang que decide ter aparecido, quando um lado fica sem ninguém que
decide).

`tools/espelho-partida.mjs` grava o `update()` DO JOGO quadro a quadro —
só o desenho desligado — em três partidas de até 360 s: duas com as
despensas do começo e sementes diferentes, e uma de escassez, em que a
fome chega e mata. O `PartidaEspelhoTest` refaz cada uma com
`Batalha.passo()`, o mesmo passo que o motor do desktop chama, e compara
cada unidade (inclusive as 14 a 26 que nascem durante a partida), muralha,
névoa, alarme, ordens, os quatro estoques, a fome de cada lado e o
desfecho: **bit a bit**, com a vitória da partida completa aos 226,6 s e a
derrota da escassez aos 183,1 s no mesmo quadro do jogo. Ficam fora padre,
pajé e os civis da aldeia.

**A descoberta do sprint: o seno do Chromium não é o do fdlibm.** A sétima
pessoa a sair da oca grande nasce na porta de ângulo 7,2, e ali o núcleo
errava por 2e-13 px. O V8 do Chrome usa, desde 2023, `sin` e `cos` da
glibc, que arredondam corretamente; o fdlibm — o `StrictMath` do Java e o
Node — erra por um ulp nesse argumento (`sin(7,2)` = …531 contra …532). O
núcleo passou a usar `Trig`: valor exato em BigDecimal, arredondado para o
double mais perto, calculado uma vez por argumento. Todos os espelhos
anteriores continuaram em zero. A ressalva fica escrita no `Trig`: a glibc
garante menos de 0,55 ulp, não arredondamento correto em todo argumento.

Mutação: cadência e rodízio da produção, folga de duas receitas, destino
do reforço, porta giratória, força da fome e o seno do fdlibm reprovam.
Passam, e estão explicadas: "com fome não se forma gente" é inerte por
construção (fome é despensa em zero, e zero não paga receita); a ordem do
produto da fogueira é equivalente com uma ou duas fogueiras (multiplicar
por 1 ou 2 é exato); e os 400 ms e o "já apareceu" do desfecho não mudam
partida que começa normal.

**O que a partida inteira diz.** Com a produção da aldeia, o assalto deixa
de ser derrotado em 130 s: a aldeia manda reforço sem parar, a guarnição
do jogador parado cai, e o desfecho varia — vitória aos 227 s numa
semente, nenhum desfecho em 360 s na outra. É o "disputado" que a
calibração da `COBERTURA_PALICADA` mediu no jogo.

## Padre, pajé, civis, roça e ordens: todo mundo na partida

Os últimos papéis entraram no `stepUnit`: o capelão (`stepPadre`: trata
se mandado, aborda quem lhe mandaram, a catequese com a chance da
autoridade da herança e o sorteio do jogo; quem aceita vira trabalhador
do fortim), o pajé (`stepPaje`), o tratamento que os dois dividem
(`tratarFerido`, a `CURA` do jogo: não volta ninguém da morte), e os
civis da aldeia passeando em volta de onde vivem (`stepCivil`, sorteando
como o jogo). O `stepVillager` ganhou o que faltava: quem é abordado pelo
capelão ou tratado pelo pajé para; plantar a roça mandada (a `ROCA`:
2,6 s para plantar, 22 s para dar espiga); e ir ao ponto mandado. As
ordens do jogador têm a sua porta no núcleo — `mandarPlantar`,
`mandarCatequese`, `mandarCurar`, `abrirPortao` —, o que o motor do desktop
vai chamar quando houver entrada.

O espelho da partida agora tem **todo mundo**, e cinco partidas: as três
de antes, uma com ordens do jogador no meio (abrir o portão, plantar duas
roças, mandar o capelão à catequese e depois a tratar feridos) e uma em
que um soldado é ferido de propósito com o capelão ao lado. Todas **bit a
bit na primeira execução**, com até 2.793 sorteios do jogo por partida
(os passeios dos civis) consumidos na mesma ordem, e as frentes novas,
as sementes e os convertidos conferidos.

**As obras do jogador**, também no núcleo e no espelho: a 2ª torre, o
quartel e a oca nova (sobem inteiros, ocupam chão como obstáculo, e a
torre muda o trecho que o assalto escolhe), o conserto da muralha (o
pior trecho, brecha primeiro) e da torre mais batida, e a postura de
espera. A partida "ordens" constrói as três, e a partida "obras" conserta
durante o assalto e põe a guarnição em espera no meio do combate — e
vence aos 201 s com 20 de 35 vivos, contra 3 de 35 na mesma semente sem
ordem nenhuma. Mutação: o obstáculo da torre, os dois consertos, a
espera que larga o alvo e a que não pega reprovam; "brecha primeiro" é
equivalente por construção (brecha ⇔ vida zero).

**Jogando de kaingang**, o fortim é da máquina: o `comandarFortim` do
jogo, no núcleo — a guarnição sai em surtida quando os atacantes à vista
são poucos (dragões primeiro, até um terço da tropa), volta quando a
surtida acaba, e o portão abre e fecha sozinho. Duas partidas de
kaingang no espelho: o assalto frontal ao portão (que perde aos 47,5 s —
a guarnição sai e o recebe) e os arqueiros a meia distância provocando
surtidas. Bit a bit, com o estado do portão conferido em cada amostra.
Mutação: a conta da surtida, dragão primeiro, o raio de vigia, o ponto de
volta e o respiro reprovam; o prazo de 30 s e a ameaça a 520 não mudam
nada nessas partidas.

**Fauna e cenário.** Os três lobos-guarás andam pelo campo (meia-volta
na água e na cerca, e reaparecem do outro lado do mundo), e caçado, o
lobo vira uma frente de caça (`LOBO_RENDE`). O clique na água abre um
pesqueiro na margem do lado de quem foi, ou reaproveita um a menos de
150; o clique numa árvore do cenário a promove a frente pela `COLHEITA`
do jogo — a araucária, em modo pinhão, fica de pé e dá pinhão; em modo
madeira, cai, sai do caminho e a camada fixa deixa de pintá-la. A partida
"fauna" do espelho caça, pesca na lagoa e no rio, derruba e colhe pinhão,
bit a bit, com os lobos, o tamanho do cenário e a soma das frentes
(quantidade e posição) conferidos em cada amostra. Mutação: rendimento
do lobo e do pinhão, o passo do lobo, a meia-volta na água, a busca da
margem, o raio do pesqueiro reaproveitado, a árvore que não sai do
caminho e o modo que não pega reprovam.

**Um comportamento do jogo que a partida mostrou:** mandado tratar um
ferido do fortim depois da catequese, o capelão não chega — fica preso
perto da aldeia por 80 s, e na segunda ordem empaca na margem do rio, em
x ≈ 1670. O núcleo faz igual. Corrigir é decisão de jogo.

Mutação: tempo e alcance da catequese, quem é abordado parar, a distância
em que o capelão "vem falar", o passeio dos civis, tempo de plantar, e a
cura (quanto e quanto tempo) reprovam. Passam, explicadas: a chance da
catequese (o único sorteio caiu longe do limite), o crescimento da roça
(nenhuma foi colhida no tempo da partida) e o descanso da cura (a segunda
ordem veio depois de ele acabar).


## A abertura, a música e o que veio da campanha 1808–1810

**A abertura** é a do `index` da web, no motor (`Abertura`): as dez
pranchas na ordem e no tempo de cada uma (8 a 11,5 s), o cruzamento de
1,4 s, a deriva lenta de cada prancha (até 5,5% de zoom e ±0,9% de
deslize, alternando o sentido entre pares e ímpares, como as animações
`deriva-a` e `deriva-b` do CSS), o fundo desfocado da mesma prancha
atrás da moldura, e a barra de baixo com o som, os dez pontos e "Pular
abertura". Setas, espaço e Enter navegam, clique no palco avança, Esc
pula. Ela aparece na primeira vez que o jogo abre (preferência
`abertura.vista`), e o menu a mostra de novo com A. `-Djogo.abertura=1`
força, `=0` pula.

As imagens são as `abertura/slide-NN.webp` do jogo, convertidas uma vez
por `tools/abertura-pc.mjs` — o próprio Chromium decodifica o webp, grava
JPEG a 95% no tamanho nativo (1664×936) e faz o fundo com o mesmo filtro
do CSS (`blur(26px) saturate(.7) brightness(.55)`), pela metade, porque
vai desfocado mesmo. São 7,6 MB em `motor/src/main/resources/abertura/`,
com os dois mp3 do jogo. O libGDX toca mp3 pelo JLayer (LGPL 2.1), que
vai dentro do jar; o aviso e a licença estão em `motor/pacote/`.

**Três coisas que a foto pegou.** A foto adianta o relógio de uma vez
(`-Djogo.aberturaMs`), e com um salto único a prancha seguinte entrava no
fim do salto, com opacidade zero — agora o relógio anda em passos de
50 ms. A sombra da moldura saía como uma faixa preta dura: o
`SpriteBatch.end()` desliga o `GL_BLEND`, e todo retângulo translúcido
depois dele saía opaco. E o `AberturaTest` (sem tela) pegou o aviso de
fim disparando a cada quadro depois de a abertura terminar.

**Da campanha 1808–1810**, o que a batalha usa: a tecnologia das
**espadas** — com ela, o dragão colonial nasce com ataque 11 em vez de 8
(`BONUS_ESPADAS` = 1,35, arredondado como o jogo). Uma partida nova no
espelho, "espadas", grava o jogo com a campanha no `localStorage`, e o
núcleo reproduz bit a bit, com o ataque do dragão conferido. E quatro
desenhos novos do `art.js` — ferraria, monjolo, casa da vila (três
variantes) e o carro de boi, vazio e carregado — numa cena nova do
espelho de pixels (`vila.json`).

## A Fase 1: a marcha de Curitiba a São Felipe

**O núcleo** (`sim-java/.../Fase1.java`) é a simulação da cena 11 inteira,
traduzida linha a linha: o mundo (o gerador congruencial do
`montarMundo`, na mesma ordem de sorteio — as 39 frentes, as 1.010 árvores
do mato, a rua de Curitiba, a ruína do Caminho de Botelho), a gente
(14 degredados, 8 voluntários e 18 da escolta, que come e não trabalha), a
marcha de saída, a picada com a cota e as oito vagas da ponta, a coleta
com a reserva de comida em minutos de ração, os canteiros, a ração, a
revolta dos degredados, a paciência dos voluntários, a névoa por células,
as ordens (`ordenar`, com o alvo do clique já resolvido) e o painel
(`construir`, `conquistar`, e os botões do rodapé).

**O espelho** (`tools/espelho-fase1.mjs`) abre a cena 11 de verdade, parada
no instante zero, e anda o passo do próprio jogo quadro a quadro, com um
robô encomendando as obras. Seis partidas: branda, firme e forçada sem
ordem nenhuma, uma com ferraduras e seis ordens do jogador (olhar a ruína,
dez ao machado, três à comida, metade dos degredados a um canteiro, a
ordem armada de construir e a de explorar), uma sem obra até a paciência
dos voluntários acabar, e a "ruína", feita para os casos que as outras não
exercitam. O `Fase1EspelhoTest` confere o mundo no instante zero e cada
amostra de cada partida — estoques, estrada, acampamento, deserções,
frentes, névoa, canteiros, tecnologias, carros e cada pessoa —, até o
desfecho. **Bit a bit na primeira execução.**

| Partida | Desfecho | Tempo | Desertaram |
|---|---|---|---|
| branda | vitória | 16,70 min | 1 |
| firme | vitória | 9,98 min | 0 |
| forçada | vitória | 12,44 min | 14 (todos os degredados) |
| ordens (com ferraduras) | vitória | 8,79 min | 0 |
| sem obra | — (parada aos 20 min) | — | 5 voluntários |

A firme fecha em 9,98 min, dentro do que fora medido no navegador para a
calibração (10,1–11,2 min, em quatro mundos).

**Mutação, e o que ela achou.** Dezessete mutações nas regras: catorze
reprovaram de saída. As três que passaram apontaram buracos na gravação,
e a partida "ruína" foi feita para fechá-los — o raio em que se acha a
ruína (um olheiro chega a 205 dela e não acha, depois a 175 e acha), quem
fica com as oito vagas da ponta (todos os 22 ao machado de uma vez) e o
que acontece com quem carrega e é mandado ao mato. Agora reprovam. Uma
sobra, equivalente por construção: o "encostou no mato" do `andar`.

**Dois comportamentos do jogo que o espelho mostrou**, e que o núcleo faz
igual — corrigir é decisão de jogo:

- *Quem carrega não entra no mato, mas também não larga a ordem.* O
  `andar` tem um desvio para "encostou no mato: desiste", que nunca
  dispara: o passo não passa de 2,5 px e a beira da faixa devolve 14 px
  para dentro. O degredado fica oscilando na beira (y entre 361 e 373),
  com a carga, até receber outra ordem.
- *A escolta não acha a ruína.* Mandado olhar, um dragão vai até ela e
  volta: só o laço de quem trabalha confere o Caminho de Botelho ao
  chegar. O roteiro do espelho mandava um dragão e nunca achava; trocado
  por um voluntário, achou.

**A tela** (`TelaFase1`) é o resto da cena: o `desenhar` (o chão, a faixa
aberta, o leito, a boca do sertão, o sítio, o mato por colunas, as
frentes, a rua de Curitiba, os carros de boi, a fogueira, os canteiros
que sobem com o trabalho, as oito obras, a gente, a marca da ordem e a
névoa), a câmera que acompanha a coluna até o jogador tocar nela, a
seleção e as ordens no idioma da batalha, e o que no navegador é HTML: a
barra de cima, o painel (objetivos com "Erguer", os medidores de revolta
e paciência, a intensidade e as tecnologias), o rodapé da seleção com a
ficha e as ordens, a faixa de aviso, o minimapa em planta e o fim. O
tempo anda em passos fixos de 1/60 s.

| Entrada na Fase 1 | |
|---|---|
| clique, Ctrl, caixa, Alt ou duplo clique | seleciona, como na batalha |
| clique, com seleção | na ponta da estrada: picada; num canteiro: levantar; numa frente: trabalhar nela; no chão: ir olhar |
| T | marca quem trabalha |
| 1, 2, 3 | intensidade branda, firme, forçada |
| H | esconde e mostra o painel |
| espaço | pausa |
| Esc | desmarca; sem ninguém marcado, volta ao menu |

**A campanha.** O que se forja na ferraria fica guardado nas preferências
do jogo (`Progresso`, o `lerCampanha` do `state.js`): com as espadas, o
dragão nasce com ataque 11 na batalha, e a tela da batalha diz que elas
vieram. A Fase 1 começa pelo mapa da campanha (seção seguinte).

Fotos de conferência: `-Djogo.fase=1` abre direto na fase,
`-Djogo.adiantar=s` adianta (com `-Djogo.robo=true` o robô do espelho
encomenda as obras), `-Djogo.alvo=x,y` centra a câmera,
`-Djogo.selecionar=todos` marca quem trabalha e `-Djogo.tecnologias=…`
força as tecnologias da campanha.

## O mapa da campanha

O jogo do PC abre, depois da abertura, no **mapa da campanha** (`TelaMapa`),
como o `index.html`: a décima prancha da abertura com o trecho já
percorrido realçado (halo claro e latão por cima do traço da arte) e o
marcador da expedição; as cinco fases, cada uma com o seu estado, os
objetivos e o botão da corrente; o acervo do que os registros dizem, com a
fonte de cada fato; e o anúncio que cobre a tela quando uma fase se fecha
e revela os fatos dela. O "Recomeçar" pede dois cliques, como na web (lá
porque o `confirm` não abre num iframe; aqui porque é o mesmo jogo), e
apaga a partida mas não o acervo.

**Os dados vêm do `campanha.js`, e a lógica é conferida contra ele.** O
`tools/espelho-campanha.mjs` roda o `state.js` e o `campanha.js` de
verdade no Node e grava (1) o `campanha.txt` que o núcleo lê — estações,
a rota lida da prancha, as fases, os fatos com a fonte — e (2) a resposta
da campanha para cada um dos 128 conjuntos de cenas concluídas: estado de
cada fase, fase corrente, próxima cena, posição, trechos percorridos e
anúncios pendentes, com e sem o primeiro anúncio visto, e uma sequência
de `revelar()`. O `CampanhaEspelhoTest` confere o núcleo
(`fronteiras.sim.Campanha`) contra tudo isso. Sete mutações na lógica
(fase a construir travando a fila, posição, trecho de obra contado como
estrada, anúncio repetido, revelar devolvendo o que já se sabia, próxima
cena): todas reprovam. No CI, o mesmo script confere que os dois arquivos
ainda são o que o `campanha.js` diz.

**O que o PC tem, e o que diz que não tem.** No PC existem a Fase 1 e a
batalha; as cenas narrativas (01 a 05) ainda não. O núcleo recebe as cenas
desta versão, e uma fase sem nenhuma delas aparece como "no navegador",
com o nome das cenas, e — como a fase "a construir" do jogo — não trava a
fila: depois da Fase 1, a corrente é a batalha. Com todas as cenas, a
resposta é exatamente a do navegador (é o que o espelho confere). O mapa
não mente sobre o que está pronto.

O fluxo: abertura, mapa; a Fase 1 e a batalha começam pelo botão da fase
corrente (Enter); a batalha passa pela tela de configuração, que ficou
também como "Batalha avulsa". O fim de uma volta ao mapa, que anuncia a
fase se ela se fechou — a batalha registra a cena 06 em qualquer
desfecho, como o `registrarEscolha('06', result)` do jogo; a Fase 1, só na
vitória.

Fotos: `-Djogo.tela=mapa` abre no mapa; `-Djogo.concluidas=11,06`,
`-Djogo.anunciadas=F1` e `-Djogo.acervo=…` forçam o progresso.

## A primeira cena narrativa: a Decisão 6

A cena 05, "Com quem se alinhar", é a primeira das narrativas no PC
(hoje na `TelaNarrativa`). Ela fecha a fase da batalha no mapa: no PC, a fase agora
pede a 05 e depois a 06, como no navegador.

**O texto não é copiado: é tirado da cena.** O `tools/textos-cenas.mjs`
abre cada cena narrativa de verdade (01 a 05) e embrulha, antes de ela
rodar, o `i18n.localize` (os objetos de dados — lados, escolhas,
resultados, o que os registros dizem), o `i18n.init` (o texto do HTML,
seletor a seletor, em português) e o `drawer.montar` (o título do
painel). Grava em `motor/src/main/resources/cenas/NN.json`; o CI confere
que ainda é o texto que a cena tem. As cinco já estão extraídas — as
próximas cenas começam com o texto pronto.

**O cenário é conferido por pixels.** O mirante (`Mirante`) é a
`MiranteScene` traduzida, e o `tools/espelho-cenas.mjs` compara o canvas da
própria cena — aberta no Chromium, o lado escolhido pelo botão do jogo, o
laço parado e um passo dado no instante T — com o mesmo quadro desenhado
pela Sonda, com a câmera da cena (zoom 16/9 e o meio pixel do `centerOn`).
Três quadros (sem lado, colonial, Kaingang): 0,003% a 0,004% de pixels
visivelmente diferentes, 0 a 17 px de região, para um teto de 0,2% e 72
px. Cinco mutações de tradução (o brilho do rio, a cor do cume, a variante
das araucárias, a cumeada, a amplitude do rio) reprovam. Duas mais finas
passaram e foram trocadas: mudar só o primeiro ponto do brilho do rio, e
a opacidade do cume de 0,7 para 0,6 — uma diferença de 3 níveis de cor,
abaixo do limiar da régua, que é calibrado para erro visível e não foi
mexido.

**Um achado da Sonda:** a transformação do Pincel persiste entre quadros,
e a Sonda desenha três; uma cena com `scaleCanvas` saía com o zoom
aplicado três vezes. As cenas do espelho agora vão entre `save` e
`restore`, como o Pincel exige do jogo.

**O fluxo é o da web.** Escolher o lado — e ele trava —, uma das três
decisões daquele lado (os medidores do HUD mudam como no jogo), e o
resultado, com o que os registros dizem e o que muda para você. A escolha
é registrada como o `registrarEscolha` (a cena fica concluída); "Tentar
outra decisão" volta às três do mesmo lado, e "Recomeçar do zero" esquece
a cena, como o `esquecerCena`. A tela da batalha herda o lado, como o
`aplicarEstadoHerdado` da cena 06: a pergunta do lado some e aparece "Da
sua partida: lado …, da Decisão 6". O painel rola com a roda do mouse;
1, 2 e 3 escolhem, Enter volta ao mapa, Esc também.

A foto de conferência nunca grava progresso (as fotos com decisão
forçada gravavam a escolha na máquina de quem as tirava).
`-Djogo.tela=05`, `-Djogo.lado05=colonial` e `-Djogo.decisao05=0` abrem a
cena adiantada; `-Djogo.escolha.05=armar|colonial` força a herança.

## As Decisões 4 e 5: as cenas com leituras

As cenas 03 ("A ordem do padre") e 04 ("Onde ficar") entram no PC, e a
`TelaCena05` virou a `TelaNarrativa`: uma tela só, movida por um `Roteiro`
por cena, com o que no HTML é código — o modo (lado que trava, na Decisão
6, ou duas leituras que se trocam à vontade, nas 4 e 5, abrindo na
colonial como o `setLens`), o céu do palco (o gradiente do `.stage-wrap`,
de entardecer na 03), o cenário, e os medidores do HUD com o valor e a cor
iniciais do HTML e as faixas de cor de cada `applyChoice`. O texto continua
vindo das cenas, pelo `tools/textos-cenas.mjs`. Tab troca a leitura.

**Os cenários, por pixels.** A cena 04 usa o mesmo fundo do mirante da 05
(o `drawBackdrop` das duas é idêntico) com outras figuras; a 03 é o
`Abarracamento` traduzido inteiro — estrelas, lua crescente, três fileiras
de araucárias, a paliçada com a passarela e o guarda-corpo, seis barracas
e a fogueira, com a chama por cima das figuras, como a ordem das camadas
do Phaser. Sete quadros no `tools/espelho-cenas.mjs`, todos passando na
primeira execução: 0,003% a 0,004% visível, de 0 a 17 px de região.
Mutações no abarracamento: a barraca deslocada, a lua mais fina e o padre
menor reprovam. Duas passam, e ficam registradas como limite da régua, que
não foi mexida: o espaçamento das tábuas da passarela (linhas de 1,6 px
quase da cor da madeira — 17 níveis de diferença por pixel, abaixo do
limiar, e fina demais para encher uma vizinhança 3x3) e a amplitude do
tremor da chama (mesmo no pico do seno, 54 px de região para um teto de
72: a chama é pequena para uma régua de quadro inteiro).

A cena 03 é a do episódio das mulheres trazidas ao abarracamento. Ela não
desenha nenhuma figura feminina, e o port também não: o guia de estilo
veda a figura feminina deste episódio.

**O que chega à batalha.** A escolha da leitura colonial da Decisão 5
vira o terreno da batalha, pelo `TERRENO_POR_ESCOLHA` do `state.js`
(campo, alto, dois postos); a leitura Kaingang registra posição e corte de
suprimento, que não viram terreno — como no `configBatalha`. A tela da
batalha esconde o que já foi decidido e diz: "Da sua partida: terreno …,
da Decisão 5 e lado …, da Decisão 6".

**A campanha no PC** agora pede, depois da Fase 1, a Decisão 5 (a Fase 3
sem a cena 01), a Decisão 4 (a Fase 4 sem a cena 02), a Decisão 6 e a
batalha. As cenas 01 e 02 aparecem no mapa como "no navegador".

Fotos: `-Djogo.tela=03` (ou 04, 05), `-Djogo.lado=kaingang`,
`-Djogo.decisao=1` e `-Djogo.tempoCena=ms`; `-Djogo.escolha.04=alto|colonial`
força a herança do terreno.

## As Decisões 1 e 3: a campanha inteira no PC

As cenas 01 ("A colheita") e 02 ("A primeira visita") completam as cinco
narrativas: a campanha do PC agora pede as mesmas cenas, na mesma ordem,
que a do navegador, e nenhuma fase aparece mais como "no navegador".

Elas trazem o terceiro modo da `TelaNarrativa`, o SIMPLES: uma
perspectiva só, com a legenda, a carta, o prompt, as escolhas e a
revelação no HTML (que o `tools/textos-cenas.mjs` já tinha extraído) e os
resultados no `localize`; "Tentar outra decisão" volta os medidores aos
valores do HTML, como o `again-btn` delas. A revelação vira um papel em
seções, uma por `<span class="label">` — a da Decisão 3 tem três ("O que o
padre escreveu", "Isto não é a carta da Esperança", "O que muda para
você") —, e as leituras das Decisões 4 a 6 usam o mesmo papel.

**Os dois cenários mais elaborados do jogo**, conferidos por pixels:
`Roca` (o Morro Morungava, a araucária desenhada na própria cena, o
milharal balançando, a escarpa com o riacho e a cachoeira, as curicacas,
a escolta e os lavradores) e `Fortim02` (o fortim recém-erguido: paliçada,
passarela, torre com sentinela, portão, barracão, capela, mosquetes, o
lobo-guará cruzando o campo e o soldado da ronda na passarela). A ordem
das camadas é a do Phaser — na 01, a camada "estática" é criada depois da
dinâmica e fica POR CIMA do campo. Os rótulos "×30", "×12", "×5" e "×3" são
texto do Phaser numa fonte do sistema: a captura os esconde, e a tela os
escreve com a EB Garamond e o contorno da FreeType. Quatro quadros, todos
passando na primeira execução (0,009% a 0,022% visível, 0 px de região).
Mutações: o espaçamento do milho, a cumeada do Morungava, a velocidade do
lobo, o portão mais estreito e o alcance da ronda reprovam; a velocidade
da curicaca passa (a ave tem 17 x 5 px: o limite da régua de quadro
inteiro, como a chama da 03), e tirar as pontas do trecho de paliçada que
tapa o soldado é equivalente — ele cai exatamente sobre as estacas da
paliçada da frente, com as mesmas pontas.

## A herança das decisões na batalha

As cinco cenas narrativas deixam medidores, e a batalha começa com eles — o
`heranca()` da cena 06, agora no núcleo (`Heranca.java`), com as fórmulas
do JS na mesma ordem de operações:

| Medidor | Vem de | Na batalha |
|---|---|---|
| suprimento | Decisão 1 | alimento no paiol (`round(sup × 4)`) e sementes (`max(4, round(4 + sup/6))`) |
| corte de suprimento | Decisão 5, leitura Kaingang | lenha (`round(60 + (100 − corte) × 3)`) |
| tensão | o maior entre Decisão 1 e Decisão 4 (Kaingang) | a guarda: quanto a guarnição persegue longe do posto |
| informação | Decisão 3 | o alcance de vista da torre e da guarnição |
| confiança | Decisão 3 | o atraso das ondas do assalto |
| autoridade | Decisão 4 (colonial) | a firmeza (vida) de milicianos e trabalhadores e a chance da catequese |
| atrito + confiança entre parcialidades | Decisões 4 e 6 | o tamanho da coluna do assalto |

No PC, jogar uma cena grava a escolha com os números do resultado, com os
mesmos nomes que o `registrarEscolha` da web usa (`id|lado|suprimento=78;…`);
uma escolha gravada antes, sem números, vale 50, como no jogo. O menu da
batalha lista o que a partida deixou, como o `textoDaHeranca`.

Conferido em três lugares:

- **`tools/espelho-heranca.mjs` → `HerancaEspelhoTest`**: a cena 06 aberta
  de verdade com as escolhas gravadas em cinco perfis (neutra, alta, baixa,
  força baixa, Kaingang alta), e o `heranca()` do jogo comparado campo a
  campo; o povo no instante em que nasce — vida pela firmeza, guarda pela
  tensão, tamanho da coluna pela força, avanço de cada atacante na faixa da
  onda vezes o atraso. Um achado: com o jogador colonial, o `quantos()` do
  jogo devolve a coluna **quebrada** (18,7 atacantes), e a formação usa
  esse número para as linhas; o núcleo faz igual.
- **`PartidaEspelhoTest`**, com três partidas novas: `heranca-alta` (a
  catequese com autoridade 78, em sorteios — 0,512 e 0,552 — que a
  autoridade neutra recusaria), `heranca-baixa` e `heranca-kaingang` (o
  fortim da máquina sai em surtida e volta com a guarda da tensão). A
  amostra da partida passou a levar a guarda de cada unidade. Erro 0 nas
  três.
- **`HerancaMotorTest`**: jogar as escolhas no motor grava os mesmos números
  que a fixture tem da web, e a herança dá o mesmo paiol, guarda e força.

Mutações: trocar visão, firmeza, guarda (no nascimento, na produção e na
volta da surtida), autoridade da catequese, atraso ou força pelo valor
neutro quebra algum teste; nomes trocados no registro e as faixas 42/58 do
menu também. Sobrevive uma, equivalente: arredondar a coluna para inteiro
antes de dividir pelas colunas da formação dá as mesmas linhas.

## Figuras que andam, e maiores

No jogo da web as pessoas são desenhadas de pé, com os membros parados, e o
jogo as desliza pelo mapa; e a 0,5 de escala têm 23 px de altura num quadro
de 1600×900. No PC isso saiu pequeno e "patinando", e esta é a única parte do
port que **se afasta de propósito do desenho da web**:

- **Caminhada** (`Arte.drawFigure`, opção `"andar"` = a fase do passo, em
  radianos): as pernas se revezam, o pé que vai à frente sobe, os braços soltos
  balançam ao contrário e o corpo quica a cada passo — soldado, miliciano,
  colono, trabalhador, kaingang, arqueiro, pajé, padre e aldeãs; no dragão, o
  passo das patas da frente. Sem a opção o desenho é o do `art.js`,
  igualzinho: o espelho de pixels da arte (31 funções) dá o **mesmo resultado
  da `main`, número a número**, e o do campo fica dentro dos tetos.
- **Contra o patinar** (`Passo`): a fase avança com a **distância andada no
  mundo** — um ciclo a cada 30 unidades —, então o pé acompanha o chão, quem
  anda mais depressa balança mais depressa, e parar é parar. A figura continua
  "andando" 140 ms depois do último deslocamento, porque o núcleo avança em
  passos fixos e um quadro pode cair entre dois. Seis testes, e as quatro
  mutações que fiz (o ciclo, o salto de teletransporte, o tempo de parada, o
  carimbo do último movimento) quebram algum.
- **Tamanho**: o padrão passou de 0,5 para **0,75** (+50%, 35 px de altura);
  o anel de seleção, a barra de vida, a marca de carga e o raio do clique
  crescem junto. `-Djogo.escalaFigura=0.5` volta ao tamanho da web, e a Sonda
  do espelho de pixels usa esse, para continuar comparando com o jogo.

O que **não** foi feito: braços de quem empunha algo (o mosquete do soldado, o
arco do arqueiro, a enxada) não balançam — só o braço livre —, e o lobo-guará e
os animais não ganharam passo novo. Vale rever o ritmo (30 unidades por ciclo) e
o tamanho a olho, jogando: eu só vi o ciclo em quadros parados.

## A ajuda (F1)

O jogo da web tem um "como jogar" — um parágrafo de instruções na batalha
(`#instructions`) e outro na Fase 1 (`#t-instrucoes`). O PC não tinha: quem
jogava não sabia que Alt+clique seleciona todos do mesmo tipo, que o
trabalhador espera ordem, que a araucária tem duas escolhas. Agora **F1**
abre a ajuda da tela em que se está, **a mesma do jogo, nos dois idiomas**,
com os destaques (`<strong>`) na cor do latão e as teclas que só o PC tem
numa linha à parte. Abre sozinha na primeira vez que se entra na batalha e na
Fase 1 (preferência guardada); fecha com F1, Esc ou um clique; e o jogo
espera, câmera inclusive, enquanto ela está aberta.

- **O texto não é copiado à mão:** `tools/textos-ajuda.mjs` abre a batalha e
  a Fase 1 de verdade, em português e em inglês, e grava o que elas mostram
  (`ajuda.json`; `ajuda-en.json` nos testes). O `AjudaTest` exige que o
  inglês montado pelo PC (`Idioma.t` sobre o português) seja o que o jogo
  mostra, e que a conversão do HTML para as marcas da libGDX não perca nem
  ganhe uma letra. Mutações na conversão e na chave do dicionário o quebram.
- **O F1 de verdade, no jar:** `tools/conferir-ajuda.sh` abre uma batalha sob
  Xvfb e um robô (`tools/RoboAjuda.java`, XTest) aperta F1, Esc, F1, F1 e
  conta os pixels do painel. O Esc que fecha a ajuda não pode largar a
  partida — o mapa pinta cartões da mesma cor, então o robô pega os dois
  erros. Tirando a guarda de propósito, o robô acusa (no F1 seguinte).
- O texto da Fase 1 em inglês fala de "Objectives, further down": é o jogo,
  e o painel de objetivos está no PC também.

## O equilíbrio da Fase 1, medido de novo

A dívida que este README apontava — o balanceamento da Fase 1 foi medido
no navegador, e esses números não sobrevivem sozinhos ao port — tem agora
resposta em duas metades: o que depende da **simulação** (o núcleo é o jogo,
bit a bit, e roda uma partida de 20 minutos em milissegundos) e o que
depende do **desenho** (que só o jar, no renderer de verdade, mede).

### A simulação, em seis mundos

O jogo só tem o mundo de semente 1, mas uma semente não separa a política do
mundo (a seção 15.8 do `docs/FASES-DA-CAMPANHA.md` já tinha pago por isso).
O núcleo ganhou a semente do `montarMundo` como parâmetro (`Fase1(tecs,
semente)`; o jogo continua na 1), e o espelho gravou **dois mundos a mais no
jogo real** — as sementes 2 e 5, injetadas na página por um gancho do teste —
que o núcleo reproduz bit a bit; ignorar a semente no núcleo derruba o
teste.

O jogador automático do documento não ficou no repositório. Este é novo
(`Fase1Equilibrio`, no teste do `sim-java`): só usa as ordens que o jogador
tem — encomendar, mandar à picada, mandar um olheiro à névoa a cada 12 s,
forjar —, e agora está guardado. Seis mundos, firme salvo onde indicado:

| política | vitórias | duração média | degredados / voluntários no fim | pico de revolta |
|---|---|---|---|---|
| só a autonomia (sem ordem de machado) | 6/6 | 10,00 min | 14 / 8 | 61% |
| + ferraduras (forja na ordem da lista) | 6/6 | 9,92 min | 14 / 8 | 60% |
| + ferraduras, forja como 1ª obra | 6/6 | 10,04 min | 11,7 / 8 | 63% |
| branda | 6/6 | 14,67 min | 11,8 / 7,2 | 31% |
| forçada | **4/6** | 15,29 min | **0** / 5,3 | 100% |
| 8 voluntários ao machado | 6/6 | 9,17 min | 14 / 8 | 55% |
| 14 voluntários ao machado | 6/6 | 8,79 min | 14 / 8 | 52% |
| 8 **degredados** ao machado | 5/6 | 11,63 min | 11,2 / 6,7 | 64% |

**O que confere com o documento** (e o `Fase1EquilibrioTest` guarda, em cada
mundo e não só na média): a fase fecha sozinha, sem perder ninguém, nos seis
mundos; a intensidade máxima o tempo todo deixa **zero degredados** em todos
e perde a fase em dois; a branda é mais lenta que a firme em todos; e o
bônus das ferraduras de graça nunca sai pior que o da comprada (o erro de
15.8). A firme sem tecnologia dá 10,00 min contra os 10,28 do documento.
Trocar a velocidade da branda, a revolta da forçada, a paciência dos
voluntários ou a ração faz algum desses testes falhar.

**O que não confere, e fica dito em vez de ajustado:**

- *Ferraduras:* o documento fala em −4,2 a −4,9%. Aqui, comprando na ordem
  da lista, são **−0,8%**; com a forja como primeira obra, o ganho aparece
  em cinco mundos (−0,3 a −1,2 min), mas num sexto a forja cedo come a
  madeira e a expedição perde os 14 degredados. O tamanho do ganho depende
  da ordem das obras — que o robô do documento escolhia de um jeito que não
  sei.
- *Machado:* o documento (15.11) diz que mandar gente ao machado "quase não
  encurta" a fase (10,44 contra 10,56). Mandar os **voluntários** encurta
  **8–12%**; mandar os **degredados** é pior que não mandar ninguém (+16%) e
  perde a fase num mundo — a revolta dos degredados no trabalho pesado. *Quem*
  vai importa mais que *quantos*, e isso o documento não tinha medido.
- *Branda e forçada:* 14,67 contra 13,84 min, e a forçada perde em 2 de 6
  mundos (nos outros quatro fecha em 11–13 min, e o documento dava 11,55). As
  sementes do documento não estão registradas; os números não são
  comparáveis além da ordem das políticas, que é a mesma.

### O desenho, no jar

Sem GPU nesta máquina (Xvfb + Mesa/llvmpipe, 1600×900, MSAA 4× em software,
vsync desligado), com as sondas novas do jar — `-Djogo.medirFps=N` mede N
quadros depois de 60 de aquecimento e imprime os fps com a decomposição do
quadro; `-Djogo.semVsync=true`; e, para o pior caso da Fase 1,
`-Djogo.intensidade=1 -Djogo.robo=true -Djogo.adiantar=570 -Djogo.revelar=true
-Djogo.alvo=1500,546` (sete das oito obras de pé, o mapa todo destapado, a
câmera no sítio). Três medidas por cena, na mesma máquina:

| cena | fps | quadro |
|---|---|---|
| batalha, partida nova | 17,8–18,7 | 55 ms |
| Fase 1, a vila, névoa fechada | 20,7–21,8 | 47 ms |
| Fase 1, câmera no sítio, névoa fechada | 15,7–16,4 | 63 ms |
| **Fase 1, pior caso (mapa destapado)** | **10,3–10,6** | **96 ms** |

A densidade do mato (o ponto da seção 15.5), medida aqui em quatro valores:

| árvores | fps | desenhar | resolver o MSAA |
|---|---|---|---|
| 650 | 13,9 | 35 ms | 31 ms |
| 850 | 11,8 | 42 ms | 37 ms |
| 1100 (a do jogo) | 10,4 | 51 ms | 40 ms |
| 1500 | 8,8 | 65 ms | 44 ms |

O que isto diz, e o que não diz:

- **Não há número comparável com os 34 fps do navegador**: lá havia GPU, aqui
  não. O que se pode comparar é a forma. A curva é a mesma — o quadro cresce
  em linha reta com as árvores —, e o custo de 650 para 1100 árvores é 1,34×
  aqui e 1,41× lá.
- **Correção do que este README dizia no sprint anterior** ("uns 40 ms são a
  resolução do MSAA em software"): era uma atribuição sem medida, e a medida
  seguinte a desmentiu. Com `-Djogo.msaa=1`, 2 e 4 o quadro sai igual (12,3,
  13,9 e 13,3 fps no pior caso; 24,0, 24,0 e 25,2 na batalha): sob llvmpipe
  o antisserrilhado não custa nada que se veja. O balde "resolver/blit" é o
  tempo até o GL terminar o que foi enfileirado — a rasterização, que roda
  assíncrona, mais os blits —, e tem um chão de ~20–26 ms mesmo numa cena
  quase vazia (a vila, 7 ms de `desenhar`).
- **Mas há uma diferença de forma que não é da GPU:** no navegador o pior
  caso da Fase 1 andava no mesmo nível da batalha (34 contra 37 fps, 0,92);
  aqui ele é **0,58** da batalha. Destapar o mapa dobra o `desenhar` (27 → 51
  ms) — o desenho do mato do port custa mais por árvore, relativamente, que o
  do Phaser. A seção seguinte conta de onde vem (as chamadas de desenho) e o
  que se tentou.

### O que custa no quadro, contado

Com `-Djogo.perfil=true` as sondas contam o que o GL recebe por quadro:

| cena | chamadas de desenho | vértices | chamadas de GL | `desenhar` |
|---|---|---|---|---|
| Fase 1, a vila | 504 | 88 mil | 5,2 mil | 7,6 ms |
| Fase 1, sítio, névoa fechada | 1.299 | 189 mil | 13,4 mil | 19,5 ms |
| Fase 1, pior caso | **3.116** | **400 mil** | **32 mil** | 40,8 ms |

O custo do pior caso cresce com a contagem — e com as **chamadas de desenho**,
não só com os vértices: cada traço translúcido de uma árvore (e a araucária
tem vários, nos galhos e no tronco com alfa 0,7) é pintado como uma forma
só, por stencil, e isso obriga a esvaziar o lote antes e depois de cada um.
É o preço da fidelidade com o canvas (ver o cabeçalho do `Pincel`). O teto do
que se podia ganhar, medido tirando o mato do quadro: **13 → 33 fps**, de 3.127
para 182 chamadas de desenho.

### O mato como sprite (`Sprites`)

Cada árvore do mato é pintada **uma vez**, com o mesmo `Arte.drawVegetacao` e o
mesmo antisserrilhado (MSAA 8×, como o quadro), numa célula de uma folha de
textura de 2048² — cor pré-multiplicada, mistura de alfa separada, resolvida
por dois blits (o GL só resolve multiamostrado para um retângulo idêntico) —,
e dali em diante o quadro desenha o sprite, na posição arredondada ao pixel.
A pintura é sob demanda, 24 por quadro no máximo; as que ainda esperam saem
pelo desenho direto, para nada aparecer depois das outras. As frentes (a
árvore que o povo corta, com a fruta que amadurece) continuam diretas: mudam.

| cena (Fase 1, 1600×900, Xvfb) | direto | sprites | |
|---|---|---|---|
| a vila | 26,8 fps | 32,0 | ×1,19 |
| sítio, névoa fechada | 19,5 | 30,4 | ×1,56 |
| **pior caso (mapa destapado)** | **12,5** | **29,4** | **×2,35** |

No pior caso: 3.132 → 183 chamadas de desenho, 402 mil → 60 mil vértices,
32 mil → 1,8 mil chamadas de GL, e `desenhar` de 37 ms para 4,5. Pintar custa
~0,9 ms por árvore (400 árvores, uma folha). A medida é toda em software; numa
GPU o ganho em fps é provavelmente menor, mas as chamadas de desenho que ele
tira são as mesmas.

Como se confere que isto não estragou a árvore:

- **Contra o desenho direto, no mesmo jar** (`-Djogo.semSprites=true`, a foto
  do pior caso das duas formas): 276 pixels de 1,17 milhão diferem em mais de
  24 níveis (0,024%), e lado a lado, ampliadas, as árvores não se distinguem.
  Não é bit a bit — a árvore cai no pixel inteiro, o direto no meio-pixel —,
  e não há espelho de pixels da Fase 1 contra o navegador (só o do campo da
  batalha e o das 31 funções do `art.js`, que não mudaram).
- **A caixa de cada célula**: `-Djogo.verificarSprites=true` pinta as 1.010
  árvores do mundo, lê a folha de volta e acusa toda célula cuja borda de 1 px
  não seja transparente (árvore cortada). Resultado: 0 de 1.010. Encolhendo
  a caixa de propósito, acusa 913 — o teste enxerga. O CI roda isso.

O que mais se tentou, com a medida de cada coisa (alternando as execuções,
cinco de cada, 1600×900 sob Xvfb):

- **Polígonos convexos em leque** em vez de triangulação por orelhas (o
  `EarClippingTriangulator` aparecia com 31% das amostras de Java no
  perfil, mas o perfil só vê Java — o tempo nativo do GL some dele). A
  região é a mesma; o espelho do campo passa igual ou melhor (cinco cenas,
  ±1 px na região, a fração de pixels visíveis de 0,043–0,059% contra o teto
  de 0,2%). **Batalha +6%** (22,5 → 23,9 fps); **Fase 1, pior caso −3%**,
  dentro do ruído (12,9 → 12,4; as faixas se sobrepõem) — a verificação de
  convexidade custa nos polígonos côncavos, que são a maioria das árvores.
- **Tabela dos 32 senos da elipse**, bit a bit igual (mesma expressão).
- **O `GLProfiler` só liga na foto de conferência** (ele checa o erro do GL
  depois de toda chamada e só servia para imprimir a contagem na foto): sem
  ganho mensurável, mas é trabalho a menos.
- **Tentei e desfiz:** resolver o MSAA direto na janela quando ela tem o
  tamanho do quadro (um blit a menos). −3 ms de blit, +1 ms de resto: ~+1
  fps, e o preço é um caminho do GL que, em driver estranho, é o erro que já
  deixou a primeira janela preta (comentário em `Tela`). Não vale.

## Em inglês

O PC fala as duas línguas do jogo, com o **mesmo dicionário**: o
`src/i18n/en.js` é gravado em `i18n/en.json` pelo `tools/textos-i18n.mjs`
(584 textos), e o `Idioma.java` é o `i18n.js` portado — `t`, `localize`, e
a fusão de listas **por índice** (a tradução de uma lista de escolhas traz
só os textos; ids e números continuam vindo do português). O português
continua sendo a origem; uma chave sem tradução cai nele.

- **Conferido contra o jogo em inglês:** o `textos-cenas.mjs` abre cada
  cena narrativa também com `?lang=en` e grava o que ela recebeu — o
  objeto do `localize` e o HTML depois do `init`. O `IdiomaEspelhoTest`
  parte do mesmo português e do mesmo dicionário e tem de chegar ao mesmo
  texto, objeto a objeto e seletor a seletor. Mutações no porte (fundir
  lista inteira em vez de por índice, perder a ordem de um objeto, ignorar
  a tradução) quebram o teste.
- **Toda chave existe:** o mesmo teste lê o código das telas e exige que
  cada chave pedida esteja no dicionário do jogo — uma chave escrita errado
  cairia no português em silêncio.
- **O que só o PC diz** (teclas, botões que a web não tem, a linha de
  título da janela) mora à parte, em `i18n/pc.en.json`, sob `pc.` — o
  `en.json` é do jogo e não se edita à mão. O teste também cobra que nada
  ali fique sem uso.
- **A abertura**, como na web: o texto está desenhado nas pranchas, em
  português, e em inglês entra uma legenda numa tira sobre a prancha.

O idioma segue o do sistema na primeira vez (o `navigator.language` da
web) e fica guardado; o botão no canto do mapa ou a tecla **L** troca, e a
tela é remontada — lá a página recarrega —, para nada ficar meio
traduzido. `-Djogo.idioma=en` força. A foto de conferência é sempre em
português, qualquer que seja a máquina.

Uma observação sobre o dicionário do jogo, não do port: o subtítulo do
hub em inglês (`hub.subtitulo`) ainda é o antigo, "Six scenes…", enquanto
o português já fala das fases da campanha. O PC mostra o que o jogo
mostra.

## O que falta

Por tamanho medido, em ordem de risco:

| Peça | Linhas | Situação |
|---|---|---|
| `src/shared/art.js` | 2.292 | **27 de 27 — completo**, cada função em ao menos uma cena do espelho |
| `cenas/06-batalha-atalaia.html` | 6.155 | **completa**: a tela (campo + mundo) e, no núcleo, o `update()` inteiro bit a bit — economia, coleta, combate, IA do assalto, produção, movimento, o comando do fortim jogando de Kaingang e a fauna |
| `cenas/11-trajeto-…` (Fase 1) | 2.708 | **jogável no PC**: a simulação inteira no núcleo, bit a bit (`Fase1EspelhoTest`), e a tela (`TelaFase1`) |
| Mapa da campanha (`campanha.js`, `index`) | 340 + 757 | **feito**: a lógica no núcleo, espelhada nos 128 estados; o mapa é o centro do jogo no PC |
| 5 cenas narrativas | 3.254 | **as cinco jogáveis no PC**, texto extraído das cenas e cenário conferido por pixels |
| A herança na batalha (`heranca()` da cena 06) | — | **feito**: os oito medidores das cenas chegam à batalha, conferidos contra o jogo com escolhas gravadas |
| `src/i18n/en.js` | 1.233 | **feito**: o mesmo dicionário, conferido contra as cenas em inglês; troca no mapa (L) |
| Abertura e música | — | **feito**: as dez pranchas, a música da abertura e a da partida, mudo guardado |

**Correção do que esta tabela dizia até o sprint anterior:** a linha da
batalha ainda dizia que o comando do fortim e a fauna não estavam no
núcleo. Estavam — as partidas `kaingang`, `kaingang-2` e `fauna` do
`PartidaEspelhoTest` os reproduzem bit a bit, e o `EspelhamentoTest` não
tem nenhuma constante do jogo sem destino declarado (`AINDA_NAO_MODELADAS`
vazio).

**A dívida que mais importa** — o balanceamento da Fase 1, medido no
navegador (firme 10,1–11,2 min, ferraduras −4,2 a −4,9%, 34 fps no pior
caso) — está paga em parte: a simulação foi medida de novo em seis mundos e
o desenho, no jar, sob Xvfb (seção "O equilíbrio da Fase 1, medido de
novo"). Os fps numa GPU de verdade seguem sem resposta — não há GPU para
medir —, e o desenho em software foi atacado pela alavanca grande (o mato como
sprite, na mesma seção).
