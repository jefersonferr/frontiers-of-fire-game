package fronteiras.motor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.GL30;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.Disposable;

import java.nio.IntBuffer;

/**
 * TELA — o quadro é desenhado num framebuffer multiamostrado próprio e só
 * depois copiado para a janela.
 *
 * Existe porque pedir MSAA à janela não garante MSAA. Configurado no back
 * buffer, ele foi ignorado em silêncio sob Xvfb com Mesa — as bordas
 * saíram em escada, e o espelho acusou 0,49% de divergência numa cena de
 * vegetação, toda ela contorno de tufo. O mesmo pode acontecer no driver
 * de um jogador. Com o framebuffer próprio, o antisserrilhado passa a ser
 * do jogo e não do sistema: igual em toda máquina, e igual na medição.
 *
 * Montado com chamadas GL 3.0 diretas, e não com o FrameBufferBuilder da
 * libGDX: o construtor deles exige GLES 3.1, que no desktop quer OpenGL
 * 4.3 — e o macOS para no 4.1. Usar o atalho tiraria o Mac do jogo.
 * Renderbuffer multiamostrado e glBlitFramebuffer são GL 3.0; o requisito
 * fica em OpenGL 3.2, que toda máquina dos últimos quinze anos tem.
 */
public final class Tela implements Disposable {

  private final int fbo;
  private final int rbo;
  /** Stencil: o Pincel usa para pintar traço translúcido uma vez por pixel. */
  private final int rboStencil;
  private final int largura;
  private final int altura;
  private final int amostras;
  /**
   * Superamostragem: o quadro é desenhado em `fator` vezes a resolução e
   * reduzido na cópia. Com fator 2 e MSAA 4x são 16 amostras por pixel
   * final. Serve para o espelho separar erro de tradução de diferença de
   * rasterização (ver motor/README.md, "A paliçada e a régua").
   */
  private final int fator;
  /** Framebuffer intermediário, sem amostras: resolve aqui, escala depois. */
  private int fboResolvido;
  private int rboResolvido;
  /** Tamanho em que o quadro é de fato desenhado. */
  private final int lw;
  private final int la;

  public Tela(int largura, int altura, int amostrasDesejadas) {
    this(largura, altura, amostrasDesejadas, 1);
  }

