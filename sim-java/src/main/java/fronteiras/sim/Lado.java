package fronteiras.sim;

/** Os dois lados da batalha. No JS são as strings {@code team}. */
public enum Lado {
  COLONIAL("colonial"),
  KAINGANG("kaingang");

  private final String chaveJs;

  Lado(String chaveJs) {
    this.chaveJs = chaveJs;
  }

  /** O nome que este lado tem no jogo em JavaScript. */
  public String chaveJs() {
    return chaveJs;
  }

  public Lado oposto() {
    return this == COLONIAL ? KAINGANG : COLONIAL;
  }
}
