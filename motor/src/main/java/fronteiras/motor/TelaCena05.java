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
import java.util.List;

/**
 * A DECISÃO 6 — "Com quem se alinhar" (cena 05) — no PC.
 *
 * <p>O texto é o da cena, tirado dela pelo {@code tools/textos-cenas.mjs}
 * para {@code cenas/05.json} (os lados com o que o {@code i18n.localize}
 * recebe, e o HTML pelo que o {@code i18n.init} mapeia); o cenário é o
 * {@link Mirante}, conferido por pixels contra o canvas da cena.
 *
 * <p>O fluxo é o da web: escolher o lado — e ele trava —, depois uma das três
 * decisões daquele lado, e o resultado com o que os registros dizem e o que
 * muda para você. A escolha é registrada como no {@code registrarEscolha}
 * (a cena fica concluída e a batalha herda o lado); "Tentar outra decisão"
 * volta às três do mesmo lado, e "Recomeçar do zero" esquece a cena, como o
 * {@code esquecerCena}.
 *
 * <p>O palco fica à esquerda e o painel à direita, como o modo "docado" que
 * a web usa nas cenas narrativas. O painel rola com a roda do mouse.
 */
public final class TelaCena05 extends InputAdapter {

  private static final float W = Campo.VIEW_W, H = Campo.VIEW_H;
  private static final int WOOD = 0x3a2814, WOOD_DARK = 0x201509, WOOD_LIGHT = 0x4d341c;
  private static final int BRASS = 0xb0863e, BRASS_LIGHT = 0xe0bb6f, PARCH = 0xecdfb8;
  private static final int INK = 0x241a0e, CREAM = 0xf1e6c8, CREAM_DIM = 0xc9b98e;
  private static final int VERDE = 0x5c7a3d, AMBAR = 0xb8862f, RUBRO = 0x963826;

  // o palco 16:9 do espaço de projeto (900 x 506) e o painel docado
  private static final float PX = 16, PY = 52, PW = 1056, PH = PW * Mirante.H / Mirante.W;
  private static final float DX = PX + PW + 16, DY = 16, DW = W - DX - 16, DH = H - 32;
  private static final float RODAPE = 64;

  private final Tela tela;
  private final Runnable aoSair;
  private final JsonValue dados;
  private final JsonValue lados;

  /** O lado escolhido ("colonial", "kaingang") ou null. */
  String lado;
  /** A decisão tomada, ou -1. */
  int escolha = -1;
  private float tempo;
  private float rolagem;
  private float alturaDoConteudo;

  // os medidores do HUD, como os estilos iniciais do HTML
  private float aliados = 20, divida = 15, confianca = 50;
  private String ladoBatalha = "—";

  private SpriteBatch lote;
  private BitmapFont titulo, texto, textoItalico, pequeno, botaoF;
  private final GlyphLayout medida = new GlyphLayout();
  private final List<float[]> alvos = new ArrayList<>();
  private final List<Runnable> acoes = new ArrayList<>();
  private final List<Texto> textos = new ArrayList<>();

  private record Texto(BitmapFont f, String s, float x, float y, int cor, float largura) {
  }

  public TelaCena05(Tela tela, Runnable aoSair) {
    this.tela = tela;
    this.aoSair = aoSair;
    this.dados = new JsonReader().parse(Gdx.files == null
        ? new com.badlogic.gdx.files.FileHandle(new java.io.File("src/main/resources/cenas/05.json"))
        : Gdx.files.classpath("cenas/05.json"));
    this.lados = dados.get("localize").get("s05.lados");
  }

  public void criar(OrthographicCamera ortho) {
    lote = new SpriteBatch();
    lote.setProjectionMatrix(ortho.combined);
    String acentos = "áàâãéêíóôõúüçÁÀÂÃÉÊÍÓÔÕÚÇ—–·×“”‘’";
    FreeTypeFontGenerator fell = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/IMFellEnglishSC.ttf"));
    FreeTypeFontGenerator gara = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/EBGaramond.ttf"));
    titulo = Hud.fonte(fell, 24, acentos);
    texto = Hud.fonte(gara, 18, acentos);
    textoItalico = Hud.fonte(gara, 18, acentos);
    pequeno = Hud.fonte(gara, 15, acentos);
    botaoF = Hud.fonte(fell, 18, acentos);
    fell.dispose();
    gara.dispose();
  }

  // ------------------------------------------------------------ o texto da cena

  private String html(String seletor) {
    JsonValue h = dados.get("html").get(seletor);
    return h == null || h.isNull() ? "" : h.asString();
  }

  /** O HTML do jogo em texto: as quebras viram linha, as marcas somem, as entidades voltam. */
  static String plano(String html) {
    return html.replace("<br><br>", "\n\n").replace("<br>", "\n").replaceAll("<[^>]+>", "")
        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").trim();
  }

