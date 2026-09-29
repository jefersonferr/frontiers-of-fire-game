package fronteiras.sim;

/**
 * Os tipos de unidade, com os números da planilha de personagens.
 *
 * <p>A conversão é a mesma que o JS documenta em {@code KIND_STATS}:
 * letalidade → {@code ataque} direto; tempo entre ataques → {@code recarga}
 * = 300 ms × o número entre parênteses; resistência → {@code vida} = valor
 * × 10; velocidade → {@code passo} = valor × 0,011. O alcance não está na
 * planilha: vem da arma.
 *
 * <p><b>Prédio é tipo de unidade</b>, como no jogo — e pelo mesmo motivo:
 * ele apanha, é selecionável e tem ordens próprias. O que o distingue é
 * {@code passo == 0} e {@code ataque == 0}, e a receita em {@link Receita}.
 */
public enum Tipo {
  // combatentes coloniais
  SOLDADO("soldado", 60, 10, 78, 0.055, 1200),
  MILICIANO("miliciano", 60, 10, 78, 0.055, 1200),
  DRAGAO("dragao", 100, 8, 24, 0.110, 600),

  // combatentes kaingang
  KAINGANG("kaingang", 40, 4, 18, 0.077, 300),
  KAINGANG_ARQUEIRO("kaingang-arqueiro", 60, 7, 92, 0.077, 600),

  // torre: estrutura que atira
  TORRE("torre", 260, 9, 132, 0, 700),
  /**
   * Os dois canhões da expedição. Alcançam mais (210) e batem mais forte
   * (26) que a torre, mas recarregam em 5,2 s: 5,0 de dano por segundo
   * contra os 12,9 dela. O que compram é alcance e o golpe que desmancha um
   * grupo — e têm munição contada, que este motor ainda não modela.
   */
  CANHAO("canhao", 200, 26, 210, 0, 5200),

  // quem não combate
  TRABALHADOR("trabalhador", 40, 0, 0, 0.044, 99999),
  ALDEAO("aldeao", 40, 0, 0, 0.044, 99999),
  ALDEIA_MULHER("aldeia-mulher", 40, 0, 0, 0.060, 99999),
  ALDEIA_CRIANCA("aldeia-crianca", 30, 0, 0, 0.070, 99999),
  PADRE("padre", 55, 0, 0, 0.040, 99999),
  PAJE("paje", 55, 0, 0, 0.058, 99999),

  // prédios que formam gente
  OCA_GRANDE("oca-grande", 420, 0, 0, 0, 99999),
  OCA("oca", 190, 0, 0, 0, 99999),
  CASA_COMANDO("casa-comando", 460, 0, 0, 0, 99999),
  QUARTEL("quartel", 520, 0, 0, 0, 99999);

  private final String chaveJs;
  private final double vida;
  private final double ataque;
  private final double alcance;
  private final double passo;
  private final double recarga;

  Tipo(String chaveJs, double vida, double ataque, double alcance, double passo, double recarga) {
    this.chaveJs = chaveJs;
    this.vida = vida;
    this.ataque = ataque;
    this.alcance = alcance;
    this.passo = passo;
    this.recarga = recarga;
  }

  public String chaveJs() { return chaveJs; }
  public double vida() { return vida; }
  public double ataque() { return ataque; }
  public double alcance() { return alcance; }
  public double passo() { return passo; }
  public double recarga() { return recarga; }

  /** Prédio: não anda, não atira, e forma gente. Ver {@link Receita}. */
  public boolean ehPredio() {
    return this == OCA_GRANDE || this == OCA || this == CASA_COMANDO || this == QUARTEL;
  }

  /**
   * Come ração? Gente come; prédio e torre, não.
   *
   * <p>É o {@code ESTRUTURAS} do JS. Pôr um prédio na conta de bocas faria
   * a despensa pagar ração para uma parede.
   */
  public boolean comeRacao() {
    return this != TORRE && this != CANHAO && !ehPredio();
  }

  /** Entra na contagem que decide o desfecho da batalha. */
  public boolean entraNaBatalha() {
    if (ehPredio()) return false;
    return switch (this) {
      case TRABALHADOR, ALDEAO, ALDEIA_MULHER, ALDEIA_CRIANCA, PADRE, PAJE -> false;
      default -> true;
    };
  }

  /** Acha o tipo pelo nome que ele tem no JS. */
  public static Tipo porChaveJs(String chave) {
    for (Tipo t : values()) {
      if (t.chaveJs.equals(chave)) return t;
    }
    throw new IllegalArgumentException("tipo desconhecido no JS: " + chave);
  }
}
