# As fases da campanha (1808–1810)

Transcrição das notas manuscritas de **25/09/2026** do autor do projeto, com
as correções que ele fez depois. Este documento é a **fonte do desenho** das
fases 1 a 4; a fase 5 já está construída e mora na cena 06.

**Como ler as marcas:** trechos entre `«»` são leitura **não confirmada** da
caligrafia. Eles ficam marcados até o autor confirmar, pela mesma razão que
uma citação não conferida vira paráfrase no guia de estilo: um topônimo
inventado por leitura errada entraria no jogo como se fosse fonte.

---

## Fase 1 — Trajeto Curitiba → São Felipe

**Ponto de partida:** «300» homens saem de Curitiba, mais uma remessa de
degredados.

**Objetivos (construir):**

- roças
- capela
- 2 armazéns
- quartéis
- ferraria → ferraduras
- casas de farinha
- monjolos
- açude

**Desafios:**

- **Degredados puxados à força** — muito trabalho forçado e pouca comida,
  com risco de **revolta**.
- **Exploratório:** encontrar recurso.
- **«Caminho de Botelho»** (ruínas).

**Tecnologia — ferraria:**

| | efeito |
| --- | --- |
| ① ferraduras | velocidade (cavalos) |
| ② espadas | letalidade |

---

## Fase 2 — Trajeto São Felipe → Linhares

> **Correção do autor:** o *Quartel Nova Esperança* aparecia riscado aqui. Ele
> **não** é objetivo desta fase — é da **Fase 3**.

**Objetivos:**

- roça em São Miguel
- construir estrada entre São Felipe e **Linhares**
- construir pontes e aterros
- ponte sobre o **rio Cupim**
- erguer o povoado de **Linhares** à margem do rio

> **O lugar e o rio chamavam-se Cupim**; Linhares é o nome que ficou. Na tela
> vale Linhares — e isso não é escolha de desenho: **é o que está escrito na
> prancha que serve de mapa da campanha**. Um rótulo diferente aqui faria a
> lista de fases divergir da carta que o jogador tem na frente. **O Cupim
> sobrevive no nome do rio**, onde informa sem confundir.

**Desafios:**

- construir trilhas, com **duas opções**: «caminho curto» × «caminho
  abandonado»
- recursos para construir as pontes

**Tecnologia:**

| | efeito |
| --- | --- |
| ferraria ① serras | + madeira |
| carpintaria ② vigas | + pontes |

---

## Fase 3 — Trajeto Linhares → Atalaia

**Objetivos:**

- **construção do quartel "Nova Esperança"** (movido da Fase 2)
- subir a serra para alcançar os campos
- levar 300 pessoas
- chegada aos campos

**Escolhas que acontecem aqui:**

- **1 — A Roça da Esperança** (cena `01-roca-esperanca.html`)
- **«5» — Onde Ficar** (cena `04-onde-ficar.html`) — *ver pendência P1*

**Desafios:**

- **sobrevivência** → subir a serra
- **logística** → levar tudo e correr o risco de perder tudo
- **estratégia** → levar diante / depois chega reforço e suprimentos

**Tecnologia:** ferraria ① carroças → transporte de suprimentos

---

## Fase 4 — Construir o fortim

**Objetivos (construir):** capela · quartéis · armazém · paiol · ferraria

**Tecnologia:**

| | efeito |
| --- | --- |
| paiol ③ munições | upgrade → + letalidade |
| ferraria ① armas | upgrade → + letalidade |
| ferraria ② espada | + letalidade |

**Escolhas que acontecem aqui:**

- **2 — Primeiro Encontro** (cena `02-primeiro-encontro.html`)
- **3 — A Ordem do Padre** (cena `03-ordem-do-padre.html`)

---

## Fase 5 — A batalha

**Objetivo:** proteger o fortim. **Escolha:** com quem se alinhar (cena
`05-com-quem-se-alinhar.html`). A nota marca **"fase construída"**, e está:
é a cena `06-batalha-atalaia.html`.

---

## O que isto significa para o jogo que existe hoje

As seis telas atuais são **cinco cenas de decisão** (texto e arte, uma
escolha cada) e **uma batalha em tempo real**. As fases 1 a 4 pedem um
**terceiro tipo de tela**, que o projeto ainda não tem: gestão e trajeto —
construir, transportar, escolher rota, subir serra.

As cinco decisões não somem: elas passam a **acontecer dentro das fases**,
como a nota distribui — 1 e 4 na Fase 3, 2 e 3 na Fase 4, 5 na Fase 5.

A Fase 4 é a que mais reaproveita o que já está pronto e medido: o motor de
construção, a economia de madeira e alimento e os prédios já existem na cena
06, e ela desemboca direto na batalha.

---

## Pendências desta leitura

- ~~P1 — o número da escolha "Onde Ficar".~~ **Resolvido (01/10/2026).** O
  autor confirmou: é **5** mesmo, e o número é o da **decisão**, não o do
  arquivo. "Onde Ficar" é a decisão 5 e mora em `04-onde-ficar.html`. Os dois
  sistemas de numeração convivem sem conflito porque **o mapa não exibe
  número nenhum** — ele nomeia as etapas. A distribuição confirmada é:

  | fase | decisões |
  | --- | --- |
  | 3 | **1** A Roça da Esperança · **5** Onde Ficar |
  | 4 | **2** O Primeiro Encontro · **3** A Ordem do Padre |
  | 5 | **uma só:** Com Quem se Alinhar — e iniciar a batalha |

  É exatamente o que `campanha.js` já implementa (`F3: ['01','04']`,
  `F4: ['02','03']`, `F5: ['05','06']`), então não houve mudança de código;
  o painel do mapa passou a **listar as decisões de cada fase pelo nome**,
  que é o que faltava para a distribuição ficar visível para quem joga.
- ~~P2 — dois topônimos da Fase 2.~~ **Resolvida (01/10/2026).**
  Era **Cupim**, não «Copim» — e **não é uma estrada: é uma localidade**, a
  que depois veio a chamar-se **Linhares**. A correção desfez um erro de
  desenho meu, não só de grafia: eu lia os dois últimos objetivos da fase
  como coisas separadas — uma estrada para um lado e um povoado para outro —
  quando são **o mesmo lugar**. A estrada sai de São Felipe e vai *até* ele;
  o que se ergue à margem do rio *é* ele. A Fase 2 tem **um destino só**.

  **O rio também se chamava Cupim**, o que resolve a outra metade: a ponte da
  fase é sobre o **rio Cupim**. A leitura «Imbituva» das notas fica como
  grafia não confirmada, e deixa de ser bloqueio — nenhum texto do jogo
  depende dela.

  **A regra de nomenclatura que daqui sai:** na tela vale **Linhares**,
  porque é o nome escrito na prancha que serve de mapa — a carta mandar no
  rótulo é o que impede a lista de fases de divergir do que o jogador vê.
  O Cupim sobrevive no nome do rio, onde informa sem confundir.
- **P3 — o efetivo que sai de Curitiba na Fase 1:** o algarismo está entre
  100 e 300. A Fase 3 fala em "levar 300 pessoas", e a composição da
  expedição em Marcondes (1998) soma 300, o que torna 300 coerente — mas a
  Fase 1 pode trazer outro número.
- **P4 — as duas opções de trilha da Fase 2** («caminho curto» × «caminho
  abandonado») são leitura incerta das duas setas da margem.


---

# O mapa da campanha, e o laço das fases de gestão

Desenho acordado com o autor em 01/10/2026. Nada disto está implementado
ainda; este é o contrato que a implementação vai seguir.

## 1. O mapa é a entrada do jogo

A abertura desemboca no mapa pelo gancho `aoTerminar` que `abertura.js` já
expõe, e o `index.html` **deixa de ser lista de cenas** para ser a carta da
campanha. Geografia **estilizada e fiel na topologia**: Curitiba a leste, a
serra no meio, os campos a oeste; sem coordenadas reais, porque não temos
fonte para a localização de São Felipe e de Linhares.

Três estados de traço, que é o que faz o mapa contar a história sem texto:

| estado | traço |
| --- | --- |
| por percorrer | fantasma, pontilhado |
| percorrido | cheio, em latão |
| atual | o marcador da expedição, na estação |

Ao lado, o painel das cinco fases com os objetivos, o estado de cada uma e o
botão **Iniciar** na fase corrente.

