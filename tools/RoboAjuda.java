import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

/**
 * CONFERE O F1 NO JAR DE VERDADE: com o jogo aberto numa batalha (sob Xvfb),
 * aperta F1, Esc e F1 duas vezes com o XTest e olha a tela.
 *
 * O painel da ajuda é de uma cor só (o marrom da madeira), e é grande; contar
 * os pixels dessa cor diz se ele está aberto. Depois do Esc ele tem de ter
 * sumido SEM a batalha ter ido para o mapa — o mapa também pinta cartões
 * dessa cor, então o teste pega os dois erros: a ajuda que não fecha e o Esc
 * que larga a partida.
 *
 *   java tools/RoboAjuda.java 7000      # espera 7 s o jogo abrir e confere
 */
public class RoboAjuda {
  static Robot robo;

  static int madeira() {
    BufferedImage im = robo.createScreenCapture(new Rectangle(Toolkit.getDefaultToolkit().getScreenSize()));
    int n = 0;
    for (int y = 0; y < im.getHeight(); y += 2) {
      for (int x = 0; x < im.getWidth(); x += 2) {
        int rgb = im.getRGB(x, y);
        int r = (rgb >> 16) & 0xff, g = (rgb >> 8) & 0xff, b = rgb & 0xff;
        if (Math.abs(r - 58) <= 4 && Math.abs(g - 40) <= 4 && Math.abs(b - 20) <= 4) n++;
      }
    }
    return n * 4;
  }

  static void tecla(int k) throws Exception {
    robo.keyPress(k);
    Thread.sleep(80);
    robo.keyRelease(k);
    Thread.sleep(900);
  }

  static void espera(String quando, boolean aberta, int n) {
    // o painel tem mais de 400 mil pixels na janela; sem ele, não há marrom nenhum na batalha
    boolean ok = aberta ? n > 300_000 : n < 20_000;
    System.out.printf("%-34s madeira=%7d  %s%n", quando, n, ok ? "ok" : "FALHOU");
    if (!ok) System.exit(1);
  }

  public static void main(String[] a) throws Exception {
    robo = new Robot();
    Thread.sleep(Integer.parseInt(a[0]));
    robo.mouseMove(300, 300);
    Thread.sleep(300);
    espera("batalha, antes", false, madeira());
    tecla(KeyEvent.VK_F1);
    espera("depois do F1: ajuda aberta", true, madeira());
    tecla(KeyEvent.VK_ESCAPE);
    espera("depois do Esc: fechou, na batalha", false, madeira());
    tecla(KeyEvent.VK_F1);
    espera("F1 de novo: abre", true, madeira());
    tecla(KeyEvent.VK_F1);
    espera("F1 outra vez: fecha", false, madeira());
    System.out.println("OK: F1 abre e fecha a ajuda, e o Esc que a fecha não larga a batalha.");
  }
}
