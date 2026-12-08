/**
 * O DICIONÁRIO DE INGLÊS, tirado do próprio jogo.
 *
 * O jogo guarda o inglês num lugar só, src/i18n/en.js — uma sobreposição
 * por chave sobre o português, que mora nas cenas. O PC usa o MESMO
 * dicionário: esta ferramenta roda o en.js (com o i18n.js de verdade) e
 * grava o que ele registrou em motor/src/main/resources/i18n/en.json.
 * Ninguém traduz duas vezes, e as duas versões não divergem.
 *
 *   node tools/textos-i18n.mjs              # confere com o arquivo
 *   node tools/textos-i18n.mjs --exportar   # regrava
 */
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import { RAIZ } from './espelho-comum.mjs';

const exportar = process.argv.includes('--exportar');
const ARQ = path.join(RAIZ, 'motor', 'src', 'main', 'resources', 'i18n', 'en.json');

// o i18n.js de verdade, num globalThis sem janela; o register dele é o que
// funde o dicionário — e o en.js é rodado como o navegador o roda
const ctx = { console };
ctx.globalThis = ctx;
vm.createContext(ctx);
let registrado = null;
vm.runInContext(fs.readFileSync(path.join(RAIZ, 'src', 'shared', 'i18n.js'), 'utf8'), ctx);
const registrar = ctx.Guarapuava.i18n.register;
ctx.Guarapuava.i18n.register = (loc, dict) => {
  if (loc === 'en') registrado = JSON.parse(JSON.stringify(dict));
  return registrar(loc, dict);
};
vm.runInContext(fs.readFileSync(path.join(RAIZ, 'src', 'i18n', 'en.js'), 'utf8'), ctx);
if (!registrado) { console.error('o en.js não registrou nada'); process.exit(1); }

let folhas = 0;
(function conta(o) { for (const v of Object.values(o)) { if (v && typeof v === 'object') conta(v); else folhas++; } })(registrado);
const texto = JSON.stringify(registrado, null, 1) + '\n';
if (exportar) {
  fs.mkdirSync(path.dirname(ARQ), { recursive: true });
  fs.writeFileSync(ARQ, texto);
  console.log(`dicionário gravado: ${path.relative(RAIZ, ARQ)} (${folhas} textos)`);
} else if (!fs.existsSync(ARQ) || fs.readFileSync(ARQ, 'utf8') !== texto) {
  console.error('FALHOU: o en.json do PC não é o dicionário que o en.js tem hoje.\n' +
    'Rode com --exportar e commite.');
  process.exit(1);
} else {
  console.log(`OK: o dicionário do PC é o do jogo (${folhas} textos).`);
}
