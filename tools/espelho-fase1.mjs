/**
 * ESPELHO DA FASE 1 — grava, no jogo real, a marcha de Curitiba a São Felipe.
 *
 * Abre a cena 11 parada no instante zero e anda o passo DO PRÓPRIO JOGO
 * (a mesma sequência do passoDoJogo: passoGente, racao, animo,
 * conferirFim), quadro a quadro, sem desenhar. A gravação vira fixture do
 * núcleo (sim-java/src/test/resources/fase1.txt), e o Fase1EspelhoTest
 * refaz cada partida com o Fase1.passo e compara cada amostra. Tolerância
 * zero.
 *
 * A fase não sorteia nada: o mundo sai de um gerador congruencial com
 * semente fixa, e o resto é determinístico. Por isso nenhuma sequência de
 * sorteios precisa ser gravada — só o mundo, para conferir, e as ordens.
 *
 * O JOGADOR É UM ROBÔ. Sem ninguém encomendar obra, a fase nunca acaba.
 * Em cada quadro o robô tenta encomendar as oito obras, na ordem da lista
 * (o construir() do jogo recusa o que não pode), e, nas partidas que
 * pedem, as tecnologias. As ordens de seleção passam pelo ordenar() do
 * jogo com o alvo já resolvido — o que o clique acertou (frente, canteiro,
 * ponto do mundo) é gravado, e o núcleo recebe o mesmo.
 *
 *   node tools/espelho-fase1.mjs              # confere com a fixture
 *   node tools/espelho-fase1.mjs --exportar   # regrava a fixture
 */
import { chromium } from './pw.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { RAIZ, phaserLocal, abrirFase1 } from './espelho-comum.mjs';

const argv = process.argv.slice(2);
const exportar = argv.includes('--exportar');
phaserLocal(argv);
const ARQ = path.join(RAIZ, 'sim-java', 'src', 'test', 'resources', 'fase1.txt');

// [nome, dt, intensidade, limite de passos, extras]
//   robo:     encomenda as obras sozinho
//   tec:      tenta as tecnologias a cada quadro
//   campanha: o saco da campanha antes de a página abrir
//   ordens:   o roteiro de ordens (ver ORDENS)
//   pessoas:  de quantos em quantos passos amostrar cada pessoa
const PARTIDAS = [
  ['branda', 16.667, 0, 100000, { robo: true, pessoas: 600 }],
  ['firme', 16.667, 1, 60000, { robo: true, pessoas: 600 }],
  ['forcada', 16.667, 2, 60000, { robo: true, pessoas: 300 }],
  ['ordens', 16.667, 1, 60000, { robo: true, tec: true, ordens: true, pessoas: 120,
                                 campanha: { tecnologias: { ferraduras: true } } }],
  ['sem-obra', 40, 0, 30000, { pessoas: 600 }],
  ['ruina', 16.667, 1, 40000, { ordens: 'ruina', pessoas: 240 }],
  // outros mundos (semente do montarMundo): o equilíbrio da fase se mede neles
  ['mundo-2', 16.667, 1, 60000, { robo: true, pessoas: 600, semente: 2 }],
  ['mundo-5', 16.667, 0, 100000, { robo: true, pessoas: 600, semente: 5 }]
];
const AMOSTRA = 60;

