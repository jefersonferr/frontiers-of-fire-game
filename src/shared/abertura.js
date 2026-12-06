/* =====================================================================
 * Guarapuava — a abertura
 * ---------------------------------------------------------------------
 * Dez pranchas em sépia e uma trilha em laço, antes da primeira tela.
 * A arte e a música são do autor; este módulo só as apresenta.
 *
 * A trilha da abertura (`som/abertura.mp3`) é SÓ dela. A música que toca
 * durante a partida é outra, mais baixa e num módulo próprio — ver
 * src/shared/trilha.js.
 *
 * Três decisões que não são óbvias:
 *
 *   1. AUTOPLAY DE SOM NÃO EXISTE. Nenhum navegador deixa uma página
 *      começar a tocar áudio sem o visitante ter tocado nela antes, e
 *      dentro de um artifact publicado a página ainda roda num iframe,
 *      onde a regra é mais dura. Então: a abertura TENTA tocar, e se o
 *      navegador recusar ela não insiste nem trava — mostra o botão de
 *      som "desligado" e liga no primeiro clique ou tecla que vier, seja
 *      ele no botão ou em qualquer outro lugar. A apresentação roda
 *      igual, com ou sem música.
 *
 *   2. AS IMAGENS ENTRAM EM FILA. São ~3,8 MB somados. Carregar as dez
 *      de uma vez atrasa a primeira, que é justamente a que o jogador
 *      está esperando. Carrega-se a primeira, depois a segunda, e daí em
 *      diante cada avanço puxa a de dois adiante.
 *
 *   3. O TEXTO DAS PRANCHAS ESTÁ NA IMAGEM, em português. Não dá para
 *      traduzir um pixel: em inglês, a tradução entra como legenda numa
 *      tira sobre a prancha, e o português não ganha legenda nenhuma —
 *      seria repetir o que já está desenhado ali.
 *
 * Script clássico, sem build step. Depende só de Guarapuava.i18n.
 * ===================================================================== */
