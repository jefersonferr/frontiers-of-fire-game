package fronteiras.motor;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

/** O jogo de PC: abre a janela. */
public final class Desktop {

  private Desktop() {
  }

  /**
   * Argumentos {@code --nome=valor} viram a propriedade {@code jogo.nome}:
   * o executável empacotado não recebe {@code -D}, e é assim que o teste do
   * pacote pede a foto ({@code --foto=saida.png --adiantar=60}). Sem valor,
   * vale {@code true} ({@code --direto}, {@code --telaCheia}).
   */
  static void argumentos(String[] args) {
    for (String a : args) {
      if (!a.startsWith("--") || a.length() < 3) continue;
      int eq = a.indexOf('=');
      String nome = eq < 0 ? a.substring(2) : a.substring(2, eq);
      String valor = eq < 0 ? "true" : a.substring(eq + 1);
      System.setProperty("jogo." + nome, valor);
    }
  }

  public static void main(String[] args) {
    argumentos(args);
    Lwjgl3ApplicationConfiguration cfg = new Lwjgl3ApplicationConfiguration();
    cfg.setTitle("Fronteiras de Fogo");
    cfg.setWindowIcon(com.badlogic.gdx.Files.FileType.Classpath,
        "icone/icone-256.png", "icone/icone-64.png", "icone/icone-32.png", "icone/icone-16.png");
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
    cfg.useVsync(!Boolean.getBoolean("jogo.semVsync"));
    cfg.setForegroundFPS(Integer.getInteger("jogo.fps", 0));
    if (Boolean.getBoolean("jogo.telaCheia")) {
      cfg.setFullscreenMode(Lwjgl3ApplicationConfiguration.getDisplayMode());
    }
    new Lwjgl3Application(new Jogo(), cfg);
  }
}