const nav = await chromium.launch({ args: ['--no-sandbox'] });
const linhas = [
  '# A Fase 1 (cena 11) gravada no jogo real pelo tools/espelho-fase1.mjs: o passo do',
  '# próprio jogo, quadro a quadro, com um robô encomendando as obras. O Fase1EspelhoTest',
  '# refaz cada partida no núcleo. Não editar à mão.',
  `# amostra ${AMOSTRA}`
];
const erros = [];
let mundoGravado = false;
for (const [nome, dt, intensidade, limite, extra] of PARTIDAS) {
  const { pagina, erros: e } = await abrirFase1(nav, { campanha: extra.campanha, semente: extra.semente });
  const r = await pagina.evaluate(({ nome, dt, intensidade, limite, extra, AMOSTRA, comMundo }) => {
    const s = window.__f1;
    const L = [];
    const tec = Object.keys(s.tecnologias).filter(k => s.tecnologias[k]).sort().join(',') || '-';

    if (comMundo) {
      // O MUNDO NO INSTANTE ZERO: o que o núcleo tem de montar igual
      L.push(`mundo ${s.vila.x} ${s.vila.y} ${s.eixoY} ${s.estradaAte} ${s.sitio.x} ${s.sitio.y} ` +
             `${s.acampamento.x} ${s.botelho.x} ${s.botelho.y}`);
      s.frentes.forEach(f => L.push(`frente ${f.id} ${f.tipo} ${f.x} ${f.y} ${f.resta} ${f.variante}`));
      s.mato.forEach(m => L.push(`mato ${m.x} ${m.y} ${m.tipo} ${m.h} ${m.variante}`));
      s.vilaCasas.forEach(c => L.push(`casa ${c.x} ${c.y} ${c.igreja ? 1 : 0} ${c.igreja ? 0 : c.variante}`));
      Object.keys(s.lugarDaObra).forEach(id =>
        L.push(`lugar ${id} ${s.lugarDaObra[id].x} ${s.lugarDaObra[id].y}`));
      L.push('exploradas ' + Object.keys(s.exploradas).sort().join(' '));
    }
    L.push(`partida ${nome} ${dt} ${intensidade} ${tec} ${extra.robo ? 1 : 0} ${extra.tec ? 1 : 0} ${extra.semente || 1}`);

    const pessoa = (k, u) => `p ${k} ${u.id} ${u.x} ${u.y} ${u.carga} ${u.cd} ${u.viva ? 1 : 0} ` +
      `${u.frente == null ? -1 : u.frente} ${u.naEstrada ? 1 : 0} ${u.revolta} ` +
      `${u.obra || '-'} ${u.explorarAte ? u.explorarAte.x + ' ' + u.explorarAte.y : '- -'}`;
    const geral = k => {
      const feitas = window.__OBRAS.filter(o => s.feitas[o.id]).map(o => o.id).join(',') || '-';
      const cant = s.canteiros.map(c => `${c.id}:${c.feito}`).join(',') || '-';
      const resta = s.frentes.reduce((a, f) => a + f.resta, 0);
      const carros = s.carros.map(c => `${c.x}:${c.y}`).join(',');
      const tecs = Object.keys(s.tecnologias).filter(t => s.tecnologias[t]).sort().join(',') || '-';
      return `a ${k} ${s.elapsed} ${s.madeira} ${s.alimento} ${s.ferro} ${s.estradaAte} ` +
        `${s.acampamento.x} ${s.desertaram} ${s.marchaInicial ? 1 : 0} ${s.descobriuBotelho ? 1 : 0} ` +
        `${s.fome ? 1 : 0} ${resta} ${Object.keys(s.exploradas).length} ${feitas} ${cant} ${tecs} ${carros}`;
    };

    // O ROTEIRO DE ORDENS. Cada uma dispara no primeiro quadro em que a
    // condição vale, resolve o alvo e passa pelo ordenar() do jogo com o
    // que o clique teria acertado. O que foi resolvido vai para a fixture.
    const ids = (de, ate) => s.gente.concat(s.tropa).filter(u => u.id >= de && u.id <= ate && u.viva)
      .map(u => u.id);
    const pertoDe = (tipo, p) => s.frentes.filter(f => f.tipo === tipo && f.resta > 0 &&
        s.explorado(f.x, f.y) && s.acessivel(f.x, f.y))
      .sort((a, b) => Math.hypot(a.x - p.x, a.y - p.y) - Math.hypot(b.x - p.x, b.y - p.y))[0] || null;
    const umDegredado = () => s.gente.filter(u => u.viva && u.classe === 'degredado' && u.carga > 0 &&
      !u.naEstrada && !u.explorarAte)[0] || null;
    let carregando = null, olheiro = null;
    const livre = () => s.gente.filter(u => u.viva && u.classe === 'voluntario' && u.carga === 0 &&
      !u.naEstrada && !u.explorarAte)[0] || null;
    const RUINA = [
      // A VAGA DA PONTA: todo mundo que trabalha ao machado de uma vez — mais
      // gente que as oito vagas, e quem fica com elas é quem está mais perto
      { quando: k => k === 2400, quem: () => ids(0, 21),
        alvo: () => ({ x: s.estradaAte + 20, y: s.eixoY + 10 }) },
      // O RAIO DA RUÍNA: um olheiro para a 205 dela (não acha), depois a 175
      // (acha). Um voluntário sem carga: só quem TRABALHA confere a ruína ao
      // chegar — a escolta vai e volta sem achá-la, porque o laço da tropa
      // não confere (é do jogo; o núcleo faz igual)
      { quando: k => k >= 3000 && livre() !== null, quem: () => [(olheiro = livre()).id],
        alvo: () => ({ x: s.botelho.x + 205, y: s.botelho.y }) },
      { quando: k => k >= 13000 && !olheiro.explorarAte && olheiro.carga === 0, quem: () => [olheiro.id],
        alvo: () => ({ x: s.botelho.x + 175, y: s.botelho.y }) },
      // CARGA NÃO ENTRA NO MATO: quem carrega e é mandado olhar mato adentro
      // encosta na beira da faixa e larga a ordem
      { quando: k => k > 4000 && (carregando = umDegredado()) !== null, quem: () => [carregando.id],
        alvo: () => ({ x: carregando.x, y: s.eixoY - 420 }) }
    ];
    const ORDENS = extra.ordens === 'ruina' ? RUINA : !extra.ordens ? [] : [
      // os voluntários e dois dragões vão olhar onde está a ruína
      { quando: k => k === 300, quem: () => ids(14, 21).concat([36, 37]),
        alvo: () => ({ x: s.botelho.x - 60, y: s.botelho.y + 30 }) },
      // dez degredados ao machado: clique na ponta da estrada
      { quando: k => k === 2400, quem: () => ids(0, 9),
        alvo: () => ({ x: s.estradaAte + 20, y: s.eixoY - 15 }) },
      // três voluntários à frente de comida mais perto do acampamento
      { quando: k => k === 4000, quem: () => ids(14, 16),
        alvo: () => ({ x: 0, y: 0 }), frente: () => pertoDe('alimento', s.acampamento) },
      // com dois canteiros abertos, metade dos degredados ao segundo
      { quando: () => s.canteiros.filter(c => c.feito < c.esforco).length >= 2, quem: () => ids(0, 6),
        alvo: () => ({ x: 0, y: 0 }), canteiro: () => s.canteiros.filter(c => c.feito < c.esforco)[1] },
      // ordem armada de construir, clicando no chão: vai ao canteiro mais perto
      { quando: () => s.canteiros.filter(c => c.feito < c.esforco).length >= 1 && s.elapsed > 400000,
        quem: () => ids(7, 13), armado: 'construir',
        alvo: () => ({ x: s.sitio.x + 120, y: s.sitio.y + 40 }) },
      // ordem armada de explorar, clicando numa frente (que a ordem ignora)
      { quando: k => k === 30000, quem: () => ids(17, 19), armado: 'explorar',
        alvo: () => ({ x: s.sitio.x + 300, y: s.eixoY - 120 }), frente: () => pertoDe('madeira', s.sitio) }
    ];
    const feitas = new Set();
    const ordenar = (o, k) => {
      const alvo = o.alvo();
      const f = o.frente ? o.frente() : null;
      const c = o.canteiro ? o.canteiro() : null;
      const quem = o.quem();
      L.push(`ordem ${k} ${o.armado || '-'} ${alvo.x} ${alvo.y} ${f ? f.id : -1} ${c ? c.id : '-'} ${quem.join(',')}`);
      const sv = [s.frenteEm, s.canteiroEm, s.telaParaMundo];
      s.frenteEm = () => f; s.canteiroEm = () => c; s.telaParaMundo = () => ({ x: alvo.x, y: alvo.y });
      s.selecionados = quem; s.armado = o.armado || null;
      try { s.ordenar(0, 0); } finally { [s.frenteEm, s.canteiroEm, s.telaParaMundo] = sv; }
      s.selecionados = []; s.armado = null;
    };

    s.intensidade = intensidade;
    L.push(geral(0));
    s.todos().forEach(u => L.push(pessoa(0, u)));
    let k = 0;
    while (!s.result && k < limite) {
      k++;
      // o passo do jogo, na ordem do passoDoJogo (sem câmera e sem desenho)
      const passo = Math.min(dt, 48);
      s.elapsed += passo;
      s.passoGente(passo);
      s.racao(passo);
      s.animo(passo);
      s.conferirFim();
      if (s.result) break;
      // o jogador: depois do passo, como o clique entre dois quadros
      if (extra.robo) window.__OBRAS.forEach(o => window.__construir(o.id));
      if (extra.tec) window.__TECNOLOGIAS.forEach(t => window.__conquistar(t.id));
      ORDENS.forEach((o, i) => { if (!feitas.has(i) && o.quando(k)) { feitas.add(i); ordenar(o, k); } });
      if (k % AMOSTRA === 0) L.push(geral(k));
      if (k % extra.pessoas === 0) s.todos().forEach(u => L.push(pessoa(k, u)));
    }
    L.push(geral(k));
    s.todos().forEach(u => L.push(pessoa(k, u)));
    L.push(`fim ${k} ${s.result || '-'} ${s.elapsed}`);
    return L;
  }, { nome, dt, intensidade, limite, extra, AMOSTRA, comMundo: !mundoGravado });
  mundoGravado = true;
  linhas.push(...r);
  const fim = r[r.length - 1].split(' ');
  const ult = r.filter(l => l.startsWith('a ')).pop().split(' ');
  console.log(`${nome.padEnd(9)} ${fim[2].padEnd(8)} aos ${(+fim[3] / 60000).toFixed(2)} min: ` +
    `obras ${ult[14] === '-' ? 0 : ult[14].split(',').length}/8, desertaram ${ult[8]}, ` +
    `estrada em ${(+ult[6]).toFixed(0)}, ordens ${r.filter(l => l.startsWith('ordem ')).length}`);
  erros.push(...e);
  await pagina.close();
}
await nav.close();

if (erros.length) { console.error(`erros no navegador:\n  ${erros.join('\n  ')}`); process.exit(1); }
const texto = linhas.join('\n') + '\n';
if (exportar) {
  fs.writeFileSync(ARQ, texto);
  console.log(`\nfixture gravada: ${path.relative(RAIZ, ARQ)} (${linhas.length} linhas, ` +
    `${(texto.length / 1e6).toFixed(1)} MB)`);
} else if (!fs.existsSync(ARQ) || fs.readFileSync(ARQ, 'utf8') !== texto) {
  console.error('\nFALHOU: a Fase 1 do jogo anda diferente da fixture commitada.\n' +
    'Se a mudança foi de propósito, rode com --exportar e commite.');
  process.exit(1);
} else {
  console.log('\nOK: a Fase 1 do jogo anda como a fixture.');
}
