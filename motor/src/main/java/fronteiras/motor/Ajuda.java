package fronteiras.motor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.nio.charset.StandardCharsets;

/**
 * A TELA DE AJUDA (F1): o "como jogar" do jogo, no PC.
 *
 * <p>A batalha e a Fase 1 do jogo trazem, cada uma, um parágrafo de
 * instruções (o {@code #instructions} da cena 06 e o {@code #t-instrucoes}
 * da 11). Sem ele o jogador do PC não sabia que Alt+clique seleciona todos
 * do mesmo tipo, que o trabalhador espera ordem ou que a araucária tem duas
 * escolhas. O texto é o do jogo — o português vem de {@code ajuda.json},
 * gravado das cenas pelo {@code tools/textos-ajuda.mjs}, e o inglês é o do
 * dicionário do jogo ({@code s06.instrucoes}, {@code f1.instrucoes}), conferido
 * contra a página aberta em inglês —; as teclas que só o PC tem vão numa
 * linha à parte.
 *
 * <p>Abre sozinha na primeira vez que se entra na batalha e na Fase 1
 * (preferência guardada, como a abertura) e a qualquer momento com F1; o
 * jogo fica parado enquanto ela está aberta.
 */
public final class Ajuda implements Disposable {

  /** As duas telas que têm ajuda: a chave do dicionário e o nome da preferência. */
  public enum Tela {
    BATALHA("s06", "ajuda.vista.batalha"), FASE1("f1", "ajuda.vista.fase1");

    final String chave, preferencia;

    Tela(String chave, String preferencia) {
      this.chave = chave;
      this.preferencia = preferencia;
    }
  }

  private static JsonValue portugues;

  private static JsonValue portugues() {
    if (portugues == null) {
      try (var in = Ajuda.class.getResourceAsStream("/ajuda.json")) {
        portugues = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
      } catch (Exception e) {
        throw new IllegalStateException("ajuda.json ausente — rode node tools/textos-ajuda.mjs --exportar", e);
      }
    }
    return portugues;
  }

  /** O HTML das instruções no idioma corrente: o do jogo, em inglês pela chave dele. */
  public static String html(Tela t) {
    return Idioma.t(t.chave + ".instrucoes", portugues().getString(t.chave));
  }

  /**
   * O HTML do jogo como texto com marcas da libGDX: {@code <strong>} vira
   * a cor de destaque, {@code <br>} vira quebra de linha, e as entidades
   * voltam. {@code [} do texto é escapado.
   */
  public static String paraMarcas(String html) {
    String s = html.replace("[", "[[").replace("<br>", "\n").replace("<br/>", "\n");
    s = s.replace("<strong>", "[#e0bb6f]").replace("</strong>", "[]");
    s = s.replaceAll("</?(em|b|i)>", "").replaceAll("<[^>]+>", "");
    return s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").trim();
  }

  /** As teclas que o PC acrescenta ao texto do jogo, por tela. */
  static String teclas(Tela t) {
    return t == Tela.BATALHA
        ? Idioma.t("pc.teclasBatalha", "Espaço pausa · P abre e fecha o portão · T todos do mesmo tipo · "
            + "F11 tela cheia · M música · Esc volta ao mapa")
        : Idioma.t("pc.teclasFase1", "Espaço pausa · H esconde o painel · 1, 2 e 3 a intensidade · T marca todos · "
            + "F11 tela cheia · M música · Esc volta ao mapa");
  }

  private static final int BRASS = 0xb0863e, BRASS_LIGHT = 0xe0bb6f, WOOD = 0x3a2814, CREAM = 0xf1e6c8,
      CREAM_DIM = 0xc9b98e;

  private BitmapFont titulo, corpo, corpoMenor, rodape;
  private SpriteBatch lote;
  private OrthographicCamera ortho;
  private final GlyphLayout medida = new GlyphLayout();
  private Tela aberta;
  /** Para a batalha e a Fase 1 não tratarem a tecla que fechou como ordem delas. */
  private boolean fechouNesteQuadro;

  public void criar(OrthographicCamera ortho) {
    this.ortho = ortho;
    lote = new SpriteBatch();
    lote.setProjectionMatrix(ortho.combined);
    String acentos = "áàâãéêíóôõúüçÁÀÂÃÉÊÍÓÔÕÚÇ—–·×“”‘’";
    FreeTypeFontGenerator fell = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/IMFellEnglishSC.ttf"));
    FreeTypeFontGenerator gara = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/EBGaramond.ttf"));
    titulo = Hud.fonte(fell, 38, acentos);
    corpo = Hud.fonte(gara, 22, acentos);
    corpoMenor = Hud.fonte(gara, 19, acentos);
    rodape = Hud.fonte(gara, 18, acentos);
    corpo.getData().markupEnabled = true;
    corpoMenor.getData().markupEnabled = true;
    fell.dispose();
    gara.dispose();
  }