**O fluxo, como o autor o descreveu:** abertura → mapa com o trajeto por
percorrer → `Iniciar` → Fase 1 → objetivos cumpridos → deslocamento →
mensagem *"Trajeto Curitiba até São Felipe concluído"* → volta ao mapa, com o
trecho pintado e o marcador em São Felipe.

**As fases 1 e 2 aparecem declaradas como "a construir"** enquanto não
existirem. O mapa nunca mente sobre o que está pronto.

## 2. A máquina de progressão

Um módulo `src/shared/campanha.js` com a tabela das fases e três operações:
qual é a fase atual, concluir uma fase, ler o estado. A posição e os trechos
percorridos entram no `guarapuava.run.v1` que já existe — partidas salvas
hoje só ganham campos novos vazios.

A conclusão é uma só para as cinco fases: a última tela reporta pronto → o
mapa mostra a mensagem → pinta → move → grava.

## 3. O laço das fases de gestão

**colher → construir → (opcional) evoluir tecnologia → cumprir objetivos →
concluir**

Com duas pressões opostas, que é o que faz disto um jogo e não uma lista:

- **A tecnologia acelera.** Ferraduras deixam os cavalos mais rápidos;
  espadas aumentam a letalidade dos dragões. Ela **não é objetivo e não é
  obrigatória**.
- **O custo dela é coleta**, e coleta é trabalho. **Trabalho demais revolta.**

Toda tecnologia é, portanto, uma aposta: o tempo que ela economiza compensa o
trabalho que ela exige? Essa é a decisão da fase, e ela se repete a cada
construção.

### Tecnologias são permanentes e incrementais

Conquistada uma vez, a tecnologia **vale até o fim da campanha**. Construir
uma ferraria nova numa fase seguinte já a traz embutida. É isso que faz dela
estratégia de longo prazo e não compra avulsa — e é também o que torna o
investimento da Fase 1 legível quatro fases depois, na batalha.

> **Consequência registrada:** as tecnologias atravessam as fases, porque o
> efeito delas (letalidade do dragão) só existe na Fase 5.
>
> **Corrigido em 01/10/2026:** aqui estava escrito que os *estoques* **não**
> atravessam. A resposta do autor à P8 derrubou isso — a retaguarda é cadeia
> de suprimentos e a matéria-prima flui entre fases. Ver a seção 10.

### A escala de intensidade

O jogador controla **com que intensidade exige trabalho**, numa escala. É o
mesmo padrão do cursor de dificuldade que a cena 06 já usa — três posições
com marcas, não um botão por nível.

A intensidade sobe o ritmo de coleta **e** o descontentamento. Sem ela, nada
impediria mandar todo mundo trabalhar sempre.

### As duas populações, e as duas formas de perder gente

A expedição não é uma massa só, e o mesmo medidor não serve para as duas:

| | de onde vem | o que a faz sair |
| --- | --- | --- |
| **degredado** | remessa, puxado à força | trabalho forçado **somado a** pouca comida → revolta → **deserção** |
| **voluntário** | atraído por **direito de posse de terra** | promessa não honrada, ou má condução → vai embora |

O **direito de posse é uma terceira moeda**, ao lado de madeira e alimento, e
ela não compra coisas: compra **gente**. É historicamente o que povoou os
campos, e é o que dá ao jogador uma alavanca sobre o efetivo que não passa
por trabalho forçado.

**A deserção é definitiva.** Quem sai não volta.

### Derrota encerra a campanha

Não há "falhar a fase e tentar de novo": se a expedição se dissolver, **o
jogo termina**.

> **Isto exige o tratamento da regra central do projeto.** O desfecho
> documentado não muda com a escolha do jogador. Uma tela de fim por
> dissolução da expedição tem de fazer o que a cena 06 já faz no fecho: dizer
> **o que de fato aconteceu** — a expedição chegou, o fortim foi erguido, a
> freguesia foi fundada em 1819 —, deixando claro que o fim exibido é da
> partida, não da história.

### Tarefas exploratórias

Encontrar o caminho e os recursos é parte do trabalho da fase, não cenário.
Mecanicamente é a **névoa de guerra que já existe** na cena 06
(`exploredCells`, `revealAround`): o mapa da fase começa coberto, e mandar
gente explorar é gastar trabalho para descobrir onde estão as frentes — e,
na Fase 1, o «Caminho de Botelho».

## 4. O que isto reaproveita do motor da batalha

A fase de gestão é, mecanicamente, **o motor da cena 06 sem combate**:

| o que a fase precisa | o que já existe, medido |
| --- | --- |
| frentes de recurso no mapa | `TRABALHO`, `COLHEITA` (madeira, fruta, caça, pesca, pinhão) |
| gente que procura serviço sozinha | `procurarTrabalho`, com reserva e urgência |
| viagem até a frente e volta com a carga | `stepVillager` |
| construir prédios que custam recursos | `buildQuartel`, `buildOca`, `CUSTO_*` |
| exploração | `exploredCells`, `revealAround` |
| despensa, fome e HUD | `consumirAlimento` e os chips |

**O que é novo é curto:** a árvore de tecnologias, o descontentamento das
duas populações, a moeda de posse de terra e a lista de objetivos.

## 5. Invariantes que a implementação tem de sustentar

Critérios testáveis, no estilo que este projeto já usa para balanceamento:

1. **Toda fase é concluível sem nenhuma tecnologia** — só mais devagar. Se
   uma tecnologia virar obrigatória na prática, ela deixou de ser escolha.
2. **A tecnologia é mensuravelmente mais rápida.** Se não for, o custo dela
   não se paga e ela é ornamento.
3. **A intensidade máxima não é sempre a melhor escolha.** Se for, a escala
   não existe de fato.
4. **A campanha não trava.** Derrota encerra; mas chegar a um estado em que
   nem concluir nem perder é possível é defeito.

## 6. Ordem de construção

1. **O mapa, a máquina e as fases 3, 4 e 5 ligadas.** Entrega campanha
   jogável ponta a ponta, com 1 e 2 declaradas. Não depende de nenhuma
   decisão em aberto.
2. **Fase 4 como tela de gestão**, que é a que mais reaproveita o motor já
   medido e desemboca direto na batalha.
3. **Fases 1 e 2**, com trajeto, rota e carga.

## 7. Uma consequência: a campanha reordena as cenas

Hoje o jogo é linear, 01 → 06. Na campanha:

| fase | telas, na ordem nova |
| --- | --- |
| 3 | A Roça da Esperança (01) → **Onde Ficar (04)** |
| 4 | Primeiro Encontro (02) → A Ordem do Padre (03) |
| 5 | Com quem se alinhar (05) → A Batalha (06) |

**"Onde Ficar" passa a vir antes de "Primeiro Encontro"**, o que é coerente —
escolhe-se onde fixar o sítio, ergue-se o fortim, e o encontro acontece nele.
Mas é mudança de ordem narrativa: **o texto das cenas 02 e 04 precisa ser
relido** para ver se alguma pressupõe a ordem antiga.

## 8. Pendências abertas deste desenho

- **P5 — a numeração das decisões.** O `state.js` numera 1, 3, 4, 5, 6 para
  as cenas 01 a 05; as notas usam 1, 2, 3, 4/5. Os dois precisam concordar
  antes de o painel do mapa exibir número de decisão.
- **P6 — de onde vem o direito de posse.** A expedição carrega um número
  finito de concessões? Elas se renovam? O que exatamente o jogador gasta ao
  atrair um voluntário?
- **P7 — quantos degraus tem a escala de intensidade**, e o que cada um faz
  com o ritmo de coleta e com o descontentamento.
- **P8 — o que acontece com os prédios e as roças deixados para trás.** A
  expedição parte de São Felipe para Linhares: o que foi construído some do
  jogo, ou volta a aparecer de alguma forma?


---

# 9. O propósito do jogo, e o que ele exige do desenho

**A ideia da campanha é estimular o jogador a passar de fase para saber os
fatos históricos, revelados fase a fase — independente do desfecho e do lado
que ele estiver defendendo.** (Autor, 01/10/2026.)

Isto não é uma nota de intenção: é o critério que decide várias coisas
abaixo, e é a razão de a parte de gestão existir. **O que faz o jogador
atravessar a coleta e a construção é o fato seguinte.**

## 9.1 A revelação precisa de ritmo, não de despejo

Se os fatos vierem todos no fim da fase, o meio da fase não tem puxão. O
desenho é **um fato por conjunto de objetivos cumpridos**: ergueu a ferraria,
soube por que o ferro era coisa importada e reforjada; abriu o caminho, soube
quem eram os degredados que o abriram.

