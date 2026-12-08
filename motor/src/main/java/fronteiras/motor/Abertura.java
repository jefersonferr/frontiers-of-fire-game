package fronteiras.motor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * A ABERTURA — as dez pranchas em sépia do autor e a trilha em laço, antes
 * da primeira tela, como src/shared/abertura.js na web:
 *
 * <ul>
 *   <li>cada prancha fica o tempo do texto que ela tem (8 a 11,5 s), e
 *       passa à seguinte num crossfade de 1,4 s;</li>
 *   <li>enquanto está na tela, a prancha deriva devagar — escala até 1,055
 *       e um deslocamento de 0,9% x 0,6%, alternando o sentido de uma para
 *       a outra (as classes deriva-a e deriva-b do CSS);</li>
 *   <li>atrás da moldura, a mesma prancha desfocada e escurecida (o filtro
 *       do CSS vem aplicado no arquivo, ver tools/abertura-pc.mjs);</li>
 *   <li>a barra de baixo: o som, os dez pontos (clicáveis) e "Pular
 *       abertura";</li>
 *   <li>clique na prancha, seta para a direita, espaço ou Enter avançam;
 *       seta para a esquerda volta; Esc pula. Entra em 0,6 s e sai em
 *       0,4 s.</li>
 * </ul>
 *
 * Mostra-se só na primeira vez (a preferência "abertura.vista", como o
 * localStorage da web); o menu tem como rever. O texto está desenhado nas
 * pranchas, em português; em inglês, como na web, a tradução entra como
 * legenda numa tira sobre a prancha (abertura.legenda.*, do dicionário do
 * jogo) — não há como traduzir um pixel.
 */
public final class Abertura extends InputAdapter {

  private record Prancha(String nome, int dur) {
  }

  private static final Prancha[] PRANCHAS = {
      new Prancha("01", 8000), new Prancha("02", 11000), new Prancha("03", 10500),
      new Prancha("04", 11000), new Prancha("05", 11000), new Prancha("06", 11000),
      new Prancha("07", 11500), new Prancha("08", 11000), new Prancha("09", 11000),
      new Prancha("10", 9500)};

  private static final float FADE = 1400, ENTRADA = 600, SAIDA = 400;
  private static final int FUNDO = 0x120c05, BRASS = 0xb0863e, BRASS_LIGHT = 0xe0bb6f;
  private static final int CREAM_DIM = 0xc9b98e;
  private static final float BARRA = 56;

  private final Tela tela;
  private final Runnable aoTerminar;
  private SpriteBatch lote;
  private BitmapFont fonte, legendaF;

  /** As chaves das legendas, na ordem das pranchas (o SLIDES do abertura.js). */
  private static final String[] CHAVES = {"capa", "antesDaCoroa", "jesuitas", "duasCoroas", "botelho", "rio1808",
      "cartas", "cartaRegia", "comandante", "mapa"};
  private final GlyphLayout medida = new GlyphLayout();
  private final Texture[] slides = new Texture[PRANCHAS.length];
  private final Texture[] fundos = new Texture[PRANCHAS.length];

  /** O relógio da abertura, em ms. */
  private float t;
  private int atual = -1, saindo = -1;
  private float entrouEm, saiuEm, opacidadeSaindo, progressoSaindo;
  private float fechouEm = -1;
  private boolean fechada;
  // os alvos de clique da barra, em tela virtual
  private float[] btnSom, btnPular;
  private final float[][] pontos = new float[PRANCHAS.length][];

  public Abertura(Tela tela, Runnable aoTerminar) {
    this.tela = tela;
    this.aoTerminar = aoTerminar;
  }

  /** A abertura deve aparecer? Na primeira vez, ou forçada por -Djogo.abertura. */
  public static boolean deveMostrar() {
    String forcado = System.getProperty("jogo.abertura");
    if ("1".equals(forcado) || "true".equals(forcado)) return true;
    if ("0".equals(forcado) || "false".equals(forcado)) return false;
    try {
      return !Som.prefs().getBoolean("abertura.vista", false);
    } catch (RuntimeException e) {
      return true;
    }
  }

