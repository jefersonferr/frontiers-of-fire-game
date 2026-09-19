package fronteiras.sim;

/**
 * Uma frente de trabalho: uma araucária, uma frutífera, um ponto de caça,
 * um talhão de milho, um pesqueiro. É o {@code resources} do jogo.
 *
 * <p>Ela é <b>consumível</b>, e é isso que faz a disputa existir: a frente
 * que um lado esgota o outro não colhe. {@code daAldeia} marca as que
 * nasceram ao pé da aldeia — não impede ninguém de trabalhar nelas, só pesa
 * na escolha, como no jogo.
 */
public final class Frente {

  private final int id;
  private final Trabalho tipo;
  private final double x;
  private final double y;
  private final double quantidadeInicial;
  private final boolean daAldeia;

  private double quantidade;

  public Frente(int id, Trabalho tipo, double x, double y, double quantidade, boolean daAldeia) {
    this.id = id;
    this.tipo = tipo;
    this.x = x;
    this.y = y;
    this.quantidade = quantidade;
    this.quantidadeInicial = quantidade;
    this.daAldeia = daAldeia;
  }

  public int id() { return id; }
  public Trabalho tipo() { return tipo; }
  public double x() { return x; }
  public double y() { return y; }
  public double quantidade() { return quantidade; }
  public double quantidadeInicial() { return quantidadeInicial; }
  public boolean daAldeia() { return daAldeia; }
  public boolean acabou() { return quantidade <= 0; }

  /** Tira até {@code quanto}; devolve o que realmente saiu. */
  public double tirar(double quanto) {
    double saiu = Math.min(quanto, quantidade);
    quantidade -= saiu;
    return saiu;
  }

  public double distanciaDe(double px, double py) {
    return Math.hypot(x - px, y - py);
  }
}
