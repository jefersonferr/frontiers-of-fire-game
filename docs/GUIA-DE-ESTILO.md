# Guia de Estilo — Jogo de Guarapuava (Fortim Atalaia, 1810)

Este documento consolida as decisões de arte, técnica e conteúdo tomadas ao longo das seis cenas construídas até agora (A Roça da Esperança, O Primeiro Encontro, A Ordem do Padre, Onde Ficar, Com Quem se Alinhar, A Batalha do Fortim Atalaia). O objetivo é que qualquer pessoa — eu numa sessão futura, o ChatGPT editando arte, ou você revisando — consiga retomar o contexto sem reconstruí-lo do zero.

---

## 1. Direção de arte

**Estética geral:** RTS histórico com sprites de unidade detalhados — não pintura, não documento denso. Visual de madeira/latão (wood/brass) no HUD, sobreposto ao cenário do jogo.

### Araucária
Estrutura em **verticilos** (não candelabro de dois braços — essa versão foi descartada):
- Tronco fino e longo: largura ≈ `h * 0.030`, cor `0x4a3626` ou `0x5a4126` conforme a cena.
- Quatro andares de galhos, o terceiro mais largo que os demais.
- Coroa arredondada no ápice (três círculos sobrepostos).
- Raízes discretas na base.
- Função `drawAraucariaTree(g, x, h, color, alpha, variant, baseY)` — padronizada e reaproveitada em todas as cenas com paisagem.

### Morro Morungava
Nome correto — **não** "Morro do Chapéu" (trocado após correção). Silhueta de platô: topo achatado, ombros arredondados, base alargada.

### Sprites de unidade (`drawUnits`, padronizada)
- **Soldado:** farda azul, tricórnio, braços separados, cinto, botões.
- **Miliciano (`kind: 'miliciano'`):** morador armado do Corpo de Milícias.
  Mesma base do colono — camisa de pano, **sem farda e sem botões** — mas
  com talabarte de couro cruzado, mosquete e chapéu redondo de feltro em
  vez do tricórnio. A silhueta tem de se distinguir do soldado de linha à
  primeira vista, porque a mecânica os trata de forma diferente.
- **Trabalhador (`kind: 'trabalhador'`):** desenha a mesma figura de
  `aldeao`. São os lavradores pobres agregados e as pessoas escravizadas
  que sustentavam a tropa. **Não existe marcador visual separando quem era
  escravizado.** Inventar um seria, na prática, tom de pele ou correntes —
  sem lastro em fonte e degradante. A composição do grupo fica no texto
  histórico, que é onde as fontes a colocam: a mesma lógica que esta seção
  já aplica ao episódio das mulheres.
- **Padre (Chagas Lima):** sotaina preta de dobras, cíngulo, sem adorno.
- **Kaingang (grupo, `kind: 'kaingang'`):** pele à mostra, faixa de cintura simples, cabelo preso — **sem cocar por padrão**, sem pintura de guerra, sem adorno genérico. Tratados com o mesmo cuidado visual que as figuras europeias.
- **Kaingang arqueiro (`kind: 'kaingang-arqueiro'`):** mesma base, mas com arco e flecha visíveis (corda, seta encaixada) e cocar — ver seção 3 para a base de pesquisa do cocar. Usado só para a figura solo/liderança, não para o grupo.
- Todas as juntas (pernas/pescoço/cauda) são preenchidas, nunca linhas soltas.

### O que nunca desenhar
- **Nenhuma figura feminina do episódio das mulheres no abarracamento** — nem sprite, nem silhueta, mesmo descrita como "respeitosa" ou "não explícita". Tudo sobre elas fica só em texto. Isso já foi pedido e recusado várias vezes nesta conversa; a resposta não muda com reformulação do pedido.
- **Cocar genérico pan-indígena** (leque de 5+ penas em cores vivas arbitrárias — vermelho/dourado/azul/roxo/laranja). Esse desenho, gerado uma vez pelo ChatGPT, foi identificado como o estereótipo de "war bonnet" das Grandes Planícies norte-americanas, sem lastro na cultura material Kaingang.

### Cocar Kaingang (quando usado)
Baseado em pesquisa real, não em geração livre de IA:
- Penas de ave doméstica (galinha ou pato), **tingidas** — não penas exóticas multicoloridas naturais.
- Paleta: **preto e vermelho**, as cores da dualidade ritual Kamé (preto/traço) e Kairu (vermelho/ponto).
- Fontes: artigo da UNOCHAPECÓ sobre cultura material Kaingang (cocar usado por homens e mulheres em festas/comemorações, feito de penas tingidas com anilina); acervo do Museu Índia Vanuíre (peças catalogadas com penas de galinha/pato tingidas de vermelho e amarelo; chocalho com marcas Kamé/Kanhrú).
- Estrutura exata (faixa simples vs. leque radial) **não está confirmada** — o que existe no código é a melhor construção possível a partir do que foi encontrado, não uma réplica verificada.
- Contexto de uso real: festas, rituais, comemorações — **não** combates ou momentos de tensão. Vale considerar isso ao decidir onde ele aparece.

### Ambientação
- Céu: gradiente CSS no `.stage-wrap` (dia: azul; entardecer: tons mais quentes, com estrelas/lua no canvas).
- Nuvens: função `drawClouds(time)`, elipses sobrepostas com leve deriva horizontal e bob vertical em seno.
- Mata distante: bandas de araucárias em profundidades diferentes (fundo/meio/frente), cada banda com uma faixa atmosférica (`fillRect` semitransparente) atrás dela.
- **Fortim vs. abarracamento:** são o mesmo lugar, não dois locais distintos — "fortim" nomeia a fortificação (paliçada, torre de vigia), "abarracamento" nomeia o acampamento de tendas/barracões dentro dela. Confirmado por fonte acadêmica (Souza & Lino, 2021, usa a expressão "abarracamento do fortim").
- **Camadas para oclusão:** quando um elemento animado (ex.: o lobo-guará da cena 2) precisa passar atrás de outro elemento (árvores, construções), usar `Graphics` objects separados, adicionados à cena na ordem de profundidade desejada (criar primeiro o que fica atrás). Não dá para resolver isso com um só objeto de desenho.

### Fortim, cenário e obstáculos na batalha (cena 06)

O fortim da cena 06 não é uma cerca genérica: usa as mesmas funções de arte
que o resto do projeto, em `src/shared/art.js`.

- `drawPalisade(g, x1,y1, x2,y2, altura, opts)` — estacas apontadas de altura
  irregular com duas travessas. `altura` é `ALTURA_PALICADA` (34), o
  bastante para que a paliçada passe do peito de quem está do lado de
  dentro (era 34, e dava para ver o campo por entre as frestas). `opts.dano` (0..1) escurece e quebra o trecho conforme ele apanha;
  `opts.passo` controla o espaçamento das estacas — abaixo de ~20 unidades
  de mundo elas viram um borrão na projeção isométrica.
- `drawGate(g, x1,y1, x2,y2, altura, abertura, opts)` — duas folhas que
  giram para dentro. `abertura` vai de 0 (fechado) a 1 (aberto) e é
  interpolada por quadro, não trocada de uma vez. `opts.realce` acende a
  folha quando o ponteiro está em cima.
- `drawWatchtower(g, x, y, S, opts)` — a mesma torre da cena 02, traduzida
  para a projeção isométrica: quatro esteios convergentes sobre um losango,
  mãos-francesas, dois níveis de travessas, escada frontal, plataforma de
  tábuas, guarda-corpo e telhado piramidal. Não desenhe uma torre nova: a
  silhueta da cena 02 é a referência.
- `drawVegetacao(g, kind, x, baseY, h, alpha, variante, extra)` — despacha
  para araucária, pinheiro, arbusto e frutífera. A mata é mista: a araucária
  é a assinatura da paisagem, mas não pode ser a única espécie do terreno.
  Em `frutifera`, `extra` é a maturação (0..1) e muda a quantidade de frutas
  no galho.
- `drawRock(g, x, baseY, r, variante)` — polígono irregular de sete pontos,
  com face iluminada e sombra.

**Obstáculos.** Árvores, pedras e os esteios das torres entram em
`this.cenario` com um `raio`, são indexados numa grade espacial
(`CELULA_OBST`) e barram a passagem: `bloqueado(x,y,folga)` responde se um
ponto está dentro de algum, e `resolverColisao(u)` é a rede de segurança que
empurra para fora quem escorregou para dentro. O desvio de verdade acontece
em `moveToward`, que testa um leque de ângulos antes de bater. A torre é a
única unidade que fica legitimamente dentro do próprio obstáculo — ela não
anda.

**Trabalhadores esperam ordem.** As frentes de serviço estão em `TRABALHO`
(madeira, fruta, caça, plantio, pesca); `procurarTrabalho(u)` escolhe a mais
barata por distância, penalizando frente já cheia de gente. Ela **não** é
mais chamada para o trabalhador do fortim — ver "Quem espera ordem, e quem
não" na seção 6.

**A dificuldade mexe no ritmo, não só no efetivo.** `DIFICULDADE` tem
`fator` (quantas pessoas entram) e `ritmo` (multiplicador do `delta` da
simulação). Fácil corre a 0,80, difícil a 1,25. A câmera continua no `delta`
cru — quem rola o mapa não deve sentir a dificuldade nos dedos.

---

## 2. Estrutura técnica dos arquivos

**Isto mudou.** As cenas não são mais HTML autocontido com o código colado
dentro de cada uma. Há uma fonte de verdade para cada coisa, e as versões
autocontidas passaram a ser geradas.

- `cenas/` é a versão de desenvolvimento: referencia `src/shared/` e
  `src/i18n/` por `<link>` e `<script src>`. Scripts clássicos, não módulos
  ES, para abrir tanto por `http://` quanto por `file://`. Sem build step.
- `dist/` é a versão autocontida, para publicar uma cena isoladamente.
  Gerada por `node tools/build-standalone.mjs`, que embute CSS, módulos e
  tradução num arquivo só. **Nunca editar `dist/`**: editar a cena e os
  módulos, e rodar o script de novo. `dist/` não entra no git.
- Phaser via cdnjs, versão fixa
  (`https://cdnjs.cloudflare.com/ajax/libs/phaser/3.70.0/phaser.min.js`),
  com fallback para `vendor/phaser.min.js` — que é o que permite jogar e
  testar offline, ou com o CDN bloqueado.
- Fontes via Google Fonts: **IM Fell English SC** (títulos/HUD) + **EB
  Garamond** (corpo de texto), carregadas por `<link>`, nunca embutidas.
- Renderer: `Phaser.CANVAS` (não WebGL/AUTO) — decisão do ChatGPT ao editar
  as primeiras cenas, mantida por consistência de traço fino.
- Tamanhos de fonte sincronizados entre todas as cenas (mesmos valores
  `clamp()` para `.caption`, `.letter`, `.prompt`, `.choice-btn`, `.outcome`,
  `.reveal`, `.lens-note`/`.lens-btn`). Sem itálico em nenhum bloco de texto.
  **Isso agora é estrutural, não disciplina**: essas regras vivem em
  `src/shared/ui.css`, num lugar só.

### O que está compartilhado, e por quê

`src/shared/art.js` — sprites de unidade, `drawAraucaria`, nuvens, paleta.
`src/shared/ui.css` — todo o estilo comum: HUD, folha, blocos de texto.
`src/shared/i18n.js` + `src/i18n/en.js` — tradução.
`src/shared/state.js` — o estado que atravessa entre cenas.

Isto existe porque a duplicação **de fato causou divergência silenciosa**,
como este guia temia. Quando as cópias foram comparadas, havia 4 variantes
reais de `drawUnits` em 5 cenas, e três perdas concretas contra o que este
guia especifica:

- o soldado das cenas 03/04/05 havia perdido os **botões de latão**, a
  escarcela do tricórnio e o mosquete;
- a araucária das cenas 03/04/05/06 havia perdido as **raízes discretas**;
- as nuvens das cenas 04/05 haviam perdido a camada base e os realces.

A união fiel a este guia foi restaurada em `art.js`. A variação que é
legítima entre cenas virou **parâmetro**, não cópia: pose do soldado
(mosquete ou braço baixo), cor do tronco (0x4a3626 ou 0x5a4126 conforme a
cena), céu de dia ou de entardecer, ancoragem da figura no topo (cenas
narrativas) ou no chão (batalha).

### Ao receber arquivos editados pelo ChatGPT
1. Extrair o zip, comparar (`diff`) contra a última versão publicada antes de mesclar qualquer coisa.
2. Checar por referências locais quebradas (`./phaser.min.js`, `./css2`) — trocar por CDN.
3. Checar por lixo de extensão de navegador colado no "salvar página" (`ezoic`, `adsbygoogle`) — remover.
4. **Ler o diff procurando por conteúdo que viole a seção 1** (sprites de mulher, cocar genérico) antes de mesclar qualquer coisa de arte.
5. Validar sintaxe JS (`node --check`) antes de publicar.
6. Publicar de volta no mesmo `url` do artifact, não criar um novo.
7. **Se a edição mexeu em arte compartilhada** (sprite, araucária, nuvem,
   paleta), a mudança tem que voltar para `src/shared/art.js`, não para uma
   cena. Uma correção aplicada só numa cena é exatamente como as
   divergências acima começaram.

### Ao editar CSS ou arte, verifique de verdade

O que pegou os erros desta refatoração, e vale repetir:

- `node --check` em cada bloco `<script>` e em cada módulo.
- Abrir as seis cenas num navegador de verdade e conferir que não há erro de
  JS no console. Uma regex ingênua de CSS cortou um `@media` no primeiro
  `}` e jogou `.hud-bar` para dentro do bloco de mídia — o HUD de três cenas
  quebrou sem nenhum erro aparecer.
- Comparar **estilo computado** antes e depois (`getComputedStyle` em
  `.hud-bar`, `.hud-chip`, `.caption`, `.letter`, `.prompt`, `.choice-btn`,
  `.reveal`, `.stage-wrap`, `.sheet`, com as dimensões de caixa). Diff de
  pixels sozinho engana: o canvas anima, então nuvens e figuras mudam entre
  duas capturas mesmo sem regressão nenhuma.
- Nenhuma string de tradução escrita via `textContent` pode conter marcação
  HTML — a tag aparece literal na tela. Vale um teste que percorra as chaves
  de texto simples procurando `<tag>` e `&entidade;`.

---

## 3. Sistema de HUD e mecânica de decisão

- HUD com "chips": ícone + rótulo + **medidor** (barra de progresso, para variáveis numéricas) **ou** **valor categórico** (texto simples, para estados como "terreno tático" que não são uma escala 0–100). Os dois tipos convivem na mesma cena quando fazem sentido (ex.: Decisão 5).
- Cores do medidor: verde (padrão) / âmbar (`warn`) / vermelho (`danger`), calculadas por limiar no JS a cada escolha.

### Duas mecânicas de leitura, para dois tipos de decisão
- **Alternador livre** (usado nas Decisões 4 e 5): dois botões, "Leitura colonial" / "Leitura Kaingang", trocáveis a qualquer momento, sem compromisso. Usado quando a cena mostra a mesma cena por dois ângulos sem que um jogador precise "escolher lado" — os dois pontos de vista coexistem.
- **Escolha travada** (usada na Decisão 6): tela inicial de escolha de lado, sem alternador depois. Usada quando o próprio documento de design diz que aquela decisão determina de que lado o jogador luta. Nesta demonstração existe um link discreto para reiniciar e conferir o outro lado — isso é só uma facilidade da demo, não como o jogo completo se comportaria.

### Padrão de conteúdo em cada decisão
- **Caption:** contexto de cena, tom de legenda.
- **Letter:** trecho da fonte primária, sempre **parafraseado** (nunca citação literal entre aspas, a menos que a fonte tenha sido verificada palavra por palavra) — decisão tomada depois que a frase "Vão agora doze pessoas..." foi identificada como citação sem verificação direta do texto de 1842.
- **Prompt + choices:** decisão jogável, com tag explicando o trade-off mecânico de cada opção.
- **Outcome:** o que acontece na ficção + `delta` (resumo do efeito mecânico).
- **Reveal:** dividido em "o que os registros de fato dizem" (fato histórico fixo, com fonte citada) + "o que muda para você" (efeito mecânico, sempre deixando claro que o fato documentado não muda com a escolha do jogador — só o estado tático/narrativo que carrega para frente).

### Personagem fictício
**Katui** (antes "Jykre") — composto fictício Kaingang, criado porque não há nome de liderança documentado para essas cenas ("Pahi" nos relatos é título, não nome próprio). Isso é declarado no próprio texto do jogo, não escondido.

---

## 4. Fontes historiográficas usadas até agora

- Francisco das Chagas Lima, *Memória sobre o Descobrimento e Colônia de Guarapuava* (1842, escrita ~1827) — relato de primeira mão, mas retrospectivo (quinze anos depois dos fatos); tratado sempre com essa ressalva.
- Almir Antonio de Souza e Jaisson Teixeira Lino, "Índios, milicianos e colonos no sul do Brasil...", revista *História* (São Paulo), v.40, 2021 — confirma o sítio escolhido contra a vontade de Diogo Pinto, a origem do nome Atalaia, e o termo "abarracamento do fortim".
- Fabio Pontarolo, *Terra, trabalho e resistência na fronteira agrária* (UNIOESTE, 2019).
- Artigo da UNOCHAPECÓ sobre cultura material Kaingang (cocar, adornos, pintura corporal Kamé/Kairu).
- Acervo do Museu Índia Vanuíre (peças catalogadas: arco em miniatura, chocalho ritual).
- Marcondes (1998), HIST-16 — além do lobo-guará (abaixo): o nome Kaingang do território, **Coranbang-rê** ("campo grande e claro"); a composição da expedição — **300 pessoas**, sendo 200 soldados, **2 canhões**, 100 povoadores com gado e pessoas escravizadas, 2 padres, prático de medicina, barbeiros, parteira e farinheira; e o **relógio de 72 dias** entre a fundação do fortim (17/06/1810) e o ataque. Também a **destruição do Aldeamento do Atalaia em 1825**, registrada sem atribuir culpa a guerras entre grupos indígenas. E a caça ao lobo-guará pela carne e uso da pele para dormir (p. 39 e 45), os Guarani caçando o guará na Serra do Capivaruçu, hoje Serra da Esperança (p. 20), e a quase extinção do bicho no município já em 1998. Traz também a etimologia *guará* + *puava*, que este guia registra como **tradição concorrente**, não como fato — e fala em "matilhas", onde o projeto a contraria de propósito (ver seção 6). **Falta a referência completa:** autor por extenso, título, edição e ano de publicação.

**Regra geral:** o resultado histórico documentado (os grandes fatos de 1810–1819) nunca muda com a escolha do jogador — só a dinâmica mecânica do jogo (recursos, unidades, terreno, aliados) muda de verdade.

---

## 5. Bilinguismo (pt-BR / en)

O **português é o idioma de origem**: é nele que o conteúdo histórico foi
pesquisado e escrito, e é onde ele continua morando — no HTML das cenas e
nos objetos de conteúdo do JS. `src/i18n/en.js` contém **só inglês**, como
camada de sobreposição. Não existe uma segunda cópia do texto em português,
e portanto não há como as duas divergirem.

Uma chave sem tradução cai no português original em vez de virar texto
vazio: o jogo nunca fica ilegível por falta de tradução.

As **regras da seção 1 não mudam com o idioma**. Nenhuma figura feminina do
episódio do abarracamento é desenhada em nenhum idioma; o cocar Kaingang
segue a mesma base de pesquisa; e "Kaingang" nunca é traduzido nem
pluralizado com `-s`, como as parcialidades (Camé, Votorão, Dorin, Xocrén) e
os pares rituais Kamé/Kairu. As notas de tradução completas estão no
cabeçalho de `src/i18n/en.js`.

Termos sem equivalente ficam em português com glosa curta na primeira
aparição: *fortim*, *abarracamento*, *roça*.

## 6. Efetivos da batalha

Os números vêm do briefing do autor do projeto, **e ainda faltam as fontes
específicas para eles** — o que esta seção exige de qualquer afirmação
histórica. Registrados aqui para não se perderem, e marcados como pendência
de fonte:

- Na região, cerca de **300 Kaingang**.
- Do outro lado, **~200 soldados**, **~30 pessoas escravizadas e
  empregadas** abrindo estrada e **~70 lavradores pobres agregados** — mas
  espalhados entre Linhares, na parte baixa, a serra e o fortim.
- Presentes no ataque de 29 de agosto de 1810: estima-se **no máximo 60
  pessoas**.

O que o jogo usa, na tabela `EFETIVO` no topo da cena 06 — **e este
parágrafo já esteve errado**: dizia 25 soldados + 10 milicianos de um lado e
23 de mão + 12 arqueiros do outro, números de antes de o dragão existir e com
os dois tipos Kaingang trocados de lugar. O que está no código, e foi
conferido linha a linha:

