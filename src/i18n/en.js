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
      confirmaReinicio: 'Restarting clears the decisions already taken in this run. Continue?',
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
      rodape: 'Historiographical sources and art decisions are in'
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
      }
    },

    // -----------------------------------------------------------------
    // Interface comum às cenas
    // -----------------------------------------------------------------
    ui: {
      voltarIndice: '← Scene index',   // caractere literal: o bind usa textContent
      tentarOutra: 'Try another decision',
      fonte: 'Source',
      oQueMuda: 'What changes for you'
    },

    // -----------------------------------------------------------------
    // Cena 01 — A Roça da Esperança / The Field of Hope
    // -----------------------------------------------------------------
    s01: {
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
