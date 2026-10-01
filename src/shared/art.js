/* =====================================================================
 * Guarapuava — arte compartilhada entre as cenas
 * ---------------------------------------------------------------------
 * Fonte única de verdade para os sprites de unidade, a araucária, as
 * nuvens e a paleta. Antes deste arquivo cada cena carregava a sua
 * própria cópia colada dessas funções, e as cópias já haviam divergido
 * em silêncio — o que o README do projeto apontava como a maior dívida
 * técnica, e o que de fato aconteceu:
 *
 *   - drawUnits tinha 4 variantes reais em 5 cenas, com duas assinaturas
 *     diferentes (a cena 01 recebia `armed` booleano; as outras, `kind`).
 *   - O soldado das cenas 03/04/05 havia perdido os botões de latão, a
 *     escarcela do tricórnio e o mosquete, que as cenas 01/02 ainda
 *     tinham. O guia de estilo lista "botões" na especificação do
 *     soldado, então a versão com botões é a correta.
 *   - A araucária das cenas 03/04/05/06 havia perdido as raízes discretas
 *     na base, que a cena 02 ainda tinha e que o guia também exige.
 *   - As nuvens das cenas 04/05 haviam perdido a camada base suave, os
 *     realces superiores e a base sombreada.
 *
 * Este módulo consolida a UNIÃO fiel ao guia de estilo: cada elemento que
 * o guia especifica está presente, e a variação que é legítima entre
 * cenas (pose do soldado, cor do tronco, céu de dia ou de entardecer)
 * virou parâmetro em vez de cópia divergente.
 *
 * Script clássico de propósito, não módulo ES: as cenas abrem tanto por
 * http:// quanto por file://, sem build step.
 * ===================================================================== */
