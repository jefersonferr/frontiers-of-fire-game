package fronteiras.motor;

import fronteiras.sim.Batalha;

/**
 * A NÉVOA DE GUERRA, como o draw() da cena 06 a pinta: um losango escuro
 * (0x0a0d08 a 94%) sobre cada célula de 90 que o lado do jogador ainda não
 * viu. A conta de quem viu o quê é do núcleo (Batalha.vigiar, conferida
 * bit a bit); aqui só se pinta.
 *
 * <p>A faixa de células é a do jogo: tudo o que a câmera consegue mostrar,
 * com folga além da borda do mapa — senão a borda do mundo apareceria como
 * campo aberto sem névoa. Só as células que caem na tela são desenhadas.
 */
public final class Nevoa {

  private static final double CELULA = 90;
  private final int i0, i1, j0, j1;

  public Nevoa(Camera cam) {
    double[][] cantos = {
        Campo.desproj(cam.minX(), cam.minY()),
        Campo.desproj(cam.maxX() + Campo.VIEW_W, cam.minY()),
        Campo.desproj(cam.maxX() + Campo.VIEW_W, cam.maxY() + Campo.VIEW_H),
        Campo.desproj(cam.minX(), cam.maxY() + Campo.VIEW_H)};
    double x0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, y0 = Double.MAX_VALUE, y1 = -Double.MAX_VALUE;
    for (double[] c : cantos) {
      x0 = Math.min(x0, c[0]);
      x1 = Math.max(x1, c[0]);
      y0 = Math.min(y0, c[1]);
      y1 = Math.max(y1, c[1]);
    }
    i0 = (int) Math.floor(x0 / CELULA) - 1;
    i1 = (int) Math.ceil(x1 / CELULA) + 1;
    j0 = (int) Math.floor(y0 / CELULA) - 1;
    j1 = (int) Math.ceil(y1 / CELULA) + 1;
  }

  public void desenhar(Pincel g, Batalha b, int camRX, int camRY) {
    g.fillStyle(0x0a0d08, 0.94f);
    for (int i = i0; i <= i1; i++) {
      for (int j = j0; j <= j1; j++) {
        if (b.explorado((i + 0.5) * CELULA, (j + 0.5) * CELULA)) continue;
        Arte.Ponto p0 = Campo.proj(i * CELULA, j * CELULA);
        Arte.Ponto p1 = Campo.proj((i + 1) * CELULA, j * CELULA);
        Arte.Ponto p2 = Campo.proj((i + 1) * CELULA, (j + 1) * CELULA);
        Arte.Ponto p3 = Campo.proj(i * CELULA, (j + 1) * CELULA);
        // corte: losango inteiro fora da tela não se desenha
        double minX = Math.min(Math.min(p0.x(), p1.x()), Math.min(p2.x(), p3.x())) - camRX;
        double maxX = Math.max(Math.max(p0.x(), p1.x()), Math.max(p2.x(), p3.x())) - camRX;
        double minY = Math.min(Math.min(p0.y(), p1.y()), Math.min(p2.y(), p3.y())) - camRY;
        double maxY = Math.max(Math.max(p0.y(), p1.y()), Math.max(p2.y(), p3.y())) - camRY;
        if (maxX < 0 || minX > Campo.VIEW_W || maxY < 0 || minY > Campo.VIEW_H) continue;
        g.beginPath();
        g.moveTo((float) (p0.x() - camRX), (float) (p0.y() - camRY));
        g.lineTo((float) (p1.x() - camRX), (float) (p1.y() - camRY));
        g.lineTo((float) (p2.x() - camRX), (float) (p2.y() - camRY));
        g.lineTo((float) (p3.x() - camRX), (float) (p3.y() - camRY));
        g.closePath();
        g.fillPath();
      }
    }
  }
}
