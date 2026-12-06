package fronteiras.sim;

/**
 * Os tipos de frente de trabalho. É o {@code TRABALHO} do jogo.
 *
 * <p>{@code porViagem} é quanto se carrega de cada vez, {@code tempoMs} o
 * tanto que se leva para encher os braços, e {@code alcance} a distância a
 * que já dá para trabalhar sem encostar no ponto. Caçar rende mais por
 * viagem e demora mais; a roça rende pouco mas fica dentro da paliçada.
 */
public enum Trabalho {
  MADEIRA("madeira", Despensa.Rendimento.MADEIRA, 22, 1100, 18),
  FRUTA("fruta", Despensa.Rendimento.ALIMENTO, 16, 850, 16),
  CACA("caca", Despensa.Rendimento.ALIMENTO, 28, 1700, 20),
  PLANTIO("plantio", Despensa.Rendimento.ALIMENTO, 18, 1300, 16),
  // a semente da araucária, colhida com a árvore de pé (ver COLHEITA no jogo)
  PINHAO("pinhao", Despensa.Rendimento.ALIMENTO, 20, 1200, 18),
  PESCA("pesca", Despensa.Rendimento.ALIMENTO, 24, 1500, 22);

  private final String chaveJs;
  private final Despensa.Rendimento rende;
  private final int porViagem;
  private final int tempoMs;
  private final int alcance;

  Trabalho(String chaveJs, Despensa.Rendimento rende, int porViagem, int tempoMs, int alcance) {
    this.chaveJs = chaveJs;
    this.rende = rende;
    this.porViagem = porViagem;
    this.tempoMs = tempoMs;
    this.alcance = alcance;
  }

  public String chaveJs() { return chaveJs; }
  public Despensa.Rendimento rende() { return rende; }
  public int porViagem() { return porViagem; }
  public int tempoMs() { return tempoMs; }
  public int alcance() { return alcance; }

  public static Trabalho porChaveJs(String chave) {
    for (Trabalho t : values()) {
      if (t.chaveJs.equals(chave)) return t;
    }
    throw new IllegalArgumentException("frente desconhecida no JS: " + chave);
  }
}
