/* =====================================================================
 * Guarapuava — gaveta lateral
 * ---------------------------------------------------------------------
 * O palco passa a ocupar a tela, e o texto que antes ficava embaixo dele
 * — legenda, trecho de fonte, decisão, resultado, avisos — vai para uma
 * gaveta que surge da direita.
 *
 * DECISÃO DE DESENHO: a gaveta REPARENTA os nós que já existem na cena,
 * em vez de recriá-los. Nenhuma marcação é duplicada, os `id` continuam
 * os mesmos, e por isso todo o JS das cenas (`getElementById`,
 * `classList.toggle('hidden')`, `innerHTML = ...`) segue funcionando sem
 * uma linha de mudança. Uma gaveta que reconstruísse o texto viraria uma
 * segunda cópia do conteúdo — exatamente o problema que este projeto já
 * pagou caro com os sprites.
 *
 * A gaveta se sobrepõe ao palco em vez de encolhê-lo: o canvas do Phaser
 * é dimensionado uma vez, e redimensioná-lo a cada abrir e fechar
 * custaria um reflow do jogo inteiro.
 *
 * Script clássico, sem build step.
 * ===================================================================== */
(function (global) {
  'use strict';

  var NS = global.Guarapuava = global.Guarapuava || {};
  var doc = global.document;

  function t(chave, pt) {
    return NS.i18n ? NS.i18n.t(chave, pt) : pt;
  }

  /**
   * @param {object} opts
   *   palco        — seletor do elemento que vira o palco (padrão .stage-wrap)
   *   mover        — seletores, em ordem, dos blocos que vão para a gaveta
   *   titulo       — { chave, pt } do rótulo da cabeça da gaveta
   *   aoMinimizar  — callback opcional
   *   modo         — 'gaveta' (padrão, sobreposta e minimizável) ou
   *                  'docado' (painel fixo ao lado do palco, sempre visível)
   *
   * MODO DOCADO. Nas cenas narrativas a gaveta atrapalhava mais do que
   * ajudava: o texto, as escolhas e o resultado são o conteúdo da cena, não
   * um aparte — esconder isso atrás de uma lingueta obriga a abrir e fechar
   * para jogar. Docado, o painel fica ao lado do palco e nada se esconde;
   * numa tela estreita ele desce para baixo do palco, em coluna.
   *
   * A batalha continua com a gaveta: lá o conteúdo é mesmo um aparte (a
   * configuração antes de começar, o resultado depois), e o mapa é que
   * precisa da tela inteira.
   */
  function montar(opts) {
    opts = opts || {};
    var docado = opts.modo === 'docado';
    var palco = doc.querySelector(opts.palco || '.stage-wrap');
    if (!palco) return null;

    // A folha deixa de ser uma coluna estreita de leitura e passa a ser a
    // tela do jogo; o palco perde o papel de "figura no meio do texto".
    var folha = palco.closest('.sheet');
    if (folha) folha.classList.add('tela');
    palco.classList.add('palco');

    if (docado && folha) folha.classList.add('tela-docada');

    var gaveta = doc.createElement('aside');
    gaveta.className = docado ? 'painel-cena' : 'gaveta';
    gaveta.id = 'gaveta';
    gaveta.setAttribute('aria-label', t('gaveta.rotulo', 'Painel de decisões e fontes'));

    var cabeca = doc.createElement('div');
    cabeca.className = 'gaveta-cabeca';
    var titulo = doc.createElement('span');
    titulo.id = 'gaveta-titulo';
    titulo.textContent = opts.titulo
      ? t(opts.titulo.chave, opts.titulo.pt)
      : t('gaveta.titulo', 'A decisão');
    var fechar = doc.createElement('button');
    fechar.type = 'button';
    fechar.className = 'gaveta-botao';
    fechar.id = 'gaveta-fechar';
    fechar.textContent = t('gaveta.verMapa', 'Ver o mapa ›');
    cabeca.appendChild(titulo);
    cabeca.appendChild(fechar);

    var corpo = doc.createElement('div');
    corpo.className = 'gaveta-corpo';
    corpo.id = 'gaveta-corpo';

    gaveta.appendChild(cabeca);
    gaveta.appendChild(corpo);

    var lingueta = doc.createElement('button');
    lingueta.type = 'button';
    lingueta.className = 'gaveta-lingueta';
    lingueta.id = 'gaveta-lingueta';
    lingueta.hidden = true;
    lingueta.textContent = opts.titulo
      ? t(opts.titulo.chave, opts.titulo.pt)
      : t('gaveta.titulo', 'A decisão');

    // Reparenta, na ordem pedida. Um seletor que não casa é ignorado: as
    // cenas não têm todas os mesmos blocos.
    (opts.mover || []).forEach(function (sel) {
      doc.querySelectorAll(sel).forEach(function (el) {
        if (el && !corpo.contains(el)) corpo.appendChild(el);
      });
    });

    // LINHA DE ACOES DEPOIS DO DESFECHO.
    //
    // Mostrado o desfecho, a cena so oferecia "tentar outra decisao" — e
    // para seguir o jogo era preciso voltar ao indice pela navegacao. Agora
    // ha um "Próximo" ao lado, que leva a cena seguinte da ordem canonica.
    var acoes = null, proximo = null;
    if (opts.proximo) {
      acoes = doc.createElement('div');
      acoes.className = 'acoes-desfecho';
      acoes.id = 'acoes-desfecho';
      proximo = doc.createElement('a');
      proximo.className = 'botao-proximo';
      proximo.id = 'botao-proximo';
      proximo.hidden = true;
      acoes.appendChild(proximo);
    }

    if (docado) {
      // Docado o painel e IRMAO do palco, nao filho: os dois dividem a
      // largura da folha em vez de um cobrir o outro.
      fechar.hidden = true;
      palco.parentNode.insertBefore(gaveta, palco.nextSibling);
      palco.setAttribute('data-gaveta', 'docada');
    } else {
      palco.appendChild(gaveta);
      palco.appendChild(lingueta);
      // O HUD sobreposto usa isto para nao ficar escondido atras da gaveta.
      palco.setAttribute('data-gaveta', 'aberta');
    }

    // A linha de acoes recebe os botoes que a cena ja tinha ("tentar outra
    // decisao", "recomecar do zero"), na ordem em que estavam, e entra onde
    // o primeiro deles estava.
    if (acoes) {
      var primeiro = corpo.querySelector('.again-btn, .reset-link');
      if (primeiro && primeiro.parentNode) {
        primeiro.parentNode.insertBefore(acoes, primeiro);
        corpo.querySelectorAll('.again-btn, .reset-link').forEach(function (b) {
          acoes.appendChild(b);
        });
        // "Próximo" fica no fim da linha, depois de "tentar outra"
        acoes.appendChild(proximo);
      }
    }

    // ALTURA DO HUD, publicada em --faixa-hud.
    //
    // No telefone a gaveta cobre o palco inteiro — nao existe espaco "ao
    // lado dela" para os chips. A gaveta entao comeca ABAIXO do HUD, e para
    // isso precisa saber a altura dele. Que nao e fixa: o numero de chips
    // muda de cena para cena, e eles quebram de linha conforme a largura.
    //
    // Isto mora aqui, e nao na cena, porque quem cobre o HUD e a GAVETA.
    // Enquanto a medida vivia so na cena da batalha, as cinco cenas
    // narrativas ficavam com chip atras da gaveta — foi o guarda-corpo de
    // layout que apontou.
    var hud = palco.querySelector('.hud-bar');
    if (hud) {
      var mede = function () {
        var h = Math.ceil(hud.getBoundingClientRect().height);
        if (h > 0) doc.documentElement.style.setProperty('--faixa-hud', (h + 14) + 'px');
      };
      mede();
      if (global.ResizeObserver) new global.ResizeObserver(mede).observe(hud);
      global.addEventListener('resize', mede);
    }

    var API = {
      elemento: gaveta,

      minimizada: function () {
        return gaveta.getAttribute('data-minimizada') === 'sim';
      },

      minimizar: function () {
        if (docado) return;   // nao ha lingueta nem o que esconder
        gaveta.setAttribute('data-minimizada', 'sim');
        palco.setAttribute('data-gaveta', 'fechada');
        lingueta.hidden = false;
        if (opts.aoMinimizar) opts.aoMinimizar();
      },

      abrir: function () {
        if (docado) return;
        gaveta.removeAttribute('data-minimizada');
        palco.setAttribute('data-gaveta', 'aberta');
        lingueta.hidden = true;
        lingueta.removeAttribute('data-pendente');
        corpo.scrollTop = 0;
      },

      alternar: function () {
        if (API.minimizada()) API.abrir(); else API.minimizar();
      },

      /** Rótulo da cabeça e da lingueta — muda conforme o momento da cena. */
      titulo: function (chave, pt) {
        var txt = t(chave, pt);
        titulo.textContent = txt;
        lingueta.textContent = txt;
      },

      /** Marca que há decisão esperando dentro da gaveta fechada. */
      pendente: function (sim) {
        if (sim && API.minimizada()) lingueta.setAttribute('data-pendente', 'sim');
        else lingueta.removeAttribute('data-pendente');
      },

      /**
       * Depois da decisão: o palco inteiro aparece — que é o momento em que
       * os medidores do HUD mudam e vale ver a cena sem nada cobrindo — e a
       * lingueta fica marcada com o resultado esperando. Assim a gaveta sai
       * da frente, como pedido, sem que o texto histórico se perca: ele
       * continua ali, a um clique.
       */
      /** Mostra o "Próximo", apontando para a cena seguinte da ordem. */
      mostrarProximo: function () {
        if (!proximo || !NS.state) return;
        var alvo = NS.state.proximaCena();
        // Se a proxima da ordem e a propria cena que acabou de ser jogada
        // (ela e a ultima que faltava), vai para a batalha.
        if (alvo && alvo.id === opts.proximo) {
          var lista = NS.state.CENAS;
          var i = lista.findIndex(function (c) { return c.id === opts.proximo; });
          alvo = lista[Math.min(i + 1, lista.length - 1)];
        }
        if (!alvo) return;
        // No build de pagina unica as cenas sao rotas de hash; nos arquivos
        // separados, arquivos irmaos em cenas/.
        var spa = !!doc.getElementById('app');
        var href = spa ? '#/cena/' + alvo.id : alvo.arquivo;
        if (!spa && NS.i18n) href = NS.i18n.comIdioma(href);
        proximo.href = href;
        proximo.textContent = t('ui.proximo', 'Próximo ›');
        proximo.hidden = false;
      },

      resultado: function (chave, pt) {
        API.titulo(chave || 'gaveta.resultado', pt || 'O que aconteceu');
        API.mostrarProximo();
        // Docado nao ha o que minimizar: o resultado ja esta a vista, e
        // esconder o painel para depois pedir que reabram seria atrito.
        if (!docado) { API.minimizar(); API.pendente(true); }
      },

      /** Rola a gaveta até um bloco — o resultado costuma nascer no fim. */
      irPara: function (sel) {
        var el = doc.querySelector(sel);
        if (el && el.scrollIntoView) el.scrollIntoView({ block: 'start', behavior: 'smooth' });
      }
    };

    fechar.addEventListener('click', API.minimizar);
    lingueta.addEventListener('click', API.abrir);
    // Escape fecha, como em qualquer painel sobreposto.
    doc.addEventListener('keydown', function (e) {
      if (e.key === 'Escape' && !API.minimizada()) API.minimizar();
    });

    NS.gaveta = API;
    return API;
  }

  NS.drawer = { montar: montar };
})(typeof window !== 'undefined' ? window : globalThis);
