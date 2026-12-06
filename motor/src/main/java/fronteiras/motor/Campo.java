package fronteiras.motor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * O CAMPO DA BATALHA — a projeção isométrica, o chão e o cenário.
 *
 * Tradução de drawMap (a parte que pinta) e de pintarCenario, da cena 06.
 * Tudo é desenhado em coordenadas absolutas de tela-mundo e deslocado de
 * uma vez pela câmera, como o jogo faz com setPosition(-camRX, -camRY).
 */
public final class Campo {

  private Campo() {
  }

  public static final double WORLD_W = 3400, WORLD_H = 2000;
  public static final int VIEW_W = 1600, VIEW_H = 900;
  // Escala da projeção. Em 0.9/0.45 a tela mostra cerca de um terço do
  // mundo e o fortim tem presença — que é o que um RTS precisa para a
  // leitura das unidades.
  public static final double ISO_KX = 0.9, ISO_KY = 0.45, ISO_OX = 350, ISO_OY = 90;
  /** Meia largura do leito do rio, em mundo. Espelhada em sim: Geometria.RIO_MEIA. */
  public static final double RIO_MEIA = 30;

  public static Arte.Ponto proj(double lx, double ly) {
    return new Arte.Ponto((float) (ISO_OX + (lx - ly) * ISO_KX), (float) (ISO_OY + (lx + ly) * ISO_KY));
  }

  public static double[] desproj(double sx, double sy) {
    double dx = sx - ISO_OX, dy = sy - ISO_OY;
    return new double[] {(dx / ISO_KX + dy / ISO_KY) / 2, (dy / ISO_KY - dx / ISO_KX) / 2};
  }

  /**
   * O campo inteiro na câmera dada: chão, depois cenário. É o comando que
   * as cenas do espelho chamam como ["campo", camRX, camRY].
   */
  public static void campo(Pincel g, float camRX, float camRY) {
    Mapa m = Mapa.daBatalha();
    g.save();
    g.translateCanvas(-camRX, -camRY);
    desenharChao(g, m);
    desenharCenario(g, m, camRX, camRY);
    g.restore();
  }

  private static void poligono(Pincel g, int cor, float alfa, Arte.Ponto... pts) {
    g.fillStyle(cor, alfa);
    g.beginPath();
    g.moveTo(pts[0].x(), pts[0].y());
    for (int i = 1; i < pts.length; i++) {
      g.lineTo(pts[i].x(), pts[i].y());
    }
    g.closePath();
    g.fillPath();
  }

  /** O fundo estático de drawMap: tabuleiro, grade, relevo, araucárias e piso do fortim. */
  public static void desenharChao(Pincel g, Mapa m) {
    double W = WORLD_W, H = WORLD_H;
    // campo — projeção isométrica do retângulo do mundo inteiro
    poligono(g, 0x8a9a5a, 1, proj(0, 0), proj(W, 0), proj(W, H), proj(0, H));

    g.lineStyle(1, 0x7c8c4e, 0.35f);
    for (double gx = 0; gx <= W; gx += 80) {
      Arte.Ponto a = proj(gx, 0), b = proj(gx, H);
      g.beginPath();
      g.moveTo(a.x(), a.y());
      g.lineTo(b.x(), b.y());
      g.strokePath();
    }
    for (double gy = 0; gy <= H; gy += 80) {
      Arte.Ponto a = proj(0, gy), b = proj(W, gy);
      g.beginPath();
      g.moveTo(a.x(), a.y());
      g.lineTo(b.x(), b.y());
      g.strokePath();
    }

    if ("campo_aberto".equals(m.terreno)) {
      poligono(g, 0x6f96b0, 0.55f, proj(0, H - 60), proj(W, H - 60), proj(W, H), proj(0, H));
    }
    if ("alto_defensavel".equals(m.terreno)) {
      poligono(g, 0x76835c, 0.5f, proj(0, H), proj(0, H * 0.42), proj(W * 0.3, H * 0.6),
          proj(W * 0.3, H));
    }

    // araucárias espalhadas pelo mapa, dando referência visual de escala.
    // StrictMath: é o fdlibm, o mesmo seno que o V8 porta — o acaso daqui
    // é sin(semente·999)·10000, e um ulp de diferença no seno, multiplicado
    // por dez mil, já mexe no décimo segundo dígito da posição.
    for (int i = 0; i < 46; i++) {
      double wx = rngFundo(i * 3.1 + 1) * W, wy = rngFundo(i * 5.7 + 2) * H;
      Arte.Ponto p = proj(wx, wy);
      Arte.drawAraucaria(g, p.x(), (float) (20 + rngFundo(i * 7.3) * 14), 0x4c5a44, 0.55f, i, p.y());
    }

    // piso do fortim
    poligono(g, 0x93a468, 1, proj(m.fx, m.fy), proj(m.fx + m.fw, m.fy),
        proj(m.fx + m.fw, m.fy + m.fh), proj(m.fx, m.fy + m.fh));
  }

