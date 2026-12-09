package fronteiras.sim;

import java.util.Locale;

/**
 * Roda as políticas em N mundos e imprime a tabela — a média por política e,
 * com {@code -v}, cada mundo:
 * {@code java -cp target/classes:target/test-classes fronteiras.sim.Fase1EquilibrioMedir [mundos] [-v]}.
 */
public final class Fase1EquilibrioMedir {
  public static void main(String[] a) {
    int mundos = a.length > 0 && !a[0].equals("-v") ? Integer.parseInt(a[0]) : 6;
    boolean v = a.length > 0 && a[a.length - 1].equals("-v");
    System.out.printf(Locale.ROOT, "%-20s %5s %9s %8s %9s %9s %6s%n", "política", "vit.", "duração", "estrada",
        "degred.", "volunt.", "pico");
    for (Fase1Equilibrio.Politica p : Fase1Equilibrio.politicas()) {
      int vit = 0;
      double min = 0, est = 0, deg = 0, vol = 0, pico = 0;
      StringBuilder por = new StringBuilder();
      for (long s = 1; s <= mundos; s++) {
        Fase1Equilibrio.Medida m = Fase1Equilibrio.jogar(p, s);
        if (m.resultado().equals("vitoria")) vit++;
        min += m.minutos();
        est += m.estradaMin();
        deg += m.degredados();
        vol += m.voluntarios();
        pico += m.picoRevolta();
        por.append(String.format(Locale.ROOT, " %.2f/%d/%d", m.minutos(), m.degredados(), m.voluntarios()));
      }
      System.out.printf(Locale.ROOT, "%-20s %d/%d %8.2f m %7.2f m %5.1f/14 %5.1f/8 %5.0f%%%s%n", p.nome(), vit, mundos,
          min / mundos, est / mundos, deg / mundos, vol / mundos, pico / mundos, v ? "  |" + por : "");
    }
  }
}
