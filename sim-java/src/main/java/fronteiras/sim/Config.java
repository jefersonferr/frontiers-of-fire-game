package fronteiras.sim;

/**
 * A configuração de uma batalha: terreno, lado do jogador, dificuldade, e a
 * semente do sorteio.
 *
 * <p><b>A semente é obrigatória.</b> Sem ela não há lote reproduzível — um
 * resultado que não se consegue repetir não serve para comparar antes e
 * depois de uma mudança —, e no futuro não haveria replay no desktop.
 */
public record Config(Terreno terreno, Lado lado, Dificuldade dificuldade, long semente,
                     boolean espadas, Heranca heranca) {

  /**
   * Sem campanha jogada: nenhuma tecnologia comprada. {@code espadas} é a
   * ferraria da Fase 1 — os dragões coloniais nascem com o ataque × 1,35.
   */
  public Config(Terreno terreno, Lado lado, Dificuldade dificuldade, long semente) {
    this(terreno, lado, dificuldade, semente, false);
  }

  /** Sem as cenas narrativas jogadas: a herança neutra, todo medidor em 50. */
  public Config(Terreno terreno, Lado lado, Dificuldade dificuldade, long semente, boolean espadas) {
    this(terreno, lado, dificuldade, semente, espadas, Heranca.NEUTRA);
  }

  /** A mesma configuração, com ou sem as espadas da ferraria. */
  public Config comEspadas(boolean sim) {
    return new Config(terreno, lado, dificuldade, semente, sim, heranca);
  }

  /** A mesma configuração, com o que as cenas narrativas deixaram (o heranca() da cena 06). */
  public Config comHeranca(Heranca h) {
    return new Config(terreno, lado, dificuldade, semente, espadas, h == null ? Heranca.NEUTRA : h);
  }

  public static Config padrao(long semente) {
    return new Config(Terreno.ALTO_DEFENSAVEL, Lado.COLONIAL, Dificuldade.MEDIO, semente);
  }

  /** Os três terrenos do jogo, com o que cada um muda. */
  public enum Terreno {
    CAMPO_ABERTO("campo_aberto", 0.00, false, 1.30),
    ALTO_DEFENSAVEL("alto_defensavel", 0.28, false, 0.85),
    DOIS_POSTOS("dois_postos", 0.10, true, 1.00);

    private final String chaveJs;
    private final double bonusDefesa;
    private final boolean defesaDividida;
    private final double espalhaAtacante;

    Terreno(String chaveJs, double bonusDefesa, boolean defesaDividida, double espalhaAtacante) {
      this.chaveJs = chaveJs;
      this.bonusDefesa = bonusDefesa;
      this.defesaDividida = defesaDividida;
      this.espalhaAtacante = espalhaAtacante;
    }

    public String chaveJs() { return chaveJs; }
    public double bonusDefesa() { return bonusDefesa; }
    public boolean defesaDividida() { return defesaDividida; }
    public double espalhaAtacante() { return espalhaAtacante; }
  }

  /**
   * As três dificuldades. {@code fator} mexe no efetivo COMBATENTE do lado
   * do jogador; {@code ritmo} multiplica o passo de tempo da simulação.
   *
   * <p>Se 1,2 / 1,0 / 0,8 produz mesmo fácil, médio e difícil é uma das
   * perguntas que nunca foram medidas — e é das primeiras que o lote deve
   * responder.
   */
  public enum Dificuldade {
    FACIL("facil", 1.2, 0.80),
    MEDIO("medio", 1.0, 1.00),
    DIFICIL("dificil", 0.8, 1.25);

    private final String chaveJs;
    private final double fator;
    private final double ritmo;

    Dificuldade(String chaveJs, double fator, double ritmo) {
      this.chaveJs = chaveJs;
      this.fator = fator;
      this.ritmo = ritmo;
    }

    public String chaveJs() { return chaveJs; }
    public double fator() { return fator; }
    public double ritmo() { return ritmo; }
  }
}
