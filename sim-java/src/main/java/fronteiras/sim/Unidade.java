package fronteiras.sim;

/**
 * Uma pessoa ou um prédio no tabuleiro.
 *
 * <p>Prédio é unidade, como no jogo: ele apanha e tem ordens próprias. O
 * que muda é {@link Tipo#ehPredio()} e a encomenda em curso.
 *
 * <p>A posição está aqui desde já, embora a fatia atual do motor não mexa
 * nela: é o núcleo do jogo no desktop, e um núcleo que não sabe onde as
 * coisas estão teria de ser refeito para ganhar caminho e colisão.
 */
public final class Unidade {

  private final int id;
  private final Lado lado;
  private final Tipo tipo;

  private double x;
  private double y;
  private double vida;
  private final double vidaMaxima;
  private boolean viva = true;

  /** Quem vive na aldeia: coleta sozinho, e anda no passo de casa. */
  private boolean daAldeia;

  /** Encomenda em curso, se este for um prédio. */
  private Encomenda encomenda;

  /** Quantos já saíram por esta porta — gira o ângulo de saída. */
  private int saidas;

  public Unidade(int id, Lado lado, Tipo tipo, double x, double y) {
    this(id, lado, tipo, x, y, tipo.vida());
  }

  public Unidade(int id, Lado lado, Tipo tipo, double x, double y, double vidaMaxima) {
    this.id = id;
    this.lado = lado;
    this.tipo = tipo;
    this.x = x;
    this.y = y;
    this.vidaMaxima = vidaMaxima;
    this.vida = vidaMaxima;
  }

  public int id() { return id; }
  public Lado lado() { return lado; }
  public Tipo tipo() { return tipo; }
  public double x() { return x; }
  public double y() { return y; }
  public double vida() { return vida; }
  public double vidaMaxima() { return vidaMaxima; }
  public boolean viva() { return viva; }
  public boolean daAldeia() { return daAldeia; }
  public Encomenda encomenda() { return encomenda; }
  public int saidas() { return saidas; }

  public void posicionar(double x, double y) { this.x = x; this.y = y; }
  public void marcarDaAldeia() { this.daAldeia = true; }
  public void encomendar(Encomenda e) { this.encomenda = e; }
  public void limparEncomenda() { this.encomenda = null; }
  public int proximaSaida() { return saidas++; }

  /**
   * Tira vida. Devolve true se esta foi a batida que matou — o chamador usa
   * isso para contar a causa da morte sem varrer a lista de novo.
   */
  public boolean ferir(double quanto) {
    if (!viva) return false;
    vida -= quanto;
    if (vida <= 0) {
      vida = 0;
      viva = false;
      return true;
    }
    return false;
  }

  /** Trata: nunca passa da vida cheia, e nunca ressuscita. */
  public void tratar(double quanto) {
    if (!viva) return;
    vida = Math.min(vidaMaxima, vida + quanto);
  }

  /**
   * Entra na conta que decide a batalha?
   *
   * <p>A regra é do jogo, e é de UNIDADE, não de tipo: quem vive na aldeia
   * fica fora mesmo sendo índio de mãos — os quatro coletores são a rotina
   * do lugar, não a coluna de assalto. Em {@code Tipo} isso não caberia,
   * porque {@code daAldeia} é de cada um.
   */
  public boolean entraNaBatalha() {
    return tipo.entraNaBatalha() && !daAldeia;
  }

  /** O passo desta unidade, já com o acréscimo de quem vive na aldeia. */
  public double passo() {
    // ALDEIA_PASSO no JS: a planilha dá 0,077 ao índio de mãos, e esse
    // número vale para a COLUNA DE ASSALTO. Quem vive na aldeia anda um
    // pouco mais — conhece o mato em volta e não está marchando.
    if (daAldeia && tipo == Tipo.KAINGANG) return Constantes.ALDEIA_PASSO;
    return tipo.passo();
  }

  /** Uma encomenda em curso num prédio. */
  public record Encomenda(Receita receita, double restanteMs) {
    public Encomenda avancar(double dtMs) {
      return new Encomenda(receita, restanteMs - dtMs);
    }

    public boolean pronta() {
      return restanteMs <= 0;
    }
  }
}
