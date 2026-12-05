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
 * Desenha a mesma cena nos dois motores, com as mesmas coordenadas, e
 * mede a diferença. Serrilhado de borda difere por construção (o canvas
 * do Phaser e o MSAA do OpenGL não suavizam igual), então o número que
 * importa é o de pixels com delta acima do limiar: esses são erro de
 * tradução, não de suavização.
 *
 *   node tools/espelho-arte.mjs
 *
 * Precisa do Phaser local, porque o build usa CDN e nem toda máquina
 * alcança a CDN:  npm pack phaser@3.70.0  e aponte --phaser para o
 * dist/phaser.min.js de dentro do pacote.
 */
import { chromium } from '/opt/node22/lib/node_modules/playwright/index.mjs';
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';

const RAIZ = path.resolve(import.meta.dirname, '..');
const LARGURA = 1600, ALTURA = 900;
/** Abaixo disto é suavização de borda, não erro. */
const LIMIAR = 24;
/** Teto aceito de pixels visivelmente diferentes, em fração do quadro. */
const TETO = 0.002;

const arg = (nome, padrao) => {
  const i = process.argv.indexOf(nome);
  return i > 0 ? process.argv[i + 1] : padrao;
};

const saida = fs.mkdtempSync(path.join(os.tmpdir(), 'espelho-'));
const phaser = arg('--phaser', path.join(RAIZ, 'vendor', 'phaser.min.js'));
if (!fs.existsSync(phaser)) {
  console.error(`Phaser não encontrado em ${phaser}.\nBaixe com: npm pack phaser@3.70.0  (e use --phaser <caminho>)`);
  process.exit(2);
}

/**
 * A CENA, em uma definição só. Os dois lados têm de desenhar exatamente
 * isto — se a cena divergir, a comparação não mede nada.
 */
const CENA = [
  ['fillStyle', 0x8fa9c4, 1], ['fillRect', 0, 0, 1600, 360],
  ['fillStyle', 0x6b8b4f, 1], ['fillRect', 0, 360, 1600, 540],
  ['fillStyle', 0x5d7b45, 1], ['fillEllipse', 800, 520, 1500, 240],
  ['drawCapela', 300, 560, 0.6],
  ['drawCapela', 760, 640, 1.0],
  ['drawCapela', 1280, 760, 1.8]
];

// ---------------------------------------------------------------- Java
console.log('motor Java…');
const pngJava = path.join(saida, 'java.png');
execFileSync('xvfb-run', ['-a', '-s', `-screen 0 ${LARGURA}x${ALTURA}x24`,
  'mvn', '-B', '-q', 'compile', 'exec:java',
  '-Dexec.mainClass=fronteiras.motor.Sonda', `-Dexec.args=${pngJava}`],
  { cwd: path.join(RAIZ, 'motor'), stdio: ['ignore', 'inherit', 'inherit'] });

// ------------------------------------------------------------ navegador
console.log('motor do navegador…');
const navegador = await chromium.launch({ args: ['--no-sandbox'] });
const pagina = await navegador.newPage({
  viewport: { width: LARGURA, height: ALTURA }, deviceScaleFactor: 1
});
await pagina.setContent('<body style="margin:0;overflow:hidden"></body>');
await pagina.addScriptTag({ path: phaser });
await pagina.addScriptTag({ path: path.join(RAIZ, 'src', 'shared', 'art.js') });
await pagina.evaluate(([cena, w, h]) => new Promise(ok => {
  new Phaser.Game({
    type: Phaser.CANVAS, width: w, height: h, parent: document.body,
    scene: { create() {
      const g = this.add.graphics();
      const A = window.Guarapuava.art;
      for (const [metodo, ...args] of cena) {
        (g[metodo] ? g : A)[metodo](...(g[metodo] ? args : [g, ...args]));
      }
      ok();
    } }
  });
}), [CENA, LARGURA, ALTURA]);
await pagina.waitForTimeout(400);
const pngWeb = path.join(saida, 'web.png');
await pagina.screenshot({ path: pngWeb });

// ------------------------------------------------------------ diferença
const emB64 = f => 'data:image/png;base64,' + fs.readFileSync(f).toString('base64');
const r = await pagina.evaluate(async ([a, b, limiar, w, h]) => {
  const carregar = src => new Promise(ok => {
    const i = new Image(); i.onload = () => ok(i); i.src = src;
  });
  const pixels = async src => {
    const img = await carregar(src);
    const c = Object.assign(document.createElement('canvas'), { width: w, height: h });
    const ctx = c.getContext('2d', { willReadFrequently: true });
    ctx.drawImage(img, 0, 0);
    return ctx.getImageData(0, 0, w, h).data;
  };
  const A = await pixels(a), B = await pixels(b);
  let diferentes = 0, fortes = 0, soma = 0, maximo = 0;
  for (let i = 0; i < w * h; i++) {
    const o = i * 4;
    const d = Math.max(Math.abs(A[o] - B[o]), Math.abs(A[o+1] - B[o+1]), Math.abs(A[o+2] - B[o+2]));
    if (d > 0) { diferentes++; soma += d; if (d > maximo) maximo = d; }
    if (d > limiar) fortes++;
  }
  return { total: w * h, diferentes, fortes, medio: diferentes ? soma / diferentes : 0, maximo };
}, [emB64(pngWeb), emB64(pngJava), LIMIAR, LARGURA, ALTURA]);
await navegador.close();

const fracao = r.fortes / r.total;
console.log(`\npixels ............... ${r.total}`);
console.log(`diferentes ........... ${r.diferentes} (${(100 * r.diferentes / r.total).toFixed(2)}%)`);
console.log(`delta > ${LIMIAR} ........... ${r.fortes} (${(100 * fracao).toFixed(3)}%)`);
console.log(`delta médio .......... ${r.medio.toFixed(1)} / 255`);
console.log(`delta máximo ......... ${r.maximo}`);
console.log(`imagens em ........... ${saida}`);

if (fracao > TETO) {
  console.error(`\nFALHOU: ${(100 * fracao).toFixed(3)}% acima do teto de ${(100 * TETO).toFixed(1)}%.`);
  console.error('Isso é tradução divergente, não suavização. Compare as duas imagens acima.');
  process.exit(1);
}
console.log(`\nOK: dentro do teto de ${(100 * TETO).toFixed(1)}%.`);