Isto vira **critério de aceitação de fase**: uma fase que não revela nada não
está pronta, por mais que a mecânica funcione.

## 9.2 O conflito com a derrota terminal, e como ele se resolve

"Independente do desfecho" bate de frente com "derrota encerra a campanha":
quem perde na Fase 1 não aprenderia quase nada, que é o avesso do propósito.

Duas medidas, que se somam:

1. **O acervo é permanente.** Os fatos revelados ficam guardados e **não se
   perdem ao recomeçar**. Perder a campanha custa a campanha, não o que já se
   descobriu. (Chave separada da partida no `localStorage` — a partida se
   apaga, o acervo não.)
2. **A derrota ainda entrega os fatos daquela fase** antes da tela de fim.

Com isso a regra central do projeto fica inteira: **o desfecho documentado não
muda com a escolha do jogador, e o acesso ao que está documentado também
não.**

## 9.3 O mapa é o acervo

Consequência direta: o mapa **deixa de ser só um medidor de progresso**. Ele é
onde o que se aprendeu fica — cada estação percorrida guarda os fatos que
aquela etapa revelou, e eles continuam acessíveis depois. É a função que o
hub atual não tem e que o mapa herda.

## 9.4 O lastro que cada fase já tem

Levantamento preliminar, a confirmar contra as fontes antes de virar texto de
jogo:

| fase | fatos que ela pode revelar |
| --- | --- |
| 1 | os degredados e a remessa; o trabalho forçado; o ferro importado e reforjado, porque o Brasil de 1810 quase não o produzia |
| 2 | a estrada, as pontes e os aterros; Linhares erguida à margem do rio |
| 3 | os 72 dias entre a fundação e o ataque; a subida da serra; as 300 pessoas; **Coranbang-rê**, o nome Kaingang do território |
| 4 | o fortim erguido em 17/06/1810; a capela; o primeiro oratório, de taipa, erguido pelas pessoas escravizadas |
| 5 | o ataque de 29/08/1810 e o fortim que resistiu; a freguesia fundada em 09/12/1819; o Aldeamento do Atalaia destruído em 1825 |

**Jogando de kaingang os fatos são os mesmos.** A cena 06 já trata assim o seu
próprio fecho, e a campanha estende a regra: o lado escolhido muda a partida,
não o que está documentado.

## 9.5 Pendência nova

- **P9 — o acervo persiste entre partidas?** O desenho acima assume que sim, e
  que ele vive numa chave própria do `localStorage`, separada de
  `guarapuava.run.v1`, para "Recomeçar a partida" não apagar o que o jogador
  já descobriu. Falta o autor confirmar.


---

# 10. As quatro respostas que fecham P5 a P8

Respostas do autor em 01/10/2026. Duas delas mudam o que já estava escrito.

## 10.1 P8 — a retaguarda é cadeia de suprimentos

**O que fica para trás não some: vira retaguarda.** Quanto mais estruturado o
jogador deixar um ponto, mais insumo chega até o fim. A matéria-prima é
**transportada entre fases: ferro, comida, madeira**.

Isto **inverte** o que a seção 3 dizia sobre os estoques não atravessarem, e a
inversão é para melhor: ela dá sentido a construir num lugar que você vai
abandonar. É também o que de fato aconteceu — São Felipe e Linhares existiram
como pontos de apoio no caminho para o Atalaia, não como destinos.

**O ferro entra como recurso**, e fecha com a pesquisa já registrada na seção
8b do guia de estilo: ferro não se produzia aqui, vinha de fora e era
reforjado. Um recurso que **se conserva e se transporta** é exatamente o que a
cadeia encena — e é coerente com a munição contada do canhão.

**Consequência de arquitetura:** as fases deixam de ser independentes. O que
foi construído continua rendendo depois que a expedição partiu, então o estado
da campanha guarda a **estrutura deixada em cada ponto**, não só "fase
concluída".

## 10.2 P7 — três intensidades, e a duração importa

| intensidade | coleta | descontentamento |
| --- | --- | --- |
| **baixa** | lenta | nenhuma reclamação, indefinidamente |
| **média** | média | reclamações **se se alongar muito** |
| **alta** | rápida | **revolta**, se não for por pouco tempo |

O descontentamento não depende só do nível: depende de **quanto tempo se fica
nele**. Baixa é sustentável para sempre; média tem prazo; alta é rajada. É
isso que faz da intensidade uma decisão repetida, e não um ajuste que se põe
no começo e esquece.

Mesmo padrão de controle do cursor de dificuldade que a cena 06 já usa: três
posições com marcas.

## 10.3 P6 — a posse não é moeda, é promessa com prazo

Correção do que estava escrito: **o direito de posse não se gasta.** Ele é a
**motivação** do voluntário — a terra que ele vai receber no fim.

O que o desmotiva é **a demora em chegar lá**. Uma estratégia muito arrastada
gera reclamação, e aí o problema aparece também entre os voluntários.

## 10.4 A tensão central da campanha, que só aparece juntando P6 e P7

| | o que pressiona | em que escala |
| --- | --- | --- |
| **degredado** | a **intensidade** do trabalho | curto prazo — alta só em rajada |
| **voluntário** | a **demora** até o fim | longo prazo — a campanha inteira |

**Para agradar o voluntário é preciso ir rápido. Para ir rápido é preciso
subir a intensidade. Subir a intensidade revolta o degredado.**

É o mesmo botão puxado para os dois lados, e é o que transforma a parte de
gestão em estratégia em vez de espera. Registrado aqui porque nenhuma das
duas respostas, sozinha, mostra isso.

## 10.5 P5 — a sexta decisão virou a fase da batalha

A numeração do `state.js` (1, 3, 4, 5, 6) vem de um desenho antigo com seis
decisões. **A sexta virou a Fase 5**: escolher com quem se alinhar e lutar são
a mesma etapa, não duas.

**Encaminhamento:** o painel do mapa **não exibe número de decisão**. Ele
nomeia as etapas — *A Roça da Esperança*, *Onde Ficar* — e usa os ids das
cenas (`01`…`06`) internamente, que é o que o `state.js` já grava. Assim a
numeração antiga não precisa ser reconciliada para o mapa existir, e some da
interface em vez de ser remendada.

**Fica em aberto, menor:** a *decisão 2* do desenho antigo não tem cena
correspondente. Não bloqueia nada; é só uma lacuna na numeração que a
interface deixa de mostrar.

## 10.6 O que isto muda no plano de construção

A **etapa 1** (mapa e máquina) segue sem depender de nada disto.

A **etapa 2** cresce: a Fase 4 passa a precisar da cadeia de suprimentos
chegando de trás, do medidor de descontentamento das duas populações e da
escala de intensidade. Continua sendo a candidata certa — é onde o motor da
cena 06 mais se aproveita —, mas deixou de ser "a batalha sem combate".

**Pendência nova, P10:** se a matéria-prima flui entre fases, o fortim da
Fase 5 deixa de começar sempre com 210 de madeira. Isso **mexe no
balanceamento da batalha**, que foi medido com n=14 por condição. Antes de
ligar a cadeia à Fase 5, é preciso decidir se a batalha passa a aceitar
estoque inicial variável — e remedir.


---

# 11. O transporte entre fases, e por que a P10 era menor do que parecia

**Regra do autor (01/10/2026):** ferro, comida e madeira fluem entre fases,
**mas não na mesma quantidade**. Nem tudo é transportado. O que vale é a
relação: *pouco no fim da Fase 1 implica começar com menos na Fase 2; muito
implica começar melhor.*

Ou seja: o transporte é uma função **monotônica e com perda**, não um
carregamento de saldo.

## 11.1 A batalha já aceita estoque inicial variável

Isto estava na cena 06 desde antes da campanha existir, e resolve a P10 quase
sozinho. `heranca()` já lê o que as decisões anteriores deixaram:

| | fórmula | faixa | valor medido |
| --- | --- | --- | --- |
| madeira | `Math.round(60 + (100 − corte) × 3,0)` | **60 a 360** | **210**, o caso médio |
| alimento | `Math.round(suprimento × 4)` | variável | 200 |
| semente | `Math.max(4, 4 + suprimento / 6)` | variável | — |

**O 210 que balizou todas as medições é o meio de uma faixa que o jogo já
aceita**, não um valor fixo que a campanha vai quebrar.

## 11.2 O que isso muda na pendência P10

