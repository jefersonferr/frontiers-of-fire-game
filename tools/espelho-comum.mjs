/**
 * A RÉGUA DOS ESPELHOS — o que espelho-arte e espelho-campo têm em comum.
 *
 * Os dois comparam um quadro do navegador com um quadro do motor Java, e
 * têm de comparar com a MESMA régua: se cada ferramenta tivesse a sua
 * cópia dos limiares, um ajuste num lado deixaria o outro medindo outra
 * coisa — e é exatamente esse tipo de cópia que o projeto inteiro combate.
 */
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

export const RAIZ = path.resolve(import.meta.dirname, '..');
export const MOTOR = path.join(RAIZ, 'motor');
export const LARGURA = 1600, ALTURA = 900;

/** Abaixo disto é suavização de borda, não erro. */
export const LIMIAR = 24;
/** Teto de pixels visivelmente diferentes, em fração do quadro. */
export const TETO = 0.002;
/**
 * Regiões: pixels cuja vizinhança 3x3 INTEIRA difere acima de um limiar
 * baixo. Borda tem um ou dois pixels de largura e nunca enche uma
 * vizinhança; cor errada numa área enche. Ver o histórico em
 * motor/README.md ("E um furo que o espelho tinha").
 */
export const LIMIAR_REGIAO = 6;
export const TETO_REGIAO = 0.00005;

export function phaserLocal(argv) {
  const i = argv.indexOf('--phaser');
  const p = i >= 0 ? argv.splice(i, 2)[1] : path.join(RAIZ, 'vendor', 'phaser.min.js');
  if (!fs.existsSync(p)) {
    console.error(`Phaser não encontrado em ${p}.\n` +
      'Baixe com: npm pack phaser@3.70.0  e copie dist/phaser.min.js para vendor/');
    process.exit(2);
  }
  return p;
}

/**
 * Compila o motor (e o núcleo, de que ele depende) pela raiz do
 * repositório, e devolve o classpath para rodar a Sonda.
 */
export function compilarMotor() {
  const cpArq = path.join(MOTOR, 'target', 'cp.txt');
  execFileSync('mvn', ['-B', '-q', '-pl', 'motor', '-am', 'compile', 'dependency:build-classpath',
    `-Dmdep.outputFile=${cpArq}`], { cwd: RAIZ, stdio: ['ignore', 'ignore', 'inherit'] });
  return path.join(MOTOR, 'target', 'classes') + path.delimiter +
    fs.readFileSync(cpArq, 'utf8').trim();
}

/**
 * A RÉGUA FINA. O Java desenha em 2x com MSAA 4x — 16 amostras por pixel
 * final — antes de comparar. As vistas do fortim falhavam com ~140 px de
 * região, todas na paliçada: estacas de 3,9 px, onde quatro amostras e a
 * cobertura analítica do canvas mais discordam. Testado antes de mudar a
 * régua: com 16 amostras, regiões 137 -> 0 e borda 0,220% -> 0,059%. Era
 * amostragem, não tradução. O jogo, numa GPU, usa MSAA 8x.
 */
export const SUPERAMOSTRA = 2;

/** Roda a Sonda numa cena JSON, só para o quadro (sem medir fps). */
export function rodarSonda(classpath, cenaJson, pngSaida) {
  execFileSync('xvfb-run', ['-a', '-s', `-screen 0 ${LARGURA}x${ALTURA}x24`,
    'java', `-Dsonda.super=${SUPERAMOSTRA}`, '-Dsonda.rapida=true',
    '-cp', classpath, 'fronteiras.motor.Sonda', cenaJson, pngSaida],
    { encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] });
  return '';
}

/**
 * Mede a diferença entre dois PNGs do mesmo tamanho, dentro de uma página
 * do Playwright (o canvas decodifica o PNG; nada de dependência a mais).
 */
