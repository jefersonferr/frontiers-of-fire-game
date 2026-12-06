package fronteiras.sim;

/**
 * A DESPENSA DE UM LADO: alimento, madeira, semente — e a fome.
 *
 * <p>Cada lado tem a sua, e elas são independentes: o fortim em fome não
 * mexe no que a aldeia guardou. Foi o defeito que o jogo teve enquanto a
 * madeira era uma só para os dois.
 *
 * <p>O que esta classe NÃO faz é decidir quanta gente há. Ela recebe o
 * número de bocas e o número de fogueiras a cada passo. Assim ela é
 * testável sozinha — e o teste dela é o que amarra o motor aos números
 * medidos no navegador.
 */
public final class Despensa {

  private double alimento;
  private double madeira;
  private int sementes;

  /** Verdadeiro enquanto a despensa está seca e a gente perde vida. */
  private boolean emFome;

  public Despensa(double alimento, double madeira, int sementes) {
    this.alimento = alimento;
    this.madeira = madeira;
    this.sementes = sementes;
  }

  public double alimento() { return alimento; }
  public double madeira() { return madeira; }
  public int sementes() { return sementes; }
  public boolean emFome() { return emFome; }

  public void guardarAlimento(double quanto) { alimento += quanto; }
  /** O estoque exato de um instante do jogo — para os testes de espelho. */
  void definir(double alimento, double madeira) { this.alimento = alimento; this.madeira = madeira; }
  void definirSementes(int sementes) { this.sementes = sementes; }
  public void guardarMadeira(double quanto) { madeira += quanto; }

  /**
   * Tira alimento e madeira, se houver os dois.
   *
   * <p>Devolve false e <b>não tira nada</b> quando falta qualquer um: pagar
   * metade de uma encomenda seria perder o recurso sem receber nada.
   */
  public boolean pagar(int custoAlimento, int custoMadeira) {
    if (alimento < custoAlimento || madeira < custoMadeira) return false;
    alimento -= custoAlimento;
    madeira -= custoMadeira;
    return true;
  }

  /** Devolve o que uma encomenda cancelada tinha pago. */
  public void devolver(int custoAlimento, int custoMadeira) {
    alimento += custoAlimento;
    madeira += custoMadeira;
  }

  /**
   * A RAÇÃO DO PASSO. Cada boca tira {@link Constantes#RACAO} por ms.
   *
   * <p>Quando a conta não fecha, a despensa vai a zero e o lado entra em
   * fome — e é {@link #emFome()} que a batalha lê para tirar vida de todo
   * mundo. A despensa que volta a encher desliga isso no mesmo passo, sem
   * carência nenhuma: fome não é sentença.
   */
  public void consumirRacao(int bocas, double dtMs) {
    double conta = bocas * Constantes.RACAO * dtMs;
    double sobra = alimento - conta;
    alimento = Math.max(0, sobra);
    emFome = conta > 0 && sobra <= 0;
  }

  /** As fogueiras queimam lenha do monte deste lado. */
  public void queimarFogueiras(int quantas, double dtMs) {
    if (madeira <= 0) return;
    // a ordem do produto é a do jogo (consumo × dt × fogueiras): em ponto
    // flutuante a ordem muda o último bit
    madeira = Math.max(0, madeira - Constantes.FOGUEIRA_CONSUMO * dtMs * quantas);
  }

  /** Semente é insumo: sai do saco na hora da ordem, e não se colhe. */
  public boolean gastarSemente() {
    if (sementes < Constantes.CUSTO_SEMENTE) return false;
    sementes -= Constantes.CUSTO_SEMENTE;
    return true;
  }

  /** Quanto este lado tem do que a frente de trabalho rende. */
  public double estoqueDe(Rendimento r) {
    return r == Rendimento.MADEIRA ? madeira : alimento;
  }

  /** Está abaixo da reserva do que esta frente rende? Ver RESERVA no JS. */
  public boolean falta(Rendimento r) {
    return r == Rendimento.MADEIRA
        ? madeira < Constantes.RESERVA_MADEIRA
        : alimento < Constantes.RESERVA_ALIMENTO;
  }

  /** O que uma frente de trabalho devolve. É o {@code rende} do JS. */
  public enum Rendimento { MADEIRA, ALIMENTO }
}
