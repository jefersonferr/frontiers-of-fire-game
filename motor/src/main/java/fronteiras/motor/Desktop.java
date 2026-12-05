package fronteiras.motor;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

/** O jogo de PC: abre a janela. */
public final class Desktop {

  private Desktop() {
  }

  public static void main(String[] args) {
    Lwjgl3ApplicationConfiguration cfg = new Lwjgl3ApplicationConfiguration();
    cfg.setTitle("Fronteiras de Fogo");
    // 1600x900 se couber; senão, 90% da tela, sempre 16:9 — o quadro é
    // virtual e a Tela encaixa em qualquer janela, mas abrir maior que o
    // monitor esconde a borda de rolagem
    Graphics.DisplayMode modo = Lwjgl3ApplicationConfiguration.getDisplayMode();
    int w = Campo.VIEW_W, h = Campo.VIEW_H;
    if (modo != null && (w > modo.width * 0.9 || h > modo.height * 0.9)) {
      double e = Math.min(modo.width * 0.9 / w, modo.height * 0.9 / h);
      w = (int) (w * e);
      h = (int) (h * e);
    }
    cfg.setWindowedMode(w, h);
    cfg.setResizable(true);
    cfg.setWindowSizeLimits(800, 450, -1, -1);
    // GL 3.2: a Tela precisa de framebuffer multiamostrado e glBlitFramebuffer
    cfg.setOpenGLEmulation(Lwjgl3ApplicationConfiguration.GLEmulation.GL30, 3, 2);
    cfg.setBackBufferConfig(8, 8, 8, 8, 0, 0, 0);
    cfg.useVsync(true);
    cfg.setForegroundFPS(Integer.getInteger("jogo.fps", 0));
    if (Boolean.getBoolean("jogo.telaCheia")) {
      cfg.setFullscreenMode(Lwjgl3ApplicationConfiguration.getDisplayMode());
    }
    new Lwjgl3Application(new Jogo(), cfg);
  }
}