  public void criar(OrthographicCamera ortho) {
    lote = new SpriteBatch();
    lote.setProjectionMatrix(ortho.combined);
    FreeTypeFontGenerator fell = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/IMFellEnglishSC.ttf"));
    fonte = Hud.fonte(fell, 17, "áàâãéêíóôõúçÁÉÍÓÚÇ");
    fell.dispose();
    FreeTypeFontGenerator gara = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/EBGaramond.ttf"));
    legendaF = Hud.fonte(gara, 22, "áàâãéêíóôõúçÁÉÍÓÚÇ—–’“”");
    gara.dispose();
    carregar(0);
    carregar(1);
    Som.tocarAbertura();
    comecar();
  }

  /** Põe a primeira prancha — sem tela, para o teste conferir o relógio. */
  void comecar() {
    ir(0);
  }

  /** Carrega uma prancha e o seu fundo — na hora de precisar, como a fila da web. */
  private void carregar(int i) {
    if (lote == null || i < 0 || i >= PRANCHAS.length || slides[i] != null) return;   // sem tela (teste)
    slides[i] = new Texture(Gdx.files.classpath("abertura/slide-" + PRANCHAS[i].nome() + ".jpg"), true);
    slides[i].setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
    fundos[i] = new Texture(Gdx.files.classpath("abertura/fundo-" + PRANCHAS[i].nome() + ".jpg"));
    fundos[i].setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
  }

  private void ir(int ix) {
    if (fechada) return;
    if (ix >= PRANCHAS.length) { fechar(); return; }
    if (ix < 0) ix = 0;
    if (ix == atual) return;
    if (atual >= 0) {
      saindo = atual;
      opacidadeSaindo = opacidade(atual);
      progressoSaindo = deriva(atual);
      saiuEm = t;
    }
    atual = ix;
    entrouEm = t;
    carregar(ix);
    carregar(ix + 1);
    carregar(ix + 2);
  }

  /** A abertura está aberta (ainda não terminou de sair)? */
  public boolean ativa() {
    return fechouEm < 0 || t - fechouEm < SAIDA;
  }

  public void fechar() {
    if (fechada) return;
    fechada = true;
    fechouEm = t;
    try {
      Som.prefs().putBoolean("abertura.vista", true).flush();
    } catch (RuntimeException e) { /* sem onde gravar */ }
    Som.pararAbertura();
  }

  // ----------------------------------------------------------- tempo

  /** ease-in-out do CSS, aproximado por smoothstep. */
  private static float suave(float k) {
    k = Math.max(0, Math.min(1, k));
    return k * k * (3 - 2 * k);
  }

  private float opacidade(int i) {
    if (i == atual) return suave((t - entrouEm) / FADE);
    if (i == saindo) return opacidadeSaindo * (1 - suave((t - saiuEm) / FADE));
    return 0;
  }

  /** Quanto a prancha já derivou: linear, ao longo do tempo dela mais o fade. */
  private float deriva(int i) {
    if (i == atual) return Math.min(1, (t - entrouEm) / (PRANCHAS[i].dur() + FADE));
    if (i == saindo) return Math.min(1, progressoSaindo + (t - saiuEm) / (PRANCHAS[i].dur() + FADE));
    return 0;
  }

  public void atualizar(float dtMs) {
    // um salto grande (foto, engasgo) anda em passos: a troca de prancha cai
    // na hora certa, e o fade da seguinte já começa contado
    while (dtMs > 0) {
      float d = Math.min(50, dtMs);
      dtMs -= d;
      t += d;
      if (!fechada && atual >= 0 && t - entrouEm >= PRANCHAS[atual].dur()) ir(atual + 1);
    }
    if (fechada && !ativa() && aoTerminar != null && !aoTerminarDisparado) {
      Runnable r = aoTerminar;
      aoTerminarDisparado = true;
      r.run();
    }
  }

