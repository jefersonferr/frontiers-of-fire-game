# Guia de Estilo — Jogo de Guarapuava (Fortim Atalaia, 1810)

Este documento consolida as decisões de arte, técnica e conteúdo tomadas ao longo das cinco cenas construídas até agora (A Roça da Esperança, O Primeiro Encontro, A Ordem do Padre, Onde Ficar, Com Quem se Alinhar). O objetivo é que qualquer pessoa — eu numa sessão futura, o ChatGPT editando arte, ou você revisando — consiga retomar o contexto sem reconstruí-lo do zero.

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

---

## 2. Estrutura técnica dos arquivos

- HTML único, autocontido, sem dependências locais.
- Phaser via cdnjs, versão fixa: `https://cdnjs.cloudflare.com/ajax/libs/phaser/3.70.0/phaser.min.js`.
- Fontes via Google Fonts: **IM Fell English SC** (títulos/HUD) + **EB Garamond** (corpo de texto), carregadas por `<link>`, nunca embutidas.
- Renderer: `Phaser.CANVAS` (não WebGL/AUTO) — decisão do ChatGPT ao editar as primeiras cenas, mantida por consistência de traço fino.
- Tamanhos de fonte sincronizados entre todas as cenas (mesmos valores `clamp()` para `.caption`, `.letter`, `.prompt`, `.choice-btn`, `.outcome`, `.reveal`, `.lens-note`/`.lens-btn`). Sem itálico em nenhum bloco de texto.

### Ao receber arquivos editados pelo ChatGPT
1. Extrair o zip, comparar (`diff`) contra a última versão publicada antes de mesclar qualquer coisa.
2. Checar por referências locais quebradas (`./phaser.min.js`, `./css2`) — trocar por CDN.
3. Checar por lixo de extensão de navegador colado no "salvar página" (`ezoic`, `adsbygoogle`) — remover.
4. **Ler o diff procurando por conteúdo que viole a seção 1** (sprites de mulher, cocar genérico) antes de mesclar qualquer coisa de arte.
5. Validar sintaxe JS (`node --check`) antes de publicar.
6. Publicar de volta no mesmo `url` do artifact, não criar um novo.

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

**Regra geral:** o resultado histórico documentado (os grandes fatos de 1810–1819) nunca muda com a escolha do jogador — só a dinâmica mecânica do jogo (recursos, unidades, terreno, aliados) muda de verdade.

---

## 5. Pendências conhecidas

- Rocha Loures como terceira perspectiva jogável na Decisão 4 (o documento de design original tinha três papéis — Chagas Lima, Rocha Loures, Jykre/Katui — só os dois primeiros foram usados nas cenas 3–6, e Loures nunca virou uma leitura própria).
- Estrutura exata do cocar Kaingang, além da paleta de cores — não confirmada.
- A batalha de 29 de agosto de 1810 em si ainda não foi construída; é o próximo destino natural, e já pode consumir o terreno tático (Decisão 5) e o lado escolhido (Decisão 6).
