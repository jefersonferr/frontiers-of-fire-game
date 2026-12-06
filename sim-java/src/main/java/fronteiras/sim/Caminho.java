package fronteiras.sim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * O MOVIMENTO DO JOGO — tradução linha a linha de moveToward e da pilha
 * que ele chama na cena 06: planWaypoint (vau, contorno do fortim,
 * portão e brecha), rumoLivre (desvio de obstáculo com memória do lado),
 * resolverColisao, respeitarPalicada e separarUnidades.
 *
 * <p>Conferido contra trajetórias gravadas no jogo real (ver
 * CaminhoTest e tools/espelho-caminho.mjs), passo a passo.
 *
 * <p>Senos e cossenos são os de {@link Trig}: arredondados corretamente, como
 * o V8 do Chromium (glibc) — e não o fdlibm, que é o do Node e do StrictMath.
 * Um desvio decidido por um bit de diferença num cosseno manda a unidade
 * para o outro lado da árvore, e daí em diante a trajetória é outra.
 *
 * <p>O que AINDA NÃO está aqui: a guarda do posto (foraDaGuarda). Ela é
 * regra de combate — quem guarda o fortim não sai atrás de alvo além do
 * posto — e entra com a fatia de combate. Até lá, todo mundo tem guarda
 * infinita, que é o caso de quem trabalha e de quem ataca.
 */
public final class Caminho {

  private final Terreno t;
  private boolean portaoAberto;

  public Caminho(Terreno terreno) {
    this.t = terreno;
  }

  public Terreno terreno() {
    return t;
  }

  public void portaoAberto(boolean aberto) {
    this.portaoAberto = aberto;
  }

  /** Um ponto de passagem: final é o destino em si, não uma escala. */
  public record Alvo(double x, double y, boolean fim) {
  }

  private record Rumo(double dx, double dy, boolean ok) {
  }

  /**
   * O Math.hypot DO V8, não o do Java. Os dois diferem no último bit: o do
   * Java é o do fdlibm; o do V8 divide pelo maior módulo, soma os quadrados
   * com compensação de Kahan e multiplica de volta. Um bit por passo some
   * num caminhante sozinho, mas numa multidão de quinze em volta de uma
   * frente o espaço pessoal amplifica: medido, 2e-6 px no passo 810 viram
   * 197 px no fim de 60 s.
   */
  static double hypot(double x, double y) {
    double ax = Math.abs(x), ay = Math.abs(y);
    if (Double.isInfinite(ax) || Double.isInfinite(ay)) return Double.POSITIVE_INFINITY;
    if (Double.isNaN(ax) || Double.isNaN(ay)) return Double.NaN;
    double max = Math.max(ax, ay);
    if (max == 0) return 0;
    double sum = 0, comp = 0;
    double n = ax / max;
    double summand = n * n - comp;
    double prelim = sum + summand;
    comp = (prelim - sum) - summand;
    sum = prelim;
    n = ay / max;
    summand = n * n - comp;
    prelim = sum + summand;
    sum = prelim;
    return Math.sqrt(sum) * max;
  }

  private static double prender(double v, double min, double max) {
    return Math.max(min, Math.min(max, v));
  }

  // ------------------------------------------------------------ fortim

  public boolean dentro(double x, double y) {
    return x >= t.fx && x <= t.fx + t.fw && y >= t.fy && y <= t.fy + t.fh;
  }

  /** O vão do portão aberto, ou um trecho derrubado. */
  public boolean passagemAberta(double x, double y) {
    if (portaoAberto && Math.abs(x - t.portaoX) <= 30
        && Math.abs(y - t.portaoY) <= t.portaoMeia + 8) {
      return true;
    }
    for (Terreno.Trecho seg : t.muralha) {
      if (seg.breached && Math.abs(x - seg.x) <= 30 && y >= seg.y0 - 8 && y <= seg.y1 + 8) {
        return true;
      }
    }
    return false;
  }

