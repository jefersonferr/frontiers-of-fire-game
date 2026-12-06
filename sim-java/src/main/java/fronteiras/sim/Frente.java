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
  /**
   * A roça cresce de 0 a 1 e só se colhe a partir de 0,6. Tudo o que não é
   * roça plantada nasce maduro.
   */
  private double maduro = 1;

  public Frente(int id, Trabalho tipo, double x, double y, double quantidade, boolean daAldeia) {
    this.id = id;
    this.tipo = tipo;
    this.x = x;
    this.y = y;
    this.quantidade = quantidade;
    this.quantidadeInicial = quantidade;
    this.daAldeia = daAldeia;
  }

  /** Quanto a roça plantada leva de 0 a 1, em ms; 0 = não cresce (já nasce madura). */
  private double crescerMs;

  /** Roça recém-plantada: verde, e cresce em {@code crescerMs}. */
  public void semear(double crescerMs) { this.maduro = 0; this.crescerMs = crescerMs; }

  /** Um passo de crescimento, como no update() do jogo. */
  public void crescer(double dt) {
    if (crescerMs > 0 && maduro < 1) maduro = Math.min(1, maduro + dt / crescerMs);
  }

  /** Desenho (variante) e, para o pinhão colhido de pé, de que árvore do cenário. */
  int variante;
  int deCenario = -1;
  double alturaOriginal;

  public int variante() { return variante; }
  public int deCenario() { return deCenario; }
  public double alturaOriginal() { return alturaOriginal; }

  public double maduro() { return maduro; }
  public void amadurecer(double maduro) { this.maduro = maduro; }
  /** No jogo: roça verde (maduro abaixo de 0,6) não se colhe nem se procura. */
  public boolean verde() { return maduro < 0.6; }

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
    return Caminho.hypot(x - px, y - py);
  }
}
