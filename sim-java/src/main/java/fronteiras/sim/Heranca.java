package fronteiras.sim;

import java.util.Map;

/**
 * A HERANÇA DAS DECISÕES na batalha — o {@code heranca()} da cena 06.
 *
 * <p>As cinco cenas narrativas registram medidores (suprimento, tensão,
 * confiança, informação, autoridade, atrito, corte de suprimento, confiança
 * entre parcialidades), e a batalha os transforma no estado com que o
 * fortim e o assalto começam: o paiol, a lenha, as sementes, a guarda, a
 * vista da torre, a demora das ondas, a firmeza da tropa e o tamanho da
 * coluna. Sem partida jogada, todo medidor vale 50 ({@link #NEUTRA}), e cada
 * efeito dá o valor-base.
 *
 * <p>As fórmulas são as do JS, na mesma ordem de operações; conferidas
 * contra o jogo, campo a campo, pelo {@code HerancaEspelhoTest}.
 */
public record Heranca(double suprimento, double tensao, double confianca, double informacao,
                      double autoridade, double atrito, double corte, double unidade, boolean jogou) {

  /** Sem partida narrativa jogada: todo medidor em 50. */
  public static final Heranca NEUTRA = new Heranca(50, 50, 50, 50, 50, 50, 50, 50, false);

  /**
   * Lê as escolhas como o {@code heranca()}: o que falta ou não é número
   * vale 50, e a tensão é a maior entre a da colheita (01) e a do
   * abarracamento (03).
   *
   * @param escolhas por cena ("01".."05"), os números registrados com a escolha
   */
  public static Heranca de(Map<String, Map<String, Double>> escolhas) {
    Map<String, Double> d1 = escolhas.getOrDefault("01", Map.of()), d2 = escolhas.getOrDefault("02", Map.of()),
        d3 = escolhas.getOrDefault("03", Map.of()), d4 = escolhas.getOrDefault("04", Map.of()),
        d5 = escolhas.getOrDefault("05", Map.of());
    boolean jogou = false;
    for (String k : new String[] {"01", "02", "03", "04", "05"}) jogou |= escolhas.containsKey(k);
    return new Heranca(
        n(d1, "suprimento"),
        Math.max(n(d1, "tensao"), n(d3, "tensao")),
        n(d2, "confianca"), n(d2, "informacao"),
        n(d3, "autoridade"), n(d3, "atrito"),
        n(d4, "corteSuprimento"), n(d5, "confiancaParcialidades"), jogou);
  }

  private static double n(Map<String, Double> d, String chave) {
    Double v = d.get(chave);
    return v == null || v.isNaN() ? 50 : v;
  }

  /** O milho salvo na roça da Esperança está no paiol quando a batalha começa. */
  public double alimentoInicial() {
    return Math.round(suprimento * 4);
  }

  /** O suprimento cortado (Decisão 5, leitura Kaingang) é lenha que não chegou. */
  public double madeiraInicial() {
    return Math.round(60 + (100 - corte) * 3.0);
  }

  /** Parte do milho salvo foi guardada como semente. */
  public int sementesIniciais() {
    return (int) Math.max(4, Math.round(4 + suprimento / 6));
  }

  /** A tensão alarga a guarda: a guarnição persegue mais longe do posto. */
  public double guarda() {
    return Math.round(Constantes.GUARDA_FORTIM * (1 + (tensao - 50) / 100 * 0.7));
  }

  /** A informação alarga o que a torre e a guarnição enxergam. */
  public double visao() {
    return 1 + (informacao - 50) / 100 * 0.5;
  }

  /** A confiança atrasa o assalto. */
  public double atraso() {
    return 0.7 + confianca / 100 * 0.6;
  }

  /** A autoridade do capelão dá firmeza (vida) a trabalhadores e milicianos. */
  public double firmeza() {
    return 0.85 + autoridade / 100 * 0.3;
  }

  /** O atrito (03) e a confiança entre parcialidades (05) engrossam a coluna. */
  public double forcaAtaque() {
    return 1 + ((atrito - 50) + (unidade - 50)) / 400;
  }
}