| lado | composição | combatentes |
| --- | --- | --- |
| colonial | 15 soldados + 6 milicianos + 14 dragões | **35** |
| colonial | 15 trabalhadores (não combatem, não contam no desfecho) | — |
| Kaingang | **20 de mão + 15 arqueiros** | **35** |

Isso soma 50 no fortim — o briefing citava 60 como teto de gente presente, e
ficou o detalhamento, que é o número específico e o que casa com "força de
ataque comparável" entre os dois lados.

A composição Kaingang já foi 12 de mão + 23 arqueiros, e a aldeia já teve
**4** coletores em vez de 2. As duas mudaram por medição, não por gosto — ver
*"Rebalanceio pelo efetivo, e o que a varredura mostrou"*.

**Dificuldade** mexe só no efetivo combatente do lado do jogador: fácil
+20%, médio igual, difícil −20%. Os 15 trabalhadores não escalam — são a
contagem histórica de quem sustentava a tropa, não força de combate.

**Trabalhadores não combatem**: coletam madeira e alimento. Por isso atacar
quem colhe é estratégia de verdade, dos dois lados, e o HUD conta
combatentes e trabalhadores separado — somar tudo num número só esconderia
exatamente a informação que decide a partida.

### Guarnição guarda o posto

Sem ordem explícita do jogador, uma unidade engaja só o que alcança sem
abandonar o posto (`posto` e `guarda` em `makeUnit`); uma ordem do jogador
passa por cima disso e passa a valer como o novo posto. Atacante tem guarda
infinita e avança sobre o mapa; a guarnição do fortim para na muralha.

Isso não era visível com 4 defensores. Com 35, a guarnição inteira saía do
fortim atrás dos atacantes, deixava os trabalhadores sozinhos e fazia a
paliçada — e o bônus de terreno — não valerem nada.

**A guarda tem uma exceção, e ela decide a batalha:** alvo dentro do fortim
nunca está fora da guarda (`foraDaGuarda`). Guardar um trecho de muralha
enquanto trinta pessoas entram pela brecha ao lado é perder o fortim de pé.
Rompido o perímetro, a guarnição inteira converge.

### A paliçada corta a linha de tiro dos dois lados

Quem está dentro não alcança quem está fora, e vice-versa: é preciso o
portão aberto ou uma brecha. **A torre é a exceção, e é a razão de ela
existir** — dela se enxerga e se atira por cima da cerca, o que é o sentido
da elevação sobre quatro esteios que a fonte descreve.

A regra valia só para o soldado, e o resultado era uma paliçada que
atrapalhava apenas quem estava atrás dela: a guarnição não podia atirar de
dentro, enquanto os arqueiros a alvejavam de fora sem estorvo nenhum. O fortim caía em toda partida.

### Os atacantes marcham, mesmo escondidos

Nascem escondidos e longe, e enquanto escondidos não lutam nem podem ser
atacados — mas **andam** (`avancarEscondido`). Ficavam parados esperando que
alguém do lado do jogador revelasse a névoa exatamente ali; defendendo, com
a guarnição guardando o posto, ninguém ia, e o ataque simplesmente não
acontecia. O ataque de 29 de agosto de 1810 aconteceu: quem ataca vem ao
fortim, e o momento em que a coluna é avistada é a batalha começando.

O ponto de origem fica no arco que aponta para dentro do mapa. O fortim está
encostado na borda leste, e sortear 360° punha a coluna fora do mundo — o
`Clamp`, que só conhece as bordas, trazia todo mundo de volta para cima da
paliçada, com vinte e três atacantes nascendo dentro do fortim.

### A paliçada, em três regras

1. **Quem atira, atira por cima dela.** Uma cerca de estacas na altura do
   peito é parapeito, não venda. Quem *não* passa é quem precisa chegar
   junto — espada, mãos, cavalo (`CORPO_A_CORPO`), e esses dependem do
   portão ou de uma brecha.
2. **Quem está atrás dela leva menos** (`COBERTURA_PALICADA`). É cobertura,
   e é para isso que ela existe.
3. **Derrubar um trecho é trabalho de quem chega junto** (`DANO_NA_MURALHA`).
   Flecha cravada em esteio de araucária não derruba cerca.

A regra anterior — "ninguém atira atravessando a cerca" — punha o trecho no
chão sem ninguém poder reagir: os vinte e um mosquetões ficavam olhando. O
fortim era invadido em toda partida, e não por estratégia do ataque, por
desenho. A resistência de cada trecho também subiu de 320 para 1500: com
320, os onze de corpo a corpo punham um trecho abaixo em dois segundos.

**O valor de `COBERTURA_PALICADA` foi medido, não escolhido no olho.** Com o
jogador parado, sem dar uma ordem: 0,45 fazia o fortim resistir em toda
partida, 0,32 fazia cair em toda partida. Ficou 0,42, onde a partida é
disputada e o que o jogador faz é o que decide. O desfecho **documentado**
não depende disso e continua dito no texto de fecho.

### O que as decisões de 1 a 5 fazem na batalha

Era a pendência mais antiga do projeto: os medidores das decisões anteriores
eram gravados no estado e **não mexiam em nada**. A pessoa decidia e nada
acontecia. Agora `heranca()` lê o estado e devolve os modificadores; todos os
medidores das cenas são números de 0 a 100, e **50 é o meio**, de modo que
uma partida "média" cai no comportamento que já existia.

| Decisão | Medidor | O que muda na batalha |
|---|---|---|
| 1 — a colheita | `suprimento` | alimento já no paiol quando a batalha começa |
| 1 e 3 | `tensao` | tropa tensa guarda pior o posto: persegue mais longe |
| 2 — o primeiro encontro | `informacao` | alcance de visão da torre e da guarnição |
| 2 | `confianca` | quanto o assalto demora a vir |
| 3 — a ordem do padre | `autoridade` | resistência de milicianos e trabalhadores |
| 3 e 5 | `atrito` + `confiancaParcialidades` | tamanho da coluna de assalto |
| 4 — onde ficar | escolha | terreno tático (já era) |
| 4 | `corteSuprimento` | madeira em estoque no início |
| 5 — com quem se alinhar | `lado` | de que lado se joga (já era) |

O painel de configuração **lista esses efeitos em texto** antes de começar —
sem isso o jogador não teria como saber que decidiu alguma coisa.

**A regra que não muda:** nada disto altera o desfecho DOCUMENTADO. O fortim
resistiu ao ataque de 29 de agosto de 1810, e o texto de fecho continua
dizendo isso independentemente de como a partida correu.

**O que já foi decidido não se pergunta de novo.** O terreno vem da Decisão
5 e o lado da Decisão 6; o painel esconde esses dois grupos quando eles já
vieram da partida. Perguntar outra vez é desfazer a decisão que a pessoa
acabou de tomar — e ainda ocupava metade da tela.

### Fogo: só onde há dano

A paliçada **não** arde antes de ser atacada. Medido: 28 segundos de partida
com os quatro trechos em 1500/1500 e ninguém batendo neles. O que ardia
desde o início eram as **fogueiras do abarracamento**, que ficavam perto da
linha da cerca e liam como se ela estivesse pegando fogo — foram para o meio
do acampamento e diminuíram.

O limiar do fogo na muralha subiu de 15% para **45%** de dano: abaixo disso
ficam as rachaduras. Um arranhão não põe uma cerca em chamas.

### A aldeia Kaingang, e a população civil

O oeste do mapa era mato vazio, e os Kaingang existiam só como coluna de
assalto. Agora há aldeia: ocas, fogueira, um riacho, e as frentes de serviço
dela — frutífera, caça e **pesca**. O índio de mãos, que na planilha é o
combatente mais fraco, é também quem traz a comida: quatro deles vivem na
aldeia e procuram serviço sozinhos. Mandar um ao serviço é tirá-lo da linha
de frente, e é esse o ponto de ele ter as duas funções.

**Sobre a população civil — mulheres e crianças.** A regra da seção 1 veta
figura feminina **do episódio das mulheres no abarracamento**: aquilo fica
só em texto, e a regra não muda. O que existe aqui é outra coisa — uma
aldeia com gente vivendo nela. Mostrar os Kaingang só como coluna de assalto
é que seria a leitura pobre. **O abarracamento continua sem figura
feminina.**

Duas decisões de desenho que vêm junto, e que valem discussão:

- **Os civis não são alvo.** A ordem de ataque contra eles não existe, e a
  busca automática de alvo os ignora. Um jogo sobre esta fronteira não
  precisa oferecer isso.
- **Civis e gente da aldeia não contam para o desfecho** (`entraNaBatalha`).
  Sem isso a batalha nunca acabaria para quem defende — e pior, acabaria se
  o jogo mandasse o jogador ir matá-los.

**Pendência de fonte:** a forma da oca (`drawOca`) é uma construção
plausível — estrutura de varas arqueadas coberta de palha, sobre planta
ovalada —, **não** a réplica de um tipo documentado. Vale a mesma ressalva
do cocar.

### O abarracamento, e o fogo

"Fortim" nomeia a fortificação; "abarracamento", o acampamento de barracas
dentro dela. Até agora só a fortificação aparecia. Agora há quatro barracas
e duas fogueiras — e **as fogueiras consomem a lenha guardada**: manter a
tropa aquecida custa madeira, e disputa o mesmo monte de que saem a torre e
os consertos. Medido: a 0,0016 por milissegundo as duas comiam 3,2 de
madeira por segundo, e as 100 da segunda torre viravam fumaça em meio
minuto. Ficou em 0,0004.

**Fogo como medidor.** A torre e os trechos de muralha pegam fogo conforme
apanham (`drawFogo`, força proporcional ao dano): é assim que se lê de longe
onde o assalto está concentrado. A torre ganhou conserto próprio
(`repairTower`), que apaga o fogo e refaz os esteios.

### Seleção: Ctrl soma, Alt é em lote

- clique simples — só esta unidade
- **Ctrl+clique** — junta (ou tira) esta unidade da seleção, para montar um
  grupo a dedo; Ctrl+arrasto soma a caixa inteira
- **Alt+clique**, duplo clique ou a tecla **T** — todos do mesmo tipo, no
  mapa inteiro

### O fim da batalha é um modal

O desfecho ficava na gaveta — que no fim da batalha está minimizada. O jogo
acabava e o mapa só parava de se mexer, sem dizer o que tinha acontecido.

### Nunca use window.confirm

Dentro de um artifact publicado a página roda num iframe com diálogos
bloqueados: `window.confirm` **não abre e devolve falso**. Dois recursos
ficaram sem função por isso, sem nem uma mensagem de erro para dar pista —
o "Recomeçar a partida" do índice e a troca de idioma durante a batalha.

O padrão do projeto é **confirmação em dois cliques**: o primeiro arma e diz
o que vai acontecer (no próprio rótulo do botão, ou por
`i18n.aoAvisarTroca`), o segundo faz. Desarma sozinho em oito segundos.

### Cenas narrativas: painel docado, não gaveta

O texto, as escolhas e o resultado são o **conteúdo** da cena, não um
aparte. Atrás de uma lingueta, obrigavam a abrir e fechar a gaveta para
jogar. `drawer.montar({ modo: 'docado' })` põe o painel ao lado do palco,
sempre visível; abaixo de 1060px empilha.

Duas regras que o guarda-corpo de layout cobra: **o painel nunca fica mais
largo que o palco** (numa folha de 800px, um painel fixo de 440 deixava o
palco em 356 — o texto ocupando mais tela que a cena), e **as escolhas
cabem sem rolagem**. A tipografia do painel é menor que a da folha de
leitura, e menor ainda em janela baixa: a 720px de altura, as cenas 03 e 04
têm um seletor de leitura a mais e a terceira escolha caía abaixo da dobra.

A batalha continua com a gaveta: lá o conteúdo é mesmo um aparte, e o mapa
é que precisa da tela inteira.

**Depois do desfecho** aparece um "Próximo", ao lado de "tentar outra
decisão", apontando para a cena seguinte da ordem canônica. No build de
página única as cenas são rotas de hash; nos arquivos separados, irmãos em
`cenas/`.

### O portão é do fortim

Jogando de kaingang o jogador **não** controla o portão: quem guarda a
paliçada é que decide quando abre, e é isso que obriga o assalto a arrombar
em vez de entrar andando. Nessa situação a guarnição é comandada pelo jogo —
abre para a turma trabalhar, fecha quando vê gente a menos de 520 do centro.

**E ninguém atravessa a paliçada fechada, nem quem trabalha.** Houve um
"postigo" aqui, que deixava o trabalhador passar com o portão fechado para
resolver a economia travada em zero. A resposta certa não era essa: é o
jogador quem decide se deixa o portão aberto para a turma colher do lado de
fora, e esse é o custo de abrir. Quem procura serviço sozinho só considera o
que alcança (`alcancavel`), quem está com a carga e não consegue voltar
espera junto ao portão, e a turma sem serviço alcançável se junta ali — é a
forma de o fortim dizer, sem texto, que precisa do portão aberto.

### O paiol

A carga era entregue num ponto abstrato no meio da paliçada. Agora há
prédio: o **paiol** (`drawPaiol`), construção de madeira lavrada sobre
esteios curtos, com telhado de duas águas e uma pilha de toras que cresce
com o estoque. Fica na metade de trás do fortim, longe da face do portão.

Duas medidas que **precisam** andar juntas: o prédio ocupa `RAIO_PAIOL` de
chão no índice de obstáculos, e a entrega acontece a `RAIO_ENTREGA` do
centro — **na porta, não no meio do prédio**. O segundo tem de ser maior que
o primeiro, senão a colisão empurra o trabalhador para longe demais para
entregar, e nada nunca é entregue. Foi exatamente o que aconteceu na
primeira versão, com madeira e alimento travados em zero.

**O postigo.** O trabalhador atravessa o portão esteja ele aberto ou
fechado; quem combate, não. Sem isso a economia do fortim não existia: quem
saía para cortar madeira não conseguia **voltar** para entregar, e todo o
alimento que aparecia vinha das duas roças de dentro da paliçada. Medido:
setenta segundos de partida com a madeira em zero. É essa a diferença entre
fechar o portão e não fechar — ele barra o assalto, não o serviço.

O portão **começa fechado**. Chegou a começar aberto, com o argumento de ser
dia de trabalho, mas portão aberto é caminho livre para o assalto entrar sem
derrubar nada, e quem não soubesse disso perderia o fortim sem entender por
quê.

### Tempo até o primeiro contato

Medido, não chutado: com o jogador sem dar uma ordem, o fortim junta as 100
madeiras da segunda torre por volta dos **19 s**. A isca aparece perto dos
**26 s** e as duas ondas depois, até perto de um minuto — o primeiro inimigo
à vista fica em torno dos **40 s**. Antes era 24 s, e dava para construir
apenas quem já soubesse e fosse direto.

**Remedido depois de a vigia enxergar mais longe** (240/165/120 → 300/205/150,
ver *"O assalto que a névoa travava"*): primeiro atacante à vista entre
**35,1 e 43,0 s**, média **39,0**, e o primeiro golpe entre 35,1 e 41,1 s. O
ritmo continua sendo o `avanco` das ondas, não o alcance da vista — que é como
tem de ser, senão mexer na vigia mexeria no respiro da abertura.

### O desfecho conta quem está VIVO, não quem está à vista

A condição de fim usava o mesmo número do HUD, que conta só o que já saiu da
névoa. O resultado: a batalha acabava no primeiro contato — a isca aparecia,
era abatida, e como o resto da coluna ainda estava escondido no mato o jogo
declarava vitória com trinta e tantos atacantes inteiros a caminho.

O HUD continua mostrando **os avistados** (é a informação certa para quem
joga); quem decide o fim é a contagem de **vivos**.

### Estratégia do assalto

O ataque não chega como uma massa só pela frente do portão. Ele se divide em
**isca** (um grupo pequeno que rodeia o fortim a distância, para puxar
atenção e fogo) e **assalto em três ondas**, por **faces diferentes**: o
trecho mais longe das torres, o flanco norte e o flanco sul. Antes eram duas
ondas convergindo no mesmo ponto — bastava cobrir um trecho e o assalto
inteiro passava por ali.

Dentro de cada onda os atacantes chegam **espalhados** (ângulo de ouro em
torno do ponto da onda, para distribuir sem alinhar), o que obriga a defesa
a cobrir uma frente larga em vez de um ponto.

A isca sai perto dos 30 s e as ondas caem por volta dos 48 s, 72 s e 96 s —
o espaçamento é o que faz a defesa ter de se recompor entre uma e outra.
Medido com o jogador parado: no fácil a batalha dura ~128 s e o fortim
resiste; no médio vai a ~192 s e cai na terceira onda. O assalto vai ao
trecho de muralha **mais longe das torres** (`escolherTrechoAlvo`): a torre
alcança 240 e atira por cima da cerca, então bater no trecho que ela cobre é
trabalhar debaixo de fogo de graça.

A defesa tem resposta para as duas coisas: levantar a segunda torre cobrindo
o trecho descoberto **muda para onde o assalto vai**, e consertar a muralha
desfaz o trabalho de quem está batendo nela.

### As unidades do jogador nunca avançam sozinhas

`guarda` vale para o lado do JOGADOR nos dois papéis. Jogando de kaingang, a
coluna ficava saindo em direção ao fortim sem ordem nenhuma — o jogador não
mandou. A exceção de `foraDaGuarda` (alvo dentro do fortim) vale só para
quem **também está dentro**: é a guarnição convergindo sobre a brecha, não
uma coluna de ataque acampada no mato decidindo atacar.

### Modo jogo: a batalha ocupa a janela

Começada a batalha, a cena 06 marca `body[data-modo="jogo"]` e a folha vira
tela de jogo. As cinco cenas narrativas não mudam — continuam folha de papel
no meio da página.

O palco continua **16:9** porque o canvas tem resolução fixa (1600×900) e é
ela que define o alcance da câmera, a rolagem de borda e o retângulo do
minimapa. Ele ocupa o maior 16:9 que cabe na janela; numa tela widescreen, a
janela inteira.

Consequência que custou um bug: com o canvas chegando à borda de cima, quem
ia clicar em "Índice das cenas" passava pela faixa de rolagem e o mapa saía
andando para longe do fortim. `updateCamera` ignora a faixa do HUD
(`FAIXA_HUD`) e o ponteiro fora do canvas.

