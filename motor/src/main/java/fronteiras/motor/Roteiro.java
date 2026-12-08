package fronteiras.motor;

import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;

/**
 * O ROTEIRO DE UMA CENA NARRATIVA: o que muda de uma para outra, e só isso.
 *
 * <p>O texto não mora aqui — vem de {@code cenas/NN.json}, tirado da cena
 * pelo {@code tools/textos-cenas.mjs}. Aqui fica o que no HTML é código: o
 * modo (lado que trava, como a Decisão 6, ou leituras que se trocam à
 * vontade, como as Decisões 4 e 5), o céu do palco (o gradiente do
 * {@code .stage-wrap}), o cenário, e os medidores do HUD — com o valor e a
 * cor iniciais do HTML e as faixas de cor do {@code applyChoice}.
 */
record Roteiro(String id, String chaveTexto, Modo modo, int[][] ceu, Cenario cenario,
               Map<String, List<Chip>> hud, Object[][] rotulos) {

  /** As cenas sem rótulo de contagem sobre o palco. */
  private static final Object[][] SEM_ROTULOS = {};

  enum Modo {
    /** Escolhe-se o lado no começo, e ele trava (Decisão 6). */
    LADO,
    /** Duas leituras que se trocam livremente; abre na colonial (Decisões 4 e 5). */
    LENTE,
    /**
     * Uma perspectiva só (Decisões 1 e 3): o texto e as escolhas no HTML, os
     * resultados no localize, e "Tentar outra" zera os medidores.
     */
    SIMPLES
  }

  /** A perspectiva única das cenas SIMPLES, como chave do HUD. */
  static final String UNICA = "unica";

  /** O cenário da cena, no espaço de projeto 900 x 506. */
  interface Cenario {
    void desenhar(Pincel g, String lente, float tempo);
  }

  /**
   * Um chip do HUD: um valor em texto ou um medidor. {@code campo} é o nome
   * no {@code outcome} da escolha; {@code cor} dá a cor da barra pelo valor
   * (null: a cor não muda, como a autoridade da cena 03).
   */
  record Chip(String rotulo, String campo, boolean medidor, String inicialTexto, float inicial,
              int corInicial, DoubleFunction<Integer> cor) {

    static Chip valor(String rotulo, String campo) {
      return new Chip(rotulo, campo, false, "—", 0, 0, null);
    }

    static Chip medidor(String rotulo, String campo, float inicial, int corInicial, DoubleFunction<Integer> cor) {
      return new Chip(rotulo, campo, true, null, inicial, corInicial, cor);
    }
  }

  static final int VERDE = 0x5c7a3d, AMBAR = 0xb8862f, RUBRO = 0x963826;

  /** As faixas do HTML: mais é pior (">60 danger, >35 warn"). */
  static DoubleFunction<Integer> acima(double perigo, double alerta) {
    return v -> v > perigo ? RUBRO : v > alerta ? AMBAR : VERDE;
  }

  /** Menos é pior ("<35 danger, <60 warn"). */
  static DoubleFunction<Integer> abaixo(double perigo, double alerta) {
    return v -> v < perigo ? RUBRO : v < alerta ? AMBAR : VERDE;
  }

  private static final int[][] CEU_DIA = {{0, 0x7ab1da}, {42, 0xb7d6e8}, {60, 0xd8e3d6}, {100, 0xd8e3d6}};
  private static final int[][] CEU_TARDE = {{0, 0x425b8c}, {24, 0x6d6f96}, {52, 0xb77467}, {74, 0xd6b27d},
      {100, 0xb9ac7f}};

  private static String sel(String lado, int n) {
    return "#hud-" + lado + " .hud-chip:nth-of-type(" + n + ") .hud-label";
  }

  /** A Decisão 6 — com quem se alinhar. */
  static final Roteiro C05 = new Roteiro("05", "s05.lados", Modo.LADO, CEU_DIA, Mirante::mirante, Map.of(
      "colonial", List.of(
          Chip.medidor(sel("colonial", 1), "allies", 20, VERDE, acima(60, 35)),
          Chip.medidor(sel("colonial", 2), "debt", 15, AMBAR, acima(60, 35))),
      "kaingang", List.of(
          Chip.valor(sel("kaingang", 1), "side"),
          Chip.medidor(sel("kaingang", 2), "unity", 50, AMBAR, abaixo(35, 60)))), SEM_ROTULOS);

  /** A Decisão 5 — onde ficar. O terreno da leitura colonial vai para a batalha. */
  static final Roteiro C04 = new Roteiro("04", "s04.lentes", Modo.LENTE, CEU_DIA, Mirante::mirante04, Map.of(
      "colonial", List.of(
          Chip.valor(sel("colonial", 1), "terrain"),
          Chip.medidor(sel("colonial", 2), "exposure", 40, VERDE, acima(55, 35))),
      "kaingang", List.of(
          Chip.valor(sel("kaingang", 1), "position"),
          Chip.medidor(sel("kaingang", 2), "cutoff", 20, AMBAR, acima(55, 35)))), SEM_ROTULOS);

  /** A Decisão 4 — a ordem do padre. */
  static final Roteiro C03 = new Roteiro("03", "s03.lentes", Modo.LENTE, CEU_TARDE,
      Abarracamento::abarracamento, Map.of(
      "colonial", List.of(
          // a autoridade só muda de largura no jogo: a cor fica a do HTML
          Chip.medidor(sel("colonial", 1), "authority", 50, VERDE, null),
          Chip.medidor(sel("colonial", 2), "friction", 35, AMBAR, acima(55, 35))),
      "kaingang", List.of(
          Chip.medidor(sel("kaingang", 1), "reading", 45, AMBAR, abaixo(35, 60)),
          Chip.medidor(sel("kaingang", 2), "tension", 50, AMBAR, acima(60, 35)))), SEM_ROTULOS);

  private static String chip(int n) {
    return ".hud-chip:nth-of-type(" + n + ") .hud-label";
  }

  /** A Decisão 1 — a colheita na roça da Esperança. */
  static final Roteiro C01 = new Roteiro("01", "s01.outcomes", Modo.SIMPLES, CEU_DIA, Roca::roca, Map.of(
      UNICA, List.of(
          // suprimento e dias só mudam de largura no jogo; a tensão muda de cor
          Chip.medidor(chip(1), "supply", 55, VERDE, null),
          Chip.medidor(chip(2), "tension", 40, AMBAR, acima(55, 35)),
          Chip.medidor(chip(3), "days", 70, VERDE, null))), Roca.ROTULOS);

  /** A Decisão 3 — a primeira visita ao fortim. */
  static final Roteiro C02 = new Roteiro("02", "s02.outcomes", Modo.SIMPLES, CEU_DIA, Fortim02::fortim02, Map.of(
      UNICA, List.of(
          Chip.medidor(chip(1), "trust", 50, VERDE, abaixo(40, 55)),
          Chip.medidor(chip(2), "intel", 35, AMBAR, acima(60, 35)))), Fortim02.ROTULOS);

  /**
   * Os números que o registrarEscolha de cada cena guarda com a escolha:
   * campo do {@code outcome} → nome no registro. São os que a batalha herda.
   */
  static Map<String, String> numeros(String id) {
    return switch (id) {
      case "01" -> ordem("supply", "suprimento", "tension", "tensao", "days", "dias");
      case "02" -> ordem("trust", "confianca", "intel", "informacao");
      case "03" -> ordem("authority", "autoridade", "friction", "atrito", "reading", "leituraRecusa",
          "tension", "tensao");
      case "04" -> ordem("exposure", "exposicao", "cutoff", "corteSuprimento");
      case "05" -> ordem("allies", "aliados", "debt", "dividaMoral", "unity", "confiancaParcialidades");
      default -> Map.of();
    };
  }

  private static Map<String, String> ordem(String... kv) {
    Map<String, String> m = new java.util.LinkedHashMap<>();
    for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
    return m;
  }

  static Roteiro porId(String id) {
    return switch (id) {
      case "01" -> C01;
      case "02" -> C02;
      case "03" -> C03;
      case "04" -> C04;
      case "05" -> C05;
      default -> null;
    };
  }
}
