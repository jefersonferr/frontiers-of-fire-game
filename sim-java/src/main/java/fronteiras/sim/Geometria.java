package fronteiras.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * O MAPA, com as mesmas coordenadas do jogo.
 *
 * <p>Isto é geometria copiada, e o {@code EspelhamentoTest} <b>não</b> a
 * cobre: são dezenas de coordenadas derivadas umas das outras, e espelhá-las
 * por leitura de texto daria um teste que quebra em qualquer reorganização
 * do layout. A defesa aqui é outra, e é a que importa para o que este motor
 * serve: a <b>taxa de entrega</b> que esta geometria produz é conferida
 * contra o que foi cronometrado no navegador (ver {@code ColetaTest}). Se as
 * distâncias estiverem erradas, a taxa não bate, e o teste acusa.
 *
 * <p>Por que a geometria importa tanto: o ciclo de coleta é ida, colheita e
 * volta, e a viagem domina o ciclo nas frentes longas. Foi por isso que, no
 * jogo, aumentar o passo do trabalhador em 29% rendeu +32% de alimento mas
 * +89% de madeira — as frentes de corte são as que ficam longe.
 */
public final class Geometria {

  private Geometria() {}

  public static final double MUNDO_L = Constantes.WORLD_W;
  public static final double MUNDO_A = Constantes.WORLD_H;

  // fortim: const fw = 470, fh = 470, fx = WORLD_W - 660, fy = (WORLD_H - fh) / 2
  public static final double FORTE_L = 470, FORTE_A = 470;
  public static final double FORTE_X = MUNDO_L - 660;
  public static final double FORTE_Y = (MUNDO_A - FORTE_A) / 2;
  public static final double FORTE_CX = FORTE_X + FORTE_L / 2;
  public static final double FORTE_CY = FORTE_Y + FORTE_A / 2;

  /** Onde o colonial entrega: {@code this.paiol}. */
  public static final double PAIOL_X = FORTE_X + FORTE_L * 0.70;
  public static final double PAIOL_Y = FORTE_Y + FORTE_A * 0.66;

  /** Onde o kaingang entrega: o centro da aldeia, que é a oca-grande. */
  public static final double ALDEIA_X = 420;
  public static final double ALDEIA_Y = MUNDO_A * 0.5;

  /** A carga é entregue na PORTA, não no meio do prédio. */
  public static final double RAIO_ENTREGA = 44;

  public static boolean dentroDoForte(double x, double y) {
    return x >= FORTE_X && x <= FORTE_X + FORTE_L
        && y >= FORTE_Y && y <= FORTE_Y + FORTE_A;
  }

  private static double presa(double v, double min, double max) {
    return Math.max(min, Math.min(max, v));
  }