A P10 dizia que a cadeia de suprimentos obrigaria a remedir o balanceamento
inteiro. **Não obriga**, e por três razões:

1. A faixa **já existe** e o jogo já funciona nela por desenho.
2. O que a campanha faz é **alimentar o mesmo dial** com uma entrada nova — o
   que ficou estruturado na retaguarda — em vez de criar um caminho paralelo.
3. Como o transporte é **comprimido entre um piso e um teto**, uma campanha
   ruim não torna a batalha impossível e uma campanha excelente não a torna
   trivial. **O risco é limitado por construção.**

**O que ainda é preciso medir**, e é pouco: as **duas pontas** da faixa. Hoje
só o meio (210) tem n=14. Faltam o piso e o teto — duas condições, não
infinitas.

## 11.3 O princípio de desenho que daqui sai

> **O que vem de trás desloca o ponto de partida dentro de uma faixa
> conhecida; nunca cria uma faixa nova.**

Isso mantém de pé tudo o que já foi medido — a economia do quartel, o custo do
miliciano, os seis tiros do canhão —, porque todos eles foram medidos **no
meio da faixa**, que continua sendo o caso médio. A campanha mexe em onde a
partida começa, não nas regras que a partida segue.

O mesmo princípio vale para o alimento e para o ferro quando ele existir: cada
recurso transportado tem piso, teto e uma função que comprime o que veio de
trás entre os dois.

**P10 fica reduzida a:** definir piso e teto de cada recurso, e medir as duas
pontas. Deixa de ser risco de desenho e vira tarefa de calibração, do mesmo
tipo que a varredura da munição do canhão.


---

# 12. Nenhuma decisão sem consequência

**Regra do autor (01/10/2026):** as escolhas têm de influenciar a cadeia de
suprimentos, a estratégia e a revolta dos índios. **Tudo o que se decide tem
de ter consequência no jogo.**

## 12.1 O motor já existe, e está subaproveitado

`heranca()`, na cena 06, já lê as cinco decisões e produz **oito medidores**:

| medidor | origem |
| --- | --- |
| `suprimento` | Decisão 01 |
| `tensao` | o maior entre 01 e 03 |
| `confianca`, `informacao` | Decisão 02 |
| `autoridade`, `atrito` | Decisão 03 |
| `corte` | Decisão 04 |
| `unidade` | Decisão 05 |

E eles já pagam: estoque inicial de alimento, semente e madeira; alcance de
visão; firmeza da gente; força e atraso da coluna de assalto; chance de
catequese.

**O problema não é falta de máquina — é que tudo isso só paga na Fase 5.** As
decisões ficam guardadas quatro fases e descarregam de uma vez na batalha.

## 12.2 O que a campanha muda: os medidores passam a pagar cedo

Cada medidor ganha canal nas fases de gestão, além do que já tem na batalha:

| medidor | canal novo, nas fases 1 a 4 |
| --- | --- |
| `suprimento` | o que a retaguarda consegue empurrar adiante |
| `tensao` | quanto os degredados aguentam antes de reclamar |
| `autoridade` | eficácia da intensidade alta sem revolta imediata |
| `confianca` | disposição dos voluntários diante da demora |
| `informacao` | velocidade da exploração: achar caminho e frentes |
| `atrito`, `unidade` | **hostilidade kaingang** — risco na exploração e na cadeia |
| `corte` | o que de fato chega de um ponto ao seguinte |

A **revolta dos índios já tem canal na batalha** (`atrito` e `unidade`
engrossam ou afinam a coluna via `forcaAtaque`). O que falta é ela pesar
**antes**: numa expedição que avançou fazendo inimigos, explorar é mais
arriscado e a cadeia de suprimentos é mais frágil.

## 12.3 A consequência tem de ser legível

Consequência que o jogador não vê é consequência que não existe para ele. O
jogo **já resolve isso** na cena 06, com a lista "o que a partida trouxe" —
*"**X** de alimento já no paiol, do milho salvo na Decisão 1"*.

**Cada fase abre com a sua lista.** É o mesmo padrão, estendido: ao iniciar a
fase, o jogador lê o que as decisões anteriores lhe deram e lhe tiraram, com o
número e a origem.

## 12.4 O risco, e a disciplina que o contém

Oito medidores × cinco fases × vários sistemas é **explosão combinatória**: um
espaço grande demais para medir, e aí o balanceamento vira adivinhação. Duas
regras contêm isso, e a segunda é a mesma da seção 11:

1. **Um canal primário por medidor por fase.** Um medidor pode ter efeito
   secundário, mas não mais de um principal — senão nenhuma varredura isola o
   que mudou.
2. **Todo efeito passa por função limitada**, com piso e teto, e o caso médio
   (medidor em 50) é o que foi medido. *O que vem de trás desloca o ponto de
   partida dentro de uma faixa conhecida; nunca cria uma faixa nova.*

## 12.5 Dois invariantes novos

Somam-se aos quatro da seção 5:

5. **Toda decisão tem pelo menos um efeito mensurável** — se nenhuma varredura
   consegue distinguir ter escolhido A ou B, a decisão é ornamento.
6. **Todo efeito é visível ao jogador** em algum momento, pela lista de
   abertura de fase ou pelo próprio comportamento em tela.


---

# 13. O terreno: elevação, rios maiores e mata que exige picada

**Preocupação do autor (01/10/2026):** o terreno hoje é pequeno e plano.
Faltam elevações, rios maiores e mata densa que exija trabalho de picada e
abertura de estradas.

## 13.1 O que o terreno tem hoje, conferido no código

| | |
| --- | --- |
| mundo | **3400 × 2000** |
| rio | sinuoso, meia-largura **30**, atravessável só pelos **vaus** |
| lagoa | elipse, barra passagem |
| cenário | ~560 itens (araucária, pinheiro, frutífera, arbusto, pedra), com colisão e índice |
| **elevação do chão** | **não existe** |
| **custo de terreno no passo** | **não existe** — `const step = u.speed * dt`, uniforme |

**Correção de uma suposição minha:** o campo `h` que todo objeto de cenário
carrega é a **altura do objeto desenhado** (o tamanho da árvore, da pedra),
usada no desenho e na seleção. **Não é cota de terreno.** Não há gancho de
elevação pronto.

Em compensação, o passo de movimento está **num lugar só**. Custo de terreno
é mudança cirúrgica, não refatoração.

## 13.2 Os três pedidos encaixam em padrões que já existem

### Rios maiores, e a ponte como vau construído

O rio já é **barreira com travessia restrita a pontos** — é assim que os vaus
funcionam. Um rio maior é o mesmo sistema com `RIO_MEIA` maior e menos vaus.

E daí sai a mecânica da ponte sem inventar nada: **a ponte é um vau que o
jogador constrói.** O objetivo "ponte sobre o rio «Imbituva»" da Fase 2 vira
trabalho com custo em madeira que abre uma travessia nova — e o caminho mais
curto passa a existir porque alguém o construiu.

### Mata densa, picada e estrada

Mata densa é **custo de passagem alto**, não obstáculo intransponível. Abrir
**picada** é trabalho que baixa esse custo ao longo de uma linha,
permanentemente; **estrada** é a versão melhor da picada.

Isto dá corpo ao objetivo "construir estrada entre São Felipe e o Cupim" e às
"duas opções de trilha" da Fase 2: o caminho curto atravessa mata fechada e
exige picada; o caminho abandonado é mais longo mas já tem leito.

**E conversa com a cadeia de suprimentos:** estrada aberta é insumo que chega
mais depressa da retaguarda. O que se constrói continua rendendo depois que a
expedição passou — que é exatamente a regra da seção 10.

### Elevação

A malha mais barata é a que já existe: **a grade da névoa**, com células de
90px. Uma cota por célula dá três efeitos, todos em pontos únicos do código:

1. **Custo de subida** no passo (o tal lugar único).
2. **Deslocamento no desenho** — a projeção isométrica já ordena por
   profundidade (`x + y`), então subtrair a cota do `y` projetado é o
   bastante para o relevo aparecer.
3. **Visão** — quem está no alto enxerga mais longe, aumentando o raio em
   `revealAround`. Isso dá sentido tático à serra da Fase 3 sem regra nova.

## 13.3 O que NÃO mexer, e por quê

**O mapa da batalha fica como está.** Toda a calibração dos últimos dias — a
economia do quartel, o custo do miliciano, os seis tiros do canhão — foi
medida nele, com n=14 por condição. Pôr elevação e mata densa ali **invalida
tudo isso de uma vez.**

