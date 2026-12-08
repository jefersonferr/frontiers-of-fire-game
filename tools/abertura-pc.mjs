/**
 * ABERTURA PARA O PC — as pranchas do autor no formato que o libGDX lê.
 *
 * O libGDX não decodifica WebP. Este passo decodifica as dez pranchas de
 * abertura/ no Chromium e grava, em motor/src/main/resources/abertura/:
 *
 *   slide-NN.jpg   a prancha, no tamanho dela (1664x936), JPEG 0,95 — a
 *                  cor não é mexida (o autor pediu), só o codificador muda
 *   fundo-NN.jpg   o fundo desfocado atrás da moldura, já com o filtro que
 *                  a abertura web aplica por CSS: blur(26px) saturate(0.7)
 *                  brightness(0.55); em meia resolução, porque desfocado
 *                  não perde nada
 *
 * E copia a trilha (som/abertura.mp3) e a música do jogo (som/jogo.mp3).
 * A saída é versionada; isto existe para poder ser refeita.
 *
 *   node tools/abertura-pc.mjs
 */
import { chromium } from './pw.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { RAIZ } from './espelho-comum.mjs';

const ORIGEM = path.join(RAIZ, 'abertura');
const DESTINO = path.join(RAIZ, 'motor', 'src', 'main', 'resources', 'abertura');
fs.mkdirSync(DESTINO, { recursive: true });

const nav = await chromium.launch({ args: ['--no-sandbox'] });
const pagina = await nav.newPage();
await pagina.setContent('<canvas id=c></canvas>');
for (let i = 1; i <= 10; i++) {
  const nn = String(i).padStart(2, '0');
  const b64 = fs.readFileSync(path.join(ORIGEM, `slide-${nn}.webp`)).toString('base64');
  const r = await pagina.evaluate(async (b64) => {
    const img = new Image();
    await new Promise((ok, erro) => { img.onload = ok; img.onerror = erro; img.src = 'data:image/webp;base64,' + b64; });
    const c = document.getElementById('c');
    c.width = img.naturalWidth; c.height = img.naturalHeight;
    const g = c.getContext('2d');
    g.drawImage(img, 0, 0);
    const slide = c.toDataURL('image/jpeg', 0.95);
    // o fundo: desfoca na resolução cheia e só então reduz à metade
    const f = document.createElement('canvas');
    f.width = img.naturalWidth; f.height = img.naturalHeight;
    const fg = f.getContext('2d');
    fg.filter = 'blur(26px) saturate(0.7) brightness(0.55)';
    fg.drawImage(img, 0, 0);
    const m = document.createElement('canvas');
    m.width = Math.round(f.width / 2); m.height = Math.round(f.height / 2);
    m.getContext('2d').drawImage(f, 0, 0, m.width, m.height);
    return { slide, fundo: m.toDataURL('image/jpeg', 0.9), w: img.naturalWidth, h: img.naturalHeight };
  }, b64);
  const grava = (nome, dataUrl) => fs.writeFileSync(path.join(DESTINO, nome),
    Buffer.from(dataUrl.split(',')[1], 'base64'));
  grava(`slide-${nn}.jpg`, r.slide);
  grava(`fundo-${nn}.jpg`, r.fundo);
  console.log(`slide-${nn}: ${r.w}x${r.h}`);
}
await nav.close();
for (const s of ['abertura.mp3', 'jogo.mp3']) {
  fs.copyFileSync(path.join(RAIZ, 'som', s), path.join(DESTINO, s));
}
const total = fs.readdirSync(DESTINO).reduce((a, f) => a + fs.statSync(path.join(DESTINO, f)).size, 0);
console.log(`gravado em ${path.relative(RAIZ, DESTINO)}: ${(total / 1e6).toFixed(1)} MB`);
