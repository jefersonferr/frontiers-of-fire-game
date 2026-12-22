package fronteiras.motor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * O MUNDO DINÂMICO DA BATALHA — tradução do draw() da cena 06.
 *
 * Desenha um Retrato sobre o campo: dano da paliçada, frentes de
 * trabalho, aldeia, paiol e abarracamento, lobos, e a lista única
 * ordenada por profundidade com gente, prédios, peças da paliçada e
 * portão. A névoa e a caixa de seleção ficam fora: a névoa depende da
 * exploração, que o núcleo ainda não modela, e a seleção é entrada.
 */
public final class Mundo {

  private Mundo() {
  }

  /**
   * O tamanho das figuras. O art.js as desenha a 0,5 (23 px de altura num
   * quadro de 1600x900), e no PC isso saiu pequeno: o padrão aqui é maior.
   * -Djogo.escalaFigura=0.5 volta ao tamanho do jogo da web — a Sonda do
   * espelho de pixels usa esse, para comparar com ele.
   */
  static final float FIG_SCALE = Float.parseFloat(System.getProperty("jogo.escalaFigura", "0.75"));
  /** Quanto as figuras cresceram em relação à web: o que acompanha o tamanho (anel, barra, carga) cresce junto. */
  static final float AMPLIACAO = FIG_SCALE / 0.5f;
  private static final Passo PASSO = new Passo();
  /** Munição cheia de um canhão — ver CANHAO_TIROS na cena. */
  private static final double CANHAO_TIROS = 6;
  private static final double ROCA_RAIO = 52;
  private static final double ALTURA_PORTAO = 54;
  private static final double PASSO_ESTACA = 5;
  private static final int OURO = 0xe0bb6f;
  private static final Set<String> NAO_COMBATE = Set.of(
      "trabalhador", "aldeao", "aldeia-mulher", "aldeia-crianca", "padre", "paje");
  /** As chaves de FORMACAO: os prédios que formam gente. */
  private static final Set<String> PREDIOS = Set.of("oca-grande", "oca", "casa-comando", "quartel");

  /** Comando das cenas do espelho: ["mundo", "retrato.json", camRX, camRY]. */
  public static void mundo(Pincel g, String arquivo, float camRX, float camRY) {
    desenhar(g, Retrato.ler(arquivo), camRX, camRY);
  }

  private static boolean fora(Arte.Ponto p, double m, double camRX, double camRY) {
    return p.x() - camRX < -m || p.x() - camRX > Campo.VIEW_W + m
        || p.y() - camRY < -m || p.y() - camRY > Campo.VIEW_H + m;
  }

  private static Arte.Ponto proj(double x, double y) {
    return Campo.proj(x, y);
  }

  private static Arte.Ponto lerp(Arte.Ponto a, Arte.Ponto b, double t) {
    return new Arte.Ponto((float) (a.x() + (b.x() - a.x()) * t), (float) (a.y() + (b.y() - a.y()) * t));
  }

  private static int corDaVida(double pct) {
    return pct > 0.5 ? 0x5c7a3d : pct > 0.25 ? 0xb8862f : 0x963826;
  }

