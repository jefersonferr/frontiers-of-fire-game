/* =====================================================================
 * Guarapuava — camada de tradução para inglês
 * ---------------------------------------------------------------------
 * SÓ INGLÊS mora aqui. O português é o idioma de origem e continua no HTML
 * e nos objetos de conteúdo das cenas — não existe uma segunda cópia do
 * texto em português para divergir da primeira. Ver o cabeçalho de
 * src/shared/i18n.js.
 *
 * Uma chave que falte aqui cai no português original em vez de sumir, e o
 * jogo continua legível.
 *
 * NOTAS DE TRADUÇÃO
 *
 * - Termos históricos que não têm equivalente em inglês ficam em
 *   português, em itálico na primeira aparição, com glosa curta:
 *   *fortim* (small fort/stockade), *abarracamento* (the tent-and-shed
 *   camp inside it), *roça* (a cleared planting field), *sertão*.
 *   Traduzir "fortim" por "fort" perderia a escala da coisa: era uma
 *   paliçada com torre de vigia, não uma fortaleza.
 * - "Kaingang" nunca é traduzido nem pluralizado com -s: é como o próprio
 *   povo se nomeia. Igual para as parcialidades (Camé, Votorão, Dorin,
 *   Xocrén) e para os pares rituais Kamé/Kairu.
 * - "Padre" vira "Father" só como forma de tratamento (Father Chagas
 *   Lima); "capelão" vira "chaplain".
 * - As citações de fonte mantêm o título original das obras em português,
 *   como manda a prática bibliográfica, com tradução entre parênteses
 *   quando ajuda.
 * - O texto histórico em inglês merece revisão de quem escreveu o
 *   português: as escolhas de vocabulário sobre colonização e sobre os
 *   Kaingang carregam peso, e algumas decisões aqui são interpretação.
 * ===================================================================== */
