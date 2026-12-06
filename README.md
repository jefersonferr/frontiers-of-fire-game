# Fronteiras de Fogo — A Saga de Guarapuava

Jogo histórico de estratégia narrativa sobre a conquista e a colonização de
Guarapuava-PR, centrado no episódio do Fortim Atalaia (1810). Seis cenas
jogáveis, cada decisão vista por mais de um lado, em português e inglês.

Abra **`index.html`** — é o índice, e o único ponto de entrada de que você
precisa. Não há build step para jogar nem para desenvolver.

```
index.html                     índice: progresso, estado da partida, idioma
cenas/                         as seis cenas
src/shared/art.js              sprites, araucária, nuvens, paleta
src/shared/ui.css              estilo compartilhado
src/shared/i18n.js             tradução pt-BR / en
src/shared/state.js            estado da partida entre cenas
src/shared/drawer.js           gaveta lateral das decisões e fontes
src/i18n/en.js                 a camada de inglês (só inglês)
tools/build-standalone.mjs     gera uma cena isolada por arquivo, em dist/
tools/build-artifact.mjs       gera o jogo todo numa pagina unica, em dist/
vendor/phaser.min.js           Phaser 3.70.0, para funcionar offline
docs/GUIA-DE-ESTILO.md         arte, técnica, conteúdo e fontes
```

## As seis cenas

| # | Cena | O que decide |
|---|------|--------------|
| 1 | A Roça da Esperança | Decisão 1 — a colheita sob escolta |
| 2 | O Primeiro Encontro | Decisão 3 — como receber a primeira visita |
| 3 | A Ordem do Padre | Decisão 4 — impor a ameaça, ou não |
| 4 | Onde Ficar | Decisão 5 — **define o terreno tático da batalha** |
| 5 | Com Quem se Alinhar | Decisão 6 — **define o lado com que você luta** |
| 6 | A Batalha do Fortim Atalaia | RTS em tempo real; consome 5 e 6 |

## Tela

O palco ocupa a tela em widescreen. As decisões, os trechos de fonte, os
avisos e o resultado ficam numa **gaveta que surge da direita**; depois da
decisão ela se recolhe sozinha e o palco inteiro aparece — que é onde os
medidores acabaram de mudar. O texto não se perde: a lingueta na borda
direita fica marcada, e um clique reabre a gaveta. `Esc` também fecha.

Na batalha, a gaveta guarda a configuração, os avisos e o resultado; os
**controles de jogo** — portão, recursos, construir torre, consertar
muralha — ficam sobre o mapa no canto inferior esquerdo, e o **minimapa** no
canto inferior direito. Clicar no minimapa move a câmera.

## A batalha

Efetivos e dificuldade estão na seção 6 do `docs/GUIA-DE-ESTILO.md`, com a
ressalva de que **as fontes específicas para esses números ainda faltam**.
Em resumo: 25 soldados + 10 milicianos e 15 trabalhadores que não combatem,
contra 23 no corpo a corpo + 12 arqueiros. Três dificuldades mexem no
efetivo combatente do **seu** lado: fácil +20%, médio igual, difícil −20%.

Os trabalhadores só colhem madeira e alimento — então atacar quem colhe é
estratégia de verdade, dos dois lados. E sem ordem sua, a guarnição guarda
o posto em vez de sair atrás do inimigo: é o que faz a paliçada valer.

As Decisões 4 e 5 têm **alternador livre** entre leitura colonial e leitura
Kaingang, trocável a qualquer momento. A Decisão 6 é uma **escolha travada**:
o lado escolhido é o lado com que você luta.

## Como as decisões atravessam

`src/shared/state.js` grava a escolha de cada cena em `localStorage`. O
índice mostra o progresso e o estado acumulado; a batalha abre com o terreno
da Decisão 5 e o lado da Decisão 6 já marcados, com uma nota dizendo de onde
vieram. Quem abre a batalha direto, sem ter jogado as cenas, continua
escolhendo no próprio painel.

Sem `localStorage` (janela privada, dados bloqueados) o jogo funciona igual —
só não lembra.

## Arquitetura

Uma fonte de verdade para cada coisa, e nenhum build para desenvolver.

As cenas referenciam `src/shared/` e `src/i18n/` por `<link>` e
`<script src>`, com scripts clássicos (não módulos ES), então abrem tanto por
`http://` quanto por `file://`. O Phaser vem do CDN com fallback para
`vendor/`, o que também permite jogar e testar offline.

**Para publicar uma cena isoladamente** (como artifact, sem nenhuma
dependência ao lado), rode:

```
node tools/build-standalone.mjs
```

