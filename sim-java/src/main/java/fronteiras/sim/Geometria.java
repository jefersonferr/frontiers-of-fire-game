package fronteiras.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * O MAPA, com as mesmas coordenadas do jogo.
 *
 * <p>As FRENTES não estão mais aqui: eram semeadas por uma cópia do
 * spawnResources que não fazia o empurrão para fora de obstáculo, e duas
 * árvores saíam 30 px fora do lugar. Agora vêm do terreno exportado do
 * jogo (Terreno.frentes), como os obstáculos.
 *
 * <p>Isto é geometria copiada, e o {@code EspelhamentoTest} <b>não</b> a
 * cobre: são dezenas de coordenadas derivadas umas das outras, e espelhá-las
 * por leitura de texto daria um teste que quebra em qualquer reorganização
 * do layout. A defesa aqui é outra, e é a que importa para o que este motor
 * serve: a <b>taxa de entrega</b> que esta geometria produz é conferida
 * contra o que foi cronometrado no navegador (ver {@code ColetaTest}). Se as
 * distâncias estiverem erradas, a taxa não bate, e o teste acusa.
 *
 * <p>Por que a geometria importa tanto: o ciclo de coleta é ida, colheita e
 * volta, e a viagem domina o ciclo nas frentes longas. Foi por isso que, no
 * jogo, aumentar o passo do trabalhador em 29% rendeu +32% de alimento mas
 * +89% de madeira — as frentes de corte são as que ficam longe.
 */
public final class Geometria {

  private Geometria() {}

  public static final double MUNDO_L = Constantes.WORLD_W;
  public static final double MUNDO_A = Constantes.WORLD_H;

  // fortim: const fw = 470, fh = 470, fx = WORLD_W - 660, fy = (WORLD_H - fh) / 2
  public static final double FORTE_L = 470, FORTE_A = 470;
  public static final double FORTE_X = MUNDO_L - 660;
  public static final double FORTE_Y = (MUNDO_A - FORTE_A) / 2;
  public static final double FORTE_CX = FORTE_X + FORTE_L / 2;
  public static final double FORTE_CY = FORTE_Y + FORTE_A / 2;

  /** Onde o colonial entrega: {@code this.paiol}. */
  public static final double PAIOL_X = FORTE_X + FORTE_L * 0.70;
  public static final double PAIOL_Y = FORTE_Y + FORTE_A * 0.66;

  /** Onde o kaingang entrega: o centro da aldeia, que é a oca-grande. */
  public static final double ALDEIA_X = 420;
  public static final double ALDEIA_Y = MUNDO_A * 0.5;

  /** A carga é entregue na PORTA, não no meio do prédio. */
  public static final double RAIO_ENTREGA = 44;

  public static boolean dentroDoForte(double x, double y) {
    return x >= FORTE_X && x <= FORTE_X + FORTE_L
        && y >= FORTE_Y && y <= FORTE_Y + FORTE_A;
  }



  /** Meia-largura do rio, em unidades de mundo. */
  public static final double RIO_MEIA = 30;

}
