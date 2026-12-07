/**
 * ESPELHO DAS CENAS NARRATIVAS — o cenário de cada cena, em pixels.
 *
 * Abre a cena de verdade no Chromium, faz o que o jogador faria para
 * chegar ao quadro (escolher o lado na 05, trocar a leitura na 03 e na 04), põe o laço do Phaser para
 * dormir e anda UM passo no instante T — as nuvens e o balanço das figuras
 * dependem do tempo. O canvas sai sobre um fundo fixo. O motor desenha o
 * mesmo quadro pela Sonda, com a câmera da cena (zoom de 16/9 e o
 * centerOn, que desloca 0,222 px em y), e a régua é a dos outros espelhos.
 *
 *   node tools/espelho-cenas.mjs
 */
import { chromium } from './pw.mjs';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { phaserLocal, compilarMotor, rodarSonda, medir, relatar, abrirCenaNarrativa } from './espelho-comum.mjs';

const argv = process.argv.slice(2);
phaserLocal(argv);
const FUNDO = '0x202020';
const Z = 16 / 9;

// [nome, arquivo, ganchos, botão a clicar (ou null), T, comando da Sonda]
const GANCHO = [['  new Phaser.Game({', '  window.__jogo = new Phaser.Game({']];
const CENAS = [
  ['05-vazio', '05-com-quem-se-alinhar.html', GANCHO, null, 1000, ['mirante', '-', 1000]],
  ['05-colonial', '05-com-quem-se-alinhar.html', GANCHO, '[data-side="colonial"]', 4321, ['mirante', 'colonial', 4321]],
  ['05-kaingang', '05-com-quem-se-alinhar.html', GANCHO, '[data-side="kaingang"]', 61234, ['mirante', 'kaingang', 61234]],
  // a cena 04 abre na leitura colonial; a Kaingang pelo botão da lente
  ['04-colonial', '04-onde-ficar.html', GANCHO, null, 2500, ['mirante04', 'colonial', 2500]],
  ['04-kaingang', '04-onde-ficar.html', GANCHO, '#btn-kaingang', 33333, ['mirante04', 'kaingang', 33333]],
  ['03-colonial', '03-ordem-do-padre.html', GANCHO, null, 1777, ['abarracamento', 'colonial', 1777]],
  ['03-kaingang', '03-ordem-do-padre.html', GANCHO, '#btn-kaingang', 45678, ['abarracamento', 'kaingang', 45678]],
  // 01 e 02: os rótulos "×N" são texto do Phaser numa fonte do sistema — a
  // captura os esconde, e o motor os escreve à parte com as fontes do jogo
  ['01-cedo', '01-roca-esperanca.html', GANCHO, null, 1500, ['roca', '-', 1500]],
  ['01-tarde', '01-roca-esperanca.html', GANCHO, null, 38765, ['roca', '-', 38765]],
  ['02-cedo', '02-primeiro-encontro.html', GANCHO, null, 2200, ['fortim02', '-', 2200]],
  ['02-tarde', '02-primeiro-encontro.html', GANCHO, null, 27654, ['fortim02', '-', 27654]]
];

const saida = fs.mkdtempSync(path.join(os.tmpdir(), 'espelho-cenas-'));
console.log('compilando o motor…');
const classpath = compilarMotor();
const nav = await chromium.launch({ args: ['--no-sandbox'] });
const resultados = [];
for (const [nome, arquivo, ganchos, botao, T, cmd] of CENAS) {
  const { pagina, erros } = await abrirCenaNarrativa(nav, arquivo, ganchos);
  if (botao) await pagina.click(botao);
  const b64 = await pagina.evaluate(({ T, FUNDO }) => {
    const jogo = window.__jogo;
    jogo.loop.sleep();
    jogo.scene.scenes[0].children.list.filter(o => o.type === 'Text').forEach(o => o.setVisible(false));
    jogo.step(T, 16.667);
    const c = jogo.canvas;
    const o = Object.assign(document.createElement('canvas'), { width: c.width, height: c.height });
    const x = o.getContext('2d');
    x.fillStyle = '#' + FUNDO.slice(2);
    x.fillRect(0, 0, o.width, o.height);
    x.drawImage(c, 0, 0);
    return o.toDataURL('image/png');
  }, { T, FUNDO });
  const pngWeb = path.join(saida, `${nome}-web.png`);
  fs.writeFileSync(pngWeb, Buffer.from(b64.split(',')[1], 'base64'));

  const json = path.join(saida, `${nome}.json`);
  // save/restore: a transformação do Pincel persiste entre quadros, e a
  // Sonda desenha três — sem isto o zoom se aplicava três vezes
  fs.writeFileSync(json, JSON.stringify([
    ['fillStyle', FUNDO, 1], ['fillRect', 0, 0, 1600, 900],
    ['save'], ['translateCanvas', 0, 450 - 253 * Z], ['scaleCanvas', Z, Z], cmd, ['restore']]));
  const pngJava = path.join(saida, `${nome}-java.png`);
  rodarSonda(classpath, json, pngJava);
  resultados.push({ nome, ...(await medir(pagina, pngWeb, pngJava)), erros });
  await pagina.close();
}
await nav.close();
console.log(`(quadros em ${saida})`);
if (!relatar(resultados)) process.exit(1);