(function () {
  'use strict';

  Guarapuava.i18n.register('en', {

    // -----------------------------------------------------------------
    // Hub (index.html)
    // -----------------------------------------------------------------
    // ------------------------------------------------------------------
    // O MAPA DA CAMPANHA. As fases, as estações e os fatos do acervo.
    // `fases`, `estacoes` e `fatos` são objetos aninhados servidos por
    // `localize`, e não chave por rótulo — ver o comentário no index.html.
    // ------------------------------------------------------------------
    mapa: {
      onde: 'The expedition is at {onde}.',
      acervoTitulo: 'What is known so far',
      acervoVazio: 'Nothing yet. Each phase completed reveals what the records say about it.',
      iniciar: 'Begin',
      continuar: 'Continue the phase',
      aConstruirAviso: 'This phase has not been built yet. The campaign begins at the first one that exists.',
      anuncioTrajeto: 'Leg from {de} to {a} completed',
      anuncioFase: '{titulo} — completed',
      anuncioFechar: 'Back to the map',
      marca: {
        concluida: 'done', atual: 'now',
        futura: 'ahead', aConstruir: 'to build'
      },
      estacoes: {
        curitiba: 'Curitiba', saoFelipe: 'São Felipe',
        linhares: 'Linhares', atalaia: 'Atalaia Stockade'
      },
      fases: {
        F1: { titulo: 'Leg: Curitiba → São Felipe',
              objetivos: ['Fields', 'Chapel', 'Two storehouses', 'Barracks', 'Forge',
                          'Flour houses', 'Water mills', 'Weir'] },
        F2: { titulo: 'Leg: São Felipe → Linhares',
              objetivos: ['Field at São Miguel', 'Road from São Felipe to Linhares',
                          'Bridges and causeways', 'Bridge over the Cupim river',
                          'Raise the settlement of Linhares'] },
        F3: { titulo: 'Leg: Linhares → Atalaia',
              objetivos: ['Nova Esperança barracks', 'Climb the range',
                          'Bring 300 people', 'Reach the grasslands'] },
        F4: { titulo: 'Build the stockade',
              objetivos: ['Chapel', 'Barracks', 'Storehouse', 'Magazine', 'Forge'] },
        F5: { titulo: 'The battle', objetivos: ['Hold the stockade'] }
      },
      fatos: {
        'f1.degredados': {
          texto: 'The expedition was not only troops: it brought a consignment of ' +
                 'convicts, driven by force to cut the road and raise the first shelters.',
          fonte: 'Marcondes (1998)'
        },
        'f1.ferro': {
          texto: 'Brazil in 1810 produced almost no iron. What the expedition carried ' +
                 'came already worked, from abroad, and was only re-forged at the forges ' +
                 'along the way — which is why metal and ammunition are conserved, not made.',
          fonte: 'Royal works of 1810; Ipanema never passed 30 t/year'
        },
        'f2.estrada': {
          texto: 'Linhares was raised on the riverbank as a staging point along the ' +
                 'way — not as a destination. The road, the bridges and the causeways ' +
                 'between one point and the next were the expedition\'s own work.',
          fonte: 'Project notes, pending documentary confirmation'
        },
        'f3.coranbang': {
          texto: 'The territory the expedition called the Guarapuava grasslands had a ' +
                 'name before it: <em>Coranbang-rê</em>, "wide bright field", in Kaingang.',
          fonte: 'Marcondes (1998)'
        },
        'f3.efetivo': {
          texto: 'The expedition came to some 300 people: 200 soldiers, two cannon, ' +
                 '100 settlers with cattle and enslaved people, two priests, a medical ' +
                 'practitioner, barbers, a midwife and a flour-maker.',
          fonte: 'Marcondes (1998)'
        },
        'f4.fundacao': {
          texto: 'The Atalaia stockade was raised on <strong>17 June 1810</strong>. ' +
                 'Seventy-two days ran between its founding and the attack.',
          fonte: 'Marcondes (1998)'
        },
        'f4.oratorio': {
          texto: 'The first oratory, of wattle and daub, was raised by the enslaved ' +
                 'people who came with the expedition — the camp\'s third population, ' +
                 'beside the troops and the settlers.',
          fonte: 'Marcondes (1998)'
        },
        'f5.ataque': {
          texto: 'The stockade was attacked on <strong>29 August 1810</strong> and ' +
                 '<strong>held</strong>. That outcome is documented and does not change ' +
                 'with what happened in your run.',
          fonte: 'Junta dispatch; Marcondes (1998) places the attack on 28/08'
        },
        'f5.freguesia': {
          texto: 'The parish of Nossa Senhora de Belém de Guarapuava was founded on ' +
                 '<strong>9 December 1819</strong>.',
          fonte: 'Project chronology'
        },
        'f5.aldeamento': {
          texto: 'The Atalaia mission settlement was destroyed in 1825.',
          fonte: 'Marcondes (1998)'
        }
      }
    },

    hub: {
      tituloAba: 'Frontiers of Fire — The Guarapuava Saga',
      titulo: 'Frontiers of Fire<br>The Guarapuava Saga',
      subtitulo: 'Atalaia stockade, 1810. Six scenes on the conquest and settlement ' +
        'of the Guarapuava grasslands — each one a decision, seen from more than one side.',
      partida: 'Your run',
      rotProgresso: 'Decisions taken',
      rotTerreno: 'Tactical ground (Decision 5)',
      rotLado: 'Side in the fight (Decision 6)',
      progresso: '{n} of {total}',
      naoDecidido: 'not decided yet',
      comecar: 'Start with the first scene',
      continuar: 'Continue: {nome}',
      reiniciar: 'Restart the run',
      confirmaReinicio: 'Click again to clear the decisions taken in this run',
      marca: {
        feita: 'played',
        proxima: 'next',
        aberta: 'open'
      },
      notaFato: '<strong>The documented outcome does not change with your choice.</strong> ' +
        'The <em>fortim</em> holds against the attack of 29 August 1810 whichever path you take. ' +
        'What your decisions change is the tactical state the detachment arrives in — how many ' +
        'units, what ground, which side you fight on, and how much supply.',
      notaKatui: '<strong>Katui</strong> is a fictional composite, and the game says so in its ' +
        'own text: no Kaingang leader is named in the records for these scenes — "Pahi", in the ' +
        'accounts, is a title, not a personal name.',
      rodape: 'Historiographical sources and art decisions are in',
      verAbertura: 'Watch the opening'
    },

    // A trilha que toca baixa durante a partida — ver src/shared/trilha.js.
    trilha: {
      ligar: 'Turn the music on',
      desligar: 'Turn the music off',
      desligada: 'sound off'
    },

    // -----------------------------------------------------------------
    // A abertura. As dez pranchas sao arte do autor e trazem o texto em
    // PORTUGUES desenhado dentro da imagem — nao ha como traduzir um
    // pixel. Em ingles, o que segue entra como legenda numa tira sobre a
    // prancha; e um resumo fiel de cada painel, nao a sua traducao
    // palavra por palavra.
    // -----------------------------------------------------------------
    abertura: {
      rotulo: 'Game opening',
      pular: 'Skip opening',
      prancha: 'Plate {n}',
      somDesligado: 'sound off',
      somLigar: 'Turn the music on',
      somDesligar: 'Turn the music off',
      alt: {
        capa: 'Cover: Frontiers of Fire — The Guarapuava Saga',
        antesDaCoroa: 'Kaingang warriors above the Koran-bang-re grasslands',
        rio1808: 'The Portuguese court lands at Rio de Janeiro, 1808',
        jesuitas: 'Jesuit missionaries before a Kaingang group',
        cartas: 'A rancher writes, the corral and the grasslands behind him',
        duasCoroas: 'A boundary marker raised on the grassland, watched from a distance',
        cartaRegia: 'Dom Joao signs the Carta Regia of 5 November 1808',
        botelho: 'The camp of the 1771 expedition, watched from the high ground',
        comandante: 'Diogo Pinto de Azevedo Portugal sets out from Curitiba, 1809',
        mapa: 'Expedition map: Curityba, Sao Felipe, Linhares, Atalaya'
      },
      legenda: {
        // A capa traz o nome DESENHADO em portugues, e nao ha como traduzir
        // um pixel. Em ingles a legenda diz o nome em ingles; em portugues
        // ela fica vazia, porque seria repetir o que ja esta ali.
        capa: 'Frontiers of Fire — The Guarapuava Saga',
        antesDaCoroa: 'Before the Crown: the Kaingang already held the Koran-bang-re grasslands. ' +
          'Came, Votoron and Dorin formed groupings with allies and rivals of their own.',
        rio1808: '1808: the Portuguese court reaches Rio de Janeiro, fleeing the Napoleonic wars. ' +
          'From Brazil, Dom Joao comes to govern a territory vast and little known to the Crown.',
        jesuitas: 'The 1600s: Jesuits make contact with Kaingang groups in the south. The meeting ' +
          'is brief — it leaves no lasting mission and no lasting conversion.',
        cartas: 'Letters from the interior: ranchers report lost cattle and unsafe roads. They ' +
          'call "empty" land the Kaingang have long inhabited.',
        duasCoroas: 'Between two crowns: Guarapuava lay between Portuguese and Spanish claims. To ' +
          'the Kaingang these were borders imposed on a territory they already lived in.',
        cartaRegia: '5 November 1808: Dom Joao answers with a Carta Regia declaring war on the ' +
          '"barbarous Indians". The decision is taken far from those who would face its consequences.',
        botelho: '1771-72: Afonso Botelho\'s expedition enters the Guarapuava grasslands and meets ' +
          'the Kaingang. After losses, it falls back. The grasslands remain Kaingang.',
        comandante: 'The commander returns: Diogo Pinto de Azevedo Portugal had been on Botelho\'s ' +
          'expedition 36 years before. In August 1809 he leaves Curitiba to retrace that road.',
        mapa: 'From Curityba to Atalaya, across the Serra da Esperanca.'
      }
    },

    // -----------------------------------------------------------------
    // Nomes de cena, usados pelo hub
    // -----------------------------------------------------------------
    cena: {
      '01': {
        nome: 'The Field of Hope',
        meta: '22 November 1810 — Decision 1: the harvest under escort'
      },
      '02': {
        nome: 'The First Encounter',
        meta: 'June 1810 — Decision 3: how to receive the first visit'
      },
      '03': {
        nome: "The Priest's Order",
        meta: 'Decision 4: enforce the threat, or not — colonial and Kaingang readings'
      },
      '04': {
        nome: 'Where to Settle',
        meta: 'Decision 5: the site decides the ground of the battle before it starts'
      },
      '05': {
        nome: 'Whom to Side With',
        meta: 'Decision 6: which side you fight on — a locked choice'
      },
      '06': {
        nome: 'The Battle of Atalaia',
        meta: '29 August 1810 — consumes the ground and the side you chose'
      },
      '11': {
        nome: 'Curitiba to São Felipe',
        meta: '1809–1810 — Phase 1: the eight works that get the march moving'
      }
    },

    // -----------------------------------------------------------------
    // Interface comum às cenas
    // -----------------------------------------------------------------
    // Gaveta lateral, comum a todas as cenas
    gaveta: {
      rotulo: 'Decisions and sources panel',
      titulo: 'The decision',
      verMapa: 'See the map ›',
      resultado: 'What happened'
    },

    ui: {
      voltarIndice: '← Scene index',   // caractere literal: o bind usa textContent
      tentarOutra: 'Try another decision',
      proximo: 'Next ›',   // caractere literal: o bind usa textContent
      fonte: 'Source',
      oQueMuda: 'What changes for you'
    },

    // -----------------------------------------------------------------
    // Cena 01 — A Roça da Esperança / The Field of Hope
    // -----------------------------------------------------------------
    s01: {
      gavetaTitulo: 'Decision 1 — the harvest',
      tituloAba: 'The Field of Hope — 22 November 1810',
      lugar: 'Planting fields below the Serra da Esperança',
      data: '22 November 1810',
      hud: {
        suprimento: 'Supply',
        tensao: 'Guard tension',
        dias: 'Time before the sun burns the maize'
      },
      caption: 'The <em>roças</em> — cleared planting fields — lie some 50&nbsp;km from the ' +
        'Atalaia <em>abarracamento</em>. Behind them, Morro Morungava marks the skyline of the ' +
        'Serra da Esperança. Commander Diogo Pinto is away, fetching provisions at Linhares.',
      letter: 'Twelve people are setting out now to bring in the maize from the Esperança field. ' +
        'Two escorts cover the ground — one of them thirty men strong. That morning, Kaingang ' +
        'smoke was sighted near the gap in the heavy timber.',
      prompt: 'You are Father Chagas Lima, the chaplain commanding the detachment while Diogo ' +
        'Pinto is away. The first field is ripe, but rats have already taken part of the maize, ' +
        'and there is smoke on the horizon. The twelve field hands are waiting on your order.',
      escolhas: {
        agora: 'Send all twelve to the harvest now' +
          '<span class="tag">Saves the maize before the sun takes it — but the escort is ' +
          'stretched across the whole field, and the next battle opens with fewer men on ' +
          'guard</span>',
        esperar: 'Wait for the commander to bring reinforcements from Linhares' +
          '<span class="tag">More safety now — but maize lost is maize gone, and supply short ' +
          'today is supply short in the battle</span>',
        dividir: 'Split it into two shifts, under a reinforced escort' +
          '<span class="tag">Middling on every count — less risk now, less maize saved, more ' +
          'days spent</span>'
      },
      outcomes: {
        agora: {
          text: 'All twelve go into the field at once. The maize is saved before the sun can ' +
            'burn it — but the escort, stretched the length of the planting, covers no one ' +
            'completely. This detachment reaches the August confrontation with more food stored ' +
            'and more men on edge.',
          delta: 'Supply high, Tension high, Nearly all the maize saved'
        },
        esperar: {
          text: 'No one goes into the field today. The escort stays tight and rested, but the ' +
            'maize sits another day in the sun and among the rats. This detachment reaches the ' +
            'August confrontation with calmer troops and less food in the granary.',
          delta: 'Supply low, Tension low, Maize at risk'
        },
        dividir: {
          text: 'Six go now, under a reinforced escort; the other six wait for the next run. ' +
            'This detachment reaches the August confrontation middling in everything: neither ' +
            'well fed nor worn out from standing watch.',
          delta: 'Supply medium, Tension medium, Maize partly saved'
        }
      },
      reveal: '<span class="label">What the letter actually records</span>' +
        'Chagas Lima wrote to Diogo Pinto to say that twelve field hands were already on their ' +
        'way to the harvest, with two escorts — one of thirty men — and asked for caution: ' +
        'Kaingang smoke had been sighted that morning, and the timber sawing was starting the ' +
        'same day. Rats had already taken part of the planted maize.' +
        '<br><br>' +
        'Source: letter from Francisco das Chagas Lima to Diogo Pinto de Azevedo Portugal, ' +
        '22 November 1810, transcribed in Arthur Martins Franco, <em>Diogo Pinto e a Conquista ' +
        'de Guarapuava</em> (1943), cited in Fabio Pontarolo, <em>Terra, trabalho e resistência ' +
        'na fronteira agrária</em> (UNIOESTE, 2019).' +
        '<br><br>' +
        '<span class="label" style="margin-top:10px">What changes for you</span>' +
        'The numbers above do not vanish. Supply, tension and days are the state this ' +
        'detachment carries into the August confrontation — the documented outcome (the attack ' +
        'comes, and is repelled) does not change, but how many units you have, and how much ' +
        'they can take, does.'
    },

    // -----------------------------------------------------------------
    // Cena 02 — O Primeiro Encontro / The First Encounter
    //
    // As duas frases entre aspas no português (a "elevação de 40 palmos" e
    // "Vieram os índios reconhecer as armas") são citações que o guia de
    // estilo manda parafrasear a menos que tenham sido conferidas palavra
    // por palavra. Aqui elas ficam no original em português, entre aspas,
    // com a tradução ao lado — que é a prática correta para citação e não
    // inventa uma versão inglesa como se fosse a fonte.
    // -----------------------------------------------------------------
    s02: {
      gavetaTitulo: 'Decision 3 — the first visit',
      tituloAba: 'The First Encounter — Atalaia stockade, 1810',
      lugar: 'Atalaia stockade, Guarapuava grasslands',
      data: 'days after 17 June 1810',
      hud: {
        confianca: 'Trust',
        informacao: 'Information revealed'
      },
      caption: 'The <em>fortim</em> went up only recently — described at the time as an ' +
        '"elevação de 40 palmos sobre quatro esteios", a rise of forty palms on four posts — ' +
        'and the timber is still new. Away in the distance, the woods the Kaingang group came from.',
      letter: '"Vieram os índios reconhecer as armas" — the Indians came to look over the ' +
        'weapons: that is how Father Chagas Lima described, years later, the first visit of the ' +
        'Camé to the <em>abarracamento</em>, a few days after the detachment reached the grasslands.',
      prompt: 'You are Father Chagas Lima, chaplain of the detachment. A group of Kaingang has ' +
        'come up to the stockade and is watching, in silence, the muskets propped against the ' +
        'palisade. No one has raised anything yet. How do you receive this visit?',
      escolhas: {
        exibir: 'Leave the weapons in plain sight, deliberately' +
          '<span class="tag">They leave knowing exactly what they would be facing — and they may ' +
          'not come back on friendly terms</span>',
        esconder: 'Pull the muskets in before they come any closer' +
          '<span class="tag">They do not see what you have — but they can just as well read that ' +
          'as your having something to hide</span>',
        desarmado: 'Go out to meet them with nothing in your hands' +
          '<span class="tag">The most open gesture available — and no one yet knows whether they ' +
          'will read it as respect or as weakness</span>'
      },
      outcomes: {
        exibir: {
          text: 'You have the muskets laid out in plain view, lined up along the palisade. They ' +
            'look, they count, and they say nothing. There is no way to tell whether what they ' +
            'carry away with them is respect or the beginning of a calculation.',
          delta: 'Trust low, Information revealed high'
        },
        esconder: {
          text: 'The muskets disappear into the <em>abarracamento</em> before the group gets ' +
            'close. They notice the haste. One of them points at the empty spot along the ' +
            'palisade and says something to the others.',
          delta: 'Trust medium, Information revealed low'
        },
        desarmado: {
          text: 'You go out to meet them with open hands, carrying nothing. A silence longer ' +
            'than expected. In the end one of them steps forward first — but it is still not ' +
            'possible to tell whether that was courage or disregard for the risk.',
          delta: 'Trust high, Information revealed medium'
        }
      },
      reveal: '<span class="label">What the priest wrote, fifteen years later</span>' +
        'Chagas Lima recorded that, a few days after the stockade was set up, Indians came to ' +
        'the <em>abarracamento</em> and looked over the Portuguese weapons. He did not describe ' +
        'the tone of the encounter in any more detail than that.' +
        '<br><br>' +
        'Source: Francisco das Chagas Lima, <em>Memória sobre o Descobrimento e Colônia de ' +
        'Guarapuava</em> (1842), written around 1827 — fifteen years after the events it describes.' +
        '<br><br>' +
        '<span class="label" style="margin-top:10px">This is not the Esperança letter</span>' +
        'That one was an official dispatch of the moment, written in the heat of the hour. This ' +
        'is late recollection, by the one man who decided what was worth telling. The scene ' +
        'happened; what it meant to the people doing the visiting, we have only through the word ' +
        'of the people visited.' +
        '<br><br>' +
        '<span class="label" style="margin-top:10px">What changes for you</span>' +
        'Trust and information revealed do not disappear here — they are what this detachment ' +
        'carries into the scene of the women at the <em>abarracamento</em>, and into the August ' +
        'confrontation.'
    },

    // -----------------------------------------------------------------
    // Cena 03 — A Ordem do Padre / The Priest's Order
    //
    // Os arrays de `choices` são fundidos por índice: a tradução traz só
    // label, tag e outcome.text/delta. Os `id`, os ícones e os números do
    // efeito mecânico continuam vindo do português, num lugar só.
    //
    // O episódio das mulheres no abarracamento é tratado SÓ EM TEXTO, aqui
    // como no português. Nenhuma figura feminina é desenhada em cena
    // nenhuma deste jogo, e essa regra não muda com o idioma.
    // -----------------------------------------------------------------
    s03: {
      gavetaTitulo: "Decision 4 — the priest's order",
      tituloAba: "The Priest's Order — Atalaia abarracamento, 1810",
      lugar: 'Atalaia abarracamento, Guarapuava grasslands',
      data: 'days after 17 June 1810',
      botaoColonial: 'Colonial reading — Father Chagas Lima',
      botaoKaingang: 'Kaingang reading — Katui',
      hud: {
        autoridade: "Chaplain's authority",
        atrito: 'Friction with the troops',
        leituraRecusa: 'Reading of the refusal',
        tensao: 'Tension with the newcomers'
      },
      lentes: {
        colonial: {
          note: 'You decide as Father Francisco das Chagas Lima, chaplain of the expedition.',
          caption: 'At the Atalaia abarracamento, a few days after the arrival, Father ' +
            'Chagas Lima faces an order only he has the authority to give — and no military ' +
            'power to enforce on his own.',
          letter: 'Women were brought to the abarracamento. Chagas Lima promised to ' +
            'excommunicate anyone who touched them. The threat was made in front of the troops — ' +
            'what he does next is a separate decision.',
          prompt: 'You are Father Chagas Lima. You have already announced the threat of ' +
            'excommunication. But announcing is not the same as enforcing, and the troops are ' +
            'watching what you do now.',
          choices: [
            {
              label: 'Enforce the excommunication publicly, on the spot',
              tag: 'The order becomes unmistakable — and so does the fact that from now on you ' +
                'are the one holding back what the troops want',
              outcome: {
                text: 'You declare the excommunication in front of everyone. Some obey out of ' +
                  'faith, others out of caution — but no one forgets who set the limit, or that ' +
                  'it was set in public.',
                delta: "Chaplain's authority high, Friction with the troops high"
              }
            },
            {
              label: 'Make no scene now — record the case for later',
              tag: 'The order still stands on paper, but no one saw it enforced in front of ' +
                'witnesses',
              outcome: {
                text: 'You write the episode down without a public confrontation. The threat ' +
                  'stays on record, but anyone minded to ignore it now has no one standing in ' +
                  'the way.',
                delta: "Chaplain's authority low, Friction with the troops low"
              }
            },
            {
              label: "Take the case to the expedition's Junta",
              tag: 'Gains formal backing, if it comes — but hands a distant authority a decision ' +
                'only you were there to take in time',
              outcome: {
                text: 'You refer the case upward instead of deciding alone. The answer may ' +
                  'validate your authority later — but today, at the <em>abarracamento</em>, the ' +
                  'order was left hanging.',
                delta: "Chaplain's authority medium, Friction with the troops medium"
              }
            }
          ],
          revealLabel: "What the priest's memoir records",
          revealText: 'Chagas Lima wrote, some fifteen years later, that women were brought to ' +
            'the <em>abarracamento</em> and that he promised to excommunicate anyone who touched ' +
            'them. He did not describe whether he confronted anyone publicly, whether he backed ' +
            'down before the troops, or whether he sought a superior\'s support — only that the ' +
            'threat was made.<br><br>Source: Francisco das Chagas Lima, <em>Memória sobre o ' +
            'Descobrimento e Colônia de Guarapuava</em> (1842), written around 1827 — fifteen ' +
            'years after the events it describes.',
          changesLabel: 'What changes for you',
          changesText: "The chaplain's authority and the friction with the troops do not " +
            'disappear here — they travel with this detachment into the acts ahead, alongside ' +
            'the other choices already made.'
        },
        kaingang: {
          note: 'You decide as Katui — a fictional character, created for this game, because no ' +
            'individual name reached us for this scene.',
          caption: 'The same scene, seen from somewhere else: women were taken to the camp of ' +
            'the newcomers, and the newcomers refused.',
          letter: 'Chagas Lima recorded the refusal as religious devotion. He did not ask the ' +
            'Kaingang what it meant to them — and the answer that was never given was never ' +
            'written down anywhere.',
          prompt: 'You are Katui. A group took women to the camp of the newcomers. They refused, ' +
            'and one of their priests said something no one there translated. How do you ' +
            'understand that refusal?',
          choices: [
            {
              label: 'A deliberate insult',
              tag: 'There is no misunderstanding here — they decided, and they decided no',
              outcome: {
                text: 'You read the refusal as a direct rejection, a gesture meant to mark ' +
                  'distance. That changes how the group treats any further offer from the ' +
                  'newcomers — and the watch kept on them tightens.',
                delta: 'Reading of the refusal: hostile — Tension high'
              }
            },
            {
              label: 'A strange custom they keep among themselves',
              tag: 'Strange, but with no direct bearing on the people standing in front of them',
              outcome: {
                text: 'You read the refusal as part of a habit of the newcomers — something ' +
                  'internal to their own group, not an answer to you in particular. There is no ' +
                  'reason to react to it now.',
                delta: 'Reading of the refusal: neutral — Tension low'
              }
            },
            {
              label: 'A sign of what this alliance is worth',
              tag: 'It is not about a personal insult — it is about what to expect from them later',
              outcome: {
                text: 'You read the refusal neither as an offence nor as some habit: you read it ' +
                  'as a sign about what is coming. Whatever they promise, something in them ' +
                  'hesitates before what is being offered now — and that weighs on the guard the ' +
                  'group keeps.',
                delta: 'Reading of the refusal: wary — Tension medium'
              }
            }
          ],
          revealLabel: 'What we do not know',
          revealText: 'There is no Kaingang record of this episode. Everything we know comes ' +
            'from Chagas Lima, fifteen years later, and he told only his side: the offer, the ' +
            'refusal, the threat of excommunication. What the refusal meant to the people who ' +
            'made it — whether contempt, custom, or something else — was written down by no one ' +
            'on the other side.<br><br>Katui is a fictional character. The term "Pahi" itself, ' +
            'used in the accounts, is a title of leadership, not a personal name — there is no ' +
            'documented, named leader for this scene.',
          changesLabel: 'What changes for you',
          changesText: 'The reading of the refusal and the tension with the newcomers do not ' +
            'disappear here — they travel with the group into the acts ahead, without erasing ' +
            'that this is a reconstruction, not a record from the other side.'
        }
      }
    },

    // -----------------------------------------------------------------
    // Cena 04 — Onde Ficar / Where to Settle
    //
    // As escolhas da leitura colonial definem o terreno tático que a
    // batalha consome. O campo `terrain` de cada outcome não é traduzido
    // aqui: ele vem do português e passa pela chave compartilhada
    // terreno.*, que o índice e a batalha também usam — um rótulo só, num
    // lugar só.
    // -----------------------------------------------------------------
    s04: {
      gavetaTitulo: 'Decision 5 — where to settle',
      tituloAba: 'Where to Settle — the Atalaia hill, 1810',
      lugar: 'Between Linhares and the Atalaia hill',
      data: 'August 1810, days before the confrontation',
      botaoColonial: 'Colonial reading — Father Chagas Lima',
      botaoKaingang: 'Kaingang reading — Katui',
      hud: {
        terreno: 'Tactical ground',
        exposicao: 'Exposure of the site',
        posicao: 'Starting position',
        corte: 'Supply interdiction'
      },
      lentes: {
        colonial: {
          note: 'You decide as Father Chagas Lima, alongside Lieutenant Rocha Loures — the pair ' +
            'who, according to the records, chose the site against the commander\'s wishes.',
          caption: 'Commander Diogo Pinto wants everything kept at Linhares, by the Campo do ' +
            'Capim. Chagas Lima and Rocha Loures are looking at the hill to the south, a league ' +
            'and a half off — the point the settlers are already starting to call Atalaia.',
          letter: 'The site where the camp settles decides the ground of the battle before the ' +
            'battle starts. Linhares has water and open field. The hill has height and a view ' +
            'over the surroundings. Choosing both points does not solve the problem — someone ' +
            'has to decide where the weapons go.',
          prompt: 'You are Father Chagas Lima. Diogo Pinto prefers Linhares. You and Rocha ' +
            'Loures prefer somewhere else. Where do you fix the main site?',
          choices: [
            {
              label: 'By the water and the field, at Linhares',
              tag: 'Easy supply and open ground — but just as easy to surround from more than ' +
                'one side',
              outcome: {
                text: 'You keep everything by the water. The harvest and the supply lines get ' +
                  'simpler, but open field hides no one — anyone approaching will see the camp ' +
                  'from far off, from any direction.',
                delta: 'Tactical ground: Open field — Exposure high'
              }
            },
            {
              label: 'On top of the hill, defensible and dry',
              tag: 'Harder to supply — but whoever comes up from below is seen first',
              outcome: {
                text: 'You go up the hill. Water and transport get harder, but the place sees ' +
                  'its surroundings before it is seen — the same reason the settlers already ' +
                  'call this point an "atalaia", a watch post.',
                delta: 'Tactical ground: Defensible height — Exposure low'
              }
            },
            {
              label: 'Linhares as the base, the hill as a forward post',
              tag: 'Splits the force between two points — neither ends up as strong as it would ' +
                'have been alone',
              outcome: {
                text: 'You do not pick a single place: Linhares stays as store and rear, the ' +
                  'hill becomes a forward post. You gain flexibility — you lose the strength of ' +
                  'having everything concentrated in one defensible point.',
                delta: 'Tactical ground: Two posts — Exposure medium'
              }
            }
          ],
          revealLabel: 'What the records actually say',
          revealText: 'The definitive site ended up "ao sul de Atalaia, à distância de uma légua ' +
            'e meia" — south of Atalaia, a league and a half away — against the wishes of Diogo ' +
            'Pinto de Azevedo Portugal, who wanted to keep the settlement at Linhares. It was ' +
            'Father Chagas Lima and Lieutenant Antônio da Rocha Loures who settled on the hill. ' +
            'The name Atalaia itself — a word for a watch post — was given because of the high ' +
            'ground chosen for the <em>fortim</em> and the sentry position.<br><br>Source: Almir ' +
            'Antonio de Souza and Jaisson Teixeira Lino, <em>Índios, milicianos e colonos no sul ' +
            'do Brasil: lideranças indígenas e o aldeamento de Atalaia...</em>, <em>História</em> ' +
            '(São Paulo), v.40, 2021.',
          changesLabel: 'What changes for you',
          changesText: 'Tactical ground and exposure of the site do not disappear here — this is ' +
            'the map this detachment brings to the August confrontation. The documented outcome ' +
            '(the stockade rises on the high ground, the attack comes, it is repelled) does not ' +
            'change, but how much the ground helps or hinders does.'
        },
        kaingang: {
          note: 'You decide as Katui — the same fictional character from the abarracamento ' +
            'scene, created to give the story a Kaingang point of view.',
          caption: 'The newcomers are splitting between two points: one by the water, another on ' +
            'top of the hill they have started watching from a distance. The path between the ' +
            'two cuts across the territory your group moves through.',
          letter: 'Where the newcomers settle also decides where you stay. Too close, and you ' +
            'are seen first. Too far, and you lose track of what they are doing. Halfway between ' +
            'their two points, and it is their supply that is at risk.',
          prompt: 'You are Katui. The newcomers are divided between two points, one low and one ' +
            'high. Where does your group position itself before whatever comes next?',
          choices: [
            {
              label: 'Move in close to the stockade, on the height',
              tag: 'Sees up close what they are building — but is also closer to being seen',
              outcome: {
                position: 'Close to the stockade',
                text: 'You come close enough to watch what is going up on the hill. Information ' +
                  'arrives faster and clearer — but so does a slip, and it arrives at them just ' +
                  'as fast.',
                delta: 'Starting position: Close — Supply interdiction low'
              }
            },
            {
              label: 'Keep your distance, back in the woods',
              tag: 'No one sees you — but you cannot tell what is happening over there either',
              outcome: {
                position: 'Distant, watching',
                text: 'You pull back into the woods. You stay out of sight, but also out of ' +
                  'information — whatever the newcomers decide among themselves from now on, you ' +
                  'will only learn afterwards.',
                delta: 'Starting position: Distant — Supply interdiction low'
              }
            },
            {
              label: 'Hold the path between their two points',
              tag: 'Watches neither of them closely — but sits exactly where their supply has to ' +
                'pass',
              outcome: {
                position: 'On the Linhares–Atalaia path',
                text: 'You do not stay near either point — you stay between them. Everything ' +
                  'that has to go from one to the other, after today, passes under your ' +
                  'group\'s eyes.',
                delta: 'Starting position: On the path — Supply interdiction high'
              }
            }
          ],
          revealLabel: 'What the records do not tell',
          revealText: 'The records of Chagas Lima and the later scholarship describe the site the ' +
            'Portuguese chose — the hill, the distance from Linhares, the name given to the ' +
            'place. They do not describe, in the same measure, where the Kaingang groups (Camé, ' +
            'Votorão, Dorin, Xocrén) positioned themselves while this was happening, nor how they ' +
            'read the split between the two Portuguese points.<br><br>Source: same reference as ' +
            'the colonial reading (Souza &amp; Lino, 2021) — the Kaingang reading here is ' +
            'reconstruction, grounded in what is known of the territory, not direct testimony.',
          changesLabel: 'What changes for you',
          changesText: 'Starting position and supply interdiction travel with the group to the ' +
            'August confrontation — without erasing that this reading is built from the ' +
            'territory and the logic of the situation, not from a Kaingang record.'
        }
      }
    },

    // -----------------------------------------------------------------
    // Cena 05 — Com Quem se Alinhar / Whom to Side With
    //
    // Escolha travada: a única decisão do jogo que não se desfaz trocando
    // de leitura. É ela que define o lado com que o jogador luta na
    // batalha.
    // -----------------------------------------------------------------
    s05: {
      gavetaTitulo: 'Decision 6 — whom to side with',
      tituloAba: 'Whom to Side With — Guarapuava grasslands, 1810',
      lugar: 'Guarapuava grasslands',
      data: 'August 1810, the eve of the confrontation',
      hud: {
        aliados: 'Battle allies',
        divida: 'Moral debt',
        ladoBatalha: 'Side in the battle',
        confianca: 'Trust among the groups'
      },
      promptEscolhaLado: 'Camé, Votorão, Dorin and Xocrén are not one bloc. The time has come to ' +
        'choose which side you fight on — this decision, unlike the earlier ones, does not come ' +
        'undone.',
      botaoColonial: 'Fight on the side of the colonial expedition' +
        '<span class="tag">You decide, for the Crown, how to handle the rivalries among the ' +
        'Indigenous groups</span>',
      botaoKaingang: 'Fight on the side of the Kaingang groups' +
        '<span class="tag">You decide, as Katui, whom to ally with in the face of the ' +
        'newcomers\' arrival</span>',
      tentarOutraMesmoLado: 'Try another decision (same side)',
      recomecarOutroLado: 'Start over — choose the other side',
      lados: {
        colonial: {
          banner: 'Side chosen: colonial expedition — locked for Act III',
          caption: 'At the stockade, the news arrives before the dust settles: Camé, Votorão, ' +
            'Dorin and Xocrén do not move as one people, and the rivalry between them can become ' +
            'a weapon or a burden.',
          letter: 'Chagas Lima recorded the groups as distinct, at times rivals to each other — ' +
            'not a single bloc. The Votorão, whom he saw as the closest to the Portuguese, would ' +
            'come to settle inside the stockade itself not long after.',
          prompt: 'You decide for the colonial expedition. The groups are not one. How do you ' +
            'handle that division before the confrontation?',
          choices: [
            {
              label: 'Arm one group against another',
              tag: 'Gains armed hands now — and a debt that alliance collects later',
              outcome: {
                text: 'You hand weapons and backing to one of the groups against its rivals. You ' +
                  'gain reinforcement for the fight that is coming — and a commitment that does ' +
                  'not disappear when the dust settles.',
                delta: 'Battle allies high — Moral debt high'
              }
            },
            {
              label: 'Declare neutrality among them',
              tag: 'Gains no armed hands at all — but also does not buy a war that is not yours',
              outcome: {
                text: 'You take no side in the rivalries among the groups. You reach the ' +
                  'confrontation without Indigenous reinforcement — and with no debt hanging ' +
                  'over you.',
                delta: 'Battle allies low — Moral debt low'
              }
            },
            {
              label: 'Offer the stockade as refuge',
              tag: 'Draws in those fleeing another group, without entering their dispute directly',
              outcome: {
                text: 'You open the stockade to those seeking shelter, without taking sides in ' +
                  'the dispute among the groups. Some settle there — not as allies in war, but ' +
                  'as neighbours inside the palisade.',
                delta: 'Battle allies medium — Moral debt medium'
              }
            }
          ],
          revealLabel: 'What the records actually say',
          revealText: 'Chagas Lima named the groups of the region — Camé, Votorão, Dorin, Xocrén ' +
            '— as distinct and at times rivals to one another. The Votorão, whom he described as ' +
            '"semi-bárbaros", semi-barbarians, came to settle inside Fortim Atalaia not long ' +
            'after its founding — not through a formally recorded war pact, but through a ' +
            'closeness that consolidated over time.<br><br>Source: Almir Antonio de Souza and ' +
            'Jaisson Teixeira Lino, <em>Índios, milicianos e colonos no sul do Brasil...</em>, ' +
            '<em>História</em> (São Paulo), v.40, 2021; Fabio Pontarolo, <em>Terra, trabalho e ' +
            'resistência na fronteira agrária</em> (UNIOESTE, 2019).',
          changesLabel: 'What changes for you',
          changesText: 'Battle allies and moral debt stay locked for the August confrontation. ' +
            'Unlike the earlier decisions, this one does not come undone by switching readings — ' +
            'the side you chose here is the side you fight on.'
        },
        kaingang: {
          banner: 'Side chosen: Kaingang groups — locked for Act III',
          caption: 'Katui hears what he already knew: Camé, Votorão, Dorin and Xocrén will not go ' +
            'to war as one people. The question is not whether they will fight — it is alongside ' +
            'whom.',
          letter: 'The rivalries among the groups are older than the arrival of the newcomers. ' +
            'The war that is coming does not create that division — it only decides what each ' +
            'group does with it.',
          prompt: 'You are Katui. Camé, Votorão, Dorin and Xocrén are not a bloc. This choice ' +
            'decides which side you fight on.',
          choices: [
            {
              label: 'Ally with the whites against a rival',
              tag: 'Gains protection now — and chooses to fight alongside the ones who arrived ' +
                'last',
              outcome: {
                text: 'You ally with the expedition against a rival group. You gain weapons and ' +
                  'protection against the long-standing enemy — and you enter the newcomers\' ' +
                  'war as part of it, not as onlookers.',
                delta: 'Side in the battle: with the expedition — Trust among the groups low',
                side: 'With the expedition'
              }
            },
            {
              label: 'Seek an alliance among the Kaingang groups themselves',
              tag: 'Harder to build — but does not depend on whoever just arrived',
              outcome: {
                text: 'You try to unite Camé, Votorão, Dorin and Xocrén against what threatens ' +
                  'all of them, not just one. It is harder to sustain — old rivalries do not ' +
                  'vanish by decree — but it does not tie the group to another people\'s war.',
                delta: 'Side in the battle: Kaingang alliance — Trust among the groups high',
                side: 'Kaingang alliance'
              }
            },
            {
              label: 'Withdraw to the west',
              tag: 'Avoids the war nearby — but gives up the territory in dispute',
              outcome: {
                text: 'You pull back, leaving the confrontation to others. No one from your group ' +
                  'enters the war that is coming — but the territory left behind does not come ' +
                  'back with the withdrawal.',
                delta: 'Side in the battle: out of the fight — Trust among the groups medium',
                side: 'Out of the fight (withdrawal)'
              }
            }
          ],
          revealLabel: 'What the records do not tell',
          revealText: 'The records of Chagas Lima name the groups and describe the observable ' +
            'outcome — the Votorão close to the stockade, other groups further off. They do not ' +
            'describe the internal deliberation among Camé, Votorão, Dorin and Xocrén, nor how ' +
            'each decided what to do in the face of the expedition. That part is reconstruction, ' +
            'grounded in the logic of the situation, not direct testimony.<br><br>Source: same ' +
            'reference as the colonial side (Souza &amp; Lino, 2021; Pontarolo, 2019).',
          changesLabel: 'What changes for you',
          changesText: 'Side in the battle and trust among the groups stay locked for the August ' +
            'confrontation. Unlike the earlier decisions, this one does not come undone by ' +
            'switching readings — the side you chose here is the side you fight on.'
        }
      }
    },

    // -----------------------------------------------------------------
    // Cena 06 — A Batalha do Fortim Atalaia / The Battle of Atalaia
    // -----------------------------------------------------------------
    s06: {
      tituloAba: 'The Battle of Atalaia — 29 August 1810',
      lugar: 'Atalaia stockade',
      data: '29 August 1810',
      gavetaConfig: 'Before the battle',
      gavetaBatalha: 'The battle',
      grupoDificuldade: 'Difficulty',
      grupoTerreno: 'Tactical ground (Decision 5)',
      grupoLado: 'Your side (Decision 6)',
      // Rotulos do cursor de dificuldade: so o nome do nivel. O resumo de
      // efetivo logo abaixo e que diz o que cada posicao significa.
      nivel: { facil: 'Easy', medio: 'Medium', dificil: 'Hard' },
      opt: {
        campoAberto: 'Open field<span class="tag">No defensive bonus — more lines of attack</span>',
        altoDefensavel: 'Defensible height<span class="tag">Defenders take reduced damage</span>',
        doisPostos: 'Two posts<span class="tag">Defence divided — half the garrison arrives ' +
          'late</span>',
        defender: 'Hold the stockade<span class="tag">You command soldiers, militia and the ' +
          'workers inside the palisade</span>',
        atacar: 'Attack the stockade<span class="tag">You command the group hidden somewhere on ' +
          'the map</span>'
      },
      herdado: {
        prefixo: 'From your run: {lista}.',
        conector: ' and ',
        terreno: '<strong>{v}</strong> ground, from Decision 5',
        lado: 'the <strong>{v}</strong> side, from Decision 6'
      },
      lado: {
        colonial: 'colonial expedition',
        kaingang: 'Kaingang groups'
      },
      // O que cada decisão anterior faz na batalha.
      efeito: {
        alimento: '<strong>{v}</strong> food already in the store, from the maize saved in Decision 1',
        madeira: '<strong>{v}</strong> wood in stock, from the supply line in Decision 5',
        semente: '<strong>{v}</strong> seeds kept back from the same field — enough for {n} plots',
        tensaoAlta: 'Tense troops: the garrison chases further from its post',
        tensaoBaixa: 'Calm troops: the garrison holds the line of the wall',
        tensaoMedia: 'Troops under ordinary strain',
        infoAlta: 'The watch knows where they come from: it sees further from the tower',
        infoBaixa: 'Little information: the column is only sighted up close',
        infoMedia: 'Ordinary word about what comes through the woods',
        confiancaAlta: 'The assault takes longer to come',
        confiancaBaixa: 'The assault comes sooner',
        confiancaMedia: 'The assault comes when expected',
        autoridadeAlta: 'Militia and workers hold out longer',
        autoridadeBaixa: 'Militia and workers give way sooner',
        autoridadeMedia: 'Militia and workers as usual',
        ataqueMaior: 'The assault comes <strong>{v}% larger</strong>',
        ataqueMenor: 'The assault comes <strong>{v}% smaller</strong>'
      },
      iniciar: 'Start the battle',
      avisoIdioma: 'The battle is under way. Switching language restarts the battle from ' +
        'the beginning. Click again to switch.',
      hud: {
        minhas: 'Your combatants',
        trabalhadores: 'Workers',
        inimigos: 'Enemies in sight',
        muralha: 'Palisade',
        // O quarto chip troca conforme o lado: quem ataca nao tem muralha.
        aldeia: 'Village'
      },
      // Quem entra em campo com o lado e a dificuldade escolhidos.
      resumo: {
        fortim: 'At the stockade',
        colonial: '{s} soldiers, {m} militia, {d} mounted dragoons and {t} workers (who do not fight)',
        ataque: 'In the attack',
        kaingang: '{c} in close combat and {a} with bow and arrow'
      },
      instrucoes: 'Click one of your units (or drag to select several) and click an empty spot to ' +
        'move, or an enemy to attack. <strong>Ctrl+click</strong> adds units to the group; ' +
        '<strong>Alt+click, double click or the T key</strong> selects everyone of the same type, ' +
        'across the whole map. With a worker selected, click a ' +
        'tree to cut wood, a fruit tree to gather, game to hunt, the river or the lagoon to fish, ' +
        'or use <strong>Plant a maize field</strong> and click where to plant. ' +
        '<strong>The workers wait for orders</strong> — without one they wait by the gate. With ' +
        'the priest selected, <strong>Catechise</strong> and a click on someone who lives in the ' +
        'village. Click the gate ' +
        'to open or close it — the dragoons are only of use outside the palisade. Right click ' +
        'clears the selection. Trees and rocks block the way: go around them. <strong>The river ' +
        'and the lagoon cannot be swum</strong> — only forded, where the stones show in the ' +
        'bed. Move near the edge ' +
        'of the screen, or the <strong>arrow keys</strong>, to scroll the map. ' +
        '<strong>Spacebar</strong> pauses and resumes. With anyone selected, the footer shows ' +
        'their record and the orders available; a fighter has two stances, ' +
        '<strong>attack on sight</strong> and <strong>hold for orders</strong>. ' +
        '<strong>Your people eat</strong>: the food in your store goes down on its own, and ' +
        'once it is empty everyone starts losing health — the maize chip lights up before ' +
        'that. Both sides gather from the same woods, and what one strips the other will not ' +
        'find. Click your <strong>centre of life</strong> — the commander\u2019s house in the ' +
        'yard, or the oca-grande in the middle of the village — to raise new people; on the ' +
        'stockade side a worker can also put up the <strong>barracks</strong>, and only from ' +
        'it do soldiers and dragoons come. The <strong>chaplain treats the wounded</strong> ' +
        'too, as the paj\u00e9 does. On an <strong>araucaria</strong> there is a choice, and it ' +
        'lives in the console of whoever will carry it out: <strong>Pinhão</strong> gathers food ' +
        'and leaves the tree standing — you can fell it later, once the crop runs out — and ' +
        '<strong>Timber</strong> fells it at once and loses the pinhão for good. Pinhão is the ' +
        'default. Click a <strong>maned wolf</strong> with a gatherer selected and it becomes game.',
      // Rodape da unidade: rotulo curto sob o icone, e a ficha.
      acao: {
        torre: '2nd tower',
        muralha: 'Palisade',
        consertarTorre: 'Tower',
        roca: 'Maize',
        catequizar: 'Catechise',
        curar: 'Heal',
        quartel: 'Barracks',
        oca: 'Oca',
        // "Pinhão" fica no original: e a semente da araucaria, e "pine nut"
        // nomeia outra coisa no ingles corrente.
        pinhao: 'Pinhão',
        madeira: 'Timber',
        alimento: 'food',
        derruba: 'fells it',
        cancelar: 'Cancel',
        atacar: 'Attack',
        esperar: 'Hold',
        clique: 'click',
        aoVer: 'on sight',
        ordem: 'on order'
      },
      tipo: {
        soldado: 'Soldier', miliciano: 'Militiaman', dragao: 'Mounted dragoon',
        kaingang: 'Kaingang', arqueiro: 'Kaingang archer', torre: 'Watchtower',
        canhao: 'Cannon',
        trabalhador: 'Worker', aldeao: 'Villager', padre: 'Chaplain',
        paje: 'Pajé (kujà)',
        aldeiaMulher: 'Village woman', aldeiaCrianca: 'Village child',
        // "Oca-grande" fica no original: e a casa comunal kaingang, e
        // "great hut" nao nomeia a mesma coisa. O ingles ganha a glosa.
        ocaGrande: 'Oca-grande (great house)',
        oca: 'Oca (dwelling)',
        casaComando: 'Commander\u2019s house', quartel: 'Barracks'
      },
      arma: {
        mosquete: 'Musket', espada: 'Sword', maos: 'Bare hands',
        arco: 'Bow and arrow', guarda: 'Tower watch',
        canhao: 'Field piece'
      },
      ficha: {
        misto: 'Mixed selection', tipos: 'Kinds', vida: 'Health', arma: 'Weapon',
        letalidade: 'Lethality', alcance: 'Reach', cadencia: 'Rate',
        papel: 'Role', naoCombate: 'does not fight', passo: 'Pace',
        carrega: 'Carrying', postura: 'Stance',
        predio: 'raises people', formaQue: 'Raises', formando: 'In training',
        naArvore: 'On an araucaria', pinhao: 'gathers pinhão', derruba: 'fells it'
      },
      postura: {
        ataque: 'attacks on sight', espera: 'holds for orders', mista: 'split'
      },
      barraTrabalhadores: 'Workers',
      barraCapelao: 'Chaplain',
      // Barra de comandos ao pe da tela: o corpo do botao leva so o custo,
      // e a explicacao vai na dica (dica.*). Com o texto inteiro no botao,
      // as duas barras empilhadas comiam um quinto da tela.
      catequizar: 'Catechise<span class="tag">click on whom</span>',
      pausar: 'Pause',
      continuar2: 'Resume',
      construirTorre: 'Build a 2nd tower<span class="tag">100 wood</span>',
      consertarMuralha: 'Repair the palisade<span class="tag">40 wood</span>',
      consertarTorre: 'Repair the tower<span class="tag">60 wood</span>',
      plantarRoca: 'Plant a maize field<span class="tag">click where</span>',
      dica: {
        construirTorre: 'Another point of automatic defence, on the side opposite the tower ' +
          'that already stands.',
        consertarMuralha: 'Repairs or closes the worst-damaged stretch of palisade.',
        consertarTorre: 'Puts out the fire on the tower and rebuilds the battered posts.',
        plantarRoca: 'Click where to plant — the ears take a while to come in.',
        catequizar: 'Click someone who lives in the village — the priest walks there, and the ' +
          'odds come from the authority in Decision 4.',
        curar: 'Click one of your own who is wounded — the pajé or the chaplain walks there ' +
          'and treats them.',
        quartel: 'Raises the barracks in the yard — soldiers and dragoons come out of it.',
        oca: 'Raises a new oca on the village ground — more people for the village come out of it.',
        pinhao: 'On an araucaria, gathers the pinhão: food, and the tree stays standing.',
        derrubar: 'On an araucaria, fells the tree: timber, and the pinhão is lost for good.',
        cancelar: 'Cancels the training under way and gives back what was paid.',
        madeira: 'Wood in your store',
        alimento: 'Food in your store — when it runs out, your people starve',
        semente: 'Seed saved — every new maize field costs a handful',
        postAtaque: 'On seeing an enemy within reach of its post, it advances on its own.',
        postEspera: 'Holds its post and attacks only when you order it to.'
      },
      outraBatalha: 'New battle',
      fimIndice: 'Scene index ›',   // caractere literal: o bind usa textContent
      perspectiva: {
        colonial: 'holding the stockade',
        kaingang: 'attacking the stockade'
      },
      manchetes: {
        colonial: {
          vitoria: 'Your garrison held — the attack on the stockade was repelled.',
          derrota: 'Your garrison was wiped out — the stockade fell this time.'
        },
        kaingang: {
          vitoria: 'Your group held — the stockade was taken.',
          derrota: 'Your group was wiped out — the attack did not get through this time.'
        }
      },
      revelaTitulo: 'What the records actually say',
      revelaTexto: 'Fortim Atalaia came under attack on 29 August 1810 and held — the garrison ' +
        'repelled the assault, and the stockade remained occupied in the years that followed, ' +
        'despite the disputes that continued until around 1819. That documented outcome does not ' +
        'change with what happened in this simulation: here you played {perspectiva}, with the ' +
        'ground and the side you chose — the outcome of the real confrontation is documented ' +
        'regardless of how this particular battle went.',
      usadoTitulo: 'Ground and side used in this battle',
      usadoTexto: 'Tactical ground: {terreno}. Side: {lado}.',
      papel: {
        defensor: 'defender (colonial expedition)',
        atacante: 'attacker (Kaingang group)'
      }
    },

    // -----------------------------------------------------------------
    // Fase 1 — Trajeto Curitiba → São Felipe
    // -----------------------------------------------------------------
    f1: {
      tituloAba: 'Phase 1 — Curitiba to São Felipe',
      lugar: 'Curitiba → São Felipe',
      data: '1809–1810',
      voltarMapa: '← Campaign map',   // caractere literal: o bind usa textContent
      abertura: 'Three hundred leave Curitiba, and a consignment of convicts ' +
        'with them. Between here and São Felipe there is no road: there is only ' +
        'what the expedition manages to raise. <strong>Build the eight ' +
        'objectives</strong> and the march goes on. Somewhere out in this ' +
        "scrub still runs the trail Botelho cut in 1771, for whoever goes " +
        'looking for it.',
      objetivos: 'Objectives',
      pessoas: 'The expedition',
      medRevolta: 'Unrest among the convicts',
      medPaciencia: "Volunteers' patience",
      notaPop: 'The convict was brought here by force: what stirs him is hard ' +
        'labour on top of short rations. The volunteer came for the land he gets ' +
        'at the end: what wears him down is the delay. <strong>Whoever deserts ' +
        'does not come back.</strong>',
      tecnologiasTitulo: 'Forge technologies',
      notaTec: 'None of them is required: the phase can be completed without a ' +
        'single one, only more slowly. Iron is not made here — it came from ' +
        'outside, and what there is, is all there is.',
      intensidade: 'Work intensity',
      nivel: { branda: 'easy', firme: 'steady', forcada: 'driven' },
      instrucoes: '<strong>Click a person</strong> to select them, or ' +
        '<strong>drag</strong> to mark several; <strong>Ctrl+click</strong> adds ' +
        'to the group, <strong>Alt+click or double click</strong> marks everyone ' +
        'of the same kind and <strong>T</strong> marks the lot — the same ' +
        'commands as the battle. With people marked, ' +
        '<strong>click a working face</strong> (the tree or fruit tree with a ring ' +
        'at its foot) to put them to work there, or <strong>click the field</strong> ' +
        'to send them out to look — whoever goes to look sees further than whoever ' +
        'only carries, and only they get through standing scrub. Click the ' +
        '<strong>head of the road</strong> to put them to the axe. Once the road ' +
        'reaches the site, mark workers and use <strong>Raise</strong> in the ' +
        'footer: the works appear right there with their price, and picking one ' +
        'pays the material and opens the building site — <strong>the work itself is raised by the people</strong>, and the ' +
        'marked party goes straight to it. The same list is under Objectives, ' +
        'further down. <strong>Right-click</strong> clears the selection. With no ' +
        'orders at all the expedition works on its own: orders are there to steer ' +
        'the work, not to replace it. The <strong>arrow keys</strong> scroll the map.',
      avisoEstrada: 'São Felipe lies at the end of the road: <strong>no work ' +
        'can be raised before the road reaches the site</strong>. {m} paces to ' +
        'go — mark people and click the head of the road to put more axes on it.',
      menuVazio: 'Nothing left to commission.',
      erguerCurto: 'Raise',
      faltaMaterial: 'Short of material: the cheapest work needs {m} timber and there is {h}. The party gathers on its own.',
      marcados: '{n} marked',
      tipo: {
        degredado: 'Convict', voluntario: 'Volunteer',
        soldado: 'Soldier', miliciano: 'Militiaman', dragao: 'Dragoon'
      },
      attr: {
        papel: 'role', escolta: 'escort', trabalha: 'works', nao: 'no',
        obra: 'on site', picada: 'on the axe', madeira: 'on timber',
        comida: 'on food', carga: 'carrying', indo: 'on the way',
        escoltaN: 'escorting',
        estado: 'state', marchando: 'on the march', semServico: 'no work'
      },
      acao: {
        erguer: 'Raise',
        erguerDica: 'Choose the work to commission: pays the material and opens the site.',
        semEstrada2: 'The road has not reached the site yet.',
        construir: 'To site',
        construirDica: 'Click a building site to put this party to raising it.',
        picada: 'Axe',
        picadaDica: 'Sends this party to the head of the road.',
        explorar: 'Scout',
        explorarDica: 'Click the field: whoever goes to look sees far, and gets through scrub.',
        colher: 'To work',
        colherDica: 'Returns the party to whatever work it finds for itself.',
        voltar: 'Back',
        voltarDica: 'Back to the orders.',
        escoltar: 'To post',
        escoltarDica: 'The escort returns to its place in the column.'
      },
      gavetaTitulo: 'The march',
      pausar: 'Pause',
      continuar: 'Resume',
      pausarDica: 'Pause and resume — space bar.',
      quebrou: 'The game stopped: {msg}. State: {estado}. {onde}',
      semQuadros: 'The game loop has been stopped for {s} seconds, with no error. ' +
        'State: t={t}s, people={g}, timber={m}. If this stays on screen, the freeze is here.',
      obraPronta: '{obra} standing.',
      emObra: 'Under construction: {p}%, {n} working.',
      naObra: '{n} on site',
      semGente: 'nobody on it',
      encomendar: 'Commission it: pays the material and opens the site.',
      semEstrada: 'The road has not reached the site yet.',
      conquistada: 'acquired',
      precisaFerraria: 'Needs the forge standing.',
      semFrente: 'There is nothing left to cut or gather in what is already ' +
        'known. Click the field to send people out — or the expedition stops here.',
      chegouSitio: 'The road has reached the site: here São Felipe goes up.',
      chegouBoca: 'The column has reached the edge of the wild: from here it is axe work.',
      achouBotelho: "Botelho's road found — the 1771 trail, and timber already cut.",
      desertou: 'A convict has deserted. He does not come back.',
      voluntarioFoi: 'A volunteer gave up: the promised land is too far off.',
      fimTitulo: 'Curitiba to São Felipe completed',
      fimResumo: 'Eight works standing, {min} minutes of marching, {d} deserters.',
      fimDerrota: 'The expedition broke up',
      fimDerrotaTexto: 'With no people there is no march: this run ends here. ' +
        '<strong>What is documented does not change because of it</strong> — the ' +
        '1810 expedition reached the fields, Fortim Atalaia was raised on 17 June, ' +
        'held against the assault of 29 August, and the parish was founded on ' +
        '9 December 1819.',
      obras: {
        roca: 'Fields',
        capela: 'Chapel',
        armazem: 'Two storehouses',
        quartel: 'Barracks',
        ferraria: 'Forge',
        farinha: 'Flour houses',
        monjolo: 'Water-driven mills',
        acude: 'Weir'
      },
      tecnologias: {
        ferraduras: {
          nome: 'Horseshoes',
          efeito: 'Loads and people move 22% faster, here and in the phases that follow.'
        },
        espadas: {
          nome: 'Swords',
          efeito: 'The dragoons hit harder in the battle at the stockade.'
        }
      }
    },

    // -----------------------------------------------------------------
    // Vocabulário mecânico partilhado
    // -----------------------------------------------------------------
    terreno: {
      campo_aberto: 'Open field',
      alto_defensavel: 'Defensible height',
      dois_postos: 'Two posts'
    },
    lado: {
      colonial: 'Colonial expedition — hold the stockade',
      kaingang: 'Kaingang — attack the stockade'
    }

  });
})();
