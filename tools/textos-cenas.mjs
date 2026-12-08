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
 * (em português, o idioma de origem) em motor/src/main/resources/cenas/NN.json,
 * com a chave do dicionário de cada texto do HTML.
 *
 * E abre cada cena de novo em inglês (?lang=en) e grava o que ela recebeu
 * traduzido — o localize devolvido e o HTML depois do init — em
 * motor/src/test/resources/cenas-en.json: é contra isso que o
 * IdiomaEspelhoTest confere a tradução que o PC faz sozinho, com o mesmo
 * dicionário (tools/textos-i18n.mjs).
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
  var T = window.__textos = { localize: {}, html: {}, chaves: {}, gaveta: null };
  // o que a cena recebe de volta no idioma corrente (no português, o mesmo objeto)
  var V = window.__traduzidos = { localize: {}, html: {}, gaveta: null };
  var L = I.localize;
  I.localize = function (chave, obj) {
    T.localize[chave] = JSON.parse(JSON.stringify(obj));
    var r = L.apply(I, arguments);
    V.localize[chave] = JSON.parse(JSON.stringify(r));
    return r;
  };
  var N = I.init;
  I.init = function (mapa) {
    Object.keys(mapa).forEach(function (sel) {
      var el = null;
      try { el = document.querySelector(sel); } catch (e) { /* seletor inválido: fica null */ }
      var html = /#html$/.test(mapa[sel]);
      T.html[sel] = el ? (html ? el.innerHTML : el.textContent).replace(/\\s+/g, ' ').trim() : null;
      T.chaves[sel] = mapa[sel];
    });
    var r = N.apply(I, arguments);
    Object.keys(mapa).forEach(function (sel) {
      var el = null;
      try { el = document.querySelector(sel); } catch (e) { /* seletor inválido */ }
      var html = /#html$/.test(mapa[sel]);
      V.html[sel] = el ? (html ? el.innerHTML : el.textContent).replace(/\\s+/g, ' ').trim() : null;
    });
    return r;
  };
  var M = D.montar;
  D.montar = function (opts) {
    T.gaveta = opts && opts.titulo ? opts.titulo.pt : null;
    T.chaveGaveta = opts && opts.titulo ? opts.titulo.chave : null;
    var r = M.apply(D, arguments);
    var g = document.getElementById('gaveta-titulo');
    V.gaveta = g ? g.textContent : null;
    return r;
  };
})();
</script>`;

const CENAS = fs.readdirSync(path.join(RAIZ, 'cenas')).filter(f => /^0[1-5]-.*\.html$/.test(f)).sort();
const nav = await chromium.launch({ args: ['--no-sandbox'] });
let ok = true;
fs.mkdirSync(DESTINO, { recursive: true });
const ingles = {};
for (const arquivo of CENAS) {
  const id = arquivo.slice(0, 2);
  const ganchos = [
    ['<script src="../src/shared/drawer.js"></script>', ESPIAO],
    ['  new Phaser.Game({', '  window.__jogo = new Phaser.Game({']
  ];
  const { pagina, erros } = await abrirCenaNarrativa(nav, arquivo, ganchos);
  const t = await pagina.evaluate(() => window.__textos);
  await pagina.close();
  const en = await abrirCenaNarrativa(nav, arquivo, ganchos, '?lang=en');
  ingles[id] = await en.pagina.evaluate(() => window.__traduzidos);
  await en.pagina.close();
  erros.push(...en.erros);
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
const ARQ_EN = path.join(RAIZ, 'motor', 'src', 'test', 'resources', 'cenas-en.json');
const textoEn = JSON.stringify(ingles, null, 1) + '\n';
if (exportar) {
  fs.mkdirSync(path.dirname(ARQ_EN), { recursive: true });
  fs.writeFileSync(ARQ_EN, textoEn);
  console.log(`em inglês: ${path.relative(RAIZ, ARQ_EN)}`);
} else if (!fs.existsSync(ARQ_EN) || fs.readFileSync(ARQ_EN, 'utf8') !== textoEn) {
  console.error(`FALHOU: ${path.relative(RAIZ, ARQ_EN)} não é o que as cenas mostram em inglês hoje.`);
  ok = false;
}
if (!ok) {
  if (!exportar) console.error('Se a cena mudou de propósito, rode com --exportar e commite.');
  process.exit(1);
}
if (!exportar) console.log('OK: os textos das cenas narrativas batem com o jogo.');