  /** O segmento atravessa a linha da paliçada fora de uma passagem aberta? */
  boolean cruzaPalicada(double x0, double y0, double x1, double y1) {
    boolean d0 = dentro(x0, y0);
    if (d0 == dentro(x1, y1)) {
      return false;
    }
    double a = 0, b2 = 1;
    for (int i = 0; i < 4; i++) {
      double m = (a + b2) / 2;
      if (dentro(x0 + (x1 - x0) * m, y0 + (y1 - y0) * m) == d0) {
        a = m;
      } else {
        b2 = m;
      }
    }
    double tt = (a + b2) / 2;
    return !passagemAberta(x0 + (x1 - x0) * tt, y0 + (y1 - y0) * tt);
  }

  void respeitarPalicada(Unidade u, boolean eraDentro) {
    boolean agora = dentro(u.x(), u.y());
    if (agora == eraDentro) {
      return;
    }
    if (passagemAberta(u.x(), u.y())) {
      return;
    }
    double m = 7;
    if (eraDentro) {
      u.posicionar(prender(u.x(), t.fx + m, t.fx + t.fw - m),
          prender(u.y(), t.fy + m, t.fy + t.fh - m));
    } else {
      double dEsq = Math.abs(u.x() - t.fx), dDir = Math.abs(u.x() - (t.fx + t.fw));
      double dCim = Math.abs(u.y() - t.fy), dBai = Math.abs(u.y() - (t.fy + t.fh));
      double menor = Math.min(Math.min(dEsq, dDir), Math.min(dCim, dBai));
      if (menor == dEsq) {
        u.posicionar(t.fx - m, u.y());
      } else if (menor == dDir) {
        u.posicionar(t.fx + t.fw + m, u.y());
      } else if (menor == dCim) {
        u.posicionar(u.x(), t.fy - m);
      } else {
        u.posicionar(u.x(), t.fy + t.fh + m);
      }
    }
  }

  static boolean segCortaRet(double ax, double ay, double bx, double by,
                             double x0, double y0, double x1, double y1) {
    if (Math.max(ax, bx) < x0 || Math.min(ax, bx) > x1) {
      return false;
    }
    if (Math.max(ay, by) < y0 || Math.min(ay, by) > y1) {
      return false;
    }
    if (ax > x0 && ax < x1 && ay > y0 && ay < y1) {
      return true;
    }
    if (bx > x0 && bx < x1 && by > y0 && by < y1) {
      return true;
    }
    double dx = bx - ax, dy = by - ay;
    int pos = 0, neg = 0;
    double[][] cantos = {{x0, y0}, {x1, y0}, {x1, y1}, {x0, y1}};
    for (double[] c : cantos) {
      double cruz = dx * (c[1] - ay) - dy * (c[0] - ax);
      if (cruz > 0) {
        pos++;
      } else if (cruz < 0) {
        neg++;
      }
    }
    return pos > 0 && neg > 0;
  }

  /** Quem passa por fora e teria de atravessar o fortim dá a volta pelo canto. */
  Alvo contornarFortim(Unidade u, double finalX, double finalY) {
    if (dentro(u.x(), u.y())) {
      return null;
    }
    if (dentro(finalX, finalY)) {
      return null;
    }
    double x0 = t.fx, y0 = t.fy, x1 = t.fx + t.fw, y1 = t.fy + t.fh;
    if (!segCortaRet(u.x(), u.y(), finalX, finalY, x0, y0, x1, y1)) {
      return null;
    }
    double folga = 30;
    double[][] cantos = {
        {t.fx - folga, t.fy - folga},
        {t.fx + t.fw + folga, t.fy - folga},
        {t.fx + t.fw + folga, t.fy + t.fh + folga},
        {t.fx - folga, t.fy + t.fh + folga}
    };
    double[] best = null;
    double bestD = Double.POSITIVE_INFINITY;
    for (double[] c : cantos) {
      if (segCortaRet(u.x(), u.y(), c[0], c[1], x0, y0, x1, y1)) {
        continue;
      }
      double d = hypot(c[0] - u.x(), c[1] - u.y()) + hypot(finalX - c[0], finalY - c[1]);
      if (d < bestD) {
        bestD = d;
        best = c;
      }
    }
    if (best == null) {
      return null;
    }
    if (hypot(best[0] - u.x(), best[1] - u.y()) < 12) {
      return null;
    }
    return new Alvo(best[0], best[1], false);
  }

