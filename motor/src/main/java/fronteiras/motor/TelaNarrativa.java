package fronteiras.motor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * UMA CENA NARRATIVA NO PC — as Decisões 4, 5 e 6 (cenas 03, 04 e 05).
 *
 * <p>O texto é o da cena, tirado dela pelo {@code tools/textos-cenas.mjs}
 * para {@code cenas/NN.json}; o cenário é conferido por pixels contra o
 * canvas da cena pelo {@code tools/espelho-cenas.mjs}; o que muda de uma
 * cena para outra está no {@link Roteiro}.
 *
 * <p>Os dois modos da web. No de LADO (Decisão 6), escolhe-se o lado e ele
 * trava; "Recomeçar do zero" esquece a cena, como o {@code esquecerCena}. No
 * de LENTE (Decisões 4 e 5), as duas leituras se trocam livremente, cada
 * uma com o seu HUD, e a cena abre na colonial, como o {@code setLens}. Em
 * todas, a escolha é registrada como o {@code registrarEscolha} (a cena
 * fica concluída) e "Tentar outra decisão" volta às três escolhas.
 *
 * <p>O palco fica à esquerda e o painel à direita, como o modo "docado" das
 * cenas narrativas na web. O painel rola com a roda do mouse. Teclas: 1, 2
 * e 3 escolhem; Tab troca a leitura; Enter, no resultado, volta ao mapa; Esc
 * volta ao mapa.
 */
public final class TelaNarrativa extends InputAdapter {

  private static final float W = Campo.VIEW_W, H = Campo.VIEW_H;
  private static final int WOOD = 0x3a2814, WOOD_DARK = 0x201509, WOOD_LIGHT = 0x4d341c;
  private static final int BRASS = 0xb0863e, BRASS_LIGHT = 0xe0bb6f, PARCH = 0xecdfb8;
  private static final int INK = 0x241a0e, CREAM = 0xf1e6c8, CREAM_DIM = 0xc9b98e, RUBRO = 0x963826;

  // o palco 16:9 do espaço de projeto (900 x 506) e o painel docado
  private static final float PX = 16, PY = 52, PW = 1056, PH = PW * 506f / 900f;
  private static final float DX = PX + PW + 16, DY = 16, DW = W - DX - 16, DH = H - 32;
  private static final float RODAPE = 64;

  private final Tela tela;
  private final Runnable aoSair;
  final Roteiro roteiro;
  private final JsonValue dados;
  private final JsonValue textos;

  /** O lado ou a leitura corrente ("colonial", "kaingang"), ou null antes de escolher o lado. */
  String lado;
  /** A escolha feita na leitura corrente, ou -1. */
  int escolha = -1;
  private float tempo;
  private float rolagem;
  private float alturaDoConteudo;
  /** O que cada chip do HUD mostra agora, por leitura e campo: o HTML não zera ao trocar. */
  private final Map<String, Object> hud = new HashMap<>();

  private SpriteBatch lote;
  private BitmapFont titulo, texto, pequeno, botaoF, rotulo;
  private final GlyphLayout medida = new GlyphLayout();
  private final List<float[]> alvos = new ArrayList<>();
  private final List<Runnable> acoes = new ArrayList<>();
  private final List<Texto> fila = new ArrayList<>();

  private record Texto(BitmapFont f, String s, float x, float y, int cor, float largura) {
  }

  public TelaNarrativa(Tela tela, Roteiro roteiro, Runnable aoSair) {
    this.tela = tela;
    this.roteiro = roteiro;
    this.aoSair = aoSair;
    String arq = "cenas/" + roteiro.id() + ".json";
    this.dados = new JsonReader().parse(Gdx.files == null
        ? new com.badlogic.gdx.files.FileHandle(new java.io.File("src/main/resources/" + arq))
        : Gdx.files.classpath(arq));
    // no idioma corrente: o localize do jogo, com o dicionário dele
    this.textos = Idioma.localize(roteiro.chaveTexto(), dados.get("localize").get(roteiro.chaveTexto()));
    if (roteiro.modo() == Roteiro.Modo.LENTE) lado = "colonial";   // o setLens('colonial') do fim do script
    if (roteiro.modo() == Roteiro.Modo.SIMPLES) lado = Roteiro.UNICA;
  }

