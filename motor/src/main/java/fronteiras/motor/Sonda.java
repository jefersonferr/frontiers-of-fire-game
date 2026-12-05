package fronteiras.motor;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.nio.ByteBuffer;

/**
 * SONDA — renderiza, mede e sai.
 *
 * É a peça que mantém o método de trabalho vivo depois do port. No
 * navegador, cada número do balanceamento saiu de uma medição com
 * Playwright em cima do jogo real; se o motor em Java não puder ser
 * medido do mesmo jeito, a calibração toda vira palpite. Aqui a medição
 * roda sob Xvfb com Mesa em software: sem GPU, sem monitor, e ainda assim
 * é o renderer de verdade — o mesmo caminho de código que o jogador vê.
 *
 * Grava um PNG do quadro e imprime os fps observados.
 */
public final class Sonda extends ApplicationAdapter {

  private static final int LARGURA = 1600;
  private static final int ALTURA = 900;
  /** Quadros descartados antes de medir: os primeiros pagam compilação de shader e upload. */
  private static final int AQUECIMENTO = 60;
  private static final int MEDIDOS = 240;

  private final String destino;
  private ShapeRenderer sr;
  private Pincel g;
  private OrthographicCamera camera;
  private int quadro;
  private long inicio;

  private Sonda(String destino) {
    this.destino = destino;
  }

  @Override
  public void create() {
    sr = new ShapeRenderer();
    g = new Pincel(sr);
    camera = new OrthographicCamera();
    // O EIXO INVERTIDO. É o que permite usar as coordenadas do art.js sem
    // tocar em nenhuma: `true` põe a origem no canto superior esquerdo e
    // faz Y crescer para baixo, como no Phaser.
    camera.setToOrtho(true, LARGURA, ALTURA);
    sr.setProjectionMatrix(camera.combined);
  }

  @Override
  public void render() {
    Gdx.gl.glClearColor(0.42f, 0.55f, 0.36f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

    sr.begin(ShapeRenderer.ShapeType.Filled);
    cena();
    sr.end();

    quadro++;
    if (quadro == AQUECIMENTO) {
      inicio = System.nanoTime();
    }
    if (quadro == AQUECIMENTO + MEDIDOS) {
      double seg = (System.nanoTime() - inicio) / 1e9;
      System.out.printf("fps: %.1f  (%d quadros em %.2fs)%n", MEDIDOS / seg, MEDIDOS, seg);
      gravar();
      Gdx.app.exit();
    }
  }

  /** Céu, chão e três capelas em escalas diferentes, para julgar o traço. */
  private void cena() {
    g.fillStyle(0x8fa9c4, 1f);
    g.fillRect(0, 0, LARGURA, 360);
    g.fillStyle(0x6b8b4f, 1f);
    g.fillRect(0, 360, LARGURA, ALTURA - 360);
    g.fillStyle(0x5d7b45, 1f);
    g.fillEllipse(LARGURA / 2f, 520, 1500, 240);

    Arte.drawCapela(g, 300, 560, 0.6f);
    Arte.drawCapela(g, 760, 640, 1.0f);
    Arte.drawCapela(g, 1280, 760, 1.8f);
  }

  private void gravar() {
    int w = Gdx.graphics.getBackBufferWidth();
    int h = Gdx.graphics.getBackBufferHeight();
    Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, w, h);
    // O GL entrega as linhas de baixo para cima; viramos para o PNG sair de pé.
    ByteBuffer pixels = pm.getPixels();
    int porLinha = w * 4;
    byte[] linhas = new byte[porLinha * h];
    for (int i = 0; i < h; i++) {
      pixels.position((h - i - 1) * porLinha);
      pixels.get(linhas, i * porLinha, porLinha);
    }
    pixels.clear();
    pixels.put(linhas);
    pixels.clear();
    PixmapIO.writePNG(Gdx.files.absolute(destino), pm);
    pm.dispose();
    System.out.println("png: " + destino + "  " + w + "x" + h);
  }

  @Override
  public void dispose() {
    if (sr != null) {
      sr.dispose();
    }
  }

  public static void main(String[] args) {
    String destino = args.length > 0 ? args[0] : "sonda.png";
    Lwjgl3ApplicationConfiguration cfg = new Lwjgl3ApplicationConfiguration();
    cfg.setTitle("Fronteiras de Fogo — sonda");
    cfg.setWindowedMode(LARGURA, ALTURA);
    // MSAA 8x. O desenho é vetorial e cheio de linha fina em diagonal; sem
    // multiamostragem o ShapeRenderer serrilha, e era esse o motivo para
    // cogitar uma biblioteca de traço antisserrilhado por fora. Com MSAA
    // no back buffer não é preciso, e o projeto fica sem essa dependência.
    cfg.setBackBufferConfig(8, 8, 8, 8, 16, 0, 8);
    // Medição honesta de fps exige o vsync fora do caminho.
    cfg.useVsync(false);
    cfg.setForegroundFPS(0);
    new Lwjgl3Application(new Sonda(destino), cfg);
  }
}
