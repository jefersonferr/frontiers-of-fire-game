#!/usr/bin/env node
/* =====================================================================
 * calibrar-abertura — poe as onze pranchas na mesma paleta
 * ---------------------------------------------------------------------
 * REGISTRO DO METODO. A saida ja esta versionada em abertura/; este
 * script existe para a calibracao poder ser refeita ou ajustada, nao
 * para rodar no build. Ele precisa dos PNG originais servidos por HTTP
 * (canvas nao le pixel de file://) — ver a constante ORIGEM.
 *
 * Calibracao de cor das pranchas da abertura, no Chromium.
 *
 * Nao ha ImageMagick, Pillow nem ffmpeg nesta maquina, e o pip nao alcanca
 * a rede. O navegador tem tudo o que falta: decodifica PNG, da acesso aos
 * pixels (canvas) e codifica WebP. Entao a calibracao roda la.
 *
 * O metodo e CASAMENTO DE HISTOGRAMA POR CANAL contra uma referencia
 * comum — a media das CDFs das onze pranchas. Isso alinha tom E desvio de
 * cor de uma vez, que e exatamente "ficar na mesma paleta". A forca e
 * parcial (ALFA), para a cena de mar nao virar a cena de campo: o que se
 * quer e uma familia, nao onze copias da mesma imagem.
 */
import { chromium } from '/opt/node22/lib/node_modules/playwright/index.mjs';
import fs from 'fs';

const ARQ = [
  '00-Abertura.png', '01-Antes da Coroa.png', '02-Rio de Janeiro.png',
  '03-Jesuítas.png', '04-Cartas do Interior.png', '05-Entre duas Coroas.png',
  '06-Carta Régia.png', '07-Afonso Botelho.png', '08-1809.png',
  '09-O Comandante Retorna.png', '10- Mapa da Expedição.png'
];
const ALFA = Number(process.env.ALFA || 0.72);   // forca do casamento
const ALFA_SAT = Number(process.env.ALFA_SAT || 0.6);
const LARG = 1664, ALT = 936;
const QUAL = Number(process.env.QUAL || 0.86);
const SAIDA = process.env.SAIDA || 'calib';
// De onde vem os PNG originais. Canvas nao le pixel de file://, entao eles
// tem de estar num servidor — `npx http-server -p 8124 -c-1 .` na pasta que
// contem cor/.
const ORIGEM = process.env.ORIGEM || 'http://127.0.0.1:8124';

const b = await chromium.launch();
const p = await b.newPage({ viewport: { width: 400, height: 300 } });
// pagina em branco qualquer, na mesma origem dos PNG: e so um lugar para
// o canvas existir
await p.goto(ORIGEM + '/vazio.html');

// ---- passo 1: histogramas e tamanho de cada prancha ----
const stats = [];
for (const arq of ARQ) {
  const s = await p.evaluate(async ({ arq, LARG, ALT, origem }) => {
    const img = new Image();
    img.src = origem + '/cor/' + encodeURIComponent(arq);
    await img.decode();
    const c = document.createElement('canvas');
    c.width = LARG; c.height = ALT;
    const cx = c.getContext('2d', { willReadFrequently: true });
    // COVER: recorta o minimo para todas terem o mesmo enquadramento 16:9.
    // Sem isso o crossfade pula de tamanho entre uma prancha e a seguinte.
    const e = Math.max(LARG / img.naturalWidth, ALT / img.naturalHeight);
    const w = img.naturalWidth * e, h = img.naturalHeight * e;
    cx.drawImage(img, (LARG - w) / 2, (ALT - h) / 2, w, h);
    const d = cx.getImageData(0, 0, LARG, ALT).data;
    const h3 = [new Float64Array(256), new Float64Array(256), new Float64Array(256)];
    let somaSat = 0, n = 0;
    for (let i = 0; i < d.length; i += 4) {
      h3[0][d[i]]++; h3[1][d[i + 1]]++; h3[2][d[i + 2]]++;
      const mx = Math.max(d[i], d[i + 1], d[i + 2]), mn = Math.min(d[i], d[i + 1], d[i + 2]);
      somaSat += mx === 0 ? 0 : (mx - mn) / mx;
      n++;
    }
    return { nat: [img.naturalWidth, img.naturalHeight],
             hist: h3.map(a => Array.from(a)), sat: somaSat / n };
  }, { arq, LARG, ALT, origem: ORIGEM });
  stats.push({ arq, ...s });
  console.log(arq, 'natural', s.nat.join('x'), 'saturacao media', s.sat.toFixed(3));
}

// ---- passo 2: a referencia comum = media das CDFs ----
const cdf = (h) => {
  const t = h.reduce((a, v) => a + v, 0);
  const c = new Float64Array(256);
  let acc = 0;
  for (let i = 0; i < 256; i++) { acc += h[i]; c[i] = acc / t; }
  return c;
};
const cdfs = stats.map(s => s.hist.map(cdf));
const ref = [0, 1, 2].map(ch => {
  const r = new Float64Array(256);
  for (let i = 0; i < 256; i++) {
    r[i] = cdfs.reduce((a, c) => a + c[ch][i], 0) / cdfs.length;
  }
  return r;
});
const satAlvo = stats.reduce((a, s) => a + s.sat, 0) / stats.length;
console.log('\nsaturacao alvo', satAlvo.toFixed(3));