  /** As escolhas das cenas SIMPLES, na ordem do HTML: as chaves de data-choice. */
  List<String> chavesDasEscolhas() {
    List<String> l = new ArrayList<>();
    java.util.regex.Pattern p = java.util.regex.Pattern.compile("^\\[data-choice=\"(\\w+)\"\\]");
    for (JsonValue v = dados.get("html").child; v != null; v = v.next) {
      java.util.regex.Matcher m = p.matcher(v.name);
      if (m.find()) l.add(m.group(1));
    }
    return l;
  }

  /** O rótulo e o tag de um botão do HTML (o texto antes do span.tag, e o tag). */
  String[] botaoDoHtml(String seletor) {
    String h = html(seletor);
    int i = h.indexOf("<span class=\"tag\">");
    return i < 0 ? new String[] {plano(h), ""} : new String[] {plano(h.substring(0, i)), plano(h.substring(i))};
  }

  /**
   * As seções de um bloco de revelação do HTML: cada {@code <span class="label">}
   * abre uma, com o rótulo e o texto até a próxima.
   */
  static List<String[]> secoes(String html) {
    List<String[]> l = new ArrayList<>();
    java.util.regex.Matcher m = java.util.regex.Pattern.compile("<span class=\"label\"[^>]*>(.*?)</span>").matcher(html);
    int fim = 0;
    String rotulo = null;
    while (m.find()) {
      if (rotulo != null || !html.substring(fim, m.start()).isBlank()) {
        l.add(new String[] {rotulo, plano(html.substring(fim, m.start()))});
      }
      rotulo = plano(m.group(1));
      fim = m.end();
    }
    l.add(new String[] {rotulo, plano(html.substring(fim))});
    return l;
  }

  public void criar(OrthographicCamera ortho) {
    lote = new SpriteBatch();
    lote.setProjectionMatrix(ortho.combined);
    String acentos = "áàâãéêíóôõúüçÁÉÍÓÚÇ—–·×“”‘’";
    FreeTypeFontGenerator fell = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/IMFellEnglishSC.ttf"));
    FreeTypeFontGenerator gara = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/EBGaramond.ttf"));
    titulo = Hud.fonte(fell, 24, acentos);
    texto = Hud.fonte(gara, 18, acentos);
    pequeno = Hud.fonte(gara, 15, acentos);
    botaoF = Hud.fonte(fell, 18, acentos);
    // os rótulos "×N" do palco: no Phaser, Georgia 15px em negrito com
    // contorno escuro de 4px — aqui EB Garamond na escala do palco, com o
    // contorno da própria FreeType
    FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
    p.size = Math.round(15 * PW / 900f) + 2;
    p.flip = true;
    p.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "×";
    p.borderWidth = 2f * PW / 900f;
    p.borderColor = new Color(0x201509ff);
    p.color = new Color(0xf1e6c8ff);
    p.minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
    p.magFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
    rotulo = gara.generateFont(p);
    fell.dispose();
    gara.dispose();
  }

  // ------------------------------------------------------------ o texto da cena

  /** O texto de um seletor do HTML, no idioma corrente (o bindDom do jogo, pela chave do init). */
  String html(String seletor) {
    JsonValue h = dados.get("html").get(seletor);
    if (h == null || h.isNull()) return "";
    JsonValue ch = dados.has("chaves") ? dados.get("chaves").get(seletor) : null;
    return ch == null || ch.isNull() ? h.asString() : Idioma.t(ch.asString().replaceAll("#(html|title)$", ""), h.asString());
  }

  /** O HTML do jogo em texto: as quebras viram linha, as marcas somem, as entidades voltam. */
  static String plano(String html) {
    return html.replace("<br><br>", "\n\n").replace("<br>", "\n").replaceAll("<[^>]+>", "")
        .replaceAll("\n +", "\n").replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").trim();
  }

  /** O botão de lado do HTML: o rótulo antes do span.tag, e o tag. */
  private String[] botaoDeLado(String l) {
    return botaoDoHtml("[data-side=\"" + l + "\"] > span:not(.icon)");
  }

  JsonValue lado() {
    return lado == null || roteiro.modo() == Roteiro.Modo.SIMPLES ? null : textos.get(lado);
  }

  /** O que a escolha corrente grava, com os nomes do registrarEscolha. */
  java.util.Map<String, Double> numerosDaEscolha() {
    return numeros(resultado());
  }