Então: **as novidades de terreno nascem nos mapas das fases de campanha.** Se
um dia a batalha também as receber, isso é uma decisão própria, com remedição
própria — e é barato adiar, porque as fases 1 a 3 são justamente as de
trajeto, que é onde relevo e mata fazem mais falta.

## 13.4 O que precisa ser medido antes de prometer

- **Desempenho.** Mapas maiores e mais cenário num jogo que já rodava a 37 fps
  antes da poda de névoa. O cenário é indexado e podado pela câmera, e a
  separação de unidades é O(n²) **em unidades, não em cenário** — então o
  custo deve escalar bem. Mas isso é hipótese, e o projeto tem sonda de fps
  para transformá-la em número.
- **Tamanho útil.** 3400 × 2000 é confortável para uma batalha em volta de um
  fortim de 470. Para uma fase de **trajeto**, provavelmente é pequeno mesmo:
  cada fase de campanha quer o seu mapa, mais comprido no eixo da marcha.

**P11:** medir fps com mapa ampliado e cenário denso antes de fixar o tamanho
das fases de trajeto.

---

# 14. A Fase 1 construída — `cenas/11-trajeto-curitiba-sao-felipe.html`

A primeira fase deixou de ser plano. O que segue é o que ela é, com os
números que a calibraram e com as hipóteses que a medição derrubou pelo
caminho — essas interessam mais que as que ficaram de pé.

## 14.1 O laço

Vinte e duas pessoas saem do acampamento: **catorze degredados e oito
voluntários**. Elas cortam madeira e colhem comida sozinhas, carregam até o
acampamento e voltam. O jogador não dá ordens a ninguém; o que ele decide é
outra coisa:

1. **quando construir cada uma das oito obras**, do estoque guardado;
2. **a intensidade do trabalho**, numa escala de três posições;
3. **para onde mandar explorar**, clicando no campo;
4. **se compra tecnologia**, e qual — o que custa ferro, que não se repõe.

A fase acaba quando as oito obras estão de pé. Acaba *mal* se todo mundo for
embora.

## 14.2 O ferro, e por que ele só desce

O estoque inicial traz **70 de ferro, e nenhuma frente de ferro existe no
mapa.** Isso não é um aperto de balanceamento: é a pesquisa registrada em
HIST-16. O Brasil de 1810 praticamente não produzia ferro; o que havia
chegava de fora, já trabalhado, e era reforjado no caminho. Uma frente de
mineração ali seria mais confortável de jogar e falsa.

A consequência mecânica é que **cada tecnologia é uma escolha, não uma
compra repetível**: as duas juntas custam 70 de ferro, exatamente o que há.

## 14.3 As duas populações, que não têm o mesmo medidor

| | o que o move | o que o perde | reversível? |
|---|---|---|---|
| **degredado** (14) | foi trazido à força | intensidade alta, somada à fome | sim: trabalho brando devolve |
| **voluntário** (8) | a terra que recebe no fim | a **demora** da fase | não: o relógio não volta |

O limite de revolta é **por pessoa** (80 + um espalhamento até 140), não da
turma. Com um limite único os catorze chegavam ao fim no mesmo quadro e a
expedição evaporava de uma vez; com o espalhamento, as deserções vêm em fila
e o jogador tem tempo de reagir ao primeiro aviso.

A paciência dos voluntários estoura aos **11 minutos**, e depois disso sai um
a cada 50 segundos.

> **Erro que esta parte custou.** A primeira versão dava um "respiro"
> descontando tempo do relógio a cada saída de voluntário. O efeito era o
> **relógio da tela andar para trás** na frente do jogador, e todas as
> medições saírem menores do que o tempo realmente corrido — a primeira
> tabela que levantei estava encurtada por isso. O respiro agora é um
> intervalo entre saídas, que não mente sobre o tempo.

## 14.4 A escala de intensidade, medida

Jogador automático, mesma semente de mundo, exploração a cada 9 s, sem
tecnologia salvo onde indicado. `deg` e `vol` são quantos sobraram.

| política | duração | deg | vol | pico de revolta |
|---|---|---|---|---|
| branda o tempo todo | 11,78 min | 14/14 | 7/8 | 0% |
| **firme o tempo todo** | **9,02 min** | 14/14 | 8/8 | 74% |
| forçada o tempo todo | 11,25 min | **0/14** | 7/8 | 100% |
| rajada forçada↔branda | 9,42 min | 14/14 | 8/8 | 55% |
| rajada forçada↔firme | 9,36 min | 4/14 | 8/8 | 94% |
| firme + ferraduras | **8,61 min** | 14/14 | 8/8 | 70% |

O que isto quer dizer:

- **A intensidade máxima constante é a pior jogada do quadro** — mais lenta
  que a branda *e* sem nenhum degredado no fim. Ela só serve em rajada.
- **Firme é a escolha padrão, e não é grátis:** o pico de 74% é perto do
  limite. Numa fase que demore mais que estes nove minutos, firme começa a
  cobrar.
- **A rajada paga em gente o que perde em tempo**: 0,4 min a mais que firme,
  com a revolta estacionada em 55%.

## 14.5 Três hipóteses que a medição derrubou

**1. "A escala de intensidade está equilibrada."** Não estava. Na primeira
calibração **firme dominava as três posições**: era a mais rápida *e* não
custava nada, porque a revolta em firme levava 11 minutos para morder e a
fase fechava em 10,2. Uma posição que domina sempre não é uma decisão. Subir
a revolta de firme para 0,00019/ms corrigiu isso e criou outro defeito —
firme virou **derrota** — e o valor que ficou, 0,00014/ms, foi achado entre
os dois.

**2. "A névoa é uma mecânica."** Não era. Com todo mundo enxergando 150 px
ao andar, **o vaivém das entregas destapava o mapa sozinho**: medi sete das
vinte e quatro frentes já visíveis na partida e a fase fechando sem um único
clique de exploração — e o Caminho de Botelho, a 1 162 px, sem nenhuma chance
de ser achado. O conserto foi separar duas vistas: **62 px para quem carrega
madeira, 175 px para quem foi mandado olhar.** Agora quem não explora perde.

**3. "A tecnologia deixa a fase mais rápida."** Esta foi a mais cara. Medido
isoladamente, o bônus das ferraduras vale **−1,50 min (−16,6%)**. Mas
*comprá-la dentro da fase* saía **1,66 min PIOR do que não comprar** — uma
armadilha, não uma escolha. A causa não era o preço: era que a ferraria,
sendo a obra mais cara, só ficava pronta perto do fim, quando o bônus já não
tinha onde render. Baratear a ferraria (420 → 205 de madeira) e passar o peso
para as obras que não abrem nada resolveu: hoje a compra vale **−0,41 min**,
e o total das oito obras não mudou.

## 14.6 Os quatro invariantes, conferidos

| invariante | resultado |
|---|---|
| a fase fecha **sem nenhuma tecnologia** | sim — 9,02 min, 8/8 obras, ninguém perdido |
| a tecnologia é **mensuravelmente** mais rápida | sim — 9,02 → 8,61 min; bônus isolado −16,6% |
| a intensidade máxima **não** é sempre a melhor | sim — 11,25 min e 0 de 14 degredados |
| a campanha **nunca trava** | sim, com ressalva (abaixo) |

**A ressalva do quarto.** Quem nunca explora chega a um estado em que não há
frente alcançável e o guardado não paga nenhuma obra. Isso não é um fim por
si: é um limbo. Por isso existe a **faixa de impasse** — uma tarja sobre o
palco que diz, com todas as letras, que é preciso mandar explorar. Com ela, o
estado deixa de ser um travamento e vira uma derrota avisada: medido, o
jogador automático que ignora o aviso termina em **derrota aos 16,83 minutos
com 5 das 8 obras**, e não parado para sempre.

## 14.7 O Caminho de Botelho

A picada de 1771, comida pelo mato. Fica a **1 162 px do acampamento**, fora
de qualquer rota de trabalho: só se acha mandando explorar de propósito.
Medido, três pessoas despachadas direto para lá o encontram em **0,92 min** e
voltam com **185 de madeira** — 60 do achado e o resto colhido no caminho. É
o único ganho da fase que não sai de trabalho, e sim de ter olhado o mapa.

## 14.8 As espadas, e a promessa que faltava cumprir

