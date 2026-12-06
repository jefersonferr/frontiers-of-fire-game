/**
 * MEDIR COLETA — a taxa de entrega no jogo real, para calibrar o núcleo.
 *
 * O ColetaTest compara a taxa do núcleo com a do jogo. A referência que
 * ele usava (13,44/s no fortim, 11,39/s na aldeia) tinha sido cronometrada
 * à mão numa versão anterior da economia, e venceu sem ninguém perceber:
 * remedida, o fortim da máquina entrega ~18/s — com 20 trabalhadores, não
 * 15, porque a máquina passou a formar gente —, e a aldeia ~9/s. Este
 * script é a régua, para a referência poder ser remedida quando o jogo
 * mudar, em vez de virar número mágico.
 *
 * Conta cada ENTREGA: a carga que some dos braços de quem está vivo, de um
 * quadro para o outro, no lado da máquina. Três partidas por cenário (o
 * assalto e a aldeia têm sorteio), média.
 *
 *   node tools/medir-coleta.mjs
 */
import { chromium } from '/opt/node22/lib/node_modules/playwright/index.mjs';
import { phaserLocal, abrirBatalha } from './espelho-comum.mjs';

const argv = process.argv.slice(2);
phaserLocal(argv);
const RODADAS = 3;
const CENARIOS = [
  // [nome, lado do jogador, aquecimento s, medida s] — os do ColetaTest
  ['fortim da máquina, portão aberto', 'kaingang', 30, 60],
  ['aldeia', 'colonial', 20, 60]
];

const nav = await chromium.launch({ args: ['--no-sandbox'] });
for (const [nome, lado, aquecer, medir] of CENARIOS) {
  const rodadas = [];
  for (let k = 0; k < RODADAS; k++) {
    const { pagina } = await abrirBatalha(nav, { config: { side: lado } });
    rodadas.push(await pagina.evaluate(({ lado, aquecer, medir }) => {
      const s = window.__jogo.scene.scenes[0];
      s.draw = () => {}; s.drawMinimapa = () => {};
      const maquina = lado === 'kaingang' ? 'colonial' : 'kaingang';
      if (maquina === 'colonial') s.gateOpen = true;
      const ehColetor = u => u.team === maquina && u.alive
        && (u.kind === 'trabalhador' || u.kind === 'aldeao' || u.daAldeia);
      let t = 0; const DT = 16.667;
      while (s.elapsed < aquecer * 1000 && !s.result) { t += DT; s.update(t, DT); }
      let entregue = 0, somaColetores = 0, quadros = 0;
      const t0 = s.elapsed;
      while (s.elapsed < (aquecer + medir) * 1000 && !s.result) {
        const antes = new Map(s.units.filter(ehColetor).map(u => [u.id, u.carrying || 0]));
        somaColetores += antes.size; quadros++;
        t += DT; s.update(t, DT);
        s.units.forEach(u => {
          const a = antes.get(u.id);
          if (a > 0 && !(u.carrying > 0) && u.alive) entregue += a;
        });
      }
      const seg = (s.elapsed - t0) / 1000;
      return { porSeg: entregue / seg, coletores: somaColetores / quadros, fim: s.result || null };
    }, { lado, aquecer, medir }));
    await pagina.close();
  }
  const m = rodadas.reduce((a, r) => a + r.porSeg, 0) / RODADAS;
  const c = rodadas.reduce((a, r) => a + r.coletores, 0) / RODADAS;
  console.log(`${nome.padEnd(34)} ${m.toFixed(2)}/s com ${c.toFixed(1)} coletores em média ` +
    `(${(m / c).toFixed(3)}/s por coletor)  — rodadas: ${rodadas.map(r => r.porSeg.toFixed(2)).join(', ')}`);
}
await nav.close();
