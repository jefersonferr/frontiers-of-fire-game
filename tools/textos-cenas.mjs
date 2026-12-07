/**
 * OS TEXTOS DAS CENAS NARRATIVAS, tirados do próprio jogo.
 *
 * Cada cena narrativa (01 a 05) guarda o texto em dois lugares: nos
 * objetos que passa ao i18n.localize (lados, escolhas, resultados, o que
 * os registros dizem) e no HTML, que o i18n.init mapeia por seletor. O
 * motor do PC não copia nenhum dos dois à mão — duas fontes de verdade para
 * o mesmo texto divergem em silêncio, e o index.html já pagou por isso.
 *
 * Esta ferramenta abre cada cena de verdade, embrulha o localize, o init
 * e o drawer.montar ANTES de a cena rodar, e grava o que eles receberam
 * (em português, o idioma de origem) em motor/src/main/resources/cenas/NN.json.
 *
 *   node tools/textos-cenas.mjs              # confere com os arquivos
 *   node tools/textos-cenas.mjs --exportar   # regrava
 */
import { chromium } from './pw.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { RAIZ, phaserLocal, abrirCenaNarrativa } from './espelho-comum.mjs';

const argv = process.argv.slice(2);
const exportar = argv.includes('--exportar');
phaserLocal(argv);
const DESTINO = path.join(RAIZ, 'motor', 'src', 'main', 'resources', 'cenas');

const ESPIAO = `<script src="../src/shared/drawer.js"></script>
<script>
(function () {
  var I = Guarapuava.i18n, D = Guarapuava.drawer;
  var T = window.__textos = { localize: {}, html: {}, gaveta: null };
  var L = I.localize;
  I.localize = function (chave, obj) {
    T.localize[chave] = JSON.parse(JSON.stringify(obj));
    return L.apply(I, arguments);
  };
  var N = I.init;
  I.init = function (mapa) {
    Object.keys(mapa).forEach(function (sel) {
      var el = null;
      try { el = document.querySelector(sel); } catch (e) { /* seletor inválido: fica null */ }
      var html = /#html$/.test(mapa[sel]);
      T.html[sel] = el ? (html ? el.innerHTML : el.textContent).replace(/\\s+/g, ' ').trim() : null;
    });
    return N.apply(I, arguments);
  };
  var M = D.montar;
  D.montar = function (opts) {
    T.gaveta = opts && opts.titulo ? opts.titulo.pt : null;
    return M.apply(D, arguments);
  };
})();
</script>`;

const CENAS = fs.readdirSync(path.join(RAIZ, 'cenas')).filter(f => /^0[1-5]-.*\.html$/.test(f)).sort();
const nav = await chromium.launch({ args: ['--no-sandbox'] });
let ok = true;
fs.mkdirSync(DESTINO, { recursive: true });
for (const arquivo of CENAS) {
  const id = arquivo.slice(0, 2);
  const ganchos = [
    ['<script src="../src/shared/drawer.js"></script>', ESPIAO],
    ['  new Phaser.Game({', '  window.__jogo = new Phaser.Game({']
  ];
  const { pagina, erros } = await abrirCenaNarrativa(nav, arquivo, ganchos);
  const t = await pagina.evaluate(() => window.__textos);
  await pagina.close();
  if (erros.length) { console.error(`${arquivo}: erros no navegador:\n  ${erros.join('\n  ')}`); ok = false; }
  const texto = JSON.stringify({ cena: id, arquivo, ...t }, null, 2) + '\n';
  const arq = path.join(DESTINO, `${id}.json`);
  const chaves = Object.keys(t.localize).join(', ') || '—';
  if (exportar) {
    fs.writeFileSync(arq, texto);
    console.log(`${arquivo}: localize ${chaves}; ${Object.keys(t.html).length} textos do HTML`);
  } else if (!fs.existsSync(arq) || fs.readFileSync(arq, 'utf8') !== texto) {
    console.error(`FALHOU: ${path.relative(RAIZ, arq)} não é o texto que a cena tem hoje.`);
    ok = false;
  }
}
await nav.close();
if (!ok) {
  if (!exportar) console.error('Se a cena mudou de propósito, rode com --exportar e commite.');
  process.exit(1);
}
if (!exportar) console.log('OK: os textos das cenas narrativas batem com o jogo.');