  private static double rngFundo(double semente) {
    double x = StrictMath.sin(semente * 999) * 10000;
    return x - Math.floor(x);
  }

  /**
   * pintarCenario: rio, lagoa, vaus e a mata de trás para a frente, só o
   * que cabe na câmera mais uma folga de 420 px.
   */
  public static void desenharCenario(Pincel g, Mapa m, double camRX, double camRY) {
    desenharCenario(g, m, camRX, camRY, java.util.Set.of());
  }

  /** @param fora os itens que já não estão no campo — a árvore derrubada */
  public static void desenharCenario(Pincel g, Mapa m, double camRX, double camRY,
                                     java.util.Set<Mapa.Item> fora) {
    double folga = 420;
    double[][] cantos = {
        desproj(camRX - folga, camRY - folga),
        desproj(camRX + VIEW_W + folga, camRY - folga),
        desproj(camRX + VIEW_W + folga, camRY + VIEW_H + folga),
        desproj(camRX - folga, camRY + VIEW_H + folga)
    };
    double vx0 = Double.MAX_VALUE, vx1 = -Double.MAX_VALUE;
    double vy0 = Double.MAX_VALUE, vy1 = -Double.MAX_VALUE;
    for (double[] c : cantos) {
      vx0 = Math.min(vx0, c[0]);
      vx1 = Math.max(vx1, c[0]);
      vy0 = Math.min(vy0, c[1]);
      vy1 = Math.max(vy1, c[1]);
    }

    // o riacho primeiro: é chão, fica por baixo de tudo
    if (!m.riacho.isEmpty()) {
      Arte.Ponto[] pts = new Arte.Ponto[m.riacho.size()];
      for (int i = 0; i < pts.length; i++) {
        pts[i] = proj(m.riacho.get(i).x(), m.riacho.get(i).y());
      }
      Arte.drawRiacho(g, pts, (float) (RIO_MEIA * 1.24));
    }
    if (m.lagoa != null) {
      Arte.Ponto sl = proj(m.lagoa.x(), m.lagoa.y());
      // a lagoa herda o achatamento da projeção, como tudo o que é chão
      Arte.drawLagoa(g, sl.x(), sl.y(), (float) (m.lagoa.rx() * ISO_KX),
          (float) (m.lagoa.ry() * ISO_KY * 1.6));
    }
    // os vaus, por cima da água: é a pedra do leito que diz onde se atravessa
    for (Mapa.Vau v : m.vaus) {
      Arte.drawVau(g, proj(v.a().x(), v.a().y()), proj(v.b().x(), v.b().y()),
          (float) (RIO_MEIA * 1.24), (float) v.variante());
    }

    // de trás para a frente: em projeção isométrica a ordem de desenho é a
    // profundidade. Ordenação ESTÁVEL, como a do JS — itens com a mesma
    // profundidade saem na ordem em que foram semeados.
    List<Mapa.Item> itens = new ArrayList<>(m.cenario);
    itens.removeAll(fora);
    itens.sort(Comparator.comparingDouble(o -> o.x() + o.y()));
    for (Mapa.Item o : itens) {
      if (o.x() < vx0 || o.x() > vx1 || o.y() < vy0 || o.y() > vy1) {
        continue;
      }
      Arte.Ponto sp = proj(o.x(), o.y());
      if ("pedra".equals(o.tipo())) {
        Arte.drawRock(g, sp.x(), sp.y(), (float) o.h(), o.variante());
      } else {
        Arte.drawVegetacao(g, o.tipo(), sp.x(), sp.y(), (float) o.h(), 1, o.variante(), 1);
      }
    }
  }
}
