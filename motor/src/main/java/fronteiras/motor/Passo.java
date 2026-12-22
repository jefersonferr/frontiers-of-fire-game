package fronteiras.motor;

import java.util.HashMap;
import java.util.Map;

/**
 * A FASE DO PASSO de cada figura, medida pelo chão que ela andou.
 *
 * <p>O jogo da web desenha as pessoas de pé, de membros parados, e o jogo
 * as desliza pelo mapa. No PC a figura balança pernas e braços ({@code
 * Arte.drawFigure}, opção "andar"), e esta classe diz em que ponto do passo
 * ela está: a fase avança com a DISTÂNCIA percorrida no mundo, um ciclo
 * completo a cada {@link #CICLO} unidades — então o pé acompanha o chão, o
 * que anda mais depressa balança mais depressa, e parar é parar.
 *
 * <p>Fica andando por um instante depois do último deslocamento: o núcleo
 * avança em passos fixos e um quadro pode cair entre dois, o que sem isso
 * faria a figura piscar entre andando e parada.
 */
final class Passo {

  /** Unidades de mundo por ciclo de passo (duas passadas): ajustado a olho, nas figuras de ~35 px. */
  static final double CICLO = 30;
  private static final double PARADA_NS = 140_000_000L;   // 140 ms sem se mexer = parada
  private static final double MIN = 0.02;

  private static final class Estado {
    double x, y, fase;
    long ultimoMovimento;
    boolean visto;
  }

  private final Map<Integer, Estado> estados = new HashMap<>();

  /**
   * @return a fase do passo em radianos, ou NaN se a figura está parada
   */
  float fase(int id, double x, double y) {
    return fase(id, x, y, System.nanoTime());
  }

  float fase(int id, double x, double y, long agora) {
    Estado e = estados.computeIfAbsent(id, k -> new Estado());
    if (!e.visto) {
      e.x = x;
      e.y = y;
      e.visto = true;
      e.ultimoMovimento = Long.MIN_VALUE / 2;
      return Float.NaN;
    }
    double d = Math.hypot(x - e.x, y - e.y);
    // um salto (a unidade nasceu noutro lugar, ou teleportou) não é passo
    if (d > MIN && d < 40) {
      e.fase += d / CICLO * 2 * Math.PI;
      e.ultimoMovimento = agora;
    }
    e.x = x;
    e.y = y;
    return agora - e.ultimoMovimento < PARADA_NS ? (float) e.fase : Float.NaN;
  }
}