A tecnologia dizia "os dragões batem mais forte na batalha do fortim" e **não
fazia nada**: nenhuma linha da batalha lia o saco da campanha. Uma tecnologia
que não faz nada é pior que não existir, porque gasta ferro que não volta.
A batalha agora lê a chave em `makeUnit` e dá **×1,35 no ataque do dragão
colonial**; sem ter jogado a Fase 1, nada muda.

### O que a medição custou para dizer

| | SEM espadas | COM espadas |
|---|---|---|
| ataque do dragão | 8 | 11 |
| batalhas decididas | 20/20 | 18/20 |
| colonial vence | 5/20 (25%) | 7/18 (39%) |
| duração das decididas | 5,03 min | 4,61 min |
| **colonial vivo no fim** | **2,50** | **5,60** |
| **kaingang vivo no fim** | **19,15** | **16,15** |

A taxa de vitória sozinha não decide isto: 25% contra 39% com esses números
é diferença que cabe no ruído. **O que decide são as contagens contínuas** —
mais que o dobro de defensores vivos e três atacantes a menos de pé. As duas
apontam na mesma direção, e é por isso que a tecnologia fica.

> **Duas armadilhas de método neste mesmo número.** A primeira rodada deste
> A/B deu o resultado **oposto** — colonial vencendo 2/8 com espadas contra
> 4/8 sem. Era ruído de amostra pequena, e eu não tirei conclusão dele.
> A segunda armadilha era pior, porque mentia sem parecer: o arnês lia um
> campo de desfecho que não existe (`s.outcome` em vez de `s.result`), então
> **nenhuma batalha terminava**, todas batiam no teto de 22 minutos, e a
> "duração média" de 10,92 min era o teto disfarçado. Uma batalha que bate
> no teto não tem duração; tem um teto. Agora os inconclusivos são contados
> à parte e ficam fora da média.

## 14.9 O que ficou de fora, e está nomeado

- **O espelho Java não cobre a Fase 1.** `EspelhamentoTest` continua a casar
  só os números da batalha. A fase nova tem a sua própria tabela de
  constantes, não espelhada — e isso é dívida registrada, não descuido.
- **A fome quase nunca morde.** Com a reserva de alimento funcionando, as
  corridas medidas terminaram todas com a despensa cheia; a fome só aparece
  em quem deixa de explorar. A ração passou a depender da intensidade
  (0,85 / 1,00 / 1,35) justamente para a forçada custar nas duas moedas, mas
  mesmo assim ela é uma válvula, não uma pressão.
- **A Fase 1 não alimenta a batalha com estoque.** O que atravessa hoje são
  as tecnologias. A cadeia de suprimentos entre fases (seção 10.1) continua
  por fazer.

---

# 15. A Fase 1 refeita como marcha

A primeira versão da Fase 1 era um acampamento no meio de um campo quadrado,
com gente colhendo à roda. O autor apontou o que faltava, e o que faltava era
a fase inteira: **Curitiba era uma vila**, de onde sai uma **coluna** — carros
de boi, montarias, tropa —, que **marcha** até onde a estrada acaba e dali
**abre caminho** para poder construir. E a mata tinha de ser mata.

## 15.1 As duas decisões que o autor fechou

- **O mapa vira uma faixa longa.** 4 200 × 1 050, com a vila na ponta leste.
  Numa marcha o eixo é tudo, e um tabuleiro quadrado não tem eixo.
- **As tropas só acompanham.** Oito soldados, seis milicianos e quatro
  dragões marcham com a expedição e **não trabalham**: não cortam, não
  colhem, não abrem picada. Entram na conta das **bocas** e não na das
  **mãos** — e é essa assimetria que dá peso a levar gente armada.

## 15.2 O que a fase passou a ser

1. A coluna sai da **rua de Curitiba** — nove casas de morada e a igreja.
2. A estrada existe até certo ponto; dali para o oeste é **mato fechado**, e
   **no mato fechado não se anda**: o passo é aparado de volta para a faixa.
3. Abrir picada é trabalho na **ponta da estrada**, e é ele que decide o
   ritmo de tudo.
4. A estrada tem de **chegar ao sítio** antes de qualquer obra começar — as
   oito obras são São Felipe, e São Felipe fica no fim do caminho.
5. O acampamento **caminha com a ponta** e, ao chegar, **é** o sítio.

## 15.3 Os números, medidos

Jogador automático, mesma semente, exploração a cada 12 s. "N no machado" é
quanta gente o jogador manda à picada além da cota automática de quatro.

| política | duração | estrada | deg | vol | pico de revolta |
|---|---|---|---|---|---|
| só a autonomia | 14,11 min | 4,21 min | 12/14 | 8/8 | 78% |
| 4 no machado | 13,02 min | 4,21 min | 14/14 | 8/8 | 76% |
| 8 no machado | 11,90 min | 3,00 min | 14/14 | 8/8 | 69% |
| 14 no machado | **10,15 min** | 2,95 min | 14/14 | 8/8 | 59% |
| branda, 8 | 16,60 min | 4,06 min | 14/14 | 7/8 | 0% |
| forçada, 8 | 14,07 min | 2,11 min | **0/14** | 8/8 | 100% |
| rajada, 8 | 12,84 min | 2,11 min | 14/14 | 8/8 | 55% |
| 8 + ferraduras | 11,01 min | 3,00 min | 14/14 | 8/8 | 64% |
| 8 + ferradura grátis | 10,23 min | 2,66 min | 14/14 | 8/8 | 60% |

O que isto diz:

- **Mandar gente ao machado vale**: 14,11 → 10,15 min, **−28%**.
- **A fase fecha sozinha** (14,11 min), perdendo 2 degredados: tem custo, não
  é derrota.
- **A intensidade máxima constante segue sendo a pior**: 14,07 min *e* zero
  degredados no fim, contra 11,90 e ninguém perdido em firme.
- **A tecnologia encurta**: 11,90 → 11,01 min comprada; −14% com o bônus
  isolado.

## 15.4 Cinco defeitos que a medição encontrou, e o que custaram

**1. A expedição morria de fome em quatro minutos.** As bocas passaram de 22
para 40 com a escolta, e a despensa continuava a de 22. Corrigido no
mantimento inicial (260 → 760) e, mais ao fundo, na **reserva de comida, que
passou a ser medida em minutos de ração e não em unidades** — um número fixo
não sabe quantas bocas há.

**2. A expedição nunca avançava.** A autonomia só mandava alguém à picada
quando não sobrava nenhuma frente alcançável; como o trecho aberto tinha mato
de sobra, a turma colhia indefinidamente. Medido: **3 470 de madeira e 1 691
de alimento empilhados, 36% de estrada, nenhuma obra** e a fase perdida por
tédio. Corrigido com uma cota automática de machados.

**3. A fase apodrecia no fim.** As frentes estavam espalhadas por igual pelos
três quilômetros da faixa; o acampamento termina no sítio e elas ficavam
duas mil unidades atrás. A produção despencava e a comida acabava: **22
minutos, 7 de 8 obras, expedição dissolvida**. Corrigido concentrando a maior
parte das frentes junto ao sítio — e, sobretudo, **soltando todo mundo das
frentes velhas no momento em que a expedição se muda**.

**4. "Mande todos ao machado" era a resposta única.** Doze pessoas abriam
estrada no dobro da velocidade de seis, sem custo nenhum: 8,04 min contra
11,56, sem perder ninguém. Isso não é decisão, é botão. Numa picada a frente
de trabalho tem a largura que tem, então **a ponta passou a comportar oito
machados**; quem sobra volta a colher.

**5. A cota automática tornava a decisão decorativa.** Com oito de cota — o
mesmo número das vagas —, mandar gente ao machado mudava 7,59 contra 7,75
min, que é ruído. A cota caiu para quatro: por conta própria a expedição abre
picada devagar, e as outras quatro vagas esperam ordem.

## 15.5 A mata densa, e o que ela custa em quadros

A densidade é o pedido do autor e é o que torna a picada um trabalho. Também
custa quadros. Medido no pior caso — mapa todo destapado, as oito obras de
pé, câmera no sítio com a mata fechada em volta:

| árvores semeadas | na janela da câmera | fps |
|---|---|---|
| 1 500 | 523 | 27,2 |
| **1 100** | **379** | **34,2** |
| 850 | 292 | 37,9 |
| 650 | 207 | 48,4 |

**1 100** é o ponto escolhido: a mata continua fechada e o pior caso fica na
mesma faixa da batalha, que roda a ~37 fps. Na vila, com a névoa fechada, são
53 fps.