  // -------------------------------------------------------------- água

  static double distSeg(double x, double y, Terreno.Ponto p0, Terreno.Ponto p1) {
    double dx = p1.x() - p0.x(), dy = p1.y() - p0.y();
    double len2 = dx * dx + dy * dy;
    double tt = len2 != 0 ? ((x - p0.x()) * dx + (y - p0.y()) * dy) / len2 : 0;
    tt = Math.max(0, Math.min(1, tt));
    return hypot(x - (p0.x() + dx * tt), y - (p0.y() + dy * tt));
  }

  private boolean pertoDeVau(double x, double y) {
    for (Terreno.Vau v : t.vaus) {
      if (hypot(v.x() - x, v.y() - y) < Constantes.VAU_VAO) {
        return true;
      }
    }
    return false;
  }

  /** No leito do rio ou na lagoa. Os vaus não contam: são onde se passa. */
  public boolean naAgua(double x, double y, double folga) {
    if (pertoDeVau(x, y)) {
      return false;
    }
    if (t.temLagoa) {
      double dx = (x - t.lagoaX) / (t.lagoaRx + folga), dy = (y - t.lagoaY) / (t.lagoaRy + folga);
      if (dx * dx + dy * dy < 1) {
        return true;
      }
    }
    for (int i = 0; i < t.rio.size() - 1; i++) {
      if (distSeg(x, y, t.rio.get(i), t.rio.get(i + 1)) < Geometria.RIO_MEIA + folga) {
        return true;
      }
    }
    return false;
  }

  static double[] interSeg(double ax, double ay, double bx, double by,
                           double cx, double cy, double dx2, double dy2) {
    double r1x = bx - ax, r1y = by - ay, r2x = dx2 - cx, r2y = dy2 - cy;
    double den = r1x * r2y - r1y * r2x;
    if (Math.abs(den) < 1e-9) {
      return null;   // paralelos
    }
    double tt = ((cx - ax) * r2y - (cy - ay) * r2x) / den;
    double s2 = ((cx - ax) * r1y - (cy - ay) * r1x) / den;
    if (tt < 0 || tt > 1 || s2 < 0 || s2 > 1) {
      return null;
    }
    return new double[] {ax + r1x * tt, ay + r1y * tt};
  }

  boolean cruzaRio(double ax, double ay, double bx, double by) {
    for (int i = 0; i < t.rio.size() - 1; i++) {
      Terreno.Ponto p = t.rio.get(i), q = t.rio.get(i + 1);
      double[] it = interSeg(ax, ay, bx, by, p.x(), p.y(), q.x(), q.y());
      if (it == null) {
        continue;
      }
      if (pertoDeVau(it[0], it[1])) {
        continue;
      }
      return true;
    }
    return false;
  }

