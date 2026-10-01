/* =====================================================================
 * Guarapuava — estado da partida, persistido entre cenas
 * ---------------------------------------------------------------------
 * As cenas eram seis arquivos isolados: cada uma abria, apresentava uma
 * decisão e terminava sem nada atravessar para a seguinte. Este módulo é
 * o fio que liga as decisões — o que o guia de estilo já previa quando
 * dizia que a batalha "já pode consumir o terreno tático (Decisão 5) e o
 * lado escolhido (Decisão 6)".
 *
 * O que é gravado é a ESCOLHA do jogador e o estado tático/mecânico que
 * ela carrega para frente. O resultado histórico documentado nunca entra
 * aqui, porque não muda: o fortim resiste ao ataque de 29 de agosto de
 * 1810 independentemente do que o jogador faça.
 *
 * Script clássico, sem build step. localStorage pode estar indisponível
 * (janela privada, dados bloqueados, sandbox sem same-origin), então toda
 * leitura e escrita é protegida e existe um armazenamento EM MEMÓRIA como
 * reserva. Sem localStorage as decisões continuam atravessando entre cenas
 * enquanto a aba estiver aberta; o que se perde é lembrar a partida depois
 * de fechar. É melhor do que perder a decisão no clique seguinte.
 * ===================================================================== */