Vale registrar como este número foi achado, porque a primeira tentativa foi
pelo caminho errado: indexei o cenário por colunas para não varrer mil e
quinhentas árvores por quadro, e **o fps não mudou** (27,2 → 27,2). O perfil
mostrou por quê — o `desenhar` custava 3,7 ms, dos quais 3,0 eram o mato, mas
o quadro levava 40 ms. **O gargalo não era percorrer a lista, era rasterizar
as árvores.** O índice ficou, porque não custa nada; o que resolveu foi a
densidade.

## 15.7 A coluna sai da vila em marcha

A fase abre com a expedição **parada na rua de Curitiba**, e os primeiros
vinte segundos são a coluna descendo a estrada já feita até a boca do sertão:
a vanguarda, o corpo de trabalhadores, a bagagem nos carros de boi. Enquanto
a marcha dura ninguém trabalha, a câmera acompanha a coluna — e larga assim
que o jogador toca nas setas, porque daí em diante quem manda na câmera é
ele. Ordem explícita vale: adiantar alguém à vanguarda é do jogador.

Sair já acampado na beira do mato poupava esses vinte segundos e apagava a
única parte da fase em que se vê a expedição sendo uma expedição.

## 15.8 A remedição com três mundos, e o número que não se sustentava

A tabela da seção 15.3 saiu de **uma** semente de mundo. Ela escondia o
bastante para enganar: nela, o **bônus das ferraduras de graça saía PIOR que
a tecnologia comprada** — 11,97 contra 11,62 min —, o que é impossível, já
que a de graça é a comprada sem o custo. Uma semente só não separa a política
do mundo.

Com três mundos (jogador automático, firme salvo onde indicado, oito ao
machado além da cota):

| política | vitórias | duração média | degredados | voluntários |
|---|---|---|---|---|
| 14 no machado | 3/3 | **11,30 min** | 14/14/14 | 8/8/8 |
| firme + ferraduras | 3/3 | 11,62 min | 14/14/14 | 8/8/8 |
| *(bônus isolado, sem custo)* | 3/3 | *11,19 min* | 14/14/14 | 8/8/8 |
| firme, sem tecnologia | 3/3 | 12,21 min | 14/14/14 | 8/8/8 |
| só a autonomia | 3/3 | 14,01 min | 14/11/11 | 8/8/8 |
| forçada | 3/3 | 15,76 min | **0/0/0** | 7/8/8 |
| branda | 3/3 | 16,99 min | 14/14/14 | 5/6/8 |

Agora a ordem fecha: o bônus isolado (11,19) é melhor que a tecnologia
comprada (11,62), que é melhor que não comprar (12,21). A tecnologia vale
**−4,8%** paga, **−8,4%** se o bônus não custasse nada.

**A cota do machado subiu de quatro para seis por causa de um quarto mundo.**
Com quatro, a expedição que não recebe ordem nenhuma se dissolvia em um dos
quatro mundos testados. Não decidir deve custar tempo — 14,01 contra 11,30
minutos, **19%** — mas não é para custar a campanha. Com seis, são 4/4
vitórias sem ordem nenhuma, e a decisão continua valendo o mesmo.

**Um erro de leitura meu, pelo caminho.** Quando as durações saltaram de 11,9
para 17,0 minutos, atribuí à marcha de saída que eu acabara de acrescentar.
Medi com a marcha desligada: **16,96 min** — não era ela. A causa era outra
mudança da mesma leva: o acampamento passou a parar *no* sítio, que é a
**borda** do campo de frentes, e não 190 unidades adiante, no meio dele. A
viagem média triplicou. O campo de frentes encolheu para caber na perna de
quem mora nele.

## 15.9 O minimapa da marcha

A fase ficou sem minimapa até ser apontado, e numa faixa de 4 200 por 1 050
isso é grave: a câmera mostra cerca de um oitavo do mundo por vez, e sem a
tarja não há como saber onde a expedição está, quanto falta de estrada nem
onde ficou a frente que se abandonou.

É a mesma peça que a batalha tem, com a forma do que esta fase mostra: uma
**tarja de 300 × 76**, não o quadro de 238 × 140. O mundo é quatro para um —
enfiado no quadro da batalha, apareceria como um filete entre dois terços de
nada. No telefone ela encolhe para 200 × 54.

O que ela mostra, e o que deliberadamente não mostra:

- o mato fechado por baixo de tudo, e a **faixa aberta** com o leito da
  estrada por cima — é a leitura de quanto já se conquistou;
- a **boca do sertão** como um traço de latão: onde o machado está agora;
- as frentes já achadas, madeira e comida em cores diferentes;
- a gente, com a escolta em aço e quem trabalha em latão;
- o losango do que a tela mostra, **preso ao mundo** — sem isso ele saía
  atravessando a tarja como um V aberto quando a câmera encosta na borda.

**Ela não fura a névoa**: o que não foi explorado aparece coberto, como no
mapa grande. O **sítio é a exceção deliberada** — sabe-se para onde se vai
desde o primeiro passo, e é isso que faz a marcha ter rumo em vez de ser um
passeio no escuro.

Clicar leva a câmera, e o clique também **solta a câmera da coluna**: durante
a marcha de saída ela acompanha a expedição, e a partir do primeiro clique
quem manda nela é o jogador.

## 15.10 Quem levanta as obras são os trabalhadores

A obra era um **botão**: havia madeira, clicava-se, a obra aparecia. Os
trabalhadores cortavam e carregavam, e quem erguia a capela era o painel.
Numa fase que existe para mostrar uma expedição trabalhando, isso era o
buraco no meio dela.

Agora o clique **encomenda**: paga o material e abre o **canteiro** no lugar
daquela obra, dentro do sítio. Quem a levanta são as pessoas, uma braçada por
vez — o esforço é por pessoa e por tempo, então quanta gente está ali é o que
decide se a capela sobe em meio minuto ou em três. No mapa o canteiro é uma
armação cujos esteios crescem com o trabalho, com a barra de andamento ao pé;
no painel, a obra encomendada deixa de mostrar o preço — que já foi pago — e
passa a mostrar quanto está de pé e quantos estão nela.

O jogador pode mandar: **clicar num canteiro com gente marcada** põe aquela
turma naquela obra. Medido: com os 22 mandados ao açude, ele vai a 23% em
seis segundos enquanto a roça, deixada de lado, fica em 3%.

### Dois defeitos que a mudança trouxe, e o que os denunciou

**1. Metade das obras ficava onde não se anda.** Dispostas em roda à volta do
sítio, quatro das oito caíam a **oeste** dele — do lado de lá da ponta da
estrada, onde o mato barra. A turma ia, batia na borda e parava para sempre:
medido, a partir do minuto 12 havia um canteiro aberto e **ninguém nele**, e
a expedição morria de fome em volta de uma obra que não subia. As oito
passaram a ficar a leste, em duas fileiras dentro da faixa.

**2. O mapa não tinha comida para a fase que ele virou.** Com a etapa de
construção a fase quase dobrou de duração, e somadas a ração de quarenta
bocas e o alimento que as obras custam, o alimento de todas as frentes somadas
era menor do que a expedição consome. A despensa zerava aos 14 minutos. Mais
frentes de comida junto ao sítio resolveram.

Há ainda uma regra que o canteiro obrigou a escrever: **se a despensa cai
abaixo da reserva, metade da turma larga a obra e vai à roça.** Sem ela, abrir
um canteiro mandava todo mundo construir, e a expedição passava fome em volta
de uma capela pela metade.

### Os números depois da mudança, em três mundos

| política | vitórias | duração média | degredados | voluntários |
|---|---|---|---|---|
| 14 no machado | 3/3 | **10,20 min** | 14/14/14 | 8/8/8 |
| *(bônus isolado)* | 3/3 | *10,13 min* | 14/14/14 | 8/8/8 |
| firme + ferraduras | 3/3 | 10,75 min | 14/14/14 | 8/8/8 |
| firme, sem tecnologia | 3/3 | 11,22 min | 14/14/14 | 8/8/8 |
| só a autonomia | 3/3 | 12,37 min | 14/11/14 | 8/8/8 |
| forçada | 3/3 | 12,51 min | **0/0/0** | 8/8/8 |
| branda | 3/3 | 14,66 min | 14/14/14 | 8/8/8 |