  /** O resultado da escolha corrente: o outcome do lado, ou o do localize (SIMPLES). */
  private JsonValue resultado() {
    if (escolha < 0) return null;
    if (roteiro.modo() == Roteiro.Modo.SIMPLES) return textos.get(chavesDasEscolhas().get(escolha));
    return lado().get("choices").get(escolha).get("outcome");
  }

  // ------------------------------------------------------------ as ações

  /** chooseSide (Decisão 6) ou setLens (Decisões 4 e 5): o texto do lado, as três escolhas. */
  void escolherLado(String l) {
    lado = l;
    escolha = -1;
    rolagem = 0;
  }

  void decidir(int i) {
    if (roteiro.modo() == Roteiro.Modo.SIMPLES) {
      List<String> chaves = chavesDasEscolhas();
      if (i >= chaves.size()) return;
      escolha = i;
      rolagem = 0;
      anotarHud(textos.get(chaves.get(i)));
      Progresso.registrarEscolha(roteiro.id(), chaves.get(i), null, numeros(resultado()));
      return;
    }
    JsonValue c = lado().get("choices").get(i);
    JsonValue o = c.get("outcome");
    escolha = i;
    rolagem = 0;
    anotarHud(o);
    // o registrarEscolha: na Decisão 6 o lado vai para a batalha; nas
    // leituras, fica registrado por que ângulo a decisão foi jogada
    Progresso.registrarEscolha(roteiro.id(), c.getString("id"), lado().getString("hud"), numeros(resultado()));
  }

  /** Os números do resultado, com os nomes do registrarEscolha; o que a escolha não tem não vai. */
  private java.util.Map<String, Double> numeros(JsonValue o) {
    java.util.Map<String, Double> m = new java.util.LinkedHashMap<>();
    for (java.util.Map.Entry<String, String> e : Roteiro.numeros(roteiro.id()).entrySet()) {
      JsonValue v = o == null ? null : o.get(e.getKey());
      if (v != null && v.isNumber()) m.put(e.getValue(), v.asDouble());
    }
    return m;
  }

  private void anotarHud(JsonValue o) {
    for (Roteiro.Chip ch : roteiro.hud().get(lado)) {
      JsonValue v = o.get(ch.campo());
      if (v != null) hud.put(lado + "." + ch.campo(), ch.medidor() ? (Object) v.asFloat() : v.asString());
    }
  }

  void tentarOutra() {
    // nas cenas SIMPLES, o again-btn volta os medidores aos valores do HTML
    if (roteiro.modo() == Roteiro.Modo.SIMPLES) hud.clear();
    escolherLado(lado);
  }

  /** "Recomeçar do zero" da Decisão 6: esquece a cena e volta à escolha do lado. */
  void recomecar() {
    lado = null;
    escolha = -1;
    rolagem = 0;
    hud.clear();
    Progresso.esquecerCena(roteiro.id());
  }

  private void trocarLeitura() {
    if (roteiro.modo() == Roteiro.Modo.LENTE) escolherLado("colonial".equals(lado) ? "kaingang" : "colonial");
  }

  // ------------------------------------------------------------ entrada

  @Override
  public boolean keyDown(int k) {
    if (k == Input.Keys.ESCAPE) {
      aoSair.run();
      return true;
    }
    if (k == Input.Keys.ENTER || k == Input.Keys.NUMPAD_ENTER) {
      if (escolha >= 0) aoSair.run();
      return true;
    }
    if (k == Input.Keys.TAB) {
      trocarLeitura();
      return true;
    }
    int n = k == Input.Keys.NUM_1 || k == Input.Keys.NUMPAD_1 ? 0
        : k == Input.Keys.NUM_2 || k == Input.Keys.NUMPAD_2 ? 1
        : k == Input.Keys.NUM_3 || k == Input.Keys.NUMPAD_3 ? 2 : -1;
    if (n < 0) return false;
    if (lado == null && n < 2) escolherLado(n == 0 ? "colonial" : "kaingang");
    else if (lado != null && escolha < 0) decidir(n);
    return true;
  }

  @Override
  public boolean scrolled(float ax, float ay) {
    rolagem += ay * 40;
    return true;
  }

