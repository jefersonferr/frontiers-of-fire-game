// GUARDA DO DESENHO. Percorre TODOS os ramos de `desenhar`: cada obra de
// pé, cada canteiro aberto, o Botelho achado, o mapa destapado, o fim de
// jogo. Existe porque um `ix is not defined` no ramo da roça pronta passou
// por toda a bateria anterior: as sondas stubavam o desenho, e o teste de
// fps ligava as obras mas não escutava erro de página.
import { chromium } from '/opt/node22/lib/node_modules/playwright/index.mjs';
import { readFileSync } from 'node:fs';

const ARQ = new URL('../cenas/11-trajeto-curitiba-sao-felipe.html', import.meta.url).pathname;

/** Serve a cena com um gancho de teste, sem tocar no repositorio. */
function montarRota(p, trocas = []) {
  return p.route('**/11-trajeto-curitiba-sao-felipe.html*', r => {
    let html = readFileSync(ARQ, 'utf8');
    for (const [de, para] of trocas) {
      if (!html.includes(de)) throw new Error('troca nao casou: ' + de);
      html = html.split(de).join(para);
    }
    const anc = '      cena = this;';
    html = html.replace(anc, anc + '\n      window.__cena = this;');
    r.fulfill({ body: html, contentType: 'text/html; charset=utf-8' });
  });
}
const b = await chromium.launch();
let falhas = 0;
async function caso(nome, preparar) {
  const ctx = await b.newContext({ viewport: { width: 1400, height: 900 } });
  const p = await ctx.newPage();
  const errs = [];
  p.on('pageerror', e => errs.push(e.message));
  await p.route('**/phaser.min.js', r => r.fulfill({ path: new URL('../vendor/phaser.min.js', import.meta.url).pathname, contentType: 'application/javascript' }));
  await p.route('**/fonts.googleapis.com/**', r => r.fulfill({ body: '', contentType: 'text/css' }));
  await montarRota(p);
  await p.goto('http://127.0.0.1:8123/cenas/11-trajeto-curitiba-sao-felipe.html?lang=pt-BR', { waitUntil: 'domcontentloaded' });
  await p.waitForFunction(() => window.__cena, null, { timeout: 15000 });
  await p.waitForTimeout(700);
  const r = await p.evaluate(prep => {
    const s = window.__cena;
    eval(prep);
    // desenha algumas vezes e deixa o laço rodar sobre esse estado
    try { for (let i = 0; i < 5; i++) s.desenhar(); } catch (e) { return 'ERRO AO DESENHAR: ' + e.message; }
    return 'ok';
  }, preparar);
  await p.waitForTimeout(900);
  const travou = await p.evaluate(() => !!(window.__cena && window.__cena.travou));
  const msg = (r !== 'ok' ? r : '') + (errs.length ? ' | pageerror: ' + errs[0] : '') + (travou ? ' | TRAVOU' : '');
  if (msg) falhas++;
  console.log((msg ? 'FALHOU  ' : 'ok      ') + nome.padEnd(34) + msg);
  await ctx.close();
}
const OBRAS = ['roca','capela','armazem','quartel','ferraria','farinha','monjolo','acude'];
for (const id of OBRAS) {
  await caso('obra de pé: ' + id,
    `s.estradaAte = s.sitio.x; s.feitas['${id}'] = true;
     const l = s.mundoParaTela(s.lugarDaObra['${id}'].x, s.eixoY); s.camX += l.x - 700; s.camY += l.y - 450;`);
}
await caso('as oito de pé', `s.estradaAte = s.sitio.x;
  ['roca','capela','armazem','quartel','ferraria','farinha','monjolo','acude'].forEach(id => s.feitas[id] = true);
  const l = s.mundoParaTela(s.sitio.x + 200, s.eixoY); s.camX += l.x - 700; s.camY += l.y - 450;`);
await caso('canteiros abertos', `s.estradaAte = s.sitio.x;
  s.canteiros = [{ id: 'capela', feito: 10, esforco: 100 }, { id: 'acude', feito: 70, esforco: 100 }];
  const l = s.mundoParaTela(s.sitio.x + 200, s.eixoY); s.camX += l.x - 700; s.camY += l.y - 450;`);
await caso('Botelho achado', `s.descobriuBotelho = true;
  const l = s.mundoParaTela(s.botelho.x, s.botelho.y); s.camX += l.x - 700; s.camY += l.y - 450;
  s.revelar(s.botelho.x, s.botelho.y, 400);`);
await caso('mapa todo destapado', `const c = s.celula;
  for (let i = 0; i < Math.ceil(4200/c); i++) for (let j = 0; j < Math.ceil(1050/c); j++) s.exploradas[i+','+j] = 1;`);
await caso('marca de ordem e caixa', `s.marcaOrdem = { x: s.acampamento.x, y: s.eixoY, em: s.elapsed, tipo: 'trabalho' };
  s.arrasto = { x0: 100, y0: 100, x1: 400, y1: 300, virouCaixa: true };
  s.selecionados = s.todos().map(u => u.id);`);
await caso('fim: vitória', `s.estradaAte = s.sitio.x;
  ['roca','capela','armazem','quartel','ferraria','farinha','monjolo','acude'].forEach(id => s.feitas[id] = true);
  s.conferirFim();`);
await caso('fim: derrota', `s.todos().forEach(u => { u.viva = false; }); s.conferirFim();`);
console.log(falhas ? ('\\n' + falhas + ' CASOS FALHARAM') : '\\ntodos os ramos de desenho passam');
await b.close();
