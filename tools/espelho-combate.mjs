/**
 * ESPELHO DO COMBATE — grava, no jogo real, como a gente luta.
 *
 * Monta grupos de combate na cena 06, com a arma de cada um tirada de uma
 * unidade do próprio jogo do mesmo tipo, e os faz lutar com o stepUnit e o
 * separarUnidades DO JOGO: marcar alvo, guardar o posto, encostar na cerca
 * para atirar por cima, derrubar trecho, responder a quem atirou, esperar,
 * obedecer ordem, a torre e o canhão com munição contada. A gravação vira
 * fixture do núcleo (sim-java/src/test/resources/combate.txt), e o
 * CombateEspelhoTest refaz cada cenário com o Batalha.stepUnit.
 *
 * Isolado como a coleta: sem névoa, sem IA de comando, sem padre nem pajé.
 *
 *   node tools/espelho-combate.mjs              # confere com a fixture
 *   node tools/espelho-combate.mjs --exportar   # regrava a fixture
 */
import { chromium } from '/opt/node22/lib/node_modules/playwright/index.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { RAIZ, phaserLocal, abrirBatalha } from './espelho-comum.mjs';

const argv = process.argv.slice(2);
const exportar = argv.includes('--exportar');
phaserLocal(argv);
const ARQ = path.join(RAIZ, 'sim-java', 'src', 'test', 'resources', 'combate.txt');
const DT = 16.667, AMOSTRA = 10;
const INF = 'inf';

// Cada combatente: [tipo, lado, x, y, {guarda, espera, alvo (índice), dest [x,y], tiros, aldeia}]
const coluna = (tipo, lado, x, y0, n, passo, extra = {}) =>
  Array.from({ length: n }, (_, i) => [tipo, lado, x, y0 + i * passo, extra]);

const CENARIOS = [
  // o assalto à face oeste, portão fechado: arco por cima da cerca, mão
  // barrada que derruba trecho, guarnição na guarda, torre
  ['assalto-oeste', 0, 5400, [
    ...coluna('soldado', 'colonial', 2790, 880, 6, 45, { guarda: 110 }),
    ['torre', 'colonial', 2770, 795, {}],
    ...coluna('kaingang-arqueiro', 'kaingang', 2560, 880, 6, 45),
    ...coluna('kaingang', 'kaingang', 2610, 900, 8, 28)
  ]],
  // o mesmo com o portão aberto: a guarnição sai, a mão entra
  ['assalto-portao-aberto', 1, 3600, [
    ...coluna('soldado', 'colonial', 2790, 900, 4, 60, { guarda: 110 }),
    ...coluna('dragao', 'colonial', 2860, 950, 3, 50, { guarda: 110 }),
    ...coluna('kaingang', 'kaingang', 2600, 920, 8, 22),
    ...coluna('kaingang-arqueiro', 'kaingang', 2540, 940, 4, 40)
  ]],
  // cavalaria contra mão no campo aberto: corpo a corpo, perseguição
  ['dragoes-no-campo', 0, 2400, [
    ...coluna('dragao', 'colonial', 2300, 1450, 4, 30),
    ...coluna('kaingang', 'kaingang', 2460, 1440, 6, 24)
  ]],
  // canhão com três tiros contra arqueiros: cala quando acaba a pólvora
  ['canhao-sem-polvora', 0, 3600, [
    ['canhao', 'colonial', 2800, 1000, { tiros: 2 }],
    ...coluna('kaingang-arqueiro', 'kaingang', 2600, 930, 4, 45)
  ]],
  // espera, resposta ao tiro, ordem de atacar, ordem de ir
  ['espera-e-ordem', 0, 2400, [
    ...coluna('soldado', 'colonial', 2400, 640, 3, 30, { guarda: 110, espera: true }),
    ['kaingang-arqueiro', 'kaingang', 2488, 640, { alvo: 0 }],
    ['soldado', 'colonial', 2250, 800, { guarda: 110, dest: [2330, 930] }],
    ['kaingang', 'kaingang', 2150, 980, {}]
  ]],
  // quem não alcança nem acerta corta a cerca: alvo lá dentro, longe do trecho
  ['travado', 0, 3000, [
    ['soldado', 'colonial', 2975, 1000, { guarda: 110 }],
    ['kaingang', 'kaingang', 2450, 560, { alvo: 0 }],
    ['kaingang-arqueiro', 'kaingang', 2500, 1180, { alvo: 0 }]
  ]],
  // quem apanha, reage: o soldado fora do posto responde ao arqueiro que
  // está além da guarda — só porque a reação estica o posto
  ['reacao-ao-tiro', 0, 1800, [
    ['soldado', 'colonial', 2400, 700, { guarda: 110, posto: [2250, 700] }],
    ['kaingang-arqueiro', 'kaingang', 2480, 700, { alvo: 0 }]
  ]],
  // a aldeia defende: coletor sem ordem com inimigo ao alcance
  ['aldeia-defende', 0, 2400, [
    ['kaingang', 'kaingang', 474, 1080, { aldeia: true }],
    ['kaingang', 'kaingang', 500, 1060, { aldeia: true }],
    ['dragao', 'colonial', 640, 1100, { dest: [480, 1075] }]
  ]]
];

