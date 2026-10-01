/* =====================================================================
 * Guarapuava — a trilha do jogo
 * ---------------------------------------------------------------------
 * A música que abria o jogo passou para o FUNDO: ela toca baixa durante
 * a partida inteira — o índice e as seis cenas —, enquanto a abertura
 * ganhou uma trilha própria, de suspense (ver src/shared/abertura.js).
 *
 * Quatro decisões que não são óbvias:
 *
 *   1. BAIXA DE VERDADE. VOLUME é 0,16, não 0,5 "baixinho". Música de
 *      fundo que disputa atenção com o texto histórico atrapalha a
 *      leitura, e numa cena de batalha ela some sob o próprio jogo. O
 *      número existe para ser mexido num lugar só.
 *   2. AUTOPLAY DE SOM NÃO EXISTE — a mesma regra da abertura. Tenta,
 *      não insiste, e liga no primeiro clique ou tecla que vier. Sem
 *      isso a página tentaria tocar a cada carga e falharia em silêncio.
 *   3. UMA PREFERÊNCIA SÓ, ENTRE PÁGINAS. Nos arquivos separados cada
 *      cena é uma página nova, e sem `localStorage` quem desligasse a
 *      música a ouviria voltar na cena seguinte. Ligada ou desligada, a
 *      escolha atravessa.
 *   4. A ABERTURA TEM PREFERÊNCIA. Enquanto as dez pranchas estão na
 *      tela, esta trilha fica calada: são duas músicas, e as duas juntas
 *      seriam barulho. `html.com-abertura` é a marca que a abertura já
 *      põe na página, então não é preciso combinar nada entre os dois.
 *
 * Script clássico, sem build step. Depende só de Guarapuava.i18n, e
 * monta-se sozinho ao lado do seletor de idioma de qualquer página.
 * ===================================================================== */
