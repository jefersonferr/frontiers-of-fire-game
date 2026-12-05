/**
 * ESPELHO DO CAMPO — o chão e o cenário da batalha, contra o jogo real.
 *
 * O espelho-arte compara funções de desenho soltas. Este compara a TELA
 * DA BATALHA: carrega a cena 06 de verdade no navegador, começa uma
 * partida, posiciona a câmera, esconde tudo menos as duas camadas de fundo
 * (chão e cenário) e compara com o motor Java desenhando a mesma câmera.
 *
 * Faz também a guarda do mapa como dado. O cenário da batalha é exportado
 * do jogo para motor/src/main/resources/mapa-batalha.json (ver Mapa.java);
 * a cada rodada o mapa é exportado de novo e comparado com o commitado.
 * Se o jogo mudou o mapa e o arquivo não acompanhou, FALHA — antes de
 * qualquer pixel.
 *
 *   node tools/espelho-campo.mjs              # confere mapa e pixels
 *   node tools/espelho-campo.mjs --exportar   # regrava o mapa a partir do jogo
 */
import { chromium } from '/opt/node22/lib/node_modules/playwright/index.mjs';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { RAIZ, MOTOR, LARGURA, ALTURA, phaserLocal, compilarMotor, rodarSonda, medir, relatar }
  from './espelho-comum.mjs';

const argv = process.argv.slice(2);
const exportar = argv.includes('--exportar');
phaserLocal(argv);   // a cena cai no vendor/phaser.min.js quando a CDN falha
const ARQ_MAPA = path.join(MOTOR, 'src', 'main', 'resources', 'mapa-batalha.json');

const TIPOS = { '.html': 'text/html', '.js': 'text/javascript', '.mjs': 'text/javascript',
  '.css': 'text/css', '.json': 'application/json', '.webp': 'image/webp',
  '.png': 'image/png', '.svg': 'image/svg+xml', '.mp3': 'audio/mpeg', '.woff2': 'font/woff2' };

/**
 * Ganchos na cena, aplicados no que é servido — o arquivo no disco não
 * muda. Cada um tem de casar exatamente uma vez; se a cena mudar e um
 * gancho deixar de casar, a ferramenta para em vez de medir outra coisa.
 */
const GANCHOS = [
  ['currentGame = new Phaser.Game({', 'window.__jogo = currentGame = new Phaser.Game({'],
  ['  function startBattle(){', '  window.__comecar = () => startBattle();\n  function startBattle(){'],
  ["  let config = { terrain: 'alto_defensavel', side: 'colonial', difficulty: 'medio' };",
   "  let config = { terrain: 'alto_defensavel', side: 'colonial', difficulty: 'medio' };\n" +
   '  window.__config = () => config;']
];

const navegador = await chromium.launch({ args: ['--no-sandbox'] });
const pagina = await navegador.newPage({ viewport: { width: LARGURA, height: ALTURA }, deviceScaleFactor: 1 });
const erros = [];
pagina.on('pageerror', e => erros.push(e.message));
await pagina.route('**/*', async rota => {
  const url = new URL(rota.request().url());
  if (url.host !== 'jogo.local') return rota.abort();   // CDN e fontes: cai no fallback
  const arq = path.join(RAIZ, decodeURIComponent(url.pathname));
  if (!arq.startsWith(RAIZ) || !fs.existsSync(arq)) return rota.fulfill({ status: 404, body: '' });
  let corpo = fs.readFileSync(arq);
  if (arq.endsWith('06-batalha-atalaia.html')) {
    let html = corpo.toString('utf8');
    for (const [de, para] of GANCHOS) {
      const n = html.split(de).length - 1;
      if (n !== 1) { console.error(`gancho casou ${n} vezes: ${de}`); process.exit(2); }
      html = html.replace(de, para);
    }
    corpo = Buffer.from(html, 'utf8');
  }
  return rota.fulfill({ status: 200, body: corpo,
    contentType: TIPOS[path.extname(arq)] || 'application/octet-stream' });
});

await pagina.goto('http://jogo.local/cenas/06-batalha-atalaia.html');
await pagina.waitForFunction(() => typeof window.__comecar === 'function', null, { timeout: 30000 });
await pagina.evaluate(() => window.__comecar());
await pagina.waitForFunction(() => {
  const s = window.__jogo && window.__jogo.scene.scenes[0];
  return s && s.cenario && s.fortBounds && s.camBounds;
}, null, { timeout: 30000 });
await pagina.waitForTimeout(300);

