/**
 * ESPELHO DA GUERRA — grava, no jogo real, a batalha inteira sem economia.
 *
 * Começa uma partida com o sorteio semeado (o assalto nasce sorteado), volta
 * todo mundo ao instante em que nasceu e roda a parte GUERREIRA do update()
 * do próprio jogo: a vista de quem é do jogador, o alarme da paliçada, quem
 * sai da névoa, a impaciência do assalto, o stepUnit de todos e o espaço
 * pessoal. Ficam de fora a economia (fome, fogueira, produção) e os papéis
 * que o núcleo ainda não tem — padre, pajé e os civis da aldeia saem da
 * partida gravada.
 *
 * O que o jogo sorteia durante a gravação (a ordem de assalto espalha os
 * destinos com Math.random) vai junto, e o GuerraEspelhoTest reproduz a
 * mesma sequência.
 *
 *   node tools/espelho-guerra.mjs              # confere com a fixture
 *   node tools/espelho-guerra.mjs --exportar   # regrava a fixture
 */
import { chromium } from '/opt/node22/lib/node_modules/playwright/index.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { RAIZ, phaserLocal, abrirBatalha } from './espelho-comum.mjs';

const argv = process.argv.slice(2);
const exportar = argv.includes('--exportar');
phaserLocal(argv);
const ARQ = path.join(RAIZ, 'sim-java', 'src', 'test', 'resources', 'guerra.txt');
const DT = 16.667, PASSOS = 14400, AMOSTRA = 60;   // 240 s de jogo
// [nome, semente, quem sai da partida além de padre, pajé e civis]
//   sem-guarnicao: ninguém de vista no campo — o alarme da paliçada, a
//   chegada à marcha e a impaciência é que tiram o assalto da névoa
const PARTIDAS = [
  ['completa', 1817, []],
  ['outra-semente', 2024, []],
  ['sem-guarnicao', 1817, ['soldado', 'miliciano', 'dragao', 'canhao', 'torre']]
];