  private boolean aoTerminarDisparado;

  // ------------------------------------------------------------ desenho

  public void desenhar(ShapeRenderer sr, Pincel g) {
    if (aoTerminarDisparado) return;
    float W = Campo.VIEW_W, H = Campo.VIEW_H;
    // a moldura: 16:9, no máximo do tamanho nativo, dentro do palco
    float pad = Math.max(10, Math.min(34, Math.min(W, H) * 0.022f));
    float palcoH = H - BARRA;
    float mw = Math.min(Math.min(W - 2 * pad, 1664), (palcoH - 2 * pad) * 1664f / 936f);
    float mh = mw * 936f / 1664f;
    float mx = (W - mw) / 2, my = (palcoH - mh) / 2;
    float geral = fechada ? 1 - suave((t - fechouEm) / SAIDA) : suave(t / ENTRADA);

    Gdx.gl.glEnable(GL20.GL_BLEND);   // o lote.end() desliga
    sr.begin(ShapeRenderer.ShapeType.Filled);
    g.fillStyle(FUNDO, 1);
    g.fillRect(0, 0, W, H);
    sr.end();

    lote.begin();
    lote.enableBlending();
    // o fundo desfocado, cobrindo a tela com folga (inset -4% no CSS), a 85%
    for (int i : new int[] {saindo, atual}) {
      if (i < 0 || fundos[i] == null) continue;
      float a = opacidade(i) * 0.85f * geral;
      if (a <= 0) continue;
      lote.setColor(1, 1, 1, a);
      float fw = W * 1.08f, fh = H * 1.08f;
      // object-fit: cover
      float esc = Math.max(fw / fundos[i].getWidth(), fh / fundos[i].getHeight());
      float dw = fundos[i].getWidth() * esc, dh = fundos[i].getHeight() * esc;
      lote.draw(fundos[i], (W - dw) / 2, (H - dh) / 2, dw, dh, 0, 0,
          fundos[i].getWidth(), fundos[i].getHeight(), false, true);
    }
    lote.end();

    // a moldura: fundo escuro e borda de latão de 2 px
    Gdx.gl.glEnable(GL20.GL_BLEND);   // o lote.end() desliga
    sr.begin(ShapeRenderer.ShapeType.Filled);
    // box-shadow 0 10px 40px rgba(0,0,0,.45): camadas que se alargam e somem
    for (int c = 14; c >= 1; c--) {
      float r = c * 3f;
      g.fillStyle(0x000000, 0.028f * geral);
      g.fillRect(mx - r, my + 10 - r, mw + 2 * r, mh + 2 * r);
    }
    g.fillStyle(FUNDO, geral);
    g.fillRect(mx, my, mw, mh);
    sr.end();

    lote.begin();
    for (int i : new int[] {saindo, atual}) {
      if (i < 0 || slides[i] == null) continue;
      float a = opacidade(i) * geral;
      if (a <= 0) continue;
      // deriva: scale(1 + 0,055k) translate(±0,9%k, ±0,6%k), em volta do centro
      float k = deriva(i);
      float s = 1 + 0.055f * k;
      float sinal = (i % 2 == 0) ? -1 : 1;   // deriva-a nas pares (0, 2...), deriva-b nas ímpares
      float tx = sinal * 0.009f * k, ty = sinal * 0.006f * k;
      float u0 = 0.5f - 0.5f / s - tx, u1 = 0.5f + 0.5f / s - tx;
      float v0 = 0.5f - 0.5f / s - ty, v1 = 0.5f + 0.5f / s - ty;
      lote.setColor(1, 1, 1, a);
      // a câmera é de Y para baixo: v cresce para baixo também
      lote.draw(slides[i], mx, my, mw, mh, u0, v0, u1, v1);
    }
    lote.end();

    // a legenda, só em inglês (o português está desenhado na prancha): a tira
    // em degradê no pé da moldura e o texto centrado, até 68 letras de largura
    String leg = atual >= 0 && Idioma.traduzindo() ? Idioma.t("abertura.legenda." + CHAVES[atual], "") : "";
    if (!leg.isEmpty() && legendaF != null) {
      float lw = Math.min(mw - 120, 760);
      GlyphLayout gl = new GlyphLayout(legendaF, leg, Color.WHITE, lw, com.badlogic.gdx.utils.Align.center, true);
      float th = gl.height + 34 + 18, ty = my + mh - th;
      float a = opacidade(atual) * geral;
      Gdx.gl.glEnable(GL20.GL_BLEND);
      sr.begin(ShapeRenderer.ShapeType.Filled);
      // linear-gradient(transparente 0%, rgba(18,12,5,.78) 55%)
      for (int k = 0; k < 24; k++) {
        float f = (k + 0.5f) / 24, alfa = 0.78f * Math.min(1, f / 0.55f);
        g.fillStyle(0x120c05, alfa * a);
        g.fillRect(mx, ty + th * k / 24f, mw, th / 24f + 0.5f);
      }
      sr.end();
      lote.begin();
      legendaF.setColor(0, 0, 0, 0.9f * a);
      legendaF.draw(lote, leg, mx + (mw - lw) / 2 + 1, ty + 34 + 2, lw, com.badlogic.gdx.utils.Align.center, true);
      legendaF.setColor(0xf1 / 255f, 0xe6 / 255f, 0xc8 / 255f, a);
      legendaF.draw(lote, leg, mx + (mw - lw) / 2, ty + 34, lw, com.badlogic.gdx.utils.Align.center, true);
      lote.end();
    }

    Gdx.gl.glEnable(GL20.GL_BLEND);   // o lote.end() desliga
    sr.begin(ShapeRenderer.ShapeType.Filled);
    g.lineStyle(2, BRASS, geral);
    g.strokeRect(mx, my, mw, mh);
    g.lineStyle(1, BRASS_LIGHT, 0.25f * geral);
    g.strokeRect(mx + 2, my + 2, mw - 4, mh - 4);

    // a barra de baixo
    float by = H - BARRA;
    g.fillStyle(0x000000, 0.45f * geral);
    g.fillRect(0, by, W, BARRA);
    g.fillStyle(BRASS_LIGHT, 0.22f * geral);
    g.fillRect(0, by, W, 1);
    float cy = by + BARRA / 2;
    // o botão de som: a nota, e "som desligado" ao lado quando mudo
    boolean mudo = Som.mudo();
    float sx = 26, sw = mudo ? 160 : 34;
    btnSom = new float[] {sx, cy - 17, sw, 34};
    g.fillStyle(0x000000, 0.35f * geral);
    g.fillRect(sx, cy - 17, sw, 34);
    g.lineStyle(1, mudo ? BRASS : BRASS, (mudo ? 0.4f : 1) * geral);
    g.strokeRect(sx, cy - 17, sw, 34);
    nota(g, sx + 17, cy, mudo ? CREAM_DIM : BRASS_LIGHT, geral);
    // os pontos
    float passo = 17, px0 = W / 2 - (PRANCHAS.length - 1) * passo / 2;
    for (int i = 0; i < PRANCHAS.length; i++) {
      float px = px0 + i * passo;
      pontos[i] = new float[] {px - 8, cy - 8, 16, 16};
      if (i == atual) {
        g.fillStyle(BRASS_LIGHT, geral);
        g.fillCircle(px, cy, 4.5f);
      } else {
        g.lineStyle(1, BRASS, geral);
        g.beginPath();
        for (int k = 0; k <= 24; k++) {
          double a = k * Math.PI * 2 / 24;
          float qx = (float) (px + Math.cos(a) * 4.5), qy = (float) (cy + Math.sin(a) * 4.5);
          if (k == 0) g.moveTo(qx, qy); else g.lineTo(qx, qy);
        }
        g.strokePath();
      }
    }
    // pular
    String pular = Idioma.t("abertura.pular", "Pular abertura");
    medida.setText(fonte, pular);
    float pw = medida.width + 28, pxb = W - 26 - pw;
    btnPular = new float[] {pxb, cy - 17, pw, 34};
    g.fillStyle(0x000000, 0.25f * geral);
    g.fillRect(pxb, cy - 17, pw, 34);
    g.lineStyle(1, BRASS, geral);
    g.strokeRect(pxb, cy - 17, pw, 34);
    sr.end();

    lote.begin();
    fonte.setColor(new Color(0xe0 / 255f, 0xbb / 255f, 0x6f / 255f, geral));
    fonte.draw(lote, pular, pxb + 14, cy - medida.height / 2 - 2);
    if (mudo) {
      fonte.setColor(new Color(0xc9 / 255f, 0xb9 / 255f, 0x8e / 255f, geral));
      fonte.draw(lote, Idioma.t("abertura.somDesligado", "som desligado"), sx + 32, cy - medida.height / 2 - 2);
    }
    lote.end();
  }