  @Override
  public boolean touchUp(int wx, int wy, int pointer, int bt) {
    if (bt != Input.Buttons.LEFT) return false;
    double[] v = tela.paraVirtual(wx, wy);
    for (int i = alvos.size() - 1; i >= 0; i--) {
      float[] a = alvos.get(i);
      if (v[0] >= a[0] && v[0] <= a[0] + a[2] && v[1] >= a[1] && v[1] <= a[1] + a[3]) {
        acoes.get(i).run();
        return true;
      }
    }
    return false;
  }

  public void atualizar(float dtMs) {
    tempo += dtMs;
  }

  // ------------------------------------------------------------ desenho

  private void txt(BitmapFont f, String s, float x, float y, int cor) {
    fila.add(new Texto(f, s, x, y, cor, 0));
  }

  private float altura(BitmapFont f, String s, float largura) {
    if (s.isEmpty()) return 0;
    medida.setText(f, s, Color.WHITE, largura, Align.left, true);
    return medida.height;
  }

  private float bloco(BitmapFont f, String s, float x, float y, float largura, int cor) {
    fila.add(new Texto(f, s, x, y, cor, largura));
    return altura(f, s, largura);
  }

  private void alvo(float x, float y, float w, float h, Runnable acao) {
    alvos.add(new float[] {x, y, w, h});
    acoes.add(acao);
  }

  public void desenhar(ShapeRenderer sr, Pincel g) {
    alvos.clear();
    acoes.clear();
    fila.clear();

    Gdx.gl.glEnable(GL20.GL_BLEND);
    sr.begin(ShapeRenderer.ShapeType.Filled);
    g.fillStyle(WOOD_DARK, 1);
    g.fillRect(0, 0, W, H);
    sr.end();
    // o palco é recortado como o canvas da web: as árvores da borda passam
    // do quadro no espaço de projeto
    tela.recortar(PX, PY, PW, PH);
    sr.begin(ShapeRenderer.ShapeType.Filled);
    palco(g);
    sr.end();
    tela.soltarRecorte();
    sr.begin(ShapeRenderer.ShapeType.Filled);
    g.lineStyle(1, BRASS, 1);
    g.strokeRect(PX, PY, PW, PH);
    hud(g);
    txt(pequeno, html(".dateline .place").toUpperCase(), PX, 18, BRASS_LIGHT);
    medida.setText(pequeno, html(".dateline .place").toUpperCase());
    txt(pequeno, html(".dateline .date"), PX + medida.width + 18, 18, CREAM_DIM);
    sr.end();
    desenharTextos();

    // o painel: o corpo rola, recortado; o título, a troca de leitura e o rodapé ficam
    fila.clear();
    sr.begin(ShapeRenderer.ShapeType.Filled);
    g.fillStyle(WOOD, 1);
    g.fillRect(DX, DY, DW, DH);
    g.lineStyle(1, BRASS, 1);
    g.strokeRect(DX, DY, DW, DH);
    txt(titulo, Idioma.t(dados.getString("chaveGaveta", ""), dados.getString("gaveta", "")), DX + 18, DY + 14,
        BRASS_LIGHT);
    float topo = DY + 56;
    if (roteiro.modo() == Roteiro.Modo.LENTE) topo = lentes(g, DX + 18, topo, DW - 36) + 10;
    rodape(g);
    sr.end();
    desenharTextos();

    float base = DY + DH - RODAPE, visivel = base - topo;
    rolagem = Math.max(0, Math.min(rolagem, Math.max(0, alturaDoConteudo - visivel)));
    fila.clear();
    int antes = alvos.size();
    tela.recortar(DX + 1, topo, DW - 2, visivel);
    sr.begin(ShapeRenderer.ShapeType.Filled);
    alturaDoConteudo = corpo(g, DX + 18, topo - rolagem, DW - 36) - (topo - rolagem);
    sr.end();
    desenharTextos();
    tela.soltarRecorte();
    // o que rolou para fora não recebe clique
    for (int i = alvos.size() - 1; i >= antes; i--) {
      float[] a = alvos.get(i);
      if (a[1] + a[3] < topo || a[1] > base) {
        alvos.remove(i);
        acoes.remove(i);
      }
    }
    if (alturaDoConteudo > visivel) {
      sr.begin(ShapeRenderer.ShapeType.Filled);
      float frac = visivel / alturaDoConteudo;
      float by = topo + (visivel - visivel * frac) * (rolagem / (alturaDoConteudo - visivel));
      g.fillStyle(BRASS, 0.7f);
      g.fillRect(DX + DW - 7, by, 4, visivel * frac);
      sr.end();
    }
  }