  /** O botão de lado do HTML: o rótulo antes do span.tag, e o tag. */
  private String[] botaoDeLado(String lado) {
    String h = html("[data-side=\"" + lado + "\"] > span:not(.icon)");
    int i = h.indexOf("<span class=\"tag\">");
    return i < 0 ? new String[] {plano(h), ""} : new String[] {plano(h.substring(0, i)), plano(h.substring(i))};
  }

  JsonValue lado() {
    return lado == null ? null : lados.get(lado);
  }

  // ------------------------------------------------------------ as ações

  void escolherLado(String l) {
    lado = l;
    escolha = -1;
    rolagem = 0;
  }

  void decidir(int i) {
    JsonValue c = lado().get("choices").get(i);
    JsonValue o = c.get("outcome");
    escolha = i;
    rolagem = 0;
    if ("colonial".equals(lado().getString("hud"))) {
      aliados = o.getFloat("allies");
      divida = o.getFloat("debt");
    } else {
      ladoBatalha = o.getString("side");
      confianca = o.getFloat("unity");
    }
    // a Decisão 6 define o lado da batalha: travada, só se desfaz recomeçando
    Progresso.registrarEscolha("05", c.getString("id"), lado().getString("hud"));
  }

  void tentarOutra() {
    escolherLado(lado);
  }

  void recomecar() {
    lado = null;
    escolha = -1;
    rolagem = 0;
    aliados = 20;
    divida = 15;
    confianca = 50;
    ladoBatalha = "—";
    Progresso.esquecerCena("05");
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
    // 1, 2, 3: os botões do painel, na ordem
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
    textos.add(new Texto(f, s, x, y, cor, 0));
  }

  private float altura(BitmapFont f, String s, float largura) {
    if (s.isEmpty()) return 0;
    medida.setText(f, s, Color.WHITE, largura, Align.left, true);
    return medida.height;
  }

  private float bloco(BitmapFont f, String s, float x, float y, float largura, int cor) {
    textos.add(new Texto(f, s, x, y, cor, largura));
    return altura(f, s, largura);
  }

  private void alvo(float x, float y, float w, float h, Runnable acao) {
    alvos.add(new float[] {x, y, w, h});
    acoes.add(acao);
  }

  public void desenhar(ShapeRenderer sr, Pincel g) {
    alvos.clear();
    acoes.clear();
    textos.clear();

    Gdx.gl.glEnable(GL20.GL_BLEND);
    sr.begin(ShapeRenderer.ShapeType.Filled);
    g.fillStyle(WOOD_DARK, 1);
    g.fillRect(0, 0, W, H);
    sr.end();
    // o palco é recortado como o canvas da web: as araucárias da borda
    // (x = -20 e x = 900) passavam para fora do quadro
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
    txt(pequeno, html(".dateline .date"), PX + 210, 18, CREAM_DIM);
    sr.end();
    desenharTextos();

    // o painel: o corpo rola, recortado; o título e o rodapé ficam
    textos.clear();
    sr.begin(ShapeRenderer.ShapeType.Filled);
    g.fillStyle(WOOD, 1);
    g.fillRect(DX, DY, DW, DH);
    g.lineStyle(1, BRASS, 1);
    g.strokeRect(DX, DY, DW, DH);
    String tit = dados.getString("gaveta", "");
    txt(titulo, tit, DX + 18, DY + 14, BRASS_LIGHT);
    rodape(g);
    sr.end();
    desenharTextos();

    float topo = DY + 56, base = DY + DH - RODAPE;
    float visivel = base - topo;
    rolagem = Math.max(0, Math.min(rolagem, Math.max(0, alturaDoConteudo - visivel)));
    textos.clear();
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
      // a barra de rolagem, para dizer que há mais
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
    for (Texto t : textos) {
      t.f().setColor(new Color(((t.cor() >> 16) & 0xff) / 255f, ((t.cor() >> 8) & 0xff) / 255f,
          (t.cor() & 0xff) / 255f, 1));
      if (t.largura() > 0) t.f().draw(lote, t.s(), t.x(), t.y(), t.largura(), Align.left, true);
      else t.f().draw(lote, t.s(), t.x(), t.y());
    }
    lote.end();
    Gdx.gl.glEnable(GL20.GL_BLEND);   // o lote.end() desliga
  }

  /** O palco: o céu do .stage-wrap (o canvas é transparente) e o mirante por cima. */
  private void palco(Pincel g) {
    int[][] ceu = {{0, 0x7ab1da}, {42, 0xb7d6e8}, {60, 0xd8e3d6}, {100, 0xd8e3d6}};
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
    g.scaleCanvas(PW / Mirante.W, PW / Mirante.W);
    Mirante.mirante(g, lado == null ? "-" : lado, tempo);
    g.restore();
  }

  private static int mistura(int a, int b, float t) {
    int r = Math.round(((a >> 16) & 0xff) * (1 - t) + ((b >> 16) & 0xff) * t);
    int gg = Math.round(((a >> 8) & 0xff) * (1 - t) + ((b >> 8) & 0xff) * t);
    int bb = Math.round((a & 0xff) * (1 - t) + (b & 0xff) * t);
    return (r << 16) | (gg << 8) | bb;
  }