// ------------------------------------------------------------- o mapa
const mapa = await pagina.evaluate(() => {
  const s = window.__jogo.scene.scenes[0];
  const pt = p => ({ x: p.x, y: p.y });
  return {
    terreno: window.__config().terrain,
    fortim: { x: s.fortBounds.x, y: s.fortBounds.y, w: s.fortBounds.w, h: s.fortBounds.h },
    riacho: s.riacho ? s.riacho.map(pt) : null,
    lagoa: s.lagoa ? { x: s.lagoa.x, y: s.lagoa.y, rx: s.lagoa.rx, ry: s.lagoa.ry } : null,
    vaus: (s.vaus || []).map(v => ({ a: pt(v.a), b: pt(v.b), variante: v.variante || 0 })),
    // a ordem importa: a ordenação por profundidade é estável, e itens com
    // a mesma profundidade saem na ordem em que foram semeados
    cenario: s.cenario.filter(o => o.tipo !== 'estrutura' && o.tipo !== 'agua')
      .map(o => ({ tipo: o.tipo, x: o.x, y: o.y, h: o.h, variante: o.variante })),
    camera: { x: s.camRX, y: s.camRY }
  };
});
const texto = JSON.stringify(mapa, null, 1) + '\n';
let mapaOk = true;
if (exportar) {
  fs.writeFileSync(ARQ_MAPA, texto);
  console.log(`mapa exportado: ${path.relative(RAIZ, ARQ_MAPA)} — ${mapa.cenario.length} itens de cenário, ` +
    `${(mapa.riacho || []).length} pontos de rio, ${mapa.vaus.length} vaus`);
} else if (!fs.existsSync(ARQ_MAPA) || fs.readFileSync(ARQ_MAPA, 'utf8') !== texto) {
  mapaOk = false;
  console.error('FALHOU: o mapa que o jogo gera hoje difere do mapa-batalha.json commitado.\n' +
    'Se a mudança no jogo foi de propósito, rode com --exportar e commite o arquivo.');
} else {
  console.log(`mapa confere com o jogo: ${mapa.cenario.length} itens de cenário`);
}

// ------------------------------------------------------- as câmeras
// Pontos de interesse em coordenadas de MUNDO. A câmera é centrada neles e
// passa pelo updateCamera do próprio jogo, que limita e arredonda — e é
// esse valor final que vai para o Java.
// (A partida já começa centrada no fortim, então a câmera inicial É a do
// fortim; um alvo separado para ele repetiria a mesma imagem.)
const rio = mapa.riacho && mapa.riacho[Math.floor(mapa.riacho.length / 2)];
const alvos = [
  ['inicio', null],
  ['aldeia', { x: 420, y: 1000 }],
  ['agua', mapa.lagoa ? { x: mapa.lagoa.x, y: mapa.lagoa.y } : (mapa.vaus[0] || {}).a],
  ['rio', rio],
  // o canto do mapa: a câmera bate no limite e o updateCamera a segura
  ['canto', { x: 3400, y: 2000 }]
];
const saida = fs.mkdtempSync(path.join(os.tmpdir(), 'espelho-campo-'));
console.log('compilando o motor…');
const classpath = compilarMotor();
const resultados = [];

for (const [nome, alvo] of alvos) {
  if (nome !== 'inicio' && !alvo) continue;
  const cam = await pagina.evaluate(alvo => {
    const s = window.__jogo.scene.scenes[0];
    if (alvo) {
      const p = { x: 350 + (alvo.x - alvo.y) * 0.9, y: 90 + (alvo.x + alvo.y) * 0.45 };
      s.camX = p.x - 800;
      s.camY = p.y - 450;
    } else {
      s.camX = s.camRX; s.camY = s.camRY;
    }
    s.pointerActive = false;
    s.updateCamera(0);
    s.pintarCenario();
    // só as duas camadas de fundo
    s.children.list.forEach(o => o.setVisible(o === s.bgGraphics || o === s.cenarioGraphics));
    s.bgGraphics.setPosition(-s.camRX, -s.camRY);
    s.cenarioGraphics.setPosition(-s.camRX, -s.camRY);
    return { x: s.camRX, y: s.camRY };
  }, alvo);
  await pagina.waitForTimeout(250);
  // o canvas é transparente fora do tabuleiro; compõe sobre preto, que é o
  // fundo do lado Java
  const dataUrl = await pagina.evaluate(async () => {
    const c = window.__jogo.canvas;
    const t = Object.assign(document.createElement('canvas'), { width: c.width, height: c.height });
    const ctx = t.getContext('2d');
    ctx.fillStyle = '#000'; ctx.fillRect(0, 0, t.width, t.height);
    ctx.drawImage(c, 0, 0);
    return t.toDataURL('image/png');
  });
  const pngWeb = path.join(saida, `${nome}-web.png`);
  fs.writeFileSync(pngWeb, Buffer.from(dataUrl.split(',')[1], 'base64'));

  const cena = path.join(saida, `${nome}.json`);
  fs.writeFileSync(cena, JSON.stringify([['campo', cam.x, cam.y]]));
  const pngJava = path.join(saida, `${nome}-java.png`);
  const fps = rodarSonda(classpath, cena, pngJava);

  const r = await medir(pagina, pngWeb, pngJava);
  resultados.push({ nome: `${nome} ${cam.x},${cam.y}`.slice(0, 15), fps, erros: [], ...r });
}
await navegador.close();

const passou = relatar(resultados);
if (erros.length) console.log(`\nerros no navegador:\n  ${erros.join('\n  ')}`);
console.log(`\nimagens em ${saida}`);
if (!passou || !mapaOk || erros.length) process.exit(1);
console.log('OK: mapa e campo dentro dos tetos.');
