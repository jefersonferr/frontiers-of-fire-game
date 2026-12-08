#!/usr/bin/env node
/* =====================================================================
 * build-artifact — o jogo inteiro numa página única
 * ---------------------------------------------------------------------
 * Gera `dist/frontiers-of-fire.html`: índice e as seis cenas num só
 * arquivo, com um roteador por hash (`#/`, `#/cena/04`). Serve para
 * publicar o jogo onde só cabe uma página — um Artifact, um gist, um
 * anexo — e para jogar sem servidor nenhum, abrindo o arquivo direto.
 *
 * Não substitui nada: `cenas/` continua sendo a versão de
 * desenvolvimento, com uma fonte de verdade por assunto, e
 * `build-standalone.mjs` continua gerando uma cena isolada por arquivo.
 * Este script é um terceiro alvo, e como os outros dois é DERIVADO —
 * nunca edite a saída, edite as cenas e os módulos.
 *
 *     node tools/build-artifact.mjs
 *
 * Como o arquivo é montado, e por quê:
 *
 *   - O CSS local de cada cena é ESCOPADO sob `body[data-cena="NN"]`.
 *     Sem isso a `.stage-wrap` da cena 03 (céu de entardecer) e a da
 *     cena 06 (layout de RTS) brigariam entre si na mesma página.
 *   - Só uma tela existe no DOM por vez. As cenas repetem ids entre si
 *     (`game-container`, `again-btn`, `seletor-idioma`), então manter
 *     duas ao mesmo tempo faria `getElementById` pegar a errada.
 *   - O script de cada cena entra como corpo de função e roda depois de
 *     a marcação estar no DOM — é o mesmo IIFE do arquivo original, sem
 *     alteração.
 *   - O roteador destrói o jogo Phaser da cena anterior ao navegar. As
 *     cenas narrativas criam o jogo e nunca o destroem (não precisavam:
 *     antes, sair da cena era fechar a página), então quem navega
 *     acumularia um canvas rodando por cena visitada.
 *   - A troca de idioma NÃO recarrega a página aqui: o roteador
 *     regrava a preferência, refaz a detecção e redesenha a tela atual.
 *     Recarregar é o certo em arquivos separados; numa página única
 *     custaria a partida em memória de quem está sem localStorage.
 * ===================================================================== */