Os invariantes seguem de pé: a fase fecha sem tecnologia, a tecnologia
encurta (−4,2% paga), a intensidade máxima constante continua sendo a pior
jogada — mais lenta que firme **e** sem nenhum degredado no fim —, e nenhuma
política trava a campanha. O custo das obras caiu 30% quando elas passaram a
cobrar também em trabalho; com o custo antigo, a oitava obra ficava presa
esperando madeira enquanto o relógio da paciência corria.

### A ficha de seleção saiu

A tarja "Um voluntário — 1 na madeira", com o botão de desmarcar, ocupava o
pé do palco para dizer o que o anel sob os pés já diz. O botão direito
desmarca, e isso está nas instruções.

## 15.11 Os controles da batalha, e três coisas que não funcionavam

O autor jogou e apontou três: a seleção múltipla com Ctrl não funcionava,
não dava para construir nada, e faltavam a ficha e as ordens que a batalha
mostra. As três eram defeitos, não gosto.

### Ctrl+clique era clique direito

No macOS o sistema traduz **Ctrl+clique em clique direito**. O código limpava
a seleção no botão direito, então quem tentava somar alguém ao grupo
**limpava** o grupo — o contrário do que pediu. Agora, com qualquer
modificador pressionado, o clique é de seleção.

### "Não consigo construir nada" era verdade

Medido em tempo real, sem arnês: a estrada levava **mais de cinco minutos**
para chegar ao sítio, e até lá nenhuma obra podia ser encomendada. O único
aviso disso era a dica de um botão desligado, que ninguém lê. Metade da fase
ficava atrás de uma espera que a tela não explicava.

Dois consertos:

- **O sítio veio para perto.** A estrada agora chega em **3 min 33 s**,
  medido em tempo real do começo da partida.
- **O estado foi para a tela**: enquanto a estrada não chega, um aviso acima
  da lista de objetivos diz, com todas as letras, que São Felipe fica no fim
  do caminho, quantos passos faltam e o que fazer para adiantar.

### O rodapé da unidade, igual ao da batalha

Quem está marcado aparece com **ficha** — nome, barra do que lhe resta de
paciência (do degredado, o quanto falta para se revoltar; do voluntário, para
desistir) e atributos do que a turma está fazendo — e com as **ordens que o
seu tipo aceita**:

| tipo | ordens |
|---|---|
| degredado / voluntário | Construir · Picada · Explorar · Ao serviço |
| soldado / miliciano / dragão | Ao posto |

Não há atacar nem curar porque não há combate nesta fase; a escolta mostra
`papel: escolta, trabalha: não` em vez de botões desligados. *Construir* e
*Explorar* armam o gesto em dois tempos — o botão arma, o clique diz onde —,
que é o mesmo que a batalha usa para plantar roça.

### O que a remedição desmentiu

Com a estrada encurtada, **mandar mais gente ao machado quase não encurta a
fase**: 10,44 contra 10,56 minutos de média em quatro mundos, que é ruído. A
picada virou ritmo, não decisão. Fica registrado em vez de disfarçado — as
decisões desta fase são a intensidade e a tecnologia.

A cota automática foi para **cinco**. Em quatro mundos, cota de quatro perde
em dois e cota de **seis perde em um**: com seis há machados demais e gente
de menos na roça, e no mundo ruim a comida acaba. Cinco vence nos quatro sem
ordem nenhuma.

| política | vitórias | duração média |
|---|---|---|
| firme, sem tecnologia | 3/3 | 10,28 min |
| firme + ferraduras | 3/3 | 9,78 min |
| branda | 3/3 | 13,84 min |
| forçada | 3/3 | 11,55 min, **0 degredados** |

## 15.12 A revisão contra a batalha: era o arranjo da tela

O autor disse que a jogabilidade da batalha é melhor e pediu uma revisão
contra ela. Comparadas lado a lado, a diferença de fundo não estava nas
mecânicas — estava no **arranjo da tela**:

| | batalha | Fase 1 (antes) |
|---|---|---|
| modo jogo (janela inteira) | sim | **não** |
| texto em gaveta lateral | sim | numa seção abaixo do palco |
| pausa (barra de espaço) | sim | **não** |
| rolagem de borda | sim | **não** |
| rodapé da unidade | sim | sim |
| minimapa | sim | sim |

A Fase 1 era uma **folha de papel no meio da página**, com o texto numa
seção abaixo do palco. Numa janela comum isso punha a lista de objetivos a
**1 302 pixels do topo** — fora da tela — e obrigava a rolar a página no meio
do jogo: foi o que fez o quadro de obras parecer indispensável no meio do
mapa, e o que fez "não consigo construir nada" ser verdade.

Agora a cena marca `data-modo="jogo"` como a batalha, e:

- a folha ocupa a janela inteira — medido, **palco 1500×844 sem rolagem
  vertical**, contra 1 925 de página antes;
- todo o texto (abertura, instruções, objetivos, expedição, tecnologias) foi
  para a **gaveta lateral**, que abre e fecha por cima do mapa;
- **barra de espaço pausa** — medido: o relógio congela em 0:02 por dois
  segundos e meio e retoma; a câmera, a seleção e as ordens seguem valendo,
  que é para isso que a pausa serve;
- **rolagem de borda** — medido: a câmera anda 1 290 px em 1,5 s com o
  ponteiro na margem. A lingueta da gaveta ocupa uma faixa estreita no meio
  da borda direita, igual à batalha.

Um defeito que a revisão expôs: `.rodape-unidade { display: flex }` do
`ui.css` **vence o atributo `hidden`**, que é só a regra genérica — o rodapé
ficava na tela vazio, uma caixa com uma barra dentro. A batalha usa a classe
`hidden`, que é `!important`; a Fase 1 passou a usar a mesma.

O balanceamento não mudou com nada disso: firme segue em 10,1 min de média
em três mundos, com os 14 degredados e os 8 voluntários inteiros.

## 15.13 O travamento, e o furo de método que o deixou passar

O instrumento pegou na primeira vez em que o jogo parou:

> `O jogo parou: ix is not defined. Estado: t=151s gente=22 mad=441 ali=652
> estrada=1380 canteiros=1`

Era meu, e simples: ao mover as obras para `lugarDaObra`, tirei o índice do
laço (`function (o, ix)` virou `function (o)`) e **deixei o uso de `ix`
adiante**, no ramo que desenha a roça. A primeira obra a ficar pronta
quebrava o laço do Phaser, e a tela congelava.

**O que deixou passar é mais sério que o erro.** A bateria tinha dezenas de
corridas e nenhuma pegou, porque todas tinham o mesmo furo:

- as sondas de balanceamento **substituem `desenhar` por uma função vazia**
  para rodar 31× mais rápido — justamente a função onde o erro estava;
- o teste de fps **ligava as oito obras**, mas não escutava `pageerror`, e um
  erro dentro do laço do Phaser não aparece como falha de teste: só para o
  jogo;
- os testes de clique rodavam no começo da partida, **antes de qualquer obra
  ficar pronta**.

Ou seja: eu media o que o jogo *calcula* e quase nunca o que ele *desenha*.

Daí o guarda novo, `tools/guarda-desenho-f1.mjs`: ele percorre **todos os
ramos de `desenhar`** — cada uma das oito obras de pé, as oito juntas,
canteiros abertos, o Botelho achado, o mapa destapado, a marca de ordem e a
caixa de seleção, a tela de vitória e a de derrota — com `pageerror`
escutado em cada um. Quinze casos, e um teste de sanidade que repõe o
defeito só no que o navegador recebe para provar que o guarda falha quando
deve: com o `ix` removido de novo, ele acusa `ix is not defined`.

E a vigia que o apanhou fica: o `update` é envolvido em try/catch, o erro
para o jogo de propósito e a tela mostra a mensagem, a linha e o estado; um
relógio fora do laço avisa quando passam mais de dois segundos e meio sem um
quadro **sem erro nenhum**, que é o outro jeito de travar.

## 15.6 O Caminho de Botelho, e a distinção que ele obrigou a fazer

Com o mato barrando a passagem, a ruína ficou **inalcançável**: a 362 unidades
do eixo, atrás de mato fechado, nenhuma corrida a encontrava. A saída não foi
mudá-la de lugar, e sim separar dois casos que até então eram um só:

> **Quem foi olhar entra no mato; quem carrega, não.** Uma turma de
> reconhecimento abre caminho de facão, a 42% do passo normal; carro de boi e
> feixe de lenha não passam onde não há leito.

Medido depois: a ruína é achada em **6,78 min**, e rende 190 de madeira.
