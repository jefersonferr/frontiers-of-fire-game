/**
 * AS INSTRUÇÕES DO JOGO, tiradas do próprio jogo.
 *
 * A batalha (cena 06, `#instructions`) e a Fase 1 (cena 11, `#t-instrucoes`)
 * trazem um parágrafo de instruções — o único "como jogar" do jogo. O PC
 * mostra o mesmo texto na tela de ajuda (F1), e não o copia à mão: esta
 * ferramenta abre as duas cenas de verdade e grava o que elas mostram em
 *
 *   motor/src/main/resources/ajuda.json          o português (a origem)
 *   motor/src/test/resources/ajuda-en.json       o que o jogo mostra em inglês
 *
 * O IdiomaEspelhoTest confere o inglês que o PC monta (Idioma.t sobre o
 * português) contra o segundo arquivo.
 *
 *   node tools/textos-ajuda.mjs              # confere com os arquivos
 *   node tools/textos-ajuda.mjs --exportar   # regrava
 */
import { chromium } from './pw.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { RAIZ, phaserLocal, abrirBatalha, abrirFase1 } from './espelho-comum.mjs';

const exportar = process.argv.includes('--exportar');
phaserLocal(process.argv.slice(2));
const PT = path.join(RAIZ, 'motor', 'src', 'main', 'resources', 'ajuda.json');
const EN = path.join(RAIZ, 'motor', 'src', 'test', 'resources', 'ajuda-en.json');

const limpa = h => h.replace(/\s+/g, ' ').trim();
const nav = await chromium.launch({ args: ['--no-sandbox'] });
const lidas = {};
const erros = [];
for (const idioma of ['pt-BR', 'en']) {
  const b = await abrirBatalha(nav, { idioma, config: { side: 'colonial' } });
  const f = await abrirFase1(nav, { idioma });
  const [s06, f1] = await Promise.all([
    b.pagina.evaluate(() => document.getElementById('instructions').innerHTML),
    f.pagina.evaluate(() => document.getElementById('t-instrucoes').innerHTML)
  ]);
  lidas[idioma] = { s06: limpa(s06), f1: limpa(f1), chaves: {
    s06: 's06.instrucoes', f1: 'f1.instrucoes' } };
  erros.push(...b.erros, ...f.erros);
  await b.pagina.close();
  await f.pagina.close();
}
await nav.close();
if (erros.length) { console.error('erros no navegador:\n  ' + erros.join('\n  ')); process.exit(1); }
if (lidas['pt-BR'].s06 === lidas.en.s06) { console.error('o inglês saiu igual ao português: o idioma não pegou'); process.exit(1); }

const ptTxt = JSON.stringify(lidas['pt-BR'], null, 1) + '\n';
const enTxt = JSON.stringify({ s06: lidas.en.s06, f1: lidas.en.f1 }, null, 1) + '\n';
if (exportar) {
  fs.writeFileSync(PT, ptTxt);
  fs.mkdirSync(path.dirname(EN), { recursive: true });
  fs.writeFileSync(EN, enTxt);
  console.log(`gravados: ${path.relative(RAIZ, PT)} (${lidas['pt-BR'].s06.length} + ${lidas['pt-BR'].f1.length} letras), ` +
    path.relative(RAIZ, EN));
} else if (!fs.existsSync(PT) || fs.readFileSync(PT, 'utf8') !== ptTxt || !fs.existsSync(EN) ||
           fs.readFileSync(EN, 'utf8') !== enTxt) {
  console.error('FALHOU: as instruções do PC não são as que o jogo mostra hoje.\nRode com --exportar e commite.');
  process.exit(1);
} else {
  console.log('OK: as instruções da batalha e da Fase 1 batem com o jogo, em português e em inglês.');
}
