/**
 * ESPELHO DA COLETA — grava, no jogo real, como a gente trabalha.
 *
 * Isola um grupo de coletores na cena 06 e o faz trabalhar com o stepUnit
 * e o separarUnidades DO PRÓPRIO JOGO, por 60 s: procurar serviço, ir à
 * frente, colher, voltar, entregar, esperar no portão. A gravação vira
 * fixture do núcleo (sim-java/src/test/resources/coleta.txt), e o
 * ColetaEspelhoTest reproduz cada cenário com o Batalha.passoSoColeta.
 *
 * Isolado de propósito: sem fome, sem fogueira, sem formação de gente, sem
 * padre nem pajé nem combate. O que a gravação confere é a REGRA de
 * coleta; o resto do jogo tem os seus espelhos.
 *
 *   node tools/espelho-coleta.mjs              # confere com a fixture
 *   node tools/espelho-coleta.mjs --exportar   # regrava a fixture
 */
import { chromium } from '/opt/node22/lib/node_modules/playwright/index.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { RAIZ, phaserLocal, abrirBatalha } from './espelho-comum.mjs';

const argv = process.argv.slice(2);
const exportar = argv.includes('--exportar');
phaserLocal(argv);
const ARQ = path.join(RAIZ, 'sim-java', 'src', 'test', 'resources', 'coleta.txt');
const DT = 16.667, PASSOS = 3600, AMOSTRA = 10;

// [nome, lado do jogador, portão aberto, quem trabalha, extras]
//   estoque:  [alimento, madeira, alimento da aldeia, madeira da aldeia]
//   fechaEm:  passo em que o portão fecha (quem está fora com carga espera)
//   naAldeia: os trabalhadores começam junto às frentes da aldeia (o custo
//             de trabalhar no quintal dos outros)
const ESTOQUE = [200, 200, 100, 100];
const CENARIOS = [
  ['aldeia', 'colonial', 0, 'aldeia', {}],
  ['aldeia-sem-comida', 'colonial', 0, 'aldeia', { estoque: [200, 200, 0, 100] }],
  ['fortim-maquina-aberto', 'kaingang', 1, 'trabalhadores', {}],
  ['fortim-maquina-fechado', 'kaingang', 0, 'trabalhadores', {}],
  ['fortim-portao-fecha', 'kaingang', 1, 'trabalhadores', { fechaEm: 1500 }],
  ['fortim-sem-comida', 'kaingang', 1, 'trabalhadores', { estoque: [0, 200, 100, 100] }],
  ['trabalhadores-na-aldeia', 'kaingang', 1, 'trabalhadores', { naAldeia: true }],
  ['fortim-do-jogador', 'colonial', 0, 'trabalhadores', {}]
];

