#!/usr/bin/env node
/* =====================================================================
 * preparar-abertura — as pranchas do autor, SEM MEXER NA COR
 * ---------------------------------------------------------------------
 * REGISTRO DO METODO. A saida ja esta versionada em abertura/; este
 * script existe para poder ser refeita.
 *
 * Houve uma versao anterior deste passo que CALIBRAVA a cor (casamento
 * de histograma entre as pranchas). Ela saiu: o autor entregou a serie
 * ja com a cor que quer, e pediu que ela nao fosse alterada. O que ficou
 * e o minimo necessario para a apresentacao funcionar:
 *
 *   1. RECORTE COVER PARA 1664x936, igual para todas. Sem isso o fade
 *      pularia de enquadramento entre uma prancha e a seguinte.
 *   2. WEBP EM QUALIDADE ALTA (0,90). Sem grade nenhuma, a unica coisa
 *      que ainda pode mexer na cor e o codificador — entao ele entra
 *      folgado. Sao ~30 MB de PNG virando ~4 MB.
 *
 * A medicao de saturacao e media RGB continua no relatorio, agora como
 * LEITURA e nao como alvo: serve para ver o que o autor entregou.
 *
 * Nao ha ImageMagick, Pillow nem ffmpeg nesta maquina, e o pip nao
 * alcanca a rede. Quem decodifica PNG, da acesso aos pixels e codifica
 * WebP e o Chromium. Os PNG originais tem de estar numa pasta servida
 * por HTTP — canvas nao le pixel de file://.
 * ===================================================================== */
import { chromium } from '/opt/node22/lib/node_modules/playwright/index.mjs';
import fs from 'fs';

// A ordem e a do autor, pela numeracao dos arquivos — e ela e
// CRONOLOGICA nesta versao, diferente da anterior.
const ARQ = [
  '0-Abertura.png', '1-Antes da Coroa.png', '2-Jesuítas.png',
  '3-Entre duas Coroas.png', '5-Afonso Botelho.png', '6-Rio de Janeiro.png',
  '7-Cartas do Interior.png', '8-Carta Régia.png',
  '9-O Comandante Retorna.png', '10- Mapa da Expedição.png'
];
const LARG = 1664, ALT = 936;
const QUAL = Number(process.env.QUAL || 0.90);
const SAIDA = process.env.SAIDA || 'prep';
const ORIGEM = process.env.ORIGEM || 'http://127.0.0.1:8124';
const PASTA = process.env.PASTA || 'nova';

const b = await chromium.launch();
const p = await b.newPage({ viewport: { width: 400, height: 300 } });
await p.goto(ORIGEM + '/vazio.html');

fs.mkdirSync(SAIDA, { recursive: true });
const relatorio = [];
for (let k = 0; k < ARQ.length; k++) {
  const r = await p.evaluate(async ({ arq, LARG, ALT, QUAL, origem, pasta }) => {
    const img = new Image();
    img.src = origem + '/' + pasta + '/' + encodeURIComponent(arq);
    await img.decode();
    const c = document.createElement('canvas');
    c.width = LARG; c.height = ALT;
    const cx = c.getContext('2d', { willReadFrequently: true });
    const e = Math.max(LARG / img.naturalWidth, ALT / img.naturalHeight);
    const w = img.naturalWidth * e, h = img.naturalHeight * e;
    cx.drawImage(img, (LARG - w) / 2, (ALT - h) / 2, w, h);
    // LEITURA, nao correcao: nada e escrito de volta no canvas.
    const d = cx.getImageData(0, 0, LARG, ALT).data;
    let sat = 0, sr = 0, sg = 0, sb = 0, n = 0;
    for (let i = 0; i < d.length; i += 4) {
      const mx = Math.max(d[i], d[i+1], d[i+2]), mn = Math.min(d[i], d[i+1], d[i+2]);
      sat += mx === 0 ? 0 : (mx - mn) / mx;
      sr += d[i]; sg += d[i+1]; sb += d[i+2]; n++;
    }
    return { nat: [img.naturalWidth, img.naturalHeight],
             url: c.toDataURL('image/webp', QUAL),
             sat: sat / n, media: [sr / n, sg / n, sb / n] };
  }, { arq: ARQ[k], LARG, ALT, QUAL, origem: ORIGEM, pasta: PASTA });

  const dados = Buffer.from(r.url.split(',')[1], 'base64');
  const nome = `slide-${String(k + 1).padStart(2, '0')}.webp`;
  fs.writeFileSync(`${SAIDA}/${nome}`, dados);
  relatorio.push({ nome, de: ARQ[k], kb: Math.round(dados.length / 1024),
                   sat: +r.sat.toFixed(3), media: r.media.map(v => Math.round(v)) });
  console.log(nome, '<-', ARQ[k], r.nat.join('x'), Math.round(dados.length / 1024) + ' KB',
              'sat', r.sat.toFixed(3), 'media RGB', r.media.map(v => Math.round(v)).join(','));
}
fs.writeFileSync(`${SAIDA}/relatorio.json`, JSON.stringify(relatorio, null, 1));
const sats = relatorio.map(x => x.sat);
console.log('\nsaturacao entregue pelo autor:', Math.min(...sats).toFixed(3), 'a', Math.max(...sats).toFixed(3));
console.log('total', (relatorio.reduce((a, x) => a + x.kb, 0) / 1024).toFixed(1), 'MB em', relatorio.length, 'pranchas');
await b.close();
