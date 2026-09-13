/* =====================================================================
 * Guarapuava — tradução pt-BR / en
 * ---------------------------------------------------------------------
 * DECISÃO DE DESENHO: o inglês é uma CAMADA DE SOBREPOSIÇÃO, não uma
 * segunda cópia do jogo.
 *
 * O pt-BR é o idioma de origem — é nele que o conteúdo histórico foi
 * pesquisado e escrito — e continua morando exatamente onde já morava: no
 * HTML das cenas e nos objetos de conteúdo do JS. Os arquivos de
 * src/i18n/ contêm SÓ inglês. Ninguém precisa manter duas cópias do mesmo
 * parágrafo em português, e por isso não há como as duas divergirem — que
 * foi justamente o problema que a duplicação dos sprites causou neste
 * projeto.
 *
 * Consequência prática: uma chave sem tradução cai no português original
 * em vez de virar texto vazio ou um marcador quebrado. O jogo nunca fica
 * ilegível por causa de uma tradução faltando.
 *
 * Três formas de uso:
 *
 *   1. Texto solto no HTML — mapa de seletor para chave:
 *        Guarapuava.i18n.bindDom({ '.caption': 's01.caption' });
 *      Sufixos da chave: '#html' escreve marcação (innerHTML) e '#title'
 *      escreve o atributo title, para a dica de um botão. O valor pode ser
 *      um array de chaves, quando o mesmo elemento leva corpo e dica.
 *
 *   2. String no JS — a chave e o português juntos:
 *        i18n.t('s01.outcome.agora', 'Os doze entram na roça de uma vez.')
 *
 *   3. Objeto de conteúdo inteiro (LENSES, SIDES, outcomes):
 *        const LENSES = i18n.localize('s04', { ...português intacto... });
 *
 * A troca de idioma RECARREGA a página com ?lang=. As cenas montam todo o
 * texto a partir desses objetos no carregamento, e recarregar é o que
 * garante que nada fique meio traduzido.
 *
 * Script clássico, sem build step.
 * ===================================================================== */