  private void desenharTextos() {
    lote.begin();
    for (Texto t : fila) {
      t.f().setColor(new Color(((t.cor() >> 16) & 0xff) / 255f, ((t.cor() >> 8) & 0xff) / 255f,
          (t.cor() & 0xff) / 255f, 1));
      if (t.largura() > 0) t.f().draw(lote, t.s(), t.x(), t.y(), t.largura(), Align.left, true);
      else t.f().draw(lote, t.s(), t.x(), t.y());
    }
    lote.end();
    Gdx.gl.glEnable(GL20.GL_BLEND);   // o lote.end() desliga
  }

  /** O palco: o céu do .stage-wrap (o canvas é transparente) e o cenário por cima. */
  private void palco(Pincel g) {
    int[][] ceu = roteiro.ceu();
    int faixas = 90;
    for (int i = 0; i < faixas; i++) {
      float p = i * 100f / faixas;
      int k = 0;
      while (k < ceu.length - 2 && p > ceu[k + 1][0]) k++;
      float t = (p - ceu[k][0]) / (ceu[k + 1][0] - ceu[k][0]);
      g.fillStyle(mistura(ceu[k][1], ceu[k + 1][1], Math.max(0, Math.min(1, t))), 1);
      g.fillRect(PX, PY + PH * i / faixas, PW, PH / faixas + 1);
    }
    g.save();
    g.translateCanvas(PX, PY);
    g.scaleCanvas(PW / 900f, PW / 900f);
    roteiro.cenario().desenhar(g, lado == null ? "-" : lado, tempo);
    g.restore();
    // os rótulos de contagem (texto do Phaser: Georgia em negrito, contorno
    // escuro de 4 px, centrado) — aqui nas fontes do jogo
    float k = PW / 900f;
    for (Object[] r : roteiro.rotulos()) {
      String s = (String) r[2];
      medida.setText(rotulo, s);
      // a cor já vem na fonte (o contorno é dela): branco não tinge
      txt(rotulo, s, PX + (Float) r[0] * k - medida.width / 2, PY + (Float) r[1] * k - medida.height / 2 - 3, 0xffffff);
    }
  }

  private static int mistura(int a, int b, float t) {
    int r = Math.round(((a >> 16) & 0xff) * (1 - t) + ((b >> 16) & 0xff) * t);
    int gg = Math.round(((a >> 8) & 0xff) * (1 - t) + ((b >> 8) & 0xff) * t);
    int bb = Math.round((a & 0xff) * (1 - t) + (b & 0xff) * t);
    return (r << 16) | (gg << 8) | bb;
  }

  /** Os chips do HUD da leitura corrente, embaixo do palco. */
  private void hud(Pincel g) {
    if (lado == null) return;
    float x = PX, y = PY + PH + 16, w = 300, h = 54;
    for (Roteiro.Chip ch : roteiro.hud().get(lado)) {
      g.fillStyle(0x181006, 0.85f);
      g.fillRect(x, y, w, h);
      g.lineStyle(1, BRASS, 1);
      g.strokeRect(x, y, w, h);
      txt(pequeno, html(ch.rotulo()), x + 10, y + 6, CREAM_DIM);
      Object v = hud.get(lado + "." + ch.campo());
      if (ch.medidor()) {
        float pct = v == null ? ch.inicial() : (Float) v;
        int cor = v == null || ch.cor() == null ? ch.corInicial() : ch.cor().apply(pct);
        g.fillStyle(0x000000, 0.5f);
        g.fillRect(x + 10, y + 32, w - 20, 9);
        g.fillStyle(cor, 1);
        g.fillRect(x + 10, y + 32, (w - 20) * pct / 100f, 9);
      } else {
        txt(texto, v == null ? ch.inicialTexto() : (String) v, x + 10, y + 26, BRASS_LIGHT);
      }
      x += w + 12;
    }
  }

