#!/usr/bin/env node
/* =====================================================================
 * build-standalone — gera uma versão autocontida de cada cena em dist/
 * ---------------------------------------------------------------------
 * O README do projeto deixava uma pergunta aberta: as cenas continuam
 * sendo publicadas como HTML autocontido (cada uma um artifact isolado,
 * que era o que o fluxo de chat exigia), ou o projeto migra para uma
 * estrutura com bundler?
 *
 * A resposta deste script é "as duas coisas, sem bundler":
 *
 *   - cenas/  é a versão de desenvolvimento. Referencia src/shared/ e
 *     src/i18n/ por <link> e <script src>, abre direto no navegador por
 *     http:// ou file://, sem build, e tem UMA fonte de verdade para a
 *     arte, o CSS e a tradução.
 *   - dist/   é a versão para publicar isoladamente. Este script embute
 *     tudo num arquivo só, para a cena voltar a ser um artifact que roda
 *     sem nenhuma dependência local.
 *
 * Ou seja: ninguém mais mantém sprite colado em cinco arquivos, e a cena
 * continua publicável sozinha. Rode antes de publicar:
 *
 *     node tools/build-standalone.mjs
 *
 * Duas coisas mudam de propósito no arquivo gerado:
 *
 *   - O Phaser volta a ser só CDN. O fallback local aponta para
 *     ../vendor/, que não existe ao lado de um artifact publicado.
 *   - O link "Índice das cenas" sai. Um arquivo autocontido não tem um
 *     índice ao lado dele; o seletor de idioma fica.
 * ===================================================================== */
import { readFile, writeFile, mkdir, readdir, copyFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, join, resolve } from 'node:path';

const AQUI = dirname(fileURLToPath(import.meta.url));
const RAIZ = resolve(AQUI, '..');
const CENAS = join(RAIZ, 'cenas');
const DIST = join(RAIZ, 'dist');

const CDN_PHASER = '<script src="https://cdnjs.cloudflare.com/ajax/libs/phaser/3.70.0/phaser.min.js"></script>';

/** Escapa `</script>` dentro de código embutido, senão o parser fecha a tag cedo. */
function protegeScript(js) {
  return js.replace(/<\/script>/gi, '<\\/script>');
}

async function ler(rel) {
  return readFile(join(RAIZ, rel), 'utf8');
}

async function construir(arquivo) {
  let html = await readFile(join(CENAS, arquivo), 'utf8');
  const trocas = [];

  // --- 1. CSS compartilhado, embutido ---
  const linkCss = /<!--[^>]*?-->\s*<link rel="stylesheet" href="\.\.\/src\/shared\/ui\.css">/;
  const css = await ler('src/shared/ui.css');
  if (linkCss.test(html)) {
    html = html.replace(linkCss, '<style>\n/* src/shared/ui.css, embutido por tools/build-standalone.mjs */\n' + css + '\n</style>');
    trocas.push('ui.css embutido');
  } else if (html.includes('src/shared/ui.css')) {
    html = html.replace(/<link rel="stylesheet" href="\.\.\/src\/shared\/ui\.css">/,
      '<style>\n' + css + '\n</style>');
    trocas.push('ui.css embutido (sem comentário)');
  }

  // --- 2. Módulos JS, embutidos na mesma ordem em que eram carregados ---
  const modulos = [
    ['../src/shared/i18n.js', 'src/shared/i18n.js'],
    ['../src/shared/state.js', 'src/shared/state.js'],
    ['../src/i18n/en.js', 'src/i18n/en.js'],
    ['../src/shared/art.js', 'src/shared/art.js'],
    ['../src/shared/drawer.js', 'src/shared/drawer.js'],
    ['../src/shared/trilha.js', 'src/shared/trilha.js']
  ];
  for (const [href, rel] of modulos) {
    const tag = `<script src="${href}"></script>`;
    if (!html.includes(tag)) continue;
    const js = await ler(rel);
    html = html.replace(tag,
      `<script>\n/* ${rel}, embutido por tools/build-standalone.mjs */\n${protegeScript(js)}\n</script>`);
    trocas.push(`${rel} embutido`);
  }

  // --- 3. Phaser volta a ser só CDN ---
  const fallback = /\n<!--[\s\S]*?-->\n<script>window\.Phaser\|\|document\.write\([^)]*\);<\/script>/;
  if (fallback.test(html)) {
    html = html.replace(fallback, '');
    trocas.push('fallback local do Phaser removido');
  }
  if (!html.includes(CDN_PHASER)) {
    throw new Error(`${arquivo}: nao encontrei a tag de CDN do Phaser`);
  }

  // --- 4. O link para o índice sai; o seletor de idioma fica ---
  const nav = /\s*<a class="nav-hub" id="t-nav-hub" href="\.\.\/index\.html">[^<]*<\/a>/;
  if (nav.test(html)) {
    html = html.replace(nav, '');
    trocas.push('link do índice removido');
  }
  // e o bind de tradução desse link, que agora não tem alvo
  html = html.replace(/\n\s*'#t-nav-hub': 'ui\.voltarIndice',/, '');

  // --- 5. Nota de procedência no topo ---
  html = html.replace('<head>',
    '<head>\n<!-- Gerado por tools/build-standalone.mjs a partir de cenas/' + arquivo +
    '.\n     NAO EDITE ESTE ARQUIVO: edite a cena e os modulos em src/, e rode o\n' +
    '     script de novo. -->');

  // --- 6. Sanidade: não pode sobrar referência a arquivo local ---
  const sobrou = [...html.matchAll(/(?:src|href)="(\.\.?\/[^"]+)"/g)].map(m => m[1]);
  if (sobrou.length) {
    throw new Error(`${arquivo}: sobraram referencias locais: ${sobrou.join(', ')}`);
  }

  await writeFile(join(DIST, arquivo), html, 'utf8');
  return { arquivo, bytes: html.length, trocas };
}

await mkdir(DIST, { recursive: true });
const arquivos = (await readdir(CENAS)).filter(f => f.endsWith('.html')).sort();
let falhou = false;
for (const f of arquivos) {
  try {
    const r = await construir(f);
    console.log(`dist/${r.arquivo}  ${(r.bytes / 1024).toFixed(0)} KB`);
    r.trocas.forEach(t => console.log(`    ${t}`));
  } catch (e) {
    falhou = true;
    console.error(`ERRO em ${f}: ${e.message}`);
  }
}
if (falhou) process.exit(1);

/* A trilha do jogo e um arquivo ao lado, nao base64 no HTML: sao 900 KB
 * que a cena nao precisa baixar antes de abrir. A cena autocontida pede
 * `som/jogo.mp3` relativo a ela, entao a pasta vai junto para dist/. */
const somArquivos = (await readdir(join(RAIZ, 'som'))).sort();
await mkdir(join(DIST, 'som'), { recursive: true });
for (const f of somArquivos) {
  await copyFile(join(RAIZ, 'som', f), join(DIST, 'som', f));
}
console.log(`dist/som/  ${somArquivos.length} arquivos (trilhas)`);

console.log(`\n${arquivos.length} cenas autocontidas em dist/.`);
console.log('dist/ nao entra no git: e artefato de build, gerado a partir de cenas/ e src/.');
