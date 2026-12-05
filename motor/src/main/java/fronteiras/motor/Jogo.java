package fronteiras.motor;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.profiling.GLProfiler;
import fronteiras.sim.Batalha;
import fronteiras.sim.Config;
import fronteiras.sim.Lado;

import java.nio.ByteBuffer;
import java.util.Locale;

/**
 * FRONTEIRAS DE FOGO — a batalha do Fortim Atalaia, numa janela de PC.
 *
 * O laço é o de um RTS com simulação determinística: a tela roda no ritmo
 * do monitor, e o núcleo anda em passos FIXOS de 1/60 s (Batalha.PASSO_MS),
 * quantos couberem no tempo que passou. Com passo variável, a mesma
 * semente daria batalhas diferentes em máquinas diferentes.
 *
 * Esta é a primeira fatia jogável no sentido estrito: o campo, o mundo e
 * a economia do núcleo andando — gente indo às frentes, colhendo,
 * voltando ao paiol, a aldeia vivendo do outro lado. Ainda NÃO há
 * combate, seleção, ordens nem HUD desenhado; o núcleo não tem combate, e
 * a tela não inventa o que a regra não faz. O título da janela faz de HUD
 * até haver fonte.
 *
 * Controles: rolagem de borda e setas movem a câmera; P abre e fecha o
 * portão; espaço pausa; F11 alterna tela cheia; Esc sai.
 */
public final class Jogo extends ApplicationAdapter {

  /** Passos de simulação no máximo por quadro: impede a espiral de quem atrasa. */
  private static final int MAX_PASSOS = 12;

  private ShapeRenderer sr;
  private Pincel g;
  private Tela tela;
  private Batalha batalha;
  private Mapa mapa;
  private Camera camera;
  private double acumulado;
  private double abertura;
  private boolean pausado;
  private double proximoTitulo;
  private GLProfiler perfil;
  private CamadaFixa campo;
  private OrthographicCamera ortho;
  /** Desliga o cache do campo — para conferir que o cache desenha igual. */
  private final boolean semCache = Boolean.getBoolean("jogo.semCache");

  // modo de foto, para verificar o jogo sem ninguém na frente dele
  private final String foto = System.getProperty("jogo.foto");
  private final double adiantarS = Double.parseDouble(System.getProperty("jogo.adiantar", "0"));
  private int quadrosDeFoto;

  @Override
  public void create() {
    sr = new ShapeRenderer(20000);
    g = new Pincel(sr);
    ortho = new OrthographicCamera();
    // eixo invertido: as coordenadas do art.js valem como estão (ver Pincel)
    ortho.setToOrtho(true, Campo.VIEW_W, Campo.VIEW_H);
    sr.setProjectionMatrix(ortho.combined);
    tela = new Tela(Campo.VIEW_W, Campo.VIEW_H, 8);
    mapa = Mapa.daBatalha();
    batalha = new Batalha(Config.padrao(Long.getLong("jogo.semente", 1L)));
    camera = new Camera(mapa.camX, mapa.camY);
    // -Djogo.alvo=x,y centra a câmera num ponto do mundo (para conferir
    // uma região do mapa sem ninguém rolando a tela)
    String alvo = System.getProperty("jogo.alvo");
    if (alvo != null) {
      String[] xy = alvo.split(",");
      Arte.Ponto p = Campo.proj(Double.parseDouble(xy[0]), Double.parseDouble(xy[1]));
      camera = new Camera(p.x() - Campo.VIEW_W / 2.0, p.y() - Campo.VIEW_H / 2.0);
    }
    campo = new CamadaFixa();
    perfil = new GLProfiler(Gdx.graphics);
    perfil.enable();

    if (adiantarS > 0) {
      while (batalha.decorridoS() < adiantarS && batalha.desfecho() == Batalha.Desfecho.INDEFINIDO) {
        batalha.passo();
      }
    }
    System.out.println("msaa: " + tela.amostras() + "x");
  }