  public Tela(int largura, int altura, int amostrasDesejadas, int fator) {
    this.fator = Math.max(1, fator);
    this.lw = largura * this.fator;
    this.la = altura * this.fator;
    this.largura = largura;
    this.altura = altura;
    GL30 gl = Gdx.gl30;
    if (gl == null) {
      throw new IllegalStateException("a Tela precisa de OpenGL 3.2 (GLEmulation.GL30)");
    }
    IntBuffer max = BufferUtils.newIntBuffer(16);
    gl.glGetIntegerv(GL30.GL_MAX_SAMPLES, max);
    this.amostras = Math.max(1, Math.min(amostrasDesejadas, max.get(0)));

    rbo = gl.glGenRenderbuffer();
    gl.glBindRenderbuffer(GL20.GL_RENDERBUFFER, rbo);
    gl.glRenderbufferStorageMultisample(GL20.GL_RENDERBUFFER, amostras, GL30.GL_RGBA8, lw, la);
    rboStencil = gl.glGenRenderbuffer();
    gl.glBindRenderbuffer(GL20.GL_RENDERBUFFER, rboStencil);
    gl.glRenderbufferStorageMultisample(GL20.GL_RENDERBUFFER, amostras,
        GL30.GL_DEPTH24_STENCIL8, lw, la);
    fbo = gl.glGenFramebuffer();
    gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, fbo);
    gl.glFramebufferRenderbuffer(GL20.GL_FRAMEBUFFER, GL20.GL_COLOR_ATTACHMENT0,
        GL20.GL_RENDERBUFFER, rbo);
    gl.glFramebufferRenderbuffer(GL20.GL_FRAMEBUFFER, GL30.GL_DEPTH_STENCIL_ATTACHMENT,
        GL20.GL_RENDERBUFFER, rboStencil);
    int estado = gl.glCheckFramebufferStatus(GL20.GL_FRAMEBUFFER);
    gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, 0);
    gl.glBindRenderbuffer(GL20.GL_RENDERBUFFER, 0);
    if (estado != GL20.GL_FRAMEBUFFER_COMPLETE) {
      throw new IllegalStateException("framebuffer incompleto: 0x" + Integer.toHexString(estado));
    }
    {
      // RESOLVER E ESCALAR SÃO DOIS PASSOS. Copiar de um framebuffer
      // multiamostrado mudando o tamanho é GL_INVALID_OPERATION — e a
      // primeira janela do jogo saiu preta assim: numa tela de 1600x900 o
      // Desktop abre a janela em 90%, e a cópia direta, de 1600x900 para
      // 1440x810, era recusada. O GLProfiler acusou; a Sonda nunca tinha
      // acusado porque a janela dela tem o mesmo tamanho do quadro. Agora
      // as amostras são resolvidas aqui, no mesmo tamanho, e só a cópia
      // seguinte, sem amostras, escala para a janela.
      rboResolvido = gl.glGenRenderbuffer();
      gl.glBindRenderbuffer(GL20.GL_RENDERBUFFER, rboResolvido);
      gl.glRenderbufferStorage(GL20.GL_RENDERBUFFER, GL30.GL_RGBA8, lw, la);
      fboResolvido = gl.glGenFramebuffer();
      gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, fboResolvido);
      gl.glFramebufferRenderbuffer(GL20.GL_FRAMEBUFFER, GL20.GL_COLOR_ATTACHMENT0,
          GL20.GL_RENDERBUFFER, rboResolvido);
      gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, 0);
      gl.glBindRenderbuffer(GL20.GL_RENDERBUFFER, 0);
    }
  }

  public int amostras() {
    return amostras;
  }

  /**
   * Recorta o desenho a um retângulo da tela virtual (o painel que rola).
   * O GL conta Y de baixo para cima; a câmera do jogo, de cima para baixo.
   */
  public void recortar(float x, float y, float w, float h) {
    float s = (float) lw / largura;
    Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
    Gdx.gl.glScissor(Math.round(x * s), Math.round((altura - y - h) * s), Math.round(w * s), Math.round(h * s));
  }

  public void soltarRecorte() {
    Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
  }

  /** Liga o quadro e zera o stencil — ver Pincel.novoQuadro. */
  public void comecar() {
    Gdx.gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, fbo);
    Gdx.gl.glViewport(0, 0, lw, la);
    Gdx.gl.glStencilMask(0xff);
    Gdx.gl.glClearStencil(0);
    Gdx.gl.glClear(GL20.GL_STENCIL_BUFFER_BIT);
  }

  /**
   * Onde o quadro cai na janela: o maior retângulo 16:9 que cabe, centrado,
   * com tarjas pretas no que sobra. Esticar deformaria o losango da
   * projeção, e a leitura do terreno depende dele.
   */
  public int[] encaixe(int bw, int bh) {
    double escala = Math.min((double) bw / largura, (double) bh / altura);
    int w = (int) Math.round(largura * escala), h = (int) Math.round(altura * escala);
    return new int[] {(bw - w) / 2, (bh - h) / 2, w, h};
  }

  /**
   * Converte uma posição da janela (em pixels de tela, origem no alto, como
   * a libGDX entrega o ponteiro) para a tela virtual de 1600x900. Fora do
   * quadro, devolve coordenadas fora de 0..1600 / 0..900, e a Câmera não
   * rola.
   */
  public double[] paraVirtual(int janelaX, int janelaY) {
    // o ponteiro vem em coordenadas lógicas; o quadro, em pixels do back
    // buffer — numa tela HiDPI os dois diferem
    double fx = (double) Gdx.graphics.getBackBufferWidth() / Gdx.graphics.getWidth();
    double fy = (double) Gdx.graphics.getBackBufferHeight() / Gdx.graphics.getHeight();
    int[] e = encaixe(Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
    double bx = janelaX * fx, by = janelaY * fy;
    return new double[] {(bx - e[0]) * largura / e[2], (by - e[1]) * altura / e[3]};
  }

  /**
   * Volta a desenhar neste quadro sem apagar nada — depois que outro
   * framebuffer foi usado no meio dele (a repintura da CamadaFixa).
   */
  public void religar() {
    Gdx.gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, fbo);
    Gdx.gl.glViewport(0, 0, lw, la);
  }

  /** Resolve as amostras e copia o quadro para a janela, em letterbox. */
  public void terminar() {
    GL30 gl = Gdx.gl30;
    int jbw = Gdx.graphics.getBackBufferWidth(), jbh = Gdx.graphics.getBackBufferHeight();
    int[] e = encaixe(jbw, jbh);
    gl.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
    gl.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fboResolvido);
    gl.glBlitFramebuffer(0, 0, lw, la, 0, 0, lw, la, GL20.GL_COLOR_BUFFER_BIT, GL20.GL_NEAREST);
    int origem = fboResolvido;
    // as tarjas: a janela inteira em preto, e o quadro por cima
    gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, 0);
    gl.glViewport(0, 0, jbw, jbh);
    gl.glClearColor(0, 0, 0, 1);
    gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    gl.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, origem);
    gl.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, 0);
    // o GL conta y de baixo para cima: a tarja de baixo é e[1] também
    gl.glBlitFramebuffer(0, 0, lw, la, e[0], e[1], e[0] + e[2], e[1] + e[3],
        GL20.GL_COLOR_BUFFER_BIT, GL20.GL_LINEAR);
    gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, 0);
    gl.glViewport(0, 0, jbw, jbh);
  }

  /**
   * Resolve as amostras num framebuffer de textura do mesmo tamanho, em
   * vez de copiar para a janela. É o que a CamadaFixa usa para guardar o
   * campo pintado e só deslocá-lo a cada quadro.
   */
  public void resolverEm(int fboDestino) {
    GL30 gl = Gdx.gl30;
    gl.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
    gl.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fboDestino);
    gl.glBlitFramebuffer(0, 0, lw, la, 0, 0, lw, la, GL20.GL_COLOR_BUFFER_BIT, GL20.GL_NEAREST);
    gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, 0);
  }

  /**
   * Copia um retângulo do quadro, já resolvido, para outro framebuffer de
   * textura — o que a folha de sprites usa para guardar cada árvore pintada.
   * O canto de baixo-esquerda do retângulo de origem é (0, la - alt): o
   * desenho vai de cima para baixo e o GL conta de baixo para cima. São dois
   * passos porque o GL só resolve multiamostrado para um retângulo
   * idêntico (o Mesa recusa com INVALID_OPERATION); o segundo, sem amostras,
   * já aceita outro lugar.
   */
  public void copiarRetangulo(int fboDestino, int larg, int alt, int destX, int destY) {
    GL30 gl = Gdx.gl30;
    int y0 = la - alt;
    gl.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
    gl.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fboResolvido);
    gl.glBlitFramebuffer(0, y0, larg, la, 0, y0, larg, la, GL20.GL_COLOR_BUFFER_BIT, GL20.GL_NEAREST);
    gl.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fboResolvido);
    gl.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fboDestino);
    gl.glBlitFramebuffer(0, y0, larg, la, destX, destY, destX + larg, destY + alt,
        GL20.GL_COLOR_BUFFER_BIT, GL20.GL_NEAREST);
    gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, 0);
  }

  @Override
  public void dispose() {
    Gdx.gl.glDeleteFramebuffer(fbo);
    Gdx.gl.glDeleteRenderbuffer(rbo);
    Gdx.gl.glDeleteRenderbuffer(rboStencil);
    Gdx.gl.glDeleteFramebuffer(fboResolvido);
    Gdx.gl.glDeleteRenderbuffer(rboResolvido);
  }
}
