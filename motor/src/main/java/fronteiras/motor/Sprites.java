package fronteiras.motor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;
import fronteiras.sim.Fase1;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * O MATO PINTADO UMA VEZ. Cada árvore do mato da Fase 1 é desenhada com o
 * mesmo {@code Arte.drawVegetacao} de antes — o mesmo traço, o mesmo
 * antisserrilhado (MSAA, como o quadro) — numa célula de uma folha de
 * textura, e dali em diante o quadro só desenha o sprite.
 *
 * <p>Por quê: no pior caso da Fase 1 (o mapa todo destapado, as oito obras de
 * pé) o jar mandava ao GL 3.116 chamadas de desenho e 400 mil vértices por
 * quadro, quase tudo do mato — cada traço translúcido de uma árvore é pintado
 * por stencil, o que obriga a esvaziar o lote antes e depois. Sem o mato o
 * mesmo quadro tem 182 chamadas e anda a 33 fps em vez de 13 (medido sob
 * Xvfb). O mato não muda de um quadro para o outro: pintar uma vez basta,
 * como a {@link CamadaFixa} já faz com o campo da batalha.
 *
 * <p>A célula guarda cor PRÉ-MULTIPLICADA (a mistura de pintura é separada
 * para o alfa), e o sprite é desenhado com (ONE, ONE_MINUS_SRC_ALPHA): é o
 * que dá a mesma composição que o desenho direto. A posição é arredondada ao
 * pixel — o direto usa meio-pixel, e a diferença é de até 0,5 px na árvore.
 *
 * <p>Pinta-se sob demanda, no máximo {@link #ORCAMENTO} por quadro; as
 * árvores que ainda não foram pintadas saem pelo desenho direto, para a
 * câmera nunca esperar (nem a árvore aparecer depois das outras).
 */
final class Sprites implements Disposable {

  private static final int FOLHA = 2048;
  /** Maior célula: a árvore de h = 50 cabe em 70 x 72. */
  private static final int CELULA_MAX = 80;
  static final int ORCAMENTO = 24;
  /** A foto de conferência tira só três quadros: pinta tudo no primeiro. */
  private static final int LIMITE = System.getProperty("jogo.foto") != null ? Integer.MAX_VALUE : ORCAMENTO;

  /** Uma árvore pintada: onde está na folha e onde fica a base dela na célula. */
  record Celula(FrameBuffer folha, TextureRegion regiao, int ancoraX, int ancoraY) {
  }

  private final Tela pintura = new Tela(CELULA_MAX, CELULA_MAX, 8);
  private final ShapeRenderer sr = new ShapeRenderer(8000);
  private final Pincel g = new Pincel(sr);
  private final OrthographicCamera ortho = new OrthographicCamera();
  private final SpriteBatch lote = new SpriteBatch(1200);
  private final List<FrameBuffer> folhas = new ArrayList<>();
  private final Map<Fase1.Mato, Celula> feitas = new IdentityHashMap<>();
  private int cursorX, cursorY, alturaDaLinha;
  private int pintadasNoQuadro;
  private int total;
  private final Tela quadro;

  /** @param quadro a Tela do jogo, que se religa depois de cada pintura */
  Sprites(Tela quadro) {
    this.quadro = quadro;
    ortho.setToOrtho(true, CELULA_MAX, CELULA_MAX);
    sr.setProjectionMatrix(ortho.combined);
  }

  /** Quantas árvores já foram pintadas. */
  int total() {
    return total;
  }

  void novoQuadro() {
    pintadasNoQuadro = 0;
  }

  /** A célula da árvore, se já foi pintada; senão a pinta, se sobra orçamento neste quadro; senão null. */
  Celula obter(Fase1.Mato m) {
    Celula c = feitas.get(m);
    if (c != null || pintadasNoQuadro >= LIMITE) return c;
    pintadasNoQuadro++;
    c = pintar(m);
    feitas.put(m, c);
    total++;
    return c;
  }

  private long tempoPintandoNs;

  /** O que custou pintar tudo o que já foi pintado: "N árvores, X ms cada". */
  String resumo() {
    return total == 0 ? "nenhuma pintada" : String.format(java.util.Locale.ROOT, "%d árvores pintadas em %d folha(s), %.2f ms cada",
        total, folhas.size(), tempoPintandoNs / 1e6 / total);
  }

  /**
   * CONFERE AS CAIXAS: lê as folhas de volta e acusa toda célula cuja borda
   * de 1 px não seja transparente — árvore que passou da caixa e foi cortada.
   * -Djogo.verificarSprites=true imprime o resultado ao fim da medição.
   */
  String verificar(List<Fase1.Mato> todos) {
    for (Fase1.Mato m : todos) {
      if (!feitas.containsKey(m)) {
        feitas.put(m, pintar(m));
        total++;
      }
    }
    int cortadas = 0;
    java.util.Map<FrameBuffer, Pixmap> lidas = new java.util.HashMap<>();
    for (Map.Entry<Fase1.Mato, Celula> e : feitas.entrySet()) {
      Celula c = e.getValue();
      Pixmap px = lidas.computeIfAbsent(c.folha(), fb -> {
        fb.begin();
        Pixmap p = Pixmap.createFromFrameBuffer(0, 0, FOLHA, FOLHA);
        fb.end();
        return p;
      });
      TextureRegion r = c.regiao();
      int x0 = r.getRegionX(), w = r.getRegionWidth(), h = r.getRegionHeight();
      // a região guarda a linha de baixo da célula, contada de baixo — e o Pixmap lido do GL também
      int yTopo = r.getRegionY();
      boolean sujo = false;
      for (int i = 0; i < w && !sujo; i++) {
        sujo = (px.getPixel(x0 + i, yTopo) & 0xff) != 0 || (px.getPixel(x0 + i, yTopo + h - 1) & 0xff) != 0;
      }
      for (int j = 0; j < h && !sujo; j++) {
        sujo = (px.getPixel(x0, yTopo + j) & 0xff) != 0 || (px.getPixel(x0 + w - 1, yTopo + j) & 0xff) != 0;
      }
      if (sujo) cortadas++;
    }
    for (Pixmap p : lidas.values()) p.dispose();
    return cortadas + " de " + feitas.size() + " células com a borda suja (árvore cortada)";
  }

  /** Grava a primeira folha (a que tem mais árvores) num PNG, com o fundo cinza para o alfa aparecer. */
  void salvarFolha(String arquivo) {
    if (folhas.isEmpty()) return;
    FrameBuffer fb = folhas.get(0);
    fb.begin();
    Pixmap px = Pixmap.createFromFrameBuffer(0, 0, FOLHA, FOLHA);
    fb.end();
    // o GL lê de baixo para cima; o PNG, de cima para baixo
    Pixmap certo = new Pixmap(FOLHA, FOLHA, Pixmap.Format.RGBA8888);
    for (int y = 0; y < FOLHA; y++) {
      for (int x = 0; x < FOLHA; x++) certo.drawPixel(x, y, px.getPixel(x, FOLHA - 1 - y));
    }
    com.badlogic.gdx.graphics.PixmapIO.writePNG(Gdx.files.absolute(arquivo), certo);
    px.dispose();
    certo.dispose();
  }

  private Celula pintar(Fase1.Mato m) {
    long t0 = System.nanoTime();
    float h = (float) m.h();
    // a caixa de qualquer das três formas (araucária, pinheiro, arbusto) com folga
    int meia = (int) Math.ceil(0.62 * h) + 4, acima = (int) Math.ceil(1.1 * h) + 4,
        abaixo = (int) Math.ceil(0.12 * h) + 6;
    int cw = 2 * meia, ch = acima + abaixo;
    if (cw > CELULA_MAX || ch > CELULA_MAX) {
      throw new IllegalStateException("célula de " + cw + "x" + ch + " não cabe em " + CELULA_MAX + " (h=" + h + ")");
    }
    // um lugar na folha: prateleiras, da esquerda para a direita
    if (folhas.isEmpty() || cursorX + cw > FOLHA) {
      if (!folhas.isEmpty() && cursorX + cw > FOLHA) {
        cursorX = 0;
        cursorY += alturaDaLinha;
        alturaDaLinha = 0;
      }
      if (folhas.isEmpty() || cursorY + ch > FOLHA) novaFolha();
    }
    if (cursorY + ch > FOLHA) novaFolha();
    FrameBuffer folha = folhas.get(folhas.size() - 1);
    int dx = cursorX, dy = cursorY;
    cursorX += cw;
    alturaDaLinha = Math.max(alturaDaLinha, ch);

    pintura.comecar();
    g.novoQuadro();
    Gdx.gl.glClearColor(0f, 0f, 0f, 0f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glEnable(GL20.GL_BLEND);
    // alfa separado: o que sai é cor pré-multiplicada, e o MSAA a resolve certo
    Gdx.gl.glBlendFuncSeparate(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, GL20.GL_ONE,
        GL20.GL_ONE_MINUS_SRC_ALPHA);
    sr.begin(ShapeRenderer.ShapeType.Filled);
    Arte.drawVegetacao(g, m.tipo(), meia, acima, h, 1, m.variante(), 0);
    sr.end();
    pintura.copiarRetangulo(folha.getFramebufferHandle(), cw, ch, dx, dy);
    religar();
    TextureRegion r = new TextureRegion(folha.getColorBufferTexture(), dx, dy, cw, ch);
    tempoPintandoNs += System.nanoTime() - t0;
    return new Celula(folha, r, meia, acima);
  }

  private void novaFolha() {
    FrameBuffer fb = new FrameBuffer(Pixmap.Format.RGBA8888, FOLHA, FOLHA, false);
    fb.getColorBufferTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
    fb.begin();
    Gdx.gl.glClearColor(0, 0, 0, 0);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    fb.end();
    folhas.add(fb);
    cursorX = 0;
    cursorY = 0;
    alturaDaLinha = 0;
  }

  /** Depois de pintar uma célula: o framebuffer do quadro, a janela e a mistura voltam. */
  private void religar() {
    quadro.religar();
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
  }

  /** Desenha os sprites já pintados, na posição de tela (x, y) da base de cada árvore. */
  void desenhar(OrthographicCamera telaOrtho, List<Celula> celulas, List<float[]> posicoes) {
    if (celulas.isEmpty()) return;
    lote.setProjectionMatrix(telaOrtho.combined);
    lote.setBlendFunction(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA);
    lote.begin();
    for (int i = 0; i < celulas.size(); i++) {
      Celula c = celulas.get(i);
      float[] p = posicoes.get(i);
      // a região guarda as linhas de baixo para cima e a projeção cresce para
      // baixo: as duas inversões se anulam (como na CamadaFixa)
      lote.draw(c.regiao(), Math.round(p[0]) - c.ancoraX(), Math.round(p[1]) - c.ancoraY(),
          c.regiao().getRegionWidth(), c.regiao().getRegionHeight());
    }
    lote.end();
    // o SpriteBatch desliga a mistura ao terminar
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
  }

  @Override
  public void dispose() {
    pintura.dispose();
    sr.dispose();
    lote.dispose();
    for (FrameBuffer f : folhas) f.dispose();
  }
}
