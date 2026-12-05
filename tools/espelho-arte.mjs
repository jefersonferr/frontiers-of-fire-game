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
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';

const RAIZ = path.resolve(import.meta.dirname, '..');
const MOTOR = path.join(RAIZ, 'motor');
const CENAS = path.join(MOTOR, 'espelho');
const LARGURA = 1600, ALTURA = 900;
/** Abaixo disto é suavização de borda, não erro. */
const LIMIAR = 24;
/** Teto aceito de pixels visivelmente diferentes, em fração do quadro. */
const TETO = 0.002;
/**
 * SEGUNDA MÉTRICA: regiões. O limiar de 24 por canal deixa passar cor
 * errada se a diferença for sutil — e deixou: a primeira cena de
 * vegetação mandava argumentos diferentes para cada motor, o tronco de
 * uma araucária saiu 0x5a4126 num lado e 0x4a3626 no outro (delta 16), e
 * o teste aprovou. Suavização de borda tem um ou dois pixels de largura,
 * então nunca enche uma vizinhança 3x3; cor errada numa área enche. Conta
 * os pixels cuja vizinhança INTEIRA difere acima de um limiar baixo.
 */
const LIMIAR_REGIAO = 6;
const TETO_REGIAO = 0.00005;

const argv = process.argv.slice(2);
const opcao = (nome, padrao) => {
  const i = argv.indexOf(nome);
  if (i < 0) return padrao;
  const v = argv[i + 1];
  argv.splice(i, 2);
  return v;
};
const phaser = opcao('--phaser', path.join(RAIZ, 'vendor', 'phaser.min.js'));
if (!fs.existsSync(phaser)) {
  console.error(`Phaser não encontrado em ${phaser}.\n` +
    'Baixe com: npm pack phaser@3.70.0  e copie dist/phaser.min.js para vendor/');
  process.exit(2);
}

const escolhidas = argv.length ? argv : fs.readdirSync(CENAS)
  .filter(f => f.endsWith('.json')).map(f => f.replace(/\.json$/, '')).sort();

const saida = fs.mkdtempSync(path.join(os.tmpdir(), 'espelho-'));

// ------------------------------------------------- compila uma vez só
console.log('compilando o motor…');
const cpArq = path.join(MOTOR, 'target', 'cp.txt');
execFileSync('mvn', ['-B', '-q', 'compile', 'dependency:build-classpath',
  `-Dmdep.outputFile=${cpArq}`], { cwd: MOTOR, stdio: ['ignore', 'ignore', 'inherit'] });
const classpath = path.join(MOTOR, 'target', 'classes') + path.delimiter +
  fs.readFileSync(cpArq, 'utf8').trim();

const navegador = await chromium.launch({ args: ['--no-sandbox'] });
const resultados = [];

for (const nome of escolhidas) {
  const arq = path.join(CENAS, `${nome}.json`);
  const cena = JSON.parse(fs.readFileSync(arq, 'utf8'));

  // ---------------------------------------------------------- Java
  const pngJava = path.join(saida, `${nome}-java.png`);
  const log = execFileSync('xvfb-run', ['-a', '-s', `-screen 0 ${LARGURA}x${ALTURA}x24`,
    'java', '-cp', classpath, 'fronteiras.motor.Sonda', arq, pngJava],
    { encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] });
  const fps = (log.match(/fps: ([\d.]+)/) || [])[1];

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
  const b64 = f => 'data:image/png;base64,' + fs.readFileSync(f).toString('base64');
  const r = await pagina.evaluate(async ([a, b, limiar, limiarRegiao, w, h]) => {
    const pixels = async src => {
      const img = await new Promise(ok => { const i = new Image(); i.onload = () => ok(i); i.src = src; });
      const c = Object.assign(document.createElement('canvas'), { width: w, height: h });
      const ctx = c.getContext('2d', { willReadFrequently: true });
      ctx.drawImage(img, 0, 0);
      return ctx.getImageData(0, 0, w, h).data;
    };
    const A = await pixels(a), B = await pixels(b);
    const delta = new Uint8Array(w * h);
    let diferentes = 0, fortes = 0, maximo = 0;
    for (let i = 0; i < w * h; i++) {
      const o = i * 4;
      const d = Math.max(Math.abs(A[o] - B[o]), Math.abs(A[o + 1] - B[o + 1]), Math.abs(A[o + 2] - B[o + 2]));
      delta[i] = d;
      if (d > 0) diferentes++;
      if (d > maximo) maximo = d;
      if (d > limiar) fortes++;
    }
    let regiao = 0;
    for (let y = 1; y < h - 1; y++) {
      for (let x = 1; x < w - 1; x++) {
        let cheia = true;
        for (let dy = -1; dy <= 1 && cheia; dy++) {
          for (let dx = -1; dx <= 1; dx++) {
            if (delta[(y + dy) * w + x + dx] <= limiarRegiao) { cheia = false; break; }
          }
        }
        if (cheia) regiao++;
      }
    }
    return { total: w * h, diferentes, fortes, maximo, regiao };
  }, [b64(pngWeb), b64(pngJava), LIMIAR, LIMIAR_REGIAO, LARGURA, ALTURA]);
  await pagina.close();

  const fracao = r.fortes / r.total;
  resultados.push({ nome, fracao, fps, erros, ...r });
}
await navegador.close();

console.log('');
console.log('cena            idênticos   visíveis   regiões    máx   fps');
let falhou = false;
for (const r of resultados) {
  const ok = r.fracao <= TETO && r.regiao / r.total <= TETO_REGIAO && r.erros.length === 0;
  if (!ok) falhou = true;
  console.log(
    `${r.nome.padEnd(15)} ${(100 * (1 - r.diferentes / r.total)).toFixed(2).padStart(7)}%  ` +
    `${(100 * r.fracao).toFixed(3).padStart(7)}%  ${String(r.regiao).padStart(7)}px  ${String(r.maximo).padStart(5)}  ${(r.fps || '?').padStart(5)}` +
    (ok ? '' : '   <- FALHOU'));
  for (const e of r.erros) console.log(`    erro no navegador: ${e}`);
}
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

if (falhou) {
  console.error(`\nFALHOU: acima do teto de ${(100 * TETO).toFixed(1)}% de pixels visivelmente diferentes,` +
    ` ou de ${Math.round(TETO_REGIAO * LARGURA * ALTURA)} px em regiões divergentes.`);
  console.error('Isso é tradução divergente, não suavização. Compare as imagens *-web e *-java.');
  process.exit(1);
}
console.log(`OK: todas dentro do teto de ${(100 * TETO).toFixed(1)}%.`);