  public static void desenhar(Pincel g, Retrato r, double camRX, double camRY) {
    float t = (float) r.elapsed;
    g.save();
    g.translateCanvas((float) -camRX, (float) -camRY);

    // segmentos de muralha: o chão rasgado onde o trecho caiu, e as
    // rachaduras e o fogo enquanto ele está sendo derrubado
    for (Retrato.Trecho seg : r.muralha) {
      Arte.Ponto pA = proj(seg.x(), seg.y0()), pB = proj(seg.x(), seg.y1());
      double pct = seg.hp() / seg.maxHp();
      if (seg.breached()) {
        g.lineStyle(9, 0x8a9a5a, 1);
        g.beginPath();
        g.moveTo(pA.x(), pA.y());
        g.lineTo(pB.x(), pB.y());
        g.strokePath();
        g.lineStyle(1.4f, 0x2e2114, 0.7f);
        Arte.Ponto c1 = lerp(pA, pB, 0.2), c2 = lerp(pA, pB, 0.3);
        g.beginPath();
        g.moveTo(c1.x() - 6, c1.y());
        g.lineTo(c2.x() + 4, c2.y());
        g.strokePath();
        Arte.Ponto c3 = lerp(pA, pB, 0.75), c4 = lerp(pA, pB, 0.85);
        g.beginPath();
        g.moveTo(c3.x() + 6, c3.y());
        g.lineTo(c4.x() - 4, c4.y());
        g.strokePath();
      } else if (pct < 1) {
        // Fogo só quando o trecho está MESMO ruindo; abaixo disso, rachaduras.
        double dano = 1 - pct;
        if (dano > 0.45) {
          double[] fs = {0.3, 0.55, 0.8};
          for (int i = 0; i < 3; i++) {
            Arte.Ponto c = lerp(pA, pB, fs[i]);
            Arte.drawFogo(g, c.x(), c.y(), 0.85f, (float) (dano * (i == 1 ? 1 : 0.75)), t,
                (float) (seg.y0() + i * 13));
          }
        }
        g.lineStyle(1.1f, 0x2e2114, (float) (0.5 + (1 - pct) * 0.45));
        int crackSeed = (int) Math.floor((1 - pct) * 4);
        for (int i = 0; i <= crackSeed; i++) {
          Arte.Ponto c = lerp(pA, pB, 0.15 + i * 0.2);
          g.beginPath();
          g.moveTo(c.x() - 4, c.y());
          g.lineTo(c.x() + 2, c.y() + 4);
          g.lineTo(c.x() - 2, c.y() + 8);
          g.strokePath();
        }
      }
    }

    // frentes de trabalho: cada tipo tem a sua forma, para o jogador saber
    // de longe o que aquele grupo está fazendo
    for (Retrato.Frente f : r.frentes) {
      if (f.amount() <= 0) {
        continue;
      }
      Arte.Ponto s2 = proj(f.x(), f.y());
      if (fora(s2, 60, camRX, camRY)) {
        continue;
      }
      double pct = f.amount() / f.maxAmount();
      switch (f.tipo()) {
        case "madeira" -> Arte.drawVegetacao(g, "araucaria", s2.x(), s2.y(),
            (float) (46 * (0.55 + pct * 0.45)), (float) (0.55 + pct * 0.45), f.variante(), 1);
        case "fruta" -> Arte.drawVegetacao(g, "frutifera", s2.x(), s2.y(), 34, 0.95f,
            f.variante(), (float) pct);
        case "pinhao" -> {
          // A árvore continua no cenário, de pé; aqui são as pinhas no chão,
          // rareando conforme se colhe — o sinal de que a araucária está em safra.
          long npinhas = Math.max(1, Math.round(pct * 5));
          for (int k = 0; k < npinhas; k++) {
            double a = k * 1.9 + (f.id() % 7);
            float px2 = (float) (s2.x() + Math.cos(a) * (7 + k * 2.4));
            float py2 = (float) (s2.y() + Math.sin(a) * (3.4 + k * 1.1));
            g.fillStyle(0x000000, 0.18f);
            g.fillEllipse(px2, py2 + 2.4f, 9, 3.4f);
            g.fillStyle(0x7a5a2c, 1);
            g.fillEllipse(px2, py2, 8.4f, 6.2f);
            g.fillStyle(0x93702f, 1);
            g.fillEllipse(px2 - 1.2f, py2 - 1.4f, 5.4f, 3.6f);
            g.lineStyle(0.8f, 0x4f3a1c, 0.7f);
            g.beginPath();
            g.moveTo(px2 - 3.4f, py2);
            g.lineTo(px2 + 3.4f, py2);
            g.strokePath();
          }
        }
        case "caca" -> {
          // touceira alta com um vulto de caça ao lado
          Arte.drawVegetacao(g, "arbusto", s2.x(), s2.y(), 20, 0.9f, f.variante(), 1);
          g.fillStyle(0x000000, 0.2f);
          g.fillEllipse(s2.x() + 13, s2.y() + 2, 13, 4);
          g.fillStyle(0x8a6b45, (float) (0.55 + pct * 0.45));
          g.fillEllipse(s2.x() + 13, s2.y() - 6, 11, 6.5f);
          g.fillCircle(s2.x() + 19, s2.y() - 10, 3.4f);
          g.lineStyle(1.2f, 0x6b4f30, 0.9f);
          g.beginPath();
          g.moveTo(s2.x() + 9, s2.y() - 2);
          g.lineTo(s2.x() + 9, s2.y() + 2);
          g.strokePath();
          g.beginPath();
          g.moveTo(s2.x() + 17, s2.y() - 2);
          g.lineTo(s2.x() + 17, s2.y() + 2);
          g.strokePath();
        }
        case "pesca" -> Arte.drawPesca(g, s2.x(), s2.y(), 1, (float) pct);
        default -> Arte.drawRoca(g, s2.x(), s2.y(), (float) (ROCA_RAIO * (0.6 + pct * 0.4)),
            (float) f.maduro(), t, f.id());
      }
    }

    // ALDEIA: ocas e fogueira
    if (r.aldeia != null) {
      Arte.Ponto sa = proj(r.aldeia.x(), r.aldeia.y());
      if (!fora(sa, 320, camRX, camRY)) {
        List<Retrato.Oca> ocas = new ArrayList<>(r.ocas);
        ocas.sort(Comparator.comparingDouble(o -> o.x() + o.y()));
        for (Retrato.Oca o : ocas) {
          Arte.Ponto so = proj(o.x(), o.y());
          if (!fora(so, 70, camRX, camRY)) {
            Arte.drawOca(g, so.x(), so.y(), 0.92f, o.variante());
          }
        }
        Arte.Ponto sf = proj(r.fogueiraAldeia.x(), r.fogueiraAldeia.y());
        // apaga quando a lenha da aldeia acaba
        if (!fora(sf, 60, camRX, camRY)) {
          Arte.drawFogueira(g, sf.x(), sf.y(), 0.8f, r.lenhaAldeia > 0 ? 1 : 0, t, 3);
        }
      }
    }

    // PAIOL, capela, barracas e fogueiras do abarracamento
    if (r.paiol != null) {
      Arte.Ponto sp = proj(r.paiol.x(), r.paiol.y());
      if (!fora(sp, 90, camRX, camRY)) {
        // a pilha de toras encostada nele cresce com o estoque guardado
        Arte.drawPaiol(g, sp.x(), sp.y(), 0.62f, (float) Math.min(1, r.lenha / 260));
      }
      if (r.capela != null) {
        Arte.Ponto sc2 = proj(r.capela.x(), r.capela.y());
        if (!fora(sc2, 90, camRX, camRY)) {
          Arte.drawCapela(g, sc2.x(), sc2.y(), 0.72f);
        }
      }
      for (Retrato.Ponto b2 : r.barracas) {
        Arte.Ponto s3 = proj(b2.x(), b2.y());
        if (!fora(s3, 60, camRX, camRY)) {
          Arte.drawBarraca(g, s3.x(), s3.y(), 0.78f);
        }
      }
      for (int i = 0; i < r.fogueiras.size(); i++) {
        Arte.Ponto s3 = proj(r.fogueiras.get(i).x(), r.fogueiras.get(i).y());
        if (!fora(s3, 60, camRX, camRY)) {
          Arte.drawFogueira(g, s3.x(), s3.y(), 0.58f, r.lenha > 0 ? 0.7f : 0, t, i * 5);
        }
      }
    }

    for (Retrato.Lobo l : r.lobos) {
      Arte.Ponto sl2 = proj(l.x(), l.y());
      if (fora(sl2, 60, camRX, camRY)) {
        continue;
      }
      Arte.drawLoboGuara(g, sl2.x(), sl2.y(), 0.62f, t, (float) l.fase(), (float) l.dir());
    }

    // ORDEM DE DESENHO = PROFUNDIDADE. Paliçada, portão e pessoas numa
    // lista só, ordenada por x + y. Enquanto a cerca era pintada no fundo,
    // quem estava ATRÁS dela aparecia POR CIMA das estacas. Ordenação
    // estável, e na ordem do JS: unidades, depois peças, depois portão.
    record Item(double d, Retrato.Unidade u, Retrato.Peca parede, boolean portao) {
    }
    List<Item> itens = new ArrayList<>();
    for (Retrato.Unidade u : r.unidades) {
      if (!u.alive() || u.hidden()) {
        continue;
      }
      if (fora(proj(u.x(), u.y()), 40, camRX, camRY)) {
        continue;
      }
      itens.add(new Item(u.x() + u.y(), u, null, false));
    }
    for (Retrato.Peca pe : r.pecas) {
      itens.add(new Item(pe.d(), null, pe, false));
    }
    itens.add(new Item(r.portaoA.x() + (r.portaoA.y() + r.portaoB.y()) / 2, null, null, true));
    itens.sort(Comparator.comparingDouble(Item::d));
    for (Item it : itens) {
      if (it.parede() != null) {
        parede(g, it.parede(), camRX, camRY);
      } else if (it.portao()) {
        Arte.Ponto ga = proj(r.portaoA.x(), r.portaoA.y()), gb = proj(r.portaoB.x(), r.portaoB.y());
        Arte.drawGate(g, ga.x(), ga.y(), gb.x(), gb.y(), (float) ALTURA_PORTAO,
            (float) r.portaoAbertura, Opcoes.de("realce", r.portaoRealce));
      } else {
        unidade(g, r, it.u(), t, camRX, camRY);
      }
    }
    g.restore();
  }

