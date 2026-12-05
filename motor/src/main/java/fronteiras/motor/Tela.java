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

  public Tela(int largura, int altura, int amostrasDesejadas) {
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
    gl.glRenderbufferStorageMultisample(GL20.GL_RENDERBUFFER, amostras, GL30.GL_RGBA8,
        largura, altura);
    rboStencil = gl.glGenRenderbuffer();
    gl.glBindRenderbuffer(GL20.GL_RENDERBUFFER, rboStencil);
    gl.glRenderbufferStorageMultisample(GL20.GL_RENDERBUFFER, amostras,
        GL30.GL_DEPTH24_STENCIL8, largura, altura);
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
  }

  public int amostras() {
    return amostras;
  }

  /** Liga o quadro e zera o stencil — ver Pincel.novoQuadro. */
  public void comecar() {
    Gdx.gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, fbo);
    Gdx.gl.glViewport(0, 0, largura, altura);
    Gdx.gl.glStencilMask(0xff);
    Gdx.gl.glClearStencil(0);
    Gdx.gl.glClear(GL20.GL_STENCIL_BUFFER_BIT);
  }

  /** Resolve as amostras e copia o quadro para a janela. */
  public void terminar() {
    GL30 gl = Gdx.gl30;
    int bw = Gdx.graphics.getBackBufferWidth(), bh = Gdx.graphics.getBackBufferHeight();
    gl.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
    gl.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, 0);
    gl.glBlitFramebuffer(0, 0, largura, altura, 0, 0, bw, bh,
        GL20.GL_COLOR_BUFFER_BIT, GL20.GL_LINEAR);
    gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, 0);
    gl.glViewport(0, 0, bw, bh);
  }

  @Override
  public void dispose() {
    Gdx.gl.glDeleteFramebuffer(fbo);
    Gdx.gl.glDeleteRenderbuffer(rbo);
    Gdx.gl.glDeleteRenderbuffer(rboStencil);
  }
}