  /** As frentes do mapa, na mesma ordem em que o jogo as semeia. */
  public static List<Frente> semear() {
    List<Frente> saida = new ArrayList<>();
    int[] id = { 0 };

    // --- do lado do fortim: polares a partir do centro dele
    java.util.function.BiConsumer<Trabalho, double[][]> porAngulo = (tipo, pares) -> {
      for (double[] p : pares) {
        double rad = Math.toRadians(p[0]);
        double x = presa(FORTE_CX + Math.cos(rad) * p[1], 60, MUNDO_L - 60);
        double y = presa(FORTE_CY + Math.sin(rad) * p[1], 60, MUNDO_A - 60);
        saida.add(new Frente(id[0]++, tipo, x, y, p[2], false));
      }
    };
    porAngulo.accept(Trabalho.MADEIRA, new double[][] {
        { 200, 320, 420 }, { 158, 430, 420 }, { 250, 700, 420 }, { 214, 980, 420 },
        { 140, 520, 420 }, { 196, 1180, 420 }, { 132, 840, 420 }, { 118, 620, 420 } });
    porAngulo.accept(Trabalho.FRUTA, new double[][] {
        { 232, 340, 260 }, { 188, 560, 260 }, { 170, 900, 260 },
        { 205, 720, 260 }, { 262, 460, 260 }, { 180, 1240, 260 } });
    porAngulo.accept(Trabalho.CACA, new double[][] {
        { 236, 1080, 340 }, { 150, 1320, 340 }, { 222, 1420, 340 }, { 166, 1150, 340 } });

    // as duas roças DENTRO da paliçada: pouco rendimento, mas seguras
    saida.add(new Frente(id[0]++, Trabalho.PLANTIO,
        FORTE_X + FORTE_L * 0.72, FORTE_Y + FORTE_A * 0.24, 500, false));
    saida.add(new Frente(id[0]++, Trabalho.PLANTIO,
        FORTE_X + FORTE_L * 0.80, FORTE_Y + FORTE_A * 0.40, 500, false));

    // --- do lado da aldeia: deslocamentos a partir do terreiro
    java.util.function.BiConsumer<Trabalho, double[][]> porAldeia = (tipo, pares) -> {
      for (double[] p : pares) {
        saida.add(new Frente(id[0]++, tipo,
            presa(ALDEIA_X + p[0], 60, MUNDO_L - 60),
            presa(ALDEIA_Y + p[1], 60, MUNDO_A - 60), p[2], true));
      }
    };
    porAldeia.accept(Trabalho.FRUTA, new double[][] {
        { -190, -150, 260 }, { -230, 90, 260 }, { -120, 220, 260 } });
    porAldeia.accept(Trabalho.CACA, new double[][] {
        { -330, -60, 340 }, { -280, 250, 340 }, { -150, -290, 340 } });
    porAldeia.accept(Trabalho.MADEIRA, new double[][] {
        { -300, -220, 420 }, { -360, 120, 420 }, { -240, 330, 420 } });

    // --- pesca: os três pesqueiros da aldeia, na margem do rio
    List<double[]> rio = rio();
    double[] fracoes = { 0.10, 0.18, 0.34 };
    for (double t : fracoes) {
      int idx = Math.min(rio.size() - 2, (int) Math.round(t * (rio.size() - 1)));
      double[] p0 = rio.get(idx), p1 = rio.get(idx + 1);
      double comp = Math.hypot(p1[0] - p0[0], p1[1] - p0[1]);
      if (comp == 0) comp = 1;
      double nx = -(p1[1] - p0[1]) / comp, ny = (p1[0] - p0[0]) / comp;
      // a normal vira para o lado da aldeia
      if ((ALDEIA_X - p0[0]) * nx + (ALDEIA_Y - p0[1]) * ny < 0) { nx = -nx; ny = -ny; }
      double mx = (p0[0] + p1[0]) / 2, my = (p0[1] + p1[1]) / 2;
      saida.add(new Frente(id[0]++, Trabalho.PESCA,
          presa(mx + nx * (RIO_MEIA + 7), 60, MUNDO_L - 60),
          presa(my + ny * (RIO_MEIA + 7), 60, MUNDO_A - 60), 320, true));
    }

    // --- pesca: os três da lagoa, ao norte do fortim e do lado colonial
    double lgx = FORTE_X + FORTE_L * 0.35, lgy = FORTE_Y - 420, lgrx = 200, lgry = 120;
    for (double f : new double[] { -0.62, 0.0, 0.62 }) {
      double ang = Math.PI / 2 + f;
      double bx = lgx + Math.cos(ang) * lgrx, by = lgy + Math.sin(ang) * lgry;
      double comp = Math.hypot(Math.cos(ang) / lgrx, Math.sin(ang) / lgry);
      if (comp == 0) comp = 1;
      double nx = (Math.cos(ang) / lgrx) / comp, ny = (Math.sin(ang) / lgry) / comp;
      saida.add(new Frente(id[0]++, Trabalho.PESCA,
          presa(bx + nx * 12, 60, MUNDO_L - 60),
          presa(by + ny * 12, 60, MUNDO_A - 60), 340, false));
    }
    return saida;
  }

  /** Meia-largura do rio, em unidades de mundo. */
  public static final double RIO_MEIA = 30;

  /** O leito do rio, com o mesmo serpenteio do jogo. */
  public static List<double[]> rio() {
    List<double[]> pontos = new ArrayList<>();
    double deX = ALDEIA_X + 190, deY = MUNDO_A + 80;
    double ateX = FORTE_X + FORTE_L * 0.35, ateY = FORTE_Y - 420;
    for (int i = 0; i <= 22; i++) {
      double t = i / 22.0;
      double bx = deX + (ateX - deX) * t;
      double by = deY + (ateY - deY) * t;
      double serpente = Math.sin(t * Math.PI * 3.1) * 150 * (1 - t * 0.35);
      pontos.add(new double[] {
          presa(bx + serpente, 60, MUNDO_L - 60),
          presa(by + Math.cos(t * Math.PI * 2.2) * 90, 40, MUNDO_A - 40) });
    }
    return pontos;
  }
}