  /** Os medidores da cena, embaixo do palco, quando há lado. */
  private void hud(Pincel g) {
    if (lado == null) return;
    float y = PY + PH + 16, w = 300, h = 54;
    if ("colonial".equals(lado)) {
      medidor(g, PX, y, w, h, html("#hud-colonial .hud-chip:nth-of-type(1) .hud-label"), aliados,
          aliados > 60 ? RUBRO : aliados > 35 ? AMBAR : VERDE);
      medidor(g, PX + w + 12, y, w, h, html("#hud-colonial .hud-chip:nth-of-type(2) .hud-label"), divida,
          divida > 60 ? RUBRO : divida > 35 ? AMBAR : (escolha < 0 ? AMBAR : VERDE));
    } else {
      g.fillStyle(0x181006, 0.85f);
      g.fillRect(PX, y, w, h);
      g.lineStyle(1, BRASS, 1);
      g.strokeRect(PX, y, w, h);
      txt(pequeno, html("#hud-kaingang .hud-chip:nth-of-type(1) .hud-label"), PX + 10, y + 6, CREAM_DIM);
      txt(texto, ladoBatalha, PX + 10, y + 26, BRASS_LIGHT);
      medidor(g, PX + w + 12, y, w, h, html("#hud-kaingang .hud-chip:nth-of-type(2) .hud-label"), confianca,
          confianca < 35 ? RUBRO : confianca < 60 ? AMBAR : VERDE);
    }
  }

  private void medidor(Pincel g, float x, float y, float w, float h, String nome, float pct, int cor) {
    g.fillStyle(0x181006, 0.85f);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, BRASS, 1);
    g.strokeRect(x, y, w, h);
    txt(pequeno, nome, x + 10, y + 6, CREAM_DIM);
    g.fillStyle(0x000000, 0.5f);
    g.fillRect(x + 10, y + 32, w - 20, 9);
    g.fillStyle(cor, 1);
    g.fillRect(x + 10, y + 32, (w - 20) * pct / 100f, 9);
  }

  private void rodape(Pincel g) {
    float y = DY + DH - RODAPE + 12, x = DX + 18, w = DW - 36;
    boolean pronto = escolha >= 0;
    botao(g, x, y, w, 40, pronto ? "Voltar ao mapa da campanha" : "Voltar ao mapa (Esc)", pronto, aoSair);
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

  /** Um papel (carta, revelação): fundo de pergaminho, tinta escura. */
  private float papel(Pincel g, float x, float y, float w, String rotulo, String corpo) {
    float hRot = rotulo == null ? 0 : altura(pequeno, rotulo.toUpperCase(), w - 24) + 8;
    float h = 12 + hRot + altura(texto, corpo, w - 24) + 14;
    g.fillStyle(PARCH, 1);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, WOOD_DARK, 1);
    g.strokeRect(x, y, w, h);
    if (rotulo != null) txt(pequeno, rotulo.toUpperCase(), x + 12, y + 10, RUBRO);
    bloco(texto, corpo, x + 12, y + 10 + hRot, w - 24, INK);
    return h;
  }

  /** O corpo do painel, de cima para baixo; devolve onde acabou. */
  private float corpo(Pincel g, float x, float y, float w) {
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
    // a faixa do lado travado
    String banner = s.getString("banner");
    float hb = altura(pequeno, banner, w - 20) + 14;
    g.fillStyle(0x6b1f12, 0.9f);
    g.fillRect(x, y, w, hb);
    txt(pequeno, banner, x + 10, y + 6, 0xffd9b0);
    y += hb + 12;
    y += bloco(textoItalico, s.getString("caption"), x, y, w, CREAM_DIM) + 12;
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
    // dizem e, depois de uma linha, o que muda para você
    String revela = plano(s.getString("revealText")) + "\n\n"
        + plano(s.getString("changesLabel")).toUpperCase() + "\n" + plano(s.getString("changesText"));
    y += papel(g, x, y, w, plano(s.getString("revealLabel")), revela) + 14;
    float bw = (w - 10) / 2;
    botao(g, x, y, bw, 36, plano(html("#again-btn")).replace(" (mesmo lado)", ""), false, this::tentarOutra);
    botao(g, x + bw + 10, y, bw, 36, "Recomeçar do zero", false, this::recomecar);
    y += 44;
    y += bloco(pequeno, "\"" + plano(html("#again-btn")) + "\" volta às três decisões; \""
        + plano(html("#reset-link")) + "\" esquece esta cena.", x, y, w, CREAM_DIM) + 8;
    return y;
  }

  public void dispose() {
    if (lote != null) lote.dispose();
    for (BitmapFont f : new BitmapFont[] {titulo, texto, textoItalico, pequeno, botaoF}) if (f != null) f.dispose();
  }
}
