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

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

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
 * A CENA VEM DE FORA, num JSON que o tools/espelho-arte.mjs também lê:
 * uma lista de comandos [nome, ...argumentos]. Se o nome é método do
 * Pincel, vai para o Pincel; senão é função da Arte, e recebe o Pincel
 * como primeiro argumento — exatamente como no art.js, onde todo draw
 * recebe `g`. Uma definição só, consumida pelos dois motores: se as cenas
 * pudessem divergir, a comparação não mediria nada.
 *
 * Cores vão como texto "0x8fa9c4", porque JSON não tem hexadecimal e um
 * decimal no lugar de uma cor é ilegível na revisão.
 *
 * Grava um PNG do quadro e imprime os fps observados.
 */
public final class Sonda extends ApplicationAdapter {

  private static final int LARGURA = 1600;
  private static final int ALTURA = 900;
  /** Quadros descartados antes de medir: os primeiros pagam compilação de shader e upload. */
  private static final int AQUECIMENTO;
  private static final int MEDIDOS;
  /**
   * Modo rápido, para o espelho: só interessa o quadro, não o fps. Com a
   * superamostragem ligada, 300 quadros em software levariam quase um
   * minuto por cena.
   */
  private static final boolean RAPIDA = Boolean.getBoolean("sonda.rapida");

  static {
    AQUECIMENTO = RAPIDA ? 2 : 60;
    MEDIDOS = RAPIDA ? 1 : 240;
  }

  private final String destino;
  private final JsonValue cena;
  private ShapeRenderer sr;
  private Tela tela;
  private Pincel g;
  private OrthographicCamera camera;
  private int quadro;
  private long inicio;

  private Sonda(JsonValue cena, String destino) {
    this.cena = cena;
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
    int fator = Integer.getInteger("sonda.super", 1);
    tela = new Tela(LARGURA, ALTURA, 8, fator);
    System.out.println("msaa: " + tela.amostras() + "x, superamostra " + fator + "x");
  }

  @Override
  public void render() {
    tela.comecar();
    g.novoQuadro();
    Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

    sr.begin(ShapeRenderer.ShapeType.Filled);
    cena();
    sr.end();
    tela.terminar();

    quadro++;
    if (quadro == AQUECIMENTO) {
      inicio = System.nanoTime();
    }
    if (quadro == AQUECIMENTO + MEDIDOS) {
      double seg = (System.nanoTime() - inicio) / 1e9;
      if (!RAPIDA) {
        System.out.printf("fps: %.1f  (%d quadros em %.2fs)%n", MEDIDOS / seg, MEDIDOS, seg);
      }
      gravar();
      Gdx.app.exit();
    }
  }

  private void cena() {
    for (JsonValue cmd = cena.child; cmd != null; cmd = cmd.next) {
      executar(cmd);
    }
  }