(function (global) {
  'use strict';

  var NS = global.Guarapuava = global.Guarapuava || {};
  var CHAVE_VISTA = 'guarapuava.abertura.vista';

  // A duração de cada prancha acompanha o tanto de texto que ela tem: a
  // capa e o mapa são os mais curtos, os painéis de parágrafo ficam quase o
  // dobro. Os tempos são generosos de propósito — um painel destes tem uns
  // sessenta a setenta palavras, e ler com calma leva mais do que ler
  // depressa. Quem quiser correr clica, quem quiser voltar usa a seta.
  // A duração de cada prancha acompanha o tanto de texto que ela tem: a
  // capa e o mapa são os mais curtos, os painéis de parágrafo ficam acima
  // de dez segundos. Os tempos são generosos de propósito — cada painel tem
  // umas quarenta palavras em serifa de corpo pequeno, e ler com calma leva
  // mais do que passar o olho. Quem quiser correr clica, quem quiser voltar
  // usa a seta.
  // A ordem e a do autor, e nesta versao ela e CRONOLOGICA: pre-contato,
  // seculo XVII, as duas coroas, 1771, 1808, a Carta Regia, 1809, o mapa.
  // A duração de cada prancha acompanha o tanto de texto que ela tem: a
  // capa e o mapa são os mais curtos, os painéis de parágrafo ficam acima
  // de dez segundos. Os tempos são generosos de propósito — cada painel tem
  // umas quarenta palavras em serifa de corpo pequeno, e ler com calma leva
  // mais do que passar o olho. Quem quiser correr clica, quem quiser voltar
  // usa a seta.
  var SLIDES = [
    { arq: 'slide-01.webp', dur:  8000, chave: 'capa',         alt: 'Capa: Fronteiras de Fogo — A Saga de Guarapuava' },
    { arq: 'slide-02.webp', dur: 11000, chave: 'antesDaCoroa', alt: 'Guerreiros Kaingang sobre os campos de Koran-bang-rê' },
    { arq: 'slide-03.webp', dur: 10500, chave: 'jesuitas',     alt: 'Missionários jesuítas diante de um grupo Kaingang' },
    { arq: 'slide-04.webp', dur: 11000, chave: 'duasCoroas',   alt: 'Um marco de fronteira erguido no campo, observado de longe' },
    { arq: 'slide-05.webp', dur: 11000, chave: 'botelho',      alt: 'O acampamento da expedição de 1771, observado do alto' },
    { arq: 'slide-06.webp', dur: 11000, chave: 'rio1808',      alt: 'A corte portuguesa desembarca no Rio de Janeiro, 1808' },
    { arq: 'slide-07.webp', dur: 11500, chave: 'cartas',       alt: 'Um fazendeiro escreve, com o curral e os campos ao fundo' },
    { arq: 'slide-08.webp', dur: 11000, chave: 'cartaRegia',   alt: 'D. João assina a Carta Régia de 5 de novembro de 1808' },
    { arq: 'slide-09.webp', dur: 11000, chave: 'comandante',   alt: 'Diogo Pinto de Azevedo Portugal parte de Curitiba, 1809' },
    { arq: 'slide-10.webp', dur:  9500, chave: 'mapa',         alt: 'Mapa da expedição: Curityba, São Felipe, Linhares, Atalaya' }
  ];

  // O resumo de cada prancha. Em português ele fica escondido — seria
  // repetir o texto que já está desenhado ali — com uma exceção: tela
  // estreita. A arte é 16:9 e o painel de texto dela ocupa menos de um
  // terço da largura; num celular em pé isso vira letra de 7 px, ilegível.
  // Aí a legenda aparece nos dois idiomas. Em inglês ela aparece sempre,
  // porque o texto desenhado na prancha não tem como ser traduzido.
  var LEGENDA_PT = {
    capa: '',
    antesDaCoroa: 'Antes da Coroa: os Kaingang já ocupavam os campos de Koran-bang-rê. Camés, Votorons e Dorins formavam parcialidades com seus próprios aliados e rivais.',
    jesuitas: 'Século XVII: jesuítas entram em contato com grupos Kaingang no Sul. O encontro é breve — não cria aldeamento permanente nem conversão duradoura.',
    duasCoroas: 'Entre duas coroas: Guarapuava ficava entre pretensões portuguesas e espanholas. Para os Kaingang, eram fronteiras impostas sobre um território que já habitavam.',
    botelho: '1771–1772: a expedição de Afonso Botelho entra nos campos de Guarapuava e enfrenta os Kaingang. Após perdas, recua. Os campos continuam Kaingang.',
    rio1808: '1808: a corte portuguesa chega ao Rio de Janeiro fugindo das guerras napoleônicas. D. João passa a governar, do Brasil, um território vasto e pouco conhecido pela Coroa.',
    cartas: 'Cartas do interior: fazendeiros relatam gado perdido e caminhos inseguros. Chamam de "vazias" terras há muito habitadas pelos Kaingang.',
    cartaRegia: '5 de novembro de 1808: D. João responde com uma Carta Régia que declara guerra aos "bárbaros índios". A decisão é tomada longe de quem enfrentaria suas consequências.',
    comandante: 'O comandante retorna: Diogo Pinto de Azevedo Portugal participara da expedição de Botelho 36 anos antes. Em agosto de 1809, parte de Curitiba para refazer aquele caminho.',
    mapa: 'De Curityba a Atalaya, atravessando a Serra da Esperança.'
  };

  var FADE = 1400;          // duração do crossfade, em ms
  var base = 'abertura/';   // onde ficam as pranchas
  var SOM = 'som/abertura.mp3';   // a trilha da abertura, própria dela

  function t(chave, pt) {
    return (NS.i18n && NS.i18n.t) ? NS.i18n.t(chave, pt) : pt;
  }

  function emIngles() {
    return !!(NS.i18n && NS.i18n.locale && NS.i18n.locale !== 'pt-BR');
  }

  function telaEstreita() {
    try { return global.matchMedia('(max-width: 760px)').matches; }
    catch (e) { return false; }
  }

  function vista() {
    try { return global.localStorage.getItem(CHAVE_VISTA) === '1'; }
    catch (e) { return false; }   // sem storage: mostra sempre
  }

  function marcarVista() {
    try { global.localStorage.setItem(CHAVE_VISTA, '1'); } catch (e) { /* sem storage */ }
  }

  function poucoMovimento() {
    try { return global.matchMedia('(prefers-reduced-motion: reduce)').matches; }
    catch (e) { return false; }
  }

  /**
   * Monta e roda a abertura. Devolve um objeto com .fechar().
   *
   * opts.aoTerminar — chamado uma vez, no fim ou ao pular.
   * opts.base       — prefixo dos arquivos (padrão 'abertura/').
   */
  function tocar(opts) {
    opts = opts || {};
    var prefixo = opts.base || base;
    var calmo = poucoMovimento();
    var fade = calmo ? 350 : FADE;

    var raiz = document.createElement('div');
    raiz.className = 'abertura';
    raiz.id = 'abertura';
    raiz.setAttribute('role', 'dialog');
    raiz.setAttribute('aria-modal', 'true');
    raiz.setAttribute('aria-label', t('abertura.rotulo', 'Abertura do jogo'));
    raiz.style.setProperty('--abertura-fade', fade + 'ms');

    var palco = document.createElement('div');
    palco.className = 'abertura-palco';
    raiz.appendChild(palco);

    // FUNDO. A arte e 16:9 e a janela quase nunca e: num celular em pe
    // sobram duas tarjas pretas maiores do que a propria prancha. Uma
    // copia desfocada da mesma imagem, ampliada ate cobrir, preenche o
    // vazio sem cortar nada da arte — dois elementos em revezamento, para
    // a troca acompanhar o mesmo crossfade das pranchas.
    var fundos = [0, 1].map(function () {
      var f = document.createElement('img');
      f.className = 'abertura-fundo';
      f.alt = '';
      f.setAttribute('aria-hidden', 'true');
      f.decoding = 'async';
      palco.appendChild(f);
      return f;
    });
    var fundoVez = 0;

    // A MOLDURA: uma janela 16:9 que NAO PASSA DO TAMANHO NATIVO da
    // prancha. Antes a arte ocupava a largura inteira da tela, e numa tela
    // larga isso e ampliacao pura — 1664 px de arte esticados para 1920 ou
    // 2560. Limitada ao nativo, a prancha e desenhada um pixel de imagem
    // por pixel de tela, e o que sobra em volta e o fundo desfocado, que ja
    // estava la. A borda fecha a janela: sem ela a arte encostaria no
    // borrao sem linha nenhuma separando as duas coisas.
    //
    // O tamanho nativo vem da PRIMEIRA prancha que carrega, nao de uma
    // constante: trocando a arte por uma de 2048, a janela cresce junto,
    // sem ninguem ter de lembrar de mexer aqui.
    var moldura = document.createElement('div');
    moldura.className = 'abertura-moldura';
    palco.appendChild(moldura);

    var imgs = SLIDES.map(function (s, ix) {
      var img = document.createElement('img');
      img.className = 'abertura-slide';
      img.alt = t('abertura.alt.' + s.chave, s.alt);
      img.decoding = 'async';
      img.draggable = false;
      if (calmo) img.classList.add('sem-deriva');
      // deriva alternada, para duas pranchas seguidas não andarem
      // para o mesmo lado
      img.classList.add(ix % 2 ? 'deriva-b' : 'deriva-a');
      moldura.appendChild(img);
      return img;
    });

    // A legenda mora DENTRO da moldura, sobreposta: no fluxo ela empurraria
    // a altura do palco a cada prancha, e a arte mudaria de tamanho entre
    // uma e outra — o pulo aparecia em 845 -> 776 -> 802 px de medicao.
    var legenda = document.createElement('p');
    legenda.className = 'abertura-legenda';
    legenda.hidden = true;
    var legendaTxt = document.createElement('span');
    legenda.appendChild(legendaTxt);
    moldura.appendChild(legenda);

    var barra = document.createElement('div');
    barra.className = 'abertura-barra';

    var btnSom = document.createElement('button');
    btnSom.type = 'button';
    btnSom.className = 'abertura-som';
    barra.appendChild(btnSom);

    var pontos = document.createElement('div');
    pontos.className = 'abertura-pontos';
    var bolinhas = SLIDES.map(function (s, ix) {
      var b = document.createElement('button');
      b.type = 'button';
      b.className = 'abertura-ponto';
      b.setAttribute('aria-label', t('abertura.prancha', 'Prancha {n}').replace('{n}', ix + 1));
      b.addEventListener('click', function (ev) { ev.stopPropagation(); ir(ix); });
      pontos.appendChild(b);
      return b;
    });
    barra.appendChild(pontos);

    var btnPular = document.createElement('button');
    btnPular.type = 'button';
    btnPular.className = 'abertura-pular';
    btnPular.textContent = t('abertura.pular', 'Pular abertura');
    btnPular.addEventListener('click', function (ev) { ev.stopPropagation(); fechar(); });
    barra.appendChild(btnPular);

    raiz.appendChild(barra);

    // ---------------------------------------------------------------
    // Trilha. Ver a decisão 1 no cabeçalho: tenta, não insiste, não trava.
    // ---------------------------------------------------------------
    var audio = document.createElement('audio');
    audio.loop = true;
    audio.preload = 'auto';
    audio.src = opts.som || SOM;
    audio.volume = 0.55;
    raiz.appendChild(audio);

    var soando = false;

    // A PREFERÊNCIA DE SOM É UMA SÓ, E É A DO JOGO INTEIRO.
    //
    // Esta abertura não gravava nada: começava tocando toda vez. A trilha
    // do jogo gravava para sempre. Quem desligasse a música uma vez nunca
    // mais ouvia o jogo — e continuava ouvindo a abertura, o que faz
    // parecer que a música ambiente foi retirada. Agora as duas leem e
    // escrevem a mesma escolha, pelo trilha.js; sem ele na página, a
    // abertura cai no comportamento antigo em vez de ficar muda.
    function mudoPref() {
      var T = global.Guarapuava && global.Guarapuava.trilha;
      return T && T.mudoSalvo ? T.mudoSalvo() : false;
    }
    function gravarPref(v) {
      var T = global.Guarapuava && global.Guarapuava.trilha;
      if (T && T.definirMudo) T.definirMudo(v);
    }

    function pintaSom() {
      var mudo = !soando;
      btnSom.textContent = mudo ? '♪ ' + t('abertura.somDesligado', 'som desligado') : '♪';
      btnSom.classList.toggle('mudo', mudo);
      var r = soando ? t('abertura.somDesligar', 'Desligar a música')
                     : t('abertura.somLigar', 'Ligar a música');
      btnSom.setAttribute('aria-label', r);
      btnSom.title = r;
    }

    function tentarTocar() {
      if (mudoPref()) { soando = false; pintaSom(); return; }
      var p;
      try { p = audio.play(); } catch (e) { return; }
      if (p && p.then) {
        p.then(function () { soando = true; pintaSom(); })
         .catch(function () { soando = false; pintaSom(); });
      } else {
        soando = true; pintaSom();
      }
    }

    // Primeiro gesto em qualquer lugar da página liga a música, se o
    // navegador tiver recusado o play automático.
    function noPrimeiroGesto() {
      if (!soando && !fechado) tentarTocar();
    }

    btnSom.addEventListener('click', function (ev) {
      ev.stopPropagation();
      if (soando) { audio.pause(); soando = false; pintaSom(); gravarPref(true); }
      else { gravarPref(false); tentarTocar(); }
    });

    pintaSom();

    // ---------------------------------------------------------------
    // Passagem das pranchas
    // ---------------------------------------------------------------
    var atual = -1;
    var relogio = null;
    var fechado = false;

    function carregar(ix) {
      if (ix < 0 || ix >= SLIDES.length) return;
      if (imgs[ix].getAttribute('src')) return;
      imgs[ix].src = prefixo + SLIDES[ix].arq;
    }

    function ir(ix) {
      if (fechado) return;
      if (ix >= SLIDES.length) { fechar(); return; }
      if (ix < 0) ix = 0;
      if (relogio) { clearTimeout(relogio); relogio = null; }

      if (atual >= 0) {
        // A deriva so e desarmada DEPOIS do crossfade: tirar .andando
        // junto com .atual devolveria o transform a escala 1 de um quadro
        // para o outro, e o corte apareceria no meio do fade.
        var saindo = imgs[atual];
        saindo.classList.remove('atual');
        setTimeout(function () {
          if (imgs[atual] !== saindo) saindo.classList.remove('andando');
        }, fade + 60);
      }
      atual = ix;
      carregar(ix);
      carregar(ix + 1);
      carregar(ix + 2);

      fundoVez = 1 - fundoVez;
      fundos[fundoVez].src = prefixo + SLIDES[ix].arq;
      fundos[fundoVez].classList.add('atual');
      fundos[1 - fundoVez].classList.remove('atual');

      var img = imgs[ix];
      img.classList.add('atual');
      // a deriva começa no quadro seguinte, senão a transição não pega
      global.requestAnimationFrame(function () {
        global.requestAnimationFrame(function () {
          if (atual === ix && !fechado) img.classList.add('andando');
        });
      });
      img.style.setProperty('--abertura-deriva', (SLIDES[ix].dur + fade) + 'ms');

      bolinhas.forEach(function (b, i) {
        b.classList.toggle('atual', i === ix);
        if (i === ix) b.setAttribute('aria-current', 'true');
        else b.removeAttribute('aria-current');
      });

      var txt = (emIngles() || telaEstreita())
        ? t('abertura.legenda.' + SLIDES[ix].chave, LEGENDA_PT[SLIDES[ix].chave])
        : '';
      legendaTxt.textContent = txt;
      legenda.hidden = !txt;

      relogio = setTimeout(function () { ir(ix + 1); }, SLIDES[ix].dur);
    }

    function fechar() {
      if (fechado) return;
      fechado = true;
      if (relogio) { clearTimeout(relogio); relogio = null; }
      marcarVista();
      document.removeEventListener('keydown', naTecla, true);
      document.removeEventListener('pointerdown', noPrimeiroGesto, true);
      raiz.classList.add('saindo');
      try { audio.pause(); } catch (e) { /* já parado */ }
      setTimeout(function () {
        if (raiz.parentNode) raiz.parentNode.removeChild(raiz);
        document.documentElement.classList.remove('com-abertura');
        // a marca saiu: agora a trilha do jogo pode entrar, baixa
        if (NS.trilha) NS.trilha.retomar();
        if (opts.aoTerminar) opts.aoTerminar();
      }, 420);
    }

    function naTecla(ev) {
      if (fechado) return;
      noPrimeiroGesto();
      if (ev.key === 'Escape') { ev.preventDefault(); fechar(); return; }
      if (ev.key === 'ArrowRight' || ev.key === ' ' || ev.key === 'Enter') {
        ev.preventDefault(); ir(atual + 1); return;
      }
      if (ev.key === 'ArrowLeft') { ev.preventDefault(); ir(atual - 1); return; }
    }

    palco.addEventListener('click', function () { ir(atual + 1); });

    document.addEventListener('keydown', naTecla, true);
    document.addEventListener('pointerdown', noPrimeiroGesto, true);

    // A TRILHA DO JOGO CALA ENQUANTO ISTO RODA. São duas músicas, e as
    // duas juntas seriam barulho. A marca `com-abertura` no <html> é o
    // que a trilha lê — ver src/shared/trilha.js.
    document.documentElement.classList.add('com-abertura');
    if (NS.trilha) NS.trilha.parar();
    document.body.appendChild(raiz);
    pintaSom();
    tentarTocar();

    // Só entra em cena depois de a primeira prancha estar pronta — e no
    // máximo em 2,5 s, para uma imagem que não carrega não segurar o jogo.
    carregar(0);
    var entrou = false;
    function entrar() {
      if (entrou || fechado) return;
      entrou = true;
      raiz.classList.add('dentro');
      ir(0);
    }
    function medirNativa() {
      var w = imgs[0].naturalWidth, h = imgs[0].naturalHeight;
      if (!w || !h) return;
      raiz.style.setProperty('--abertura-nativa', w + 'px');
      raiz.style.setProperty('--abertura-proporcao', (w / h).toFixed(4));
    }
    if (imgs[0].complete) { medirNativa(); entrar(); }
    else {
      imgs[0].addEventListener('load', function () { medirNativa(); entrar(); });
      imgs[0].addEventListener('error', entrar);
    }
    setTimeout(entrar, 2500);

    btnPular.focus();
    return { fechar: fechar };
  }

  NS.abertura = {
    SLIDES: SLIDES,
    vista: vista,
    marcarVista: marcarVista,
    /** Mostra a abertura só na primeira visita (ou com ?abertura=1). */
    deveMostrar: function () {
      var forcado = null;
      try { forcado = new global.URLSearchParams(global.location.search).get('abertura'); }
      catch (e) { /* URL exótica */ }
      if (forcado === '1') return true;
      if (forcado === '0') return false;
      return !vista();
    },
    tocar: tocar
  };
})(window);
