/**
 * ESPELHO DA ARTE — compara o desenho do navegador com o do motor Java.
 *
 * O port do art.js para a libGDX é uma tradução linha a linha, e tradução
 * silenciosa é onde o erro mora: uma coordenada trocada não quebra a
 * compilação, só muda o desenho — e ninguém percebe até o jogador ver. O
 * EspelhamentoTest já faz esse papel para os NÚMEROS da batalha, lendo o
 * JS e falhando quando as constantes divergem. Isto faz o mesmo para os
 * PIXELS.
 *
 * Cada arquivo em motor/espelho/*.json é uma cena: uma lista de comandos
 * [nome, ...argumentos] que os DOIS motores executam. Nome de método do
 * Graphics vai para o Graphics; o resto é função do art.js e recebe `g`
 * primeiro. Cores vão como "0x8fa9c4".
 *
 * Serrilhado de borda difere por construção (o canvas do Phaser e o MSAA
 * do OpenGL não suavizam igual), então o número que importa é o de pixels
 * com delta acima do limiar: esses são erro de tradução, não suavização.
 *
 *   node tools/espelho-arte.mjs                 # todas as cenas
 *   node tools/espelho-arte.mjs vegetacao       # só uma
 *
 * Precisa do Phaser local, porque o build usa CDN e nem toda máquina
 * alcança a CDN:  npm pack phaser@3.70.0, e copie dist/phaser.min.js do
 * pacote para vendor/phaser.min.js (ou passe --phaser <caminho>).
 */
import { chromium } from '/opt/node22/lib/node_modules/playwright/index.mjs';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { RAIZ, MOTOR, LARGURA, ALTURA, phaserLocal, compilarMotor, rodarSonda, medir, relatar }
  from './espelho-comum.mjs';

const CENAS = path.join(MOTOR, 'espelho');
const argv = process.argv.slice(2);
const phaser = phaserLocal(argv);

const escolhidas = argv.length ? argv : fs.readdirSync(CENAS)
  .filter(f => f.endsWith('.json')).map(f => f.replace(/\.json$/, '')).sort();

const saida = fs.mkdtempSync(path.join(os.tmpdir(), 'espelho-'));

console.log('compilando o motor…');
const classpath = compilarMotor();

const navegador = await chromium.launch({ args: ['--no-sandbox'] });
const resultados = [];

for (const nome of escolhidas) {
  const arq = path.join(CENAS, `${nome}.json`);
  const cena = JSON.parse(fs.readFileSync(arq, 'utf8'));

  // ---------------------------------------------------------- Java
  const pngJava = path.join(saida, `${nome}-java.png`);
  const fps = rodarSonda(classpath, arq, pngJava);

  // ------------------------------------------------------ navegador
  const pagina = await navegador.newPage({
    viewport: { width: LARGURA, height: ALTURA }, deviceScaleFactor: 1
  });
  const erros = [];
  pagina.on('pageerror', e => erros.push(e.message));
  await pagina.setContent('<body style="margin:0;overflow:hidden;background:#000"></body>');
  await pagina.addScriptTag({ path: phaser });
  await pagina.addScriptTag({ path: path.join(RAIZ, 'src', 'shared', 'art.js') });
  await pagina.evaluate(([cena, w, h]) => new Promise(ok => {
    // recursiva: cores também vêm dentro de opts e de listas
    const cor = v => (typeof v === 'string' && v.startsWith('0x')) ? parseInt(v, 16)
      : Array.isArray(v) ? v.map(cor)
      : (v && typeof v === 'object') ? Object.fromEntries(Object.entries(v).map(([k, x]) => [k, cor(x)]))
      : v;
    new Phaser.Game({
      type: Phaser.CANVAS, width: w, height: h, parent: document.body,
      backgroundColor: '#000000',
      scene: { create() {
        const g = this.add.graphics();
        const A = window.Guarapuava.art;
        for (const [metodo, ...brutos] of cena) {
          const args = brutos.map(cor);
          if (typeof g[metodo] === 'function') g[metodo](...args);
          else if (typeof A[metodo] === 'function') A[metodo](g, ...args);
          else throw new Error(`nem Graphics nem art têm ${metodo}`);
        }
        ok();
      } }
    });
  }), [cena, LARGURA, ALTURA]);
  await pagina.waitForTimeout(300);
  const pngWeb = path.join(saida, `${nome}-web.png`);
  await pagina.screenshot({ path: pngWeb });

  // ------------------------------------------------------ diferença
  const r = await medir(pagina, pngWeb, pngJava);
  await pagina.close();

  resultados.push({ nome, fps, erros, ...r });
}
await navegador.close();

const passou = relatar(resultados);
console.log(`\nimagens em ${saida}`);

// ------------------------------------------------------------ cobertura
// O progresso do port medido, não declarado: quais funções exportadas
// pelo art.js já têm tradução na Arte.java, e quais delas aparecem em
// alguma cena do espelho. Traduzida sem cena é tradução sem verificação.
const artJs = fs.readFileSync(path.join(RAIZ, 'src', 'shared', 'art.js'), 'utf8');
const exportadas = [...artJs.slice(artJs.indexOf('NS.art = {')).matchAll(/^\s*(draw\w+):/gm)].map(m => m[1]);
const arteJava = fs.readFileSync(path.join(MOTOR, 'src', 'main', 'java', 'fronteiras', 'motor', 'Arte.java'), 'utf8');
const traduzidas = new Set([...arteJava.matchAll(/public static \w+ (draw\w+)\(/g)].map(m => m[1]));
const emCena = new Set(fs.readdirSync(CENAS).filter(f => f.endsWith('.json'))
  .flatMap(f => JSON.parse(fs.readFileSync(path.join(CENAS, f), 'utf8')).map(c => c[0])));
const feitas = exportadas.filter(n => traduzidas.has(n));
const semCena = feitas.filter(n => !emCena.has(n));
console.log(`\ncobertura: ${feitas.length} de ${exportadas.length} funções do art.js traduzidas`);
if (semCena.length) console.log(`  traduzidas SEM cena no espelho: ${semCena.join(', ')}`);
const faltam = exportadas.filter(n => !traduzidas.has(n));
if (faltam.length) console.log(`  faltam: ${faltam.join(', ')}`);

if (!passou) process.exit(1);
console.log('OK: todas as cenas dentro dos tetos.');