(function (global) {
  'use strict';

  var NS = global.Guarapuava = global.Guarapuava || {};

  // -------------------------------------------------------------------
  // Paleta — os valores que apareciam repetidos e soltos nas cenas.
  // -------------------------------------------------------------------
  var PALETTE = {
    // madeira e estrutura
    woodDark: 0x4a3626,
    woodMid: 0x5a4126,
    woodEdge: 0x46321d,
    woodDeep: 0x2e2114,
    woodPost: 0x4a3420,

    // vegetação
    foliage: 0x3f5a38,
    foliageFar: 0x4c5a44,
    field: 0x8a9a5a,
    fieldLight: 0x93a468,
    grass: 0x7a9c4e,

    // figuras
    skinTones: [0xcfa876, 0xc2966a, 0xd8b283],
    coatTones: [0x3b4a63, 0x334059, 0x42526e],
    shirtTones: [0x7a5a35, 0x6e5030, 0x86633c],
    brass: 0xd9b968,
    facing: 0x8f2d24,
    leather: 0x241a0e,
    boot: 0x18120a,
    trouser: 0xb8b0a0,
    cassock: 0x1c1a18,
    tricorn: 0x1c1712,
    hair: 0x241c12,
    sash: 0x8a6b45,

    // cocar Kaingang — dualidade ritual Kamé (preto) / Kairu (vermelho).
    // Penas de ave doméstica tingidas, não penas exóticas naturais.
    kameBlack: 0x171009,
    kairuRed: 0x8f2418,
    cord: 0x6b5230,

    // interface
    gold: 0xe0bb6f,
    hpGood: 0x5c7a3d,
    hpWarn: 0xb8862f,
    hpBad: 0x963826
  };

  // Céu de dia e céu de entardecer. A cena 03 (A Ordem do Padre) se passa
  // ao entardecer e por isso usa tons quentes — isso é intencional, não
  // divergência, então virou parâmetro.
  var CLOUD_DAY = {
    soft: 0xeaf4fb, softAlpha: 0.42,
    body: 0xffffff,
    shade: 0xd7e7f3, shadeAlpha: 0.22,
    bobAmp: 1.4, bobRate: 0.00045, phaseRate: 0.0012, wobbleAmp: 0.9
  };
  var CLOUD_DUSK = {
    soft: 0xf7efe4, softAlpha: 0.42,
    body: 0xfff7ee,
    shade: 0xe7d4cb, shadeAlpha: 0.18,
    bobAmp: 1.2, bobRate: 0.00038, phaseRate: 0.0011, wobbleAmp: 0.8
  };

  // -------------------------------------------------------------------
  // Araucária — estrutura em verticilos (a versão em candelabro de dois
  // braços foi descartada). Quatro andares de galhos, o terceiro mais
  // largo, coroa arredondada no ápice e raízes discretas na base.
  // -------------------------------------------------------------------
  function drawAraucaria(g, x, h, color, alpha, variant, baseY, opts) {
    variant = variant || 0;
    baseY = baseY === undefined ? 200 : baseY;
    opts = opts || {};
    var wood = opts.wood === undefined ? PALETTE.woodDark : opts.wood;
    var roots = opts.roots === false ? false : true;

    var topY = baseY - h;
    var lean = Math.sin((x + variant * 31) * 0.08) * h * 0.012;
    var trunkW = Math.max(1.2, h * 0.030);

    // tronco fino e longo
    g.lineStyle(trunkW, wood, alpha);
    g.beginPath();
    g.moveTo(x, baseY);
    g.lineTo(x + lean, topY + h * 0.06);
    g.strokePath();

    // raízes discretas na base
    if (roots) {
      g.lineStyle(Math.max(0.9, trunkW * 0.55), wood, alpha * 0.70);
      g.beginPath(); g.moveTo(x, baseY - 1); g.lineTo(x - h * 0.050, baseY + 3); g.strokePath();
      g.beginPath(); g.moveTo(x, baseY - 1); g.lineTo(x + h * 0.050, baseY + 3); g.strokePath();
    }

    var levels = [
      { y: topY + h * 0.09, half: h * 0.18, lift: h * 0.020, tufts: 2 },
      { y: topY + h * 0.19, half: h * 0.34, lift: h * 0.025, tufts: 3 },
      { y: topY + h * 0.31, half: h * 0.43, lift: h * 0.032, tufts: 4 },
      { y: topY + h * 0.43, half: h * 0.36, lift: h * 0.025, tufts: 3 }
    ];

    // coroa arredondada no ápice — três círculos sobrepostos
    g.fillStyle(color, alpha);
    var topR = Math.max(1.8, h * 0.046);
    g.fillCircle(x + lean, topY + h * 0.045, topR * 1.15);
    g.fillCircle(x + lean - topR * 0.85, topY + h * 0.065, topR);
    g.fillCircle(x + lean + topR * 0.85, topY + h * 0.065, topR);

    levels.forEach(function (lv, li) {
      var cx = x + lean * (1 - li * 0.08);
      var branchW = Math.max(0.9, h * 0.017);
      var tuftR = Math.max(1.6, h * (0.040 + li * 0.002));
      g.lineStyle(branchW, wood, Math.min(1, alpha * 0.96));
      g.beginPath();
      g.moveTo(cx, lv.y);
      g.lineTo(cx - lv.half * 0.52, lv.y + lv.lift * 0.30);
      g.lineTo(cx - lv.half, lv.y - lv.lift);
      g.strokePath();
      g.beginPath();
      g.moveTo(cx, lv.y);
      g.lineTo(cx + lv.half * 0.52, lv.y + lv.lift * 0.30);
      g.lineTo(cx + lv.half, lv.y - lv.lift);
      g.strokePath();
      g.fillStyle(color, alpha);
      for (var k = 1; k <= lv.tufts; k++) {
        var f = k / lv.tufts;
        var wobble = ((k + li + variant) % 2 ? -1 : 1) * tuftR * 0.14;
        g.fillCircle(cx - lv.half * f, lv.y - lv.lift * f + wobble, tuftR * (0.82 + f * 0.20));
        g.fillCircle(cx + lv.half * f, lv.y - lv.lift * f + wobble, tuftR * (0.82 + f * 0.20));
      }
      g.fillCircle(cx, lv.y, tuftR * 0.78);
    });
  }

  // -------------------------------------------------------------------
  // Poste de paliçada.
  // -------------------------------------------------------------------
  function drawPost(g, x, yBase, h) {
    g.fillStyle(PALETTE.woodMid, 1);
    g.fillRect(x - 3.2, yBase - h, 6.4, h);
    g.fillStyle(PALETTE.woodEdge, 1);
    g.fillTriangle(x - 3.2, yBase - h, x + 3.2, yBase - h, x, yBase - h - 6);
    g.lineStyle(1, PALETTE.woodDeep, 0.6);
    g.strokeRect(x - 3.2, yBase - h, 6.4, h);
  }

  // -------------------------------------------------------------------
  // Nuvens — elipses sobrepostas com deriva horizontal e bob em seno.
  // `clouds` é a lista de { x, y, scale, alpha, speed } da cena.
  // -------------------------------------------------------------------
  function drawClouds(g, clouds, time, width, opts) {
    opts = opts || {};
    var P = opts.sky === 'dusk' ? CLOUD_DUSK : CLOUD_DAY;
    var span = width + 140;

    function drawCloud(cx, cy, scale, alpha, phase) {
      var wobble = Math.sin(phase) * P.wobbleAmp;
      // camada base mais macia
      g.fillStyle(P.soft, alpha * P.softAlpha);
      g.fillEllipse(cx, cy + 2.0 * scale, 48 * scale, 16 * scale);
      // volumes principais
      g.fillStyle(P.body, alpha);
      g.fillEllipse(cx, cy, 30 * scale, 11 * scale);
      g.fillEllipse(cx - 17 * scale, cy + 2.8 * scale, 18 * scale, 9.4 * scale);
      g.fillEllipse(cx + 17 * scale, cy + 2.3 * scale, 20 * scale, 9.8 * scale);
      g.fillEllipse(cx - 6 * scale, cy - 5.4 * scale, 18 * scale, 10 * scale);
      g.fillEllipse(cx + 9 * scale, cy - 4.8 * scale, 16 * scale, 9 * scale);
      // realces superiores
      g.fillStyle(P.body, alpha * 0.70);
      g.fillEllipse(cx - 10 * scale, cy - 6.4 * scale, 11 * scale, 5.5 * scale);
      g.fillEllipse(cx + 6 * scale, cy - 5.8 * scale, 12 * scale, 5.8 * scale);
      // base levemente sombreada
      g.fillStyle(P.shade, alpha * P.shadeAlpha);
      g.fillEllipse(cx + 2 * scale, cy + 4.6 * scale + wobble * 0.15, 38 * scale, 9 * scale);
    }

    clouds.forEach(function (c, i) {
      var drift = (time * 0.001 * c.speed * 10) % span;
      var x = c.x + drift;
      if (x > width + span / 2) x -= span;
      var y = c.y + Math.sin(time * P.bobRate + i * 1.7) * P.bobAmp;
      drawCloud(x, y, c.scale, c.alpha, time * P.phaseRate + i);
    });
  }

  // -------------------------------------------------------------------
  // Figura de unidade, desenhada a partir de um único fator de escala S.
  // Todas as juntas são preenchidas, nunca linhas soltas.
  //
  // kind: 'soldado' | 'miliciano' | 'colono' | 'padre' | 'kaingang' | 'paje'
  //     | 'kaingang-arqueiro' | 'aldeao' | 'trabalhador'
  //
  // 'miliciano' é o morador armado do Corpo de Milícias: mesma base do
  //     colono (camisa de pano, sem farda), mas com talabarte de couro,
  //     mosquete e chapéu redondo de feltro em vez do tricórnio. A
  //     silhueta tem de se distinguir do soldado de linha à primeira
  //     vista, porque a mecânica os trata de forma diferente.
  // 'trabalhador' desenha a mesma figura de 'aldeao'. São os lavradores
  //     pobres agregados e as pessoas escravizadas que sustentavam a
  //     tropa. NÃO existe marcador visual separando quem era escravizado:
  //     inventar um seria, na prática, tom de pele ou correntes, sem
  //     lastro em fonte e degradante. A composição do grupo fica no
  //     texto histórico, que é onde as fontes a colocam — a mesma lógica
  //     que o guia de estilo já aplica ao episódio das mulheres.
  // opts.pose: 'musket' (soldado empunhando mosquete) | 'rest' (braço baixo)
  // opts.tool:  para o colono, 'enxada' | 'none'
  // opts.anchor: 'top' (padrão — `y` é o topo da figura, como nas cenas
  //     narrativas) ou 'ground' (`y` é o chão sob os pés, como na batalha,
  //     onde a posição vem da projeção isométrica do terreno). No modo
  //     'ground' o bob vertical de respiração entra aqui, porque a batalha
  //     desenha uma unidade por vez em vez de uma fileira.
  //
  // Kaingang em grupo NÃO leva cocar nem pintura de guerra: são tratados
  // com o mesmo cuidado visual que as figuras europeias. O cocar aparece
  // só em 'kaingang-arqueiro', a figura solo/liderança.
  // -------------------------------------------------------------------
  function drawFigure(g, kind, x, y, S, time, seed, opts) {
    opts = opts || {};
    seed = seed || 0;
    var skin = PALETTE.skinTones[seed % 3];
    var coat = PALETTE.coatTones[seed % 3];
    var shirt = PALETTE.shirtTones[seed % 3];

    // sombra de contato — sempre no chão, antes de qualquer bob, para que a
    // figura pareça respirar sobre a sombra em vez de arrastá-la consigo.
    if (opts.anchor === 'ground') {
      var groundY = y;
      g.fillStyle(0x000000, 0.24);
      g.fillEllipse(x, groundY + 2, 15 * S, 5 * S);
      y = groundY - 47 * S + Math.sin(time * 0.0022 + seed * 1.7) * 1.2 * S;
    } else {
      g.fillStyle(0x000000, 0.24);
      g.fillEllipse(x, y + 47 * S, 15 * S, 5 * S);
    }

    if (kind === 'dragao') {
      // DRAGAO — cavalaria da Real Expedicao. A montaria e desenhada de
      // perfil, olhando para o lado do avanco: e a silhueta que se le num
      // tabuleiro isometrico, onde a figura tem uns quarenta pixels de alto.
      // O cavaleiro reaproveita a farda do soldado (mesmo azul, mesmos
      // botoes de latao), porque e a mesma tropa — o que muda e a montaria,
      // a espada no lugar do mosquetao e a bota alta de montaria.
      var chao = opts.anchor === 'ground' ? y + 47 * S : y + 47 * S;
      var lado = opts.espelho ? -1 : 1;
      var X = function (d) { return x + d * S * lado; };
      var Y = function (d) { return chao + d * S; };
      var pelagem = [0x4a3526, 0x6b4a30, 0x2e2620][seed % 3];
      var pelagemEscura = [0x33241a, 0x4c3420, 0x1d1814][seed % 3];
      var crina = [0x241a10, 0x3a2a18, 0x120f0c][seed % 3];
      var passo = Math.sin(time * 0.006 + seed * 2.1) * 1.6 * S;

      // patas de tras, depois o corpo, depois as da frente: e o que da
      // profundidade sem precisar de duas camadas de Graphics
      g.fillStyle(pelagemEscura, 1);
      g.fillRect(X(-13), Y(-15), 3.4 * S, 15 * S);
      g.fillRect(X(6), Y(-15), 3.4 * S, 15 * S);
      g.fillStyle(0x1a1410, 0.9);
      g.fillRect(X(-13.4), Y(-2.6), 4.2 * S, 2.6 * S);
      g.fillRect(X(5.6), Y(-2.6), 4.2 * S, 2.6 * S);

      // tronco
      g.fillStyle(pelagem, 1);
      g.fillEllipse(X(-2), Y(-22), 26 * S, 13 * S);
      // garupa e peito, para o corpo nao ficar um ovo
      g.fillEllipse(X(-12), Y(-23), 12 * S, 12 * S);
      g.fillEllipse(X(8), Y(-22), 11 * S, 11 * S);

      // patas da frente, com o passo
      g.fillStyle(pelagem, 1);
      g.fillRect(X(7) + passo, Y(-15), 3.4 * S, 15 * S);
      g.fillRect(X(-11) - passo, Y(-15), 3.4 * S, 15 * S);
      g.fillStyle(0x1a1410, 0.9);
      g.fillRect(X(6.6) + passo, Y(-2.6), 4.2 * S, 2.6 * S);
      g.fillRect(X(-11.4) - passo, Y(-2.6), 4.2 * S, 2.6 * S);

      // pescoco e cabeca
      g.fillStyle(pelagem, 1);
      g.beginPath();
      g.moveTo(X(9), Y(-27));
      g.lineTo(X(16), Y(-40));
      g.lineTo(X(21), Y(-39));
      g.lineTo(X(14), Y(-23));
      g.closePath(); g.fillPath();
      g.fillEllipse(X(20), Y(-40), 10 * S, 6 * S);
      g.fillStyle(pelagemEscura, 1);
      g.fillEllipse(X(24), Y(-38.5), 5 * S, 3.6 * S);
      // orelha
      g.fillStyle(pelagem, 1);
      g.fillTriangle(X(17), Y(-43), X(19), Y(-43), X(17.6), Y(-46.5));
      // olho
      g.fillStyle(0x0d0a07, 0.9);
      g.fillCircle(X(21), Y(-41), 0.9 * S);
      // crina, do topo do pescoco ate a cernelha
      g.fillStyle(crina, 0.95);
      g.beginPath();
      g.moveTo(X(16), Y(-42));
      g.lineTo(X(9), Y(-30));
      g.lineTo(X(6), Y(-28));
      g.lineTo(X(13), Y(-41));
      g.closePath(); g.fillPath();
      // rabo
      g.beginPath();
      g.moveTo(X(-15), Y(-28));
      g.lineTo(X(-21), Y(-18));
      g.lineTo(X(-18), Y(-8));
      g.lineTo(X(-15), Y(-9));
      g.lineTo(X(-17), Y(-19));
      g.lineTo(X(-13), Y(-27));
      g.closePath(); g.fillPath();
      // redea
      g.lineStyle(0.7 * S, 0x3a2a18, 0.9);
      g.beginPath(); g.moveTo(X(21), Y(-40)); g.lineTo(X(4), Y(-30)); g.strokePath();

      // xairel e sela
      g.fillStyle(PALETTE.facing, 0.95);
      g.fillRect(X(-9), Y(-29), 13 * S, 6 * S);
      g.fillStyle(PALETTE.brass, 0.9);
      g.fillRect(X(-9), Y(-24), 13 * S, 1.2 * S);
      g.fillStyle(0x3a2a18, 1);
      g.fillEllipse(X(-2.5), Y(-30), 12 * S, 4 * S);

      // --- cavaleiro ---
      var cy = Y(-30);   // assento
      // perna, dobrada no estribo
      g.fillStyle(coat, 0.98);
      g.fillRect(X(-3), cy - 1 * S, 4.5 * S, 8 * S);
      g.fillStyle(PALETTE.boot, 0.95);
      g.fillRect(X(-3.4), cy + 6 * S, 5 * S, 7 * S);   // bota alta de montaria
      g.fillStyle(0x2a1d10, 0.9);
      g.fillRect(X(-4), cy + 11 * S, 6 * S, 2.4 * S);  // estribo
      // tronco fardado
      g.fillStyle(coat, 0.98);
      g.fillRect(X(-4), cy - 17 * S, 10 * S, 17 * S);
      g.fillStyle(PALETTE.facing, 0.92);
      g.fillRect(X(-0.5), cy - 17 * S, 3 * S, 17 * S);
      g.fillStyle(PALETTE.leather, 0.9);
      g.fillRect(X(-4), cy - 7 * S, 10 * S, 2.2 * S);
      // botoes de latao — o guia lista botoes na farda, e aqui e a mesma
      g.fillStyle(PALETTE.brass, 0.95);
      for (var bt = 0; bt < 3; bt++) g.fillCircle(X(2.4), cy - (14 - bt * 3.4) * S, 0.75 * S);
      // braco da redea
      g.fillStyle(coat, 0.95);
      g.fillRect(X(4), cy - 13 * S, 5 * S, 3 * S);
      // cabeca
      g.fillStyle(skin, 1);
      g.fillCircle(X(1), cy - 21 * S, 4.4 * S);
      g.fillStyle(0x000000, 0.16);
      g.fillCircle(X(2.6), cy - 20 * S, 3 * S);
      // tricornio
      g.fillStyle(PALETTE.tricorn, 1);
      g.beginPath();
      g.moveTo(X(-6), cy - 23 * S); g.lineTo(X(1), cy - 28 * S); g.lineTo(X(8), cy - 23 * S);
      g.lineTo(X(5), cy - 21.5 * S); g.lineTo(X(1), cy - 24.5 * S); g.lineTo(X(-3), cy - 21.5 * S);
      g.closePath(); g.fillPath();
      // espada erguida — a arma do dragao na planilha
      g.fillStyle(skin, 1);
      g.fillRect(X(-8), cy - 17 * S, 4 * S, 3 * S);
      g.lineStyle(1.5 * S, 0xc9c4b4, 0.95);
      g.beginPath(); g.moveTo(X(-7), cy - 16 * S); g.lineTo(X(-14), cy - 30 * S); g.strokePath();
      g.lineStyle(1.1 * S, PALETTE.brass, 0.95);
      g.beginPath(); g.moveTo(X(-9.5), cy - 18 * S); g.lineTo(X(-5), cy - 15 * S); g.strokePath();
      return;
    }

    if (kind === 'aldeia-mulher' || kind === 'aldeia-crianca') {
      // POPULAÇÃO CIVIL DA ALDEIA KAINGANG — não combatentes.
      //
      // ONDE ISTO VALE, E ONDE NÃO VALE. O guia veta figura feminina do
      // EPISÓDIO DAS MULHERES NO ABARRACAMENTO: aquilo fica só em texto, e
      // a regra não muda. Isto aqui é outra coisa — uma aldeia com gente
      // vivendo nela, do lado oposto do mapa. Mostrar os Kaingang só como
      // coluna de assalto é que seria a leitura pobre.
      //
      // Estas figuras não são alvo: a cena 06 recusa ordem de ataque contra
      // elas. Um jogo sobre esta fronteira não precisa oferecer isso.
      var crianca = kind === 'aldeia-crianca';
      var E = crianca ? 0.66 : 1;          // criança é a mesma figura, menor
      var yb = y + (crianca ? 14 * S : 0);
      var panoTons = [0x8a6b45, 0x7d5f3c, 0x96764e];
      var pano = panoTons[seed % 3];

      // pernas
      g.fillStyle(skin, 1);
      g.fillRect(x - 3.4 * S * E, yb + 34 * S, 3 * S * E, 12 * S * E);
      g.fillRect(x + 0.6 * S * E, yb + 34 * S, 3 * S * E, 12 * S * E);
      // veste de pano, presa no ombro
      g.fillStyle(pano, 1);
      g.beginPath();
      g.moveTo(x - 6.5 * S * E, yb + 15 * S);
      g.lineTo(x + 6.5 * S * E, yb + 15 * S);
      g.lineTo(x + 7.6 * S * E, yb + 35 * S);
      g.lineTo(x - 7.6 * S * E, yb + 35 * S);
      g.closePath(); g.fillPath();
      g.fillStyle(0x000000, 0.12);
      g.fillRect(x + 1 * S * E, yb + 15 * S, 5.5 * S * E, 20 * S);
      // braços
      g.fillStyle(skin, 1);
      g.fillRect(x - 9 * S * E, yb + 17 * S, 2.8 * S * E, 12 * S * E);
      g.fillRect(x + 6.2 * S * E, yb + 17 * S, 2.8 * S * E, 12 * S * E);
      // cabeça e cabelo — franja reta e cabelo longo escuro
      g.fillStyle(skin, 1);
      g.fillCircle(x, yb + 10 * S, 4.4 * S * E);
      g.fillStyle(0x000000, 0.16);
      g.fillCircle(x + 1.8 * S * E, yb + 11 * S, 3 * S * E);
      g.fillStyle(PALETTE.hair, 1);
      g.fillEllipse(x, yb + 6.6 * S, 9.2 * S * E, 4.4 * S * E);
      if (!crianca) {
        g.fillRect(x - 4.6 * S * E, yb + 7.5 * S, 2.4 * S * E, 11 * S * E);
        g.fillRect(x + 2.2 * S * E, yb + 7.5 * S, 2.4 * S * E, 11 * S * E);
        // cesto ao quadril, de quem está no serviço da aldeia
        g.fillStyle(0x9a7b4a, 0.95);
        g.fillEllipse(x + 9.6 * S, yb + 26 * S, 5.2 * S, 5.6 * S);
        g.lineStyle(0.6 * S, 0x6b5230, 0.8);
        g.beginPath(); g.moveTo(x + 6.6 * S, yb + 25 * S); g.lineTo(x + 12.6 * S, yb + 25 * S); g.strokePath();
      }
      return;
    }

    if (kind === 'aldeao' || kind === 'trabalhador') {
      // Aldeão: figura de trabalho, roupa de pano cru, saco a tiracolo.
      // Não combate — só coleta e carrega.
      g.fillStyle(0x6b6248, 1);
      g.fillRect(x - 4 * S, y + 33 * S, 3.4 * S, 12 * S);
      g.fillRect(x + 1.4 * S, y + 33 * S, 3.4 * S, 12 * S);
      g.fillStyle(0x8a7d54, 1);
      g.fillRect(x - 7 * S, y + 15 * S, 14 * S, 21 * S);
      g.fillStyle(0x6b6248, 0.7);
      g.fillRect(x - 7 * S, y + 27 * S, 14 * S, 3 * S);
      g.fillStyle(0x8a7d54, 1);
      g.fillRect(x - 9.5 * S, y + 17 * S, 3 * S, 12 * S);
      g.fillRect(x + 6.5 * S, y + 17 * S, 3 * S, 12 * S);
      g.fillStyle(0x5a5240, 0.85);
      g.fillEllipse(x + 9 * S, y + 25 * S, 5 * S, 6 * S);
      g.fillStyle(skin, 1);
      g.fillCircle(x, y + 10 * S, 4.6 * S);
      g.fillStyle(0x000000, 0.16);
      g.fillCircle(x + 2 * S, y + 11 * S, 3.2 * S);
      g.fillStyle(0x3a2c1c, 1);
      g.fillEllipse(x, y + 6 * S, 6.6 * S, 3.6 * S);
      return;
    }

    if (kind === 'soldado' || kind === 'miliciano' || kind === 'colono') {
      var soldado = kind === 'soldado';
      var miliciano = kind === 'miliciano';
      var armed = soldado || miliciano;
      var pose = opts.pose || (armed ? 'musket' : 'enxada');

      // botas
      g.fillStyle(PALETTE.boot, 0.95);
      g.fillRect(x - 5 * S, y + 39 * S, 4 * S, 7 * S);
      g.fillRect(x + 1 * S, y + 39 * S, 4 * S, 7 * S);
      // calça / coxa
      g.fillStyle(soldado ? PALETTE.trouser : 0x8a7048, 0.95);
      g.fillRect(x - 5 * S, y + 31 * S, 4 * S, 9 * S);
      g.fillRect(x + 1 * S, y + 31 * S, 4 * S, 9 * S);

      if (armed) {
        // Torso: farda azul de debrum vermelho e botões de latão só no
        // soldado de linha. O miliciano é morador armado, de camisa de
        // pano e talabarte de couro cruzado — sem farda, sem botões.
        var torso = soldado ? coat : shirt;
        g.fillStyle(torso, 0.98);
        g.fillRect(x - 7 * S, y + 13 * S, 14 * S, 19 * S);
        if (soldado) {
          // debrum central no peitoral
          g.fillStyle(PALETTE.facing, 0.92);
          g.fillRect(x - 2 * S, y + 13 * S, 4 * S, 19 * S);
        } else {
          // talabarte cruzado sobre o peito
          g.lineStyle(2.2 * S, PALETTE.leather, 0.85);
          g.beginPath();
          g.moveTo(x - 6.5 * S, y + 14 * S);
          g.lineTo(x + 5.5 * S, y + 27 * S);
          g.strokePath();
        }
        // cinturão
        g.fillStyle(PALETTE.leather, 0.9);
        g.fillRect(x - 7 * S, y + 25 * S, 14 * S, 2.5 * S);
        if (soldado) {
          // botões de latão — o guia lista "botões" na farda do soldado
          g.fillStyle(PALETTE.brass, 0.95);
          g.fillCircle(x - 2 * S, y + 17 * S, 1.1 * S);
          g.fillCircle(x - 2 * S, y + 21 * S, 1.1 * S);
        }
        // braço traseiro, encolhido junto ao corpo
        g.fillStyle(torso, 0.9);
        g.fillRect(x - 9 * S, y + 15 * S, 3 * S, 11 * S);

        g.fillStyle(torso, 0.98);
        if (pose === 'musket') {
          // braço da frente erguido, segurando o mosquete
          g.beginPath();
          g.moveTo(x + 5 * S, y + 16 * S);
          g.lineTo(x + 13 * S, y + 10 * S);
          g.lineTo(x + 15 * S, y + 13 * S);
          g.lineTo(x + 7 * S, y + 20 * S);
          g.closePath(); g.fillPath();
          g.fillStyle(skin, 1);
          g.fillCircle(x + 14 * S, y + 11 * S, 2 * S);
        } else {
          // braço da frente relaxado ao lado do corpo
          g.beginPath();
          g.moveTo(x + 5 * S, y + 16 * S);
          g.lineTo(x + 12 * S, y + 16 * S);
          g.lineTo(x + 12 * S, y + 20 * S);
          g.lineTo(x + 7 * S, y + 20 * S);
          g.closePath(); g.fillPath();
        }

        // cabeça com sombreamento
        g.fillStyle(skin, 1);
        g.fillCircle(x, y + 10 * S, 4.6 * S);
        g.fillStyle(0x000000, 0.16);
        g.fillCircle(x + 2 * S, y + 11 * S, 3.2 * S);
        if (soldado) {
          // tricórnio: aba dobrada em três pontas
          g.fillStyle(PALETTE.tricorn, 1);
          g.beginPath();
          g.moveTo(x - 7 * S, y + 8 * S);
          g.lineTo(x, y + 3 * S);
          g.lineTo(x + 7 * S, y + 8 * S);
          g.lineTo(x + 4 * S, y + 9.5 * S);
          g.lineTo(x, y + 6.5 * S);
          g.lineTo(x - 4 * S, y + 9.5 * S);
          g.closePath(); g.fillPath();
          // escarcela de latão no chapéu
          g.fillStyle(PALETTE.brass, 0.95);
          g.fillCircle(x, y + 5 * S, 1.1 * S);
        } else {
          // chapéu redondo de feltro, aba curta e copa baixa
          g.fillStyle(0x3a2f23, 1);
          g.fillEllipse(x, y + 7.4 * S, 10 * S, 2.8 * S);
          g.fillStyle(0x4a3c2c, 1);
          g.fillEllipse(x, y + 5.2 * S, 5.8 * S, 3.4 * S);
        }

        if (pose === 'musket') {
          // mosquete: coronha, cano e baioneta
          g.fillStyle(0x2c1e10, 1);
          g.fillRect(x + 9 * S, y + 9 * S, 6 * S, 2.6 * S);
          g.lineStyle(1.6 * S, 0x1a1208, 1);
          g.beginPath();
          g.moveTo(x + 13 * S, y + 9 * S);
          g.lineTo(x + 24 * S, y - 1 * S);
          g.strokePath();
          g.fillStyle(0xcfcfc4, 1);
          g.fillCircle(x + 24 * S, y - 1 * S, 1.1 * S);
        }
      } else {
        // camisa
        g.fillStyle(shirt, 0.98);
        g.fillRect(x - 7 * S, y + 13 * S, 14 * S, 18 * S);
        // peito mais claro, camisa aberta
        g.fillStyle(0xd8c48f, 0.5);
        g.fillRect(x - 2 * S, y + 13 * S, 4 * S, 9 * S);
        // faixa na cintura
        g.fillStyle(0x3a2a14, 0.7);
        g.fillRect(x - 7 * S, y + 25 * S, 14 * S, 2 * S);
        // saco a tiracolo
        g.fillStyle(0x5a4326, 0.9);
        g.fillEllipse(x - 8 * S, y + 22 * S, 6 * S, 8 * S);
        // braço traseiro
        g.fillStyle(shirt, 0.9);
        g.fillRect(x - 9 * S, y + 15 * S, 3 * S, 10 * S);
        // braço da frente segurando a enxada
        g.fillStyle(shirt, 0.98);
        g.beginPath();
        g.moveTo(x + 5 * S, y + 16 * S);
        g.lineTo(x + 11 * S, y + 11 * S);
        g.lineTo(x + 13 * S, y + 13 * S);
        g.lineTo(x + 7 * S, y + 19 * S);
        g.closePath(); g.fillPath();
        g.fillStyle(skin, 1);
        g.fillCircle(x + 12 * S, y + 12 * S, 1.9 * S);
        // cabeça com sombreamento
        g.fillStyle(skin, 1);
        g.fillCircle(x, y + 10 * S, 4.6 * S);
        g.fillStyle(0x000000, 0.16);
        g.fillCircle(x + 2 * S, y + 11 * S, 3.2 * S);
        // chapéu de palha, aba larga e copa baixa
        g.fillStyle(0xc9a34a, 1);
        g.fillEllipse(x, y + 6.5 * S, 9.5 * S, 3 * S);
        g.fillStyle(0xb4903f, 1);
        g.fillEllipse(x, y + 4.5 * S, 5 * S, 3.2 * S);
        if (pose !== 'none') {
          // cabo da enxada e lâmina
          g.lineStyle(1.8 * S, PALETTE.woodPost, 1);
          g.beginPath();
          g.moveTo(x + 4 * S, y + 27 * S);
          g.lineTo(x + 12 * S, y + 12 * S);
          g.strokePath();
          g.fillStyle(0x2c2317, 1);
          g.fillRect(x + 10 * S, y + 10 * S, 6 * S, 2.6 * S);
        }
      }
      return;
    }

    if (kind === 'padre') {
      // sotaina preta de dobras, cíngulo, sem adorno
      g.fillStyle(PALETTE.boot, 0.95);
      g.fillRect(x - 3 * S, y + 41 * S, 3 * S, 5 * S);
      g.fillRect(x + 0.5 * S, y + 41 * S, 3 * S, 5 * S);
      g.fillStyle(PALETTE.cassock, 0.98);
      g.beginPath();
      g.moveTo(x - 4 * S, y + 20 * S);
      g.lineTo(x + 4 * S, y + 20 * S);
      g.lineTo(x + 9 * S, y + 42 * S);
      g.lineTo(x - 9 * S, y + 42 * S);
      g.closePath(); g.fillPath();
      // dobras da sotaina
      g.lineStyle(0.9 * S, 0x000000, 0.3);
      [-5, -1.5, 2, 5.5].forEach(function (dx) {
        g.beginPath();
        g.moveTo(x + dx * 0.5 * S, y + 22 * S);
        g.lineTo(x + dx * S, y + 41 * S);
        g.strokePath();
      });
      // cíngulo
      g.lineStyle(1.6 * S, PALETTE.cord, 0.9);
      g.beginPath();
      g.moveTo(x - 6 * S, y + 29 * S);
      g.lineTo(x + 6 * S, y + 29 * S);
      g.strokePath();
      // colarinho
      g.fillStyle(0xf1e6c8, 0.95);
      g.fillRect(x - 2.4 * S, y + 12 * S, 4.8 * S, 5 * S);
      // braços
      g.fillStyle(PALETTE.cassock, 0.96);
      g.fillRect(x - 8 * S, y + 19 * S, 3 * S, 10 * S);
      g.fillRect(x + 5 * S, y + 19 * S, 3 * S, 10 * S);
      g.fillStyle(skin, 1);
      g.fillCircle(x - 6.5 * S, y + 30 * S, 1.9 * S);
      g.fillCircle(x + 6.5 * S, y + 30 * S, 1.9 * S);
      // cabeça
      g.fillStyle(skin, 1);
      g.fillCircle(x, y + 10 * S, 4.6 * S);
      g.fillStyle(0x000000, 0.16);
      g.fillCircle(x + 2 * S, y + 11 * S, 3.2 * S);
      g.fillStyle(PALETTE.hair, 1);
      g.fillEllipse(x, y + 6.6 * S, 8.6 * S, 4 * S);
      return;
    }

    if (kind === 'kaingang' || kind === 'kaingang-arqueiro' || kind === 'paje') {
      var arqueiro = kind === 'kaingang-arqueiro';
      var paje = kind === 'paje';
      // pernas
      g.fillStyle(skin, 1);
      g.fillRect(x - 4 * S, y + 33 * S, 3.4 * S, 13 * S);
      g.fillRect(x + 1.4 * S, y + 33 * S, 3.4 * S, 13 * S);
      g.fillStyle(PALETTE.sash, 0.7);
      g.fillRect(x - 4.2 * S, y + 40 * S, 3.8 * S, 2 * S);
      g.fillRect(x + 1.2 * S, y + 40 * S, 3.8 * S, 2 * S);
      // torso — pele à mostra, sem pintura de guerra
      g.fillStyle(skin, 1);
      g.fillRect(x - 6 * S, y + 14 * S, 12 * S, 20 * S);
      g.fillStyle(0x000000, 0.12);
      g.fillRect(x + 1 * S, y + 14 * S, 5 * S, 20 * S);
      // faixa de cintura simples
      g.fillStyle(PALETTE.sash, 0.9);
      g.fillRect(x - 6 * S, y + 27 * S, 12 * S, 3.5 * S);
      // braço traseiro
      g.fillStyle(skin, 1);
      g.fillRect(x - 8.5 * S, y + 16 * S, 3 * S, 12 * S);
      // braço da frente, relaxado ao lado do corpo
      g.beginPath();
      g.moveTo(x + 5 * S, y + 17 * S);
      g.lineTo(x + 9 * S, y + 22 * S);
      g.lineTo(x + 6 * S, y + 25 * S);
      g.lineTo(x + 3 * S, y + 20 * S);
      g.closePath(); g.fillPath();
      g.fillStyle(0x6b4f30, 0.75);
      g.fillCircle(x - 8 * S, y + 20 * S, 0.9 * S);
      g.fillCircle(x - 8 * S, y + 23 * S, 0.9 * S);

      if (arqueiro && global.Phaser) {
        // arco relaxado, com corda visível — só na figura solo
        var deg = global.Phaser.Math.DegToRad;
        g.lineStyle(1.7 * S, PALETTE.woodPost, 0.95);
        g.beginPath();
        g.arc(x + 10 * S, y + 30 * S, 11 * S, deg(200), deg(340));
        g.strokePath();
        var sx1 = x + 10 * S + 11 * S * Math.cos(deg(200));
        var sy1 = y + 30 * S + 11 * S * Math.sin(deg(200));
        var sx2 = x + 10 * S + 11 * S * Math.cos(deg(340));
        var sy2 = y + 30 * S + 11 * S * Math.sin(deg(340));
        g.lineStyle(0.7 * S, 0xcfc4a0, 0.55);
        g.beginPath(); g.moveTo(sx1, sy1); g.lineTo(sx2, sy2); g.strokePath();
        // flecha encaixada na corda, apontando para a frente
        var nockX = (sx1 + sx2) / 2, nockY = (sy1 + sy2) / 2;
        var tipX = x + 21 * S, tipY = y + 21 * S;
        g.lineStyle(1.1 * S, 0x6a4a28, 0.95);
        g.beginPath(); g.moveTo(nockX, nockY); g.lineTo(tipX, tipY); g.strokePath();
        g.fillStyle(0x8a8a8a, 0.95);
        g.beginPath();
        g.moveTo(tipX, tipY);
        g.lineTo(tipX - 2.6 * S, tipY - 1.2 * S);
        g.lineTo(tipX - 2.6 * S, tipY + 1.2 * S);
        g.closePath(); g.fillPath();
        g.lineStyle(0.8 * S, 0x3a2c1c, 0.8);
        g.beginPath(); g.moveTo(nockX, nockY); g.lineTo(nockX - 2.2 * S, nockY - 1.6 * S); g.strokePath();
        g.beginPath(); g.moveTo(nockX, nockY); g.lineTo(nockX - 2.2 * S, nockY + 1.6 * S); g.strokePath();
      }

      if (paje) {
        // O KUJÀ — o pajé Kaingang. SEM COCAR, de propósito: a fonte do
        // cocar no guia diz que o contexto de uso é festa e ritual, não
        // combate. O que distingue a figura é o ofício: o maço de ervas na
        // mão e a bolsa a tiracolo onde ele as carrega.
        //
        // As duas marcas no ombro são o traço Kamé (preto) e o ponto Kairu
        // (vermelho) já usados no projeto — a dualidade que está nas fontes
        // e na paleta do cocar, aqui sem inventar peça nova.
        g.fillStyle(0x6b5a3a, 0.95);
        g.beginPath();
        g.moveTo(x - 7 * S, y + 18 * S);
        g.lineTo(x + 7 * S, y + 24 * S);
        g.lineTo(x + 6 * S, y + 26 * S);
        g.lineTo(x - 8 * S, y + 20 * S);
        g.closePath(); g.fillPath();
        g.fillStyle(0x5a4a2e, 1);
        g.fillEllipse(x + 7 * S, y + 28 * S, 7 * S, 6 * S);

        g.fillStyle(0x1b1b1b, 0.9);
        g.fillRect(x - 5.4 * S, y + 16 * S, 4 * S, 1.3 * S);
        g.fillStyle(0x8f2f22, 0.9);
        g.fillCircle(x + 3.4 * S, y + 16.6 * S, 1.2 * S);

        // maço de ervas na mão da frente
        g.lineStyle(1.1 * S, 0x4f6b32, 0.95);
        [-0.5, 0, 0.5, 1].forEach(function (a) {
          g.beginPath();
          g.moveTo(x + 8 * S, y + 24 * S);
          g.lineTo(x + 8 * S + a * 3.4 * S, y + 14 * S - Math.abs(a) * 1.5 * S);
          g.strokePath();
        });
        g.fillStyle(0x6f8c3a, 0.9);
        g.fillEllipse(x + 8 * S, y + 15 * S, 5 * S, 3 * S);
        g.lineStyle(0.9 * S, 0x8a6a3a, 0.95);
        g.beginPath();
        g.moveTo(x + 6.6 * S, y + 22 * S); g.lineTo(x + 9.4 * S, y + 22 * S);
        g.strokePath();
      }

      // cabeça, cabelo preso
      g.fillStyle(skin, 1);
      g.fillCircle(x, y + 10 * S, 4.6 * S);
      g.fillStyle(0x000000, 0.16);
      g.fillCircle(x + 2 * S, y + 11 * S, 3.2 * S);
      g.fillStyle(PALETTE.hair, 1);
      g.fillEllipse(x - 1 * S, y + 6.5 * S, 5.6 * S, 4.2 * S);
      g.fillRect(x - 5.5 * S, y + 8 * S, 3 * S, 7 * S);

      if (arqueiro) {
        // Cocar — faixa de cordão trançado com penas de ave doméstica
        // TINGIDAS de preto e vermelho, as cores da dualidade ritual Kamé
        // (preto/traço) e Kairu (vermelho/ponto). Baseado em pesquisa de
        // cultura material Kaingang (artigo da UNOCHAPECÓ; peças
        // catalogadas do acervo do Museu Índia Vanuíre, que descrevem
        // penas de galinha e pato tingidas).
        //
        // NÃO é um cocar pan-indígena genérico: nada de leque radial de
        // penas exóticas multicoloridas, que é o estereótipo do "war
        // bonnet" das Grandes Planícies norte-americanas e não tem lastro
        // na cultura material Kaingang.
        //
        // A estrutura exata (faixa simples vs. leque radial) não está
        // confirmada por fonte — isto é a melhor construção possível a
        // partir do que foi encontrado, não uma réplica verificada.
        g.fillStyle(PALETTE.cord, 0.92);
        g.fillRect(x - 5.4 * S, y + 4.6 * S, 10.8 * S, 1.7 * S);
        var feathers = [
          [-4.6, PALETTE.kameBlack, 6.0], [-3.0, PALETTE.kairuRed, 7.2],
          [-1.4, PALETTE.kameBlack, 8.0], [0.2, PALETTE.kairuRed, 8.2],
          [1.8, PALETTE.kameBlack, 7.4], [3.4, PALETTE.kairuRed, 6.4]
        ];
        feathers.forEach(function (f) {
          var fx = x + f[0] * S, col = f[1], len = f[2];
          g.fillStyle(col, 0.94);
          g.beginPath();
          g.moveTo(fx - 0.9 * S, y + 4.8 * S);
          g.lineTo(fx + 0.9 * S, y + 4.8 * S);
          g.lineTo(fx + 0.35 * S, y + (4.8 - len) * S);
          g.lineTo(fx - 0.35 * S, y + (4.8 - len) * S);
          g.closePath(); g.fillPath();
          g.lineStyle(0.35 * S, 0xcfc4a0, 0.4);
          g.beginPath();
          g.moveTo(fx, y + 4.6 * S);
          g.lineTo(fx, y + (4.9 - len) * S);
          g.strokePath();
        });
      }
    }
  }

  // -------------------------------------------------------------------
  // Fileira de figuras com o anel de seleção do grupo (leitura de RTS).
  // -------------------------------------------------------------------
  function drawFigureRow(g, baseX, baseY, count, kind, time, scale, opts) {
    scale = scale === undefined ? 1 : scale;
    opts = opts || {};
    var S = scale;

    if (opts.ring !== false) {
      g.lineStyle(2, PALETTE.gold, (opts.ringAlpha === undefined ? 0.45 : opts.ringAlpha) * S);
      g.strokeEllipse(baseX, baseY + 46 * S, Math.max(count, 2) * 15 * S, 11 * S);
    }

    for (var i = 0; i < count; i++) {
      var bob = Math.sin(time * 0.0022 + i * 1.7) * 1.6 * S;
      var x = baseX + (i * 24 - (count * 12)) * S;
      var y = baseY + (i % 2 === 0 ? 0 : 5 * S) + bob;
      drawFigure(g, kind, x, y, S, time, i, opts);
    }
  }

  // ===================================================================
  // CENÁRIO — construções e vegetação em projeção isométrica
  //
  // Tudo aqui é desenhado a partir de um PONTO DE CHÃO (x, y) já
  // projetado, subindo na tela. É a mesma convenção de drawFigure com
  // anchor: 'ground', para construção e figura assentarem no mesmo solo.
  // ===================================================================

  /**
   * Torre de vigia. Mantém a estrutura da torre desenhada na cena do
   * Primeiro Encontro — quatro esteios que convergem para cima, escoras
   * diagonais, travessas, escada de acesso, patamar de tábuas,
   * guarda-corpo de balaústres e telhado de quatro águas — traduzida
   * para a projeção isométrica, onde a base é um losango e não um
   * retângulo.
   */
  /**
   * CANHAO DE CAMPANHA em projecao isometrica, ancorado no chao.
   *
   * Duas rodas de raios, o rodizio (a carreta de madeira) e o tubo de
   * bronze apontando para OESTE, que e a face por onde o assalto chega. A
   * peca e baixa e larga de proposito: ao lado da torre, que tem 78 de
   * esteio, ela tem de se ler como material pesado no chao, nao como
   * construcao.
   *
   * `municao` de 0 a 1 escurece o tubo conforme a polvora acaba — o aviso
   * visual de que aquela peca ja nao responde, sem precisar de rotulo.
   */
  function drawCanhao(g, x, y, S, municao) {
    S = S || 1;
    var mun = municao === undefined ? 1 : Math.max(0, Math.min(1, municao));
    var madeira = 0x4b3219, escura = 0x2c2010;
    var bronze = mun > 0 ? 0x8a6b2f : 0x4a4038;   // sem municao, o tubo apaga
    var brilho = mun > 0 ? 0xb08a3e : 0x5a5045;

    // sombra no chao
    g.fillStyle(0x000000, 0.22);
    g.fillEllipse(x, y + 2, 34 * S, 11 * S);

    // carreta: duas longarinas em cunha, da roda ate a cauda
    g.fillStyle(madeira, 1);
    g.beginPath();
    g.moveTo(x - 16 * S, y - 7 * S);
    g.lineTo(x + 15 * S, y - 2 * S);
    g.lineTo(x + 15 * S, y + 2 * S);
    g.lineTo(x - 16 * S, y - 3 * S);
    g.closePath();
    g.fillPath();

    // tubo, inclinado para cima e apontado a oeste
    g.fillStyle(bronze, 1);
    g.beginPath();
    g.moveTo(x - 22 * S, y - 16 * S);
    g.lineTo(x + 10 * S, y - 8 * S);
    g.lineTo(x + 10 * S, y - 3 * S);
    g.lineTo(x - 22 * S, y - 12 * S);
    g.closePath();
    g.fillPath();
    // reforco da boca e a culatra
    g.fillStyle(brilho, 1);
    g.fillEllipse(x - 22 * S, y - 14 * S, 4.5 * S, 5 * S);
    g.fillCircle(x + 9 * S, y - 5.5 * S, 3.4 * S);

    // rodas: a de tras menor, para dar profundidade
    [[-4, -1, 9], [6, 3, 7.5]].forEach(function (r) {
      var rx = x + r[0] * S, ry = y + r[1] * S, rr = r[2] * S;
      g.fillStyle(escura, 1);
      g.fillCircle(rx, ry, rr);
      g.fillStyle(madeira, 1);
      g.fillCircle(rx, ry, rr * 0.72);
      g.lineStyle(1.1, escura, 0.9);
      for (var k = 0; k < 6; k++) {
        var a = (k / 6) * Math.PI * 2;
        g.beginPath();
        g.moveTo(rx, ry);
        g.lineTo(rx + Math.cos(a) * rr * 0.68, ry + Math.sin(a) * rr * 0.68);
        g.strokePath();
      }
    });
  }

  /**
   * FERRARIA. Telheiro baixo, chamine de pedra e a bigorna na frente. O
   * brilho da forja e o que a distingue de um barracao qualquer a distancia
   * — e e tambem o que diz, sem rotulo, que ali se trabalha metal.
   */
  function drawFerraria(g, x, y, S) {
    S = S || 1;
    var madeira = 0x4b3219, escura = 0x2c2010, pedra = 0x6d6356;
    g.fillStyle(0x000000, 0.22);
    g.fillEllipse(x, y + 2, 54 * S, 17 * S);
    // corpo
    g.fillStyle(madeira, 1);
    g.fillRect(x - 24 * S, y - 30 * S, 48 * S, 30 * S);
    // telhado de duas aguas, em losango achatado
    g.fillStyle(escura, 1);
    g.beginPath();
    g.moveTo(x - 29 * S, y - 29 * S);
    g.lineTo(x, y - 46 * S);
    g.lineTo(x + 29 * S, y - 29 * S);
    g.lineTo(x, y - 22 * S);
    g.closePath();
    g.fillPath();
    // chamine de pedra, a esquerda
    g.fillStyle(pedra, 1);
    g.fillRect(x - 21 * S, y - 56 * S, 11 * S, 26 * S);
    // a forja acesa: o unico ponto quente do desenho
    g.fillStyle(0xd4762a, 0.85);
    g.fillCircle(x + 7 * S, y - 13 * S, 5 * S);
    g.fillStyle(0xf0c24a, 0.9);
    g.fillCircle(x + 7 * S, y - 13 * S, 2.4 * S);
    // bigorna
    g.fillStyle(escura, 1);
    g.fillRect(x + 16 * S, y - 10 * S, 13 * S, 4 * S);
    g.fillRect(x + 20 * S, y - 6 * S, 5 * S, 6 * S);
  }

  /**
   * MONJOLO. O pilao movido a agua: a cuba enche, o braco desce, o pilao
   * bate. Desenhado inclinado, que e a posicao em que ele passa a maior
   * parte do tempo.
   */
  function drawMonjolo(g, x, y, S) {
    S = S || 1;
    var madeira = 0x5a3d1f, escura = 0x2c2010;
    g.fillStyle(0x000000, 0.2);
    g.fillEllipse(x, y + 2, 40 * S, 13 * S);
    // cavalete
    g.fillStyle(escura, 1);
    g.fillRect(x - 3 * S, y - 20 * S, 6 * S, 20 * S);
    // o braco, inclinado
    g.fillStyle(madeira, 1);
    g.beginPath();
    g.moveTo(x - 23 * S, y - 12 * S);
    g.lineTo(x + 21 * S, y - 27 * S);
    g.lineTo(x + 21 * S, y - 22 * S);
    g.lineTo(x - 23 * S, y - 7 * S);
    g.closePath();
    g.fillPath();
    // a cuba na ponta alta, e o pilao na baixa
    g.fillStyle(escura, 1);
    g.fillRect(x + 17 * S, y - 30 * S, 10 * S, 7 * S);
    g.fillRect(x - 27 * S, y - 12 * S, 8 * S, 11 * S);
    // fio de agua
    g.fillStyle(0x6b8fa3, 0.75);
    g.fillRect(x + 20 * S, y - 40 * S, 3 * S, 11 * S);
  }

  /**
   * CASA DE VILA. Curitiba em 1809 não era um acampamento: era vila com
   * câmara, igreja e casas de morada. A casa comum era de taipa caiada,
   * telha de barro em duas águas, uma porta e uma ou duas janelas — e é
   * essa que se repete para formar a rua.
   *
   * `variante` muda largura, cor da caiação e a janela, para a rua não
   * ficar com a mesma casa estampada cinco vezes.
   */
  function drawCasaVila(g, x, y, S, variante) {
    S = S || 1;
    variante = (variante || 0) % 4;
    var larg = [26, 31, 23, 29][variante] * S;
    var alt = [26, 29, 24, 27][variante] * S;
    var parede = [0xd8cdb4, 0xcfc3a6, 0xe0d7c0, 0xc9bda1][variante];
    var telha = [0x8a4a30, 0x7d4229, 0x94543a, 0x8a4a30][variante];
    var sombraTelha = [0x5e3220, 0x532c1c, 0x663827, 0x5e3220][variante];

    g.fillStyle(0x000000, 0.22);
    g.fillEllipse(x, y + 2, larg * 2.1, 15 * S);

    // corpo caiado
    g.fillStyle(parede, 1);
    g.fillRect(x - larg, y - alt, larg * 2, alt);
    // a face sombreada, que dá volume sem precisar de segunda camada
    g.fillStyle(0x000000, 0.14);
    g.fillRect(x + larg * 0.34, y - alt, larg * 0.66, alt);

    // telhado de duas águas, em losango achatado — o mesmo desenho da
    // ferraria, para a vila e o sertão parecerem o mesmo mundo
    g.fillStyle(telha, 1);
    g.beginPath();
    g.moveTo(x - larg - 5 * S, y - alt + 1 * S);
    g.lineTo(x, y - alt - 15 * S);
    g.lineTo(x + larg + 5 * S, y - alt + 1 * S);
    g.lineTo(x, y - alt + 7 * S);
    g.closePath();
    g.fillPath();
    g.fillStyle(sombraTelha, 1);
    g.beginPath();
    g.moveTo(x, y - alt - 15 * S);
    g.lineTo(x + larg + 5 * S, y - alt + 1 * S);
    g.lineTo(x, y - alt + 7 * S);
    g.closePath();
    g.fillPath();

    // porta e janela
    g.fillStyle(0x4b3219, 1);
    g.fillRect(x - 5 * S, y - 15 * S, 10 * S, 15 * S);
    if (variante !== 2) {
      g.fillStyle(0x3a2a18, 1);
      g.fillRect(x - larg + 5 * S, y - alt + 7 * S, 8 * S, 7 * S);
    }
  }

  /**
   * CARRO DE BOI. O que levava carga de Curitiba para o sertão não era
   * carroça de mola: era carro de eixo fixo, duas rodas maciças e junta de
   * bois. As rodas são discos inteiros de propósito — raio em roda de
   * carro de boi é anacronismo aqui.
   *
   * `carregado` enche o estrado; `dir` -1 vira o conjunto para a esquerda,
   * que é o sentido da marcha nesta fase.
   */
  function drawCarroDeBoi(g, x, y, S, carregado, dir, tempo, semente) {
    S = S || 1;
    dir = dir || 1;
    semente = semente || 0;
    var X = function (d) { return x + d * S * dir; };
    var Y = function (d) { return y + d * S; };
    var madeira = 0x5a3d1f, escura = 0x2c2010, couro = 0x6b5436;
    var passo = Math.sin((tempo || 0) * 0.004 + semente) * 1.2 * S;

    g.fillStyle(0x000000, 0.22);
    g.fillEllipse(x, y + 2, 72 * S, 18 * S);

    // os dois bois, à frente
    [0, 1].forEach(function (i) {
      var bx = X(-30 - i * 2), by = Y(-2 - i * 7);
      g.fillStyle(i ? 0x8a7a5e : 0x6f6049, 1);
      g.fillEllipse(bx, by - 15 * S, 26 * S, 12 * S);     // tronco
      g.fillEllipse(bx - 14 * S * dir, by - 17 * S, 11 * S, 9 * S);  // cabeça
      g.fillStyle(0x3a3025, 1);
      g.fillRect(bx - 9 * S, by - 9 * S + passo * (i ? -1 : 1), 3 * S, 9 * S);
      g.fillRect(bx + 6 * S, by - 9 * S - passo * (i ? -1 : 1), 3 * S, 9 * S);
      // chifres
      g.fillStyle(0xd8cdb4, 1);
      g.fillRect(bx - 19 * S * dir, by - 23 * S, 8 * S, 2 * S);
    });

    // cabeçalho ligando a junta ao estrado
    g.fillStyle(madeira, 1);
    g.fillRect(X(-26), Y(-14), 24 * S, 3 * S);

    // estrado
    g.fillStyle(madeira, 1);
    g.fillRect(X(-4), Y(-20), 38 * S, 9 * S);
    g.fillStyle(escura, 1);
    g.fillRect(X(-4), Y(-12), 38 * S, 3 * S);
    // fueiros laterais
    [0, 1, 2].forEach(function (i) {
      g.fillRect(X(1 + i * 14), Y(-27), 2.5 * S, 8 * S);
    });
    if (carregado) {
      g.fillStyle(couro, 1);
      g.fillRect(X(-2), Y(-29), 34 * S, 10 * S);
      g.fillStyle(0x4b3a24, 1);
      g.fillRect(X(-2), Y(-29), 34 * S, 3 * S);
    }

    // rodas maciças
    g.fillStyle(escura, 1);
    g.fillCircle(X(4), Y(-7), 8 * S);
    g.fillCircle(X(28), Y(-7), 8 * S);
    g.fillStyle(madeira, 1);
    g.fillCircle(X(4), Y(-7), 5.6 * S);
    g.fillCircle(X(28), Y(-7), 5.6 * S);
  }

  function drawWatchtower(g, x, y, S, opts) {
    opts = opts || {};
    var fw = 26 * S;              // meia-largura do losango da base
    var fh = fw * 0.5;            // meia-altura: proporção isométrica
    var H = 78 * S;               // altura dos esteios
    var estreita = 0.72;          // convergência para o topo
    var madeira = 0x4b3219, escura = 0x2c2010, clara = 0x6e4a28;

    // sombra no chão
    g.fillStyle(0x000000, 0.26);
    g.fillEllipse(x, y + 2 * S, fw * 1.7, fh * 1.7);

    // os quatro cantos do losango, e o mesmo losango encolhido no topo
    var base = [[0, -fh], [fw, 0], [0, fh], [-fw, 0]];
    var topo = base.map(function (p) {
      return [p[0] * estreita, p[1] * estreita - H];
    });

    // escoras diagonais entre esteios vizinhos, antes dos esteios para
    // ficarem por trás deles
    g.lineStyle(1.6 * S, escura, 0.7);
    for (var i = 0; i < 4; i++) {
      var j = (i + 1) % 4;
      g.beginPath();
      g.moveTo(x + base[i][0], y + base[i][1]);
      g.lineTo(x + topo[j][0], y + topo[j][1] + H * 0.42);
      g.strokePath();
    }
    // travessas horizontais, em dois níveis
    [0.38, 0.68].forEach(function (f) {
      g.lineStyle(1.5 * S, escura, 0.8);
      g.beginPath();
      for (var k = 0; k < 4; k++) {
        var a = [base[k][0] + (topo[k][0] - base[k][0]) * f,
                 base[k][1] + (topo[k][1] - base[k][1]) * f];
        if (k === 0) g.moveTo(x + a[0], y + a[1]); else g.lineTo(x + a[0], y + a[1]);
      }
      g.closePath();
      g.strokePath();
    });

    // esteios
    g.lineStyle(3.4 * S, madeira, 1);
    for (var m = 0; m < 4; m++) {
      g.beginPath();
      g.moveTo(x + base[m][0], y + base[m][1]);
      g.lineTo(x + topo[m][0], y + topo[m][1]);
      g.strokePath();
    }

    // escada encostada na face voltada para o observador
    var pe = [x - fw * 0.55, y + fh * 0.5];
    var alto = [x - fw * 0.30, y - H + fh * 0.2];
    g.lineStyle(1.7 * S, madeira, 0.95);
    [-2.6 * S, 2.6 * S].forEach(function (dx) {
      g.beginPath();
      g.moveTo(pe[0] + dx, pe[1]);
      g.lineTo(alto[0] + dx, alto[1]);
      g.strokePath();
    });
    g.lineStyle(1.1 * S, clara, 0.9);
    for (var r = 1; r <= 7; r++) {
      var f2 = r / 8;
      var rx = pe[0] + (alto[0] - pe[0]) * f2, ry = pe[1] + (alto[1] - pe[1]) * f2;
      g.beginPath();
      g.moveTo(rx - 2.6 * S, ry);
      g.lineTo(rx + 2.6 * S, ry);
      g.strokePath();
    }

    // patamar: losango de tábuas, um pouco maior que a boca dos esteios
    var pw = fw * 0.95, ph = fh * 0.95, py = y - H;
    var plat = [[0, -ph], [pw, 0], [0, ph], [-pw, 0]];
    g.fillStyle(0x4d341c, 1);
    g.beginPath();
    g.moveTo(x + plat[0][0], py + plat[0][1]);
    plat.slice(1).forEach(function (p) { g.lineTo(x + p[0], py + p[1]); });
    g.closePath(); g.fillPath();
    // espessura do patamar
    g.fillStyle(0x33220f, 1);
    g.beginPath();
    g.moveTo(x - pw, py);
    g.lineTo(x, py + ph);
    g.lineTo(x + pw, py);
    g.lineTo(x + pw, py + 3.4 * S);
    g.lineTo(x, py + ph + 3.4 * S);
    g.lineTo(x - pw, py + 3.4 * S);
    g.closePath(); g.fillPath();
    // tábuas
    g.lineStyle(0.8 * S, clara, 0.5);
    for (var t = -3; t <= 3; t++) {
      var fx2 = t / 4;
      g.beginPath();
      g.moveTo(x + pw * fx2, py - ph * (1 - Math.abs(fx2)));
      g.lineTo(x + pw * fx2, py + ph * (1 - Math.abs(fx2)));
      g.strokePath();
    }

    // guarda-corpo nas duas faces voltadas para o observador
    var railH = 13 * S;
    g.fillStyle(0x241a0e, 0.95);
    [[-pw, 0, 0, ph], [pw, 0, 0, ph]].forEach(function (seg) {
      for (var b = 0; b <= 4; b++) {
        var f3 = b / 4;
        var bx = x + seg[0] + (seg[2] - seg[0]) * f3;
        var by = py + seg[1] + (seg[3] - seg[1]) * f3;
        g.fillRect(bx - 0.9 * S, by - railH, 1.8 * S, railH);
      }
      g.lineStyle(1.5 * S, 0x241a0e, 0.95);
      g.beginPath();
      g.moveTo(x + seg[0], py + seg[1] - railH);
      g.lineTo(x + seg[2], py + seg[3] - railH);
      g.strokePath();
    });

    // telhado de quatro águas
    if (opts.telhado !== false) {
      var ry2 = py - railH - 2 * S;
      var apice = ry2 - 20 * S;
      var beiral = 1.25;
      var cantos = [[0, -ph * beiral], [pw * beiral, 0], [0, ph * beiral], [-pw * beiral, 0]];
      [[0, 1, 0x3a2a16], [1, 2, 0x2c1e10], [2, 3, 0x33240f], [3, 0, 0x452f18]].forEach(function (face) {
        g.fillStyle(face[2], 1);
        g.beginPath();
        g.moveTo(x + cantos[face[0]][0], ry2 + cantos[face[0]][1]);
        g.lineTo(x + cantos[face[1]][0], ry2 + cantos[face[1]][1]);
        g.lineTo(x, apice);
        g.closePath(); g.fillPath();
      });
    }
  }

  /**
   * Trecho de paliçada entre dois pontos de chão, com estacas
   * pontiagudas e duas travessas. `altura` em pixels de tela.
   */
  function drawPalisade(g, x1, y1, x2, y2, altura, opts) {
    opts = opts || {};
    var passo = opts.passo || 11;
    var dano = opts.dano === undefined ? 0 : opts.dano;   // 0..1
    var comp = Math.hypot(x2 - x1, y2 - y1);
    var n = Math.max(2, Math.round(comp / passo));

    // travessas por trás das estacas
    g.lineStyle(Math.max(1.2, altura * 0.055), 0x3a2a16, 0.85);
    [0.42, 0.74].forEach(function (f) {
      g.beginPath();
      g.moveTo(x1, y1 - altura * f);
      g.lineTo(x2, y2 - altura * f);
      g.strokePath();
    });

    for (var i = 0; i <= n; i++) {
      var f4 = i / n;
      var px = x1 + (x2 - x1) * f4;
      var py = y1 + (y2 - y1) * f4;
      // altura irregular: estacas cortadas a mão nao ficam no esquadro
      var h = altura * (0.9 + 0.1 * Math.abs(Math.sin(px * 0.7 + py * 0.3)));
      if (dano > 0) h *= (1 - dano * 0.45 * Math.abs(Math.cos(px * 0.5)));
      var w = Math.max(2.2, altura * 0.085);

      g.fillStyle(0x5a4126, 1);
      g.fillRect(px - w / 2, py - h, w, h);
      // face iluminada
      g.fillStyle(0x6e5231, 1);
      g.fillRect(px - w / 2, py - h, w * 0.42, h);
      // ponta
      g.fillStyle(0x46321d, 1);
      g.fillTriangle(px - w / 2, py - h, px + w / 2, py - h, px, py - h - w * 1.5);
      g.lineStyle(0.7, 0x2e2114, 0.55);
      g.strokeRect(px - w / 2, py - h, w, h);
    }
  }

  /**
   * Portão de duas folhas. `abertura` de 0 (fechado) a 1 (escancarado).
   */
  function drawGate(g, x1, y1, x2, y2, altura, abertura, opts) {
    opts = opts || {};
    var realce = opts.realce ? 1 : 0;
    var mx = (x1 + x2) / 2, my = (y1 + y2) / 2;

    // batentes, mais grossos que as estacas comuns
    [[x1, y1], [x2, y2]].forEach(function (p) {
      var w = Math.max(2.6, altura * 0.12);
      g.fillStyle(0x46321d, 1);
      g.fillRect(p[0] - w / 2, p[1] - altura * 1.12, w, altura * 1.12);
      g.fillStyle(0x5c4327, 1);
      g.fillRect(p[0] - w / 2, p[1] - altura * 1.12, w * 0.4, altura * 1.12);
    });

    // as duas folhas giram para dentro a partir dos batentes
    var ang = abertura * 0.85;
    [[x1, y1, 1], [x2, y2, -1]].forEach(function (p) {
      var hx = p[0], hy = p[1], dir = p[2];
      var lx = (mx - hx), ly = (my - hy);
      // rotação simplificada: a folha encolhe na direção do vão e avança
      // para dentro conforme abre
      var fx = hx + lx * Math.cos(ang) - ly * 0.20 * Math.sin(ang) * dir;
      var fy = hy + ly * Math.cos(ang) + lx * 0.10 * Math.sin(ang) * dir;

      g.fillStyle(realce ? 0x7a5a33 : 0x63482a, 1);
      g.beginPath();
      g.moveTo(hx, hy - altura);
      g.lineTo(fx, fy - altura);
      g.lineTo(fx, fy);
      g.lineTo(hx, hy);
      g.closePath(); g.fillPath();

      // tábuas verticais
      g.lineStyle(0.9, 0x3a2a16, 0.7);
      for (var b2 = 1; b2 <= 4; b2++) {
        var f5 = b2 / 5;
        g.beginPath();
        g.moveTo(hx + (fx - hx) * f5, hy + (fy - hy) * f5 - altura);
        g.lineTo(hx + (fx - hx) * f5, hy + (fy - hy) * f5);
        g.strokePath();
      }
      // ferragem em diagonal
      g.lineStyle(1.6, 0x2e2114, 0.85);
      g.beginPath();
      g.moveTo(hx, hy - altura * 0.85);
      g.lineTo(fx, fy - altura * 0.25);
      g.strokePath();
      // contorno
      g.lineStyle(realce ? 1.8 : 1, realce ? PALETTE.gold : 0x2e2114, realce ? 0.95 : 0.6);
      g.beginPath();
      g.moveTo(hx, hy - altura);
      g.lineTo(fx, fy - altura);
      g.lineTo(fx, fy);
      g.lineTo(hx, hy);
      g.closePath();
      g.strokePath();
    });
  }

  // -------------------------------------------------------------------
  // Vegetação e pedras. `kind` decide a espécie; a araucária continua
  // sendo a assinatura da paisagem, mas não pode ser a única árvore —
  // os campos de Guarapuava têm mata mista.
  // -------------------------------------------------------------------
  function drawPinheiro(g, x, baseY, h, color, alpha, variant) {
    var wood = 0x4a3626;
    var lean = Math.sin((x + variant * 17) * 0.09) * h * 0.01;
    g.lineStyle(Math.max(1, h * 0.035), wood, alpha);
    g.beginPath(); g.moveTo(x, baseY); g.lineTo(x + lean, baseY - h * 0.55); g.strokePath();
    // copa cônica em três saias
    g.fillStyle(color, alpha);
    [[0.34, 0.42], [0.58, 0.32], [0.80, 0.20]].forEach(function (nv) {
      var cy = baseY - h * nv[0];
      var half = h * nv[1];
      g.fillTriangle(x + lean - half, cy, x + lean + half, cy, x + lean, cy - h * 0.30);
    });
  }

  function drawArbusto(g, x, baseY, h, color, alpha, variant) {
    g.fillStyle(0x000000, 0.16);
    g.fillEllipse(x, baseY + 1, h * 0.85, h * 0.22);
    g.fillStyle(color, alpha);
    var n2 = 4;
    for (var i2 = 0; i2 < n2; i2++) {
      var a2 = (i2 / n2) * Math.PI * 2 + variant;
      g.fillCircle(x + Math.cos(a2) * h * 0.3, baseY - h * 0.34 + Math.sin(a2) * h * 0.14, h * 0.30);
    }
    g.fillCircle(x, baseY - h * 0.5, h * 0.28);
  }

  /** Árvore frutífera: copa arredondada e frutos visíveis. */
  function drawFrutifera(g, x, baseY, h, alpha, variant, madura) {
    var wood = 0x5a4126;
    g.lineStyle(Math.max(1.2, h * 0.05), wood, alpha);
    g.beginPath(); g.moveTo(x, baseY); g.lineTo(x, baseY - h * 0.42); g.strokePath();
    // dois galhos
    g.lineStyle(Math.max(0.9, h * 0.03), wood, alpha * 0.9);
    g.beginPath(); g.moveTo(x, baseY - h * 0.36); g.lineTo(x - h * 0.2, baseY - h * 0.52); g.strokePath();
    g.beginPath(); g.moveTo(x, baseY - h * 0.36); g.lineTo(x + h * 0.2, baseY - h * 0.52); g.strokePath();
    // copa
    g.fillStyle(0x4a6b34, alpha);
    g.fillCircle(x, baseY - h * 0.62, h * 0.30);
    g.fillCircle(x - h * 0.22, baseY - h * 0.52, h * 0.23);
    g.fillCircle(x + h * 0.22, baseY - h * 0.52, h * 0.23);
    // frutos — só quando ainda há o que colher
    if (madura > 0) {
      g.fillStyle(0xc4562c, Math.min(1, alpha) * (0.45 + madura * 0.55));
      var pos = [[-0.18, -0.55], [0.14, -0.60], [-0.04, -0.72], [0.22, -0.46], [-0.26, -0.44]];
      pos.slice(0, Math.max(1, Math.round(pos.length * madura))).forEach(function (p) {
        g.fillCircle(x + h * p[0], baseY + h * p[1], Math.max(0.9, h * 0.055));
      });
    }
  }

  /** Pedra ou afloramento rochoso. Obstáculo: ninguém atravessa. */
  function drawRock(g, x, baseY, r, variant) {
    var v = (variant || 0);
    g.fillStyle(0x000000, 0.22);
    g.fillEllipse(x, baseY + r * 0.12, r * 1.5, r * 0.5);
    // massa principal
    g.fillStyle(0x6b6660, 1);
    g.beginPath();
    var n3 = 7;
    for (var i3 = 0; i3 < n3; i3++) {
      var a3 = (i3 / n3) * Math.PI * 2;
      var rr = r * (0.78 + 0.3 * Math.abs(Math.sin(a3 * 2 + v)));
      var px2 = x + Math.cos(a3) * rr;
      var py2 = baseY - r * 0.45 + Math.sin(a3) * rr * 0.55;
      if (i3 === 0) g.moveTo(px2, py2); else g.lineTo(px2, py2);
    }
    g.closePath(); g.fillPath();
    // face iluminada e sombra
    g.fillStyle(0x847e76, 1);
    g.fillEllipse(x - r * 0.22, baseY - r * 0.62, r * 0.62, r * 0.34);
    g.fillStyle(0x4c4842, 1);
    g.fillEllipse(x + r * 0.3, baseY - r * 0.24, r * 0.5, r * 0.22);
  }

  /** Despacha por espécie — o chamador não precisa saber os nomes. */
  /**
   * Um pé de milho. Veio da cena 01 (a roça da Esperança), onde era um
   * método privado da cena; a roça plantada pelos trabalhadores na batalha
   * precisa exatamente do mesmo pé, e duas cópias divergem — foi o que já
   * aconteceu neste projeto com os sprites de unidade.
   *
   * `sway` desloca o topo: passado como seno do tempo, o milharal balança.
   */
  function drawMilho(g, x, baseY, h, sway, maduro) {
    sway = sway || 0;
    maduro = maduro === undefined ? 1 : maduro;
    var topX = x + sway, topY = baseY - h;
    var midX = x + sway * 0.4, midY = baseY - h * 0.45;
    var esc = h / 26;   // a cena 01 desenha a ~26px de altura; o resto escala

    g.lineStyle(1.7 * esc, 0x3f6b1e, 0.92);
    g.beginPath(); g.moveTo(x, baseY); g.lineTo(topX, topY); g.strokePath();

    var leaf = function (x0, y0, dx, dy, color) {
      var len = Math.hypot(dx, dy);
      var px = -dy / len * 2.6 * esc, py = dx / len * 2.6 * esc;
      g.fillStyle(color, 0.9);
      g.beginPath();
      g.moveTo(x0 - px * 0.5, y0 - py * 0.5);
      g.lineTo(x0 + px * 0.5, y0 + py * 0.5);
      g.lineTo(x0 + dx * esc, y0 + dy * esc);
      g.closePath(); g.fillPath();
    };
    leaf(midX, midY, -8, -8, 0x4d8a28);
    leaf(midX, midY - 3 * esc, 8, -7, 0x3f7a22);
    leaf(topX, topY + h * 0.22, -6, -10, 0x4d8a28);
    leaf(topX, topY + h * 0.35, 5, -9, 0x3f7a22);

    // espiga, com bainha e grãos marcados, só em parte dos talos — e só
    // depois que a roça amadurece
    if (maduro > 0.55 && Math.round(x) % 3 === 0) {
      var ex = midX + 2.5 * esc, ey = midY + 5 * esc;
      g.fillStyle(0x4c7a2a, 0.9);
      g.fillEllipse(ex, ey + 1.5 * esc, 3.6 * esc, 7.5 * esc);
      g.fillStyle(0xd8bb5a, maduro);
      g.fillEllipse(ex, ey - 0.5 * esc, 2.8 * esc, 5.8 * esc);
      g.lineStyle(0.6 * esc, 0xb08c2f, 0.6);
      for (var k = -1; k <= 1; k++) {
        g.beginPath();
        g.moveTo(ex - (1.3 - k * 1.2) * esc, ey - 3.5 * esc);
        g.lineTo(ex - (1.3 - k * 1.2) * esc, ey + 3 * esc);
        g.strokePath();
      }
    }
  }

  /**
   * Uma roça de milho vista de cima na projeção isométrica: o talhão de
   * terra revolvida e os pés em fileiras. `maduro` vai de 0 (recém-plantada,
   * só a terra e os brotos) a 1 (pronta para colher).
   */
  function drawRoca(g, cx, cy, raio, maduro, time, seed) {
    maduro = maduro === undefined ? 1 : maduro;
    time = time || 0;
    seed = seed || 0;
    var rx = raio, ry = raio * 0.5;   // o mesmo achatamento da projeção

    // terra revolvida
    g.fillStyle(0x5a4429, 0.95);
    g.fillEllipse(cx, cy, rx * 2, ry * 2);
    g.fillStyle(0x6b5233, 0.6);
    g.fillEllipse(cx - rx * 0.18, cy - ry * 0.18, rx * 1.5, ry * 1.5);
    // sulcos do arado
    g.lineStyle(1.1, 0x46351f, 0.55);
    for (var f = -2; f <= 2; f++) {
      var off = f * ry * 0.34;
      g.beginPath();
      g.moveTo(cx - rx * 0.88, cy + off);
      g.lineTo(cx + rx * 0.88, cy + off);
      g.strokePath();
    }

    // pés de milho, em fileiras, de trás para a frente. O pé é BAIXO em
    // relação à largura do talhão: um milharal visto de longe é uma mancha
    // rente ao chão, não uma moita alta — com o pé alto demais a roça virava
    // um arbusto do tamanho da torre de vigia.
    var alt = 4 + maduro * 13;
    for (var linha = -2; linha <= 2; linha++) {
      var ly = cy + linha * ry * 0.34;
      var largura = rx * Math.sqrt(Math.max(0, 1 - (linha / 2.6) * (linha / 2.6)));
      for (var px2 = -largura * 0.82; px2 <= largura * 0.82; px2 += rx * 0.2) {
        var sx = cx + px2;
        var balanco = Math.sin(time * 0.0016 + (sx + linha * 13 + seed) * 0.09) * 1.6 * maduro;
        drawMilho(g, sx, ly, alt, balanco, maduro);
      }
    }
  }

  /**
   * Paiol — o depósito do fortim, onde a madeira cortada e o alimento
   * colhido são entregues. Antes a carga sumia num ponto abstrato no meio
   * da paliçada; agora tem prédio, e o prédio ocupa chão.
   *
   * Construção de madeira lavrada sobre esteios curtos — o chão do planalto
   * é úmido e o que se guarda ali é milho e farinha. Telhado de duas águas
   * em tabuinha, porta na face voltada para dentro do fortim.
   *
   * `cheio` (0..1) faz crescer a pilha de toras encostada na lateral: dá
   * para ler de longe se o paiol está fornido ou vazio.
   */
  /**
   * Telhado de duas águas em projeção isométrica, com a CUMEEIRA EM CIMA.
   *
   * A versão anterior dobrava as duas águas na quina da FRENTE do prédio:
   * o vinco descia pelo meio da fachada, e o telhado lia como duas abas
   * caídas para os lados, não como telhado. A cumeeira de um telhado de
   * duas águas corre entre os meios de dois lados opostos da planta,
   * levantada — e é a linha mais alta do desenho.
   *
   * `topo` é a altura do beiral (o alto da parede). A planta é o losango
   * de meia-largura `w` e meia-profundidade `d`, como o resto do projeto.
   */
  function telhadoDuasAguas(g, x, topo, w, d, alturaCume, beira, S, corPerto, corLonge, corRisco,
                            corEmpena) {
    S = S || 1;
    // A CUMEEIRA TEM DE SUBIR MAIS QUE A MEIA-PROFUNDIDADE do losango.
    // Com alturaCume <= d, a ponta da frente da cumeeira cai exatamente
    // sobre a linha do beiral e a água de trás vira uma lasca: o telhado
    // sai com um rasgo, deixando a parede do fundo à mostra. Foi assim que
    // ele saiu na primeira tentativa, e não é ajuste de gosto — é a
    // condição para as duas águas existirem na projeção.
    alturaCume = Math.max(alturaCume, d * 1.3);
    var L = { x: x - w - beira, y: topo };
    var B = { x: x,             y: topo + d + beira * 0.5 };
    // A água DE TRÁS quase não aparece — num telhado alto ela fica de
    // perfil. Com o beiral inteiro, o pouco que aparece dela vira uma
    // farpa espetada para fora da empena, no canto direito. Beiral curto
    // desse lado resolve, e ninguém vê a diferença: aquela água está
    // virada para o fundo.
    var T = { x: x,                   y: topo - d - beira * 0.15 };
    var R = { x: x + w + beira * 0.3, y: topo };
    // as duas pontas da cumeeira, sobre os meios dos lados opostos
    var c1 = { x: x - w / 2, y: topo - d / 2 - alturaCume };
    var c2 = { x: x + w / 2, y: topo + d / 2 - alturaCume };

    // AS EMPENAS: os dois oitões triangulares que fecham o prédio entre o
    // alto da parede e a cumeeira. Sem elas o telhado alto deixa um buraco
    // — o fundo aparecendo entre o beiral e a cumeeira — que foi o que se
    // viu quando o telhado foi endireitado pela primeira vez. Empena é
    // PAREDE, não telhado: entra antes das águas e na cor da parede.
    var L0 = { x: x - w, y: topo }, T0 = { x: x, y: topo - d };
    var R0 = { x: x + w, y: topo }, B0 = { x: x, y: topo + d };
    if (corEmpena !== undefined) {
      g.fillStyle(corEmpena, 1);
      g.beginPath();
      g.moveTo(L0.x, L0.y); g.lineTo(T0.x, T0.y); g.lineTo(c1.x, c1.y);
      g.closePath(); g.fillPath();
      g.beginPath();
      g.moveTo(B0.x, B0.y); g.lineTo(R0.x, R0.y); g.lineTo(c2.x, c2.y);
      g.closePath(); g.fillPath();
    }

    var agua = function (pts, cor) {
      g.fillStyle(cor, 1);
      g.beginPath();
      g.moveTo(pts[0].x, pts[0].y);
      for (var i = 1; i < pts.length; i++) g.lineTo(pts[i].x, pts[i].y);
      g.closePath(); g.fillPath();
    };
    agua([c1, T, R, c2], corLonge);   // a água que olha para o fundo
    agua([c1, L, B, c2], corPerto);   // a que olha para quem vê

    // fiadas de telha, paralelas à cumeeira
    var lerp = function (a, b, f) { return { x: a.x + (b.x - a.x) * f, y: a.y + (b.y - a.y) * f }; };
    g.lineStyle(0.9 * S, corRisco, 0.38);
    for (var k = 1; k <= 3; k++) {
      var f = k / 4;
      var a1 = lerp(T, c1, f), b1 = lerp(R, c2, f);
      g.beginPath(); g.moveTo(a1.x, a1.y); g.lineTo(b1.x, b1.y); g.strokePath();
      var a2 = lerp(L, c1, f), b2 = lerp(B, c2, f);
      g.beginPath(); g.moveTo(a2.x, a2.y); g.lineTo(b2.x, b2.y); g.strokePath();
    }

    // a cumeeira, que e a linha mais alta
    g.lineStyle(1.7 * S, corRisco, 0.9);
    g.beginPath(); g.moveTo(c1.x, c1.y); g.lineTo(c2.x, c2.y); g.strokePath();
    return { c1: c1, c2: c2, meio: { x: (c1.x + c2.x) / 2, y: (c1.y + c2.y) / 2 } };
  }

  function drawPaiol(g, x, baseY, S, cheio) {
    S = S || 1;
    cheio = Math.max(0, Math.min(1, cheio === undefined ? 0 : cheio));
    var w = 46 * S;          // meia largura do losango de base
    var d = w * 0.5;         // profundidade aparente, na mesma projeção
    var h = 30 * S;          // altura da parede
    var madeira = 0x6b4a2c, madeiraEsc = 0x4a3320, sombra = 0x33241a;

    // sombra no chão
    g.fillStyle(0x000000, 0.22);
    g.fillEllipse(x, baseY + 3 * S, w * 2.05, d * 2.05);

    // esteios curtos, sob o assoalho
    g.fillStyle(sombra, 1);
    [[-w * 0.7, 0], [w * 0.7, 0], [0, -d * 0.7], [0, d * 0.7]].forEach(function (p) {
      g.fillRect(x + p[0] - 2.4 * S, baseY + p[1] - 6 * S, 4.8 * S, 8 * S);
    });

    // assoalho: losango
    g.fillStyle(madeiraEsc, 1);
    g.beginPath();
    g.moveTo(x, baseY - d - 6 * S); g.lineTo(x + w, baseY - 6 * S);
    g.lineTo(x, baseY + d - 6 * S); g.lineTo(x - w, baseY - 6 * S);
    g.closePath(); g.fillPath();

    var pisoY = baseY - 6 * S;

    // parede esquerda (face iluminada) e direita (face na sombra)
    g.fillStyle(madeira, 1);
    g.beginPath();
    g.moveTo(x - w, pisoY); g.lineTo(x, pisoY + d);
    g.lineTo(x, pisoY + d - h); g.lineTo(x - w, pisoY - h);
    g.closePath(); g.fillPath();
    g.fillStyle(madeiraEsc, 1);
    g.beginPath();
    g.moveTo(x + w, pisoY); g.lineTo(x, pisoY + d);
    g.lineTo(x, pisoY + d - h); g.lineTo(x + w, pisoY - h);
    g.closePath(); g.fillPath();

    // tábuas: riscos acompanhando a inclinação de cada face
    g.lineStyle(0.9 * S, sombra, 0.45);
    for (var i = 1; i < 5; i++) {
      var t = i / 5;
      g.beginPath();
      g.moveTo(x - w + w * t, pisoY + d * t);
      g.lineTo(x - w + w * t, pisoY + d * t - h);
      g.strokePath();
      g.beginPath();
      g.moveTo(x + w - w * t, pisoY + d * t);
      g.lineTo(x + w - w * t, pisoY + d * t - h);
      g.strokePath();
    }

    // porta, na quina voltada para quem olha
    g.fillStyle(0x2a1c10, 1);
    g.beginPath();
    g.moveTo(x - w * 0.42, pisoY + d * 0.42);
    g.lineTo(x - w * 0.06, pisoY + d * 0.78);
    g.lineTo(x - w * 0.06, pisoY + d * 0.78 - h * 0.66);
    g.lineTo(x - w * 0.42, pisoY + d * 0.42 - h * 0.66);
    g.closePath(); g.fillPath();

    // telhado de duas águas, com a cumeeira em cima — ver telhadoDuasAguas
    var topo = pisoY - h;
    telhadoDuasAguas(g, x, topo, w, d, 34 * S, 7 * S, S, 0x7a5a34, 0x5c4327, 0x3c2b18,
                     0x54401f);

    // pilha de toras encostada na lateral direita — cresce com o estoque
    var toras = Math.round(cheio * 6);
    for (var n = 0; n < toras; n++) {
      var col = n % 3, lin = Math.floor(n / 3);
      var tx = x + w * 0.72 + col * 5.4 * S - lin * 2.7 * S;
      var ty = pisoY + d * 0.28 - lin * 4.4 * S;
      g.fillStyle(0x8a6b45, 1);
      g.fillEllipse(tx, ty, 5.2 * S, 4.2 * S);
      g.fillStyle(0x5c4327, 1);
      g.fillEllipse(tx, ty, 2.4 * S, 2 * S);
    }
  }

  /**
   * Fogo. Usado para mostrar que uma estrutura está sendo batida: a torre e
   * os trechos de muralha pegam fogo conforme apanham, e é assim que se lê
   * de longe onde o assalto está concentrado.
   *
   * `forca` de 0 a 1 controla o tamanho da labareda e a quantidade de
   * fumaça. `tempo` faz o fogo bailar — é seno, não aleatório, para não
   * tremer de um quadro para o outro.
   */
  function drawFogo(g, x, baseY, escala, forca, tempo, semente) {
    forca = Math.max(0, Math.min(1, forca));
    if (forca <= 0.01) return;
    semente = semente || 0;
    tempo = tempo || 0;
    var S = escala * (0.55 + forca * 0.45);
    var t = tempo * 0.006 + semente * 1.7;

    // fumaça primeiro: sai por trás da labareda
    for (var f = 0; f < 3; f++) {
      var sobe = ((tempo * 0.03 + f * 70 + semente * 33) % 210) / 210;
      var fx = x + Math.sin(t + f * 2.1 + sobe * 3) * 6 * S;
      var fy = baseY - 14 * S - sobe * 46 * S;
      g.fillStyle(0x3c3630, 0.26 * forca * (1 - sobe));
      g.fillCircle(fx, fy, (3.5 + sobe * 9) * S);
    }

    // três línguas de fogo, do escuro para o claro
    var alturas = [1, 0.72, 0.44];
    var cores = [0x8f2d18, 0xd07a1e, 0xf0c04a];
    for (var i = 0; i < 3; i++) {
      var h = 20 * S * alturas[i];
      var bal = Math.sin(t * (1.3 + i * 0.4) + i) * 2.6 * S * alturas[i];
      var larg = 6.5 * S * alturas[i];
      g.fillStyle(cores[i], 0.85);
      g.beginPath();
      g.moveTo(x - larg, baseY);
      g.lineTo(x + larg, baseY);
      g.lineTo(x + bal * 0.4, baseY - h * 0.55);
      g.lineTo(x + bal, baseY - h);
      g.lineTo(x - bal * 0.3, baseY - h * 0.5);
      g.closePath(); g.fillPath();
    }
    // brasa na base
    g.fillStyle(0xf0c04a, 0.5 * forca);
    g.fillEllipse(x, baseY, 12 * S, 4 * S);
  }

  /**
   * Fogueira de acampamento: pedras em roda, achas cruzadas e chama.
   * `viva` de 0 a 1 — em zero sobra só a roda de pedra e o carvão, que é o
   * que se vê quando acaba a lenha.
   */
  function drawFogueira(g, x, baseY, S, viva, tempo, semente) {
    S = S || 1;
    viva = Math.max(0, Math.min(1, viva === undefined ? 1 : viva));
    // roda de pedras
    for (var i = 0; i < 7; i++) {
      var a = (i / 7) * Math.PI * 2;
      g.fillStyle(i % 2 ? 0x6b6358 : 0x565049, 1);
      g.fillEllipse(x + Math.cos(a) * 13 * S, baseY + Math.sin(a) * 6.5 * S, 5.4 * S, 4 * S);
    }
    // achas cruzadas
    g.lineStyle(2.6 * S, viva > 0.05 ? 0x4a3320 : 0x2e2620, 1);
    g.beginPath(); g.moveTo(x - 8 * S, baseY + 2 * S); g.lineTo(x + 8 * S, baseY - 4 * S); g.strokePath();
    g.beginPath(); g.moveTo(x + 8 * S, baseY + 2 * S); g.lineTo(x - 8 * S, baseY - 4 * S); g.strokePath();
    if (viva > 0.05) drawFogo(g, x, baseY - 2 * S, S * 0.8, viva, tempo, semente);
    else { g.fillStyle(0x241a10, 0.8); g.fillEllipse(x, baseY - 1 * S, 9 * S, 3.4 * S); }
  }

  /**
   * Barraca do abarracamento — a tenda de campanha que dá nome ao lugar.
   * "Fortim" nomeia a fortificação; "abarracamento", o acampamento de
   * barracas dentro dela. Lona crua esticada sobre uma cumeeira, com as
   * abas amarradas atrás.
   */
  function drawBarraca(g, x, baseY, S) {
    S = S || 1;
    var w = 22 * S, h = 20 * S, d = w * 0.5;
    g.fillStyle(0x000000, 0.2);
    g.fillEllipse(x, baseY + 2 * S, w * 1.9, d * 1.7);
    // água esquerda, iluminada
    g.fillStyle(0xbdb094, 1);
    g.beginPath();
    g.moveTo(x - w, baseY); g.lineTo(x, baseY + d);
    g.lineTo(x, baseY + d - h * 0.35); g.lineTo(x - w * 0.1, baseY - h);
    g.closePath(); g.fillPath();
    // água direita, na sombra
    g.fillStyle(0x93886f, 1);
    g.beginPath();
    g.moveTo(x + w, baseY); g.lineTo(x, baseY + d);
    g.lineTo(x, baseY + d - h * 0.35); g.lineTo(x + w * 0.1, baseY - h);
    g.closePath(); g.fillPath();
    // cumeeira e vão da entrada
    g.lineStyle(1.4 * S, 0x6b5230, 0.9);
    g.beginPath(); g.moveTo(x - w * 0.1, baseY - h); g.lineTo(x + w * 0.1, baseY - h); g.strokePath();
    g.fillStyle(0x3a3327, 0.9);
    g.beginPath();
    g.moveTo(x - w * 0.22, baseY + d * 0.55); g.lineTo(x + w * 0.22, baseY + d * 0.55);
    g.lineTo(x + w * 0.05, baseY + d * 0.55 - h * 0.58);
    g.lineTo(x - w * 0.05, baseY + d * 0.55 - h * 0.58);
    g.closePath(); g.fillPath();
    // estacas e cordas
    g.lineStyle(0.9 * S, 0x6b5230, 0.7);
    g.beginPath(); g.moveTo(x - w, baseY); g.lineTo(x - w * 1.35, baseY + 4 * S); g.strokePath();
    g.beginPath(); g.moveTo(x + w, baseY); g.lineTo(x + w * 1.35, baseY + 4 * S); g.strokePath();
  }

  /**
   * Habitação da aldeia Kaingang.
   *
   * RESSALVA: a forma aqui é uma construção plausível — estrutura de varas
   * arqueadas coberta de palha, sobre planta ovalada —, NÃO a réplica de um
   * tipo documentado. Vale a mesma regra do cocar: o que está no código é a
   * melhor construção possível com o que se tem, e está registrado como
   * pendente de fonte no guia de estilo.
   */
  function drawOca(g, x, baseY, S, variante) {
    S = S || 1;
    variante = variante || 0;
    var w = 30 * S + variante % 3 * 2 * S, h = 22 * S;
    g.fillStyle(0x000000, 0.2);
    g.fillEllipse(x, baseY + 2 * S, w * 1.5, w * 0.6);
    // palha: duas meias-cúpulas, a da frente mais clara
    g.fillStyle(0x7a6436, 1);
    g.fillEllipse(x, baseY - h * 0.2, w * 1.35, h * 1.25);
    g.fillStyle(0x8f7742, 1);
    g.fillEllipse(x - w * 0.12, baseY - h * 0.28, w * 1.05, h * 1.02);
    // fiadas de palha
    g.lineStyle(0.9 * S, 0x5c4a28, 0.45);
    for (var i = 1; i <= 3; i++) {
      g.beginPath();
      g.arc(x, baseY - h * 0.2, w * 0.68 * (i / 3.4), Math.PI, Math.PI * 2);
      g.strokePath();
    }
    // entrada baixa
    g.fillStyle(0x2b2318, 0.92);
    g.beginPath();
    g.moveTo(x - 5 * S, baseY); g.lineTo(x + 5 * S, baseY);
    g.lineTo(x + 4 * S, baseY - 9 * S); g.lineTo(x - 4 * S, baseY - 9 * S);
    g.closePath(); g.fillPath();
    // varas aparecendo na cumeeira
    g.lineStyle(1.1 * S, 0x4a3320, 0.8);
    g.beginPath(); g.moveTo(x - w * 0.5, baseY - h * 0.9); g.lineTo(x - w * 0.35, baseY - h * 1.15); g.strokePath();
    g.beginPath(); g.moveTo(x + w * 0.4, baseY - h * 0.85); g.lineTo(x + w * 0.25, baseY - h * 1.12); g.strokePath();
  }

  /**
   * Ponto de pesca: juncos na margem e um covo — o cesto de vara em que o
   * peixe entra e não sai. `cheio` de 0 a 1 encolhe conforme o ponto rende.
   */
  function drawPesca(g, x, baseY, S, cheio) {
    S = S || 1;
    cheio = cheio === undefined ? 1 : cheio;
    // juncos
    g.lineStyle(1.2 * S, 0x6f8c3a, 0.9);
    for (var i = -3; i <= 3; i++) {
      var jx = x + i * 3.4 * S;
      g.beginPath();
      g.moveTo(jx, baseY);
      g.lineTo(jx + Math.sin(i * 1.7) * 3 * S, baseY - (9 + Math.abs(i) * 2) * S);
      g.strokePath();
    }
    // covo deitado na água
    g.fillStyle(0x9a7b4a, 0.95);
    g.fillEllipse(x + 7 * S, baseY + 2 * S, 13 * S, 6 * S);
    g.fillStyle(0x6b5230, 0.9);
    g.fillEllipse(x + 12 * S, baseY + 2 * S, 4.4 * S, 4.4 * S);
    g.lineStyle(0.7 * S, 0x5c4327, 0.8);
    for (var k = -1; k <= 1; k++) {
      g.beginPath();
      g.moveTo(x + (7 + k * 4) * S, baseY - 1 * S);
      g.lineTo(x + (7 + k * 4) * S, baseY + 5 * S);
      g.strokePath();
    }
    // peixe à tona, enquanto o ponto rende
    if (cheio > 0.3) {
      g.fillStyle(0x8fa8b5, 0.8);
      g.fillEllipse(x - 9 * S, baseY + 4 * S, 7 * S, 3 * S);
      g.fillTriangle(x - 13 * S, baseY + 4 * S, x - 15 * S, baseY + 2 * S, x - 15 * S, baseY + 6 * S);
    }
  }

  /**
   * Riacho: uma faixa d'água com curva, margem e brilho. Desenhado em
   * coordenadas de tela já projetadas — quem chama passa a lista de pontos.
   */
  function drawRiacho(g, pontos, largura) {
    if (!pontos || pontos.length < 2) return;
    largura = largura || 18;
    var traca = function (w, cor, alpha) {
      g.lineStyle(w, cor, alpha);
      g.beginPath();
      g.moveTo(pontos[0].x, pontos[0].y);
      for (var i = 1; i < pontos.length; i++) g.lineTo(pontos[i].x, pontos[i].y);
      g.strokePath();
    };
    traca(largura + 7, 0x6f7a4a, 0.55);   // margem de barro e capim
    traca(largura, 0x3f6478, 0.95);       // água funda
    traca(largura * 0.45, 0x7ba3bb, 0.5); // brilho no meio da corrente
  }

  /**
   * Vau: o trecho raso onde se atravessa o rio, marcado por pedras no
   * leito. `a` e `b` são as duas cabeceiras já projetadas — o vau é a
   * travessia entre elas, e as pedras vão em fila de uma margem à outra.
   *
   * É o único lugar por onde se cruza a água, então tem de LER como
   * travessia: água clara no lugar da funda, e pedra à vista.
   */
  function drawVau(g, a, b, largura, seed) {
    // SO AS PEDRAS, e so SOBRE O RIO.
    //
    // Havia uma faixa de agua rasa por baixo, e ela nunca funcionou: no
    // verde lia como capim (o rio parecia interrompido), no azul e larga
    // virava um balao saindo do leito. A pedra sozinha basta para dizer
    // "aqui se atravessa", e e o que se ve num vau de verdade.
    //
    // `largura` e a largura do LEITO na tela: as pedras ficam dentro dela,
    // e nao avancam pela margem. a e b sao as cabeceiras, que ficam em
    // terra firme — daí a fila ocupar so o miolo do trecho.
    largura = largura || 36;
    var dx = b.x - a.x, dy = b.y - a.y;
    var comp = Math.sqrt(dx * dx + dy * dy) || 1;
    var px = -dy / comp, py = dx / comp;     // atravessado a travessia
    // fracao do trecho que cai sobre a agua, centrada
    var meia = Math.min(0.48, (largura / 2) / comp);
    var f0 = 0.5 - meia, f1 = 0.5 + meia;

    var n = 8;
    for (var i = 0; i < n; i++) {
      var f = f0 + (f1 - f0) * ((i + 0.5) / n);
      var lado = Math.sin((i + (seed || 0)) * 2.4) * 3.2;
      var cx = a.x + dx * f + px * lado;
      var cy = a.y + dy * f + py * lado;
      var r = 2.1 + Math.abs(Math.cos((i + (seed || 0)) * 1.7)) * 1.5;
      g.fillStyle(0x000000, 0.22);
      g.fillEllipse(cx + 0.5, cy + 0.8, r * 2.0, r * 1.1);
      g.fillStyle(0x9a9285, 1);
      g.fillEllipse(cx, cy, r * 2, r * 1.2);
      g.fillStyle(0xb7b0a0, 0.95);
      g.fillEllipse(cx - r * 0.25, cy - r * 0.2, r * 1.05, r * 0.55);
    }
  }

  /**
   * Lagoa: água parada, com margem de barro e capim e um brilho deslocado
   * do centro. `rx`/`ry` já vêm no achatamento da projeção.
   */
  function drawLagoa(g, cx, cy, rx, ry) {
    g.fillStyle(0x6f7a4a, 0.55);
    g.fillEllipse(cx, cy, rx * 2.16, ry * 2.16);
    g.fillStyle(0x3f6478, 0.95);
    g.fillEllipse(cx, cy, rx * 2, ry * 2);
    g.fillStyle(0x4f7890, 0.6);
    g.fillEllipse(cx - rx * 0.18, cy - ry * 0.22, rx * 1.3, ry * 1.2);
    g.fillStyle(0x7ba3bb, 0.35);
    g.fillEllipse(cx - rx * 0.3, cy - ry * 0.35, rx * 0.7, ry * 0.5);
    // juncos na borda de baixo
    g.lineStyle(1.2, 0x6f8c3a, 0.85);
    for (var i = -5; i <= 5; i++) {
      var jx = cx + i * rx * 0.16;
      var jy = cy + ry * Math.sqrt(Math.max(0, 1 - (i / 6) * (i / 6))) * 0.96;
      g.beginPath(); g.moveTo(jx, jy); g.lineTo(jx + (i % 2 ? 2 : -2), jy - 9); g.strokePath();
    }
  }

  /**
   * Capela do fortim: o lugar de onde o capelão trabalha. Taipa caiada
   * sobre embasamento de pedra, telhado de duas águas em telha, cruz na
   * cumeeira e uma porta em arco. É a construção mais cuidada de dentro da
   * paliçada — e isso é próprio: era o que se erguia primeiro.
   */
  function drawCapela(g, x, baseY, S) {
    S = S || 1;
    var w = 40 * S, d = w * 0.5, h = 34 * S;
    g.fillStyle(0x000000, 0.22);
    g.fillEllipse(x, baseY + 3 * S, w * 2.1, d * 2.1);

    // embasamento de pedra
    g.fillStyle(0x6b6358, 1);
    g.beginPath();
    g.moveTo(x, baseY - d); g.lineTo(x + w, baseY);
    g.lineTo(x, baseY + d); g.lineTo(x - w, baseY);
    g.closePath(); g.fillPath();

    // paredes caiadas: face esquerda clara, direita na sombra
    g.fillStyle(0xd8cfbc, 1);
    g.beginPath();
    g.moveTo(x - w, baseY); g.lineTo(x, baseY + d);
    g.lineTo(x, baseY + d - h); g.lineTo(x - w, baseY - h);
    g.closePath(); g.fillPath();
    g.fillStyle(0xb3a891, 1);
    g.beginPath();
    g.moveTo(x + w, baseY); g.lineTo(x, baseY + d);
    g.lineTo(x, baseY + d - h); g.lineTo(x + w, baseY - h);
    g.closePath(); g.fillPath();

    // PORTA EM ARCO, NO MEIO DA FACHADA.
    //
    // Ela ficava centrada em x, e x é a QUINA: o vértice onde as duas
    // faces visíveis se encontram. A porta saía partida ao meio pela
    // aresta, metade em cada parede — lia como um vão aberto na esquina do
    // prédio, e não como entrada.
    //
    // A fachada é a parede que fica embaixo da empena da FRENTE, isto é a
    // face que vai da quina de baixo (x, baseY+d) à quina da direita
    // (x+w, baseY). Andando por ela em t, o ponto do chão é
    // (x + w·t, baseY + d − d·t) — e a porta ocupa o meio desse trecho,
    // com a mesma inclinação da parede.
    var porta = function (t) { return { x: x + w * t, y: baseY + d - d * t }; };
    var pA = porta(0.34), pB = porta(0.66);
    var hPorta = h * 0.56, flecha = h * 0.17;
    g.fillStyle(0x3a2a18, 1);
    g.beginPath();
    g.moveTo(pA.x, pA.y);
    g.lineTo(pB.x, pB.y);
    g.lineTo(pB.x, pB.y - hPorta);
    g.lineTo((pA.x + pB.x) / 2, (pA.y + pB.y) / 2 - hPorta - flecha);
    g.lineTo(pA.x, pA.y - hPorta);
    g.closePath(); g.fillPath();
    // soleira de pedra, rente ao chão
    g.fillStyle(0x6b6358, 1);
    g.beginPath();
    g.moveTo(pA.x - 2 * S, pA.y + 1.4 * S);
    g.lineTo(pB.x + 2 * S, pB.y + 1.4 * S);
    g.lineTo(pB.x + 2 * S, pB.y - 1.2 * S);
    g.lineTo(pA.x - 2 * S, pA.y - 1.2 * S);
    g.closePath(); g.fillPath();

    // telhado de telha, duas águas, com a cumeeira em cima — ver
    // telhadoDuasAguas
    var topo = baseY - h;
    var cumeeira = telhadoDuasAguas(g, x, topo, w, d, 32 * S, 6 * S, S,
                                    0x9c5b34, 0x7d4527, 0x5c3119, 0xc4bba6);

    // CRUZ, NA PONTA DA FRENTE DA CUMEEIRA — sobre a empena da fachada,
    // que é onde ela fica numa capela e onde quem chega pela porta a vê.
    // Estava em `cumeeira.meio`, o meio do telhado: de longe lia como uma
    // haste espetada no meio das telhas, sem relação com a frente do
    // prédio. `c2` é a ponta da cumeeira sobre a mesma face em que a porta
    // agora está — porta embaixo, cruz em cima, no mesmo eixo.
    var cm = cumeeira.c2;
    g.lineStyle(2 * S, 0x4a3320, 1);
    g.beginPath(); g.moveTo(cm.x, cm.y); g.lineTo(cm.x, cm.y - 15 * S); g.strokePath();
    g.beginPath();
    g.moveTo(cm.x - 4.5 * S, cm.y - 10 * S);
    g.lineTo(cm.x + 4.5 * S, cm.y - 10 * S);
    g.strokePath();
  }

  /**
   * OCA-GRANDE — a casa comunal da aldeia, e o centro de vida kaingang.
   *
   * Não é a `drawOca` numa escala maior: é outra construção. A oca comum é
   * uma meia-cúpula de palha para uma família; esta é COMPRIDA, com duas
   * cumeeiras de vara aparecendo, entrada de gente em pé e um jirau de
   * secagem encostado. A diferença de forma é o que faz o jogador achar o
   * prédio no meio da aldeia sem precisar de rótulo.
   *
   * `pronta` de 0 a 1 escurece a palha enquanto a casa está formando gente
   * — o sinal de que há trabalho em curso ali dentro.
   */
  function drawOcaGrande(g, x, baseY, S) {
    S = S || 1;
    var w = 62 * S, h = 46 * S;
    g.fillStyle(0x000000, 0.24);
    g.fillEllipse(x, baseY + 3 * S, w * 2.2, w * 0.8);

    // o corpo é uma abóbada COMPRIDA: dois meios-cilindros de palha, um
    // recuado, para a casa ter profundidade em vez de virar um monte
    g.fillStyle(0x6d5930, 1);
    g.fillEllipse(x + w * 0.22, baseY - h * 0.26, w * 1.9, h * 1.35);
    g.fillStyle(0x836c3c, 1);
    g.fillEllipse(x, baseY - h * 0.34, w * 1.76, h * 1.28);
    g.fillStyle(0x977c45, 1);
    g.fillEllipse(x - w * 0.16, baseY - h * 0.40, w * 1.34, h * 1.12);

    // fiadas de palha, acompanhando a curva
    g.lineStyle(1.0 * S, 0x574522, 0.42);
    for (var i = 1; i <= 4; i++) {
      g.beginPath();
      g.arc(x, baseY - h * 0.30, w * 0.80 * (i / 4.2), Math.PI * 1.02, Math.PI * 1.98);
      g.strokePath();
    }

    // ENTRADA DE GENTE EM PÉ. Na oca comum a entrada é baixa, de agachar;
    // aqui é alta, e é a leitura imediata de que a casa é outra.
    g.fillStyle(0x241d13, 0.95);
    g.beginPath();
    g.moveTo(x - 10 * S, baseY);
    g.lineTo(x + 10 * S, baseY);
    g.lineTo(x + 10 * S, baseY - 17 * S);
    g.lineTo(x, baseY - 23 * S);
    g.lineTo(x - 10 * S, baseY - 17 * S);
    g.closePath(); g.fillPath();
    // esteios da entrada
    g.lineStyle(2.2 * S, 0x4a3a22, 0.95);
    g.beginPath(); g.moveTo(x - 10 * S, baseY); g.lineTo(x - 10 * S, baseY - 17 * S); g.strokePath();
    g.beginPath(); g.moveTo(x + 10 * S, baseY); g.lineTo(x + 10 * S, baseY - 17 * S); g.strokePath();

    // AS VARAS DA ARMAÇÃO saindo pela crista. Elas nascem NA palha e sobem
    // pouco: desenhadas soltas acima da cúpula, liam como gravetos caídos
    // em cima do telhado. O pé de cada uma fica sobre a elipse da abóbada,
    // que passa por (x + 1,34·w·cos θ, baseY − 0,40·h + 1,12·h·sen θ / 2).
    g.lineStyle(1.3 * S, 0x46321e, 0.9);
    [-2.55, -2.05, -1.55, -1.05, -0.6].forEach(function (ang) {
      var px = x - w * 0.16 + Math.cos(ang) * w * 0.67;
      var py = baseY - h * 0.40 + Math.sin(ang) * h * 0.56;
      g.beginPath();
      g.moveTo(px, py);
      g.lineTo(px + 3 * S, py - 8 * S);
      g.strokePath();
    });

    // JIRAU: o estrado de varas onde se seca o que se traz do mato —
    // encostado na casa, do lado direito, e não solto no terreiro. É o que
    // diz, sem texto, que esta casa é onde a aldeia guarda o sustento.
    var jx = x + w * 1.28, jy = baseY + 1 * S;
    g.lineStyle(1.7 * S, 0x6b5230, 1);
    [-9, -3, 3, 9].forEach(function (dx) {
      g.beginPath(); g.moveTo(jx + dx * S, jy); g.lineTo(jx + dx * S, jy - 15 * S); g.strokePath();
    });
    g.fillStyle(0x8a6d40, 1);
    g.fillRect(jx - 12 * S, jy - 18 * S, 26 * S, 3.4 * S);
    g.lineStyle(0.8 * S, 0x5c4728, 0.7);
    for (var v2 = 1; v2 <= 4; v2++) {
      g.beginPath();
      g.moveTo(jx - 12 * S + (26 * S) * (v2 / 5), jy - 18 * S);
      g.lineTo(jx - 12 * S + (26 * S) * (v2 / 5), jy - 14.6 * S);
      g.strokePath();
    }
    g.fillStyle(0x9c7f4e, 0.95);
    g.fillEllipse(jx - 5 * S, jy - 20 * S, 10 * S, 4.2 * S);
    g.fillEllipse(jx + 6 * S, jy - 20 * S, 8 * S, 3.6 * S);
  }

  /**
   * CASA DO COMANDO — a casa do comandante, dentro da paliçada, e o centro
   * de vida do lado colonial.
   *
   * Taipa caiada como a capela, mas MAIS BAIXA E MAIS LARGA, com varanda de
   * esteios na frente e uma janela ao lado da porta. Sem cruz e sem
   * campanário: a capela continua sendo a construção alta do pátio, e as
   * duas não podem ser confundidas de longe.
   */
  function drawCasaComando(g, x, baseY, S) {
    S = S || 1;
    var w = 44 * S, d = w * 0.5, h = 26 * S;
    g.fillStyle(0x000000, 0.22);
    g.fillEllipse(x, baseY + 3 * S, w * 2.1, d * 2.1);

    // embasamento de pedra
    g.fillStyle(0x6b6358, 1);
    g.beginPath();
    g.moveTo(x, baseY - d); g.lineTo(x + w, baseY);
    g.lineTo(x, baseY + d); g.lineTo(x - w, baseY);
    g.closePath(); g.fillPath();

    // paredes de taipa: a face da esquerda pega luz, a da direita fica na
    // sombra — mesma convenção da capela e do paiol
    g.fillStyle(0xcfc0a2, 1);
    g.beginPath();
    g.moveTo(x - w, baseY); g.lineTo(x, baseY + d);
    g.lineTo(x, baseY + d - h); g.lineTo(x - w, baseY - h);
    g.closePath(); g.fillPath();
    g.fillStyle(0xa89878, 1);
    g.beginPath();
    g.moveTo(x + w, baseY); g.lineTo(x, baseY + d);
    g.lineTo(x, baseY + d - h); g.lineTo(x + w, baseY - h);
    g.closePath(); g.fillPath();

    // porta e janela na fachada — a face que vai da quina da frente
    // (x, baseY+d) à quina da direita (x+w, baseY), a mesma em que a
    // capela abre a sua. Ver drawCapela: centrar em x poria as duas em
    // cima da aresta.
    var face = function (t) { return { x: x + w * t, y: baseY + d - d * t }; };
    var pA = face(0.26), pB = face(0.50);
    g.fillStyle(0x3a2a18, 1);
    g.beginPath();
    g.moveTo(pA.x, pA.y); g.lineTo(pB.x, pB.y);
    g.lineTo(pB.x, pB.y - h * 0.66); g.lineTo(pA.x, pA.y - h * 0.66);
    g.closePath(); g.fillPath();
    var jA = face(0.66), jB = face(0.86);
    g.fillStyle(0x4a3a26, 1);
    g.beginPath();
    g.moveTo(jA.x, jA.y - h * 0.26); g.lineTo(jB.x, jB.y - h * 0.26);
    g.lineTo(jB.x, jB.y - h * 0.60); g.lineTo(jA.x, jA.y - h * 0.60);
    g.closePath(); g.fillPath();

    // degrau de pedra na soleira
    g.fillStyle(0x7d7466, 1);
    g.beginPath();
    g.moveTo(pA.x - 2 * S, pA.y + 2 * S); g.lineTo(pB.x + 2 * S, pB.y + 2 * S);
    g.lineTo(pB.x + 2 * S, pB.y - 1.6 * S); g.lineTo(pA.x - 2 * S, pA.y - 1.6 * S);
    g.closePath(); g.fillPath();

    // telhado de telha, mais raso que o da capela
    var cum = telhadoDuasAguas(g, x, baseY - h, w, d, 24 * S, 7 * S, S,
                               0x9c5b34, 0x7d4527, 0x5c3119, 0xc4bba6);

    // CHAMINÉ. É o que separa a casa do comandante de um galpão: ali se
    // cozinha e se mora. Fica na água da frente, entre a cumeeira e o
    // beiral, e não em cima da cumeeira — chaminé montada na linha de topo
    // não existe em telhado de duas águas.
    var chx = cum.c1.x + (cum.c2.x - cum.c1.x) * 0.26 - 9 * S;
    var chy = cum.c1.y + (cum.c2.y - cum.c1.y) * 0.26 + 6 * S;
    g.fillStyle(0xb8ac93, 1);
    g.fillRect(chx - 4 * S, chy - 15 * S, 8 * S, 15 * S);
    g.fillStyle(0x8f8470, 1);
    g.fillRect(chx - 4 * S, chy - 17 * S, 8 * S, 2.6 * S);
  }

  /**
   * QUARTEL — o alojamento da tropa paga, levantado em partida.
   *
   * Comprido e baixo, de tábua e não de taipa: é construção de campanha,
   * feita depressa com a madeira que o fortim tem. Três portas na fachada,
   * uma por camarata, e o cavalete de armas encostado na parede — que é o
   * que diz de onde saem soldado e dragão.
   */
  function drawQuartel(g, x, baseY, S) {
    S = S || 1;
    var w = 52 * S, d = w * 0.46, h = 24 * S;
    g.fillStyle(0x000000, 0.22);
    g.fillEllipse(x, baseY + 3 * S, w * 2.1, d * 2.2);

    // soco de pedra solta
    g.fillStyle(0x6b6358, 1);
    g.beginPath();
    g.moveTo(x, baseY - d); g.lineTo(x + w, baseY);
    g.lineTo(x, baseY + d); g.lineTo(x - w, baseY);
    g.closePath(); g.fillPath();

    // paredes de tábua
    g.fillStyle(0x8a6f4a, 1);
    g.beginPath();
    g.moveTo(x - w, baseY); g.lineTo(x, baseY + d);
    g.lineTo(x, baseY + d - h); g.lineTo(x - w, baseY - h);
    g.closePath(); g.fillPath();
    g.fillStyle(0x6d5738, 1);
    g.beginPath();
    g.moveTo(x + w, baseY); g.lineTo(x, baseY + d);
    g.lineTo(x, baseY + d - h); g.lineTo(x + w, baseY - h);
    g.closePath(); g.fillPath();
    // juntas das tábuas, no rumo das duas faces
    g.lineStyle(0.8 * S, 0x4f3d25, 0.45);
    for (var k = 1; k <= 5; k++) {
      var t = k / 6;
      g.beginPath();
      g.moveTo(x - w + w * t, baseY + d * t);
      g.lineTo(x - w + w * t, baseY + d * t - h);
      g.strokePath();
      g.beginPath();
      g.moveTo(x + w * t, baseY + d - d * t);
      g.lineTo(x + w * t, baseY + d - d * t - h);
      g.strokePath();
    }

    // TRÊS PORTAS na fachada — uma por camarata. Mesma face da capela e da
    // Casa do Comando, pelo mesmo motivo: a quina não é parede.
    var face = function (t) { return { x: x + w * t, y: baseY + d - d * t }; };
    g.fillStyle(0x2f2316, 1);
    [0.16, 0.46, 0.76].forEach(function (t0) {
      var a = face(t0), b = face(t0 + 0.14);
      g.beginPath();
      g.moveTo(a.x, a.y); g.lineTo(b.x, b.y);
      g.lineTo(b.x, b.y - h * 0.62); g.lineTo(a.x, a.y - h * 0.62);
      g.closePath(); g.fillPath();
    });

    // telhado raso de sapé
    telhadoDuasAguas(g, x, baseY - h, w, d, 21 * S, 8 * S, S,
                     0x7d6a3c, 0x635430, 0x463a20, 0x7a6144);

    // CAVALETE DE ARMAS encostado na ponta esquerda: três hastes cruzadas
    // em pé. É o sinal de quartel, e não de depósito.
    var ax = x - w * 0.92, ay = baseY + 2 * S;
    g.lineStyle(1.5 * S, 0x4a3a22, 1);
    [-5, 0, 5].forEach(function (dx) {
      g.beginPath();
      g.moveTo(ax + dx * S, ay);
      g.lineTo(ax - dx * 0.5 * S, ay - 20 * S);
      g.strokePath();
    });
    g.fillStyle(0x3a2f1e, 1);
    g.fillEllipse(ax, ay - 21 * S, 7 * S, 3 * S);
  }

  /**
   * Lobo-guará, de perfil. Veio da cena 02, onde era um método privado com
   * a posição presa ao quadro daquela cena. Aqui a posição, a escala e a
   * fase entram por parâmetro, e a cena 02 passou a chamá-lo — o campo da
   * batalha tem o mesmo bicho, e duas cópias divergem.
   *
   * Marcha nas quatro patas, com balanço de corpo, cabeça e cauda e um
   * tremor de orelha, tudo derivado de `time`. `fase` desencontra bichos
   * diferentes para não andarem em sincronia.
   *
   * `dir` é o rumo em x: positivo anda para a DIREITA. O corpo é desenhado
   * virado para a esquerda — que é o único rumo da cena 02, onde o bicho
   * atravessa o quadro sempre no mesmo sentido — então andar para a direita
   * é o desenho espelhado. Sem isto o lobo andava de ré no campo da
   * batalha, que é onde ele vai e volta.
   */
  function drawLoboGuara(g, X, BASE, S, time, fase, dir) {
    if (dir > 0 && g.save && g.scaleCanvas && g.translateCanvas) {
      // espelha em torno do próprio X: translada para lá, inverte o eixo, e
      // desenha na origem. Restaura logo depois, senão o espelho valeria
      // para o resto do quadro.
      g.save();
      g.translateCanvas(X, 0);
      g.scaleCanvas(-1, 1);
      loboCorpo(g, 0, BASE, S, time, fase);
      g.restore();
      return;
    }
    loboCorpo(g, X, BASE, S, time, fase);
  }

  function loboCorpo(g, X, BASE, S, time, fase) {
    S = S || 1;
    time = (time || 0) + (fase || 0) * 900;
    var stepPhase = time * 0.0095;
    var bodyBob = Math.sin(time * 0.006) * 0.55 * S;
    var headBob = Math.sin(time * 0.0026 + 1.1) * 0.5 * S;
    var tailSway = Math.sin(time * 0.0032) * 2.0 * S;
    var earTwitch = Math.max(0, Math.sin(time * 0.0021 + 2.4)) * 0.9 * S;

    g.fillStyle(0x000000, 0.20);
    g.fillEllipse(X + 1, BASE + 1, 20 * S, 3.4 * S);

    var wR = 0xc46b2d, wRDark = 0xa85822, wBlack = 0x171009, wCream = 0xe9dcc1, wWarm = 0xd6ad86;
    var legLen = 16 * S, hipY = BASE - legLen + bodyBob, bodyCy = hipY - 5 * S;

    g.fillStyle(0x000000, 0.20);
    g.fillEllipse(X + 1, BASE + 1, 20 * S, 3.4 * S);

    var drawWolfLeg = (lx, offset, rear, phase) => {
      var lift = Math.max(0, Math.sin(stepPhase + phase)) * 2.3 * S;
      var strideShift = Math.sin(stepPhase + phase) * 1.5 * S;
      var shoulderY = hipY - offset * 0.2;
      var kneeX = lx + (rear ? 1.8 : -0.8) * S + strideShift * 0.4;
      var kneeY = shoulderY + 5.2 * S - lift * 0.3;
      var ankleX = kneeX + (rear ? -0.4 : 0.2) * S + strideShift;
      var ankleY = BASE - 3.2 * S - lift;
      g.lineStyle(2.4 * S, wR, 1);
      g.beginPath(); g.moveTo(lx, shoulderY); g.lineTo(kneeX, kneeY); g.strokePath();
      g.lineStyle(2.5 * S, wBlack, 1);
      g.beginPath(); g.moveTo(kneeX, kneeY - 0.4 * S); g.lineTo(ankleX, ankleY); g.strokePath();
      g.fillStyle(wBlack, 1);
      g.fillEllipse(ankleX, BASE - 0.8 * S - lift, 2.1 * S, 1.2 * S);
    };

    // pernas traseiras ao fundo e dianteiras em primeiro plano — pares diagonais em fase oposta
    drawWolfLeg(X + 8.5 * S, 0.8, true, 0);
    drawWolfLeg(X - 9.8 * S, 0.4, false, Math.PI);
    drawWolfLeg(X + 11.2 * S, -0.3, true, Math.PI);
    drawWolfLeg(X - 6.7 * S, -0.2, false, 0);

    // corpo principal e peito
    g.fillStyle(wR, 1);
    g.fillEllipse(X + 2 * S, bodyCy, 15.8 * S, 6.2 * S);
    g.fillStyle(wRDark, 0.45);
    g.fillEllipse(X + 9 * S, bodyCy + 1.2 * S, 6.2 * S, 4.0 * S);
    g.fillStyle(wCream, 0.50);
    g.fillEllipse(X - 1 * S, bodyCy + 3.5 * S, 11.2 * S, 2.4 * S);
    g.fillStyle(wWarm, 0.45);
    g.fillEllipse(X - 9 * S, bodyCy + 1 * S, 4.0 * S, 5.8 * S);

    // quadris e ombros, para integração com as pernas
    g.fillStyle(wR, 1);
    g.fillEllipse(X + 9 * S, hipY - 0.2 * S, 5.0 * S, 3.7 * S);
    g.fillEllipse(X - 8.5 * S, hipY - 1.0 * S, 4.9 * S, 3.8 * S);

    // crina preta serrilhada, mais alta e mais nítida
    g.fillStyle(wBlack, 0.94);
    var maneX0 = X - 14 * S, maneX1 = X + 2.5 * S, maneY = bodyCy - 5.7 * S;
    for (var mx = maneX0; mx < maneX1; mx += 2.1 * S){
      var peak = ((mx / S) % 4 > 2) ? 2.8 : 2.0;
      g.fillTriangle(mx, maneY + 2.5 * S, mx + 2.2 * S, maneY + 2.5 * S, mx + 1.1 * S, maneY - peak * S);
    }

    // pescoço alongado
    var headX = X - 17.6 * S, headY = bodyCy - 4.9 * S + headBob;
    g.fillStyle(wR, 1);
    g.beginPath();
    g.moveTo(X - 10 * S, bodyCy - 4.7 * S);
    g.lineTo(X - 5 * S, bodyCy + 1.2 * S);
    g.lineTo(headX + 4.5 * S, headY + 3.2 * S);
    g.lineTo(headX + 1.2 * S, headY - 3.0 * S);
    g.closePath(); g.fillPath();

    // cabeça, focinho e garganta
    g.fillStyle(wR, 1);
    g.fillEllipse(headX + 1.8 * S, headY, 5.6 * S, 4.1 * S);
    g.fillStyle(wBlack, 1);
    g.beginPath();
    g.moveTo(headX + 2.3 * S, headY - 2.1 * S);
    g.lineTo(headX - 5.2 * S, headY - 0.7 * S);
    g.lineTo(headX - 4.9 * S, headY + 1.8 * S);
    g.lineTo(headX + 2.5 * S, headY + 2.4 * S);
    g.closePath(); g.fillPath();
    g.fillStyle(wCream, 0.95);
    g.beginPath();
    g.moveTo(headX + 3.8 * S, headY + 1.4 * S);
    g.lineTo(headX + 7.4 * S, headY + 3.9 * S);
    g.lineTo(headX + 3.2 * S, headY + 6.6 * S);
    g.lineTo(headX + 0.2 * S, headY + 3.9 * S);
    g.closePath(); g.fillPath();
    g.fillStyle(0x000000, 0.16);
    g.fillEllipse(headX - 1.1 * S, headY + 2.6 * S, 3.2 * S, 1.0 * S);
    g.fillStyle(0x0c0804, 1);
    g.fillCircle(headX + 0.2 * S, headY - 0.7 * S, 0.85 * S);
    g.fillCircle(headX - 5.3 * S, headY + 0.2 * S, 0.92 * S);
    g.lineStyle(0.7 * S, 0x000000, 0.55);
    g.beginPath(); g.moveTo(headX - 3.9 * S, headY + 0.5 * S); g.lineTo(headX - 3.1 * S, headY + 1.2 * S); g.strokePath();

    // orelhas grandes, com interior claro — uma delas com leve tremor
    [-1, 1].forEach(side => {
      var ex = headX + 1.9 * S + side * 1.5 * S;
      var twitch = side === 1 ? earTwitch : 0;
      g.fillStyle(wR, 1);
      g.fillTriangle(ex - 2.8 * S, headY - 0.8 * S, ex + 2.8 * S, headY - 0.8 * S, ex + twitch * 0.4, headY - 9.4 * S - twitch);
      g.fillStyle(0xd7ab7e, 0.80);
      g.fillTriangle(ex - 1.25 * S, headY - 1.8 * S, ex + 1.25 * S, headY - 1.8 * S, ex + twitch * 0.3, headY - 7.0 * S - twitch * 0.7);
    });

    // cauda com ponta clara, balançando devagar
    g.fillStyle(wR, 1);
    g.beginPath();
    g.moveTo(X + 10 * S, bodyCy - 1.4 * S);
    g.lineTo(X + 16.5 * S, bodyCy + 2.2 * S + tailSway * 0.3);
    g.lineTo(X + 22 * S, bodyCy + 8.5 * S + tailSway);
    g.lineTo(X + 18 * S, bodyCy + 9.5 * S + tailSway);
    g.lineTo(X + 12 * S, bodyCy + 3.0 * S + tailSway * 0.3);
    g.closePath(); g.fillPath();
    g.fillEllipse(X + 21.4 * S, bodyCy + 8.8 * S + tailSway, 4.8 * S, 3.2 * S);
    g.fillStyle(wCream, 0.96);
    g.fillEllipse(X + 23.8 * S, bodyCy + 9.4 * S + tailSway, 2.5 * S, 2.1 * S);
  }

  function drawVegetacao(g, kind, x, baseY, h, alpha, variant, extra) {
    alpha = alpha === undefined ? 1 : alpha;
    variant = variant || 0;
    if (kind === 'pinheiro') return drawPinheiro(g, x, baseY, h, 0x35502f, alpha, variant);
    if (kind === 'arbusto') return drawArbusto(g, x, baseY, h, 0x5c7a3d, alpha, variant);
    if (kind === 'frutifera') return drawFrutifera(g, x, baseY, h, alpha, variant, extra === undefined ? 1 : extra);
    return drawAraucaria(g, x, h, PALETTE.foliage, alpha, variant, baseY);
  }

  NS.art = {
    PALETTE: PALETTE,
    CLOUD_DAY: CLOUD_DAY,
    CLOUD_DUSK: CLOUD_DUSK,
    drawAraucaria: drawAraucaria,
    drawPost: drawPost,
    drawClouds: drawClouds,
    drawFigure: drawFigure,
    drawFigureRow: drawFigureRow,
    drawWatchtower: drawWatchtower,
    drawCanhao: drawCanhao,
    drawFerraria: drawFerraria,
    drawCasaVila: drawCasaVila,
    drawCarroDeBoi: drawCarroDeBoi,
    drawMonjolo: drawMonjolo,
    drawPalisade: drawPalisade,
    drawGate: drawGate,
    drawVegetacao: drawVegetacao,
    drawRock: drawRock,
    drawMilho: drawMilho,
    drawRoca: drawRoca,
    drawPaiol: drawPaiol,
    drawFogo: drawFogo,
    drawFogueira: drawFogueira,
    drawBarraca: drawBarraca,
    drawOca: drawOca,
    drawOcaGrande: drawOcaGrande,
    drawCasaComando: drawCasaComando,
    drawQuartel: drawQuartel,
    drawPesca: drawPesca,
    drawRiacho: drawRiacho,
    drawLagoa: drawLagoa,
    drawVau: drawVau,
    drawCapela: drawCapela,
    drawLoboGuara: drawLoboGuara
  };
})(typeof window !== 'undefined' ? window : globalThis);