// ---- passo 3: LUT por canal, com forca parcial ----
function lutDe(origem, alvo) {
  const L = new Uint8Array(256);
  let j = 0;
  for (let i = 0; i < 256; i++) {
    while (j < 255 && alvo[j] < origem[i]) j++;
    L[i] = Math.round(i * (1 - ALFA) + j * ALFA);
  }
  return Array.from(L);
}

fs.mkdirSync(SAIDA, { recursive: true });
const relatorio = [];
for (let k = 0; k < stats.length; k++) {
  const s = stats[k];
  const luts = [0, 1, 2].map(ch => lutDe(cdfs[k][ch], ref[ch]));
  // A ESCALA DE SATURACAO SAI DA IMAGEM JA CASADA, nao da original. O
  // casamento de histograma por si mexe na cor: medindo antes dele, a capa
  // (a mais dessaturada das onze) levava um empurrao que ela nao precisava
  // mais e passava do alvo — 0,453 contra 0,415. Medir depois custa uma
  // passada a mais e acerta.
  const satCasada = await p.evaluate(async ({ arq, luts, LARG, ALT, origem }) => {
    const img = new Image();
    img.src = origem + '/cor/' + encodeURIComponent(arq);
    await img.decode();
    const c = document.createElement('canvas');
    c.width = LARG; c.height = ALT;
    const cx = c.getContext('2d', { willReadFrequently: true });
    const e = Math.max(LARG / img.naturalWidth, ALT / img.naturalHeight);
    cx.drawImage(img, (LARG - img.naturalWidth * e) / 2, (ALT - img.naturalHeight * e) / 2,
                 img.naturalWidth * e, img.naturalHeight * e);
    const d = cx.getImageData(0, 0, LARG, ALT).data;
    let soma = 0, n = 0;
    for (let i = 0; i < d.length; i += 4) {
      const R = luts[0][d[i]], G = luts[1][d[i + 1]], B = luts[2][d[i + 2]];
      const mx = Math.max(R, G, B), mn = Math.min(R, G, B);
      soma += mx === 0 ? 0 : (mx - mn) / mx;
      n++;
    }
    return soma / n;
  }, { arq: s.arq, luts, LARG, ALT, origem: ORIGEM });
  const escalaSat = 1 + (satAlvo / satCasada - 1) * ALFA_SAT;
  const r = await p.evaluate(async ({ arq, luts, escalaSat, LARG, ALT, QUAL, origem }) => {
    const img = new Image();
    img.src = origem + '/cor/' + encodeURIComponent(arq);
    await img.decode();
    const c = document.createElement('canvas');
    c.width = LARG; c.height = ALT;
    const cx = c.getContext('2d', { willReadFrequently: true });
    const e = Math.max(LARG / img.naturalWidth, ALT / img.naturalHeight);
    const w = img.naturalWidth * e, h = img.naturalHeight * e;
    cx.drawImage(img, (LARG - w) / 2, (ALT - h) / 2, w, h);
    const id = cx.getImageData(0, 0, LARG, ALT);
    const d = id.data;
    let somaSat = 0, n = 0, sr = 0, sg = 0, sb = 0;
    for (let i = 0; i < d.length; i += 4) {
      let R = luts[0][d[i]], G = luts[1][d[i + 1]], B = luts[2][d[i + 2]];
      // saturacao em torno do proprio cinza: mexe na cor, nao no brilho
      const y = 0.299 * R + 0.587 * G + 0.114 * B;
      R = y + (R - y) * escalaSat; G = y + (G - y) * escalaSat; B = y + (B - y) * escalaSat;
      d[i] = R < 0 ? 0 : R > 255 ? 255 : R;
      d[i + 1] = G < 0 ? 0 : G > 255 ? 255 : G;
      d[i + 2] = B < 0 ? 0 : B > 255 ? 255 : B;
      const mx = Math.max(d[i], d[i+1], d[i+2]), mn = Math.min(d[i], d[i+1], d[i+2]);
      somaSat += mx === 0 ? 0 : (mx - mn) / mx;
      sr += d[i]; sg += d[i+1]; sb += d[i+2]; n++;
    }
    cx.putImageData(id, 0, 0);
    return { url: c.toDataURL('image/webp', QUAL),
             sat: somaSat / n, media: [sr / n, sg / n, sb / n] };
  }, { arq: s.arq, luts, escalaSat, LARG, ALT, QUAL, origem: ORIGEM });

  const dados = Buffer.from(r.url.split(',')[1], 'base64');
  const nome = `slide-${String(k + 1).padStart(2, '0')}.webp`;
  fs.writeFileSync(`${SAIDA}/${nome}`, dados);
  relatorio.push({ nome, de: s.arq, kb: Math.round(dados.length / 1024),
                   satAntes: +s.sat.toFixed(3), satDepois: +r.sat.toFixed(3),
                   media: r.media.map(v => Math.round(v)) });
  console.log(nome, '<-', s.arq, Math.round(dados.length / 1024) + ' KB',
              'sat', s.sat.toFixed(3), '->', r.sat.toFixed(3),
              'media RGB', r.media.map(v => Math.round(v)).join(','));
}
fs.writeFileSync(`${SAIDA}/relatorio.json`, JSON.stringify(relatorio, null, 1));
const total = relatorio.reduce((a, x) => a + x.kb, 0);
console.log('\ntotal', (total / 1024).toFixed(1), 'MB em', relatorio.length, 'pranchas');
await b.close();
