/* =====================================================================
 * A CAMPANHA — as cinco fases, o mapa e o acervo de fatos
 * ---------------------------------------------------------------------
 * O desenho inteiro está em docs/FASES-DA-CAMPANHA.md, transcrito das
 * notas do autor. Aqui mora só o que o código precisa saber.
 *
 * DUAS DECISÕES DE ARQUITETURA, e as duas economizam estado:
 *
 * 1. O PROGRESSO É DERIVADO, não guardado. Uma fase está concluída quando
 *    todas as cenas dela estão concluídas — e isso o `state.js` já sabe
 *    responder. Guardar "fase 3 concluída" além disso seria uma segunda
 *    fonte de verdade para o mesmo fato, e as duas divergiriam no dia em
 *    que alguém usasse `esquecerCena`.
 *
 * 2. O ACERVO TEM CHAVE PRÓPRIA. Os fatos revelados sobrevivem a
 *    "Recomeçar a partida" de propósito: o jogo existe para que se saiba o
 *    que aconteceu, e perder a campanha custa a campanha, não o que já foi
 *    descoberto. O resto do estado da campanha mora dentro da partida (ver
 *    `campanha` em state.js) e some com ela.
 * ===================================================================== */
(function (global) {
  'use strict';

  var NS = global.Guarapuava = global.Guarapuava || {};
  var CHAVE_ACERVO = 'guarapuava.acervo.v1';

  // ------------------------------------------------------------------
  // As estações do caminho, em coordenadas do MAPA (0 a 1), não do mundo.
  //
  // Geografia ESTILIZADA e fiel na topologia, como ficou acordado: Curitiba
  // a leste, a serra no meio, os campos a oeste. Não são coordenadas reais
  // — não temos fonte para a localização de São Felipe e de Linhares, e
  // fingir precisão cartográfica seria inventar fonte.
  // ------------------------------------------------------------------
  var ESTACOES = {
    curitiba:  { x: 0.885, y: 0.300, nome: 'Curitiba' },
    saoFelipe: { x: 0.660, y: 0.430, nome: 'São Felipe' },
    linhares:  { x: 0.415, y: 0.590, nome: 'Linhares' },
    atalaia:   { x: 0.150, y: 0.470, nome: 'Fortim Atalaia' }
  };

  // ------------------------------------------------------------------
  // AS CINCO FASES.
  //
  // `cenas` são as telas que compõem a fase, NA ORDEM EM QUE ELA AS PEDE —
  // e essa ordem não é a dos arquivos. A campanha reordena: "Onde Ficar"
  // (04) passa a vir antes de "Primeiro Encontro" (02), porque se escolhe
  // onde fixar o sítio, ergue-se o fortim, e o encontro acontece nele.
  //
  // `cenas: []` quer dizer FASE AINDA NÃO CONSTRUÍDA. Ela aparece no mapa
  // com os objetivos e o trecho em traço fantasma, e o botão diz que ela
  // não existe. O mapa não mente sobre o que está pronto.
  // ------------------------------------------------------------------
  var FASES = [
    {
      id: 'F1', de: 'curitiba', a: 'saoFelipe', cenas: [],
      titulo: 'Trajeto Curitiba → São Felipe',
      objetivos: ['Roças', 'Capela', 'Dois armazéns', 'Quartéis', 'Ferraria',
                  'Casas de farinha', 'Monjolos', 'Açude'],
      fatos: ['f1.degredados', 'f1.ferro']
    },
    {
      id: 'F2', de: 'saoFelipe', a: 'linhares', cenas: [],
      titulo: 'Trajeto São Felipe → Linhares',
      objetivos: ['Roça em São Miguel', 'Estrada a partir de São Felipe',
                  'Pontes e aterros', 'Ponte sobre o rio',
                  'Erguer Linhares à margem do rio'],
      fatos: ['f2.estrada']
    },
    {
      id: 'F3', de: 'linhares', a: 'atalaia', cenas: ['01', '04'],
      titulo: 'Trajeto Linhares → Atalaia',
      objetivos: ['Quartel Nova Esperança', 'Subir a serra',
                  'Levar 300 pessoas', 'Chegar aos campos'],
      fatos: ['f3.coranbang', 'f3.efetivo']
    },
    {
      id: 'F4', de: 'atalaia', a: 'atalaia', cenas: ['02', '03'],
      titulo: 'Construir o fortim',
      objetivos: ['Capela', 'Quartéis', 'Armazém', 'Paiol', 'Ferraria'],
      fatos: ['f4.fundacao', 'f4.oratorio']
    },
    {
      id: 'F5', de: 'atalaia', a: 'atalaia', cenas: ['05', '06'],
      titulo: 'A batalha',
      objetivos: ['Proteger o fortim'],
      fatos: ['f5.ataque', 'f5.freguesia', 'f5.aldeamento']
    }
  ];

  // ------------------------------------------------------------------
  // OS FATOS. São a recompensa do jogo: joga-se a fase para saber o que
  // aconteceu. Cada um traz a fonte junto — sem fonte não entra, pela
  // mesma regra que o guia de estilo aplica a tudo o mais.
  // ------------------------------------------------------------------
  var FATOS = {
    'f1.degredados': {
      texto: 'A expedição não era só tropa: levava uma remessa de degredados, ' +
             'puxados à força para o trabalho de abrir caminho e levantar os ' +
             'primeiros ranchos.',
      fonte: 'Marcondes (1998)'
    },
    'f1.ferro': {
      texto: 'O Brasil de 1810 praticamente não produzia ferro. O que a ' +
             'expedição levava vinha já trabalhado, de fora, e era apenas ' +
             'reforjado nas ferrarias do caminho — por isso metal e munição ' +
             'se conservam, e não se fabricam.',
      fonte: 'Fábricas reais de 1810; Ipanema nunca passou de 30 t/ano'
    },
    'f2.estrada': {
      texto: 'Linhares foi erguida à margem do rio, como ponto de apoio no ' +
             'caminho — não como destino. A estrada, as pontes e os aterros ' +
             'entre um ponto e outro eram obra da própria expedição.',
      fonte: 'Notas de projeto, a confirmar em fonte documental'
    },
    'f3.coranbang': {
      texto: 'O território que a expedição chamava de Campos de Guarapuava ' +
             'tinha nome antes dela: <em>Coranbang-rê</em>, "campo grande e ' +
             'claro", em Kaingang.',
      fonte: 'Marcondes (1998)'
    },
    'f3.efetivo': {
      texto: 'A expedição somava cerca de 300 pessoas: 200 soldados, dois ' +
             'canhões, 100 povoadores com gado e pessoas escravizadas, dois ' +
             'padres, prático de medicina, barbeiros, parteira e farinheira.',
      fonte: 'Marcondes (1998)'
    },
    'f4.fundacao': {
      texto: 'O Fortim Atalaia foi erguido em <strong>17 de junho de 1810</strong>. ' +
             'Entre a fundação e o ataque correram setenta e dois dias.',
      fonte: 'Marcondes (1998)'
    },
    'f4.oratorio': {
      texto: 'O primeiro oratório, de taipa, foi levantado pelas pessoas ' +
             'escravizadas que vieram na expedição — a terceira população do ' +
             'acampamento, ao lado da tropa e dos povoadores.',
      fonte: 'Marcondes (1998)'
    },
    'f5.ataque': {
      texto: 'O fortim sofreu um ataque em <strong>29 de agosto de 1810</strong> ' +
             'e <strong>resistiu</strong>. Esse desfecho está documentado e não ' +
             'muda com o que aconteceu na sua partida.',
      fonte: 'Ofício da Junta; Marcondes (1998) situa o ataque em 28/08'
    },
    'f5.freguesia': {
      texto: 'A freguesia de Nossa Senhora de Belém de Guarapuava foi fundada ' +
             'em <strong>9 de dezembro de 1819</strong>.',
      fonte: 'Cronologia do projeto'
    },
    'f5.aldeamento': {
      texto: 'O Aldeamento do Atalaia foi destruído em 1825.',
      fonte: 'Marcondes (1998)'
    }
  };

  // ------------------------------------------------------------------
  // Acervo — chave própria, sobrevive ao recomeço da partida.
  // ------------------------------------------------------------------
  function lerAcervo() {
    try {
      var cru = global.localStorage.getItem(CHAVE_ACERVO);
      var lista = cru ? JSON.parse(cru) : [];
      return Object.prototype.toString.call(lista) === '[object Array]' ? lista : [];
    } catch (e) {
      return [];   // sem storage, ou guardado corrompido: acervo vazio
    }
  }

  function gravarAcervo(lista) {
    try { global.localStorage.setItem(CHAVE_ACERVO, JSON.stringify(lista)); }
    catch (e) { /* sem storage: o acervo vive só nesta sessão */ }
    return lista;
  }

  // ------------------------------------------------------------------
  // Estado da campanha, DERIVADO do progresso das cenas.
  // ------------------------------------------------------------------
  function construida(fase) { return fase.cenas.length > 0; }

  function concluida(fase) {
    if (!construida(fase)) return false;
    var st = NS.state;
    for (var i = 0; i < fase.cenas.length; i++) {
      if (!st.concluida(fase.cenas[i])) return false;
    }
    return true;
  }

  /**
   * A fase corrente: a primeira que ainda não foi concluída. Fases não
   * construídas NÃO travam a fila — a campanha começa jogável na primeira
   * que existe, e as anteriores ficam visíveis como pendência de obra.
   */
  function atual() {
    for (var i = 0; i < FASES.length; i++) {
      if (construida(FASES[i]) && !concluida(FASES[i])) return FASES[i];
    }
    return FASES[FASES.length - 1];
  }

  /** A próxima tela desta fase, ou null se ela já acabou. */
  function proximaCena(faseId) {
    var f = porId(faseId);
    if (!f) return null;
    for (var i = 0; i < f.cenas.length; i++) {
      if (!NS.state.concluida(f.cenas[i])) return f.cenas[i];
    }
    return null;
  }

  function porId(id) {
    for (var i = 0; i < FASES.length; i++) if (FASES[i].id === id) return FASES[i];
    return null;
  }

  /**
   * Onde a expedição está AGORA: a estação de chegada da última fase
   * concluída, ou o ponto de partida se nenhuma foi.
   */
  function posicao() {
    var onde = FASES[0].de;
    for (var i = 0; i < FASES.length; i++) {
      if (concluida(FASES[i])) onde = FASES[i].a;
    }
    return onde;
  }

  var API = {
    ESTACOES: ESTACOES,
    FASES: FASES,
    FATOS: FATOS,

    porId: porId,
    atual: atual,
    proximaCena: proximaCena,
    posicao: posicao,
    construida: construida,
    concluida: concluida,

    /**
     * O estado de cada fase, para a tela desenhar sem repetir regra:
     * 'concluida' | 'atual' | 'futura' | 'aConstruir'.
     */
    estados: function () {
      var corrente = atual();
      return FASES.map(function (f) {
        var e = concluida(f) ? 'concluida'
              : !construida(f) ? 'aConstruir'
              : f.id === corrente.id ? 'atual'
              : 'futura';
        return { fase: f, estado: e };
      });
    },

    /** Os trechos já percorridos, para o mapa pintar. */
    percorrido: function () {
      return FASES.filter(concluida)
                  .filter(function (f) { return f.de !== f.a; })
                  .map(function (f) { return f.id; });
    },

    // --- acervo -----------------------------------------------------
    acervo: lerAcervo,

    sabido: function (fatoId) { return lerAcervo().indexOf(fatoId) !== -1; },

    /** Revela os fatos de uma fase. Devolve só os que são NOVOS. */
    revelar: function (faseId) {
      var f = porId(faseId);
      if (!f) return [];
      var acervo = lerAcervo();
      var novos = f.fatos.filter(function (id) { return acervo.indexOf(id) === -1; });
      if (novos.length) gravarAcervo(acervo.concat(novos));
      return novos;
    },

    /**
     * As fases que acabaram de ser concluídas e cuja mensagem ainda não foi
     * mostrada. É o que dispara o "Trajeto X concluído" uma vez só.
     *
     * O registro do que já foi anunciado mora DENTRO da partida, e some com
     * ela — recomeçar o jogo faz as mensagens voltarem a aparecer, que é o
     * certo. O acervo, não: ele é permanente.
     */
    anunciosPendentes: function () {
      var saco = NS.state.lerCampanha();
      var vistos = saco.anunciadas || [];
      return FASES.filter(concluida)
                  .filter(function (f) { return vistos.indexOf(f.id) === -1; });
    },

    marcarAnunciada: function (faseId) {
      var saco = NS.state.lerCampanha();
      var vistos = saco.anunciadas || [];
      if (vistos.indexOf(faseId) === -1) vistos.push(faseId);
      saco.anunciadas = vistos;
      NS.state.guardarCampanha(saco);
      return vistos;
    }
  };

  NS.campanha = API;
})(typeof window !== 'undefined' ? window : globalThis);