  /** A nota musical (as fontes do jogo não têm o ♪): cabeça, haste e bandeira. */
  private static void nota(Pincel g, float x, float y, int cor, float a) {
    g.fillStyle(cor, a);
    g.fillEllipse(x - 3, y + 5, 9, 6.5f);
    g.fillRect(x + 0.6f, y - 8, 1.8f, 13);
    g.beginPath();
    g.moveTo(x + 2.4f, y - 8);
    g.lineTo(x + 7.5f, y - 4);
    g.lineTo(x + 7.5f, y - 1.5f);
    g.lineTo(x + 2.4f, y - 5);
    g.closePath();
    g.fillPath();
  }

  // ----------------------------------------------------------- entrada

  @Override
  public boolean keyDown(int k) {
    if (fechada) return true;
    switch (k) {
      case Input.Keys.ESCAPE -> fechar();
      case Input.Keys.RIGHT, Input.Keys.SPACE, Input.Keys.ENTER, Input.Keys.NUMPAD_ENTER -> ir(atual + 1);
      case Input.Keys.LEFT -> ir(atual - 1);
      default -> {
        return false;
      }
    }
    return true;
  }

  @Override
  public boolean touchUp(int wx, int wy, int pointer, int bt) {
    if (fechada || bt != Input.Buttons.LEFT) return true;
    double[] v = tela == null ? new double[] {wx, wy} : tela.paraVirtual(wx, wy);
    return clicar(v[0], v[1]);
  }

  /** Um clique em tela virtual — separado para o teste. */
  public boolean clicar(double x, double y) {
    if (dentro(btnSom, x, y)) {
      boolean mudo = !Som.mudo();
      Som.definirMudo(mudo);
      if (!mudo) Som.tocarAbertura();
      return true;
    }
    if (dentro(btnPular, x, y)) { fechar(); return true; }
    for (int i = 0; i < pontos.length; i++) {
      if (dentro(pontos[i], x, y)) { ir(i); return true; }
    }
    if (y < Campo.VIEW_H - BARRA) ir(atual + 1);   // clique no palco avança
    return true;
  }

  private static boolean dentro(float[] r, double x, double y) {
    return r != null && x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3];
  }

  public int atual() { return atual; }

  public void dispose() {
    if (lote != null) lote.dispose();
    if (fonte != null) fonte.dispose();
    if (legendaF != null) legendaF.dispose();
    for (Texture x : slides) if (x != null) x.dispose();
    for (Texture x : fundos) if (x != null) x.dispose();
  }
}