const nav = await chromium.launch({ args: ['--no-sandbox'] });
const linhas = [
  '# Coleta gravada no jogo real (cena 06) pelo tools/espelho-coleta.mjs: grupos isolados',
  '# trabalhando com o stepUnit e o separarUnidades do próprio jogo. O ColetaEspelhoTest',
  '# reproduz cada cenário no núcleo. Não editar à mão.',
  `# dt ${DT} passos ${PASSOS} amostra ${AMOSTRA}`
];
const erros = [];
for (const [nome, lado, portao, quem, extra] of CENARIOS) {
  const { pagina, erros: e } = await abrirBatalha(nav, { config: { side: lado } });
  const r = await pagina.evaluate(({ nome, lado, portao, quem, extra, ESTOQUE, DT, PASSOS, AMOSTRA }) => {
    const s = window.__jogo.scene.scenes[0];
    const BASE = 1000;
    // o grupo, do jeito que nasceu: posição do instante zero, sem tarefa
    const t0 = new Map(window.__povo0.map(u => [u.id, u]));
    const grupo = s.units.filter(u => quem === 'aldeia'
      ? (u.kind === 'kaingang' && u.daAldeia) : u.kind === 'trabalhador');
    const daAldeia = window.__frentes0.filter(r => r.daAldeia);
    grupo.forEach((u, i) => {
      const o = extra.naAldeia
        ? { x: daAldeia[i % daAldeia.length].x + 18 + 6 * Math.floor(i / daAldeia.length),
            y: daAldeia[i % daAldeia.length].y + 14 }
        : t0.get(u.id);
      Object.assign(u, { x: o.x, y: o.y, gatherNodeId: null, carrying: 0, carryType: null,
        gatherCd: 0, buscaCd: 0, desvioAte: 0, dest: null, targetId: null, ordenado: false,
        plantarEm: null, arrivalDelay: 0 });
    });
    // as frentes como nasceram
    const f0 = new Map(window.__frentes0.map(r => [r.id, r]));
    s.resources = s.resources.filter(r => f0.has(r.id));
    s.resources.forEach(r => { r.amount = f0.get(r.id).amount; });
    s.gateOpen = !!portao;
    // o estoque também é fixo: a partida corre alguns milissegundos antes de
    // o laço dormir, e a fome já come um pouco — a primeira gravação saiu
    // diferente da segunda só por isso
    const [food, wood, foodKaingang, woodKaingang] = extra.estoque || ESTOQUE;
    Object.assign(s, { food, wood, foodKaingang, woodKaingang });
    s.units = grupo;
    s.elapsed = BASE;
    const L = [`cenario ${nome} ${lado} ${portao}`,
               `estoque ${s.food} ${s.wood} ${s.foodKaingang} ${s.woodKaingang}`];
    grupo.forEach(u => L.push(`u ${u.id} ${u.kind} ${u.team} ${u.x} ${u.y} ${u.daAldeia ? 1 : 0}`));
    let el = BASE;
    for (let k = 1; k <= PASSOS; k++) {
      el += DT;
      s.elapsed = el;
      if (k === extra.fechaEm) { s.gateOpen = false; L.push(`evento ${k} portao 0`); }
      for (const u of grupo) s.stepUnit(u, DT);
      s.separarUnidades();
      if (k % AMOSTRA === 0) {
        grupo.forEach(u => L.push(`p ${k} ${u.id} ${u.x} ${u.y} ${u.carrying || 0} ` +
                                  `${u.gatherNodeId == null ? -1 : u.gatherNodeId}`));
      }
    }
    L.push(`fim ${s.food} ${s.wood} ${s.foodKaingang} ${s.woodKaingang}`);
    return L;
  }, { nome, lado, portao, quem, extra, ESTOQUE, DT, PASSOS, AMOSTRA });
  linhas.push(...r);
  const ini = r[1].split(' ').slice(1).map(Number), fim = r[r.length - 1].split(' ').slice(1).map(Number);
  const ganho = fim.map((v, i) => v - ini[i]);
  console.log(`${nome.padEnd(24)} ${r.filter(l => l.startsWith('u ')).length} coletores; em 60 s: ` +
    `fortim +${(ganho[0] + ganho[1]).toFixed(0)}, aldeia +${(ganho[2] + ganho[3]).toFixed(0)}`);
  erros.push(...e);
  await pagina.close();
}
await nav.close();

if (erros.length) { console.error(`erros no navegador:\n  ${erros.join('\n  ')}`); process.exit(1); }
const texto = linhas.join('\n') + '\n';
if (exportar) {
  fs.writeFileSync(ARQ, texto);
  console.log(`\nfixture gravada: ${path.relative(RAIZ, ARQ)} (${linhas.length} linhas)`);
} else if (!fs.existsSync(ARQ) || fs.readFileSync(ARQ, 'utf8') !== texto) {
  console.error('\nFALHOU: o jogo coleta diferente da fixture commitada.\n' +
    'Se a mudança foi de propósito, rode com --exportar e commite.');
  process.exit(1);
} else {
  console.log('\nOK: o jogo coleta como a fixture.');
}
