> **Documento histórico.** Este era o README do projeto quando ele chegou ao
> Claude Code, com o diagnóstico do bug de câmera da batalha ainda pendente e
> a pergunta de arquitetura ainda aberta. Está guardado aqui porque registra
> como o projeto foi construído em sessões de chat, e por quê. O estado atual
> está no `README.md` da raiz.

---

# Jogo de Guarapuava — Fortim Atalaia, 1810

Jogo histórico sobre a conquista/colonização de Guarapuava-PR, centrado no
episódio do Fortim Atalaia (1810). Construído inteiramente em sessões de
chat com o Claude, com colaboração de arte do ChatGPT em algumas cenas.

## Estado atual

Seis cenas jogáveis, cada uma um arquivo HTML autocontido (Phaser 3 via
CDN, sem build step):

- `cenas/01-roca-esperanca.html` — Decisão 1, colheita de milho
- `cenas/02-primeiro-encontro.html` — Decisão 3, primeiro contato no fortim
- `cenas/03-ordem-do-padre.html` — Decisão 4, com leitura colonial/Kaingang alternável
- `cenas/04-onde-ficar.html` — Decisão 5, sítio tático (Ato III)
- `cenas/05-com-quem-se-alinhar.html` — Decisão 6, escolha de lado travada (Ato III)
- `cenas/06-batalha-atalaia.html` — a batalha em si: RTS em tempo real, câmera
  isométrica, mapa expandido com névoa de guerra, aldeões coletando recursos

`docs/GUIA-DE-ESTILO.md` — consolida todos os padrões de arte, técnica e
conteúdo decididos ao longo do projeto (araucária, cores do cocar Kaingang
pesquisadas, fontes historiográficas usadas, convenções de HUD, etc.). Leia
isso antes de mexer em qualquer cena.

## Arquitetura (e sua maior dívida técnica)

Cada arquivo é 100% autocontido — HTML, CSS e todo o JavaScript do Phaser
num único arquivo, sem módulos, sem build. Isso foi necessário no fluxo de
chat (cada cena vira um artifact publicável isoladamente), mas tem um custo
real: o **corpo de desenho dos sprites (padre, soldado, Kaingang, aldeão) e
a função `drawAraucariaTree` estão copiados e colados em pelo menos 4
arquivos diferentes**. Qualquer correção de arte precisa ser replicada
manualmente em todos eles, e é fácil um arquivo divergir dos outros sem
ninguém perceber — foi exatamente esse tipo de divergência que causou o bug
de câmera abaixo.

Primeira tarefa recomendada ao continuar no Claude Code: extrair esse
código compartilhado (sprites, araucária, paleta de cores, CSS do HUD) para
módulos reutilizáveis, e decidir se as cenas continuam sendo publicadas
como HTML autocontido (nesse caso, um build step simples que injeta os
módulos compartilhados resolveria) ou se o projeto migra para uma estrutura
com bundler.

## Bug pendente em `06-batalha-atalaia.html`

**Sintoma relatado:** o fortim sumiu da tela, as unidades não se movem
quando recebem ordem, e o mapa não rola.

**Diagnóstico feito, correção ainda não aplicada:** a cena tem uma câmera
isométrica com rolagem (mapa maior que a tela). O plano de fundo estático
(`this.bgGraphics` — chão, paliçada do fortim, árvores) é desenhado **uma
única vez**, em `drawMap()`, usando `baseProject(x, y)` — a projeção crua,
sem descontar a posição da câmera. Já as camadas dinâmicas (unidades,
portão, segmentos de muralha, recursos), redesenhadas a cada quadro em
`draw()`, usam `this.worldToScreen(x, y)`, que desconta `this.camX/this.camY`
corretamente.

Como a câmera começa centralizada no fortim (não em `camX=0, camY=0`), o
fundo estático fica desenhado bem longe de onde a câmera está de fato
olhando — daí ele "sumir". As camadas dinâmicas, sendo recalculadas com a
câmera certa a cada quadro, ficam narrativamente "corretas" mas sem nenhum
plano de fundo pra servir de referência, o que também explica a sensação de
"nada se move" e "não rola" (não há chão/parede visível para comparar).

**Correção recomendada:** não redesenhar o fundo a cada quadro (caro); em
vez disso, desenhar tudo (fundo estático e camadas dinâmicas) em
coordenadas absolutas via `baseProject`, e aplicar o deslocamento da câmera
uma vez por quadro com `graphics.setPosition(-camX, -camY)` em cada uma das
camadas (`bgGraphics`, `graphics`, `fogGraphics`). A caixa de seleção por
arrasto (`isDragging`) precisa continuar em espaço de tela puro — separar
isso para uma camada própria (`uiGraphics`) que nunca recebe esse
deslocamento, já que ela segue o cursor, não o mundo.

## Fontes históricas usadas

Ver seção 4 do `docs/GUIA-DE-ESTILO.md` — Francisco das Chagas Lima (1842),
Souza & Lino (2021), Pontarolo (2019), artigo da UNOCHAPECÓ sobre cultura
material Kaingang, acervo do Museu Índia Vanuíre.

## Regras de conteúdo que não são negociáveis

- Nenhuma figura feminina do episódio das mulheres no abarracamento é
  desenhada — nem sprite, nem silhueta. Só texto.
- Sem cocar genérico pan-indígena. Quando um cocar Kaingang aparece (só no
  arqueiro), é baseado em pesquisa real (penas de ave doméstica tingidas,
  cores rituais Kamé/preto e Kairu/vermelho) — não em geração livre de IA.
- Resultado histórico documentado (o fortim resiste ao ataque de 29 de
  agosto de 1810) nunca muda com a escolha do jogador — só o estado tático
  mecânico varia.

Esses três pontos foram estabelecidos depois de pedidos explícitos nesse
sentido ao longo do desenvolvimento e recusados/corrigidos deliberadamente
— vale manter ao continuar.
