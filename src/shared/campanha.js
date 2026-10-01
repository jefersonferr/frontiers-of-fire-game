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
  // AS ESTAÇÕES E A ROTA, LIDAS DA PRÓPRIA ARTE.
  //
  // O mapa da campanha é a décima prancha da abertura — o arquivo em
  // MAPA_IMAGEM, logo abaixo —, desenhada pelo autor, e não um mapa que
  // este código inventa. Ela já traz as quatro estações, a rota sinuosa, a
  // Serra da
  // Esperança, o relevo e as araucárias, com as posições próximas das
  // reais.
  //
  // Os números abaixo foram EXTRAÍDOS da imagem, não estimados no olho:
  //
  //   - as estações, por detecção de disco cheio (mancha escura circular
  //     com anel claro em volta), que separa o marcador do texto e das
  //     árvores;
  //   - a rota, por CAMINHO MÍNIMO (Dijkstra) dentro de um corredor entre
  //     cada par de estações, com custo baixo no escuro. As duas tentativas
  //     anteriores — seguir a coluna mais escura, e depois filtrar pela
  //     espessura do traço — subiam para a sombra do relevo no trecho de
  //     São Felipe a Curityba, onde a rota desce forte. O caminho mínimo
  //     acha a linha porque ela é a única coisa CONTINUAMENTE escura ligando
  //     as duas pontas; sombra de montanha não liga nada.
  //
  // Tudo em fração de 0 a 1 da imagem, para o desenho não depender do
  // tamanho em que ela é exibida.
  // ------------------------------------------------------------------
  var MAPA_IMAGEM = 'abertura/slide-10.webp';
  var MAPA_PROPORCAO = 1664 / 936;

  var ESTACOES = {
    curitiba:  { x: 0.9531, y: 0.4081, nome: 'Curityba' },
    saoFelipe: { x: 0.6112, y: 0.1528, nome: 'São Felipe' },
    linhares:  { x: 0.4261, y: 0.2436, nome: 'Linhares' },   // o Cupim, de época
    atalaia:   { x: 0.0715, y: 0.2938, nome: 'Atalaya' }
  };

  // A rota de cada trecho, NA ORDEM DA MARCHA (leste para oeste). O
  // rastreio foi feito ao contrário, que é mais estável, e invertido aqui.
  var ROTA = {
    F1: [[0.9531,0.4090], [0.9447,0.4103], [0.9285,0.4110], [0.9123,0.4055], [0.8960,0.4068], [0.8798,0.4081], [0.8636,0.4011], [0.8474,0.3964], [0.8311,0.3991], [0.8149,0.4028], [0.7987,0.4014], [0.7837,0.3764], [0.7710,0.3547], [0.7596,0.3276], [0.7446,0.3045], [0.7350,0.2756], [0.7242,0.2481], [0.7079,0.2327], [0.6917,0.2258], [0.6755,0.2208], [0.6593,0.2043], [0.6430,0.1961], [0.6268,0.1774], [0.6112,0.1547]],
    F2: [[0.6112,0.1536], [0.6106,0.1537], [0.6022,0.1546], [0.5938,0.1611], [0.5853,0.1720], [0.5769,0.1854], [0.5685,0.1922], [0.5601,0.1953], [0.5517,0.1927], [0.5433,0.1921], [0.5349,0.1968], [0.5264,0.2042], [0.5180,0.2145], [0.5096,0.2286], [0.5012,0.2436], [0.4928,0.2538], [0.4844,0.2584], [0.4760,0.2606], [0.4675,0.2621], [0.4591,0.2628], [0.4507,0.2621], [0.4423,0.2583], [0.4339,0.2506], [0.4261,0.2442]],
    F3: [[0.4261,0.2440], [0.4219,0.2448], [0.4056,0.2482], [0.3894,0.2612], [0.3732,0.2734], [0.3570,0.2818], [0.3407,0.2965], [0.3257,0.3224], [0.3095,0.3378], [0.2933,0.3450], [0.2770,0.3471], [0.2608,0.3513], [0.2446,0.3643], [0.2284,0.3583], [0.2121,0.3382], [0.1959,0.3248], [0.1797,0.3173], [0.1635,0.3235], [0.1472,0.3226], [0.1310,0.3212], [0.1148,0.3129], [0.0986,0.3088], [0.0823,0.3109], [0.0715,0.2959]]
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
      id: 'F1', de: 'curitiba', a: 'saoFelipe', cenas: ['11'],
      titulo: 'Trajeto Curitiba → São Felipe',
      objetivos: ['Roças', 'Capela', 'Dois armazéns', 'Quartéis', 'Ferraria',
                  'Casas de farinha', 'Monjolos', 'Açude'],
      fatos: ['f1.degredados', 'f1.ferro']
    },
    // A localidade e o rio se chamavam CUPIM; Linhares é o nome que ficou.
    // Na tela vale Linhares, e não por gosto: é o que está escrito na
    // prancha que serve de mapa da campanha. Trocar o rótulo aqui faria a
    // lista de fases divergir da carta que o jogador tem na frente. O Cupim
    // sobrevive no nome do rio, onde informa sem confundir.
    {
      id: 'F2', de: 'saoFelipe', a: 'linhares', cenas: [],
      titulo: 'Trajeto São Felipe → Linhares',
      objetivos: ['Roça em São Miguel', 'Estrada de São Felipe a Linhares',
                  'Pontes e aterros', 'Ponte sobre o rio Cupim',
                  'Erguer o povoado de Linhares'],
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
    ROTA: ROTA,
    MAPA_IMAGEM: MAPA_IMAGEM,
    MAPA_PROPORCAO: MAPA_PROPORCAO,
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
