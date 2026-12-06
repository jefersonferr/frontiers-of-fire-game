package fronteiras.sim;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SENO E COSSENO COMO O CHROMIUM OS CALCULA.
 *
 * <p>O jogo roda no Chromium, e o V8 do Chrome não usa o fdlibm para
 * {@code Math.sin} e {@code Math.cos}: desde 2023 usa as da glibc, que
 * arredondam corretamente (o resultado é o double mais perto do valor
 * exato). O fdlibm — que é o {@link StrictMath} do Java e o Node — erra por
 * um ulp em alguns argumentos. Achado pelo espelho da partida: a sétima
 * pessoa que sai da oca grande nasce na porta de ângulo 7,2, e
 * {@code sin(7,2)} dá ...531 no jogo e ...532 no fdlibm.
 *
 * <p>Aqui o valor exato é calculado em BigDecimal (série de Taylor depois de
 * reduzir o argumento com um π de 80 dígitos) e arredondado para o double
 * mais perto. É caro, e por isso cada argumento é calculado uma vez: o
 * desvio de obstáculo usa um punhado de ângulos fixos, e o resto (porta
 * giratória, nascimento, desempate) é raro.
 *
 * <p>Ressalva honesta: a glibc garante erro abaixo de 0,55 ulp, não
 * arredondamento correto em todo argumento. Onde as duas discordarem, os
 * espelhos dizem.
 */
public final class Trig {

  private Trig() {
  }

  private static final MathContext MC = new MathContext(60);
  private static final BigDecimal PI = new BigDecimal(
      "3.1415926535897932384626433832795028841971693993751058209749445923078164062862089986");
  private static final BigDecimal DOIS_PI = PI.multiply(BigDecimal.valueOf(2));
  private static final ConcurrentHashMap<Double, Double> SENOS = new ConcurrentHashMap<>();
  private static final ConcurrentHashMap<Double, Double> COSSENOS = new ConcurrentHashMap<>();

  public static double sin(double x) {
    if (Double.isNaN(x) || Double.isInfinite(x)) return Double.NaN;
    if (x == 0) return x;
    return SENOS.computeIfAbsent(x, k -> arredondar(exato(k, false), StrictMath.sin(k)));
  }

  public static double cos(double x) {
    if (Double.isNaN(x) || Double.isInfinite(x)) return Double.NaN;
    return COSSENOS.computeIfAbsent(x, k -> arredondar(exato(k, true), StrictMath.cos(k)));
  }

  /** O seno (ou cosseno) exato de x, com 60 dígitos. */
  private static BigDecimal exato(double x, boolean cosseno) {
    BigDecimal y = new BigDecimal(x);
    // reduz a (-π, π]
    BigDecimal voltas = y.divide(DOIS_PI, MC).setScale(0, java.math.RoundingMode.HALF_EVEN);
    y = y.subtract(DOIS_PI.multiply(voltas), MC);
    BigDecimal soma = BigDecimal.ZERO;
    BigDecimal termo = cosseno ? BigDecimal.ONE : y;
    int n = cosseno ? 0 : 1;
    BigDecimal y2 = y.multiply(y, MC);
    BigDecimal eps = new BigDecimal("1e-58");
    while (termo.abs().compareTo(eps) > 0) {
      soma = soma.add(termo, MC);
      termo = termo.multiply(y2, MC).negate()
          .divide(BigDecimal.valueOf((long) (n + 1) * (n + 2)), MC);
      n += 2;
    }
    return soma;
  }

  /** O double mais perto do valor exato, entre o do fdlibm e os vizinhos. */
  private static double arredondar(BigDecimal v, double fdlibm) {
    double melhor = fdlibm;
    BigDecimal erro = new BigDecimal(fdlibm).subtract(v).abs();
    for (double c : new double[] {Math.nextDown(fdlibm), Math.nextUp(fdlibm)}) {
      BigDecimal e = new BigDecimal(c).subtract(v).abs();
      if (e.compareTo(erro) < 0) { erro = e; melhor = c; }
    }
    return melhor;
  }
}
