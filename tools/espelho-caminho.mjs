/**
 * ESPELHO DO CAMINHO — grava, no jogo real, como a gente anda.
 *
 * Põe caminhantes no mapa da cena 06 e os faz andar com o moveToward DO
 * PRÓPRIO JOGO, passo a passo, gravando a posição. A gravação vira fixture
 * do núcleo Java (sim-java/src/test/resources/trajetorias.txt), e o
 * CaminhoTest reproduz cada cenário com o Caminho.java e compara. Daí em
 * diante o `mvn test` confere COMPORTAMENTO contra o jogo, sem navegador.
 *
 * Os cenários cobrem o que a pilha de movimento decide: campo aberto,
 * desvio pela mata, contorno do fortim, portão aberto e fechado (com ele
 * fechado não há caminho, e a unidade fica), sair pelo portão, cruzar o
 * rio pelo vau, contornar a lagoa, e uma multidão com espaço pessoal.
 *
 * Um caminhante por cenário, salvo a multidão: sem outras unidades no
 * caminho, a trajetória depende só do terreno, e é determinística.
 *
 *   node tools/espelho-caminho.mjs              # confere com a fixture
 *   node tools/espelho-caminho.mjs --exportar   # regrava a fixture
 */
import { chromium } from '/opt/node22/lib/node_modules/playwright/index.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { RAIZ, phaserLocal, abrirBatalha } from './espelho-comum.mjs';

const argv = process.argv.slice(2);
const exportar = argv.includes('--exportar');
phaserLocal(argv);
const ARQ = path.join(RAIZ, 'sim-java', 'src', 'test', 'resources', 'trajetorias.txt');

const DT = 16.667;
const PASSOS = 1200;   // 20 s de jogo
const AMOSTRA = 4;

// [nome, portão aberto, [[tipo, x, y, alvoX, alvoY], ...]]
const multidao = [];
for (let i = 0; i < 10; i++) {
  multidao.push(['trabalhador', 2200 + (i % 4) * 7, 1300 + Math.floor(i / 4) * 6, 2450, 1350]);
}
const CENARIOS = [
  ['campo-aberto', 0, [['trabalhador', 2300, 1300, 2500, 1450]]],
  ['mata-oeste', 0, [['kaingang', 300, 300, 1000, 600]]],
  ['contorno-fortim', 0, [['dragao', 2650, 900, 3320, 1100]]],
  ['entra-portao-aberto', 1, [['soldado', 2400, 1150, 2975, 1000]]],
  ['entra-portao-fechado', 0, [['soldado', 2400, 1150, 2975, 1000]]],
  ['sai-pelo-portao', 1, [['trabalhador', 3000, 900, 2300, 1000]]],
  ['cruza-rio', 0, [['kaingang', 1560, 829, 1900, 1380]]],
  ['contorna-lagoa', 0, [['trabalhador', 2650, 345, 3150, 345]]],
  ['multidao', 0, multidao]
];

const navegador = await chromium.launch({ args: ['--no-sandbox'] });
const { pagina, erros } = await abrirBatalha(navegador);

const linhas = [
  '# Trajetórias gravadas no jogo real (cena 06) pelo tools/espelho-caminho.mjs.',
  '# Cada cenário anda com o moveToward do próprio jogo; o CaminhoTest reproduz com o',
  '# Caminho.java e compara. Não editar à mão.',
  `# dt ${DT}  passos ${PASSOS}  amostra a cada ${AMOSTRA} passos`
];
for (const [nome, portao, andantes] of CENARIOS) {
  const r = await pagina.evaluate(({ nome, portao, andantes, DT, PASSOS, AMOSTRA }) => {
    const s = window.__jogo.scene.scenes[0];
    // a velocidade de cada tipo vem de uma unidade do jogo desse tipo — e
    // que não seja da aldeia, que anda no passo dela
    const velocidade = kind => {
      const m = s.units.find(u => u.kind === kind && !u.daAldeia);
      if (!m) throw new Error('nenhuma unidade ' + kind + ' para tirar a velocidade');
      return m.speed;
    };
    const salvo = { units: s.units, elapsed: s.elapsed, gateOpen: s.gateOpen };
    const grupo = andantes.map(([kind, x, y, ax, ay], i) => ({
      id: 5000 + i, kind, team: 'colonial', x, y, speed: velocidade(kind),
      alive: true, hidden: false, ordenado: true, guarda: Infinity, posto: { x, y },
      agressorId: null, agredidoEm: -99999, alvo: { x: ax, y: ay }
    }));
    // A BASE DO TEMPO É FIXA. A partida corre alguns milissegundos reais
    // antes de o laço dormir, e a primeira gravação usava esse instante —
    // duas gravações saíam diferentes só no cabeçalho. O desvio de
    // obstáculo só olha tempo relativo, então a base em si não importa;
    // importa ser a mesma.
    const BASE = 1000;
    const L = [`cenario ${nome} ${portao} ${BASE}`];
    grupo.forEach(u => L.push(`u ${u.id} ${u.kind} ${u.x} ${u.y} ${u.alvo.x} ${u.alvo.y}`));
    try {
      s.gateOpen = !!portao;
      s.units = grupo;   // isola: separarUnidades só vê o grupo
      let el = BASE;
      for (let k = 1; k <= PASSOS; k++) {
        el += DT;
        s.elapsed = el;
        for (const u of grupo) s.moveToward(u, u.alvo, DT);
        if (grupo.length > 1) s.separarUnidades();
        if (k % AMOSTRA === 0) grupo.forEach(u => L.push(`p ${k} ${u.id} ${u.x} ${u.y}`));
      }
    } finally {
      s.units = salvo.units; s.elapsed = salvo.elapsed; s.gateOpen = salvo.gateOpen;
    }
    const fim = grupo.map(u => Math.hypot(u.x - u.alvo.x, u.y - u.alvo.y));
    return { linhas: L, fim };
  }, { nome, portao, andantes, DT, PASSOS, AMOSTRA });
  linhas.push(...r.linhas);
  console.log(`${nome.padEnd(22)} ${andantes.length} andante(s); ` +
    `distância final ao alvo: ${r.fim.map(d => d.toFixed(1)).join(', ')}`);
}
await navegador.close();

const texto = linhas.join('\n') + '\n';
if (erros.length) {
  console.error(`erros no navegador:\n  ${erros.join('\n  ')}`);
  process.exit(1);
}
if (exportar) {
  fs.mkdirSync(path.dirname(ARQ), { recursive: true });
  fs.writeFileSync(ARQ, texto);
  console.log(`\nfixture gravada: ${path.relative(RAIZ, ARQ)} (${linhas.length} linhas)`);
} else if (!fs.existsSync(ARQ) || fs.readFileSync(ARQ, 'utf8') !== texto) {
  console.error('\nFALHOU: o jogo anda diferente da fixture commitada.\n' +
    'Se a mudança no movimento foi de propósito, rode com --exportar e commite —\n' +
    'e então o CaminhoTest vai dizer se o Caminho.java acompanha.');
  process.exit(1);
} else {
  console.log('\nOK: o jogo anda como a fixture.');
}