  @Override
  public void render() {
    double dt = Math.min(100, Gdx.graphics.getDeltaTime() * 1000.0);
    entrada(dt);

    if (!pausado && foto == null) {
      acumulado += dt;
      int passos = 0;
      while (acumulado >= Batalha.PASSO_MS && passos < MAX_PASSOS) {
        batalha.passo();
        acumulado -= Batalha.PASSO_MS;
        passos++;
      }
      if (passos == MAX_PASSOS) {
        acumulado = 0;   // atrasou demais: perde o resto em vez de acelerar o tempo
      }
    }
    // o portão anima como no jogo: 14% do caminho por quadro
    abertura += ((batalha.portaoAberto() ? 1 : 0) - abertura) * 0.14;

    perfil.reset();
    tela.comecar();
    g.novoQuadro();
    Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    if (semCache) {
      sr.begin(ShapeRenderer.ShapeType.Filled);
      Campo.campo(g, camera.camRX, camera.camRY);
      sr.flush();
    } else {
      campo.desenhar(mapa, camera.camRX, camera.camRY, ortho);
      tela.religar();   // a repintura usa o seu próprio framebuffer
      Gdx.gl.glEnable(GL20.GL_BLEND);
      Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
      sr.begin(ShapeRenderer.ShapeType.Filled);
    }
    int chamadasCampo = perfil.getDrawCalls();
    Mundo.desenhar(g, RetratoDoNucleo.de(batalha, mapa, abertura), camera.camRX, camera.camRY);
    sr.end();
    int chamadas = perfil.getDrawCalls();
    tela.terminar();

    titulo();
    if (foto != null && ++quadrosDeFoto == 3) {
      gravar(foto);
      System.out.printf(Locale.ROOT,
          "foto: %s aos %.1f s de partida, %d chamadas de desenho no quadro (campo %d, mundo %d)%n",
          foto, batalha.decorridoS(), chamadas, chamadasCampo, chamadas - chamadasCampo);
      Gdx.app.exit();
    }
  }

  private void entrada(double dt) {
    if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
      Gdx.app.exit();
    }
    if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
      pausado = !pausado;
    }
    if (Gdx.input.isKeyJustPressed(Input.Keys.P)) {
      batalha.abrirPortao(!batalha.portaoAberto());
    }
    if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) {
      if (Gdx.graphics.isFullscreen()) {
        Gdx.graphics.setWindowedMode(Campo.VIEW_W, Campo.VIEW_H);
      } else {
        Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
      }
    }
    double px = Double.NaN, py = Double.NaN;
    if (foto == null) {   // no modo de foto o ponteiro não conta: a câmera fica parada
      double[] v = tela.paraVirtual(Gdx.input.getX(), Gdx.input.getY());
      px = v[0];
      py = v[1];
    }
    camera.atualizar(dt, px, py,
        Gdx.input.isKeyPressed(Input.Keys.LEFT), Gdx.input.isKeyPressed(Input.Keys.RIGHT),
        Gdx.input.isKeyPressed(Input.Keys.UP), Gdx.input.isKeyPressed(Input.Keys.DOWN));
  }

  /** O HUD provisório: tempo, despensa e gente, no título da janela. */
  private void titulo() {
    double agora = batalha.decorridoS();
    if (agora < proximoTitulo && proximoTitulo - agora < 1) {
      return;
    }
    proximoTitulo = agora + 0.5;
    int s = (int) agora;
    String fim = switch (batalha.desfecho()) {
      case INDEFINIDO -> pausado ? " · PAUSA" : "";
      default -> " · " + batalha.desfecho();
    };
    Gdx.graphics.setTitle(String.format(Locale.ROOT,
        "Fronteiras de Fogo — %d:%02d · alimento %d · madeira %d · gente %d · portão %s%s",
        s / 60, s % 60,
        (int) batalha.despensa(Lado.COLONIAL).alimento(),
        (int) batalha.despensa(Lado.COLONIAL).madeira(),
        batalha.bocas(Lado.COLONIAL),
        batalha.portaoAberto() ? "aberto" : "fechado", fim));
  }

  private static void gravar(String destino) {
    int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
    Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, w, h);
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
  }

  @Override
  public void dispose() {
    sr.dispose();
    tela.dispose();
    campo.dispose();
  }
}