export async function medir(pagina, pngWeb, pngJava) {
  const b64 = f => 'data:image/png;base64,' + fs.readFileSync(f).toString('base64');
  return pagina.evaluate(async ([a, b, limiar, limiarRegiao, w, h]) => {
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
}

/** Imprime a tabela e devolve true se tudo passou. */
export function relatar(resultados) {
  console.log('');
  console.log('cena            idênticos   visíveis   regiões    máx');
  let ok = true;
  for (const r of resultados) {
    const fracao = r.fortes / r.total;
    const passou = fracao <= TETO && r.regiao / r.total <= TETO_REGIAO && (r.erros || []).length === 0;
    if (!passou) ok = false;
    console.log(
      `${r.nome.padEnd(15)} ${(100 * (1 - r.diferentes / r.total)).toFixed(2).padStart(7)}%  ` +
      `${(100 * fracao).toFixed(3).padStart(7)}%  ${String(r.regiao).padStart(7)}px  ` +
      `${String(r.maximo).padStart(5)}` + (passou ? '' : '   <- FALHOU'));
    for (const e of r.erros || []) console.log(`    erro no navegador: ${e}`);
  }
  if (!ok) {
    console.error(`\nFALHOU: acima do teto de ${(100 * TETO).toFixed(1)}% de pixels visivelmente diferentes,` +
      ` ou de ${Math.round(TETO_REGIAO * LARGURA * ALTURA)} px em regiões divergentes.`);
  }
  return ok;
}

const TIPOS = { '.html': 'text/html', '.js': 'text/javascript', '.mjs': 'text/javascript',
  '.css': 'text/css', '.json': 'application/json', '.webp': 'image/webp',
  '.png': 'image/png', '.svg': 'image/svg+xml', '.mp3': 'audio/mpeg', '.woff2': 'font/woff2' };

/**
 * Ganchos na cena 06, aplicados no que é servido — o arquivo no disco não
 * muda. Cada um tem de casar exatamente uma vez; se a cena mudar e um
 * gancho deixar de casar, a ferramenta para em vez de medir outra coisa.
 */
const GANCHOS = [
  ['currentGame = new Phaser.Game({', 'window.__jogo = currentGame = new Phaser.Game({'],
  ['  function startBattle(){', '  window.__comecar = () => startBattle();\n  function startBattle(){'],
  ["  let config = { terrain: 'alto_defensavel', side: 'colonial', difficulty: 'medio' };",
   "  let config = { terrain: 'alto_defensavel', side: 'colonial', difficulty: 'medio' };\n" +
   '  window.__config = () => config;'],
  // O POVO NO INSTANTE EM QUE NASCE, antes do primeiro quadro: depois dele
  // a gente já andou. É o que o núcleo tem de reproduzir no povoar().
  ['      this.terrainDefBonus = t.defenseBonus;',
   '      this.terrainDefBonus = t.defenseBonus;\n' +
   '      window.__povo0 = this.units.map(u => ({ id: u.id, team: u.team, kind: u.kind, x: u.x, y: u.y,' +
   ' hp: u.hp, guarda: u.guarda, hidden: !!u.hidden, daAldeia: !!u.daAldeia,' +
   ' arrivalDelay: u.arrivalDelay || 0, maxHp: u.maxHp, atk: u.atk, range: u.range, speed: u.speed,' +
   ' cooldown: u.cooldown, tiros: u.tiros, avanco: u.avanco || 0, grupo: u.grupo,' +
   ' avancarPara: u.avancarPara ? { x: u.avancarPara.x, y: u.avancarPara.y } : null,' +
   ' marchaAte: u.marchaAte, posto: { x: u.posto.x, y: u.posto.y },' +
   ' perambula: u.perambula ? { x: u.perambula.x, y: u.perambula.y } : null }));\n' +
   '      window.__frentes0 = this.resources.map(r => ({ id: r.id, tipo: r.tipo, x: r.x, y: r.y,' +
   ' amount: r.amount, daAldeia: !!r.daAldeia, maduro: r.maduro === undefined ? 1 : r.maduro }));']
];

/**
 * Serve o repositório do disco pelo próprio Playwright (sem servidor), com
 * os ganchos aplicados no arquivo da cena — cada um tem de casar
 * exatamente uma vez, ou a ferramenta para.
 */
async function servir(pagina, arquivoDaCena, ganchos) {
  await pagina.route('**/*', async rota => {
    const url = new URL(rota.request().url());
    if (url.host !== 'jogo.local') return rota.abort();   // CDN e fontes: cai no fallback
    const arq = path.join(RAIZ, decodeURIComponent(url.pathname));
    if (!arq.startsWith(RAIZ) || !fs.existsSync(arq)) return rota.fulfill({ status: 404, body: '' });
    let corpo = fs.readFileSync(arq);
    if (arq.endsWith(arquivoDaCena)) {
      let html = corpo.toString('utf8');
      for (const [de, para] of ganchos) {
        const n = html.split(de).length - 1;
        if (n !== 1) { console.error(`gancho casou ${n} vezes: ${de}`); process.exit(2); }
        html = html.replace(de, para);
      }
      corpo = Buffer.from(html, 'utf8');
    }
    return rota.fulfill({ status: 200, body: corpo,
      contentType: TIPOS[path.extname(arq)] || 'application/octet-stream' });
  });
}

/**
 * AS ESCOLHAS DAS CENAS NARRATIVAS, para gravar a batalha com herança: os
 * números reais dos outcomes de cada cena, com os campos que o
 * registrarEscolha delas grava (o que a cena deixa undefined não vai — o
 * JSON da partida também não guarda). As leituras da Decisão 5 são as
 * Kaingang, que não mexem no terreno.
 */
export const ESCOLHAS = {
  // tudo puxado para cima: milho salvo, tropa tensa, armas à vista, o
  // padre impondo, o caminho deles cortado
  alta: {
    '01': { escolha: 'agora', suprimento: 78, tensao: 62, dias: 55 },
    '02': { escolha: 'exibir', confianca: 30, informacao: 78 },
    '03': { escolha: 'impor', leitura: 'colonial', autoridade: 78, atrito: 62 },
    '04': { escolha: 'caminho', leitura: 'kaingang', terreno: null, posicao: 'No caminho Linhares–Atalaia', corteSuprimento: 78 },
    '05': { escolha: 'armar', lado: 'colonial', aliados: 78, dividaMoral: 72, ladoBatalha: null }
  },
  // para baixo: pouco milho, tropa calma, armas escondidas, a recusa lida
  // como costume, o grupo longe
  baixa: {
    '01': { escolha: 'esperar', suprimento: 40, tensao: 25, dias: 40 },
    '02': { escolha: 'esconder', confianca: 48, informacao: 22 },
    '03': { escolha: 'costume', leitura: 'kaingang', leituraRecusa: 68, tensao: 28 },
    '04': { escolha: 'distancia', leitura: 'kaingang', terreno: null, posicao: 'Distante, à espreita', corteSuprimento: 14 },
    '05': { escolha: 'neutralidade', lado: 'colonial', aliados: 18, dividaMoral: 14, ladoBatalha: null }
  },
  // o atrito baixo afina a coluna: 20 x 0,935 = 18,7
  forcaBaixa: {
    '03': { escolha: 'silenciar', leitura: 'colonial', autoridade: 34, atrito: 24 }
  },
  // jogando de Kaingang: atrito alto e a aliança entre as parcialidades
  kaingangAlta: {
    '03': { escolha: 'impor', leitura: 'colonial', autoridade: 78, atrito: 62 },
    '05': { escolha: 'aliancakaingang', lado: 'kaingang', ladoBatalha: 'Aliança Kaingang', confiancaParcialidades: 70 }
  }
};

/**
 * Grava a partida (src/shared/state.js) antes de a página carregar: o saco
 * da campanha e, se vierem, as escolhas das cenas narrativas — o que o
 * registrarEscolha de cada cena teria deixado.
 */
async function comCampanha(pagina, campanha, escolhas = {}) {
  await pagina.addInitScript(({ campanha, escolhas }) => {
    try {
      localStorage.setItem('guarapuava.run.v1', JSON.stringify(
        { versao: 1, escolhas, concluidas: Object.keys(escolhas), campanha, atualizadoEm: null }));
    } catch (e) { /* sem storage */ }
  }, { campanha: campanha || {}, escolhas });
}

/**
 * Ganchos na cena 11 (Fase 1). O laço do Phaser segue rodando, mas o
 * passo do jogo não anda enquanto window.__parado for verdadeiro — e ele
 * já nasce verdadeiro: o mundo fica exatamente como o create() o montou.
 */
const GANCHOS_F1 = [
  ['      cena = this;', '      cena = this; window.__f1 = this;'],
  ['    passoDoJogo: function (tempo, delta) {',
   '    passoDoJogo: function (tempo, delta) { if (window.__parado) { return; }'],
  ['  function construir(o) {',
   '  window.__construir = function (id) { construir(OBRAS.filter(function (o) { return o.id === id; })[0]); };\n' +
   '  window.__OBRAS = OBRAS; window.__TECNOLOGIAS = TECNOLOGIAS;\n' +
   '  function construir(o) {'],
  ['  function conquistar(tec) {',
   '  window.__conquistar = function (id) { conquistar(TECNOLOGIAS.filter(function (t) { return t.id === id; })[0]); };\n' +
   '  function conquistar(tec) {'],
  // a semente do mundo (o jogo só usa a 1): para medir o equilíbrio em outros mundos
  ['      var r = 1;\n      function sorte() {', '      var r = window.__semente || 1;\n      function sorte() {']
];

/** Abre a cena 11 parada no instante zero. opcoes.campanha como na batalha. */
export async function abrirFase1(navegador, opcoes = {}) {
  const pagina = await navegador.newPage({ viewport: { width: LARGURA, height: ALTURA }, deviceScaleFactor: 1 });
  const erros = [];
  pagina.on('pageerror', e => erros.push(e.message));
  await servir(pagina, '11-trajeto-curitiba-sao-felipe.html', GANCHOS_F1);
  await pagina.addInitScript(() => { window.__parado = true; });
  if (opcoes.idioma) await pagina.addInitScript(l => { localStorage.setItem('guarapuava.locale', l); }, opcoes.idioma);
  if (opcoes.semente) await pagina.addInitScript(s => { window.__semente = s; }, opcoes.semente);
  if (opcoes.campanha) await comCampanha(pagina, opcoes.campanha);
  await pagina.goto('http://jogo.local/cenas/11-trajeto-curitiba-sao-felipe.html');
  await pagina.waitForFunction(() => window.__f1 && window.__f1.gente && window.__construir, null,
    { timeout: 30000 });
  return { pagina, erros };
}

/**
 * Abre uma cena narrativa de verdade (01 a 05), com os ganchos dados, e
 * espera o Phaser montar a cena. Devolve a página e os erros.
 */
export async function abrirCenaNarrativa(navegador, arquivo, ganchos, consulta = '') {
  const pagina = await navegador.newPage({ viewport: { width: LARGURA, height: ALTURA }, deviceScaleFactor: 1 });
  const erros = [];
  pagina.on('pageerror', e => erros.push(e.message));
  await servir(pagina, arquivo, ganchos);
  await pagina.goto('http://jogo.local/cenas/' + arquivo + consulta);
  await pagina.waitForFunction(() => window.__jogo && window.__jogo.scene.scenes[0] &&
    window.__jogo.scene.scenes[0].sys.settings.status >= 5, null, { timeout: 30000 });
  return { pagina, erros };
}

/**
 * Abre a cena 06 de verdade, servida do disco pelo próprio Playwright (sem
 * servidor), começa uma partida e põe o laço do jogo para dormir: daí em
 * diante o tempo só anda quando a ferramenta manda. Devolve a página e a
 * lista de erros do navegador.
 */
export async function abrirBatalha(navegador, opcoes = {}) {
  const pagina = await navegador.newPage({ viewport: { width: LARGURA, height: ALTURA }, deviceScaleFactor: 1 });
  const erros = [];
  pagina.on('pageerror', e => erros.push(e.message));
  await servir(pagina, '06-batalha-atalaia.html', GANCHOS);
  // opcoes.semente troca o Math.random da página por um gerador com
  // semente (mulberry32), ANTES de qualquer script: o assalto nasce sorteado,
  // e sem isso duas gravações nunca seriam iguais. A sequência que o jogo
  // sorteia depois pode ser gravada (window.__sorteios) para o núcleo
  // reproduzir.
  // opcoes.campanha grava o saco da campanha (src/shared/state.js) antes de
  // a página carregar — o que a Fase 1 deixaria para a batalha, como as
  // tecnologias da ferraria
  if (opcoes.idioma) await pagina.addInitScript(l => { localStorage.setItem('guarapuava.locale', l); }, opcoes.idioma);
  if (opcoes.campanha || opcoes.escolhas) await comCampanha(pagina, opcoes.campanha, opcoes.escolhas);
  if (opcoes.semente != null) {
    await pagina.addInitScript(semente => {
      let a = semente >>> 0;
      window.__sorteios = null;
      Math.random = () => {
        a = (a + 0x6D2B79F5) >>> 0;
        let t = a;
        t = Math.imul(t ^ (t >>> 15), t | 1);
        t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
        const v = ((t ^ (t >>> 14)) >>> 0) / 4294967296;
        if (window.__sorteios) window.__sorteios.push(v);
        return v;
      };
    }, opcoes.semente);
  }
  await pagina.goto('http://jogo.local/cenas/06-batalha-atalaia.html');
  await pagina.waitForFunction(() => typeof window.__comecar === 'function', null, { timeout: 30000 });
  // opcoes.config muda a configuração da partida antes de começar — o lado
  // do jogador, o terreno, a dificuldade —, como os botões da tela fariam
  await pagina.evaluate(cfg => { Object.assign(window.__config(), cfg || {}); window.__comecar(); },
    opcoes.config || null);
  await pagina.waitForFunction(() => {
    const s = window.__jogo && window.__jogo.scene.scenes[0];
    return s && s.cenario && s.fortBounds && s.camBounds;
  }, null, { timeout: 30000 });
  await pagina.waitForTimeout(300);
  // O LAÇO DORME JÁ. A primeira versão deixava o jogo correndo em tempo
  // real, e enquanto a Sonda rodava a partida andou cem segundos.
  await pagina.evaluate(() => window.__jogo.loop.sleep());
  return { pagina, erros };
}
