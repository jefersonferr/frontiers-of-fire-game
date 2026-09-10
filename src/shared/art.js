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
  // kind: 'soldado' | 'miliciano' | 'colono' | 'padre' | 'kaingang'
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

    if (kind === 'kaingang' || kind === 'kaingang-arqueiro') {
      var arqueiro = kind === 'kaingang-arqueiro';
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

  NS.art = {
    PALETTE: PALETTE,
    CLOUD_DAY: CLOUD_DAY,
    CLOUD_DUSK: CLOUD_DUSK,
    drawAraucaria: drawAraucaria,
    drawPost: drawPost,
    drawClouds: drawClouds,
    drawFigure: drawFigure,
    drawFigureRow: drawFigureRow
  };
})(typeof window !== 'undefined' ? window : globalThis);