(function (global) {
  'use strict';

  var NS = global.Guarapuava = global.Guarapuava || {};
  // UMA PREFERÊNCIA DE SOM PARA O JOGO INTEIRO.
  //
  // Eram duas, e o efeito foi o pior possível: a abertura não gravava
  // nada — começava tocando sempre — e esta trilha gravava para sempre.
  // Quem desligasse a música uma vez, numa sessão qualquer, nunca mais
  // ouvia o jogo; a abertura continuava tocando toda vez, provando que o
  // som funcionava, e o jogo ficava mudo. Dá exatamente a leitura de "a
  // música ambiente foi retirada", sem nada ter sido retirado.
  //
  // A chave é nova e neutra (`som`, não `trilha`), e herda o valor da
  // antiga na primeira leitura: a escolha de quem já desligou é dele, e
  // não é para eu reescrevê-la sem avisar — o que muda é ela passar a
  // valer para as duas músicas, e o estado ficar legível na tela.
  var CHAVE = 'guarapuava.som.mudo';
  var CHAVE_VELHA = 'guarapuava.trilha.mudo';
  var VOLUME = 0.16;

  /**
   * Onde estão os arquivos de som, visto DESTA página.
   *
   * As cenas de desenvolvimento vivem em `cenas/`, um nível abaixo da
   * raiz; o índice, o `dist/` e o artifact publicado estão na mesma pasta
   * de `som/`. É a única diferença, e ela dá para ler do próprio caminho.
   */
  function base() {
    var p = '';
    try { p = global.location.pathname || ''; } catch (e) { /* URL exótica */ }
    return p.indexOf('/cenas/') !== -1 ? '../som/' : 'som/';
  }

  function t(chave, pt) {
    return (NS.i18n && NS.i18n.t) ? NS.i18n.t(chave, pt) : pt;
  }

  function mudoSalvo() {
    try {
      var v = global.localStorage.getItem(CHAVE);
      if (v === null) v = global.localStorage.getItem(CHAVE_VELHA);
      return v === '1';
    } catch (e) { return false; }
  }

  function salvarMudo(v) {
    try {
      global.localStorage.setItem(CHAVE, v ? '1' : '0');
      global.localStorage.removeItem(CHAVE_VELHA);
    } catch (e) { /* sem storage */ }
  }

  /** Avisa quem mais tenha som na página — hoje, a abertura. */
  var ouvintesSom = [];
  function espalhar() {
    ouvintesSom.forEach(function (fn) {
      try { fn(mudo); } catch (e) { /* um ouvinte quebrado não derruba os outros */ }
    });
  }

  var audio = null, botao = null, mudo = false, tocando = false, montado = false;

  function naAbertura() {
    return document.documentElement.classList.contains('com-abertura');
  }

  /**
   * O ESTADO TEM DE SER LEGÍVEL. Um ♪ de 34 pixels com um risco em cima é
   * invisível na prática: quem desligou sem querer não tem como descobrir
   * por que o jogo está mudo. Desligado, o botão escreve que está
   * desligado; ligado, volta a ser só o símbolo.
   */
  function pintar() {
    if (!botao) return;
    botao.classList.toggle('mudo', mudo);
    botao.textContent = mudo ? '♪ ' + t('trilha.desligada', 'som desligado') : '♪';
    var r = mudo ? t('trilha.ligar', 'Ligar a música') : t('trilha.desligar', 'Desligar a música');
    botao.setAttribute('aria-label', r);
    botao.setAttribute('aria-pressed', mudo ? 'false' : 'true');
    botao.title = r;
  }

  function tentarTocar() {
    if (!audio || mudo || naAbertura()) return;
    var p;
    try { p = audio.play(); } catch (e) { return; }
    if (p && p.then) p.then(function () { tocando = true; }).catch(function () { tocando = false; });
    else tocando = true;
  }

  function parar() {
    tocando = false;
    if (audio) { try { audio.pause(); } catch (e) { /* já parado */ } }
  }

  function noGesto() {
    if (!tocando) tentarTocar();
  }

  /**
   * Põe o botão no lugar, se ele não estiver lá.
   *
   * Na PÁGINA ÚNICA o roteador troca o conteúdo de `#app` inteiro a cada
   * navegação, e o seletor de idioma — a casa deste botão — mora lá
   * dentro. Sem isto, o botão existia no índice e sumia na primeira cena,
   * enquanto a música seguia tocando sem jeito de desligar. O áudio não
   * tem esse problema: ele fica no <body>, fora do `#app`, e é isso que
   * faz a trilha atravessar as cenas sem recomeçar.
   */
  function garantirBotao() {
    if (!botao || botao.isConnected) return;
    var casa = document.getElementById('seletor-idioma');
    if (casa && casa.parentNode) {
      botao.classList.remove('trilha-solta');
      casa.parentNode.insertBefore(botao, casa);
    } else {
      botao.classList.add('trilha-solta');
      document.body.appendChild(botao);
    }
  }

  /** Monta o botão e o áudio. Chamada sozinha no carregamento da página. */
  function montar() {
    if (montado || !document.body) return;
    montado = true;
    mudo = mudoSalvo();

    audio = document.createElement('audio');
    audio.loop = true;
    audio.preload = 'auto';
    audio.src = base() + 'jogo.mp3';
    audio.volume = VOLUME;
    audio.setAttribute('aria-hidden', 'true');
    document.body.appendChild(audio);

    botao = document.createElement('button');
    botao.type = 'button';
    botao.className = 'trilha-btn';
    botao.id = 'trilha-btn';
    botao.textContent = '♪';
    botao.addEventListener('click', function () {
      definirMudo(!mudo);
    });

    // Ao lado do seletor de idioma: é onde já mora o controle de página
    // em toda tela do jogo. Sem seletor — numa cena autocontida, por
    // exemplo —, o botão fica preso no canto, que é melhor do que não
    // existir.
    garantirBotao();
    pintar();

    document.addEventListener('pointerdown', noGesto, true);
    document.addEventListener('keydown', noGesto, true);
    // Aba escondida não precisa de música tocando atrás.
    document.addEventListener('visibilitychange', function () {
      if (document.hidden) parar();
      else if (!mudo) tentarTocar();
    });
    tentarTocar();
  }

  /** Liga ou desliga o som do jogo inteiro, grave a preferência e avise. */
  function definirMudo(v) {
    mudo = !!v;
    salvarMudo(mudo);
    if (mudo) parar(); else tentarTocar();
    pintar();
    espalhar();
  }

  NS.trilha = {
    VOLUME: VOLUME,
    /** A preferência de som, lida por quem mais toque alguma coisa. */
    mudoSalvo: mudoSalvo,
    definirMudo: definirMudo,
    /** Avisa quando a preferência muda; devolve o valor corrente de saída. */
    aoMudarSom: function (fn) {
      if (typeof fn === 'function') ouvintesSom.push(fn);
      return mudo;
    },
    montar: montar,
    /** O roteador da página única chama isto depois de redesenhar a tela. */
    garantirBotao: garantirBotao,
    /** A abertura chama isto quando termina, para a trilha assumir. */
    retomar: function () { if (!mudo) tentarTocar(); },
    parar: parar,
    get mudo() { return mudo; }
  };

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', montar);
  } else {
    montar();
  }
})(window);