import { readFile, writeFile, mkdir, readdir, copyFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { dirname, join, resolve } from 'node:path';

const AQUI = dirname(fileURLToPath(import.meta.url));
const RAIZ = resolve(AQUI, '..');
const SAIDA = join(RAIZ, 'dist', 'frontiers-of-fire.html');

const ler = rel => readFile(join(RAIZ, rel), 'utf8');

/* ---------------------------------------------------------------------
 * Tokenizador de CSS que respeita blocos aninhados (@media). Uma regex
 * ingênua corta o @media no primeiro `}` e joga as regras seguintes
 * para dentro do bloco de mídia — foi o que já quebrou o HUD de três
 * cenas nesta base de código.
 * ------------------------------------------------------------------- */
function tokenizaCss(css) {
  const itens = [];
  let i = 0;
  while (i < css.length) {
    const abre = css.indexOf('{', i);
    if (abre === -1) {
      const resto = css.slice(i);
      if (resto.trim()) itens.push({ tipo: 'outro', bruto: resto });
      break;
    }
    const prelude = css.slice(i, abre);
    let d = 0, k = abre;
    for (; k < css.length; k++) {
      if (css[k] === '{') d++;
      else if (css[k] === '}') { d--; if (d === 0) break; }
    }
    itens.push({
      tipo: prelude.trim().startsWith('@') ? 'bloco' : 'regra',
      sel: prelude.replace(/\/\*[\s\S]*?\*\//g, '').trim(),
      corpo: css.slice(abre + 1, k),
      bruto: css.slice(i, k + 1)
    });
    i = k + 1;
  }
  return itens;
}

/** Prefixa cada seletor da lista com o escopo da tela. */
function escopaSeletor(sel, escopo) {
  return sel.split(',').map(parte => {
    const s = parte.trim();
    if (!s) return s;
    // :root, html e body viram o próprio escopo: as variáveis CSS
    // continuam cascateando para os descendentes a partir dele.
    if (s === ':root' || s === 'html' || s === 'body' || s === 'html, body') return escopo;
    if (s === '*') return escopo + ' *';
    return escopo + ' ' + s;
  }).join(', ');
}

function escopaCss(css, escopo) {
  return tokenizaCss(css).map(it => {
    if (it.tipo === 'regra') return escopaSeletor(it.sel, escopo) + ' {' + it.corpo + '}';
    if (it.tipo === 'bloco') {
      // @media: escopa as regras de dentro, mantendo a condição
      return it.sel + ' {\n' + escopaCss(it.corpo, escopo) + '\n}';
    }
    return '';
  }).filter(Boolean).join('\n');
}

/** Conteúdo do <style> local de um documento (vazio se não houver). */
function cssLocal(html) {
  const m = html.match(/<style>([\s\S]*?)<\/style>/);
  return m ? m[1] : '';
}

/** Marcação de dentro de <body>, sem os <script>. */
function corpoHtml(html) {
  const m = html.match(/<body[^>]*>([\s\S]*?)<\/body>/);
  if (!m) throw new Error('sem <body>');
  return m[1].replace(/<script[\s\S]*?<\/script>/g, '').trim();
}

/** O último <script> inline — o que monta a tela. */
function scriptDaTela(html) {
  const todos = [...html.matchAll(/<script(?![^>]*\bsrc=)[^>]*>([\s\S]*?)<\/script>/g)].map(m => m[1]);
  if (!todos.length) throw new Error('sem script inline');
  return todos[todos.length - 1];
}

// ---------------------------------------------------------------------
// Coleta
// ---------------------------------------------------------------------
const uiCss = await ler('src/shared/ui.css');
const modulos = {
  i18n: await ler('src/shared/i18n.js'),
  state: await ler('src/shared/state.js'),
  campanha: await ler('src/shared/campanha.js'),
  en: await ler('src/i18n/en.js'),
  art: await ler('src/shared/art.js'),
  drawer: await ler('src/shared/drawer.js'),
  abertura: await ler('src/shared/abertura.js'),
  trilha: await ler('src/shared/trilha.js')
};

const arquivosCena = (await readdir(join(RAIZ, 'cenas'))).filter(f => f.endsWith('.html')).sort();
const telas = [];

// índice
{
  const html = await ler('index.html');
  let script = scriptDaTela(html);
  // Os links do índice deixam de ser arquivos e passam a ser rotas de
  // hash; a página é uma só, então não há ?lang= para carregar adiante.
  //
  // A REESCRITA E POR LITERAL, nao por formato de propriedade. Era
  // `arquivo: 'cenas/NN-....html'`, casando com a forma que o catalogo do
  // indice tinha na epoca. Quando o indice virou MAPA DA CAMPANHA o
  // catalogo mudou de forma (passou a ser um mapa id -> arquivo), a regex
  // deixou de casar em silencio, e o botao "Iniciar" da pagina unica
  // apontava para um arquivo que nao existe ali dentro: o clique nao fazia
  // nada. Casar o LITERAL do caminho vale para qualquer forma futura.
  script = script.replace(/'cenas\/(\d\d)-[^']*\.html'/g, (m, id) => `'#/cena/${id}'`);
  script = script.replace(/i18n\.comIdioma\(([A-Za-z_$][\w$]*(?:\.[\w$]+)?)\)/g, '$1');
  telas.push({ id: 'hub', css: cssLocal(html), html: corpoHtml(html), script });
}

// cenas
for (const arq of arquivosCena) {
  const id = arq.slice(0, 2);
  const html = await ler(join('cenas', arq));
  let corpo = corpoHtml(html);
  // o link de volta ao índice passa a ser rota de hash
  corpo = corpo.replace(/href="\.\.\/index\.html"/g, 'href="#/"');
  telas.push({ id, css: cssLocal(html), html: corpo, script: scriptDaTela(html) });
}

// ---------------------------------------------------------------------
// Montagem
// ---------------------------------------------------------------------
const cssEscopado = telas
  .filter(t => t.css.trim())
  .map(t => `/* ---- ${t.id} ---- */\n` + escopaCss(t.css, `body[data-cena="${t.id}"]`))
  .join('\n\n');

const registro = telas.map(t => `  ${JSON.stringify(t.id)}: {
    html: ${JSON.stringify(t.html)},
    boot: function () {
${t.script}
    }
  }`).join(',\n');

const paginaHtml = `<!DOCTYPE html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Fronteiras de Fogo</title>
<meta name="description" content="Jogo histórico sobre o Fortim Atalaia, 1810 — Guarapuava, Paraná.">
<!-- GERADO por tools/build-artifact.mjs a partir de index.html, cenas/ e src/.
     NAO EDITE ESTE ARQUIVO. Edite as cenas e os modulos, e rode o script
     de novo: node tools/build-artifact.mjs -->
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=IM+Fell+English+SC&family=EB+Garamond:ital,wght@0,400;0,500;0,600&display=swap" rel="stylesheet">
<script src="https://cdnjs.cloudflare.com/ajax/libs/phaser/3.70.0/phaser.min.js"></script>
<style>
/* ===== src/shared/ui.css ===== */
${uiCss}

/* =====================================================================
 * CSS proprio de cada tela, ESCOPADO por body[data-cena].
 * Sem o escopo, a .stage-wrap da cena 03 (ceu de entardecer) e a da cena
 * 06 (layout de RTS) brigariam entre si nesta pagina unica.
 * ===================================================================== */
${cssEscopado}

/* A tela em transicao nao deve piscar meia montada. */
#app[hidden] { display: none !important; }

/* #app e o container das telas, e PRECISA de largura propria.
 * Sem ela, sendo item flex de um body com align-items: center, recebe
 * largura de conteudo minimo — e a folha, cujo max-width se resolve
 * contra o pai, colapsava com o jogo todo sobreposto num quadrado de
 * ~294px em qualquer janela. Foi exatamente esse o bug da versao 2 do
 * artifact publicado, e ele existia SO neste alvo de build: nos arquivos
 * separados a folha e filha direta do body. */
#app {
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
}
</style>
</head>
<body data-cena="hub">

<div id="app"></div>
<div id="game-error-global"></div>

<script>
/* ===== src/shared/i18n.js ===== */
${modulos.i18n}
</script>
<script>
/* ===== src/shared/state.js ===== */
${modulos.state}
</script>
<script>
/* ===== src/shared/campanha.js ===== */
${modulos.campanha}
</script>
<script>
/* ===== src/i18n/en.js ===== */
${modulos.en}
</script>
<script>
/* ===== src/shared/art.js ===== */
${modulos.art}
</script>
<script>
/* ===== src/shared/drawer.js ===== */
${modulos.drawer}
</script>
<script>
/* ===== src/shared/abertura.js ===== */
${modulos.abertura}
</script>
<script>
/* ===== src/shared/trilha.js ===== */
${modulos.trilha}
</script>

<script>
/* =====================================================================
 * Roteador da pagina unica.
 * ===================================================================== */
(function () {
  'use strict';

  var TELAS = {
${registro}
  };

  var app = document.getElementById('app');
  var jogosVivos = [];

  // Rastreia os jogos Phaser criados por cada cena. As cenas narrativas
  // criam o jogo e nunca o destroem — nao precisavam, porque antes sair
  // da cena era fechar a pagina. Aqui, sem isso, quem navega acumula um
  // canvas rodando por cena visitada.
  if (window.Phaser && window.Phaser.Game && !window.Phaser.Game.__rastreado) {
    var GameOriginal = window.Phaser.Game;
    var Rastreado = function (cfg) {
      var g = new GameOriginal(cfg);
      jogosVivos.push(g);
      return g;
    };
    Rastreado.prototype = GameOriginal.prototype;
    Rastreado.__rastreado = true;
    window.Phaser.Game = Rastreado;
  }

  function destruirJogos() {
    jogosVivos.forEach(function (g) {
      try { g.destroy(true); } catch (e) { /* ja destruido pela propria cena */ }
    });
    jogosVivos = [];
  }

  function rotaAtual() {
    var m = (location.hash || '').match(/^#\\/cena\\/(\\d\\d)$/);
    return m && TELAS[m[1]] ? m[1] : 'hub';
  }

  function desenhar() {
    var id = rotaAtual();
    var tela = TELAS[id];
    destruirJogos();
    app.hidden = true;
    document.body.setAttribute('data-cena', id);
    app.innerHTML = tela.html;
    app.hidden = false;
    // O botao da trilha mora ao lado do seletor de idioma, que acabou de
    // ser trocado junto com a tela. Ver garantirBotao em trilha.js.
    if (window.Guarapuava.trilha) window.Guarapuava.trilha.garantirBotao();
    try {
      tela.boot();
    } catch (e) {
      var alvo = document.getElementById('game-error') || document.getElementById('game-error-global');
      if (alvo) {
        alvo.style.display = 'block';
        alvo.textContent = 'Falha ao montar a tela: ' + (e && e.message ? e.message : e);
      }
      throw e;
    }
    window.scrollTo(0, 0);
  }

  // A troca de idioma nao recarrega a pagina: regrava a preferencia,
  // refaz a deteccao e redesenha a tela atual. Recarregar e o certo em
  // arquivos separados, mas aqui custaria a partida de quem esta sem
  // localStorage — que nesta pagina vive so em memoria.
  var i18n = window.Guarapuava.i18n;
  i18n.setLocale = function (loc) {
    if (!loc || loc === i18n.locale) return;
    try { localStorage.setItem('guarapuava.locale', loc); } catch (e) { /* sem storage */ }
    try {
      var u = new URL(location.href);
      u.searchParams.set('lang', loc);
      history.replaceState(null, '', u.toString());
    } catch (e) { /* URL exotica */ }
    i18n.init();
    desenhar();
  };

  window.addEventListener('hashchange', desenhar);
  desenhar();
})();
</script>
</body>
</html>
`;

await mkdir(dirname(SAIDA), { recursive: true });
await writeFile(SAIDA, paginaHtml, 'utf8');

/* ---------------------------------------------------------------------
 * A abertura e as trilhas NAO entram embutidas. Sao ~5,2 MB; em
 * base64 dentro do HTML virariam ~6,2 MB de pagina, e a pagina inteira
 * teria de baixar antes de o jogo abrir. Ficam como arquivos ao lado,
 * referenciados por caminho relativo ('abertura/...'), que e o que tanto
 * um artifact publicado quanto um dist/ aberto direto do disco enxergam.
 * ------------------------------------------------------------------- */
async function copiarPasta(nome) {
  const dir = join(RAIZ, nome);
  const arquivos = (await readdir(dir)).sort();
  await mkdir(join(dirname(SAIDA), nome), { recursive: true });
  let bytes = 0;
  for (const f of arquivos) {
    const origem = join(dir, f);
    await copyFile(origem, join(dirname(SAIDA), nome, f));
    bytes += (await readFile(origem)).length;
  }
  return { arquivos, bytes };
}
const mediaAbertura = await copiarPasta('abertura');
const mediaSom = await copiarPasta('som');

const sobrou = [...paginaHtml.matchAll(/(?:src|href)="(\.\.?\/[^"]+)"/g)].map(m => m[1]);
if (sobrou.length) {
  console.error('ERRO: sobraram referencias a arquivo local: ' + sobrou.join(', '));
  process.exit(1);
}

console.log(`dist/frontiers-of-fire.html  ${(paginaHtml.length / 1024).toFixed(0)} KB`);
console.log(`  ${telas.length} telas: ${telas.map(t => t.id).join(', ')}`);
console.log(`  dist/abertura/  ${mediaAbertura.arquivos.length} arquivos, ${(mediaAbertura.bytes / 1024 / 1024).toFixed(1)} MB (pranchas da abertura)`);
console.log(`  dist/som/       ${mediaSom.arquivos.length} arquivos, ${(mediaSom.bytes / 1024 / 1024).toFixed(1)} MB (trilhas)`);
console.log('  Phaser e fontes por CDN; nenhuma referencia a arquivo local alem de abertura/ e som/.');
