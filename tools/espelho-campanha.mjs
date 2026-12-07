/**
 * ESPELHO DA CAMPANHA — o campanha.js manda, o núcleo obedece.
 *
 * Roda o src/shared/state.js e o src/shared/campanha.js DE VERDADE, num
 * contexto do Node com um localStorage de mentira, e grava duas coisas:
 *
 *   1. sim-java/src/main/resources/campanha.txt — os DADOS da campanha
 *      (estações, rota lida da prancha, as cinco fases, os fatos com a
 *      fonte), tirados do próprio campanha.js. O núcleo lê este arquivo em
 *      vez de ter uma segunda cópia do texto: duas fontes de verdade para o
 *      mesmo texto divergem em silêncio — o index.html já pagou por isso.
 *
 *   2. sim-java/src/test/resources/campanha-estados.txt — a RESPOSTA da
 *      campanha para cada um dos 128 conjuntos de cenas concluídas (as sete
 *      cenas, 01 a 06 e 11): o estado de cada fase, a fase corrente, a
 *      próxima cena dela, onde a expedição está, os trechos percorridos e
 *      os anúncios pendentes — com e sem anúncios já vistos. E uma
 *      sequência de revelar(), para o acervo. O CampanhaEspelhoTest confere
 *      o núcleo contra isto.
 *
 *   node tools/espelho-campanha.mjs              # confere os dois arquivos
 *   node tools/espelho-campanha.mjs --exportar   # regrava os dois
 */
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';

const RAIZ = path.resolve(import.meta.dirname, '..');
const exportar = process.argv.includes('--exportar');
const DADOS = path.join(RAIZ, 'sim-java', 'src', 'main', 'resources', 'campanha.txt');
const ESTADOS = path.join(RAIZ, 'sim-java', 'src', 'test', 'resources', 'campanha-estados.txt');
const CENAS = ['01', '02', '03', '04', '05', '06', '11'];

/** Um navegador mínimo: só o que o state.js e o campanha.js tocam. */
function contexto() {
  const guardado = new Map();
  const localStorage = {
    getItem: k => (guardado.has(k) ? guardado.get(k) : null),
    setItem: (k, v) => guardado.set(k, String(v)),
    removeItem: k => guardado.delete(k)
  };
  const ctx = vm.createContext({ localStorage, JSON, Object, Array, Date, Math });
  ctx.window = ctx;
  for (const arq of ['state.js', 'campanha.js']) {
    vm.runInContext(fs.readFileSync(path.join(RAIZ, 'src', 'shared', arq), 'utf8'), ctx, { filename: arq });
  }
  return { G: ctx.Guarapuava, guardado };
}

// ------------------------------------------------------------ os dados
const { G } = contexto();
const C = G.campanha;
// tabulação separa campos: nenhum texto da campanha tem tabulação, e o
// teste do núcleo confere isso ao ler
const limpo = s => { if (/[\t\n]/.test(s)) throw new Error(`texto com tabulação ou quebra: ${s}`); return s; };
const dados = [
  '# Os dados da campanha, gerados de src/shared/campanha.js pelo tools/espelho-campanha.mjs.',
  '# Não editar à mão: o campanha.js manda. Campos separados por tabulação.',
  `mapa\t${C.MAPA_IMAGEM}\t${C.MAPA_PROPORCAO}`
];
for (const [id, e] of Object.entries(C.ESTACOES)) dados.push(`estacao\t${id}\t${e.x}\t${e.y}\t${limpo(e.nome)}`);
for (const [id, pts] of Object.entries(C.ROTA)) dados.push(`rota\t${id}\t${pts.map(p => p.join(' ')).join('\t')}`);
for (const f of C.FASES) {
  dados.push(`fase\t${f.id}\t${f.de}\t${f.a}\t${f.cenas.join(',') || '-'}\t${limpo(f.titulo)}\t` +
             `${f.objetivos.map(limpo).join('|')}\t${f.fatos.join(',')}`);
}
for (const [id, fa] of Object.entries(C.FATOS)) dados.push(`fato\t${id}\t${limpo(fa.fonte)}\t${limpo(fa.texto)}`);

// ------------------------------------------------------------ os estados
const estados = [
  '# A resposta do campanha.js para cada conjunto de cenas concluídas, gravada pelo',
  '# tools/espelho-campanha.mjs. O CampanhaEspelhoTest confere o núcleo. Não editar à mão.'
];
for (let m = 0; m < 1 << CENAS.length; m++) {
  const feitas = CENAS.filter((_, i) => m & (1 << i));
  for (const vistos of ['nenhum', 'primeiro']) {
    const { G: g } = contexto();
    feitas.forEach(c => g.state.registrarEscolha(c, 'x'));
    const c = g.campanha;
    if (vistos === 'primeiro') {
      const p = c.anunciosPendentes();
      if (!p.length) continue;            // nada a marcar: igual ao "nenhum"
      c.marcarAnunciada(p[0].id);
    }
    const atual = c.atual();
    estados.push([
      'e', feitas.join(',') || '-', vistos,
      c.estados().map(x => `${x.fase.id}:${x.estado}`).join(','),
      atual.id, c.proximaCena(atual.id) || '-', c.posicao(),
      c.percorrido().join(',') || '-',
      c.anunciosPendentes().map(f => f.id).join(',') || '-'
    ].join(' '));
  }
}
// O ACERVO: revelar fase a fase, numa ordem embaralhada de propósito, e
// de novo a mesma (que não revela nada novo)
{
  const { G: g } = contexto();
  for (const id of ['F3', 'F1', 'F5', 'F1', 'F4', 'F2', 'XX']) {
    const novos = g.campanha.revelar(id);
    estados.push(`r ${id} ${novos.join(',') || '-'} ${g.campanha.acervo().join(',') || '-'}`);
  }
}

const saidas = [[DADOS, dados], [ESTADOS, estados]];
let ok = true;
for (const [arq, linhas] of saidas) {
  const texto = linhas.join('\n') + '\n';
  if (exportar) {
    fs.writeFileSync(arq, texto);
    console.log(`gravado: ${path.relative(RAIZ, arq)} (${linhas.length} linhas)`);
  } else if (!fs.existsSync(arq) || fs.readFileSync(arq, 'utf8') !== texto) {
    console.error(`FALHOU: ${path.relative(RAIZ, arq)} não é o que o campanha.js diz hoje.`);
    ok = false;
  }
}
if (!exportar) {
  if (!ok) {
    console.error('Se a campanha mudou de propósito, rode com --exportar e commite.');
    process.exit(1);
  }
  console.log('OK: os dados e as respostas da campanha batem com o campanha.js.');
}
