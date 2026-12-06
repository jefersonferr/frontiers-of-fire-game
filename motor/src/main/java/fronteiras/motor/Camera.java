package fronteiras.motor;

/**
 * A CÂMERA DA BATALHA — tradução do updateCamera da cena 06.
 *
 * Rolagem de borda e setas, ao estilo dos RTS: o ponteiro encostado a 26
 * px da borda empurra a câmera a 0,65 px/ms, e as setas andam 35% mais
 * rápido (quem usa a tecla está atravessando o mapa de propósito). A faixa
 * de cima, de 96 px, não rola: é do HUD, e no navegador quem ia clicar na
 * navegação saía arrastando o mapa sem querer.
 *
 * O limite é o tabuleiro projetado com uma folga de 120 px, e a posição
 * desenhada é arredondada — deslocamento fracionário borra a camada
 * inteira a cada quadro.
 */
public final class Camera {

  private static final double BORDA = 26, VELOCIDADE = 0.65, FAIXA_HUD = 96;

  public double camX, camY;
  public int camRX, camRY;
  private final double minX, maxX, minY, maxY;

  public Camera(double x, double y) {
    Arte.Ponto[] cantos = {
        Campo.proj(0, 0), Campo.proj(Campo.WORLD_W, 0),
        Campo.proj(Campo.WORLD_W, Campo.WORLD_H), Campo.proj(0, Campo.WORLD_H)
    };
    double x0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, y0 = Double.MAX_VALUE, y1 = -Double.MAX_VALUE;
    for (Arte.Ponto c : cantos) {
      x0 = Math.min(x0, c.x());
      x1 = Math.max(x1, c.x());
      y0 = Math.min(y0, c.y());
      y1 = Math.max(y1, c.y());
    }
    minX = x0 - 120;
    maxX = x1 - Campo.VIEW_W + 120;
    minY = y0 - 120;
    maxY = y1 - Campo.VIEW_H + 120;
    camX = x;
    camY = y;
    limitar();
  }

  /**
   * @param ponteiroX,ponteiroY posição do ponteiro na tela VIRTUAL (1600x900),
   *     ou NaN se ele estiver fora da janela
   */
  public void atualizar(double dtMs, double ponteiroX, double ponteiroY,
                        boolean esq, boolean dir, boolean cima, boolean baixo) {
    boolean dentro = ponteiroX >= 0 && ponteiroX <= Campo.VIEW_W
        && ponteiroY >= 0 && ponteiroY <= Campo.VIEW_H;
    if (dentro && ponteiroY > FAIXA_HUD) {
      if (ponteiroX < BORDA) {
        camX -= VELOCIDADE * dtMs;
      } else if (ponteiroX > Campo.VIEW_W - BORDA) {
        camX += VELOCIDADE * dtMs;
      }
      if (ponteiroY < BORDA + FAIXA_HUD) {
        camY -= VELOCIDADE * dtMs;
      } else if (ponteiroY > Campo.VIEW_H - BORDA) {
        camY += VELOCIDADE * dtMs;
      }
    }
    double v = VELOCIDADE * 1.35;
    if (esq) {
      camX -= v * dtMs;
    }
    if (dir) {
      camX += v * dtMs;
    }
    if (cima) {
      camY -= v * dtMs;
    }
    if (baixo) {
      camY += v * dtMs;
    }
    limitar();
  }

  public double minX() { return minX; }
  public double maxX() { return maxX; }
  public double minY() { return minY; }
  public double maxY() { return maxY; }

  /** Centra a câmera num ponto do mundo — o irParaNoMinimapa do jogo. */
  public void centrarEm(double wx, double wy) {
    Arte.Ponto alvo = Campo.proj(wx, wy);
    camX = alvo.x() - Campo.VIEW_W / 2.0;
    camY = alvo.y() - Campo.VIEW_H / 2.0;
    limitar();
  }

  private void limitar() {
    camX = Math.max(minX, Math.min(maxX, camX));
    camY = Math.max(minY, Math.min(maxY, camY));
    camRX = (int) Math.round(camX);
    camRY = (int) Math.round(camY);
  }
}
