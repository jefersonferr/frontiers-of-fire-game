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

/**
 * O CAMPO PINTADO UMA VEZ, e só deslocado a cada quadro.
 *
 * Medido na primeira janela do jogo: 2.988 chamadas de desenho por
 * quadro, 2.117 delas do campo — chão, grade, rio, lagoa e quinhentas e
 * tantas árvores que não mudam de um quadro para o outro. O jogo no
 * navegador já tinha esbarrado nisso e resolvido do mesmo jeito: o
 * cenário cobre a tela mais uma folga de 420 px, e só é repintado quando a
 * câmera anda 260 px. Os números são os dele.
 *
 * A camada é pintada com o mesmo antisserrilhado do quadro (MSAA na Tela),
 * resolvida numa textura, e desenhada alinhada ao pixel — cada amostra do
 * quadro recebe o mesmo texel, então o resultado é o do desenho direto.
 */
public final class CamadaFixa implements Disposable {

  private static final int FOLGA = 420;
  private static final int REPINTAR = 260;
  private static final int W = Campo.VIEW_W + 2 * FOLGA, H = Campo.VIEW_H + 2 * FOLGA;

  private final Tela pintura;
  private final FrameBuffer textura;
  private final TextureRegion regiao;
  private final SpriteBatch lote;
  private final ShapeRenderer sr;
  private final Pincel g;
  private final OrthographicCamera ortho = new OrthographicCamera();
  private int pintadoX = Integer.MIN_VALUE, pintadoY = Integer.MIN_VALUE;
  private int repinturas;

  public CamadaFixa() {
    pintura = new Tela(W, H, 8);
    textura = new FrameBuffer(Pixmap.Format.RGBA8888, W, H, false);
    textura.getColorBufferTexture().setFilter(Texture.TextureFilter.Nearest,
        Texture.TextureFilter.Nearest);
    regiao = new TextureRegion(textura.getColorBufferTexture());
    lote = new SpriteBatch(4);
    sr = new ShapeRenderer(20000);
    g = new Pincel(sr);
  }

  public int repinturas() {
    return repinturas;
  }

  /** Desenha o campo na câmera dada, repintando antes se ela andou demais. */
  public void desenhar(Mapa m, int camRX, int camRY, OrthographicCamera telaOrtho) {
    desenhar(m, camRX, camRY, telaOrtho, java.util.Set.of());
  }

  private java.util.Set<Mapa.Item> fora = java.util.Set.of();

  /** @param fora os itens do cenário que saíram (árvore derrubada): repinta quando muda */
  public void desenhar(Mapa m, int camRX, int camRY, OrthographicCamera telaOrtho,
                       java.util.Set<Mapa.Item> fora) {
    boolean mudou = !fora.equals(this.fora);
    if (mudou) this.fora = java.util.Set.copyOf(fora);
    if (mudou || Math.abs(camRX - pintadoX) > REPINTAR || Math.abs(camRY - pintadoY) > REPINTAR) {
      pintar(m, camRX, camRY);
    }
    lote.setProjectionMatrix(telaOrtho.combined);
    lote.disableBlending();   // o campo é opaco: nada por baixo dele
    lote.begin();
    // A textura do framebuffer guarda as linhas de baixo para cima, e a
    // projeção do quadro cresce para baixo: as duas inversões se anulam se
    // a região for desenhada com altura positiva a partir do topo.
    lote.draw(regiao, pintadoX - FOLGA - camRX, pintadoY - FOLGA - camRY, W, H);
    lote.end();
  }

  private void pintar(Mapa m, int camRX, int camRY) {
    pintadoX = camRX;
    pintadoY = camRY;
    repinturas++;
    // o mesmo eixo invertido do quadro, só que maior e deslocado
    ortho.setToOrtho(true, W, H);
    ortho.position.set(camRX - FOLGA + W / 2f, camRY - FOLGA + H / 2f, 0);
    ortho.update();
    sr.setProjectionMatrix(ortho.combined);

    pintura.comecar();
    g.novoQuadro();
    Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    sr.begin(ShapeRenderer.ShapeType.Filled);
    Campo.desenharChao(g, m);
    Campo.desenharCenario(g, m, camRX, camRY, fora);
    sr.end();
    pintura.resolverEm(textura.getFramebufferHandle());
  }

  @Override
  public void dispose() {
    pintura.dispose();
    textura.dispose();
    lote.dispose();
    sr.dispose();
  }
}