(function (global) {
  'use strict';

  var NS = global.Guarapuava = global.Guarapuava || {};
  var CHAVE = 'guarapuava.run.v1';

  // Ordem canônica dos atos. As cenas 01 e 02 são do Ato I/II; 03 a 05 são
  // as decisões que alimentam o Ato III; 06 é a batalha.
  var CENAS = [
    { id: '01', arquivo: '01-roca-esperanca.html', decisao: 1 },
    { id: '02', arquivo: '02-primeiro-encontro.html', decisao: 3 },
    { id: '03', arquivo: '03-ordem-do-padre.html', decisao: 4 },
    { id: '04', arquivo: '04-onde-ficar.html', decisao: 5 },
    { id: '05', arquivo: '05-com-quem-se-alinhar.html', decisao: 6 },
    { id: '06', arquivo: '06-batalha-atalaia.html', decisao: null }
  ];

  // Decisão 5 (onde fixar o sítio) define o terreno tático da batalha.
  // Decisão 6 (com quem se alinhar) define de que lado o jogador luta.
  var TERRENO_POR_ESCOLHA = {
    campo: 'campo_aberto',
    alto: 'alto_defensavel',
    dois_postos: 'dois_postos'
  };

  function vazio() {
    // `campanha` e um saco livre da camada de campanha (ver campanha.js).
    // Mora AQUI DENTRO de proposito: assim ele e apagado junto com a partida
    // quando o jogador recomeca, sem precisar de gancho nenhum. O acervo de
    // fatos NAO mora aqui — ele sobrevive ao recomeco, e por isso tem chave
    // propria no campanha.js.
    return { versao: 1, escolhas: {}, concluidas: [], campanha: {}, atualizadoEm: null };
  }

  // Reserva em memória, usada quando localStorage não está disponível. É a
  // MESMA aba, então as decisões seguem atravessando entre cenas; o que se
  // perde é lembrar a partida depois de fechar.
  var emMemoria = null;

  function ler() {
    var cru = null;
    try {
      cru = global.localStorage.getItem(CHAVE);
    } catch (e) {
      cru = emMemoria;
    }
    if (!cru) return emMemoria ? interpreta(emMemoria) : vazio();
    return interpreta(cru);
  }

  function interpreta(cru) {
    try {
      var obj = JSON.parse(cru);
      if (!obj || obj.versao !== 1) return vazio();
      obj.escolhas = obj.escolhas || {};
      obj.concluidas = obj.concluidas || [];
      return obj;
    } catch (e) {
      return vazio();
    }
  }

  function gravar(estado) {
    estado.atualizadoEm = new Date().toISOString();
    var texto = JSON.stringify(estado);
    // grava sempre na memória: é o que mantém a partida de pé se o
    // localStorage falhar no meio do caminho, não só no primeiro acesso
    emMemoria = texto;
    try {
      global.localStorage.setItem(CHAVE, texto);
    } catch (e) {
      /* fica só em memória */
    }
    return estado;
  }

  var ouvintes = [];

  function notificar(estado) {
    ouvintes.forEach(function (fn) {
      try { fn(estado); } catch (e) { /* um ouvinte quebrado não derruba os outros */ }
    });
  }

  var API = {
    CENAS: CENAS,

    get: function () { return ler(); },

    /**
     * Registra a escolha de uma cena.
     * @param {string} cenaId  '01'...'06'
     * @param {string} escolhaId  id da opção clicada
     * @param {object} extra  campos livres da cena (lado, terreno, medidores)
     */
    registrarEscolha: function (cenaId, escolhaId, extra) {
      var e = ler();
      e.escolhas[cenaId] = Object.assign({ escolha: escolhaId }, extra || {});
      if (e.concluidas.indexOf(cenaId) === -1) e.concluidas.push(cenaId);
      gravar(e);
      notificar(e);
      return e;
    },

    escolhaDe: function (cenaId) {
      return ler().escolhas[cenaId] || null;
    },

    concluida: function (cenaId) {
      return ler().concluidas.indexOf(cenaId) !== -1;
    },

    /** O saco da campanha, sempre um objeto. Ver `vazio()`. */
    lerCampanha: function () {
      return ler().campanha || {};
    },

    /** Grava o saco da campanha inteiro e avisa quem escuta. */
    guardarCampanha: function (obj) {
      var e = ler();
      e.campanha = obj || {};
      gravar(e);
      notificar(e);
      return e.campanha;
    },

    /**
     * A próxima cena a jogar: a primeira da ordem canônica que ainda não
     * foi concluída. Se todas foram, devolve a batalha.
     */
    proximaCena: function () {
      var e = ler();
      for (var i = 0; i < CENAS.length; i++) {
        if (e.concluidas.indexOf(CENAS[i].id) === -1) return CENAS[i];
      }
      return CENAS[CENAS.length - 1];
    },

    /**
     * Configuração que a batalha consome. O terreno vem da Decisão 5 e o
     * lado da Decisão 6; se o jogador abrir a batalha direto, sem ter
     * jogado essas cenas, devolve null nos campos correspondentes e a
     * batalha usa o seu próprio painel de configuração.
     */
    configBatalha: function () {
      var e = ler();
      var d5 = e.escolhas['04'];
      var d6 = e.escolhas['05'];
      return {
        terreno: d5 && TERRENO_POR_ESCOLHA[d5.escolha] ? TERRENO_POR_ESCOLHA[d5.escolha] : null,
        lado: d6 && d6.lado ? d6.lado : null,
        origem: {
          terreno: d5 ? d5.escolha : null,
          lado: d6 ? d6.escolha : null
        }
      };
    },

    /**
     * Desfaz o registro de UMA cena, deixando as outras intactas. A cena 05
     * (Decisao 6) usa isto no "recomecar do zero — escolher o outro lado":
     * e uma escolha travada, e enquanto ela nao for retomada nem o indice
     * nem a batalha devem seguir mostrando um lado abandonado.
     */
    esquecerCena: function (cenaId) {
      var e = ler();
      delete e.escolhas[cenaId];
      var i = e.concluidas.indexOf(cenaId);
      if (i !== -1) e.concluidas.splice(i, 1);
      gravar(e);
      notificar(e);
      return e;
    },

    reiniciar: function () {
      emMemoria = null;
      try { global.localStorage.removeItem(CHAVE); } catch (e) { /* sem storage */ }
      var e = gravar(vazio());
      notificar(e);
      return e;
    },

    aoMudar: function (fn) {
      ouvintes.push(fn);
      return function () {
        var i = ouvintes.indexOf(fn);
        if (i !== -1) ouvintes.splice(i, 1);
      };
    }
  };

  NS.state = API;
})(typeof window !== 'undefined' ? window : globalThis);