  /** Se o caminho reto cruza o rio fora de um vau, a escala é a cabeceira do vau. */
  Alvo vauNecessario(Unidade u, double finalX, double finalY) {
    if (t.vaus.isEmpty()) {
      return null;
    }
    if (!cruzaRio(u.x(), u.y(), finalX, finalY)) {
      return null;
    }
    Terreno.Vau best = null;
    double bestD = Double.POSITIVE_INFINITY;
    for (Terreno.Vau v : t.vaus) {
      double d = hypot(v.x() - u.x(), v.y() - u.y()) + hypot(finalX - v.x(), finalY - v.y());
      if (d < bestD) {
        bestD = d;
        best = v;
      }
    }
    double dA = hypot(best.ax() - u.x(), best.ay() - u.y());
    double dB = hypot(best.bx() - u.x(), best.by() - u.y());
    double aquiX = dA <= dB ? best.ax() : best.bx(), aquiY = dA <= dB ? best.ay() : best.by();
    double laX = dA <= dB ? best.bx() : best.ax(), laY = dA <= dB ? best.by() : best.ay();
    if (hypot(aquiX - u.x(), aquiY - u.y()) > 13) {
      return new Alvo(aquiX, aquiY, false);
    }
    return new Alvo(laX, laY, false);
  }

  // -------------------------------------------------------- obstáculos

  Terreno.Obstaculo bloqueadoSalvo(double x, double y, double folga, Terreno.Obstaculo salvo) {
    for (Terreno.Obstaculo o : t.perto(x, y)) {
      if (o == salvo) {
        continue;
      }
      if (hypot(o.x() - x, o.y() - y) < o.raio() + folga) {
        return o;
      }
    }
    return null;
  }

  /**
   * Desvio de obstáculo. O lado escolhido vale por TEMPO_DESVIO: sem essa
   * memória, a unidade oscila entre contornar pela esquerda e pela
   * direita a cada quadro e fica parada na frente da árvore.
   */
  private Rumo rumoLivre(Unidade u, double dx, double dy, double avanco,
                         Terreno.Obstaculo salvo, boolean atravessando, double elapsed) {
    double sonda = Math.max(avanco + 6, Constantes.SONDA_DESVIO);
    if (livre(u, dx, dy, sonda, salvo, atravessando)) {
      u.desvioAte = 0;   // caminho limpo: esquece o lado
      return new Rumo(dx, dy, true);
    }
    if (u.desvioAte == 0 || elapsed > u.desvioAte) {
      Terreno.Obstaculo o = bloqueadoSalvo(u.x() + dx * sonda, u.y() + dy * sonda,
          Constantes.RAIO_UNIDADE, salvo);
      if (o == null) {
        o = bloqueadoSalvo(u.x() + dx * sonda * 0.5, u.y() + dy * sonda * 0.5,
            Constantes.RAIO_UNIDADE, salvo);
      }
      double cruz = o != null ? (dx * (o.y() - u.y()) - dy * (o.x() - u.x())) : 0;
      u.desvioLado = cruz > 0 ? -1 : 1;
    }
    u.desvioAte = elapsed + Constantes.TEMPO_DESVIO;
    for (int k = 1; k <= 12; k++) {
      double ang = k * 0.26;   // 12 passos até 180 graus
      for (double lado : new double[] {u.desvioLado, -u.desvioLado}) {
        double cx = dx * Trig.cos(ang * lado) - dy * Trig.sin(ang * lado);
        double cy = dx * Trig.sin(ang * lado) + dy * Trig.cos(ang * lado);
        if (livre(u, cx, cy, sonda, salvo, atravessando)) {
          return new Rumo(cx, cy, true);
        }
      }
    }
    Terreno.Obstaculo o = bloqueadoSalvo(u.x(), u.y(), Constantes.RAIO_UNIDADE + sonda * 0.5, salvo);
    if (o != null) {
      double rx = u.x() - o.x(), ry = u.y() - o.y();
      double n = hypot(rx, ry);
      if (n == 0) {
        n = 1;
      }
      double tx = -ry / n, ty = rx / n;   // tangente
      double sinal = (tx * dx + ty * dy) >= 0 ? 1 : -1;
      if (!atravessando && cruzaPalicada(u.x(), u.y(), u.x() + tx * sinal * sonda,
          u.y() + ty * sinal * sonda)) {
        sinal = -sinal;
        if (cruzaPalicada(u.x(), u.y(), u.x() + tx * sinal * sonda, u.y() + ty * sinal * sonda)) {
          return new Rumo(dx, dy, false);
        }
      }
      return new Rumo(tx * sinal, ty * sinal, true);
    }
    return new Rumo(dx, dy, false);
  }