(function (global) {
  'use strict';

  var NS = global.Guarapuava = global.Guarapuava || {};
  var CHAVE = 'guarapuava.locale';
  var ORIGEM = 'pt-BR';
  var SUPORTADOS = ['pt-BR', 'en'];
  var ROTULOS = { 'pt-BR': 'PT', en: 'EN' };
  var TITULOS = { 'pt-BR': 'Português (Brasil)', en: 'English' };

  var overlays = {};   // { en: { s01: {...}, ui: {...} } }
  var atual = null;
  var guardas = [];    // confirmações antes de recarregar — ver aoTrocarIdioma
  var pendente = null, pendenteAte = 0;   // troca armada, esperando o 2º clique
  var ouvintesAviso = [];

  function avisar(msg, loc) {
    ouvintesAviso.forEach(function (fn) {
      try { fn(msg, loc); } catch (e) { /* um ouvinte quebrado não derruba os outros */ }
    });
  }

  function normaliza(loc) {
    if (!loc) return null;
    if (SUPORTADOS.indexOf(loc) !== -1) return loc;
    var curto = String(loc).toLowerCase().split('-')[0];
    if (curto === 'pt') return 'pt-BR';
    if (curto === 'en') return 'en';
    return null;
  }

  function detecta() {
    var naUrl = null, salvo = null;
    try {
      naUrl = new global.URLSearchParams(global.location.search).get('lang');
    } catch (e) { /* URL exótica */ }
    try { salvo = global.localStorage.getItem(CHAVE); } catch (e) { /* sem storage */ }

    var doNavegador = null;
    var idiomas = (global.navigator && global.navigator.languages) || [];
    for (var i = 0; i < idiomas.length && !doNavegador; i++) doNavegador = normaliza(idiomas[i]);
    if (!doNavegador && global.navigator) doNavegador = normaliza(global.navigator.language);

    // ?lang= manda mais que o salvo: é assim que o hub abre uma cena no
    // idioma corrente, e que um link compartilhado fixa o idioma.
    return normaliza(naUrl) || normaliza(salvo) || doNavegador || ORIGEM;
  }

  function busca(dict, chave) {
    if (!dict) return undefined;
    var partes = chave.split('.');
    var no = dict;
    for (var i = 0; i < partes.length; i++) {
      if (no === null || typeof no !== 'object') return undefined;
      no = no[partes[i]];
      if (no === undefined) return undefined;
    }
    return no;
  }

  /**
   * Funde `novo` em cima de `alvo`, sem apagar irmãos.
   *
   * Arrays são fundidos POR ÍNDICE, não substituídos. É o que permite a
   * tradução de uma lista de escolhas trazer só os textos — o `id`, o
   * ícone e os números do efeito mecânico continuam vindo do original em
   * português, num lugar só. Um item a mais no original que na tradução
   * fica em português; a estrutura e o tamanho da lista nunca mudam.
   */
  function funde(alvo, novo) {
    if (Array.isArray(novo)) {
      if (!Array.isArray(alvo)) return novo.slice();
      var saida = alvo.slice();
      novo.forEach(function (v, i) {
        if (v === undefined || v === null) return;
        if (typeof v === 'object' && typeof saida[i] === 'object' && saida[i] !== null) {
          saida[i] = funde(saida[i], v);
        } else {
          saida[i] = v;
        }
      });
      return saida;
    }
    Object.keys(novo).forEach(function (k) {
      var v = novo[k];
      if (v && typeof v === 'object') {
        var base = alvo[k];
        if (Array.isArray(v)) {
          alvo[k] = funde(Array.isArray(base) ? base : [], v);
        } else {
          alvo[k] = funde(base && typeof base === 'object' && !Array.isArray(base) ? base : {}, v);
        }
      } else {
        alvo[k] = v;
      }
    });
    return alvo;
  }

  function interpola(txt, vars) {
    if (!vars || typeof txt !== 'string') return txt;
    return txt.replace(/\{(\w+)\}/g, function (m, k) {
      return vars[k] === undefined ? m : String(vars[k]);
    });
  }

  var API = {
    SUPORTADOS: SUPORTADOS,
    ORIGEM: ORIGEM,

    /** Registra o dicionário de sobreposição de um idioma (hoje, só 'en'). */
    register: function (locale, dict) {
      var loc = normaliza(locale) || locale;
      if (loc === ORIGEM) return API;   // o português vive nas cenas
      overlays[loc] = funde(overlays[loc] || {}, dict || {});
      return API;
    },

    get locale() {
      if (!atual) atual = detecta();
      return atual;
    },

    get traduzindo() {
      return API.locale !== ORIGEM;
    },

    /**
     * Texto de uma chave. `ptOriginal` é o português que já estava ali —
     * é o valor devolvido no idioma de origem e o fallback quando a
     * tradução falta.
     */
    t: function (chave, ptOriginal, vars) {
      if (!API.traduzindo) return interpola(ptOriginal, vars);
      var v = busca(overlays[API.locale], chave);
      return interpola(v === undefined ? ptOriginal : v, vars);
    },

    /**
     * Sobrepõe a tradução sobre um objeto de conteúdo inteiro, sem tocar
     * no original. Só as chaves traduzidas mudam; as que faltam ficam em
     * português, e a estrutura do objeto continua a mesma — inclusive
     * campos que não são texto (ícones, ids, números).
     */
    localize: function (prefixo, ptObj) {
      if (!API.traduzindo) return ptObj;
      var over = busca(overlays[API.locale], prefixo);
      if (over === undefined) return ptObj;
      return funde(JSON.parse(JSON.stringify(ptObj)), over);
    },

    /**
     * Aplica a tradução ao HTML já escrito. `mapa` é { seletor: chave };
     * cada seletor pode casar com vários nós, e todos recebem o texto.
     * No idioma de origem não faz nada — o HTML já está correto.
     *
     * Sufixe a chave com '#html' quando o texto traz marcação do próprio
     * projeto (<br>, <em> nas citações de fonte). Nunca há entrada de
     * quem joga nesses textos.
     */
    bindDom: function (mapa, raiz) {
      if (!API.traduzindo || !global.document) return;
      raiz = raiz || global.document;
      Object.keys(mapa).forEach(function (sel) {
        // Uma entrada pode trazer VARIAS chaves para o mesmo seletor — o
        // corpo do botao e a sua dica (title), por exemplo. Duas entradas
        // com o mesmo seletor nao dao: em um objeto, a segunda apaga a
        // primeira.
        var chaves = mapa[sel];
        if (!Array.isArray(chaves)) chaves = [chaves];
        chaves.forEach(function (chave) {
          var comoHtml = false, atributo = null;
          if (chave.slice(-5) === '#html') {
            comoHtml = true;
            chave = chave.slice(0, -5);
          } else if (chave.slice(-6) === '#title') {
            // Rotulo de dica (title=): a explicacao longa de um botao de
            // barra de comandos mora na dica, nao no corpo do botao.
            atributo = 'title';
            chave = chave.slice(0, -6);
          }
          var v = busca(overlays[API.locale], chave);
          if (v === undefined || typeof v !== 'string') return;
          var nos;
          try { nos = raiz.querySelectorAll(sel); } catch (e) { return; }
          nos.forEach(function (el) {
            if (atributo) el.setAttribute(atributo, v);
            else if (comoHtml) el.innerHTML = v;
            else el.textContent = v;
          });
        });
      });
    },

    /** Acrescenta ?lang= a um link, para a cena abrir no idioma corrente. */
    comIdioma: function (href) {
      var sep = href.indexOf('?') === -1 ? '?' : '&';
      return href + sep + 'lang=' + encodeURIComponent(API.locale);
    },

    /** Troca o idioma recarregando a página — ver o cabeçalho. */
    /**
     * Registra um guarda para a troca de idioma.
     *
     * A troca RECARREGA a página — é o que garante que nada fique meio
     * traduzido, e está explicado no cabeçalho deste arquivo. O preço é
     * que qualquer estado que só existe em memória se perde, e numa cena
     * há um estado assim: a batalha em curso. Trocar de idioma no meio
     * dela reiniciava a partida sem avisar.
     *
     * O guarda devolve a mensagem de confirmação quando há algo a perder,
     * e nada quando não há. Se qualquer guarda avisar e a pessoa recusar,
     * a troca não acontece — e o idioma também não fica gravado, senão a
     * próxima carga da página mudaria de idioma sozinha.
     */
    aoTrocarIdioma: function (fn) {
      if (typeof fn === 'function') guardas.push(fn);
      return API;
    },

    /**
     * Recebe o aviso do guarda quando a troca fica armada esperando o
     * segundo clique. É por aqui que a cena mostra a mensagem — sem
     * diálogo, que o iframe do artifact bloqueia.
     */
    aoAvisarTroca: function (fn) {
      if (typeof fn === 'function') ouvintesAviso.push(fn);
      return API;
    },

    setLocale: function (loc) {
      var norm = normaliza(loc);
      if (!norm || norm === API.locale) return;
      // CONFIRMACAO EM DOIS CLIQUES, SEM DIALOGO.
      //
      // Isto chamava global.confirm. Dentro de um artifact publicado a
      // pagina roda num iframe com dialogos bloqueados: o confirm nao abre
      // e devolve FALSO, e a troca de idioma simplesmente nunca acontecia.
      // O mesmo defeito deixou o botao de recomecar do indice sem funcao.
      //
      // Agora o primeiro clique arma e devolve o aviso para quem montou o
      // seletor mostrar; o segundo, dentro de oito segundos, troca.
      for (var i = 0; i < guardas.length; i++) {
        var aviso;
        try { aviso = guardas[i](norm); } catch (e) { aviso = null; }
        if (!aviso) continue;
        if (pendente !== norm || Date.now() > pendenteAte) {
          pendente = norm;
          pendenteAte = Date.now() + 8000;
          avisar(aviso, norm);
          return;
        }
      }
      pendente = null;
      try { global.localStorage.setItem(CHAVE, norm); } catch (e) { /* sem storage */ }
      try {
        var u = new global.URL(global.location.href);
        u.searchParams.set('lang', norm);
        global.location.replace(u.toString());
      } catch (e) {
        global.location.reload();
      }
    },

    /**
     * Seletor de idioma: dois botões, não um menu — são só dois idiomas, e
     * qual está ativo precisa ficar visível.
     */
    mountSwitcher: function (el) {
      var doc = global.document;
      if (!doc || !el) return;
      el.innerHTML = '';
      el.classList.add('lang-switch');
      SUPORTADOS.forEach(function (loc) {
        var b = doc.createElement('button');
        b.type = 'button';
        b.className = 'lang-btn' + (loc === API.locale ? ' active' : '');
        b.textContent = ROTULOS[loc];
        b.title = TITULOS[loc];
        b.setAttribute('lang', loc);
        b.setAttribute('aria-label', TITULOS[loc]);
        if (loc === API.locale) b.setAttribute('aria-current', 'true');
        b.addEventListener('click', function () { API.setLocale(loc); });
        el.appendChild(b);
      });
    },

    /** Chamada uma vez, no boot da página. */
    init: function (mapaDom) {
      atual = detecta();
      if (global.document) {
        global.document.documentElement.setAttribute('lang', atual);
        if (mapaDom) API.bindDom(mapaDom);
      }
      return atual;
    }
  };

  NS.i18n = API;
})(typeof window !== 'undefined' ? window : globalThis);