  private void executar(JsonValue cmd) {
    String nome = cmd.getString(0);
    int n = cmd.size - 1;
    try {
      for (Method m : Pincel.class.getMethods()) {
        if (m.getName().equals(nome) && m.getParameterCount() == n) {
          m.invoke(g, argumentos(m, cmd, 0));
          return;
        }
      }
      // Funções de desenho estáticas que recebem o Pincel primeiro: a arte,
      // e o campo da batalha.
      for (Class<?> dono : new Class<?>[] {Arte.class, Campo.class, Mundo.class, Mirante.class, Abarracamento.class, Roca.class, Fortim02.class}) {
        for (Method m : dono.getMethods()) {
          if (m.getName().equals(nome) && Modifier.isStatic(m.getModifiers())
              && m.getParameterCount() == n + 1 && m.getParameterTypes()[0] == Pincel.class) {
            m.invoke(null, argumentos(m, cmd, 1));
            return;
          }
        }
      }
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("falhou: " + cmd.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.minimal), e);
    }
    throw new IllegalArgumentException("nem Pincel, nem Arte, nem Campo têm " + nome + " com " + n + " argumentos");
  }

  /** Converte os argumentos do JSON para os tipos que o método pede. */
  private Object[] argumentos(Method m, JsonValue cmd, int desvio) {
    Class<?>[] tipos = m.getParameterTypes();
    Object[] args = new Object[tipos.length];
    if (desvio == 1) {
      args[0] = g;
    }
    JsonValue v = cmd.child.next;
    for (int i = desvio; i < tipos.length; i++, v = v.next) {
      args[i] = converter(tipos[i], v);
    }
    return args;
  }

  private static Object converter(Class<?> tipo, JsonValue v) {
    if (tipo == float.class) {
      return v.asFloat();
    }
    if (tipo == int.class || tipo == Integer.class) {
      if (v.isNull()) {
        return null;
      }
      return v.isString() ? (int) Long.parseLong(v.asString().substring(2), 16) : v.asInt();
    }
    if (tipo == boolean.class) {
      return v.asBoolean();
    }
    if (tipo == String.class) {
      return v.asString();
    }
    if (tipo == Opcoes.class) {
      java.util.Map<String, Object> m = new java.util.HashMap<>();
      for (JsonValue c = v.child; c != null; c = c.next) {
        m.put(c.name, c.isBoolean() ? (Object) c.asBoolean()
            : c.isNumber() ? (Object) c.asDouble()
            : c.isString() ? (Object) c.asString() : null);
      }
      return new Opcoes(m);
    }
    if (tipo == Arte.Ponto.class) {
      return new Arte.Ponto(v.getFloat("x"), v.getFloat("y"));
    }
    if (tipo == Arte.Ponto[].class) {
      Arte.Ponto[] ps = new Arte.Ponto[v.size];
      int i = 0;
      for (JsonValue c = v.child; c != null; c = c.next) {
        ps[i++] = new Arte.Ponto(c.getFloat("x"), c.getFloat("y"));
      }
      return ps;
    }
    if (tipo == Arte.Nuvem[].class) {
      Arte.Nuvem[] ns = new Arte.Nuvem[v.size];
      int i = 0;
      for (JsonValue c = v.child; c != null; c = c.next) {
        ns[i++] = new Arte.Nuvem(c.getFloat("x"), c.getFloat("y"), c.getFloat("scale"),
            c.getFloat("alpha"), c.getFloat("speed"));
      }
      return ns;
    }
    throw new IllegalArgumentException("tipo sem conversão: " + tipo);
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
    if (tela != null) {
      tela.dispose();
    }
  }

  public static void main(String[] args) {
    // o espelho de pixels compara com o jogo da web: as figuras no tamanho dele
    if (System.getProperty("jogo.escalaFigura") == null) System.setProperty("jogo.escalaFigura", "0.5");
    if (args.length < 2) {
      System.err.println("uso: Sonda <cena.json> <saida.png>");
      System.exit(2);
    }
    JsonValue cena;
    try {
      cena = new JsonReader().parse(Files.readString(Path.of(args[0])));
    } catch (java.io.IOException e) {
      throw new IllegalStateException("não li a cena " + args[0], e);
    }
    String destino = args[1];
    Lwjgl3ApplicationConfiguration cfg = new Lwjgl3ApplicationConfiguration();
    cfg.setTitle("Fronteiras de Fogo — sonda");
    cfg.setWindowedMode(LARGURA, ALTURA);
    // GL 3.2: o antisserrilhado vem de um framebuffer multiamostrado
    // próprio (ver Tela), não do back buffer — pedido à janela, o MSAA foi
    // ignorado em silêncio sob Xvfb. Sem amostras aqui de propósito: copiar
    // de um framebuffer de 8 amostras para uma janela com outro número de
    // amostras é erro de GL.
    cfg.setOpenGLEmulation(Lwjgl3ApplicationConfiguration.GLEmulation.GL30, 3, 2);
    cfg.setBackBufferConfig(8, 8, 8, 8, 0, 0, 0);   // stencil fica na Tela
    // Medição honesta de fps exige o vsync fora do caminho.
    cfg.useVsync(false);
    cfg.setForegroundFPS(0);
    new Lwjgl3Application(new Sonda(cena, destino), cfg);
  }
}