  private boolean livre(Unidade u, double cx, double cy, double sonda,
                        Terreno.Obstaculo salvo, boolean atravessando) {
    double ax = u.x() + cx * sonda, ay = u.y() + cy * sonda;
    if (!atravessando && cruzaPalicada(u.x(), u.y(), ax, ay)) {
      return false;
    }
    return bloqueadoSalvo(ax, ay, Constantes.RAIO_UNIDADE, salvo) == null
        && bloqueadoSalvo(u.x() + cx * sonda * 0.5, u.y() + cy * sonda * 0.5,
            Constantes.RAIO_UNIDADE, salvo) == null;
  }

  /** Empurra para fora de todo obstáculo — na ordem do cenário, como o jogo. */
  void resolverColisao(Unidade u) {
    for (Terreno.Obstaculo o : t.perto(u.x(), u.y())) {
      double dx = u.x() - o.x(), dy = u.y() - o.y();
      double d = hypot(dx, dy);
      double min = o.raio() + Constantes.RAIO_UNIDADE;
      if (d < min && d > 0.0001) {
        u.posicionar(o.x() + (dx / d) * min, o.y() + (dy / d) * min);
      } else if (d <= 0.0001) {
        u.posicionar(o.x() + min, u.y());
      }
    }
    u.posicionar(prender(u.x(), 8, Constantes.WORLD_W - 8),
        prender(u.y(), 8, Constantes.WORLD_H - 8));
  }

  // ------------------------------------------------------------ plano

  /**
   * A próxima escala até o destino: o vau, o canto do fortim, a boca do
   * portão ou da brecha — ou o próprio destino. Null: não há caminho (a
   * paliçada fechada separa os dois lados).
   */
  public Alvo planWaypoint(Unidade u, double finalX, double finalY) {
    boolean insideNow = dentro(u.x(), u.y());
    boolean insideFinal = dentro(finalX, finalY);
    if (insideNow == insideFinal) {
      Alvo vau = vauNecessario(u, finalX, finalY);
      if (vau != null) {
        return vau;
      }
      Alvo volta = contornarFortim(u, finalX, finalY);
      if (volta != null) {
        return volta;
      }
      return new Alvo(finalX, finalY, true);
    }
    // NINGUÉM atravessa a paliçada fechada — nem quem trabalha.
    List<double[]> crossings = new ArrayList<>();
    if (portaoAberto) {
      crossings.add(new double[] {t.portaoX, t.portaoY, t.portaoMeia});
    }
    for (Terreno.Trecho seg : t.muralha) {
      if (seg.breached) {
        crossings.add(new double[] {seg.x, seg.yMid, (seg.y1 - seg.y0) / 2});
      }
    }
    if (crossings.isEmpty()) {
      return null;
    }
    double[] best = crossings.get(0);
    double bestD = Double.POSITIVE_INFINITY;
    for (double[] c : crossings) {
      double d = hypot(u.x() - c[0], u.y() - c[1]);
      if (d < bestD) {
        bestD = d;
        best = c;
      }
    }
    double wallX = best[0];
    double dir = insideFinal ? 1 : -1;   // +1 entrando, -1 saindo
    double throughMargin = 22, approachDist = 18;
    boolean yAligned = Math.abs(u.y() - best[1]) < best[2] - 4;
    double ax = yAligned ? wallX + dir * throughMargin : wallX - dir * approachDist;
    double ay = best[1];
    Alvo volta = contornarFortim(u, ax, ay);
    if (volta != null) {
      return volta;
    }
    return new Alvo(ax, ay, false);
  }