const nav = await chromium.launch({ args: ['--no-sandbox'] });
const linhas = [
  '# Combate gravado no jogo real (cena 06) pelo tools/espelho-combate.mjs: grupos isolados',
  '# lutando com o stepUnit e o separarUnidades do próprio jogo. O CombateEspelhoTest',
  '# reproduz cada cenário no núcleo. Não editar à mão.',
  `# dt ${DT} amostra ${AMOSTRA}`
];
const erros = [];
const { pagina, erros: e } = await abrirBatalha(nav);
for (const [nome, portao, passos, gente] of CENARIOS) {
  const r = await pagina.evaluate(({ nome, portao, passos, gente, DT, AMOSTRA }) => {
    const s = window.__jogo.scene.scenes[0];
    const salvo = { units: s.units, gateOpen: s.gateOpen, elapsed: s.elapsed };
    const modelo = kind => {
      const m = s.units.find(u => u.kind === kind && !u.daAldeia);
      if (!m) throw new Error('nenhum ' + kind + ' no jogo para tirar a arma');
      return m;
    };
    const grupo = gente.map(([kind, team, x, y, o], i) => {
      const m = modelo(kind);
      return {
        id: 7000 + i, team, kind, x, y,
        hp: m.maxHp, maxHp: m.maxHp, atk: m.atk, range: m.range, speed: m.speed,
        cooldown: m.cooldown, cd: 0, dest: o.dest ? { x: o.dest[0], y: o.dest[1] } : null,
        targetId: o.alvo != null ? 7000 + o.alvo : null, alive: true, arrivalDelay: 0,
        hidden: false, avanco: 0, avancarPara: null, plantarEm: null, plantarCd: 0,
        converterId: null, curarId: null, tentativa: 0, descanso: 0,
        agressorId: null, agredidoEm: -99999, posto: o.posto ? { x: o.posto[0], y: o.posto[1] } : { x, y },
        guarda: o.guarda === undefined ? Infinity : o.guarda,
        ordenado: !!(o.dest || o.alvo != null), postura: o.espera ? 'espera' : 'ataque',
        carrying: 0, carryType: null, gatherNodeId: null, gatherCd: 0, buscaCd: 0,
        daAldeia: !!o.aldeia, semAcertar: 0, desvioAte: 0,
        tiros: kind === 'canhao' ? (o.tiros ?? 6) : undefined
      };
    });
    const L = [`cenario ${nome} ${portao} ${passos} ${s.terrainDefBonus}`];
    const g = v => (v === Infinity ? 'inf' : v);
    grupo.forEach(u => L.push(['u', u.id, u.kind, u.team, u.x, u.y, u.hp, u.maxHp, u.atk, u.range,
      u.speed, u.cooldown, g(u.guarda), u.daAldeia ? 1 : 0, u.postura === 'espera' ? 1 : 0,
      u.ordenado ? 1 : 0, u.targetId ?? -1, u.dest ? u.dest.x : 'nan', u.dest ? u.dest.y : 'nan',
      u.tiros ?? 0, u.posto.x, u.posto.y].join(' ')));
    let caidos = 0;
    try {
      s.wallSegments.forEach(seg => { seg.hp = seg.maxHp; seg.breached = false; });
      s.gateOpen = !!portao;
      s.units = grupo;
      s.escolherTrechoAlvo();
      let el = 1000;
      for (let k = 1; k <= passos; k++) {
        el += DT;
        s.elapsed = el;
        for (const u of grupo) s.stepUnit(u, DT);
        s.separarUnidades();
        if (k % AMOSTRA === 0) {
          grupo.forEach(u => L.push(`p ${k} ${u.id} ${u.x} ${u.y} ${u.hp} ${u.alive ? 1 : 0} ` +
                                    `${u.targetId ?? -1}`));
          L.push(`m ${k} ` + s.wallSegments.map(w => `${w.hp} ${w.breached ? 1 : 0}`).join(' '));
        }
      }
      caidos = s.wallSegments.filter(w => w.hp < w.maxHp).length;
    } finally {
      s.wallSegments.forEach(seg => { seg.hp = seg.maxHp; seg.breached = false; });
      s.units = salvo.units; s.gateOpen = salvo.gateOpen; s.elapsed = salvo.elapsed;
    }
    const vivos = t => grupo.filter(u => u.team === t && u.alive).length;
    const tot = t => grupo.filter(u => u.team === t).length;
    return { L, resumo: `colonial ${vivos('colonial')}/${tot('colonial')}, ` +
      `kaingang ${vivos('kaingang')}/${tot('kaingang')}, trechos ferido(s) ${caidos}` };
  }, { nome, portao, passos, gente, DT, AMOSTRA });
  linhas.push(...r.L);
  console.log(`${nome.padEnd(24)} ${(passos * DT / 1000).toFixed(0)} s: ${r.resumo}`);
}
erros.push(...e);
await nav.close();

if (erros.length) { console.error(`erros no navegador:\n  ${erros.join('\n  ')}`); process.exit(1); }
const texto = linhas.join('\n') + '\n';
if (exportar) {
  fs.writeFileSync(ARQ, texto);
  console.log(`\nfixture gravada: ${path.relative(RAIZ, ARQ)} (${linhas.length} linhas)`);
} else if (!fs.existsSync(ARQ) || fs.readFileSync(ARQ, 'utf8') !== texto) {
  console.error('\nFALHOU: o jogo luta diferente da fixture commitada.\n' +
    'Se a mudança foi de propósito, rode com --exportar e commite.');
  process.exit(1);
} else {
  console.log('\nOK: o jogo luta como a fixture.');
}
