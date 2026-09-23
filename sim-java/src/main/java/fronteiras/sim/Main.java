package fronteiras.sim;

import java.util.Locale;

/**
 * O CLI do motor. É o único lugar desta fatia que imprime — o núcleo não
 * sabe o que é saída.
 *
 * <pre>
 *   mvn -q exec:java                    uma batalha, com a linha do tempo
 *   java -jar sim.jar relogio           o relógio da fome nas 3 dificuldades
 *   java -jar sim.jar racao             a taxa de ração, boca por boca
 * </pre>
 */
public final class Main {

  public static void main(String[] args) {
    String cmd = args.length > 0 ? args[0] : "linha";
    switch (cmd) {
      case "relogio" -> relogioDaFome();
      case "racao" -> taxaDeRacao();
      default -> linhaDoTempo();
    }
  }

  /** Uma batalha, com a despensa amostrada a cada 15 s de simulação. */
  private static void linhaDoTempo() {
    Batalha b = new Batalha(Config.padrao(1810L));
    cab("UMA BATALHA — despensa dos dois lados, sem ninguém colhendo");
    System.out.printf(Locale.ROOT, "%6s  %8s %8s %6s   %8s %8s %6s  %s%n",
        "t(s)", "fort.ali", "fort.mad", "bocas", "ald.ali", "ald.mad", "bocas", "fome");

    double proximaAmostra = 0;
    while (b.desfecho() == Batalha.Desfecho.INDEFINIDO && b.decorridoS() < 400) {
      if (b.decorridoS() >= proximaAmostra) {
        linha(b);
        proximaAmostra += 15;
      }
      b.passo();
    }
    linha(b);
    System.out.printf(Locale.ROOT,
        "%ndesfecho: %s em %.1f s  |  mortos de fome: fortim %d, aldeia %d%n",
        b.desfecho(), b.decorridoS(),
        b.mortosDeFome(Lado.COLONIAL), b.mortosDeFome(Lado.KAINGANG));
  }

  private static void linha(Batalha b) {
    Despensa f = b.despensa(Lado.COLONIAL);
    Despensa a = b.despensa(Lado.KAINGANG);
    String fome = (f.emFome() ? "fortim " : "") + (a.emFome() ? "aldeia" : "");
    System.out.printf(Locale.ROOT, "%6.0f  %8.0f %8.0f %6d   %8.0f %8.0f %6d  %s%n",
        b.decorridoS(), f.alimento(), f.madeira(), b.bocas(Lado.COLONIAL),
        a.alimento(), a.madeira(), b.bocas(Lado.KAINGANG), fome);
  }

  /**
   * O RELÓGIO DA FOME. Quanto tempo cada lado aguenta sem ninguém colhendo,
   * e quando o primeiro cai — nas três dificuldades, porque o ritmo delas
   * multiplica o passo de tempo e portanto a velocidade com que se come.
   */
  private static void relogioDaFome() {
    cab("RELÓGIO DA FOME — ninguém colhe, e o ritmo da dificuldade conta");
    System.out.printf(Locale.ROOT, "%-9s %-9s %10s %10s %12s%n",
        "dificul.", "lado", "secou(s)", "1o morto", "mortos/60s");

    for (Config.Dificuldade d : Config.Dificuldade.values()) {
      for (Lado lado : Lado.values()) {
        Batalha b = new Batalha(new Config(
            Config.Terreno.ALTO_DEFENSAVEL, Lado.COLONIAL, d, 1810L));
        double secou = -1, primeiro = -1, aos60 = -1;
        // NÃO para no desfecho: este relatório é o relógio da fome de CADA
        // lado, e parar quando o outro colapsa deixava a coluna do fortim
        // em branco no médio e no difícil.
        while (b.decorridoS() < 600) {
          b.passo();
          if (secou < 0 && b.despensa(lado).emFome()) secou = b.decorridoS();
          if (primeiro < 0 && b.mortosDeFome(lado) > 0) primeiro = b.decorridoS();
          if (secou >= 0 && aos60 < 0 && b.decorridoS() - secou >= 60) {
            aos60 = b.mortosDeFome(lado);
          }
        }
        System.out.printf(Locale.ROOT, "%-9s %-9s %10s %10s %12s%n",
            d.chaveJs(), lado.chaveJs(),
            secou < 0 ? "—" : String.format(Locale.ROOT, "%.1f", secou),
            primeiro < 0 ? "—" : String.format(Locale.ROOT, "%.1f", primeiro),
            aos60 < 0 ? "—" : String.valueOf((int) aos60));
      }
    }
  }

  /**
   * A TAXA DE RAÇÃO, contra a conta fechada. No navegador foram medidos
   * 1,224 por segundo com 51 bocas do fortim; a conta prevista é a mesma, e
   * é isso que esta saída põe lado a lado.
   */
  private static void taxaDeRacao() {
    cab("RAÇÃO — medido no motor contra a conta fechada");
    Batalha b = new Batalha(Config.padrao(1810L));
    for (Lado lado : Lado.values()) {
      int bocas = b.bocas(lado);
      double antes = b.despensa(lado).alimento();
      double t0 = b.decorridoS();
      for (int i = 0; i < 600; i++) b.passo();   // 10 s de simulação
      double medido = (antes - b.despensa(lado).alimento()) / (b.decorridoS() - t0);
      double previsto = bocas * Constantes.RACAO * 1000;
      System.out.printf(Locale.ROOT,
          "%-9s  bocas %3d   medido %.3f /s   previsto %.3f /s   erro %.2e%n",
          lado.chaveJs(), bocas, medido, previsto, Math.abs(medido - previsto));
    }
  }

  private static void cab(String titulo) {
    System.out.println();
    System.out.println(titulo);
    System.out.println("=".repeat(titulo.length()));
  }

  private Main() {}
}