  // ---------------------------------------------------------- mover

  /**
   * Um passo em direção ao alvo. Devolve false quando não há caminho — o
   * chamador decide o que fazer (o assalto, por exemplo, derruba a cerca).
   */
  public boolean moveToward(Unidade u, double tx, double ty, double dt, double elapsed) {
    Alvo wp = planWaypoint(u, tx, ty);
    if (wp == null) {
      return false;
    }
    boolean eraDentro = dentro(u.x(), u.y());
    double dw = hypot(wp.x() - u.x(), wp.y() - u.y());
    if (dw > 0.001) {
      double step = u.passo() * dt;
      double avanco = Math.min(step, dw);
      double dx0 = (wp.x() - u.x()) / dw, dy0 = (wp.y() - u.y()) / dw;
      Terreno.Obstaculo alvoEm = bloqueadoSalvo(wp.x(), wp.y(), 0, null);
      boolean atravessando = eraDentro != dentro(wp.x(), wp.y());
      Rumo rumo = rumoLivre(u, dx0, dy0, avanco, alvoEm, atravessando, elapsed);
      if (!rumo.ok()) {
        resolverColisao(u);
        return true;
      }
      u.posicionar(u.x() + rumo.dx() * avanco, u.y() + rumo.dy() * avanco);
    }
    resolverColisao(u);
    respeitarPalicada(u, eraDentro);
    return true;
  }

  /**
   * Espaço pessoal: quem está a menos de dois raios de outro é empurrado,
   * no máximo 5 px por quadro. A grade e a ordem são as do jogo — as forças
   * se somam, e soma de ponto flutuante depende da ordem.
   */
  public void separarUnidades(List<Unidade> unidades) {
    double c = Constantes.RAIO_PESSOAL * 2;
    Map<Long, List<Unidade>> grade = new HashMap<>();
    List<Unidade> lista = new ArrayList<>();
    for (Unidade u : unidades) {
      if (!u.viva() || u.escondida || u.passo() == 0) {
        continue;
      }
      lista.add(u);
      long k = chave((long) Math.floor(u.x() / c), (long) Math.floor(u.y() / c));
      grade.computeIfAbsent(k, kk -> new ArrayList<>()).add(u);
    }
    double min = Constantes.RAIO_PESSOAL * 2;
    for (Unidade u : lista) {
      long i0 = (long) Math.floor(u.x() / c), j0 = (long) Math.floor(u.y() / c);
      double ex = 0, ey = 0;
      for (long i = i0 - 1; i <= i0 + 1; i++) {
        for (long j = j0 - 1; j <= j0 + 1; j++) {
          List<Unidade> perto = grade.get(chave(i, j));
          if (perto == null) {
            continue;
          }
          for (Unidade o : perto) {
            if (o == u) {
              continue;
            }
            double dx = u.x() - o.x(), dy = u.y() - o.y();
            double d = hypot(dx, dy);
            if (d >= min) {
              continue;
            }
            if (d < 0.001) {
              double a = u.id() * 2.39996;
              dx = Trig.cos(a);
              dy = Trig.sin(a);
              d = 1;
            }
            double forca = (min - d) / d * 0.5;
            ex += dx * forca;
            ey += dy * forca;
          }
        }
      }
      if (ex == 0 && ey == 0) {
        continue;
      }
      double m = hypot(ex, ey);
      if (m > 5) {
        ex = ex / m * 5;
        ey = ey / m * 5;
      }
      boolean eraDentro = dentro(u.x(), u.y());
      u.posicionar(prender(u.x() + ex, 8, Constantes.WORLD_W - 8),
          prender(u.y() + ey, 8, Constantes.WORLD_H - 8));
      resolverColisao(u);
      respeitarPalicada(u, eraDentro);
    }
  }

  private static long chave(long i, long j) {
    return (i << 32) ^ (j & 0xffffffffL);
  }
}
