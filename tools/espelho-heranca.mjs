/**
 * ESPELHO DA HERANÇA — o que as cenas narrativas deixam para a batalha.
 *
 * Abre a cena 06 de verdade com as escolhas das cinco cenas já gravadas na
 * partida (como o registrarEscolha de cada cena as deixa), e exporta o que
 * o heranca() do jogo calculou e o povo no instante em que nasce — com o
 * avanço de cada atacante, que é onde o atraso aparece. O HerancaEspelhoTest
 * confere o Heranca e o povoar() do núcleo contra isto.
 *
 * Os perfis usam os números reais das escolhas de cada cena (os outcomes),
 * com os mesmos campos que o registrarEscolha grava; o que a cena deixa
 * undefined não vai (o JSON da partida também não guarda).
 *
 *   node tools/espelho-heranca.mjs              # confere com a fixture
 *   node tools/espelho-heranca.mjs --exportar   # regrava a fixture
 */
import { chromium } from './pw.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { RAIZ, phaserLocal, abrirBatalha, ESCOLHAS } from './espelho-comum.mjs';

const argv = process.argv.slice(2);
const exportar = argv.includes('--exportar');
phaserLocal(argv);
const ARQ = path.join(RAIZ, 'sim-java', 'src', 'test', 'resources', 'heranca.txt');

// [nome, lado do jogador, dificuldade, escolhas]
const PERFIS = [
  ['neutra', 'colonial', 'medio', {}],
  ['alta', 'colonial', 'medio', ESCOLHAS.alta],
  ['baixa', 'colonial', 'medio', ESCOLHAS.baixa],
  // a formação usa o número quebrado (o laço dá 19 pessoas, as linhas saem de 18,7/cols)
  ['forca-baixa', 'colonial', 'medio', ESCOLHAS.forcaBaixa],
  // jogando de Kaingang: a força 1,08 passa pela dificuldade e arredonda
  ['kaingang-alta', 'kaingang', 'dificil', ESCOLHAS.kaingangAlta]
];

const nav = await chromium.launch({ args: ['--no-sandbox'] });
const linhas = [
  '# A herança das cenas narrativas na batalha, gravada no jogo real pelo tools/espelho-heranca.mjs:',
  '# as escolhas de cada perfil, o heranca() que o jogo calculou e o povo no instante em que nasce.',
  '# u id lado tipo x y vida guarda escondida daAldeia chegada avanco grupo — "-" onde o jogo sorteia.'
];
const erros = [];
for (const [nome, lado, dificuldade, escolhas] of PERFIS) {
  const { pagina, erros: e } = await abrirBatalha(nav, { config: { side: lado, difficulty: dificuldade },
    escolhas, semente: 1810 });
  const r = await pagina.evaluate(({ nome, lado, dificuldade, escolhas }) => {
    const s = window.__jogo.scene.scenes[0];
    const L = [`perfil ${nome} ${lado} ${dificuldade}`];
    for (const [cena, d] of Object.entries(escolhas)) {
      const nums = Object.entries(d).filter(([, v]) => typeof v === 'number').map(([k, v]) => `${k} ${v}`);
      L.push(`escolha ${cena} ${nums.join(' ')}`.trim());
    }
    const h = s.h;
    L.push(`heranca ${h.jogou ? 1 : 0} ${h.alimentoInicial} ${h.madeiraInicial} ${h.sementesIniciais} ${h.guarda} ` +
      `${h.visao} ${h.atraso} ${h.firmeza} ${h.forcaAtaque} ${h.medidores.autoridade}`);
    // o estoque inicial é o da herança (food/wood/sementes = alimento,
    // madeira, sementes iniciais); o valor corrente não vai, porque o jogo
    // roda alguns quadros em tempo real antes de o laço dormir
    const num = v => v === Infinity ? 'inf' : String(v);
    window.__povo0.forEach(u => {
      const sorteado = u.hidden || u.kind === 'aldeia-mulher' || u.kind === 'aldeia-crianca';
      L.push(['u', u.id, u.team, u.kind, sorteado ? '-' : num(u.x), sorteado ? '-' : num(u.y),
        num(u.hp), num(u.guarda), u.hidden ? 1 : 0, u.daAldeia ? 1 : 0, num(u.arrivalDelay),
        num(u.avanco), u.grupo || '-'].join(' '));
    });
    return L;
  }, { nome, lado, dificuldade, escolhas });
  linhas.push(...r);
  const h = r.find(l => l.startsWith('heranca ')).split(' ');
  const atac = r.filter(l => l.startsWith('u ') && l.split(' ')[2] === 'kaingang' && l.split(' ')[8] === '1').length;
  console.log(`${nome.padEnd(14)} guarda ${h[5]}, visão ${h[6]}, atraso ${h[7]}, firmeza ${h[8]}, ` +
    `força ${h[9]} — ${atac} na coluna; paiol ${h[2]}, lenha ${h[3]}, sementes ${h[4]}`);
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
  console.error('\nFALHOU: a herança do jogo difere da fixture commitada.\n' +
    'Se a mudança foi de propósito, rode com --exportar e commite.');
  process.exit(1);
} else {
  console.log('\nOK: a herança do jogo bate com a fixture.');
}
