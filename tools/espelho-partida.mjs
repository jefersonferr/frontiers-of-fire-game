/**
 * ESPELHO DA PARTIDA — grava, no jogo real, o update() inteiro.
 *
 * Como o espelho da guerra, mas sem recortar nada do passo: o laço chama o
 * update() DO PRÓPRIO JOGO, quadro a quadro — fogueiras, ração e fome,
 * produção da máquina, formação de gente, vista, alarme, impaciência,
 * stepUnit, espaço pessoal e desfecho. Só o desenho fica desligado. O
 * PartidaEspelhoTest reproduz com o Batalha.passo(), o mesmo que o motor
 * do desktop chama.
 *
 * Ficam fora da partida, ainda, padre, pajé e os civis da aldeia: são os
 * papéis que o núcleo não tem.
 *
 * (Nota herdada do espelho da guerra:)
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
import { chromium } from './pw.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { RAIZ, phaserLocal, abrirBatalha, ESCOLHAS } from './espelho-comum.mjs';

const argv = process.argv.slice(2);
const exportar = argv.includes('--exportar');
// --so=nome roda uma partida só, para explorar (nunca com --exportar: a fixture tem todas)
const so = (argv.find(a => a.startsWith('--so=')) || '').slice(5) || null;
if (so && exportar) { console.error('--so não grava a fixture'); process.exit(2); }
phaserLocal(argv);
const ARQ = path.join(RAIZ, 'sim-java', 'src', 'test', 'resources', 'partida.txt');
const DT = 1000 / 60, PASSOS = 21600, AMOSTRA = 120;   // até 360 s de jogo, amostra a cada 2 s
// [nome, semente, quem sai da partida além de padre, pajé e civis]
//   sem-guarnicao: ninguém de vista no campo — o alarme da paliçada, a
//   chegada à marcha e a impaciência é que tiram o assalto da névoa
// [nome, semente, quem sai, estoques iniciais (alimento, madeira, alimento e madeira da aldeia)]
//   escassez: despensas quase vazias — a fome chega dos dois lados, e a
//   produção da máquina para por ela e pela folga de duas receitas
// ORDENS: [passo, o que] — aplicadas antes do update() daquele passo, com o
// próprio código do jogo onde ele é função (mandarPlantar), e com as mesmas
// atribuições do clique onde ele é código de clique (cura e catequese).
//   portao          abre o portão
//   plantar i x y   o trabalhador id i planta em (x, y)
//   catequese i     o capelão aborda a pessoa id i
//   curar           o capelão trata o primeiro combatente colonial ferido
//   torre, quartel, oca, muralha, conserto   as obras e os consertos do jogo
//   espera i j k    esses entram em postura de espera
const ORDENS = [
  [30, 'torre'], [40, 'quartel'], [50, 'oca'], [55, 'espera 20 21 22'],
  [60, 'portao'],
  [90, 'plantar 0 2960 1180'],
  [120, 'catequese 103'],
  [2400, 'plantar 1 2600 1240'],
  [6000, 'curar'],
  [7000, 'muralha'], [7200, 'conserto'], [9000, 'muralha'], [10000, 'oca'],
  [12000, 'curar']
];
// CURA: o capelão dentro do fortim e um soldado ferido de propósito
//   ferir i v       a vida da unidade id i passa a v (só para montar o caso)
const CURA = [
  [300, 'ferir 20 25'], [301, 'curar'],
  [1500, 'ferir 21 10'], [1501, 'curar']
];
// OBRAS: consertos repetidos durante o assalto, a torre ferida de propósito,
// a guarnição passando à espera no meio do combate
const OBRAS = [[3000, 'ferir 17 100'], [3001, 'conserto'],
  [6300, 'espera 20 21 22 23 24 25 26 27 28 29 30 31 32 33 34 35 36 37 38 39']];
for (let k = 6000; k <= 19000; k += 500) OBRAS.push([k, 'muralha']);
OBRAS.sort((a, b) => a[0] - b[0]);
// FAUNA E CENÁRIO: caçar lobo, pescar na lagoa, derrubar araucária e
// pinheiro para lenha, colher pinhão de pé
//   cacar i ids     os coletores caçam o lobo i (cacarLobo do jogo)
//   pescar x y ids  clique na água (pescarEm do jogo)
//   modo m ids      marcarModoArvore do jogo
//   arvore id ids   clique na árvore do cenário (o ramo do clique do jogo)
const FAUNA = [[60, 'portao'], [90, 'cacar 0 0 1 2'], [100, 'pescar 2904 345 3 4'],
  [110, 'modo madeira 5 6'], [120, 'arvore 503 5 6'], [130, 'modo pinhao 7 8'],
  [140, 'arvore 54 7 8'], [150, 'arvore 165 9 10'], [3000, 'cacar 0 11 12'],
  [3100, 'pescar 2214 897 13 14']];
const PARTIDAS = [
  ['completa', 1817, [], [200, 210, 170, 120], []],
  ['outra-semente', 2024, [], [200, 210, 170, 120], []],
  ['escassez', 1817, [], [12, 30, 105, 20], []],
  ['ordens', 1817, [], [200, 210, 170, 120], ORDENS],
  ['cura', 1817, [], [200, 210, 170, 120], CURA],
  ['obras', 1817, [], [200, 210, 170, 120], OBRAS],
  ['fauna', 1817, [], [200, 210, 170, 120], FAUNA],
  // COM AS ESPADAS DA FERRARIA (Fase 1): os dragões nascem com ataque × 1,35,
  // e a mesma guarnição sai e dá outra batalha
  ['espadas', 1817, [], [200, 210, 170, 120], [], 'colonial', { tecnologias: { espadas: true } }],
  // JOGANDO DE KAINGANG: o fortim é da máquina (comandarFortim — surtidas e
  // portão), a produção da máquina é a do fortim, e a vista é da aldeia
  ['kaingang', 1817, [], [200, 210, 170, 120], [[600, 'assalto'], [9000, 'assalto']], 'kaingang'],
  ['kaingang-2', 2024, [], [200, 210, 170, 120], [[600, 'arqueiros 380'], [6000, 'arqueiros 900']], 'kaingang'],
  // COM A HERANÇA DAS CENAS NARRATIVAS: a vista da guarnição (informação), a
  // guarda de quem nasce e de quem volta da surtida (tensão), a vida de quem
  // é formado (firmeza) e a chance da catequese (autoridade), durante a
  // partida. O que muda no NASCIMENTO é do HerancaEspelhoTest.
  //   a coluna da alta tem dois a mais, e a mesma pessoa da aldeia que as
  //   ORDENS abordam (103) é aqui a 105
  ['heranca-alta', 1817, [], [200, 210, 170, 120],
    // e o capelão volta à aldeia mais vezes: cada abordagem é um sorteio
    // contra a chance da autoridade
    ORDENS.map(([k, o]) => [k, o === 'catequese 103' ? 'catequese 105' : o])
      .concat([[5400, 'catequese 106'], [6600, 'catequese 107'], [8200, 'catequese 108'], [9800, 'catequese 109']])
      .sort((a, b) => a[0] - b[0]), 'colonial', null, ESCOLHAS.alta],
  ['heranca-baixa', 2024, [], [200, 210, 170, 120], [], 'colonial', null, ESCOLHAS.baixa],
  // de Kaingang, o fortim da máquina sai em surtida e volta com a guarda da
  // tensão, e forma gente com a firmeza da autoridade
  ['heranca-kaingang', 2024, [], [200, 210, 170, 120], [[600, 'arqueiros 380'], [6000, 'arqueiros 900']],
    'kaingang', null, ESCOLHAS.alta]
];

const nav = await chromium.launch({ args: ['--no-sandbox'] });
const todas = [];
const erros = [];
for (const [nome, semente, sem, estoque, ordens, lado = 'colonial', campanha = null, escolhas = null] of PARTIDAS) {
if (so && nome !== so) continue;
const { pagina, erros: e } = await abrirBatalha(nav, { semente, config: { side: lado }, campanha,
  escolhas: escolhas || undefined });
const r = await pagina.evaluate(({ nome, sem, estoque, ordens, DT, PASSOS, AMOSTRA }) => {
  const s = window.__jogo.scene.scenes[0];
  const FORA = [...sem];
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
      gatherCd: 0, buscaCd: 0, semAcertar: 0, desvioAte: 0, plantarEm: null, plantarCd: 0,
      perambula: o.perambula ? { x: o.perambula.x, y: o.perambula.y } : null, vagarCd: 0,
      curarId: null, converterId: null, tentativa: 0, descanso: 0, modoArvore: undefined,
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
    food: estoque[0], wood: estoque[1], foodKaingang: estoque[2], woodKaingang: estoque[3],
    fome: { colonial: false, kaingang: false }, mortosDeFome: 0, iaProdCd: 0,
    result: null, pausado: false, surtida: null,
    // os lobos andaram nos milissegundos em tempo real: voltam ao começo
    lobos: [{ x: 3400 * 0.34, y: 2000 * 0.16, dir: 1, vel: 0.021, fase: 0 },
            { x: 3400 * 0.58, y: 2000 * 0.84, dir: -1, vel: 0.017, fase: 1.4 },
            { x: 3400 * 0.20, y: 2000 * 0.62, dir: 1, vel: 0.024, fase: 2.7 }] });
  grupo.forEach(u => { if (u.formando !== undefined) { u.formando = null; u.vez = 0; u.saidas = 0; } });
  // sem desenho: o que se grava é a simulação
  s.draw = () => {};
  s.drawMinimapa = () => {};
  s.escolherTrechoAlvo();
  const lado = window.__config().side;
  const num = v => (v === Infinity ? 'inf' : v == null ? 'nan' : v);
  const espadas = !!((Guarapuava.state.lerCampanha().tecnologias || {}).espadas);
  // os medidores da herança vão no cabeçalho: o núcleo monta a mesma
  const m = s.h.medidores;
  const L = [`partida ${nome} ${lado} ${s.assaltoPronto} ${s.h.visao} ${estoque.join(' ')} ${espadas ? 1 : 0} ` +
    `${s.h.jogou ? 1 : 0} ${m.suprimento} ${m.tensao} ${m.confianca} ${m.informacao} ${m.autoridade} ` +
    `${m.atrito} ${m.corte} ${m.unidade}`];
  grupo.forEach(u => L.push(['u', u.id, u.kind, u.team, u.x, u.y, u.hp, u.maxHp, u.atk, u.range,
    u.speed, u.cooldown, num(u.guarda), u.posto.x, u.posto.y, u.hidden ? 1 : 0, u.daAldeia ? 1 : 0,
    u.arrivalDelay || 0, u.avanco || 0, num(u.avancarPara && u.avancarPara.x),
    num(u.avancarPara && u.avancarPara.y), num(u.marchaAte), u.tiros || 0,
    num(u.perambula && u.perambula.x), num(u.perambula && u.perambula.y)].join(' ')));
  s.sementes = 40; s.proxRecursoId = Math.max(...s.resources.map(f => f.id)) + 1;
  s.convertidos = 0;
  const porPasso = new Map(ordens.map(([k, o]) => [k, o]));
  const ordenar = o => {
    const [q, a, b, c] = o.split(' ');
    if (q === 'portao') s.gateOpen = true;
    // ASSALTO do jogador kaingang: a coluna inteira vai ao portão, com as
    // atribuições do clique de mover do jogo (dest, posto, ordenado)
    if (q === 'assalto') {
      s.units.filter(u => u.alive && u.team === 'kaingang' && !u.daAldeia
                       && ['kaingang', 'kaingang-arqueiro'].indexOf(u.kind) !== -1).forEach(u => {
        u.dest = { x: s.fortGate.x - 120, y: s.fortGate.y };
        u.targetId = null; u.gatherNodeId = null; u.ordenado = true;
        u.posto = { x: u.dest.x, y: u.dest.y };
      });
    }
    // ARQUEIROS a uma distância do portão: provoca a surtida sem se jogar nela
    if (q === 'arqueiros') {
      s.units.filter(u => u.alive && u.team === 'kaingang' && u.kind === 'kaingang-arqueiro').forEach(u => {
        u.dest = { x: s.fortGate.x - Number(a), y: s.fortGate.y };
        u.targetId = null; u.gatherNodeId = null; u.ordenado = true;
        u.posto = { x: u.dest.x, y: u.dest.y };
      });
    }
    const ids = (n) => o.split(' ').slice(n).map(Number);
    const sel = (n) => s.units.filter(u => ids(n).indexOf(u.id) !== -1 && u.alive);
    if (q === 'cacar' && s.lobos[Number(a)]) {
      s.cacarLobo(s.lobos[Number(a)], sel(2).filter(u => ['trabalhador', 'aldeao', 'kaingang'].indexOf(u.kind) !== -1
        && u.team === window.__config().side && u.alive));
    }
    if (q === 'pescar') s.pescarEm({ x: Number(a), y: Number(b) }, sel(3));
    if (q === 'modo') { s.selectedIds = ids(2); s.marcarModoArvore(a); }
    if (q === 'arvore') {
      const ob = s.cenario.find(x => x.id === Number(a));
      const coletores = sel(2).filter(u => ['trabalhador', 'aldeao', 'kaingang'].indexOf(u.kind) !== -1);
      const alvo = ob && coletores.length ? s.promoverCenario(ob, s.modoDe(coletores[0])) : null;
      if (alvo) coletores.forEach(u => {
        u.gatherNodeId = alvo.id; u.carrying = 0; u.dest = null; u.targetId = null; u.ordenado = true;
      });
    }
    if (q === 'torre') s.buildSecondTower();
    if (q === 'quartel') s.buildQuartel();
    if (q === 'oca') s.buildOca();
    if (q === 'muralha') s.repairWall();
    if (q === 'conserto') s.repairTower();
    if (q === 'espera') { s.selectedIds = o.split(' ').slice(1).map(Number); s.mudarPostura('espera'); }
    if (q === 'ferir') { const v = s.units.find(u => u.id === Number(a)); if (v) v.hp = Number(b); }
    if (q === 'plantar') { s.selectedIds = [Number(a)]; s.mandarPlantar({ x: Number(b), y: Number(c) }); }
    const padre = s.units.find(u => u.kind === 'padre' && u.alive);
    if (q === 'catequese') {
      const alvo = s.units.find(u => u.id === Number(a));
      if (alvo && s.podeSerCatequizado(alvo) && padre && padre.descanso <= 0) {
        padre.converterId = alvo.id; padre.tentativa = 0; padre.dest = null; padre.ordenado = true;
      }
    }
    if (q === 'curar') {
      const alvo = s.units.find(u => u.team === 'colonial' && u.alive && u.hp < u.maxHp
        && ['soldado', 'miliciano', 'dragao'].indexOf(u.kind) !== -1 && s.podeSerCurado(u, padre));
      if (alvo && padre && padre.descanso <= 0) {
        padre.curarId = alvo.id; padre.tentativa = 0; padre.dest = null; padre.ordenado = true;
        padre.converterId = null;
      }
    }
  };
  window.__sorteios = [];
  // cada abordagem do capelão que termina sorteia contra a chance da
  // autoridade: o resumo mostra os sorteios, para ver se a partida distingue
  // uma autoridade de outra (a conversão ou o aviso de recusa vêm logo após)
  const catequese = [];
  const converter0 = s.converter.bind(s);
  s.converter = alvo => { catequese.push(`${alvo.id}:${window.__sorteios.at(-1).toFixed(3)}✓`); return converter0(alvo); };
  let aviso = s.avisoCatequese;
  Object.defineProperty(s, 'avisoCatequese', { configurable: true, get: () => aviso, set: v => {
    if (v && v.texto === 'recusa') catequese.push(`${window.__sorteios.at(-1).toFixed(3)}✗`);
    aviso = v;
  } });
  const NAO_COMBATE = ['trabalhador', 'aldeao', 'aldeia-mulher', 'aldeia-crianca', 'padre', 'paje'];
  let fimEm = -1;
  for (let k = 1; k <= PASSOS; k++) {
    if (porPasso.has(k)) { ordenar(porPasso.get(k)); L.push(`o ${k} ${porPasso.get(k)}`); }
    s.update(k * DT, DT);
    const fim = s.result != null;
    if (k % AMOSTRA === 0 || fim) {
      s.units.forEach(u => L.push(`p ${k} ${u.id} ${u.kind} ${u.team} ${u.x} ${u.y} ${u.hp} ` +
        `${u.alive ? 1 : 0} ${u.hidden ? 1 : 0} ${u.targetId ?? -1} ${num(u.guarda)}`));
      L.push(`m ${k} ` + s.wallSegments.map(w => `${w.hp} ${w.breached ? 1 : 0}`).join(' ') +
             ` ${s.exploredCells.size} ${s.alarmeDado ? 1 : 0} ${s.ordensDeAssalto}` +
             ` ${s.food} ${s.wood} ${s.foodKaingang} ${s.woodKaingang}` +
             ` ${s.fome.colonial ? 1 : 0} ${s.fome.kaingang ? 1 : 0} ${s.result || '-'}` +
             ` ${s.sementes} ${s.resources.length} ${s.convertidos || 0} ${s.gateOpen ? 1 : 0}`);
      L.push(`l ${k} ` + s.lobos.map(w => `${w.x} ${w.y} ${w.dir}`).join(' ') + ` | ${s.cenario.length}` +
             ` ${s.resources.reduce((a, r) => a + r.amount, 0)} ${s.resources.reduce((a, r) => a + r.x, 0)}` +
             ` ${s.resources.reduce((a, r) => a + r.y, 0)}`);
    }
    if (fim) { fimEm = k; break; }
  }
  L.push(`fim ${fimEm} ${s.result || '-'}`);
  const grupoFinal = s.units;
  const sorteios = window.__sorteios;
  window.__sorteios = null;
  L.push('r ' + sorteios.join(' '));
  const vivos = t => grupoFinal.filter(u => u.team === t && u.alive && NAO_COMBATE.indexOf(u.kind) === -1
                                       && u.speed > 0).length;
  const tot = t => grupoFinal.filter(u => u.team === t && NAO_COMBATE.indexOf(u.kind) === -1
                                     && u.speed > 0).length;
  return { L, resumo: `${grupoFinal.length} unidades; mortos de fome ${s.mortosDeFome}; ` +
    `convertidos ${s.convertidos || 0}; frentes ${s.resources.length}; ` +
    `${fimEm > 0 ? 'desfecho ' + s.result + ' aos ' + (fimEm * DT / 1000).toFixed(1) + ' s' : 'sem desfecho'}: ` +
    `combatentes coloniais ${vivos('colonial')}/${tot('colonial')}, kaingang ${vivos('kaingang')}/` +
    `${tot('kaingang')}; alarme ${s.alarmeDado ? 'dado' : 'não'}; ordens de assalto ` +
    `${s.ordensDeAssalto}; brechas ${s.wallSegments.filter(w => w.breached).length}; ` +
    `${sorteios.length} sorteios` + (catequese.length ? `; catequese ${catequese.join(' ')}` : '') };
}, { nome, sem, estoque, ordens, DT, PASSOS, AMOSTRA });
console.log(`${nome.padEnd(14)} ${r.resumo}`);
todas.push(...r.L);
erros.push(...e);
await pagina.close();
}
await nav.close();

if (erros.length) { console.error(`erros no navegador:\n  ${erros.join('\n  ')}`); process.exit(1); }
const texto = ['# A partida inteira (o update() do jogo), gravada pelo tools/espelho-partida.mjs,',
  '# com o sorteio semeado. O PartidaEspelhoTest reproduz no núcleo. Não editar à mão.',
  `# dt ${DT} passos ${PASSOS} amostra ${AMOSTRA}`, ...todas].join('\n') + '\n';
if (exportar) {
  fs.writeFileSync(ARQ, texto);
  console.log(`fixture gravada: ${path.relative(RAIZ, ARQ)} (${(texto.length / 1e6).toFixed(1)} MB)`);
} else if (!fs.existsSync(ARQ) || fs.readFileSync(ARQ, 'utf8') !== texto) {
  console.error('FALHOU: o jogo joga diferente da fixture commitada.\n' +
    'Se a mudança foi de propósito, rode com --exportar e commite.');
  process.exit(1);
} else {
  console.log('OK: o jogo joga como a fixture.');
}
