package fronteiras.sim;

import java.util.List;
import java.util.Map;

/**
 * O que cada prédio forma, e por quanto. É o {@code FORMACAO} do JS.
 *
 * <p>Uma tabela só, e quem precisa lê dela — foi assim que o rodapé do jogo
 * ficou sem lista de botões escrita à mão, e é assim que o motor fica sem
 * uma segunda tabela de custos.
 */
public record Receita(Tipo forma, int alimento, int madeira, int tempoMs) {

  private static final Map<Tipo, List<Receita>> POR_PREDIO = Map.of(
      Tipo.OCA_GRANDE, List.of(
          new Receita(Tipo.KAINGANG, 55, 0, 9000),
          new Receita(Tipo.KAINGANG_ARQUEIRO, 65, 30, 12000)),
      Tipo.OCA, List.of(
          new Receita(Tipo.KAINGANG, 45, 0, 8000)),
      Tipo.CASA_COMANDO, List.of(
          new Receita(Tipo.TRABALHADOR, 50, 0, 9000)),
      Tipo.QUARTEL, List.of(
          new Receita(Tipo.SOLDADO, 60, 25, 14000),
          new Receita(Tipo.DRAGAO, 85, 45, 19000)));

  /** As receitas deste prédio, ou lista vazia se ele não forma nada. */
  public static List<Receita> de(Tipo predio) {
    return POR_PREDIO.getOrDefault(predio, List.of());
  }

  /** Todos os prédios que formam gente. */
  public static java.util.Set<Tipo> predios() {
    return POR_PREDIO.keySet();
  }
}