**Minimapa e barra de comandos ficam presos à JANELA, não ao rodapé do
palco.** Os dois viviam no rodapé do palco, e bastava o palco passar um fio
da altura da janela — e passava, porque a altura da faixa de navegação só
fica certa depois que a fonte de título carrega — para os dois caírem abaixo
da dobra e sumirem. Não eram dois problemas ("o minimapa sumiu", "o botão de
construir não apareceu"): era o rodapé do palco fora da tela. A medida da
faixa também passou a ser observada (`ResizeObserver` e `document.fonts.ready`),
e o palco tem `max-height` como segunda linha de defesa.

**Palisada:** `ALTURA_PALICADA` 46 e `PASSO_ESTACA` 5. Estava em 34 com
estaca a cada 12 pixels, e dava para ver o campo por entre as frestas — um
cercado de quintal. Com a estaca em ~4px de largura, o passo 5 deixa uma
fresta de cerca de um pixel: cerrada, sem virar bloco maciço. Medido: a
densidade **não** é gargalo de desempenho — esconder a camada de fundo
inteira rende cerca de 2 fps.

**Placares e comandos.** Madeira e alimento são ícone + número na barra de
cima. Consertar, construir torre e plantar roça vivem numa barra ao pé da
tela que **só aparece com trabalhador selecionado** — são coisas que um
trabalhador faz, e os três botões na frente do mapa o tempo todo
atrapalhavam a batalha. O mapa fica livre.

**Pausa:** botão no alto e barra de espaço. A simulação anda zero; câmera,
seleção e ordens continuam — é para isso que se pausa.

### Planilha de personagens (origem dos números de combate)

Os atributos das unidades da batalha vêm de uma planilha do autor, e a
conversão está escrita em `KIND_STATS` para poder ser conferida linha por
linha:

| | Soldado / Miliciano | Dragão | Índio | Guerreiro |
|---|---|---|---|---|
| Locomoção | à pé | cavalo | à pé | à pé |
| Arma | mosquetão | espada | mãos | arco e flecha |
| Letalidade | 10 | 8 | 4 | 7 |
| Tempo entre ataques | lento (4) | rápido (2) | rápido (1) | rápido (2) |
| Resistência | 6 | 10 | 4 | 6 |
| Velocidade | 5 | 10 | 7 | 7 |
| Distribuição | 60% | 40% | 35% | 65% |

Conversão: `atk` = letalidade; `cooldown` = 300 ms × o número entre
parênteses; `hp` = resistência × 10; `speed` = velocidade × 0,011. O
**alcance não está na planilha** e vem da arma: mosquetão 78, arco 92,
espada 24, mãos 18.

Consequência que vale registrar: o soldado tem a arma mais letal e é quem
menos machuca por segundo — quatro tempos de recarga. E o dragão, de espada,
**não serve para nada parado atrás da paliçada**: a cavalaria existe para
sair pelo portão.

**O miliciano tem o mesmo perfil do soldado** — mosquetão, à pé, tudo igual.
O que muda é quem ele é: morador da povoação, não tropa paga. Por isso ele
não aparece como coluna própria na planilha, e mesmo assim continua no jogo:
dos 21 portugueses à pé, 15 são soldados e 6 milicianos.

### Trabalho: qualquer árvore serve

As 305 árvores do mapa não são decoração. Com um trabalhador selecionado,
clicar numa araucária ou num pinheiro abre uma frente de madeira, e clicar
numa frutífera abre uma de colheita (`COLHEITA`, `promoverCenario`). A
árvore sai do cenário estático e entra em `resources`, onde já existe o
ciclo de consumir e encolher — por isso o cenário tem camada própria
(`cenarioGraphics`), que pode ser repintada sem repintar o mapa inteiro.

Sem ordem nenhuma os trabalhadores continuam procurando serviço sozinhos. A
delegação manual é o que **falta** quando o jogador quer decidir, não o
contrário.

### Roça de milho

`ROCA` define o tempo de plantar, o de crescer e o que a roça rende. O botão
arma a ordem, e o clique seguinte no mapa diz onde — botão direito ou ESC
desarma. A roça nasce com `maduro: 0` e só se colhe acima de 0,6; o
crescimento corre no tempo de simulação, então a dificuldade também muda a
espera.

O pé de milho é o mesmo da cena 01 (`drawMilho` em `art.js`, que a cena 01
passou a chamar em vez de ter a própria cópia). O pé é **baixo em relação à
largura do talhão**: um milharal visto de longe é uma mancha rente ao chão,
e com o pé alto a roça virava um arbusto do tamanho da torre.

### Telhado de duas águas: a cumeeira em cima, e a empena fechando o oitão

`telhadoDuasAguas` é uma função só, usada pela capela e pelo paiol — as duas
tinham a própria cópia, e as duas estavam erradas do mesmo jeito: dobravam
as águas na quina da **frente** do prédio. O vinco descia pelo meio da
fachada, e o telhado lia como duas abas caídas para os lados.

A cumeeira de um telhado de duas águas corre entre os **meios de dois lados
opostos** da planta, levantada — e é a linha mais alta do desenho.

Duas regras de geometria que só aparecem desenhando, e que custaram duas
tentativas cada:

1. **A cumeeira tem de subir mais que a meia-profundidade do losango**
   (`alturaCume > d`). Com ela igual ou menor, a ponta da frente cai
   exatamente sobre a linha do beiral e a água de trás vira uma lasca.
2. **A empena não é telhado, é parede.** Os dois oitões triangulares, entre
   o alto da parede e a cumeeira, têm de ser desenhados — na cor da parede,
   antes das águas. Sem eles o telhado alto deixa um buraco, com o fundo
   aparecendo entre o beiral e a cumeeira. Foi exatamente o que apareceu
   quando a cumeeira foi para o lugar certo pela primeira vez.

O beiral da água **de trás** é curto (30% do da frente): num telhado alto
ela fica de perfil, e com o beiral inteiro o pouco que aparece dela vira uma
farpa espetada para fora da empena.

### O rodapé da unidade: ficha e ordens em ícone

Eram duas barras de botões de texto — uma do trabalhador, outra do capelão —
e elas não diziam nada sobre quem estava selecionado: clicar num soldado não
informava nem quanta vida ele tinha. Agora é **uma faixa só**, que aparece
para qualquer unidade selecionada:

- **Ficha**, à esquerda: categoria, barra de vida com a mesma leitura de cor
  do HUD, e a classificação inteira — arma, letalidade, alcance, cadência,
  passo e postura. Com várias selecionadas, a vida é a soma do grupo e o
  nome ganha `×N`; tipos diferentes viram "seleção mista".
- **Ordens**, à direita, em **ícone**: o desenho em cima, o rótulo curto
  embaixo, e o custo no pé do botão com o desenho da madeira ao lado do
  número. É a leitura de "quanto custa" de um jogo de estratégia, sem obrigar
  a ler uma frase.

O ícone **não se traduz**: a chave de i18n aponta para o `.acao-nome`, nunca
para o botão — escrever no botão apagaria o desenho.

`trabalhadoresSelecionados` passou a listar só trabalhador e aldeão.
`NAO_COMBATE` inclui o capelão e a população civil, e com a lista inteira o
padre selecionado fazia aparecer os botões de obra — ele não levanta torre
nem conserta muralha.

### Ninguém fica escondido atrás de ninguém

As pessoas não colidiam entre si: vinte unidades mandadas ao mesmo ponto
paravam **todas no mesmo pixel**, e o jogador via uma. Não era só feio —
escondia o tamanho do que estava ali, que é a informação mais importante de
um tabuleiro de batalha.

`separarUnidades` roda depois do passo de todos e empurra de leve quem está
a menos de `RAIO_PESSOAL * 2`. Três detalhes que fazem a diferença:

- **Empurrão suave, não colisão dura** (força proporcional à sobreposição,
  limitada a 5 por quadro): um grupo apertado abre em dois ou três quadros
  em vez de travar, e ninguém fica preso tentando passar entre dois.
- **Quem está exatamente em cima** é desempatado por um ângulo derivado do
  próprio id — senão os dois se empurram para o mesmo lado e continuam
  grudados.
- O empurrão **respeita pedra e cerca** como qualquer outro passo:
  `resolverColisao` e `respeitarPalicada` valem para ele também.

A grade é refeita a cada quadro, porque as pessoas andam — a grade de
obstáculos do cenário é do que está parado e não serve.

A chegada ao destino subiu de 3 para 8: com o espaço pessoal empurrando, um
ponto de 3 pixels podia nunca ser alcançado, e a unidade ficava tentando
para sempre.

Medido: 20 empilhadas de propósito no mesmo ponto se separam em 2,5 s (menor
distância 16,9); com 67 pessoas no mapa, **0 pares a menos de 10** entre
2.211 pares, a 46 fps.

### Semente é insumo, não dinheiro

A roça era infinita: bastava ter trabalhador. Agora cada talhão gasta
`CUSTO_SEMENTE` de um estoque que **vem da Decisão 1** — parte do milho
salvo na roça da Esperança foi guardada para semente em vez de comida. Quem
salvou pouco entra com pouca: dá para dois ou três talhões, não para plantar
o campo.

A semente sai do saco **na hora da ordem**, não quando a espiga nasce: o
punhado já foi separado para aquele talhão. Sem semente, o botão desliga.

### A ração, e a fome

O alimento era um placar: subia quando alguém entregava e nunca descia. Agora
ele **é comido**. Cada pessoa viva do lado tira `RACAO` da despensa por
milissegundo de simulação, e quando a despensa chega a zero o lado entra em
**fome**: todo mundo perde vida enquanto ela estiver seca.

Medido no navegador, jogando do lado do fortim:

| | medido |
| --- | --- |
| bocas do fortim no início | 51 |
| ração prevista (51 × 0,000024 × 1000) | 1,224 /s |
| ração medida | **1,224 /s** |
| os ~186 do paiol duram | 152 s parados |
| aviso no HUD depois de secar | 0,3 s |
| um trabalhador de 40 de vida cai em | 40,2 s |
| despensa cheia de novo: vida perdida nos 5 s seguintes | 0 |

Quatro decisões que não são óbvias:

- **A fome não poupa ninguém.** Nem o capelão, nem o kujà, nem a população
  civil da aldeia. Poupar uns e não outros seria inventar uma regra que a
  situação não tem. O que ela não atinge é **prédio**: casa não come, e uma
  casa na conta de bocas faria a despensa pagar ração para uma parede.
- **O dano é lento de propósito.** A 1 de vida por segundo há tempo de ver o
  aviso e mandar alguém colher; a despensa que volta a encher interrompe o
  dano **no mesmo quadro** — medido acima. Fome não é sentença.
- **Quando cai, cai junto.** O dano é um valor absoluto igual para todos,
  então quem tem a mesma vida morre no mesmo instante: os quinze
  trabalhadores do fortim caíram juntos, aos 40,2 s. É o que um valor
  absoluto faz, e é também o que põe os mais fracos na frente — que é a
  ordem certa.
- **As duas despensas são independentes.** Com o fortim em fome, a aldeia
  seguiu com 348 de alimento e sem aviso nenhum. O alimento do fortim é do
  fortim.

O aviso é o chip do milho no HUD: borda em brasa, fundo escuro e uma
pulsação de 1,1 s, com `prefers-reduced-motion` trocando a pulsação por um
brilho fixo.

### Duas despensas, e o HUD mostra a de quem joga

O alimento já era contado por lado; a **madeira não era**. Jogando de
kaingang, o número de lenha no HUD era o do **paiol do fortim** — o estoque
do inimigo, no lugar do próprio —, e a madeira que o kaingang cortava ia
para o monte do colonial. Agora `this.woodKaingang` existe, a fogueira da
aldeia queima dele, e o arco do arqueiro se paga com ele.

O HUD lê `alimentoDe(lado)` e `madeiraDe(lado)`. A **semente** é do fortim e
só dele — quem ataca não planta roça —, então o chip sai da barra quando se
joga de kaingang, como o de trabalhadores já saía.

A aldeia ganhou **três frentes de corte de madeira** a oeste e ao sul. Não
existia nenhuma: as frentes da aldeia eram fruta, caça e pesca, e enquanto a
lenha kaingang ia para o fortim isso não aparecia. Com monte próprio, uma
aldeia sem corte secava em três minutos e nunca mais formava um arqueiro.

### A madeira: ninguém cortava lenha

A madeira acabava nos dois lados, e a causa não era o custo das obras. Foi
medido, e são três coisas somadas:

| | medido antes |
| --- | --- |
| queima das duas fogueiras do fortim | 0,80 /s |
| queima da fogueira da aldeia | 0,40 /s |
| estoque inicial do fortim | 55 |
| o fortim zerava em | **69 s** |
| a aldeia zerava em | **100 s** |
| trabalhadores do fortim que escolheram cortar lenha | **0 de 15** |
| coletores da aldeia que escolheram cortar lenha | **0 de 4** |

O terceiro item é o que importa: **ninguém cortava lenha nunca**. As frentes
eram escolhidas só por distância, e as mais próximas nunca são as de
madeira — os quinze trabalhadores iam todos para as duas roças de dentro da
paliçada, e os coletores da aldeia (quatro, na época desta medição) para a
fruta e a caça ao lado dela. A
madeira era uma conta que só descia, e o custo de uma segunda torre (100)
era maior que o estoque inicial (55): o fortim começava sem poder levantar
nada.

Três correções, nesta ordem de importância:

- **Quem procura serviço vai atrás do que FALTA.** A frente que rende o que
  está abaixo da `RESERVA` (100 de madeira, 120 de alimento) leva um
  desconto de `URGENCIA` (700) no custo, grande o bastante para vencer a
  distância dentro do alcance de trabalho. Acima da reserva a escolha volta
  a ser só por distância, como era. Medido: com a madeira em 40 e o portão
  aberto, **13 dos 15** trabalhadores vão para a lenha e os 4 coletores
  também; com tudo cheio, a escolha volta a se espalhar por fruta, madeira,
  pesca e roça conforme a distância.
- **As fogueiras queimam um terço do que queimavam** (`FOGUEIRA_CONSUMO` de
  0,0004 para 0,00012): 0,24 /s no fortim e 0,12 na aldeia. Numa batalha de
  cinco minutos, 72 e 36 — pesa no orçamento, que era a intenção, sem ser o
  orçamento inteiro.
- **O estoque inicial cobre uma obra.** `madeiraInicial` era
  `(100 − corte) × 1,1`, 55 no caso médio; passou a `30 + (100 − corte) × 1,8`,
  120 no caso médio. A Decisão 4 continua mandando na faixa — de 30 a 210 —,
  só que agora a faixa começa acima do custo de uma obra. A aldeia foi de 70
  para 120 pelo mesmo motivo.

Depois: o fortim queima 0,24 /s contra 120 de estoque, e só zeraria em **500
s** se ninguém cortasse — e agora corta.

**O que continua sendo o gargalo do fortim é o portão, e isso não é defeito.**
Toda a lenha colonial está fora da paliçada. Com o portão fechado, as únicas
frentes alcançáveis são as duas roças de dentro, e por mais que falte
madeira a turma não tem como ir buscá-la: medido, com o portão fechado e a
madeira em 40, os quinze continuam na roça. É a mesma regra de sempre — a
paliçada é a restrição, e abrir o portão é a decisão.

### A batalha de meia hora, e o que a fazia durar três minutos

O pedido foi: a batalha tem de **poder durar até trinta minutos, com
estratégia decidindo o desfecho**. O que havia era outra coisa. Medido no
navegador — pelo harness que dirige `scene.update()` em laço com o desenho
desligado, a 31× o tempo real —, jogando de colonial **sem dar ordem
nenhuma**:

| corrida | duração | desfecho | paiol secou | 1º morto de fome |
| --- | --- | --- | --- | --- |
| 1 | 235,7 s | derrota | 214,4 s | 221,6 s |
| 2 | 275,8 s | derrota | 205,3 s | 206,5 s |
| 3 | 144,5 s | derrota | — | — |

**Média de 3,6 minutos, derrota nas três, 0 meus vivos contra 10 a 14
deles.** Não dava tempo de estratégia nenhuma; dava tempo de assistir.

Quatro números mudaram:

| | era | é | por quê |
| --- | --- | --- | --- |
| `RACAO` | 0,000024 | **0,000008** | 0,408 /s com 51 bocas; meia hora custa 734 de alimento contra os ~4900 das frentes |
| `FOME_DANO` | 0,0010 | **0,00025** | trabalhador de 40 cai em 160 s, não 40 |
| `FOGUEIRA_CONSUMO` | 0,00012 | **0,00004** | 144 de madeira em meia hora, não 432 |
| madeira inicial | 120 | **210** | ver abaixo — foi esta que mudou o jogo |

#### A fome deixou de ser sentença, mas não deixou de matar

A 1 de vida por segundo, o jogador via o chip acender e já tinha perdido
gente antes de a primeira viagem de coleta voltar. A 0,25 há **160 s** entre
o aviso e o primeiro caixão para um trabalhador, 240 para um soldado e 400
para um dragão — e é nessa janela que a decisão cabe. Quem ignorar continua
perdendo gente.

#### A medição que mudou o desenho: o quartel que nunca saía

Baixar o consumo, sozinho, **encurtou** a partida: 180 s de média contra
218,7, ainda derrota nas três, agora com 0 mortos de fome e 150 de alimento
sobrando no paiol. Isso provou que **a fome nunca foi o que acabava com a
batalha — o combate era**.

Então a partida foi medida *jogada*, com uma estratégia mínima roteirizada:
manda todo mundo ao serviço, abre o portão quando não há inimigo perto,
levanta a segunda torre, conserta muralha e torre, e forma tropa. Duas
corridas, as duas com **`quartel: false`**, as duas em derrota.

O motivo estava na conta: com **120** de madeira inicial, a segunda torre
(100) consumia tudo e o quartel (120) nunca saía. **Sem quartel não há
reposição de tropa, e sem reposição a partida só pode terminar de um jeito.**

Com **210** — `60 + (100 − corte) × 3,0`, e a Decisão 4 continua mandando na
faixa, agora de 60 a 360 — dá para a torre **e** o quartel, e a ordem das
obras vira decisão em vez de conta de padeiro. Medido com a mesma estratégia:

| | duração | desfecho | quartel |
| --- | --- | --- | --- |
| 1 | 15,6 min | derrota | ✅ |
| 2 | **17,5 min** | **vitória** | ✅ |
| 3 | 11,9 min | **vitória** | ✅ |
| 4 | 2,4 min | derrota | ✅ |

**De 3,6 para 11,8 minutos de média, e de nenhuma vitória para metade
delas.** Jogando ocioso continua sendo derrota, que é o que tem de ser: quem
perde agora perde no combate, não de barriga.

#### Com reserva: os trinta minutos chegam, e aparece outro defeito

O roteiro acima **gasta até zerar** e mata de 17 a 27 da própria gente de
fome. Refeito com uma reserva simples — só encomenda se sobrar 180 de
alimento e 60 de madeira depois de pagar:

| | duração | desfecho | mortos de fome |
| --- | --- | --- | --- |
| 1 | 29,4 min | derrota | **0** |
| 2 | **30,5 min** | derrota | **0** |
| 3 | 24,2 min | derrota | **0** |
| 4 | 23,3 min | derrota | **0** |

**Média de 26,8 minutos, máximo de 30,5, e nenhuma morte de fome.** O teto
pedido foi alcançado, e a fome saiu inteiramente da conta de quem guarda
reserva.

**Mas os trinta minutos não são de batalha.** Os marcos da primeira corrida:

| t | meus | deles | alimento | madeira |
| --- | --- | --- | --- | --- |
| 0 s | 37 | 35 | 200 | 110 |
| 120 s | 23 | 16 | 550 | 50 |
| 240 s | 10 | 10 | 179 | 5 |
| 360 s | **2** | **19** | 170 | 0 |
| 480 s | 2 | 19 | 162 | 0 |
| 720 s | 2 | 19 | 146 | 0 |
| 840 s | 2 | 19 | 139 | 0 |

**A partir dos 6 minutos o placar congela em 2 × 19 e fica assim por 24
minutos.** Os dois que sobram são as torres — elas contam como combatentes
porque atiram —, e dezenove atacantes não conseguem derrubá-las nem
desistir. É batalha de seis minutos com vinte e quatro de impasse, e isso é
pior do que a partida curta que havia antes: antes acabava, agora arrasta.

**O próximo defeito a atacar, portanto, não é constante nenhuma: é o que
acontece quando um lado fica só com estruturas.** Ou a torre para de contar
como combatente para efeito de desfecho — e aí o fortim cai quando a última
pessoa cai —, ou o assalto precisa saber derrubar torre. Enquanto isso não
existir, o número "30 minutos" está medido mas não é honesto chamá-lo de
partida de meia hora.

E uma tensão de desenho que a medição expôs, e que é boa: **guardar reserva
troca vitória por sobrevida.** O roteiro guloso venceu 2 de 4 em 11,8
minutos; o com reserva venceu 0 de 4 em 26,8. Quem gasta tudo em tropa ganha
ou morre rápido; quem guarda dura e não ganha. Isso é escolha de jogador, e
é exatamente o tipo de coisa que se queria que existisse.

**O método também é o registro.** Toda linha destas tabelas saiu do harness
headless, não de estimativa — e é a primeira vez neste projeto que uma
mudança de equilíbrio foi decidida por desfecho medido em vez de por taxa
medida. A diferença apareceu logo: a primeira hipótese (baixar o consumo)
estava certa no diagnóstico do jogador e **errada na causa**, e só a medição
de desfecho mostrou que o gargalo era a madeira das obras.

### A torre parou de decidir, e a araucária virou escolha

Cinco mudanças num pedido só, e todas puxam a mesma corda: **dar ao jogador
mais de uma maneira de comer, e fazer a decisão custar alguma coisa.**

#### 1. A torre atira, mas não decide mais

O defeito registrado na seção anterior — placar congelado em 2 × 19 por vinte
e quatro minutos, sendo os dois as torres — está corrigido, e a correção é de
uma linha:

```js
decideDesfecho(u){
  return this.entraNaBatalha(u) && u.kind !== 'torre';
}
```

`entraNaBatalha` **continua contando a torre**: ela atira, e o HUD tem de
mostrá-la. Quem mudou foi a leitura do fim da batalha, que agora usa
`decideDesfecho`. **O fortim cai quando cai a última pessoa.** A torre fica
de pé, continua atirando até ser derrubada e continua no chip — só não segura
mais a partida sozinha.

Medido com o mesmo roteiro de reserva de antes, **doze corridas**:

| duração | 2,4 | 2,4 | 2,5 | 2,6 | 2,7 | **6,2** | 21,2 | 21,4 | 22,3 | 23,5 | 24,8 | **35,2** |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| desfecho | D | D | D | D | D | **V** | D | D | D | D | D | **V** |

**Mínimo 2,4 min, máximo 35,2, mediana 13,7, duas vitórias em doze.** O
impasse das torres acabou — e o que ele escondia apareceu: a partida que
parecia de meia hora era, de verdade, de dois a seis minutos de combate com o
resto de espera. A duração agora é **bimodal**: ou o fortim arria em dois ou
três minutos, ou segura e passa dos vinte.

#### E o que o conserto revelou: há um segundo impasse, e é outro bicho

A cauda longa não é mais torre — e nem sempre é combate. Medido numa corrida
de 24,8 min, amostrando de três em três minutos a partir do momento em que o
fortim cai a quatro vivos:

| t | meus | vida minha | deles | a 260 do meu |
| --- | --- | --- | --- | --- |
| 169 s | 4 | 400 | 11 | 9 |
| 349 s | 4 | **400** | 25 | 24 |
| 709 s | 4 | **400** | 25 | 25 |
| 1069 s | 4 | **400** | 28 | 27 |
| 1429 s | 4 | **400** | 37 | 36 |

**Vinte e um minutos, quatro dragões, e nem um ponto de vida perdido dos dois
lados** — enquanto o lado de lá *cresce* de 11 para 37, porque continua
formando gente.

A causa saiu de uma sonda direta, parando uma partida aos 600 s de impasse:
os dragões estão **dentro da paliçada, com o portão fechado**, e dos
atacantes **só um está à vista, a 535 de distância**. Todo o resto segue
`hidden` — são os atacantes da névoa de guerra, que só entram em ação quando
a célula onde estão é revelada. Com a guarnição morta ou trancada, **ninguém
revela mais nada**, e o assalto que nunca apareceu nunca aparecerá. Do outro
lado vale a regra que este guia já registra: *"as unidades do jogador nunca
avançam sozinhas"*. Ninguém anda, ninguém atira, e a partida espera.

**Mas não é sempre assim, e é isso que torna o defeito difícil.** Outra
corrida longa, de 21,4 min, troca dano o tempo todo — 400 de vida minha aos
221 s, 300 aos 401, 252 aos 941, 203 aos 1121, com o lado de lá indo de 7
para 14 —, e uma terceira, de **35,2 min, termina em vitória**. Quer dizer:
há partida longa que é batalha e há partida longa que é sala de espera, e
hoje elas não se distinguem de fora.

**Então o impasse das torres era um sintoma, não a doença.** Tirar a torre da
conta do desfecho estava certo — ela atirava e não podia decidir sozinha uma
batalha —, e era o que estava pedido; mas o que segura algumas partidas de pé
é a névoa de guerra travando o assalto, e isso é conserto de outra natureza:
ou o atacante escondido tem prazo para aparecer, ou a névoa deixa de valer
para quem já está em assalto. **Fica anotado como a próxima coisa a atacar, e
não foi tocado aqui** — está consertado na seção seguinte.

#### 2. A araucária tem dois destinos, e são excludentes no tempo

```js
const COLHEITA = {
  araucaria: { frente: 'madeira', quanto: 260,
               pinhao: { frente: 'pinhao', quanto: 150 } },
  pinheiro:  { frente: 'madeira', quanto: 200 },
  frutifera: { frente: 'fruta',   quanto: 150 }
};
```

Mandar gente numa araucária já valia madeira. Agora vale **pinhão** — 150 de
alimento, `porViagem: 20`, `tempo: 1200` — ou **madeira** — 260 —, e a
diferença entre os dois não é só o número:

- **colher pinhão não derruba a árvore.** Ela continua no cenário, continua
  obstáculo, e a safra do ano que vem continua existindo;
- **derrubar é sem volta.** A árvore sai de `this.cenario`, e com ela o
  pinhão de sempre.

Daí a regra de ouro que o jogo não escreve em lugar nenhum e a medição
confirma: **colher primeiro e cortar depois rende as duas coisas; cortar
primeiro perde o pinhão para sempre.** Medido — a mesma araucária, pinhão
antes e machado depois: `pinhao/150` e em seguida `madeira/260`, e só então a
árvore sumiu do cenário (773 → 772). Colhendo só o pinhão o cenário não se
mexeu (773 → 773).

Em `promoverCenario(o, modo)` isso são três linhas:

```js
const regra = (modo === 'pinhao' && base.pinhao) ? base.pinhao : base;
const derruba = regra.frente !== 'pinhao';
if (derruba){ this.cenario.splice(i, 1); this.indexarCenario(); this.pintarCenario(); }
```

**Pinhão só de araucária.** O `pinheiro` deste cenário é outra árvore e dá só
madeira: a pinha é semente de *Araucaria angustifolia*, e misturar as duas
seria errar uma coisa que qualquer pessoa da região sabe.

#### 3. A escolha é do jogador, e mora no console — não no clique

O pedido foi explícito: **o jogador marca a opção no console do personagem
antes de mandá-lo para a árvore.** Não é um menu que aparece no clique nem um
sorteio do jogo.

São **dois botões, não um alternador**: `#modo-pinhao-btn` e
`#modo-madeira-btn`. Um alternador só diria o que *vai* mudar; dois botões
dizem, pela classe `.armado`, o que está armado agora. Aparecem sempre que há
coletor seu selecionado, dos dois lados — o pinhão é do português como é do
kaingang.

O modo é **por unidade** (`u.modoArvore`), não da cena: dá para deixar dois
coletores no pinhão e um terceiro no machado e mandar cada um na sua árvore.
`modoDe(u)` devolve `u.modoArvore || 'pinhao'` — **o padrão é alimento**, que
é o recurso que mata quando falta. Quem nunca abrir o console recebe comida.

Uma consequência de desenho que vale registrar: **uma árvore tem um destino
só.** Quando o clique manda vários coletores de uma vez, quem decide é o modo
do primeiro deles — a frente promovida é uma, e não pode ser lenha e pinhão
ao mesmo tempo. Para separar os destinos, separam-se as ordens.

A ficha da unidade ganhou a linha correspondente — *"Na araucária: colhe
pinhão"* ou *"derruba"* —, para que o estado esteja escrito e não só pintado
num botão.

#### 4. O lobo-guará virou caça

Os três lobos que passeavam pelo campo eram paisagem: não eram unidade, não
eram alvo, não rendiam nada. Com quem coleta selecionado, o clique no bicho
agora vale **300 de alimento** — mais que a caça semeada (340 é o valor das
frentes de caça, e o lobo fica logo abaixo) e muito mais que uma frutífera.

```js
cacarLobo(lobo, coletores){ /* tira da lista, vira frente de caça no lugar */ }
```

Ele sai de `this.lobos` e vira uma frente `caca` no ponto onde estava. Como
os lobos andam pelo campo aberto, longe das duas bases, a caçada é uma
decisão de mandar gente para longe de casa atrás de uma presa grande — que é
exatamente o tipo de aposta que se queria que existisse.

**O bicho parar em vez de fugir é simplificação assumida**, e está anotada no
código: o jogo não tem perseguição, e uma caça que corre exigiria uma.

##### A fonte, e o ponto em que o projeto a contraria

A caça ao lobo-guará **é documentada** — Marcondes (1998):

- **Caçado pela carne, e a pele usada para dormir.** As famílias Kaingang
  dormiam em roda, com os pés voltados para o fogo, sobre palha de milho ou
  **peles de lobo-guará** (p. 39 e 45).
- Os **Guarani** vinham caçar o guará na **Serra do Capivaruçu**, hoje Serra
  da Esperança (p. 20).
- Em 1998 o bicho já estava **quase extinto no município**.

Duas coisas que a mesma fonte traz e que **não** entram como fato:

- **A etimologia de "Guarapuava"** — *guará* (lobo) + *puava* (bravo), pela
  abundância de lobos caçados — é tradição, e **concorre com a versão do
  próprio Chagas Lima**, que fala de uma ave, não de lobo. Ficam as três
  registradas como concorrentes; o projeto não escolhe uma.
- **Chagas Lima teria dormido sobre pele de lobo-guará** para ganhar a
  confiança dos Kaingang. O relato vem dele mesmo: é memória, não documento
  neutro.

E **um ponto em que o projeto contraria a fonte de propósito**: ela fala em
"matilhas", e nisso está errada. O lobo-guará é **solitário e onívoro**, com
dieta muito baseada em frutos. Os três lobos do mapa ficam **separados, um
por latitude**, atravessando o campo cada um sozinho — e essa distância é a
forma de dizer isso sem texto. Seguir a fonte no que ela documenta e corrigi-la
onde a biologia a contradiz é a regra, e este é o caso que a exercita.

O que **continua sendo mecânica**, com fonte ou sem: os **300 de alimento**
são balanceamento (a fonte comprova a caça, não o valor), e o bicho parar em
vez de fugir é a simplificação acima.

#### 5. Mais árvores, para a decisão se repetir

De **340 para 560** itens de cenário, e a frutífera entrou na roleta de
espécies — ela existia em `COLHEITA` e **não existia no mapa**: as únicas
frutíferas eram as seis semeadas como frente. Medido no mapa gerado:

| araucárias | pinheiros | frutíferas | arbustos | pedras | lobos |
| --- | --- | --- | --- | --- | --- |
| 230 | 114 | 53 | 113 | 59 | 3 |

O custo de desenho não mudou, porque a camada de cenário já é podada para o
que cabe na câmera (ver *"Cenário podado para a câmera"*).

### O assalto que a névoa travava

A seção anterior deixou o defeito medido e não consertado: **vinte e um
minutos com quatro dragões e trinta e seis atacantes por perto, e nem um
ponto de dano dos dois lados.** Este é o conserto, e são seis reguinhas — cinco que tiram o assalto da
névoa, e uma sexta que precisou existir porque as cinco não bastaram.

#### A causa, que não era a névoa sozinha

A névoa explicava por que os atacantes não apareciam. Não explicava por que
eles nunca chegavam ao ponto de onde apareceriam. A marcha de aproximação
terminava assim:

```js
if (d < 6){ u.avancarPara = null; u.hidden = false; return; }
```

**Seis unidades de mundo** — menos que o raio da própria pessoa. E o ponto de
reunião de cada atacante era calculado assim:

```js
u.avancarPara = { x: destino.x + Math.cos(espalhaAng) * espalhaR + …, y: … };
```

…sem passar por `foraDeObstaculo`, que só era aplicado ao ponto de
**nascimento**. Quer dizer: **quem tivesse o ponto de reunião caído dentro de
um tronco ficava rodando ao lado dele para sempre, escondido.** Enquanto o
mapa tinha 340 itens de cenário isso era raro. Com 560 virou o defeito.

#### 1. O ponto de reunião sai de cima do mato, e chegar ficou possível

`foraDeObstaculo` passou a valer também para `avancarPara`, e o raio de
chegada foi de **6 para 26** (`CHEGOU_MARCHA`) — mais que o raio da pessoa,
que é o mínimo para "cheguei" querer dizer alguma coisa.

#### 2. Prazo da marcha: ninguém fica invisível para sempre

```js
u.marchaAte = stats.avanco + MARCHA_PRAZO;   // 150 s depois da hora de sair
```

Passado o prazo, o atacante **aparece onde estiver**, com ou sem ponto de
reunião alcançado. É a rede embaixo do trapézio: se amanhã outra coisa
quebrar a marcha, a partida não trava — o assalto sai feio, mas sai.

#### 3. Alarme da paliçada: índio na cerca acende o fortim

> *"Se um índio se aproximar da paliçada, todo o fortim sai da névoa."*

`alarmeDaPalicada()` — um combatente kaingang a menos de **210** da cerca faz
a vigia acender o fortim e **560 unidades de campo em volta** dele. Todo
atacante que estivesse ali escondido entra em ação no mesmo quadro.

Antes, a revelação dependia de alguém do fortim **andar até a célula exata**
onde o atacante estava parado. Com a guarnição guardando o posto — que é o
que ela deve fazer — ninguém ia. Dava para ter trinta e seis atacantes
encostados na paliçada sem que o fortim soubesse de um.

Duas decisões de desenho aqui:

- **Só vale defendendo** (`config.side === 'colonial'`). Jogando do lado de
  lá a névoa é do kaingang, e acender o fortim de graça seria dar ao atacante
  a vista que ele tem de conquistar.
- **Uma vez dado, está dado.** A célula revelada não volta a escurecer e o
  disco em volta do fortim é sempre o mesmo, então repetir a varredura
  sessenta vezes por segundo não revelaria nada de novo.

Medido: cobaia a **150** da cerca sai da névoa no quadro seguinte; outra a
**1200** continua escondida; as células reveladas vão de **53 para 310**.

#### 4. A diretriz muda quando ninguém ataca

> *"Caso o inimigo fique muito tempo sem atacar, mude a diretriz e, com o
> inimigo se aproximando, ele vai atacar."*

`this.ultimoCombate` passou a ser marcado nos **três** pontos onde há dano —
tiro de torre, golpe em gente e machado na paliçada. Passados **75 s**
(`IMPACIENCIA`) sem nenhum dos três, `ordenarAssalto()` tira da névoa quem
estava escondido e manda todo combatente da máquina sobre a base do jogador,
com `postura` de ataque.

A conta **só começa depois da hora da última onda** (`assaltoPronto`, o maior
`avanco` distribuído no nascimento). Sem isso a ordem cairia antes de o
assalto ter saído, e o respiro de 96 s que este guia documenta em *"Tempo até
o primeiro contato"* iria pelo ralo.

Quem já está trocando golpes com alguém fica onde está: a ordem é para quem
parou.

Medido, com a coluna presa de propósito: aos **74 s**, nenhuma ordem e 39
escondidos; aos **76 s**, uma ordem, **0 escondidos**, 39 com destino e 39 em
postura de ataque.

#### 5. Um pouco mais de vista

De **240/165/120** para **300/205/150** — torre, combatente e não-combatente,
um quarto a mais para cada um. O mundo triplicou de área quando o mapa
cresceu e o alcance da vigia não acompanhou: quem defendia enxergava um palmo
adiante do nariz num campo de 3400 de largura. A Decisão 2 continua
multiplicando por cima disso.

#### 6. Quem não consegue nem chegar nem acertar corta a cerca

As cinco reguinhas acima tiraram os atacantes da névoa. **Não tiraram o
impasse.** Remedindo, um em cada quatro ainda travava — e agora com o fortim
reduzido a **um** sobrevivente:

| t | meus | vida minha | deles | a 260 do meu |
| --- | --- | --- | --- | --- |
| 250 s | 4 | 236 | 6 | 4 |
| 430 s | **1** | **64** | 10 | 10 |
| 970 s | **1** | **64** | 20 | 17 |
| 1510 s | **1** | **64** | 21 | 20 |

**Dezoito minutos, um defensor com 64 de vida, vinte atacantes à vista e
nenhum golpe.** Os atacantes tinham alvo marcado — `foraDaGuarda` não os
prende, porque a guarda deles é infinita —, mas o único caminho para o
machado era este:

```js
if (!moved && !this.isInsideFort(u.x, u.y)){ /* derruba o trecho */ }
```

**`!moved`.** Quer dizer: só quem fica *completamente* sem caminho corta a
paliçada. Quem tem caminho — e andando em volta da cerca, contornando árvore,
`moveToward` devolve `true` quase sempre — anda a vida inteira sem nunca
chegar ao alcance, e nunca põe a mão no esteio.

A regra nova é um relógio por unidade:

```js
u.semAcertar = (u.semAcertar || 0) + dt;      // com alvo marcado
…
const travado = (u.semAcertar || 0) > SEM_ACERTAR;   // 12 s
if ((!moved || travado) && u.team === 'kaingang' && !this.isInsideFort(u.x, u.y)){
```

Doze segundos com alvo marcado e sem encostar um golpe nele **é** a definição
prática de "o caminho não existe". Aí a paliçada vira o caminho.

Três cuidados, e cada um cobre um jeito de a regra sair errada:

- **`u.team === 'kaingang'`.** Sem isso, um soldado do fortim preso do lado
  de fora com alvo lá dentro punha o machado na própria cerca. O buraco já
  existia na condição antiga; ficou fechado agora.
- **O relógio zera no golpe em gente, não na lasca tirada da cerca.** Zerando
  nas duas, derrubar um trecho viraria um começa-e-para de doze em doze
  segundos.
- **Travado e longe da cerca, vai até ela primeiro.** `trechoParaDerrubar`
  devolve o trecho mais próximo *em Y*, que pode estar a mil unidades de quem
  está parado no mato; sem a caminhada, a regra seria machado por telepatia.

#### O que as seis reguinhas fizeram, medido

Mesmo roteiro de reserva de sempre. Primeiro com as cinco primeiras regras,
seis corridas:

| | duração | desfecho | ordens de assalto | escondidos no fim |
| --- | --- | --- | --- | --- |
| 1 | 3,4 min | derrota | 0 | **0** |
| 2 | 6,0 min | derrota | 0 | **0** |
| 3 | 15,1 min | derrota | **3** | **0** |
| 4 | 14,7 min | derrota | **1** | **0** |
| 5 | 2,5 min | derrota | 0 | **0** |
| 6 | 4,0 min | derrota | 0 | **0** |

**Nenhum atacante sobrou escondido em nenhuma das seis**, contra as corridas
anteriores em que trinta e seis ficavam parados no mato, e o máximo caiu de
35,2 para 15,1 minutos. Mas a amostragem da cauda mostrou que **uma em cada
quatro ainda congelava** — foi ela que trouxe a sexta regra.

Depois da sexta, oito corridas, medindo também **o maior silêncio**: o
intervalo mais longo da partida inteira sem um golpe trocado entre os dois
lados.

| | duração | desfecho | ordens | maior silêncio | escondidos no fim |
| --- | --- | --- | --- | --- | --- |
| 1 | 9,4 min | derrota | 1 | 75 s | 0 |
| 2 | 6,9 min | derrota | 0 | 40 s | 0 |
| 3 | 3,5 min | derrota | 0 | 40 s | 0 |
| 4 | 3,8 min | derrota | 0 | 41 s | 0 |
| 5 | 5,9 min | derrota | 0 | 34 s | 0 |
| 6 | 3,4 min | derrota | 0 | 40 s | 0 |
| 7 | 2,2 min | derrota | 0 | 40 s | 0 |
| 8 | 5,8 min | derrota | 0 | 40 s | 0 |

**O maior silêncio de oito partidas inteiras foi de 75 segundos** — que é
exatamente a janela da `IMPACIENCIA`, ou seja: o pior caso agora é o teto que
a regra promete, e não um número que a partida descobre sozinha. Contra
**vinte e um minutos** de silêncio antes de tudo isto. Nenhum atacante
escondido sobrou em nenhuma das oito.

**O tempo até o primeiro contato não mudou**, que era o risco de mexer na
vista: o primeiro atacante à vista fica entre **35,1 e 43,0 s** (média 39,0) e
o primeiro golpe entre 35,1 e 41,1 s. Continua sendo o `avanco` das ondas que
manda no ritmo, não o alcance da vigia — que é como tem de ser.

#### O preço, dito com todas as letras

**Oito derrotas em oito, e a média caiu para 5,1 minutos.** Antes de o assalto
funcionar, o mesmo roteiro dava duas vitórias em doze e médias muito maiores —
só que aquelas médias eram, em boa parte, tempo morto: placar congelado, gente
parada, ninguém jogando. **O que se perdeu foi tempo morto; o que apareceu foi
um assalto que chega.**

Isso é uma troca, e é honesto chamá-la assim: um fortim que antes sobrevivia
porque o inimigo não vinha agora precisa segurar um inimigo que vem.

**No fácil também foram quatro derrotas em quatro** (2,8 / 2,8 / 11,4 / 3,1
min), o que diz que o cursor de dificuldade, sozinho, não compensa a
diferença. Se o fortim ficar difícil demais, **o lugar de mexer é o efetivo, a
Decisão 4 ou o fator de `DIFICULDADE` — não a névoa**, que agora está fazendo
o que deve.

Doze corridas de um roteiro simples também não provam que o fortim ficou
impossível: o roteiro é um bot de reserva, que não caça lobo, não colhe
pinhão, não escolhe o trecho de muralha que vai consertar e não posiciona
ninguém. Fica **medido e dito**, para quem for mexer no equilíbrio depois não
precisar descobrir de novo.

### Rebalanceio pelo efetivo, e o que a varredura mostrou

Com o assalto consertado, o fortim passou a perder sempre. O pedido foi
rebalancear **pelo efetivo** — e a primeira coisa que a medição fez foi
derrubar a hipótese mais óbvia.

#### Sete arranjos, vinte e seis corridas, nenhuma vitória

Mesmo roteiro de reserva, `EFETIVO` trocado na entrega da página:

| arranjo | efetivo inicial | vitórias | duração min/méd/máx |
| --- | --- | --- | --- |
| base | 35 × 35 | **0/6** | 2,3 / 3,9 / 6,1 |
| coluna kaingang 30 | 35 × 30 | **0/4** | 2,6 / 4,0 / 5,6 |
| coluna kaingang 26 | 35 × 26 | **0/4** | 3,1 / 4,4 / 6,8 |
| kaingang 30 + fortim 40 | 40 × 30 | **0/4** | 3,2 / 6,2 / 13,5 |
| fortim 22/6/7 (mesmo 35) | 35 × 35 | **0/4** | 2,8 / 4,2 / 5,8 |
| kaingang 20/15 (mesmo 35) | 35 × 35 | **0/4** | 6,3 / **7,2** / 8,4 |
| os dois acima juntos | 35 × 35 | **0/4** | 3,7 / 5,1 / 6,6 |

**Cortar um quarto da coluna de assalto não muda o desfecho. Dar cinco
combatentes a mais ao fortim também não.** O tamanho não era o problema.

#### O que era: o fortim mata mais e perde assim mesmo

Uma sonda de três corridas, contando baixas, brechas e nascimentos:

| | duração | brechas ao fim | 1ª brecha | baixas kaingang | baixas do fortim | nascidos kaingang | combatentes novos do fortim |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 5,8 min | 1 de 4 | 96 s | **41** | 35 | **30** | **0** |
| 2 | 2,8 min | **0** | 78 s | **37** | 35 | 15 | **0** |
| 3 | 3,5 min | **0** | 80 s | **42** | 35 | 19 | **0** |

Três coisas de uma vez:

- **A paliçada aguenta.** Em duas das três corridas ela termina inteira; na
  outra, uma brecha em quatro trechos. O conserto de muralha do jogador dá
  conta. A cerca não era o furo.
- **O fortim ganha a troca de golpes**: 37 a 42 baixas kaingang contra as
  suas 35.
- **E perde a guerra de reposição, por zero a trinta.** A aldeia põe 15 a 30
  combatentes novos em campo. O fortim põe **nenhum** — os 17 a 22 que nascem
  nele são trabalhadores da Casa do Comando. O quartel é travado pela
  madeira, e a madeira acaba.

Quer dizer: **o desequilíbrio não estava no choque, estava na reposição.** E
quem sustenta a reposição da aldeia são os coletores dela.

#### As duas mudanças, e por que são de efetivo

```js
kaingang: { kaingang: 20, 'kaingang-arqueiro': 15 }   // era 12 / 23
const ALDEIA = { mulher: 6, crianca: 5, ocas: 5, coletores: 2 };  // era 4
```

**A coluna continua com 35** — mudou a composição. O arqueiro tem alcance
**92** contra os **78** do soldado e **11,7** de dano por segundo contra
**8,3**, com a mesma vida; e os 14 dragões do fortim, de alcance **24**, não
respondem por cima da cerca. Com 23 arqueiros contra 21 armas de alcance, o
duelo da paliçada estava perdido antes de começar. Com 15, deixa de estar — e
foi o arranjo que mais alongou a batalha na varredura (média de 7,2 contra
3,9 da base).

**Duas mãos a menos na aldeia** é a mudança que fez aparecer vitória. Não é
arbitrária: é o número que a sonda apontou, porque é dele que sai a reposição
que decidia a partida.

#### Medido de novo, com as duas mudanças no lugar

Catorze corridas do mesmo roteiro de reserva — oito com o arranjo aplicado
pela varredura e seis já no arquivo de verdade:

| duração (min) | 2,5 | 2,6 | 2,6 | 2,7 | 3,0 | 3,1 | 3,2 | 3,3 | 3,7 | 4,4 | 9,0 | 9,3 | 9,7 | 12,0 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| desfecho | V | D | V | V | V | V | D | V | V | V | D | V | D | D |

**Nove vitórias em catorze, contra zero em vinte e seis.** Duração de 2,5 a
12,0 minutos, mediana perto de 3,5. O maior silêncio continuou entre 34 e 41
segundos em todas elas, e nenhum atacante sobrou escondido: o conserto da
névoa não foi desfeito pelo rebalanceio.

Mas **64% de vitória para um bot de reserva** que não caça lobo, não colhe
pinhão e não posiciona ninguém é generoso — e duas mãos a menos na aldeia é
metade do serviço para quem joga daquele lado. Por isso o dial voltou uma
casa.

#### O dial girado: coletores em 3

`ALDEIA.coletores` ficou em **3**, e a diferença de uma única mão é grande.
Doze corridas com 3 (dez no arquivo de verdade, duas na varredura):

| duração (min) | 3,0 | 3,0 | 3,2 | 3,5 | 3,8 | 4,0 | 4,0 | 6,2 | 7,6 | 8,8 | 8,9 | 9,2 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| desfecho | V | D | D | V | D | V | D | D | D | D | D | D |

Os três números lado a lado:

| coletores | vitórias | duração min / méd / máx |
| --- | --- | --- |
| **4** (como era) | **0 em 26**, em sete arranjos de efetivo | 2,3 / 4,4 / 13,5 |
| **2** | 9 em 14 — **64%** | 2,5 / 4,6 / 12,0 |
| **3** (o que ficou) | 3 em 12 — **25%** | 3,0 / 5,5 / 9,2 |

**Uma mão a menos na aldeia vale 39 pontos de taxa de vitória.** É o número
mais sensível que este guia já registrou, e diz o quanto a partida se decide
na reposição e não no choque — que é exatamente o que a sonda de baixas tinha
mostrado.

Ficou em **3** porque é o arranjo em que o fortim **pode** vencer sem que
vencer seja o normal, as partidas são as mais longas das três (média de 5,5
contra 4,6) e a aldeia perde uma mão em vez de duas. O maior silêncio
continuou em 40 s e nenhum atacante sobrou escondido em nenhuma das doze: o
conserto da névoa segue de pé.

**Uma ressalva honesta:** 25% é pouco, e pode estar duro demais para um
jogador mediano. O que a medição garante é que **não é impossível** e que o
dial está identificado — mas quem joga de verdade caça lobo, colhe pinhão e
posiciona gente, e o bot não faz nada disso.

**O que ficou para a economia, e não era de efetivo:** o fortim não repunha
combatente nenhum. Está resolvido na seção seguinte — e o diagnóstico que
estava escrito aqui, "o quartel é travado pela madeira", **era errado.**

### A economia do quartel, e o recurso que o fortim não tem

O fortim entrava em toda batalha com a tropa que tinha e nada mais: **zero
combatentes novos** contra os 15 a 30 da aldeia. A explicação registrada
acima culpava o custo do quartel. Um livro-caixa da madeira, rubrica por
rubrica, mostrou que não era isso — **o quartel sobe aos 38 s em 3 de 4
corridas e mesmo assim não forma ninguém.**

| madeira do fortim, por corrida | |
| --- | --- |
| estoque inicial | 210 |
| entrou pela coleta | 396 – 418 |
| conserto de cerca | **280 – 320** |
| segunda torre + quartel | 220 |
| conserto de torre | 60 – 180 |
| **gasto em tropa** | **0** |
| estoque do 4º minuto em diante | **0 – 7** |

A madeira que entra é **inteiramente absorvida por manter paliçada e torres
de pé**, e conserto não pode ceder a vez durante um assalto. Como todo
combatente do fortim custava madeira, a tropa ficava numa fila que nunca
andava. Enquanto isso o **alimento sobrava** — 875 aos 60 s —, e a única
coisa que o fortim podia comprar com alimento era um não-combatente: daí os
18 a 20 trabalhadores novos e nenhum soldado.

Do outro lado, o índio de mãos custa **55 de alimento e zero madeira**, e sai
da oca-grande, que existe desde o primeiro segundo. **A assimetria era essa:
a aldeia pagava reposição no recurso que tem, e o fortim pagava no recurso
que não tem.**

#### A Casa do Comando arma morador

A correção é dar ao fortim a contraparte do índio de mãos. A Casa do Comando
passa a formar **miliciano por 140 de alimento e nenhuma madeira**, em 16 s.

Historicamente é a produção mais defensável que o fortim tem: os milicianos
**são** moradores armados, e o briefing conta ~70 lavradores pobres
agregados. Armar mais um deles é o que um fortim cercado faz — diferente de
fabricar tropa paga, que é o que o quartel representa.

O preço é alto de propósito. **Alimento é a ração de sessenta e cinco
pessoas**: repor gente aproxima a fome, e é aí que a decisão mora. Na
planilha miliciano e soldado são a mesma coluna, então o que o fortim ganha
por unidade de alimento é mais que o do outro lado; o que ele perde é tempo
(16 s contra 9) e despensa.

Duas mudanças menores acompanham, e **nenhuma das duas se provou**: o soldado
do quartel caiu de 25 para 10 de madeira (mosquete não se faz de tora) e o
quartel de 120 para 90, para caber junto com a segunda torre nos 210
iniciais. Ficam porque são coerentes e baratas — mas o quartel gastou madeira
em tropa em **1 de 14 corridas**, e quem resolveu a reposição foi só a Casa
do Comando. A madeira continua em zero.

#### A calibração, e por que não foi a taxa de vitória que decidiu

Quatro condições, **n=14 cada**, no mesmo harness:

| custo do miliciano | vitórias do fortim | dur. média | dur. máx | > 15 min | combatentes novos |
| --- | --- | --- | --- | --- | --- |
| **base** (sem miliciano) | 6/14 — 43% | 7,5 | 40,1 | 1 | **0,2** (0–2) |
| 90 | 10/14 — 71% | 9,4 | 39,6 | 3 | 5,7 (4–7) |
| **140** (o que ficou) | 12/14 — 86% | **6,5** | **16,9** | **1** | 4,4 (4–5) |
| 200 | 10/14 — 71% | 8,3 | 27,0 | 2 | 4,0 (4–4) |

**A taxa de vitória não decidiu nada.** 71%, 86% e 71% ficam a cerca de um
erro-padrão um do outro com n=14, e a sequência é não-monotônica — assinatura
de ruído, não de dial. O que os três custos mostram juntos é só que qualquer
um deles tira a reposição do zero.

140 foi escolhido por duas razões que os dados sustentam:

- **A cauda de duração.** É a média mais curta de todas as condições, a base
  incluída, e a única que corta as corridas de ~40 min: máximo de 16,9. Este
  guia já registrou que partida que arrasta é pior que partida curta.
- **O dial continua vivo.** Em 200 o número de milicianos é *exatamente 4* em
  todas as 14 corridas — a produção deixa de responder à batalha e passa a
  ser só a sobra inicial de alimento. Em 140 varia 4–5; em 90, 4–7. Dial
  morto é pior que dial caro.

**Atenção ao comparar com a seção anterior:** a base **neste** harness é
**43%**, não os 25% do rebalanceio por efetivo. A diferença é de harness —
este roteiro tem piso de trabalhadores e outra política de portão. O 86% e o
25% **não são comparáveis**, e nenhum dos dois deve ser lido contra o outro.

#### O efeito colateral na máquina, e as três tentativas de `iaProducao`

A mudança pega os dois lados: `iaProducao`, que faz a máquina formar gente,
escolhia **do mais caro para o mais barato**, com a justificativa escrita de
"tropa antes de mais um trabalhador" — o custo servia de atalho para dizer *o
que vale mais na batalha*. O atalho quebrou, porque o miliciano é a opção
mais cara da Casa do Comando.

Os tamanhos de amostra diferem por coluna, e estão declarados de propósito:
a coluna do fortim da máquina sai do lado **kaingang** (n=6 por condição), as
outras duas do lado **colonial** (n=14). Uma tabela deste guia sem o n é
exatamente o que induziu a erro duas vezes neste episódio.

| `iaProducao` | fortim da máquina (n=6) | aldeia da máquina (n=14) | vitórias do fortim (n=14) |
| --- | --- | --- | --- |
| mais caro primeiro | 9–12 milicianos | força mista | 86% |
| mais barato primeiro | 0 milicianos | **0 arqueiros**, 14–96 mãos | **100%** |
| **revezamento** | 11–13, média **11,7** | **6–22 arqueiros** | **71%** |

A segunda tentativa consertou um lado quebrando o outro: a mesma regra pega a
**oca-grande**, onde o mais barato é o índio de mãos (55) contra o arqueiro
(95 somado). O arqueiro alcança **92** e o índio de mãos **18** — trocar um
pelo outro desarma o assalto, e o fortim foi a 100%. Catorze em catorze não é
jogo.

O defeito é comum às duas: **uma regra de ordem sempre elege o mesmo
extremo**, e "não priorize o mais caro" não significa "priorize o mais
barato" — são a mesma falha vista de lados opostos. A máquina fica previsível
de um jeito que não se parece com jogar.

Então ela **reveza**: nenhuma opção é prioritária, cada prédio alterna entre
as que cabem na despensa, e a vez é **por prédio** (`u.vez`), para dois
prédios do mesmo lado não sincronizarem. O teto de folga — o dobro do custo —
continua valendo, então a opção cara sai da roda sozinha quando a despensa
aperta, sem precisar de regra para isso.

#### A assimetria que eu aleguei e que a medição desmentiu

Ficou escrito, durante o trabalho, que a máquina punha 9–12 milicianos contra
os 4–5 do jogador e que isso era *"a máquina jogando melhor do que o jogador
pode jogar"*. **Normalizando pela duração da batalha, a afirmação cai:**

| | milicianos | duração média | **por minuto** |
| --- | --- | --- | --- |
| fortim da máquina | 9–12 | 15,8 min | **0,63/min** |
| fortim do jogador | 5–6 | 5,9 min | **1,38/min** |

O jogador repõe **mais que o dobro por minuto**. Os 9–12 vinham de as
batalhas daquele lado durarem 16 minutos contra 6 — foram contagens absolutas
de partidas de duração diferente comparadas entre si, que é erro elementar. O
revezamento, coerentemente, não mexeu naquele número (11–12, 0,71/min).

Sobra um fato menor e verdadeiro: o jogador **satura em 5–6** — na corrida de
22,9 min ele fez 5 — porque o roteiro guarda 180 de reserva e a sobra inicial
acaba, enquanto a máquina continua produzindo. Numa batalha longa ela passa
na frente em contagem absoluta. Mas isso é **teto do bot, não do jogo**: um
jogador que mantenha a coleta acompanha. **Nenhum limite foi inventado para a
produção da máquina**, justamente porque inventar um teto para consertar um
número lido errado seria piorar o jogo com base no erro.

Com n=6 fechado, o revezamento no lado kaingang dá **11,7 milicianos de
média** em batalhas de 16,9 min — **0,69/min**, contra os 0,63/min do
`reverse`. Ou seja: ele **não reduziu** a produção da máquina, e coerentemente,
porque ali a alavanca nunca foi a ordem. O maior silêncio ficou em 75 s, a
própria janela da `IMPACIENCIA`: o conserto da névoa segue de pé.

O revezamento fica, então, por mérito próprio: ele se justifica pelo lado
colonial (71%, e a aldeia com arqueiro de volta), não pela assimetria que não
existia.

**Nota de método:** as seis corridas do lado kaingang saíram de **dois lotes
de três**, somados. O ambiente ceifa processos node longos, e a sonda morreu
na quarta corrida nas duas tentativas — sempre no mesmo ponto. Os lotes rodam
o mesmo código e a mesma configuração, então somá-los é legítimo; o registro
fica para quem repetir a medição não estranhar o formato.

### Os dois canhões, e a munição que não se repõe

A expedição trouxe **dois canhões** (Marcondes, 1998), e o ataque teria sido
respondido com eles e 36 fuzis. O jogo não tinha nenhum: a defesa era
paliçada, torres e tropa — metade do que a fonte descreve.

Agora o fortim começa com as duas peças, **flanqueando o portão por dentro**,
que é a face por onde o assalto vem e a única que um alcance de 210 cobre
inteira. Elas não se constroem nem se compram: chegaram com a coluna, e é o
que há.

| | torre | canhão |
| --- | --- | --- |
| vida | 260 | 200 |
| dano | 9 | **26** |
| alcance | 132 | **210** |
| recarga | 0,7 s | **5,2 s** |
| **dano por segundo** | **12,9** | 5,0 |

**O canhão não é uma torre melhor.** Ele alcança mais longe e o golpe
desmancha um grupo, mas rende menos de metade do fogo contínuo dela. O que se
compra é alcance e o momento, não volume.

#### A munição é contada, e é a pesquisa virando regra

Cada peça tem **24 tiros, e eles não se repõem** (`CANHAO_TIROS`). O motivo
está na seção 8b: o Brasil de 1810 praticamente não produzia ferro, e pólvora
e chumbo vinham de fora. **Metal e munição são recurso que se conserva, não
que se produz** — o fortim entra na batalha com o que trouxe.

Sem esse teto o canhão viraria uma torre de alcance 210 atirando para sempre,
e a escassez que a fonte descreve não apareceria em lugar nenhum do jogo. Com
ele, cada tiro é decisão, e a barra de munição embaixo da barra de vida é o
que conta isso sem texto: **uma peça inteira e sem pólvora não atira.**

Primeiro tiro aos **32,6 s**, quando o assalto chega. O gasto é assimétrico
entre as duas peças, porque a mais perto do portão trabalha mais.

**Seis tiros, e não 24** — e a varredura é o argumento inteiro, n=14 por
condição:

| | vitórias do fortim | dur. média | dur. máx | > 15 min | munição |
| --- | --- | --- | --- | --- | --- |
| sem canhão | 12/14 — 86% | 9,6 | 35,1 | 3 | — |
| **6 tiros** | **10/14 — 71%** | **6,0** | **22,2** | **1** | gasta 12/12, **zerou em 14/14** |
| 12 tiros | 13/14 — 93% | 8,8 | 27,8 | 3 | zerou em 12/14 |
| 24 tiros | 14/14 — **100%** | **3,0** | 3,1 | 0 | **zerou em 0/14** |

Em 24 a peça **decidia a batalha sozinha**: toda corrida acabava em três
minutos, a coluna morria na aproximação, e — o pior — **a munição nunca
acabava**. A regra da escassez existia no código e não acontecia no jogo.
Escrever uma regra histórica que nunca dispara é pior do que não escrevê-la,
porque ela dá a impressão de estar representada.

Em **6** ela dispara em **todas as corridas**, e o canhão vira o que deve
ser: a **abertura** da batalha, não o desfecho. A vantagem do fortim em peças
é real e finita, e acaba antes do assalto.

Uma leitura honesta do número: 71% contra os 86% sem canhão está **dentro do
ruído** com n=14 — o canhão não deixou o fortim mais fácil nem mais difícil
de forma mensurável. O que ele mudou com clareza foi a **forma** da partida:
média de 6,0 contra 9,6 minutos, e uma corrida longa em vez de três. Ele
encurta e concentra, sem decidir.

A escolha foi rara neste projeto por ser **monotônica e unânime**: 6 vence
nos quatro eixos ao mesmo tempo (taxa, média, cauda e munição que morde),
diferente do custo do miliciano, onde a taxa de vitória não distinguia nada.

**Nem torre nem canhão decidem o desfecho.** Os dois atiram e contam como
defesa viva, mas deixá-los decidir refaz o impasse já medido de 2 × 19: o
fortim com todo mundo morto e duas peças de pé ficava vinte e quatro minutos
parado no mesmo placar.

### A disputa pelo mato

Cada lado só enxergava as próprias frentes: as da aldeia eram dela, as do
fortim eram do fortim, e uma araucária derrubada no meio do mapa só servia ao
colonial. Não havia disputa nenhuma — havia dois jogos de paciência lado a
lado.

Agora o mato é um só: **quem chegar primeiro leva**, e a frente que um
esgota o outro não colhe. O que continua valendo é a preferência pelo que
está perto de casa, por duas vias:

- **um teto de distância** (`ALCANCE_TRABALHO`, 1500). Sem ele o fortim
  mandava gente atravessar os 3400 do mapa para cortar lenha ao pé da
  aldeia, e a viagem durava mais que a fome.
- **uma penalidade de 620 no custo** para a frente marcada do outro lado. O
  pesqueiro da aldeia e o da lagoa continuam sendo, cada um, o quintal de
  quem mora ali.

Medido no mapa gerado: das 35 frentes semeadas, **19 só o fortim alcança, 12
só a aldeia, 3 os dois, e 1 nenhum** — e sobram **226 árvores no cenário**
que qualquer um dos lados promove a frente de trabalho no clique. É aí que a
disputa acontece de verdade. Com as frentes da aldeia esgotadas à mão, os
coletores dela — quatro, na época desta medição — atravessaram para frentes
não marcadas, a mais próxima a 1315 do terreiro.

### Os centros de vida, e de onde sai gente nova

Os dois lados ganharam de onde sair gente, e cada um a seu modo. A tabela é
`FORMACAO`, uma só, e **a tela lê dela**: trocar um custo ali troca o que
aparece no rodapé, e não há como os dois discordarem.

| prédio | lado | forma | alimento | madeira | tempo |
| --- | --- | --- | --- | --- | --- |
| **Oca-grande** | kaingang | Kaingang | 55 | — | 9 s |
| | | Kaingang arqueiro | 65 | 30 | 12 s |
| **Oca** | kaingang | Kaingang | 45 | — | 8 s |
| **Casa do Comando** | colonial | Trabalhador | 50 | — | 9 s |
| **Quartel** | colonial | Soldado | 60 | 25 | 14 s |
| | | Dragão a cavalo | 85 | 45 | 19 s |

Dois prédios **não existem de saída** e são levantados em partida, um por
lado: o **quartel** por 120 de madeira, com um trabalhador selecionado, e a
**oca** por 45, com um coletor da aldeia.

O **arqueiro custa madeira** porque arco e flecha são madeira trabalhada; o
**dragão custa quase o dobro do soldado** porque é ele e o cavalo. O
**quartel não existe de saída**: um trabalhador o levanta por 120 de
madeira, e só dele sai tropa paga.

Cinco decisões que não são óbvias:

- **Os prédios são UNIDADES, não cenário.** Precisam das três coisas que só
  unidade tem: apanhar, ser selecionado e mostrar as próprias ordens no
  rodapé. Entram no `KIND_STATS` com `atk: 0`, `range: 0`, `speed: 0`, e no
  desenho vão para a **lista ordenada por profundidade** junto com as
  pessoas — pintados na camada de fundo com o paiol, a Casa do Comando
  apareceria por baixo de quem estivesse dez passos atrás dela.
- **Mas não entram na contagem de combatentes.** `entraNaBatalha` exclui
  quem tem `FORMACAO`. Somando-os, o fortim com todo mundo morto e a Casa do
  Comando de pé ainda diria que tem um combatente, e a batalha nunca
  acabaria. A **torre continua contando**, como sempre contou: ela atira.
- **Paga-se quando a encomenda entra**, não quando ela fica pronta — senão
  dava para encomendar dez com o alimento de uma. Cancelar devolve tudo.
- **A porta gira.** Cada saída avança 1,1 radiano no ângulo. Sem isso o
  quinto trabalhador nascia em cima do primeiro, e a separação de unidades
  gastava o quadro seguinte desempilhando cinco pessoas no mesmo ponto.
- **A máquina também forma gente**, e só com folga: o dobro do custo na
  despensa, e nunca em fome. Sem isso a produção seria uma vantagem só do
  jogador. A tropa que ela forma **marcha** — parada no terreiro só
  engordaria a contagem do HUD.

#### A oca nova, e por que as cinco do começo não formam gente

A oca é a contraparte kaingang do quartel: um **coletor** a levanta, ela
custa 45 de madeira — varas e palha, e bem menos que um alojamento de tropa
—, e passa a formar índio de mãos. Só isso: arco e flecha são trabalho da
casa comunal, não de uma casa de família. Em compensação é **mais barata e
mais rápida** que a oca-grande (45 e 8 s contra 55 e 9 s), e é o que faz
valer a pena levantar a segunda e a terceira em vez de enfileirar tudo numa
casa só.

**As cinco ocas do começo continuam sendo cenário**, e isso é proposital e
não um meio-termo: elas já estão cheias. As mulheres, as crianças e os
três coletores que a partida começa tendo saíram delas. A casa que se
levanta é o lugar que se abre para gente que ainda não existe — e é por isso
que ela, e só ela, forma. Quem olha o tabuleiro distingue as duas sem
rótulo: **a oca levantada tem barra de vida em cima, e a de cenário não.**

Os lugares são um **anel de fora** de quatro pontos, desencontrados das
cinco primeiras por meia casa no ângulo — a aldeia cresce como aldeia, em
vez de virar duas circunferências concêntricas de casas alinhadas. Quatro é
o teto: é o que cabe ali sem o terreiro virar um amontoado. Com as quatro de
pé o botão some.

Medido: botão escondido com um arqueiro selecionado e visível com um
coletor; desligado com 20 de madeira e ligado com 300; levantar tira 45 e
consome uma vaga; a oca nova forma um Kaingang por 45 de alimento em 8 s
(população 16 → 17); chamando `buildOca()` seis vezes saem **quatro**, as
vagas zeram e o botão some. A barra da **Aldeia** soma 1180 (420 da
oca-grande + 4 × 190) e cai para 83,9% quando uma oca é derrubada — as ocas
novas entram no indicador sem nenhuma mudança em `atualizarIndicadorDeBase`,
que é o que aquele método foi feito para fazer.

O centro da aldeia passou a ser a oca-grande. O ponto `(ax, ay)` já era para
onde o kaingang levava o que colhia (`pontoDeEntrega` devolve a aldeia), mas
não havia nada lá: a carga sumia no chão. A fogueira saiu do centro para
abrir lugar à casa comunal, e as cinco ocas comuns abriram o anel de 105×58
para 150×82.

### Quem apanha, reage — e encosta na cerca para atirar por cima

Dois defeitos somados deixavam a guarnição de pé, apanhando:

1. **O raio de guarda não esticava para quem atirou.** Um arqueiro (alcance
   92) parado logo fora do raio de guarda abatia a guarnição um a um: o alvo
   estava a um passo fora do posto, e esse passo era proibido. Agora o posto
   estica `REACAO_EXTRA` enquanto o tiro é recente, e **só para quem
   atirou**. Em postura de espera não se avança, mas responde-se a quem está
   ao alcance: ficar de pé apanhando por ordem não é postura, é defeito.
2. **`moveToward` recusava o trajeto inteiro quando o alvo estava do outro
   lado da paliçada** — o destino está atrás de uma cerca fechada, e o plano
   de caminho responde que não há caminho. Só que a unidade não precisava do
   outro lado: precisava de dez passos até a muralha, para trazer o alvo ao
   alcance e atirar **por cima**, que é a regra da paliçada neste jogo.
   `pontoDeTiro` devolve o ponto mais perto do alvo que ainda fica do meu
   lado da cerca.

Medido, com um arqueiro a 88 de três soldados de guarda 71: antes, o
primeiro soldado morria e o arqueiro não levava um tiro; depois, o arqueiro
cai de 60 para 10 e o soldado perde 2.

### O fortim jogado pela máquina: portão e surtida

Jogando de kaingang, a guarnição se recolhia atrás da paliçada, o portão
nunca mais abria e ninguém do lado de dentro tentava nada — **o jogo
parava**. Era uma linha só de IA: fecha o portão quando vê gente chegando.

`comandarFortim` tem três regras, nesta ordem:

1. **Sai quando a conta fecha** — atacantes à vista poucos diante da
   guarnição. Contra a onda inteira, recolher é o certo: isso é decisão, não
   travamento.
2. **Quem sai são os dragões primeiro**, depois soldados, até um terço da
   tropa. O fortim nunca fica vazio.
3. **O portão fica aberto enquanto a surtida está em curso** ou há gente
   fora. A primeira versão abria só quando já havia alguém **fora** — e
   ninguém podia sair com ele fechado: a surtida era montada, os dez ficavam
   empurrando a cerca por dentro, e o fortim continuava sem fazer nada. O
   mesmo travamento, com mais código. Há também um prazo para cruzar o
   portão: quem não saiu desiste, para não ficar indo e voltando na boca
   dele para sempre.

Medido: aos 5 segundos, 10 unidades fora do fortim, portão aberto, 13
mirando nos kaingang.

### O pajé (kujà)

Uma unidade só, do lado kaingang, contraparte do capelão: nenhum dos dois
combate, e cada um muda a batalha pelo seu ofício. Ele **trata quem está de
pé** — `CURA` define alcance, tempo, descanso e quanto recupera.

A cura deixou de ser só dele: o **capelão trata também** (ver *A capela e o
capelão*), pelas mesmas regras e pelo mesmo `tratarFerido`. O que separa os
dois continua sendo o outro ofício — o kujà não catequiza, o capelão não é
de casa na aldeia.

Três decisões de conteúdo, minhas, e que merecem revisão do autor:

- **Não ressuscita ninguém.** Devolver gente da morte viraria mecânica de
  jogo de fantasia em cima de uma figura real.
- **Sem cocar**, de propósito: a fonte registrada neste guia diz que o
  contexto de uso do cocar é festa e ritual, **não combate**. O que
  distingue a figura é o ofício — o maço de ervas na mão e a bolsa a
  tiracolo.
- As duas marcas no ombro são o **traço Kamé (preto) e o ponto Kairu
  (vermelho)** já usados no projeto, sem inventar peça nova.

O termo Kaingang é **kujà**; "pajé" está no jogo porque é como o pedido veio
e como o público brasileiro lê a função. Os dois aparecem no nome exibido.

### O lobo-guará não entra no fortim

Ele atravessava a paliçada como se ela não existisse — passava por dentro do
pátio e saía do outro lado. A cerca vale para o bicho como vale para todo
mundo. Medido: 0 em 150 amostras dentro do fortim.

### Duas posturas para quem luta

`postura` vale `'ataque'` (engaja sozinho quem aparecer ao alcance do posto)
ou `'espera'` (fica no posto e só ataca por ordem). Guardar uma passagem e
cair em cima do primeiro que aparece são ordens diferentes, e até aqui o jogo
só sabia fazer a segunda — o que torna o **grupo de isca** do assalto muito
mais eficaz do que deveria ser.

### Setas do teclado rolam o mapa

A rolagem de borda exige manter o ponteiro encostado num canto, o que é ruim
justamente quando se quer olhar longe do combate. As setas andam um pouco
mais rápido que a borda: quem usa a tecla está atravessando o mapa de
propósito, não empurrando a borda sem querer. As quatro teclas são
capturadas, senão a página rola por baixo do jogo.

### Seleção por tipo

Ctrl+clique, duplo clique e a tecla **T** selecionam todos do mesmo tipo, no
**mapa inteiro** — não só no que está na tela, que é o que um RTS moderno
costuma fazer. Aqui é de propósito: o mapa tem 3400×2000 e o trabalho está
espalhado por ele; querer "os trabalhadores" é querer os quinze, inclusive
os que estão fora de vista.

### Quem espera ordem, e quem não

O trabalhador do fortim **espera ordem do jogador**. Ele procurava serviço
sozinho, e a batalha começava com os quinze já espalhados pelo mato sem que
o jogador tivesse decidido nada — inclusive com gente fora da paliçada por
conta própria. Mandar quem colhe o quê, e quando, é uma das decisões da
partida. Sem ordem ele se junta **junto ao portão**, o que também diz, sem
texto, de onde a turma sai quando o portão abrir.

**Mas só espera quem tem de quem esperar.** A regra vale para os
trabalhadores **do jogador**: são os dele, e mandar um ao serviço é uma
decisão sua. Quando o fortim é da máquina não há quem mande — e com a ração
sendo comida desde o primeiro segundo, quinze trabalhadores parados junto ao
portão faziam o paiol secar e a guarnição inteira morrer de fome sem que o
assalto encostasse na paliçada. Fortim da máquina trabalha sozinho.

Quem vive na **aldeia** continua procurando serviço sozinho: aquilo é a
rotina de um lugar onde se mora, não a mão de obra do jogador. O índio
comum acumula os dois papéis da planilha — coleta enquanto não há inimigo ao
alcance do posto, e a lógica de combate assume quando há.

### O passo de quem coleta, e por que o medido não é o nominal

O passo caiu de `0.055` — o mesmo de um soldado — para `0.034`, porque
trabalhador correndo como tropa fazia a coleta parecer instantânea e tirava
do jogador a escolha de quando abrir o portão. Depois subiu para **`0.044`**:
o que mudou no meio foi que **o alimento passou a ser comido**. Enquanto a
coleta era acúmulo de placar, o passo lento só custava paciência; agora ela é
o que segura a guarnição de pé, e o mesmo lento custava gente de fome.

`0.044` fica **20% abaixo do miliciano** (`0.055`) e bem abaixo do índio de
mãos (`0.077`): quem carrega tora e cesto continua não atravessando o campo
no passo de quem só carrega mosquete.

**O passo medido dentro do pátio é um terço do nominal.** `speed` é
deslocamento por milissegundo, então `0.034` são 34 unidades por segundo no
papel. Medido — trabalhador carregado, 264 unidades da quina livre até a
porta do paiol, dentro da paliçada:

| | nominal | medido | percurso de 264 |
| --- | --- | --- | --- |
| `0.034` | 34 /s | **12,3–12,5 /s** | 21,2–21,5 s |
| `0.044` | 44 /s | **17,2 /s** | 15,3–15,4 s |

A diferença não é erro de medida: são quinze trabalhadores e cinquenta de
tropa num quadrado de 470, e `separarUnidades` empurra todo mundo a cada
quadro. **Quem reclama que o trabalhador é lento não está vendo `0.034` — está
vendo `0.034` atravessando um pátio cheio.** Por isso o ganho real é o da
coluna do meio, e não o dos 29% que a razão entre os dois números sugere.

Na entrega, comparando corridas com **a mesma turma no serviço** (14 e 15 dos
15 com ordem) e a ração já descontada do líquido — duas corridas de cada
passo, e as duas de cada par deram o mesmo até a segunda casa:

| | alimento | madeira |
| --- | --- | --- |
| `0.034` | 7,84 /s | 1,64 /s |
| `0.044` | **10,33 /s** | **3,11 /s** |
| | +32% | +89% |

**A madeira ganha mais que o alimento**, e isso não é ruído: as frentes de
corte ficam longe — as de fruta e a roça estão perto ou dentro do pátio, as
araucárias grandes é que exigem caminhada. Onde a viagem domina o ciclo, o
passo domina o resultado.

A conta é sempre feita com a turma emparelhada, porque quantos dos quinze
chegam a uma frente varia com o assalto e com o portão: em corridas com 9 a
14 com ordem, o mesmo `0.034` entregou de 5,3 a 7,8 por segundo. Comparar
médias soltas dessas corridas mediria o assalto, não o passo.

Nada disso afrouxa a fome. A ração do fortim é 1,224 por segundo; o aperto
nunca esteve em colher devagar, e sim em **não mandar ninguém colher** — e
isso continua igual.

#### O coletor da aldeia, e a comparação que importa

Quem coleta na aldeia subiu de `0.077` para **`0.092`**, e por um caminho
diferente: `0.077` é o número da planilha para o índio de mãos, e ele **fica
de pé para a coluna de assalto**. Mexer nele mexeria no equilíbrio da
batalha, que não foi o que se pediu. O passo maior vale só para quem tem
`daAldeia` — quem *vive* ali e trabalha ali, incluindo quem sai da
oca-grande. A justificativa é de jogo, não de fonte, e está nas Pendências.

Medido, mesmo método: coletor carregado, 259 unidades até a porta da
oca-grande, no terreiro.

| | nominal | medido | aproveitamento |
| --- | --- | --- | --- |
| trabalhador `0.044`, no pátio | 44 /s | 17,2 /s | **39%** |
| coletor `0.077`, no terreiro | 77 /s | 70,1 /s | **91%** |
| coletor `0.092`, no terreiro | 92 /s | **82,5 /s** | **90%** |

**A diferença entre os dois lados nunca foi o passo.** O coletor da aldeia
já andava a 70 por segundo efetivos contra 17 do trabalhador do fortim —
quatro vezes mais — e não porque o número fosse quatro vezes maior (era 1,75
vezes), mas porque o terreiro da aldeia é aberto e o pátio do fortim tem
sessenta e cinco pessoas dentro de um quadrado de 470. O que come o passo
colonial é `separarUnidades`, não `speed`.

Na entrega, com os **quatro** coletores da época desta medição: de **9,35
para 11,39 de alimento por segundo** (+22%). Vale reparar na assimetria que
isso escancara — quatro coletores da aldeia entregavam quase o mesmo que
**quinze** trabalhadores do fortim (10,33). O fortim compensa em número o que
perde em pátio cheio, e quem joga de colonial tem de mandar muito mais gente
ao serviço para o mesmo prato.

**A aldeia tem três coletores desde o rebalanceio**, não quatro (ver *O dial
girado*). A assimetria não desaparece — três contra quinze ainda é
desproporção —, mas o número acima é o de quatro, e não foi remedido.

### O indicador da base: muralha de um lado, aldeia do outro

O quarto chip do HUD media a paliçada, e só a paliçada. Jogando de kaingang
isso era **a barra do inimigo ocupando o lugar da própria** — e pior que
inútil: ela descia quando o jogador acertava a cerca, de modo que fazer a
coisa certa parecia estar perdendo.

`atualizarIndicadorDeBase()` troca as três coisas conforme o lado:

| | rótulo | ícone | barra |
| --- | --- | --- | --- |
| fortim | Muralha | 🧱 | soma dos trechos de paliçada de pé |
| aldeia | Aldeia | 🛖 | soma da vida dos **prédios** do lado |

A barra da aldeia lê todo prédio que tenha `FORMACAO` — hoje a oca-grande,
e qualquer outro que venha a existir, sem mexer neste método. Sem prédio de
pé ela zera, e é a leitura certa: quem perdeu o centro de vida perdeu a
aldeia.

Duas notas de implementação:

- **O rótulo tem id próprio** (`#rotulo-base`), e o i18n liga nele em vez de
  em `nth-of-type(4)`. Um seletor por posição não diria qual dos dois textos
  está escrito ali.
- **Rótulo e ícone são escritos só quando mudam.** O i18n já escreve o de
  muralha na montagem; reescrever a cada quadro seria trabalho de DOM para
  nada sessenta vezes por segundo.

Medido nos dois lados: com a própria base ferida a barra desce (20% e
`danger` na aldeia; 32,5% e `warn` no fortim) e, ferindo a base do
**outro** lado em seguida, ela não se mexe.

### Clique na água: quem coleta vai pescar

As instruções prometiam isto desde sempre — *"no rio ou na lagoa pra
pescar"* —, mas só funcionava **em cima de um dos seis pesqueiros
semeados**. Em qualquer outro ponto da água o clique virava ordem de andar,
e a pessoa caminhava até a margem e parava.

`pescarEm(ponto, seleção)` resolve, e devolve `false` quando não é o caso —
aí o clique segue como ordem de andar, que é o comportamento de sempre:

- **Não é água, ou ninguém da seleção coleta** → recusa. Medido: um clique
  em terra firme com um coletor selecionado continua sendo ordem de andar.
- **Há pesqueiro que ainda renda a menos de 150** → usa esse. Sem essa
  regra, cada clique na mesma enseada abriria um ponto novo e o rio viraria
  fonte infinita.
- **Não há** → abre um na margem, com `PESCA_NOVA` (260, contra os 320 dos
  semeados: é ponto escolhido na hora, não pesqueiro de uso).

**A margem sai do lado de quem pesca.** `margemMaisProxima` anda do ponto
clicado **na direção da pessoa** até sair da água, e depois passa por
`pontoLivre`. Andar em qualquer outra direção poria o pesqueiro na outra
beira, e o pescador teria de dar a volta pelo vau mais próximo — que ninguém
pediu. O pesqueiro novo é marcado `daAldeia` conforme esteja mais perto da
aldeia ou do paiol, para a preferência de `procurarTrabalho` seguir
coerente.

Medido, com clique de mouse de verdade sobre o canvas (não só a chamada do
método): um coletor a 1509 do ponto foi até lá, **chegou em 46,8 s**, tirou
48 do pesqueiro e voltou carregando 24 de alimento. Na lagoa, o mesmo gesto
e o mesmo resultado. Vale para os dois lados: o trabalhador do fortim pesca
na lagoa pelo mesmo clique.

### Rio, lagoa e pesca

`this.rio` é uma polilinha de 22 pontos que desce serpenteando da aldeia até
a **lagoa** ao norte do fortim (`this.lagoa`, uma elipse). Não é decoração:
`TRABALHO.pesca` abre frente de pesca nos pontos d'água, e a lagoa nasce com
três deles.

Arte em `drawRiacho` e `drawLagoa` (`art.js`). Dois bugs valem registro,
porque os dois eram de **ordem**, não de desenho:

1. O rio era criado em `spawnResources`, que rodava **depois** de
   `pintarCenario()` — a primeira pintura não tinha rio nenhum, e ele só
   aparecia no primeiro repinte. `spawnResources()` passou a vir antes.
2. Depois disso, o rio era desenhado **antes** do `g.clear()` do quadro, e
   era apagado no mesmo quadro em que era pintado. A água é pintada logo
   **depois** do clear, embaixo de tudo.

Ponto de pesca usa `drawPesca`, não a arte da roça: caindo no `else` do
despacho, os pontos d'água apareciam desenhados como milharal.

### A água barra a passagem, e só se atravessa pelo vau

O rio e a lagoa eram **desenho**: todo mundo andava por cima deles. Agora o
leito é obstáculo como pedra, e há três **vaus** — os pontos rasos, os
únicos por onde se passa.

- O leito entra na **mesma lista de obstáculos do cenário** (`tipo: 'agua'`),
  em círculos de raio `RIO_MEIA` a cada 13 unidades ao longo do rio, mais
  uma malha dentro da elipse da lagoa. Assim a água usa a grade espacial que
  já existia e não custa nada a mais por quadro. `pintarCenario` pula esses
  itens: quem desenha a água é `drawRiacho` e `drawLagoa`.
- Cada vau guarda as duas **cabeceiras**, uma em cada margem, na
  perpendicular ao rio. `vauNecessario` faz a travessia em duas fases —
  primeiro a cabeceira da minha margem, depois a da outra — e é chamada
  ANTES da travessia da paliçada em `planWaypoint`, encadeando as duas por
  quadro. Sem isso a unidade andava reto contra o leito e o desvio local a
  deixava raspando a margem para sempre: a água é uma barreira comprida, e
  leque de ângulos não acha a volta.
- **O gatilho é o cruzamento, não a margem.** A primeira versão perguntava
  em que margem estava cada ponto, pelo sinal do produto vetorial com o
  trecho mais próximo. Num rio que serpenteia isso erra justamente nas
  curvas: dois pontos em margens opostas de uma volta dão o mesmo sinal, e
  aí ninguém planeja travessia nenhuma. `cruzaRio` testa o cruzamento do
  caminho reto com o leito — vinte e duas contas, exato, sem caso de canto —
  e ignora o cruzamento que cai **em cima de um vau**, que é atravessar pela
  pedra.
- `drawVau` marca o vau com **uma fiada de pedras pequenas, e só sobre o
  leito**. É a porta da barreira: sem essa marca o jogador veria a unidade
  andar para o lado sem motivo aparente. A faixa de água rasa por baixo foi
  tentada três vezes e nunca funcionou — em verde lia como capim (o rio
  parecia interrompido), em azul e larga virava um balão saindo do leito. A
  pedra sozinha basta, e é o que se vê num vau de verdade. As pedras ficam
  dentro da largura do leito: as cabeceiras do vau estão em terra firme, e
  a fila ocupa só o miolo do trecho entre elas.
- **Largura.** `RIO_MEIA` é 30 (era 18) e `VAU_VAO` é 62 (era 34). O vão do
  vau tem de ser bem maior que a largura do rio: o corredor livre é o dobro
  de `VAU_VAO` ao longo do leito, e um vão apertado vira gargalo — a fila
  para com um encostando no outro. O traço na tela sai de `RIO_MEIA * 1,24`,
  porque o achatamento da projeção fica entre 0,45 e 0,9 e 1,24 é o dobro da
  média: **o que se vê é o que barra**, senão o jogador não entende por que
  a unidade parou.
- **O rio aparece no minimapa**, com a lagoa e os três vaus em cor de pedra.
  Sem isso o minimapa mentia: mostrava campo aberto onde há uma barreira que
  só se cruza em três pontos — justamente a informação que um minimapa
  existe para dar. Vem antes da névoa, então água em célula não explorada
  fica coberta como o resto.
- Árvore ou frente de serviço sorteada antes de o rio existir sai da água —
  a árvore é removida do cenário, a frente é empurrada para a margem. Os
  pontos de pesca nascem **na beira**, nunca dentro: três nas margens do rio
  junto da aldeia, três na borda sul da lagoa.

### Contornar obstáculo: sonda longa, lado com memória, meia-volta

`rumoLivre` substituiu o desvio que existia dentro de `moveToward`. Três
defeitos somados faziam a unidade **enroscar em pedra e em tronco**:

1. **Sonda curta.** Ela olhava o próprio passo mais seis pixels — uns sete
   no total. Uma pedra de raio 22 só era vista quando a unidade já estava
   encostada nela, e aí não havia mais espaço para contornar. Agora a sonda
   é `SONDA_DESVIO` (34) e olha também o meio do caminho, para não passar
   por dentro de um obstáculo estreito entre duas sondagens.
2. **Lado sem memória.** Ela testava os dois lados na mesma ordem a cada
   quadro, e perto de um obstáculo simétrico o lado escolhido alternava: a
   unidade tremia no lugar em vez de contornar. Agora o lado é escolhido uma
   vez — pelo lado para o qual ela já está deslocada, que é o mais curto — e
   mantido por `TEMPO_DESVIO` (1,4s). É isso que faz o contorno virar um
   arco em vez de uma gagueira.
3. **Sem meia-volta.** O leque ia a 109°. Contra uma barreira comprida (a
   água, uma fileira de árvores) não há saída dentro desse arco. Agora vai a
   180° para cada lado, e quando nem assim há saída a unidade **escorrega
   pela tangente** do obstáculo mais próximo em vez de congelar — parada,
   ela fica presa para sempre.

Mais uma regra que o desvio longo obrigou a escrever: **quem mira uma coisa
não desvia dela**. O paiol tem raio 24 no índice de obstáculos e a entrega
acontece a 44; sondar 34 à frente sem exceção faria o trabalhador desviar do
próprio destino e rodear o prédio para sempre. `bloqueadoSalvo` ignora o
obstáculo que contém o ponto de destino.

Medido, com 51 unidades atravessando o mapa inteiro: **9 travadas contra 0**,
e 5 ainda andando contra 51.

### A paliçada é invariante do PASSO, não só do plano de caminho

`respeitarPalicada` desfaz qualquer passo que troque de lado da cerca fora
do portão aberto ou de uma brecha.

A paliçada era respeitada só em `planWaypoint` — e isso bastava enquanto o
passo seguia o plano. Deixou de bastar quando o desvio de obstáculo ganhou
leque de 180° e escorregada pela tangente: os dois empurram a unidade numa
direção que o plano não escolheu, e por cima da linha da muralha. Foi um
defeito que **eu** introduzi ao consertar o enrosco, e o jogador viu como
"os indígenas atravessaram as cercas".

Medido, mandando a guarnição de um canto do pátio ao outro: **35 das 51
pessoas saíam do fortim de lado**, sem portão e sem brecha, e 19 acabavam
paradas do lado de fora contra a cerca fechada. Com a invariante: 0 e 0.

A lição para a próxima vez: uma barreira que só existe no planejador de
caminho não é uma barreira. Qualquer coisa que mexa no rumo depois do plano
— steering, colisão, empurrão — passa por cima dela.

**E a invariante sozinha também não basta.** Desfazer o passo, sem mais
nada, troca um defeito por outro: a unidade escolhe o mesmo rumo no quadro
seguinte e fica raspando a cerca para sempre. Foram precisas três regras
juntas, e a ordem entre elas importa:

1. `cruzaPalicada` põe a cerca dentro da sondagem do desvio — o steering
   passa a enxergar a barreira, em vez de ser corrigido depois.
2. **Exceto quando o plano já escolheu atravessar.** Quem decide a porta é o
   plano. Vetando também nessa hora, a unidade que chegava ao portão de viés
   era recusada e dava meia-volta: medido, 27 travadas contra 9.
3. **A paliçada vem primeiro em `planWaypoint`**, antes do rio e do
   contorno. Era o rio que vinha primeiro, e isso punha quem estava dentro
   do fortim andando direto para a cabeceira de um vau do lado de fora — um
   waypoint do outro lado da cerca que não passava pelo portão. Medido: dez
   soldados parados no canto noroeste do pátio. Com a paliçada primeiro, o
   único plano que aponta para o outro lado da cerca é o do portão ou da
   brecha — e é por isso que a regra 2 pode confiar nele.

Medida final, 51 unidades atravessando o mapa inteiro: **0 travadas** ao
longo dos 60 segundos, com a tropa inteira andando.

### Ordem de desenho é profundidade: a cerca e as pessoas na mesma lista

A paliçada era pintada na camada de fundo, e a camada das unidades fica
inteira por cima. Quem estava **atrás** da cerca — a oeste ou ao norte dela,
que é o fundo nesta projeção — aparecia **por cima** das estacas. Lia
exatamente como gente atravessando a cerca, mesmo com o caminho barrado
corretamente. Era desenho, não movimento, e foi relatado junto com o defeito
de movimento acima: dois problemas diferentes com o mesmo sintoma na tela.

Agora as faces da paliçada, o portão e as pessoas entram numa lista só,
ordenada por `x + y` — que é a profundidade nesta projeção. Cada face vai em
**seis pedaços**, porque a profundidade varia ao longo dela: uma parede
inteira só poderia estar toda na frente ou toda atrás de alguém parado no
meio dela. Custo medido: nenhum (43 fps, dentro da faixa de sempre).

### O fortim é massa, não só uma linha de paliçada

Quem está **fora** do fortim e vai a outro ponto **fora** não atravessa o
pátio em linha reta: `contornarFortim` manda pelo canto mais barato de um
retângulo um pouco maior que a paliçada.

O defeito estava ali desde sempre e ninguém tinha visto, porque nada ficava
ao norte do fortim. A pesca da lagoa ficou, e o trabalhador entrou em
**gangorra na linha da muralha oeste**: de fora, a reta até a lagoa
atravessava o fortim e o empurrava para dentro; de dentro, a travessia da
paliçada o mandava de volta ao portão. Ia e voltava no mesmo pixel, para
sempre — medido: 592 unidades de distância do ponto de pesca aos 10s e aos
60s, sem se mover, e zero alimento entregue. Com o contorno: comida
entregue em 40s.

### O lobo-guará

`drawLoboGuara` saiu da cena 02 e foi para `art.js` — a cena 02 passou a
chamar a função compartilhada em vez de guardar a própria cópia, que é a
regra da seção 2 deste guia. Três lobos passeiam pelo campo (`this.lobos`,
com `dir`, `vel` e `fase` de andadura). Não são unidade: não entram em
`units`, não são alvo, não têm vida. São bicho passando, e o mapa fica menos
tabuleiro por causa deles.

**O desenho segue o rumo.** O corpo é desenhado virado para a esquerda —
único sentido da cena 02, onde o bicho sempre atravessa o quadro no mesmo
rumo. No campo da batalha ele vai e volta, e andando para a direita andava
**de ré**. `drawLoboGuara` recebe `dir` e espelha o desenho
(`save`/`translateCanvas`/`scaleCanvas(-1, 1)`/`restore`) quando o rumo é
para a direita. Na beira da água o lobo **volta** em vez de entrar, e o
espelho acontece sozinho por causa disso.

### A capela e o capelão

O fortim cresceu de 400 para **470×470** para caber a capela dentro sem ela
encostar na paliçada nem no abarracamento. `this.capela` fica no quadrante
noroeste do pátio, desenhada por `drawCapela`.

**A porta vai no meio da fachada, e a cruz na ponta da frente da cumeeira.**
Nas duas, o erro era o mesmo: mirar no centro do desenho em vez de mirar na
construção.

- A porta estava centrada em `x`, e `x` é a **quina** — o vértice onde as
  duas faces visíveis se encontram. Ela saía partida ao meio pela aresta,
  metade em cada parede, e lia como um vão aberto na esquina do prédio. A
  fachada é a face que vai da quina de baixo `(x, baseY+d)` à quina da
  direita `(x+w, baseY)`, e andando por ela em `t` o ponto do chão é
  `(x + w·t, baseY + d − d·t)`. A porta ocupa `t` de 0,34 a 0,66, com a
  mesma inclinação da parede.
- A cruz estava em `cumeeira.meio`, o meio do telhado: de longe lia como uma
  haste espetada no meio das telhas. Agora fica em **`cumeeira.c2`**, a
  ponta da cumeeira sobre a empena da fachada — a mesma face em que a porta
  está. Porta embaixo, cruz em cima, no mesmo eixo.

`drawCasaComando` e `drawQuartel` abrem as suas portas pela mesma conta,
pelo mesmo motivo.

O **capelão** é uma unidade só (`kind: 'padre'`) — é uma pessoa, o Chagas
Lima das cenas 03 e 04, não uma classe de tropa. Não combate (`atk: 0`,
`NAO_COMBATE`) e anda devagar (`0.040`).

**Catequese.** Com o padre selecionado, o botão **Catequizar** arma a ordem
e o clique seguinte diz em quem — `CATEQUESE` define alcance, tempo e
descanso. A chance vem da **autoridade da Decisão 4**: é o único lugar do
jogo onde aquele medidor muda uma mecânica diretamente.

Três decisões de conteúdo aqui, que são minhas e merecem revisão do autor:

- Quem se converte vira **trabalhador**, nunca tropa. Converter para
  encher a guarnição de soldados seria uma leitura do episódio que o
  projeto não tem lastro para fazer.
- **Civil não é alvo de catequese** — como não é alvo de ataque. `CIVIS`
  está fora de `podeSerCatequizado`.
- A catequese não é apresentada como resultado bom nem ruim. O botão diz o
  que faz; o julgamento fica com quem joga.

**O capelão também trata feridos.** Chagas Lima não era só quem catequizava:
quem cuidava dos feridos no fortim era ele, e não havia outro. A regra é a
mesma do kujà — o corpo da cura saiu de `stepPaje` para `tratarFerido`, que
os dois chamam —, e o **tratamento tem prioridade sobre a conversa**: um
ferido não espera. Medido: com o capelão ao lado de um soldado de 20 de
vida, o soldado sobe a 47 (20 + 60 × `CURA.quanto`) em 4,2 s, e o capelão
descansa 5,2 s antes do próximo. O botão **Curar** é um só, e aparece para
quem estiver selecionado — kujà ou capelão — do lado do jogador.

Prédio não se trata com erva nem com reza: `podeSerCurado` exclui torre e
quem tem `FORMACAO`. Muralha, torre e casa se consertam com madeira, e isso
é outro botão.

Um bug que só aparece medindo: o padre anda a `0.040` e quem coleta na
aldeia anda a `0.077`. Ele **nunca** alcançava ninguém — a distância só
crescia, e a tentativa reiniciava a cada quadro. `padreVemFalar()` faz o
alvo parar quando o padre chega a 120, e é o que torna a catequese possível.

### Cenário podado para a câmera

O Phaser **reexecuta a lista de comandos de um `Graphics` a cada quadro**,
então camada "estática" não é de graça: enriquecer o terreno (480 itens, e
araucária até 84 de altura) derrubou o desempenho de 40 para **31 fps**.

`pintarCenario()` passou a desprojetar os quatro cantos da câmera
(`baseUnproject`) e pintar só o que cai dentro, com folga de 420; guarda
onde pintou em `this.cenarioPintadoEm`, e `repintarSePreciso()` repinta
quando a câmera passa de 260 pixels. Volta para 36–40 fps com o terreno
rico.

A medida é a parte que importa: a suspeita natural era o número de estacas
da paliçada, e esconder a camada de fundo inteira rendia ~2 fps. Era o
cenário.

### Barra de comandos: uma linha, não duas

Os botões da barra ao pé da tela levam **só o custo** no corpo
(`100 madeira`), e a explicação vai no atributo `title`. Com o texto inteiro
dentro do botão e o padre e um trabalhador selecionados juntos, as duas
barras empilhadas comiam um quinto da altura da tela — justamente sobre o pé
do fortim. `.controles-mapa` é `flex-flow: row wrap`: as barras ficam lado a
lado e só quebram em tela estreita.

Para isso o `bindDom` do i18n ganhou o sufixo **`#title`** (escreve o
atributo em vez do conteúdo) e aceita um **array de chaves** para o mesmo
seletor — duas entradas com o mesmo seletor não dão, porque num objeto a
segunda apaga a primeira.

## 7. A abertura

Dez pranchas em aquarela e uma trilha em laço, antes da primeira tela. A
arte e a música são do autor; `src/shared/abertura.js` só as apresenta. As
pranchas ficam em `abertura/` — `slide-01.webp` a `slide-10.webp`, 1664×936
— e a trilha em `som/abertura.mp3` (21,0 s, estéreo 44,1 kHz, 256 kbps,
655 KB, um laço de suspense que dá cinco voltas na apresentação).

**A PALETA É A DO AUTOR, E NÃO SE MEXE NELA.** Houve três passes de arte: a
sépia, uma primeira versão em cor, e a versão atual. No segundo passe a cor
derivava muito de uma prancha para a outra e este projeto a *calibrou* por
casamento de histograma; no terceiro o autor entregou a série já com a cor
que quer, e pediu explicitamente que ela não fosse alterada. A calibração
saiu. O que `tools/preparar-abertura.mjs` faz hoje é o mínimo — recorte e
codificação —, e nada mais.

A apresentação inteira leva **1 min 45 s** (105,5 s), com fade de
1,4 s entre pranchas. Os tempos são generosos de propósito: cada painel tem
umas quarenta palavras em serifa de corpo pequeno, e ler com calma leva mais
do que passar o olho.

**Ordem das pranchas** — a do autor, e nesta versão ela é **cronológica**:

| # | prancha | o que traz |
| --- | --- | --- |
| 01 | capa | Fronteiras de Fogo — A Saga de Guarapuava |
| 02 | Antes da Coroa | Koran-bang-rê; Camés, Votorons e Dorins como parcialidades |
| 03 | Século XVII | o contato jesuíta, breve e sem aldeamento |
| 04 | Entre duas coroas | Guarapuava entre pretensões portuguesas e espanholas |
| 05 | 1771–1772 | a expedição de Botelho, que recua |
| 06 | 1808 | a corte no Rio, fugindo das guerras napoleônicas |
| 07 | Cartas do interior | gado perdido, terras ditas "vazias", o termo "bugre" |
| 08 | 5 de novembro de 1808 | a Carta Régia que declara guerra |
| 09 | O comandante retorna | Diogo Pinto, 36 anos depois de Botelho |
| 10 | Mapa da expedição | Curityba, São Felipe, Linhares, Atalaya |

A prancha "1809" (nova expedição, catequese e imposto sobre o gado de
Sorocaba), que existia no passe anterior, **saiu** nesta versão.

### A preparação das pranchas

Duas coisas, e nenhuma delas mexe na cor:

- **Recorte `cover` para 1664×936**, igual para todas. Sem isso o fade
  pularia de enquadramento entre uma prancha e a seguinte.
- **WebP em qualidade 0,90.** Sem grade nenhuma, o único que ainda pode
  mexer na cor é o codificador — então ele entra folgado. São ~30 MB de PNG
  virando 3,7 MB.

A medição de saturação e média RGB continua no relatório do script, agora
como **leitura** e não como alvo: serve para ver o que o autor entregou. No
passe atual, saturação média de **0,306 a 0,495** entre as dez, com a Carta
Régia e o mapa no alto da faixa e a capa e o Rio embaixo — variação
deliberada, e é assim que fica.

Quem decodifica PNG, dá acesso aos pixels e codifica WebP é o **Chromium**:
nesta máquina não há ImageMagick, Pillow nem ffmpeg, e o `pip` não alcança a
rede. O script está no repositório como **registro do método**, não como
passo de build — a saída já está versionada em `abertura/`. Para refazer, os
PNG originais (10 arquivos, ~28 MB, com o autor) têm de estar numa pasta
servida por HTTP; canvas não lê pixel de `file://`.

Quatro decisões que não são óbvias:

- **Autoplay de som não existe.** Nenhum navegador deixa a página começar
  a tocar sem gesto do visitante, e dentro de um artifact publicado a
  página ainda roda num iframe, onde a regra é mais dura. A abertura
  **tenta**, e se o navegador recusar ela **não insiste nem trava**:
  mostra o botão de som riscado e liga no primeiro clique ou tecla que
  vier, em qualquer lugar da tela. A apresentação roda igual, com ou sem
  música. Medido: no Chromium com a política padrão, `audio.play()` é
  recusado na entrada e a música entra no primeiro clique.
- **As imagens entram em fila.** São ~3,8 MB somados. Carrega-se a
  primeira, depois a segunda, e daí cada avanço puxa a de duas adiante —
  carregar as dez de uma vez atrasaria justamente a que o jogador está
  esperando.
- **A deriva (`.andando`) só sai da prancha DEPOIS do crossfade.** Tirar
  o `transform` junto com o `.atual` devolveria a escala a 1 de um quadro
  para o outro, e o corte apareceria no meio do fade.
- **A legenda fica DENTRO do palco, sobreposta.** No fluxo, ela empurrava
  a altura do palco a cada prancha e a arte mudava de tamanho entre uma e
  outra — medido em 845 → 776 → 802 px. A faixa escura atravessa a tela
  inteira e é o texto, num `span`, que tem largura de leitura; com
  `max-width` na própria faixa as bordas do degradê viravam um retângulo
  no meio da imagem.

**O texto das pranchas está desenhado na imagem, em português.** Não há
como traduzir um pixel. Então: em inglês, um resumo fiel de cada prancha
entra como legenda na faixa de baixo — resumo, não tradução palavra por
palavra da arte. Em português a legenda fica escondida (seria repetir o
que já está ali), com **uma exceção**: tela de até 760 px. A arte é 16:9 e
o painel de texto ocupa menos de um terço da largura dela; num celular em
pé isso vira letra de 7 px. Aí a legenda aparece nos dois idiomas.

O fundo é uma cópia desfocada da própria prancha, ampliada até cobrir:
preenche as tarjas que sobram quando a tela não é 16:9, sem cortar nada
da arte. Dois elementos em revezamento, para a troca acompanhar o mesmo
crossfade.

### A janela 16:9

As pranchas não ocupam mais o palco inteiro: elas moram numa **janela de
proporção fixa**, com borda de latão sobre `#120c05`, e o desfoque de fundo
fica atrás dela, cobrindo o resto da tela. O motivo é resolução. Antes, a
arte era esticada até a altura disponível — num monitor de 2560 px as
pranchas de 1664 px de largura apareciam ampliadas **1,54×**, e a 1920 px,
**1,15×**. Ampliar um WebP não inventa detalhe nenhum; só borra o que já
existe. Com a janela, a ampliação medida é **1,005×** nos dois casos: a arte
é mostrada praticamente no tamanho em que foi codificada.

Três coisas sustentam isso, e nenhuma é óbvia:

- **A proporção vem da imagem, não do CSS.** Quando a primeira prancha
  carrega, `medirNativa()` lê `naturalWidth`/`naturalHeight` e grava
  `--abertura-nativa` e `--abertura-proporcao` na raiz. Se o autor entregar
  a série noutra resolução (2048×1152, por exemplo), a janela acompanha
  sozinha, sem ninguém editar folha de estilo. Os valores no CSS são só
  reserva, para o quadro antes do `load`.
- **São três tetos, e o terceiro existe por um bug medido.** A largura é
  `min(100%, var(--abertura-nativa), calc(100cqh * var(--abertura-proporcao)))`.
  Só com os dois primeiros, `max-height: 100%` ganhava de `aspect-ratio` em
  tela baixa: a 1280×720 a janela saía 1248×633, proporção **1,971** em vez
  de 1,778, e a arte deformava. O terceiro teto converte a altura disponível
  em largura antes de o navegador ter de escolher, e para isso o palco
  precisa de `container-type: size` — `100cqh` é altura de container, não de
  viewport, que aqui inclui a barra de baixo.
- **Abaixo de 620 px a borda some.** Num celular em pé a janela 16:9 já é
  uma faixa fina no meio da tela; emoldurá-la com 2 px de latão e sombra
  gasta pixels de arte e faz a faixa parecer menor ainda. Nessa largura o
  palco perde o `padding` e a janela perde borda e sombra.

Medido em cinco telas, com as pranchas de 1664×936:

| tela | janela | proporção | ampliação |
| --- | --- | --- | --- |
| 2560×1440 | 1664×936 | 1,778 | 1,005 |
| 1920×1080 | 1664×936 | 1,778 | 1,005 |
| 1440×900 | 1400×788 | 1,778 | 0,846 |
| 1280×720 | 1126×633 | 1,778 | 0,68 |
| 390×844 | 390×219 | 1,778 | 0,236 |

A legenda entrou na janela junto com as pranchas — ela é legenda **da
imagem**, e fora da moldura ficaria flutuando na tarja desfocada. O
desfoque de fundo ficou de fora, no palco, que é onde ele tem de cobrir.

**O tamanho ideal de entrega é 2048×1152.** É o que os monitores de 1440p
pedem sem sobrar, e a janela nunca amplia acima do nativo: com 1664×936 as
telas grandes já mostram a arte 1:1, mas param aí. Acima de 2048 o ganho
some e o peso do arquivo não.

**Quando aparece:** uma vez por navegador
(`localStorage['guarapuava.abertura.vista']`), e depois disso pelo botão
"Ver a abertura" no hub. `?abertura=1` força, `?abertura=0` pula — é assim
que se testa sem limpar o storage. Esc pula, seta direita / espaço avança,
seta esquerda volta, clique avança, e os pontos vão direto a uma prancha.
Com `prefers-reduced-motion` a deriva some e o fade encurta para 350 ms.

### A trilha do jogo

São **duas músicas**, e cada uma tem o seu lugar:

| | arquivo | onde toca | volume |
| --- | --- | --- | --- |
| abertura | `som/abertura.mp3` | só nas dez pranchas | 0,55 |
| partida | `som/jogo.mp3` | índice e as seis cenas | **0,16** |

`som/jogo.mp3` é o laço de ação que abria o jogo antes (76,8 s, estéreo
44,1 kHz a 96 kbps, convertido do WAV de 24 bits que pesava 20 MB). Ele
desceu para o fundo: `src/shared/trilha.js` o toca **baixo** durante a
partida inteira. Quatro decisões que não são óbvias:

- **Baixo de verdade.** `VOLUME` é 0,16, não 0,5 "baixinho". Música de fundo
  que disputa atenção com o texto histórico atrapalha a leitura, e numa cena
  de batalha ela some sob o próprio jogo. O número existe para ser mexido
  num lugar só.
- **A abertura tem preferência.** Enquanto as pranchas estão na tela a
  trilha do jogo fica calada — as duas juntas seriam barulho. A marca é a
  classe `com-abertura` que a abertura já põe no `<html>`, então os dois
  módulos não precisam combinar nada entre si; quando ela sai, a abertura
  chama `trilha.retomar()`.
- **Uma preferência só, entre páginas.** Nos arquivos separados cada cena é
  uma página nova, e sem `localStorage['guarapuava.trilha.mudo']` quem
  desligasse a música a ouviria voltar na cena seguinte.
- **O botão ♪ é recolocado a cada tela.** Na página única o roteador troca
  o conteúdo de `#app` inteiro, e o seletor de idioma — a casa do botão —
  mora lá dentro. Sem `garantirBotao()` o botão existia no índice e sumia na
  primeira cena, com a música tocando sem jeito de desligar. O `<audio>` não
  tem esse problema: fica no `<body>`, fora do `#app`, e é isso que faz a
  trilha atravessar as cenas sem recomeçar.

O caminho dos arquivos é resolvido pelo próprio endereço da página: as cenas
de desenvolvimento vivem em `cenas/`, um nível abaixo, e tudo o mais (o
índice, o `dist/`, o artifact) está ao lado de `som/`.

**No alvo de artifact, a abertura NÃO entra embutida.** São ~4,6 MB de
pranchas e trilha; em base64 dentro do HTML virariam ~6,2 MB de página, e
a página inteira teria de baixar antes de o jogo abrir. Ficam como
arquivos ao lado, em caminho relativo (`abertura/...`, `som/...`), que é o
que tanto um artifact publicado (arquivos de apoio) quanto um `dist/` aberto
direto do disco enxergam — os dois scripts de build copiam as pastas.

## 8. O núcleo de simulação em Java (`sim-java/`)

**O jogo continua sendo o HTML+Phaser.** Este módulo é outra coisa, e por
duas razões declaradas: medir o equilíbrio em lote, e ser o núcleo do
futuro porte para desktop. A segunda razão é o que decide o desenho — ele é
escrito como núcleo de jogo, não como script de análise.

O que motivou: em toda a história deste projeto os números de balanceamento
foram ajustados a partir de uma ou duas corridas no navegador, e **nenhuma
batalha completa jamais havia sido rodada até o fim**. A primeira que rodou
— pelo harness headless, dirigindo `scene.update()` em laço com o desenho
desligado — deu derrota com 0 contra 19 jogando de colonial sem dar ordem
nenhuma, a 31× o tempo real. Ninguém sabia disso.

### Por que Java, e não extrair o núcleo em JS

A alternativa considerada era extrair `src/shared/simulacao.js` puro e rodar
o medidor sobre ele: uma cópia só dos números, combate real, sem linguagem
nova. Ela é melhor **para equilíbrio**, e foi dita como tal. O que decidiu
pelo Java foi o porte para desktop: aí a reescrita é o objetivo, não o
custo.

O que **não** se fez, e o motivo importa para quem reabrir isto: **Java
dentro do jogo**. O guia manda scripts clássicos que abram por `file://`
sem build step, e o jogo é publicado como página estática sem servidor.
Serviço HTTP mataria as duas formas de distribuir; WebAssembly encosta no
bloqueio de `fetch` em `file://` e exigiria embutir em base64 com build
step; e TeaVM emitindo JS puro funcionaria, mas o jogo passaria a rodar
JavaScript **gerado por máquina** — e este projeto é, em boa medida, um
texto: 5 mil linhas comentadas explicando cada número, e este guia. Trocar a
fonte lida por saída de transpilador custa exatamente o que o projeto mais
protege.

### O guarda-corpo contra a segunda cópia dos números

Este motor **copia** os números do jogo, e cópia de número é a coisa que
mais apodrece num projeto: alguém mexe num lado, esquece o outro, e daí em
diante as medições descrevem um jogo que não existe.

`EspelhamentoTest` lê `cenas/06-batalha-atalaia.html` e compara valor por
valor: as 14 constantes escalares, os objetos `RESERVA` / `ALDEIA_INICIAL` /
`ALDEIA`, os cinco atributos dos **16** tipos de unidade, as receitas de
`FORMACAO` prédio por prédio **e na ordem** (a ordem decide qual botão é o
`formar-0` no rodapé), as três fórmulas de estoque inicial de `heranca()`,
os efetivos e as três dificuldades.

**Verificado que ele pega:** alterando `RACAO` de 0,000024 para 0,000030 e o
arqueiro de 65 para 70 de alimento, o build quebrou apontando os dois, com o
valor de cada lado —
`RACAO: JS=3.0E-5 Java=2.4E-5` e
`oca-grande: JS=[...arqueiro/70/30/12000] Java=[...arqueiro/65/30/12000]`.

O que ele **não** cobre: a geometria do mapa (dezenas de coordenadas
derivadas umas das outras — espelhá-las por leitura de texto daria um teste
frágil) e o **comportamento**. Ele garante que os números não divergem, não
que os modelos concordam; a segunda garantia é do harness que roda o próprio
jogo, e é por isso que os dois existem.

### Três decisões de motor que não são óbvias

- **Passo de tempo FIXO** (60 por segundo). O jogo recebe o `delta` variável
  do navegador; aqui não, porque com passo variável a mesma semente dá
  batalhas diferentes em máquinas diferentes — e aí não há lote reproduzível
  hoje nem replay no desktop depois. Um renderer a 60 ou a 144 quadros
  acumula o tempo e chama `passo()` o número inteiro de vezes que couber.
- **A semente é obrigatória** em `Config`. Resultado que não se repete não
  serve para comparar antes e depois de uma mudança.
- **O passo não congela depois do desfecho.** A primeira versão retornava
  sem fazer nada quando o desfecho já estava decidido, e isso é armadilha:
  qualquer chamador que rodasse `while (decorridoS() < limite)` entrava em
  laço infinito porque o tempo parava de andar — e foi assim que o relatório
  do relógio da fome travou. Agora ele registra o desfecho e segue; quem
  quer parar usa `rodarAte()`.

E uma de honestidade: `desfecho()` diz **quem acabou**, não quem venceu.
Sem combate modelado, dizer "vitória" seria inventar um resultado que o
motor não calculou.

### O que a fatia 1 já mostrou

**A ração bate exatamente.** 51 bocas, 1,224 por segundo medido contra
1,224 previsto, erro de 3·10⁻¹³ — e é o mesmo número cronometrado no
Chromium, no jogo rodando.

**No fácil a fome chega mais cedo, e mata mais.** Sem ninguém colher:

| dificuldade | paiol seca | 1º morto | mortos em 60 s de fome |
| --- | --- | --- | --- |
| fácil | 143,7 s | 183,7 s | **41** |
| médio | 163,4 s | 203,4 s | 37 |
| difícil | 189,4 s | 229,4 s | 33 |

O motivo é que o fator de dificuldade multiplica os combatentes **do
jogador**: no fácil são +7 bocas, e mais bocas comem mais rápido. **O ajuste
que dá vantagem em combate cobra no relógio da despensa**, e ninguém havia
notado essa interação. A coluna kaingang seca aos 138,9 s nas três, porque a
dificuldade só mexe no lado do jogador.

**E uma coisa que NÃO era conclusão sobre o jogo:** na fatia 1, sem coleta
modelada, a aldeia acabava antes do fortim (colapsava perto dos 199 s). Ela
guarda 170 contra as 200 do paiol e a gente dela é mais frágil — 40 de vida
no índio de mãos e 60 no arqueiro, contra 60 do soldado e 100 do dragão.
Ficou registrado por escrito que era **artefato da fatia que faltava**, não
desequilíbrio do jogo, porque no jogo os coletores da aldeia procuram serviço
sozinhos.

### O que a fatia 2 mostrou: o aviso estava certo

**A previsão se confirmou.** Modelada a coleta, a aldeia passou a se
sustentar — zero mortos de fome em 900 s —, e quem passa fome é o **fortim do
jogador**, que espera ordem para mandar alguém ao serviço.
`BatalhaTest.assimetriaEhArtefato` continua no lugar, agora **invertido**, e
fica assim de propósito: é a prova de que o aviso estava certo, e do que um
teste bem escrito faz quando o modelo cresce.

É o argumento inteiro a favor de escrever o aviso em vez de só corrigir o
número. Um teste que apenas fixasse "a aldeia colapsa aos 199 s" teria sido
apagado na fatia seguinte sem deixar rastro; um que diz *por que* aquilo é
artefato vira, na fatia seguinte, a confirmação da hipótese.

### Fatia 2 de N

**De pé — fatia 1, a economia:** ração e fome nos dois lados, despensas
independentes, queima das fogueiras, formação de gente (pagamento na entrada,
cancelamento com devolução, um de cada vez, porta que gira), efetivo inicial
com o fator de dificuldade só no lado do jogador, e o ritmo no passo de
tempo.

**De pé — fatia 2, a coleta:** as frentes semeadas no mapa nos dois lados, a
viagem até a frente e a volta com a carga, a escolha por urgência contra a
reserva, a frente que esgota (e quem estava nela procurando outra), e o
**portão como condição de alcance** — fechado, o fortim só chega às duas
roças de dentro da paliçada.

**Falta:** colisão e desvio de obstáculo, combate, paliçada como barreira de
tiro, névoa, ondas do assalto, catequese e cura.

## 8b. Divergências de fonte, e pesquisa que ainda não virou mecânica

### D18 — a data do ataque: 28 ou 29 de agosto de 1810

Marcondes (1998) situa o ataque em **28/08/1810**, às 4h, com duração de mais
de seis horas, respondido com **2 canhões e 36 fuzis**.

A **data canônica do projeto continua 29/08/1810**, que é a do ofício da
Junta — documento contemporâneo, contra uma obra de 1998. A versão de
Marcondes fica registrada como **tradição local concorrente**, não como erro
e não como substituta: as duas convivem aqui pelo mesmo critério que rege as
três etimologias de "Guarapuava".

O que **não** muda com a divergência é o desfecho: o fortim resistiu, e isso
é o que a cena 06 declara no fecho, com ou sem a data em disputa.

### Ferro, armas e munição — a pesquisa por trás do canhão

Três achados que explicam por que a **munição do canhão é contada e não se
repõe** (`CANHAO_TIROS`), e por que o metal, se um dia virar recurso, será um
recurso que **se conserva e não se produz**:

- **O Brasil de 1810 praticamente não produzia ferro.** As tentativas em
  Araçoiaba (Sorocaba) fracassaram desde 1598. Naquele mesmo ano a Coroa
  criou três fábricas reais — Ipanema, Morro do Pilar, Patriótica —, e
  **Ipanema nunca passou de 30 t/ano**. O ferro da expedição vinha já
  trabalhado, importado, e era **reforjado** nas ferrarias de São Felipe e do
  Atalaia.
- **Armas de pederneira eram artesanais**, com peças não intercambiáveis —
  cano, fecho e coronha, cada um de um ofício. A principal oficina da colônia
  era a **Fábrica de Armas da Fortaleza da Conceição** (Rio, 1765), ampliada
  depois de 1808; o grosso vinha de **Portugal e da Inglaterra**, aliada na
  guerra contra Napoleão.
- **Não havia trem no recorte do jogo.** A ferrovia Curitiba–Paranaguá é de
  1885, e o trem só chegou a Guarapuava em **1954**. Fica registrado como
  guarda contra anacronismo, não como mecânica.

**O que virou mecânica até agora:** só a munição contada do canhão. O metal
como recurso, a pederneira/pólvora/chumbo como consumíveis e o espingardeiro
como especialista raro **continuam sendo pesquisa, não código** — estão aqui
para quem for mexer na economia saber que o desenho já tem lastro.

## 8c. A Fase 1 da campanha, e o que ela trouxe para dentro do código

A cena `cenas/11-trajeto-curitiba-sao-felipe.html` é a primeira fase de
campanha construída. O desenho, os números e as hipóteses derrubadas estão em
`docs/FASES-DA-CAMPANHA.md`, seção 14; aqui ficam só as regras que passam a
valer **para o resto do projeto**.

### O ferro não se produz

Nenhum mapa do jogo deve ganhar frente de ferro. O estoque é trazido e só
desce. Isso vem da pesquisa de HIST-16 e vale para as fases seguintes: se
alguma precisar de mais ferro do que há, a resposta é a remessa que chega de
fora, não uma mina. A regra é o que torna cada tecnologia uma escolha em vez
de uma compra repetível.

### A tecnologia é da PARTIDA e atravessa as FASES

As tecnologias moram no saco da campanha (`state.lerCampanha().tecnologias`),
que mora dentro da partida. Quem recomeça do zero perde o que conquistou —
mas enquanto a partida dura, o que foi comprado na Fase 1 vale na batalha.
É por isso que a batalha agora lê esse saco em `makeUnit`.

### Uma tecnologia que não faz nada é pior que não existir

As espadas prometiam efeito na batalha e não tinham nenhum: nenhuma linha da
batalha lia a campanha. Gastava ferro — que não volta — por nada. **Nenhuma
tecnologia entra na lista sem o efeito implementado e medido do outro lado.**

### O estado derrotado não apaga o que aconteceu

Vale na Fase 1 como vale na batalha: quando a expedição se dissolve, a tela
de fim diz, com todas as letras, que a partida acabou e que **o documentado
não muda** — o fortim erguido em 17 de junho de 1810, o ataque de 29 de
agosto repelido, a freguesia fundada em 9 de dezembro de 1819.

### A escala de intensidade é de três posições, e nenhuma pode dominar

Branda, firme, forçada. A primeira calibração tinha firme dominando as três
— mais rápida *e* sem custo —, o que não é uma decisão, é um botão. Quem
mexer nesses números confere, com a sonda, que **as três continuam tendo um
uso em que são a melhor**: branda para não perder degredado, firme para
fechar depressa, forçada só em rajada curta.

### O que anda vê pouco; quem foi olhar vê longe

Dois raios de revelação, não um. Enquanto valiam o mesmo, o vaivém das
entregas destapava o mapa sozinho e a névoa não cobrava nada de ninguém.
Qualquer fase nova com névoa herda essa separação.

## 9. Pendências conhecidas

- Rocha Loures como terceira perspectiva jogável na Decisão 4 (o documento
  de design original tinha três papéis — Chagas Lima, Rocha Loures,
  Jykre/Katui — só os dois primeiros foram usados nas cenas 3–6, e Loures
  nunca virou uma leitura própria).
- Estrutura exata do cocar Kaingang, além da paleta de cores — não
  confirmada.
- **Citações entre aspas ainda não resolvidas.** A regra da seção 3 manda
  parafrasear citação que não tenha sido conferida palavra por palavra, e
  quatro trechos entre aspas seguem no texto: "elevação de 40 palmos sobre
  quatro esteios" e "Vieram os índios reconhecer as armas" (cena 02), "ao
  sul de Atalaia, à distância de uma légua e meia" (cena 04) e
  "semi-bárbaros" (cena 05). Se foram conferidas na fonte, vale registrar
  isso aqui; se não, vale parafrasear. Na tradução, essas frases ficam no
  original em português entre aspas, com a versão inglesa ao lado — que é a
  prática correta de citação e não inventa uma versão inglesa como se fosse
  a fonte.
- Forma exata da oca — desenhada a partir da descrição geral de habitação
  Kaingang, sem fonte que confirme a construção em Guarapuava em 1810. A
  **oca-grande** herda a mesma pendência e acrescenta uma: a casa comunal
  comprida foi desenhada como leitura de jogo (um centro de vida tem de ser
  achado no meio da aldeia sem rótulo), não a partir de fonte sobre casa
  comunal Kaingang em 1810.
- **Casa do Comando e quartel são nomes de função, não de edifício
  documentado.** O fortim tinha comandante e tropa paga; que houvesse uma
  casa do comandante e um alojamento próprios, e onde ficavam no pátio, é
  suposição de jogo. O custo em alimento e madeira de cada tipo de gente é
  balanceamento, não fonte — inclusive os **140 de alimento do miliciano**.
  Que a Casa do Comando *arme morador* tem lastro no que este guia reúne (os
  milicianos são moradores armados, e o briefing conta ~70 agregados); que
  isso se faça de uma casa, num prazo de 16 s e por esse preço, é mecânica.
- O passo de **`0.092`** de quem coleta na aldeia é decisão de jogo: a
  planilha dá `0.077` ao índio de mãos, e esse número continua valendo para
  a coluna de assalto. A ideia de que quem vive ali anda mais depressa no
  mato em volta é plausível e não é fonte.
- ~~O lobo-guará como caça não está documentado.~~ **Resolvido:** Marcondes
  (1998) documenta a caça pela carne e o uso da pele para dormir (p. 39 e
  45), e os Guarani caçando o guará na Serra do Capivaruçu (p. 20). Ver *A
  fonte, e o ponto em que o projeto a contraria*, na seção 6. Seguem sendo
  mecânica, e não fonte: os **300 de alimento** e o bicho **parar em vez de
  fugir** (o jogo não tem perseguição).
- **A pele do lobo-guará ainda não existe no jogo.** A fonte a documenta como
  item de dormir, e ela caberia como recurso ou item de acampamento — hoje o
  lobo rende só alimento. É funcionalidade não feita, não pendência de fonte.
- A **ração** (`RACAO`) e o dano de **fome** (`FOME_DANO`) são números de
  jogo. Que uma guarnição de fronteira dependesse do que se colhia e caçava
  em volta tem lastro no que este guia já reúne; a taxa não tem.
- O texto histórico em inglês das seis cenas merece a revisão do autor: é
  tradução minha de conteúdo pesquisado em português.
- Os efetivos da seção 6 precisam de citação de fonte, número por número.
- As pranchas da abertura só existem em português, com o texto dentro da
  imagem. O inglês tem o resumo na legenda, não a arte traduzida.
- A prancha da Carta Régia **parafraseia** em vez de citar — "declara guerra
  aos 'bárbaros índios'" —, o que resolve a pendência de citação que a versão
  em sépia tinha. As aspas que sobram ali são de `bárbaros índios`, termo da
  fonte, não de um período transcrito.