  public boolean aberta() {
    return aberta != null;
  }

  /** A tecla que fechou foi a deste quadro? Consome o aviso. */
  public boolean fechouAgora() {
    boolean f = fechouNesteQuadro;
    fechouNesteQuadro = false;
    return f;
  }

  public void abrir(Tela t) {
    aberta = t;
    fechouNesteQuadro = false;
  }

  public void fechar() {
    if (aberta == null) return;
    // a primeira vez fica guardada: depois disso só abre com F1
    if (System.getProperty("jogo.foto") == null) {
      try {
        Som.prefs().putBoolean(aberta.preferencia, true).flush();
      } catch (RuntimeException e) {
        // sem onde gravar: abre de novo na próxima
      }
    }
    aberta = null;
    fechouNesteQuadro = true;
  }

  /** Nunca viu a ajuda desta tela? */
  public static boolean primeiraVez(Tela t) {
    try {
      return !Som.prefs().getBoolean(t.preferencia, false);
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** O painel e o texto, sobre o quadro que já está desenhado. */
  public void desenhar(ShapeRenderer sr, Pincel g) {
    if (aberta == null) return;
    float W = Campo.VIEW_W, H = Campo.VIEW_H;
    float pw = 1300, px = (W - pw) / 2, pad = 40, larguraTexto = pw - 2 * pad;
    String marcas = paraMarcas(html(aberta));
    // a maior das duas fontes em que o texto cabe
    BitmapFont f = corpo;
    medida.setText(f, marcas, Color.WHITE, larguraTexto, Align.left, true);
    if (medida.height > 560) {
      f = corpoMenor;
      medida.setText(f, marcas, Color.WHITE, larguraTexto, Align.left, true);
    }
    float alturaTexto = medida.height;
    String teclas = teclas(aberta);
    GlyphLayout lt = new GlyphLayout(rodape, teclas, Color.WHITE, larguraTexto, Align.left, true);
    float ph = pad + 54 + 20 + alturaTexto + 24 + lt.height + 36 + 28 + pad;
    float py = Math.max(30, (H - ph) / 2);

    Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
    sr.begin(ShapeRenderer.ShapeType.Filled);
    g.fillStyle(0x000000, 0.7f);
    g.fillRect(0, 0, W, H);
    g.fillStyle(WOOD, 0.98f);
    g.fillRect(px, py, pw, ph);
    g.fillStyle(BRASS, 0.5f);
    g.fillRect(px + pad, py + pad + 54 + 6, larguraTexto, 1);
    g.fillRect(px + pad, py + pad + 54 + 20 + alturaTexto + 12, larguraTexto, 1);
    g.lineStyle(2, BRASS, 1);
    g.strokeRect(px, py, pw, ph);
    sr.end();

    lote.setProjectionMatrix(ortho.combined);
    lote.begin();
    float y = py + pad;
    titulo.setColor(hex(BRASS_LIGHT));
    titulo.draw(lote, Idioma.t("pc.ajudaTitulo", "Como jogar"), px + pad, y);
    y += 54 + 20;
    f.setColor(hex(CREAM));
    f.draw(lote, marcas, px + pad, y, larguraTexto, Align.left, true);
    y += alturaTexto + 24;
    rodape.setColor(hex(CREAM_DIM));
    rodape.draw(lote, teclas, px + pad, y, larguraTexto, Align.left, true);
    y += lt.height + 36;
    rodape.setColor(hex(BRASS_LIGHT));
    rodape.draw(lote, Idioma.t("pc.ajudaFechar", "F1, Esc ou clique para fechar"), px + pad, y);
    lote.end();
    // o SpriteBatch desliga a mistura ao terminar
    Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
  }

  private static Color hex(int rgb) {
    return new Color(((rgb >> 16) & 0xff) / 255f, ((rgb >> 8) & 0xff) / 255f, (rgb & 0xff) / 255f, 1);
  }

  @Override
  public void dispose() {
    if (lote != null) lote.dispose();
    for (BitmapFont f : new BitmapFont[] {titulo, corpo, corpoMenor, rodape}) if (f != null) f.dispose();
  }
}