const nav = await chromium.launch({ args: ['--no-sandbox'] });
const todas = [];
const erros = [];
for (const [nome, semente, sem] of PARTIDAS) {
const { pagina, erros: e } = await abrirBatalha(nav, { semente });
const r = await pagina.evaluate(({ nome, sem, DT, PASSOS, AMOSTRA }) => {
  const s = window.__jogo.scene.scenes[0];
  const FORA = ['padre', 'paje', 'aldeia-mulher', 'aldeia-crianca', ...sem];
  const t0 = new Map(window.__povo0.map(u => [u.id, u]));
  const grupo = s.units.filter(u => FORA.indexOf(u.kind) === -1);
  grupo.forEach(u => {
    const o = t0.get(u.id);
    Object.assign(u, {
      x: o.x, y: o.y, hp: o.hp, alive: true, hidden: o.hidden, avanco: o.avanco,
      avancarPara: o.avancarPara ? { x: o.avancarPara.x, y: o.avancarPara.y } : null,
      marchaAte: o.marchaAte, arrivalDelay: o.arrivalDelay, posto: { x: o.posto.x, y: o.posto.y },
      tiros: o.tiros, cd: 0, dest: null, targetId: null, agressorId: null, agredidoEm: -99999,
      ordenado: false, postura: 'ataque', carrying: 0, carryType: null, gatherNodeId: null,
      gatherCd: 0, buscaCd: 0, semAcertar: 0, desvioAte: 0, plantarEm: null,
      // a produção da máquina pode ter encomendado alguém nos milissegundos
      // em tempo real antes de o laço dormir: sem zerar, essa pessoa nasce
      // no meio da gravação, num instante diferente a cada execução
      formando: null
    });
  });
  const f0 = new Map(window.__frentes0.map(f => [f.id, f]));
  s.resources = s.resources.filter(f => f0.has(f.id));
  s.resources.forEach(f => { f.amount = f0.get(f.id).amount; });
  s.wallSegments.forEach(w => { w.hp = w.maxHp; w.breached = false; });
  Object.assign(s, { units: grupo, gateOpen: false, exploredCells: new Set(), alarmeDado: false,
    ultimoCombate: 0, ordensDeAssalto: 0, elapsed: 0,
    food: 200, wood: 200, foodKaingang: 100, woodKaingang: 100 });
  s.escolherTrechoAlvo();
  const lado = window.__config().side;
  const num = v => (v === Infinity ? 'inf' : v == null ? 'nan' : v);
  const L = [`partida ${nome} ${lado} ${s.assaltoPronto} ${s.h.visao}`];
  grupo.forEach(u => L.push(['u', u.id, u.kind, u.team, u.x, u.y, u.hp, u.maxHp, u.atk, u.range,
    u.speed, u.cooldown, num(u.guarda), u.posto.x, u.posto.y, u.hidden ? 1 : 0, u.daAldeia ? 1 : 0,
    u.arrivalDelay || 0, u.avanco || 0, num(u.avancarPara && u.avancarPara.x),
    num(u.avancarPara && u.avancarPara.y), num(u.marchaAte), u.tiros || 0].join(' ')));
  window.__sorteios = [];
  const NAO_COMBATE = ['trabalhador', 'aldeao', 'aldeia-mulher', 'aldeia-crianca', 'padre', 'paje'];
  let el = 0;
  for (let k = 1; k <= PASSOS; k++) {
    el += DT;
    s.elapsed = el;
    grupo.forEach(u => {
      if (u.team !== lado || !u.alive) return;
      const base = u.kind === 'torre' ? 300 : NAO_COMBATE.indexOf(u.kind) !== -1 ? 150 : 205;
      s.revealAround(u.x, u.y, base * (u.team === 'colonial' ? s.h.visao : 1));
    });
    s.alarmeDaPalicada();
    grupo.forEach(u => { if (u.hidden && s.isExplored(u.x, u.y)) u.hidden = false; });
    s.impacienciaDoAssalto();
    grupo.forEach(u => s.stepUnit(u, DT));
    s.separarUnidades();
    if (k % AMOSTRA === 0) {
      grupo.forEach(u => L.push(`p ${k} ${u.id} ${u.x} ${u.y} ${u.hp} ${u.alive ? 1 : 0} ` +
                                `${u.hidden ? 1 : 0} ${u.targetId ?? -1}`));
      L.push(`m ${k} ` + s.wallSegments.map(w => `${w.hp} ${w.breached ? 1 : 0}`).join(' ') +
             ` ${s.exploredCells.size} ${s.alarmeDado ? 1 : 0} ${s.ordensDeAssalto}`);
    }
  }
  const sorteios = window.__sorteios;
  window.__sorteios = null;
  L.push('r ' + sorteios.join(' '));
  const vivos = t => grupo.filter(u => u.team === t && u.alive && NAO_COMBATE.indexOf(u.kind) === -1
                                       && u.speed > 0).length;
  const tot = t => grupo.filter(u => u.team === t && NAO_COMBATE.indexOf(u.kind) === -1
                                     && u.speed > 0).length;
  return { L, resumo: `${grupo.length} unidades; em ${(PASSOS * DT / 1000).toFixed(0)} s: ` +
    `combatentes coloniais ${vivos('colonial')}/${tot('colonial')}, kaingang ${vivos('kaingang')}/` +
    `${tot('kaingang')}; alarme ${s.alarmeDado ? 'dado' : 'não'}; ordens de assalto ` +
    `${s.ordensDeAssalto}; brechas ${s.wallSegments.filter(w => w.breached).length}; ` +
    `${sorteios.length} sorteios` };
}, { nome, sem, DT, PASSOS, AMOSTRA });
console.log(`${nome.padEnd(14)} ${r.resumo}`);
todas.push(...r.L);
erros.push(...e);
await pagina.close();
}
await nav.close();

if (erros.length) { console.error(`erros no navegador:\n  ${erros.join('\n  ')}`); process.exit(1); }
const texto = ['# A guerra sem economia, gravada no jogo real (cena 06) pelo tools/espelho-guerra.mjs,',
  '# com o sorteio semeado. O GuerraEspelhoTest reproduz no núcleo. Não editar à mão.',
  `# dt ${DT} passos ${PASSOS} amostra ${AMOSTRA}`, ...todas].join('\n') + '\n';
if (exportar) {
  fs.writeFileSync(ARQ, texto);
  console.log(`fixture gravada: ${path.relative(RAIZ, ARQ)} (${(texto.length / 1e6).toFixed(1)} MB)`);
} else if (!fs.existsSync(ARQ) || fs.readFileSync(ARQ, 'utf8') !== texto) {
  console.error('FALHOU: o jogo guerreia diferente da fixture commitada.\n' +
    'Se a mudança foi de propósito, rode com --exportar e commite.');
  process.exit(1);
} else {
  console.log('OK: o jogo guerreia como a fixture.');
}
