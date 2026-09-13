#!/usr/bin/env node
/* =====================================================================
 * verificar-layout — guarda-corpo de LAYOUT
 * ---------------------------------------------------------------------
 * Falha se a folha do jogo colapsar, se a pagina rolar na horizontal, se
 * o palco perder a proporcao 16:9, ou se algum chip do HUD ficar escondido
 * atras da gaveta aberta. Roda contra os tres alvos de build, em nove
 * tamanhos de janela.
 *
 * POR QUE ELE EXISTE
 *
 * A versao 2 do artifact publicado saiu com o jogo inteiro sobreposto num
 * quadrado de ~294px, em qualquer janela — e o teste que existia passou
 * verde, porque media cena, canvas e rota, e nunca a LARGURA.
 *
 * Eram dois defeitos somados:
 *
 *   1. `.tela` tinha `width: min(100%, calc((100dvh - 150px) * 16/9))`.
 *      Num container baixo (um iframe de altura automatica) o calc chega a
 *      zero e a folha ia a 4px.
 *   2. Na versao de pagina unica a folha fica dentro de `#app`, que sem
 *      largura propria herda o shrink-to-fit do body (align-items:
 *      center). O `100%` passou a se referir a ele, cuja largura vem do
 *      conteudo: dependencia circular.
 *
 * Nenhum dos dois aparece lendo o CSS, e os dois aparecem medindo uma
 * largura. Por isso este arquivo.
 *
 * USO
 *
 *     npx http-server -p 8123 -s .          # em outro terminal
 *     node tools/verificar-layout.mjs
 *     node tools/verificar-layout.mjs http://127.0.0.1:8123
 *
 * Precisa de dist/ construido (build-standalone e build-artifact) e do
 * Playwright disponivel. Sai com codigo 1 em qualquer falha.
 * ===================================================================== */
import { readFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { pathToFileURL } from 'node:url';
import { fileURLToPath } from 'node:url';
import { dirname, join, resolve } from 'node:path';

const RAIZ = resolve(dirname(fileURLToPath(import.meta.url)), '..');

/* Resolve o Playwright de onde ele estiver. O `import` de ESM nao honra
 * NODE_PATH nem instalacao global, entao a segunda tentativa passa pela
 * resolucao de CJS, que honra as duas. */
async function carregarChromium() {
  // Um modulo CJS importado por URL entrega a interface em `default`, nao
  // solta no namespace — daí olhar os dois lugares.
  const pegar = (mod) => (mod && mod.chromium) || (mod && mod.default && mod.default.chromium);
  try {
    const m = pegar(await import('playwright'));
    if (m) return m;
  } catch (e) { /* tenta a resolucao de CJS abaixo */ }
  try {
    const req = createRequire(import.meta.url);
    const m = pegar(await import(pathToFileURL(req.resolve('playwright')).href));
    if (m) return m;
  } catch (e) { /* cai no aviso */ }
  console.error('Playwright nao encontrado (ou sem `chromium`). Instale com:');
  console.error('  npm i -D playwright');
  console.error('Ou aponte NODE_PATH para uma instalacao global.');
  process.exit(2);
}
const chromium = await carregarChromium();
const BASE = (process.argv[2] || 'http://127.0.0.1:8123').replace(/\/$/, '');
// O CDN pode estar bloqueado no ambiente de teste; a copia local do MESMO
// Phaser 3.70.0 atende a requisicao, entao o teste mede layout de verdade
// em vez de falhar por rede.
const phaser = readFileSync(join(RAIZ, 'vendor/phaser.min.js'), 'utf8');

const ALVOS = [
  ['cenas/06-batalha-atalaia.html', 'cena multi-arquivo'],
  ['cenas/01-roca-esperanca.html', 'cena narrativa'],
  ['dist/06-batalha-atalaia.html', 'dist cena isolada'],
  ['dist/frontiers-of-fire.html#/cena/06', 'dist pagina unica (batalha)'],
  ['dist/frontiers-of-fire.html#/cena/01', 'dist pagina unica (narrativa)']
];
const TAMANHOS = [[1920,1080],[1818,880],[1600,900],[1366,768],[1280,720],[1024,600],[768,1024],[420,900],[360,640]];

const b = await chromium.launch();
let falhas = [];
for (const [caminho, rot] of ALVOS){
  for (const [w,h] of TAMANHOS){
    const p = await b.newPage({ viewport:{width:w,height:h} });
    await p.route('**/phaser.min.js', r => r.fulfill({status:200,contentType:'application/javascript',body:phaser}));
    await p.goto(BASE + '/' + caminho, { waitUntil:'domcontentloaded' });
    await p.waitForTimeout(700);
    const m = await p.evaluate(() => {
      const t = document.querySelector('.tela');
      const pa = document.querySelector('.palco');
      if (!t || !pa) return { erro: 'sem .tela ou .palco' };
      const rt = t.getBoundingClientRect(), rp = pa.getBoundingClientRect();
      // so chips de fato visiveis: display:none entrega rect zerado
      const hud = [...document.querySelectorAll('.hud-bar:not(.hidden) .hud-chip')]
        .filter(e => e.getBoundingClientRect().width > 0);
      const g = document.getElementById('gaveta');
      const rg = g ? g.getBoundingClientRect() : null;
      return {
        folha: Math.round(rt.width),
        palco: [Math.round(rp.width), Math.round(rp.height)],
        proporcao: +(rp.width / rp.height).toFixed(3),
        scrollHoriz: document.documentElement.scrollWidth > window.innerWidth + 1,
        // Nenhum chip do HUD pode ficar sob a gaveta aberta.
        //
        // O teste era so HORIZONTAL — "a direita do chip passou da esquerda
        // da gaveta" — e bastava enquanto a resposta no telefone era sumir
        // com o HUD inteiro. Deixou de bastar quando a gaveta passou a
        // comecar ABAIXO do HUD: a gaveta ocupa a largura toda, entao todo
        // chip falha no teste horizontal mesmo estando acima dela, visivel.
        // Interseccao de retangulos de verdade: mais exigente, e continua
        // pegando o caso original de chip escondido atras da gaveta.
        chipsSobGaveta: rg && !g.getAttribute('data-minimizada')
          ? hud.filter(e => {
              const r = e.getBoundingClientRect();
              return !(r.right <= rg.left + 2 || rg.right <= r.left + 2 ||
                       r.bottom <= rg.top + 2 || rg.bottom <= r.top + 2);
            }).length : 0,
        gavetaCabe: rg ? rg.width <= rp.width + 1 : true
      };
    });
    const esperado = Math.min(w - 32, 1800);
    const problemas = [];
    if (m.erro) problemas.push(m.erro);
    else {
      // a folha tem de usar boa parte da largura disponivel, ou ser
      // limitada pela altura — nunca colapsar para largura de conteudo
      if (m.folha < Math.min(esperado, 340)) problemas.push(`folha colapsada: ${m.folha}px numa janela de ${w}px`);
      if (m.scrollHoriz) problemas.push('pagina rola na horizontal');
      if (Math.abs(m.proporcao - 16/9) > 0.02) problemas.push(`palco fora de 16:9: ${m.proporcao}`);
      if (m.chipsSobGaveta > 0) problemas.push(`${m.chipsSobGaveta} chip(s) do HUD sob a gaveta`);
      if (!m.gavetaCabe) problemas.push('gaveta mais larga que o palco');
    }
    const status = problemas.length ? 'FALHA' : 'ok';
    if (problemas.length) falhas.push(`${rot} ${w}x${h}: ${problemas.join('; ')}`);
    console.log(`  ${status.padEnd(6)} ${rot.padEnd(30)} ${String(w+'x'+h).padEnd(10)} folha=${m.folha||'?'} palco=${(m.palco||[]).join('x')}`);
    await p.close();
  }
}
await b.close();
console.log('');
if (falhas.length){ console.log('FALHAS:'); falhas.forEach(f => console.log('  - ' + f)); process.exit(1); }
console.log(`Layout ok em ${ALVOS.length} alvos x ${TAMANHOS.length} tamanhos.`);