Isso embute CSS, módulos e tradução e escreve `dist/<cena>.html`. `dist/` é
artefato de build e não entra no git: nunca edite lá — edite a cena e os
módulos, e rode o script de novo.

Essa era a pergunta que a versão anterior deste README deixava aberta
("as cenas continuam autocontidas, ou o projeto migra para um bundler?"). A
resposta é as duas coisas, sem bundler: `cenas/` para desenvolver, `dist/`
para publicar.

## Traduzir

O **português é o idioma de origem** e vive no HTML e nos objetos de conteúdo
das cenas. `src/i18n/en.js` contém **só inglês**, como camada de
sobreposição. Ninguém mantém dois parágrafos em português, então não há como
as duas cópias divergirem — que foi exatamente o problema que a duplicação
dos sprites causou aqui antes.

Uma chave sem tradução cai no português original em vez de virar texto vazio.
A troca de idioma recarrega a página com `?lang=`, porque as cenas montam
todo o texto no carregamento.

Três formas de uso, documentadas no cabeçalho de `src/shared/i18n.js`:

```js
Guarapuava.i18n.bindDom({ '.caption': 's01.caption' });          // HTML
i18n.t('s01.outcome.agora', 'Os doze entram na roça de uma vez.') // string
const LENSES = i18n.localize('s04.lentes', { /* pt intacto */ }); // objeto
```

Arrays são fundidos **por índice**: a tradução de uma lista de escolhas traz
só os textos, e o `id`, o ícone e os números do efeito mecânico continuam
vindo do português.

> O texto histórico em inglês merece revisão de quem escreveu o português: as
> escolhas de vocabulário sobre colonização e sobre os Kaingang carregam
> peso, e algumas decisões de tradução são interpretação. As notas de
> tradução estão no cabeçalho de `src/i18n/en.js`.

## Regras de conteúdo que não são negociáveis

Estabelecidas ao longo do desenvolvimento, depois de pedidos explícitos nesse
sentido, e mantidas em qualquer idioma:

- **Nenhuma figura feminina do episódio das mulheres no abarracamento é
  desenhada** — nem sprite, nem silhueta. Só texto.
- **Sem cocar genérico pan-indígena.** Quando um cocar Kaingang aparece (só
  no arqueiro), é baseado em pesquisa real — penas de ave doméstica tingidas,
  cores rituais Kamé (preto) e Kairu (vermelho) — não em geração livre de IA.
  A estrutura exata não está confirmada por fonte, e o guia de estilo diz
  isso.
- **O resultado histórico documentado nunca muda com a escolha do jogador.**
  O fortim resiste ao ataque de 29 de agosto de 1810 em qualquer caminho. Só
  o estado tático mecânico varia.
- **Katui** é um composto fictício, e o jogo declara isso no próprio texto:
  não há nome de liderança Kaingang documentado para estas cenas — "Pahi",
  nos relatos, é título, não nome próprio.

Leia `docs/GUIA-DE-ESTILO.md` antes de mexer em arte ou conteúdo.

## Fontes historiográficas

Francisco das Chagas Lima (1842, escrita ~1827); Souza & Lino (2021);
Pontarolo (2019); artigo da UNOCHAPECÓ sobre cultura material Kaingang;
acervo do Museu Índia Vanuíre. Detalhe e ressalvas na seção 4 do guia de
estilo.

## Pendências conhecidas

- **Rocha Loures como terceira perspectiva jogável.** O documento de design
  original tinha três papéis — Chagas Lima, Rocha Loures, Katui — e Loures
  nunca virou uma leitura própria.
- **Quatro citações entre aspas** no português das cenas 02, 04 e 05
  ("elevação de 40 palmos sobre quatro esteios", "Vieram os índios reconhecer
  as armas", "ao sul de Atalaia, à distância de uma légua e meia",
  "semi-bárbaros"). O guia manda parafrasear citação não conferida palavra
  por palavra; se essas foram conferidas na fonte, vale registrar isso no
  guia — se não, vale parafrasear.
- **Estrutura exata do cocar Kaingang**, além da paleta de cores.
- Os medidores das Decisões 1 a 4 são gravados no estado da partida, mas a
  batalha ainda só consome terreno e lado. Suprimento, tensão, autoridade e
  confiança ainda não alteram a mecânica do confronto.

## Licença

O código e o conteúdo deste repositório estão sob a licença MIT — ver
`LICENSE`. As bibliotecas e fontes de terceiros que acompanham a versão de
PC seguem as próprias licenças, listadas em
`motor/pacote/AVISOS-DE-TERCEIROS.txt`.