  /** A troca de leitura (.lens-switch): os dois botões do HTML, o ativo em latão. */
  private float lentes(Pincel g, float x, float y, float w) {
    float bw = (w - 8) / 2, h = 44;
    String[] ids = {"colonial", "kaingang"};
    for (int i = 0; i < 2; i++) {
      String l = ids[i];
      boolean ativo = l.equals(lado);
      float bx = x + i * (bw + 8);
      g.fillStyle(ativo ? BRASS : WOOD_DARK, 1);
      g.fillRect(bx, y, bw, h);
      g.lineStyle(1, ativo ? BRASS_LIGHT : BRASS, 1);
      g.strokeRect(bx, y, bw, h);
      bloco(pequeno, plano(html("#btn-" + l)), bx + 8, y + 5, bw - 16, ativo ? INK : CREAM);
      alvo(bx, y, bw, h, () -> escolherLado(l));
    }
    return y + h;
  }

  private void rodape(Pincel g) {
    float y = DY + DH - RODAPE + 12, x = DX + 18, w = DW - 36;
    boolean pronto = escolha >= 0;
    botao(g, x, y, w, 40, pronto ? Idioma.t("pc.voltarMapaCampanha", "Voltar ao mapa da campanha")
        : Idioma.t("pc.voltarMapaEsc", "Voltar ao mapa (Esc)"), pronto, aoSair);
  }