  private static void parede(Pincel g, Retrato.Peca peca, double camRX, double camRY) {
    Arte.Ponto pa = proj(peca.p0().x(), peca.p0().y());
    Arte.Ponto pb = proj(peca.p1().x(), peca.p1().y());
    if (fora(pa, 90, camRX, camRY) && fora(pb, 90, camRX, camRY)) {
      return;
    }
    Arte.drawPalisade(g, pa.x(), pa.y(), pb.x(), pb.y(), (float) peca.altura(),
        Opcoes.de("passo", PASSO_ESTACA));
  }

  private static void barra(Pincel g, float x, float y, float largura, float altura,
                            double pct) {
    g.fillStyle(0x000000, 0.5f);
    g.fillRect(x - largura / 2, y, largura, altura);
    g.fillStyle(corDaVida(pct), 1);
    g.fillRect(x - largura / 2, y, (float) (largura * pct), altura);
  }

  private static void unidade(Pincel g, Retrato r, Retrato.Unidade u, float t,
                              double camRX, double camRY) {
    boolean meu = u.team().equals(r.lado);
    boolean selecionado = meu && r.selecionados.contains(u.id());
    Arte.Ponto s = proj(u.x(), u.y());
    if (fora(s, 40, camRX, camRY)) {
      return;
    }
    double pctVida = Math.max(0, u.hp() / u.maxHp());

    // PRÉDIOS: entram na lista ordenada porque são unidades — é ela que
    // decide se uma pessoa passa na frente ou por trás da casa
    if (PREDIOS.contains(u.kind())) {
      switch (u.kind()) {
        case "oca-grande" -> Arte.drawOcaGrande(g, s.x(), s.y(), 0.92f);
        case "oca" -> Arte.drawOca(g, s.x(), s.y(), 1.02f, u.variante());
        case "casa-comando" -> Arte.drawCasaComando(g, s.x(), s.y(), 0.80f);
        default -> Arte.drawQuartel(g, s.x(), s.y(), 0.78f);
      }
      double danoP = 1 - pctVida;
      if (danoP > 0.15) {
        Arte.drawFogo(g, s.x(), s.y() - 30, 0.95f, (float) danoP, t, u.id());
      }
      if (selecionado) {
        g.lineStyle(1.6f, OURO, 0.9f);
        g.strokeEllipse(s.x(), s.y() + 2, 46, 20);
      }
      barra(g, s.x(), s.y() - 74, 38, 3.6f, pctVida);
      if (u.formando()) {
        double f = 1 - Math.max(0, u.formandoRestante() / u.formandoTotal());
        g.fillStyle(0x000000, 0.5f);
        g.fillRect(s.x() - 19, s.y() - 68, 38, 3);
        g.fillStyle(OURO, 1);
        g.fillRect(s.x() - 19, s.y() - 68, (float) (38 * f), 3);
      }
      return;
    }

    if ("canhao".equals(u.kind())) {
      double mun = u.tiros() / CANHAO_TIROS;
      Arte.drawCanhao(g, s.x(), s.y(), 1, (float) mun);
      double danoC = 1 - pctVida;
      if (danoC > 0.2) {
        Arte.drawFogo(g, s.x(), s.y() - 14, 0.72f, (float) danoC, t, u.id());
      }
      if (selecionado) {
        g.lineStyle(1.6f, OURO, 0.9f);
        g.strokeEllipse(s.x(), s.y() + 2, 40, 16);
      }
      barra(g, s.x(), s.y() - 34, 24, 3.4f, pctVida);
      // a barra da munição, logo abaixo da vida: um canhão inteiro e sem
      // pólvora não atira
      g.fillStyle(0x000000, 0.5f);
      g.fillRect(s.x() - 12, s.y() - 29, 24, 2.6f);
      g.fillStyle(0xb08a3e, 1);
      g.fillRect(s.x() - 12, s.y() - 29, (float) (24 * mun), 2.6f);
      return;
    }

    if ("torre".equals(u.kind())) {
      Arte.drawWatchtower(g, s.x(), s.y(), 1, Opcoes.VAZIA);
      double danoT = 1 - pctVida;
      if (danoT > 0.12) {
        Arte.drawFogo(g, s.x(), s.y() - 58, 1.05f, (float) danoT, t, u.id());
        Arte.drawFogo(g, s.x() - 13, s.y() - 18, 0.7f, (float) (danoT * 0.8), t, u.id() + 7);
      }
      barra(g, s.x(), s.y() - 116, 26, 3.6f, pctVida);
      return;
    }

    if (selecionado) {
      g.lineStyle(1.6f, OURO, 0.9f);
      g.strokeEllipse(s.x(), s.y() + 2, 15 * AMPLIACAO, 6 * AMPLIACAO);
    }
    // a batalha ancora a figura no chão, e todo mundo em pose de descanso — e anda, se andou
    float fase = PASSO.fase(u.id(), u.x(), u.y());
    Arte.drawFigure(g, u.kind(), s.x(), s.y(), FIG_SCALE, t, u.id(),
        Float.isNaN(fase) ? Opcoes.de("anchor", "ground", "pose", "rest")
            : Opcoes.de("anchor", "ground", "pose", "rest", "andar", fase));

    if (NAO_COMBATE.contains(u.kind()) && u.carrying() > 0) {
      g.fillStyle("wood".equals(u.carryType()) ? 0x6b4f30 : 0x7a9c4e, 1);
      g.fillCircle(s.x() + 7 * AMPLIACAO, s.y() - 30 * AMPLIACAO, 3.2f * AMPLIACAO);
    }
    barra(g, s.x(), s.y() - 47 * FIG_SCALE - 2, 20 * AMPLIACAO, 3.4f, pctVida);

    if (u.arrivalDelay() > 0) {
      g.lineStyle(1, OURO, 0.55f);
      g.strokeEllipse(s.x(), s.y() + 2, 17 * AMPLIACAO, 7 * AMPLIACAO);
    }
  }
}