  private void botao(Pincel g, float x, float y, float w, float h, String rotulo, boolean principal,
                     Runnable acao) {
    g.fillStyle(principal ? BRASS : WOOD_DARK, 1);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, principal ? BRASS_LIGHT : BRASS, 1);
    g.strokeRect(x, y, w, h);
    medida.setText(botaoF, rotulo);
    txt(botaoF, rotulo, x + (w - medida.width) / 2, y + (h - medida.height) / 2 - 3, principal ? INK : CREAM);
    alvo(x, y, w, h, acao);
  }

  /** Um botão de escolha: o número (a tecla), o rótulo e o tag por baixo. Devolve a altura. */
  private float escolhaBtn(Pincel g, float x, float y, float w, int n, String rotulo, String tag, Runnable acao) {
    float hr = altura(texto, rotulo, w - 48), ht = altura(pequeno, tag, w - 48);
    float h = 14 + hr + 6 + ht + 12;
    g.fillStyle(WOOD_LIGHT, 1);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, BRASS, 1);
    g.strokeRect(x, y, w, h);
    txt(botaoF, String.valueOf(n), x + 12, y + 12, BRASS_LIGHT);
    bloco(texto, rotulo, x + 36, y + 12, w - 48, CREAM);
    bloco(pequeno, tag, x + 36, y + 12 + hr + 6, w - 48, CREAM_DIM);
    alvo(x, y, w, h, acao);
    return h;
  }

  /** Um papel (carta): fundo de pergaminho, tinta escura. */
  private float papel(Pincel g, float x, float y, float w, String rotulo, String corpo) {
    List<String[]> s = new ArrayList<>();
    s.add(new String[] {rotulo, corpo});
    return papel(g, x, y, w, s);
  }

  /** Um papel em seções (a revelação): cada rótulo em vermelho, o texto em tinta. */
  private float papel(Pincel g, float x, float y, float w, List<String[]> secoes) {
    float h = 10;
    for (String[] sc : secoes) {
      if (sc[0] != null) h += altura(pequeno, sc[0].toUpperCase(), w - 24) + 6;
      h += altura(texto, sc[1], w - 24) + 14;
    }
    g.fillStyle(PARCH, 1);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, WOOD_DARK, 1);
    g.strokeRect(x, y, w, h);
    float yy = y + 10;
    for (String[] sc : secoes) {
      if (sc[0] != null) {
        txt(pequeno, sc[0].toUpperCase(), x + 12, yy, RUBRO);
        yy += altura(pequeno, sc[0].toUpperCase(), w - 24) + 6;
      }
      yy += bloco(texto, sc[1], x + 12, yy, w - 24, INK) + 14;
    }
    return h;
  }

  /** O corpo do painel das cenas SIMPLES: o texto e as escolhas do HTML. */
  private float corpoSimples(Pincel g, float x, float y, float w) {
    y += bloco(texto, plano(html(".caption")), x, y, w, CREAM_DIM) + 12;
    y += papel(g, x, y, w, null, plano(html(".letter"))) + 14;
    if (escolha < 0) {
      y += bloco(texto, plano(html(".prompt")), x, y, w, CREAM) + 14;
      List<String> chaves = chavesDasEscolhas();
      for (int i = 0; i < chaves.size(); i++) {
        String[] b = botaoDoHtml("[data-choice=\"" + chaves.get(i) + "\"] > span:not(.icon)");
        int n = i;
        y += escolhaBtn(g, x, y, w, i + 1, b[0], b[1], () -> decidir(n)) + 8;
      }
      return y;
    }
    JsonValue o = resultado();
    y += bloco(texto, plano(o.getString("text")), x, y, w, CREAM) + 8;
    y += bloco(pequeno, o.getString("delta"), x, y, w, BRASS_LIGHT) + 14;
    y += papel(g, x, y, w, secoes(html(".reveal"))) + 14;
    botao(g, x, y, w, 36, plano(html("#again-btn")), false, this::tentarOutra);
    return y + 44;
  }

  /** O corpo do painel, de cima para baixo; devolve onde acabou. */
  private float corpo(Pincel g, float x, float y, float w) {
    if (roteiro.modo() == Roteiro.Modo.SIMPLES) return corpoSimples(g, x, y, w);
    if (lado == null) {
      y += bloco(texto, plano(html("#side-select .prompt")), x, y, w, CREAM) + 16;
      for (int i = 0; i < 2; i++) {
        String l = i == 0 ? "colonial" : "kaingang";
        String[] b = botaoDeLado(l);
        y += escolhaBtn(g, x, y, w, i + 1, b[0], b[1], () -> escolherLado(l)) + 10;
      }
      return y;
    }
    JsonValue s = lado();
    if (s.has("banner")) {
      // a faixa do lado travado (Decisão 6)
      String banner = s.getString("banner");
      float hb = altura(pequeno, banner, w - 20) + 14;
      g.fillStyle(0x6b1f12, 0.9f);
      g.fillRect(x, y, w, hb);
      txt(pequeno, banner, x + 10, y + 6, 0xffd9b0);
      y += hb + 12;
    }
    if (s.has("note")) y += bloco(pequeno, s.getString("note"), x, y, w, CREAM_DIM) + 10;
    y += bloco(texto, s.getString("caption"), x, y, w, CREAM_DIM) + 12;
    y += papel(g, x, y, w, null, s.getString("letter")) + 14;

    if (escolha < 0) {
      y += bloco(texto, s.getString("prompt"), x, y, w, CREAM) + 14;
      JsonValue cs = s.get("choices");
      for (int i = 0; i < cs.size; i++) {
        JsonValue c = cs.get(i);
        int n = i;
        y += escolhaBtn(g, x, y, w, i + 1, c.getString("label"), c.getString("tag"), () -> decidir(n)) + 8;
      }
      return y;
    }
    JsonValue o = s.get("choices").get(escolha).get("outcome");
    y += bloco(texto, o.getString("text"), x, y, w, CREAM) + 8;
    y += bloco(pequeno, o.getString("delta"), x, y, w, BRASS_LIGHT) + 14;
    // os dois rótulos no mesmo papel, como no HTML: o que os registros
    // dizem e o que muda para você
    List<String[]> secs = new ArrayList<>();
    secs.add(new String[] {plano(s.getString("revealLabel")), plano(s.getString("revealText"))});
    secs.add(new String[] {plano(s.getString("changesLabel")), plano(s.getString("changesText"))});
    y += papel(g, x, y, w, secs) + 14;
    String outra = plano(html("#again-btn"));
    if (roteiro.modo() == Roteiro.Modo.LADO) {
      float bw = (w - 10) / 2;
      botao(g, x, y, bw, 36, Idioma.t("ui.tentarOutra", "Tentar outra decisão"), false, this::tentarOutra);
      botao(g, x + bw + 10, y, bw, 36, Idioma.t("pc.recomecar", "Recomeçar do zero"), false, this::recomecar);
      y += 44;
      y += bloco(pequeno, Idioma.t("pc.outraOuRecomecar", "\"{outra}\" volta às três decisões; \"{recomecar}\" esquece esta cena.",
          java.util.Map.of("outra", outra, "recomecar", plano(html("#reset-link")))), x, y, w, CREAM_DIM) + 8;
    } else {
      botao(g, x, y, w, 36, outra, false, this::tentarOutra);
      y += 44;
    }
    return y;
  }

  public void dispose() {
    if (lote != null) lote.dispose();
    for (BitmapFont f : new BitmapFont[] {titulo, texto, pequeno, botaoF, rotulo}) if (f != null) f.dispose();
  }
}
