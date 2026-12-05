package fronteiras.motor;

/**
 * ARTE — tradução do src/shared/art.js para a libGDX, via Pincel.
 *
 * Linha a linha, e de propósito. Cada função aqui mantém a ordem das
 * chamadas, os nomes das variáveis locais e os comentários do original,
 * porque o desenho do jogo foi afinado no olho ao longo de meses: trocar a
 * ordem de dois preenchimentos muda o que fica por cima. Onde o original
 * explica POR QUE uma coordenada é aquela, o comentário vem junto — é a
 * única defesa contra alguém "corrigir" de volta para o erro que ele
 * documenta.
 *
 * Nenhuma coordenada foi convertida: a câmera é invertida, o Y cresce para
 * baixo como no Phaser. Ver Pincel.
 */
public final class Arte {

  private Arte() {
  }

  public record Ponto(float x, float y) {
  }

  public record Cumeeira(Ponto c1, Ponto c2, Ponto meio) {
  }

  // Math.sin devolve double; o art.js não distingue. Estes atalhos deixam a
  // tradução com a mesma cara do original em vez de um cast por linha.
  private static float sin(double a) {
    return (float) Math.sin(a);
  }

  private static float cos(double a) {
    return (float) Math.cos(a);
  }

  private static float hypot(double x, double y) {
    return (float) Math.hypot(x, y);
  }

  private static final float PI = (float) Math.PI;

  private static Ponto lerp(Ponto a, Ponto b, float f) {
    return new Ponto(a.x() + (b.x() - a.x()) * f, a.y() + (b.y() - a.y()) * f);
  }

  /**
   * Telhado de duas águas em projeção isométrica, com as empenas que fecham
   * o vão entre o alto da parede e a cumeeira.
   */
  public static Cumeeira telhadoDuasAguas(Pincel g, float x, float topo, float w, float d,
                                          float alturaCume, float beira, float S,
                                          int corPerto, int corLonge, int corRisco,
                                          Integer corEmpena) {
    // A CUMEEIRA TEM DE SUBIR MAIS QUE A MEIA-PROFUNDIDADE do losango.
    // Com alturaCume <= d, a ponta da frente da cumeeira cai exatamente
    // sobre a linha do beiral e a água de trás vira uma lasca: o telhado
    // sai com um rasgo, deixando a parede do fundo à mostra. Não é ajuste
    // de gosto — é a condição para as duas águas existirem na projeção.
    alturaCume = Math.max(alturaCume, d * 1.3f);
    Ponto L = new Ponto(x - w - beira, topo);
    Ponto B = new Ponto(x, topo + d + beira * 0.5f);
    // A água DE TRÁS quase não aparece — num telhado alto ela fica de
    // perfil. Com o beiral inteiro, o pouco que aparece dela vira uma
    // farpa espetada para fora da empena, no canto direito. Beiral curto
    // desse lado resolve, e ninguém vê a diferença: aquela água está
    // virada para o fundo.
    Ponto T = new Ponto(x, topo - d - beira * 0.15f);
    Ponto R = new Ponto(x + w + beira * 0.3f, topo);
    // as duas pontas da cumeeira, sobre os meios dos lados opostos
    Ponto c1 = new Ponto(x - w / 2f, topo - d / 2f - alturaCume);
    Ponto c2 = new Ponto(x + w / 2f, topo + d / 2f - alturaCume);

    // AS EMPENAS: os dois oitões triangulares que fecham o prédio entre o
    // alto da parede e a cumeeira. Sem elas o telhado alto deixa um buraco
    // — o fundo aparecendo entre o beiral e a cumeeira. Empena é PAREDE,
    // não telhado: entra antes das águas e na cor da parede.
    Ponto L0 = new Ponto(x - w, topo), T0 = new Ponto(x, topo - d);
    Ponto R0 = new Ponto(x + w, topo), B0 = new Ponto(x, topo + d);
    if (corEmpena != null) {
      g.fillStyle(corEmpena, 1f);
      g.beginPath();
      g.moveTo(L0.x(), L0.y());
      g.lineTo(T0.x(), T0.y());
      g.lineTo(c1.x(), c1.y());
      g.closePath();
      g.fillPath();
      g.beginPath();
      g.moveTo(B0.x(), B0.y());
      g.lineTo(R0.x(), R0.y());
      g.lineTo(c2.x(), c2.y());
      g.closePath();
      g.fillPath();
    }

    agua(g, corLonge, c1, T, R, c2);   // a água que olha para o fundo
    agua(g, corPerto, c1, L, B, c2);   // a que olha para quem vê

    // fiadas de telha, paralelas à cumeeira
    g.lineStyle(0.9f * S, corRisco, 0.38f);
    for (int k = 1; k <= 3; k++) {
      float f = k / 4f;
      Ponto a1 = lerp(T, c1, f), b1 = lerp(R, c2, f);
      g.beginPath();
      g.moveTo(a1.x(), a1.y());
      g.lineTo(b1.x(), b1.y());
      g.strokePath();
      Ponto a2 = lerp(L, c1, f), b2 = lerp(B, c2, f);
      g.beginPath();
      g.moveTo(a2.x(), a2.y());
      g.lineTo(b2.x(), b2.y());
      g.strokePath();
    }

    // a cumeeira, que é a linha mais alta
    g.lineStyle(1.7f * S, corRisco, 0.9f);
    g.beginPath();
    g.moveTo(c1.x(), c1.y());
    g.lineTo(c2.x(), c2.y());
    g.strokePath();
    return new Cumeeira(c1, c2,
        new Ponto((c1.x() + c2.x()) / 2f, (c1.y() + c2.y()) / 2f));
  }

  private static void agua(Pincel g, int cor, Ponto... pts) {
    g.fillStyle(cor, 1f);
    g.beginPath();
    g.moveTo(pts[0].x(), pts[0].y());
    for (int i = 1; i < pts.length; i++) {
      g.lineTo(pts[i].x(), pts[i].y());
    }
    g.closePath();
    g.fillPath();
  }

  /** A capela de São Felipe. Um dos objetivos da Fase 1. */
  public static void drawCapela(Pincel g, float x, float baseY, float S) {
    float w = 40 * S, d = w * 0.5f, h = 34 * S;
    g.fillStyle(0x000000, 0.22f);
    g.fillEllipse(x, baseY + 3 * S, w * 2.1f, d * 2.1f);

    // embasamento de pedra
    g.fillStyle(0x6b6358, 1f);
    g.beginPath();
    g.moveTo(x, baseY - d);
    g.lineTo(x + w, baseY);
    g.lineTo(x, baseY + d);
    g.lineTo(x - w, baseY);
    g.closePath();
    g.fillPath();

    // paredes caiadas: face esquerda clara, direita na sombra
    g.fillStyle(0xd8cfbc, 1f);
    g.beginPath();
    g.moveTo(x - w, baseY);
    g.lineTo(x, baseY + d);
    g.lineTo(x, baseY + d - h);
    g.lineTo(x - w, baseY - h);
    g.closePath();
    g.fillPath();
    g.fillStyle(0xb3a891, 1f);
    g.beginPath();
    g.moveTo(x + w, baseY);
    g.lineTo(x, baseY + d);
    g.lineTo(x, baseY + d - h);
    g.lineTo(x + w, baseY - h);
    g.closePath();
    g.fillPath();

    // PORTA EM ARCO, NO MEIO DA FACHADA.
    //
    // Ela ficava centrada em x, e x é a QUINA: o vértice onde as duas
    // faces visíveis se encontram. A porta saía partida ao meio pela
    // aresta, metade em cada parede — lia como um vão aberto na esquina do
    // prédio, e não como entrada.
    //
    // A fachada é a parede embaixo da empena da FRENTE, isto é a face que
    // vai da quina de baixo (x, baseY+d) à quina da direita (x+w, baseY).
    // Andando por ela em t, o ponto do chão é (x + w·t, baseY + d − d·t) —
    // e a porta ocupa o meio desse trecho, com a inclinação da parede.
    Ponto pA = porta(x, baseY, w, d, 0.34f), pB = porta(x, baseY, w, d, 0.66f);
    float hPorta = h * 0.56f, flecha = h * 0.17f;
    g.fillStyle(0x3a2a18, 1f);
    g.beginPath();
    g.moveTo(pA.x(), pA.y());
    g.lineTo(pB.x(), pB.y());
    g.lineTo(pB.x(), pB.y() - hPorta);
    g.lineTo((pA.x() + pB.x()) / 2f, (pA.y() + pB.y()) / 2f - hPorta - flecha);
    g.lineTo(pA.x(), pA.y() - hPorta);
    g.closePath();
    g.fillPath();
    // soleira de pedra, rente ao chão
    g.fillStyle(0x6b6358, 1f);
    g.beginPath();
    g.moveTo(pA.x() - 2 * S, pA.y() + 1.4f * S);
    g.lineTo(pB.x() + 2 * S, pB.y() + 1.4f * S);
    g.lineTo(pB.x() + 2 * S, pB.y() - 1.2f * S);
    g.lineTo(pA.x() - 2 * S, pA.y() - 1.2f * S);
    g.closePath();
    g.fillPath();

    // telhado de telha, duas águas, com a cumeeira em cima
    float topo = baseY - h;
    Cumeeira cumeeira = telhadoDuasAguas(g, x, topo, w, d, 32 * S, 6 * S, S,
        0x9c5b34, 0x7d4527, 0x5c3119, 0xc4bba6);

    // CRUZ, NA PONTA DA FRENTE DA CUMEEIRA — sobre a empena da fachada,
    // que é onde ela fica numa capela e onde quem chega pela porta a vê.
    // Estava em `cumeeira.meio`, o meio do telhado: de longe lia como uma
    // haste espetada no meio das telhas, sem relação com a frente do
    // prédio. `c2` é a ponta da cumeeira sobre a mesma face em que a porta
    // está — porta embaixo, cruz em cima, no mesmo eixo.
    Ponto cm = cumeeira.c2();
    g.lineStyle(2 * S, 0x4a3320, 1f);
    g.beginPath();
    g.moveTo(cm.x(), cm.y());
    g.lineTo(cm.x(), cm.y() - 15 * S);
    g.strokePath();
    g.beginPath();
    g.moveTo(cm.x() - 4.5f * S, cm.y() - 10 * S);
    g.lineTo(cm.x() + 4.5f * S, cm.y() - 10 * S);
    g.strokePath();
  }

  private static Ponto porta(float x, float baseY, float w, float d, float t) {
    return new Ponto(x + w * t, baseY + d - d * t);
  }

  // ===================================================================
  // VEGETAÇÃO E CÉU
  // ===================================================================

  private record Nivel(float y, float half, float lift, int tufts) {
  }

  /**
   * Araucária — estrutura em verticilos (a versão em candelabro de dois
   * braços foi descartada). Quatro andares de galhos, o terceiro mais
   * largo, coroa arredondada no ápice e raízes discretas na base.
   */
  public static void drawAraucaria(Pincel g, float x, float h, int color, float alpha,
                                   int variant, float baseY) {
    drawAraucaria(g, x, h, color, alpha, variant, baseY, Opcoes.VAZIA);
  }

  public static void drawAraucaria(Pincel g, float x, float h, int color, float alpha,
                                   int variant, float baseY, Opcoes opts) {
    int wood = opts.cor("wood", Paleta.WOOD_DARK);
    boolean roots = !opts.falso("roots");

    float topY = baseY - h;
    float lean = (float) Math.sin((x + variant * 31) * 0.08) * h * 0.012f;
    float trunkW = Math.max(1.2f, h * 0.030f);

    // tronco fino e longo
    g.lineStyle(trunkW, wood, alpha);
    g.beginPath();
    g.moveTo(x, baseY);
    g.lineTo(x + lean, topY + h * 0.06f);
    g.strokePath();

    // raízes discretas na base
    if (roots) {
      g.lineStyle(Math.max(0.9f, trunkW * 0.55f), wood, alpha * 0.70f);
      g.beginPath();
      g.moveTo(x, baseY - 1);
      g.lineTo(x - h * 0.050f, baseY + 3);
      g.strokePath();
      g.beginPath();
      g.moveTo(x, baseY - 1);
      g.lineTo(x + h * 0.050f, baseY + 3);
      g.strokePath();
    }

    Nivel[] levels = {
        new Nivel(topY + h * 0.09f, h * 0.18f, h * 0.020f, 2),
        new Nivel(topY + h * 0.19f, h * 0.34f, h * 0.025f, 3),
        new Nivel(topY + h * 0.31f, h * 0.43f, h * 0.032f, 4),
        new Nivel(topY + h * 0.43f, h * 0.36f, h * 0.025f, 3)
    };

    // coroa arredondada no ápice — três círculos sobrepostos
    g.fillStyle(color, alpha);
    float topR = Math.max(1.8f, h * 0.046f);
    g.fillCircle(x + lean, topY + h * 0.045f, topR * 1.15f);
    g.fillCircle(x + lean - topR * 0.85f, topY + h * 0.065f, topR);
    g.fillCircle(x + lean + topR * 0.85f, topY + h * 0.065f, topR);

    for (int li = 0; li < levels.length; li++) {
      Nivel lv = levels[li];
      float cx = x + lean * (1 - li * 0.08f);
      float branchW = Math.max(0.9f, h * 0.017f);
      float tuftR = Math.max(1.6f, h * (0.040f + li * 0.002f));
      g.lineStyle(branchW, wood, Math.min(1f, alpha * 0.96f));
      g.beginPath();
      g.moveTo(cx, lv.y());
      g.lineTo(cx - lv.half() * 0.52f, lv.y() + lv.lift() * 0.30f);
      g.lineTo(cx - lv.half(), lv.y() - lv.lift());
      g.strokePath();
      g.beginPath();
      g.moveTo(cx, lv.y());
      g.lineTo(cx + lv.half() * 0.52f, lv.y() + lv.lift() * 0.30f);
      g.lineTo(cx + lv.half(), lv.y() - lv.lift());
      g.strokePath();
      g.fillStyle(color, alpha);
      for (int k = 1; k <= lv.tufts(); k++) {
        float f = (float) k / lv.tufts();
        float wobble = ((k + li + variant) % 2 != 0 ? -1 : 1) * tuftR * 0.14f;
        g.fillCircle(cx - lv.half() * f, lv.y() - lv.lift() * f + wobble, tuftR * (0.82f + f * 0.20f));
        g.fillCircle(cx + lv.half() * f, lv.y() - lv.lift() * f + wobble, tuftR * (0.82f + f * 0.20f));
      }
      g.fillCircle(cx, lv.y(), tuftR * 0.78f);
    }
  }

  /** Poste de paliçada. */
  public static void drawPost(Pincel g, float x, float yBase, float h) {
    g.fillStyle(Paleta.WOOD_MID, 1f);
    g.fillRect(x - 3.2f, yBase - h, 6.4f, h);
    g.fillStyle(Paleta.WOOD_EDGE, 1f);
    g.fillTriangle(x - 3.2f, yBase - h, x + 3.2f, yBase - h, x, yBase - h - 6);
    g.lineStyle(1, Paleta.WOOD_DEEP, 0.6f);
    g.strokeRect(x - 3.2f, yBase - h, 6.4f, h);
  }

  /** Uma nuvem da cena: posição, escala, opacidade e velocidade de deriva. */
  public record Nuvem(float x, float y, float scale, float alpha, float speed) {
  }

  /** Nuvens — elipses sobrepostas com deriva horizontal e bob em seno. */
  public static void drawClouds(Pincel g, Nuvem[] clouds, float time, float width,
                                Opcoes opts) {
    Paleta.Ceu p = "dusk".equals(opts.texto("sky", "")) ? Paleta.CLOUD_DUSK : Paleta.CLOUD_DAY;
    float span = width + 140;
    for (int i = 0; i < clouds.length; i++) {
      Nuvem c = clouds[i];
      float drift = (time * 0.001f * c.speed() * 10) % span;
      float x = c.x() + drift;
      if (x > width + span / 2) {
        x -= span;
      }
      float y = c.y() + (float) Math.sin(time * p.bobRate() + i * 1.7) * p.bobAmp();
      nuvem(g, p, x, y, c.scale(), c.alpha(), time * p.phaseRate() + i);
    }
  }

  private static void nuvem(Pincel g, Paleta.Ceu p, float cx, float cy,
                            float scale, float alpha, float phase) {
    float wobble = (float) Math.sin(phase) * p.wobbleAmp();
    // camada base mais macia
    g.fillStyle(p.soft(), alpha * p.softAlpha());
    g.fillEllipse(cx, cy + 2.0f * scale, 48 * scale, 16 * scale);
    // volumes principais
    g.fillStyle(p.body(), alpha);
    g.fillEllipse(cx, cy, 30 * scale, 11 * scale);
    g.fillEllipse(cx - 17 * scale, cy + 2.8f * scale, 18 * scale, 9.4f * scale);
    g.fillEllipse(cx + 17 * scale, cy + 2.3f * scale, 20 * scale, 9.8f * scale);
    g.fillEllipse(cx - 6 * scale, cy - 5.4f * scale, 18 * scale, 10 * scale);
    g.fillEllipse(cx + 9 * scale, cy - 4.8f * scale, 16 * scale, 9 * scale);
    // realces superiores
    g.fillStyle(p.body(), alpha * 0.70f);
    g.fillEllipse(cx - 10 * scale, cy - 6.4f * scale, 11 * scale, 5.5f * scale);
    g.fillEllipse(cx + 6 * scale, cy - 5.8f * scale, 12 * scale, 5.8f * scale);
    // base levemente sombreada
    g.fillStyle(p.shade(), alpha * p.shadeAlpha());
    g.fillEllipse(cx + 2 * scale, cy + 4.6f * scale + wobble * 0.15f, 38 * scale, 9 * scale);
  }

  public static void drawPinheiro(Pincel g, float x, float baseY, float h, int color,
                                  float alpha, int variant) {
    int wood = 0x4a3626;
    float lean = (float) Math.sin((x + variant * 17) * 0.09) * h * 0.01f;
    g.lineStyle(Math.max(1f, h * 0.035f), wood, alpha);
    g.beginPath();
    g.moveTo(x, baseY);
    g.lineTo(x + lean, baseY - h * 0.55f);
    g.strokePath();
    // copa cônica em três saias
    g.fillStyle(color, alpha);
    float[][] saias = {{0.34f, 0.42f}, {0.58f, 0.32f}, {0.80f, 0.20f}};
    for (float[] nv : saias) {
      float cy = baseY - h * nv[0];
      float half = h * nv[1];
      g.fillTriangle(x + lean - half, cy, x + lean + half, cy, x + lean, cy - h * 0.30f);
    }
  }

  public static void drawArbusto(Pincel g, float x, float baseY, float h, int color,
                                 float alpha, float variant) {
    g.fillStyle(0x000000, 0.16f);
    g.fillEllipse(x, baseY + 1, h * 0.85f, h * 0.22f);
    g.fillStyle(color, alpha);
    int n2 = 4;
    for (int i2 = 0; i2 < n2; i2++) {
      double a2 = ((double) i2 / n2) * Math.PI * 2 + variant;
      g.fillCircle(x + (float) Math.cos(a2) * h * 0.3f,
                   baseY - h * 0.34f + (float) Math.sin(a2) * h * 0.14f, h * 0.30f);
    }
    g.fillCircle(x, baseY - h * 0.5f, h * 0.28f);
  }

  /** Árvore frutífera: copa arredondada e frutos visíveis. */
  public static void drawFrutifera(Pincel g, float x, float baseY, float h, float alpha,
                                   int variant, float madura) {
    int wood = 0x5a4126;
    g.lineStyle(Math.max(1.2f, h * 0.05f), wood, alpha);
    g.beginPath();
    g.moveTo(x, baseY);
    g.lineTo(x, baseY - h * 0.42f);
    g.strokePath();
    // dois galhos
    g.lineStyle(Math.max(0.9f, h * 0.03f), wood, alpha * 0.9f);
    g.beginPath();
    g.moveTo(x, baseY - h * 0.36f);
    g.lineTo(x - h * 0.2f, baseY - h * 0.52f);
    g.strokePath();
    g.beginPath();
    g.moveTo(x, baseY - h * 0.36f);
    g.lineTo(x + h * 0.2f, baseY - h * 0.52f);
    g.strokePath();
    // copa
    g.fillStyle(0x4a6b34, alpha);
    g.fillCircle(x, baseY - h * 0.62f, h * 0.30f);
    g.fillCircle(x - h * 0.22f, baseY - h * 0.52f, h * 0.23f);
    g.fillCircle(x + h * 0.22f, baseY - h * 0.52f, h * 0.23f);
    // frutos — só quando ainda há o que colher
    if (madura > 0) {
      g.fillStyle(0xc4562c, Math.min(1f, alpha) * (0.45f + madura * 0.55f));
      float[][] pos = {{-0.18f, -0.55f}, {0.14f, -0.60f}, {-0.04f, -0.72f},
                       {0.22f, -0.46f}, {-0.26f, -0.44f}};
      int quantos = Math.max(1, Math.round(pos.length * madura));
      for (int i = 0; i < Math.min(quantos, pos.length); i++) {
        g.fillCircle(x + h * pos[i][0], baseY + h * pos[i][1], Math.max(0.9f, h * 0.055f));
      }
    }
  }

  /** Pedra ou afloramento rochoso. Obstáculo: ninguém atravessa. */
  public static void drawRock(Pincel g, float x, float baseY, float r, float variant) {
    float v = variant;
    g.fillStyle(0x000000, 0.22f);
    g.fillEllipse(x, baseY + r * 0.12f, r * 1.5f, r * 0.5f);
    // massa principal
    g.fillStyle(0x6b6660, 1f);
    g.beginPath();
    int n3 = 7;
    for (int i3 = 0; i3 < n3; i3++) {
      double a3 = ((double) i3 / n3) * Math.PI * 2;
      float rr = r * (0.78f + 0.3f * (float) Math.abs(Math.sin(a3 * 2 + v)));
      float px2 = x + (float) Math.cos(a3) * rr;
      float py2 = baseY - r * 0.45f + (float) Math.sin(a3) * rr * 0.55f;
      if (i3 == 0) {
        g.moveTo(px2, py2);
      } else {
        g.lineTo(px2, py2);
      }
    }
    g.closePath();
    g.fillPath();
    // face iluminada e sombra
    g.fillStyle(0x847e76, 1f);
    g.fillEllipse(x - r * 0.22f, baseY - r * 0.62f, r * 0.62f, r * 0.34f);
    g.fillStyle(0x4c4842, 1f);
    g.fillEllipse(x + r * 0.3f, baseY - r * 0.24f, r * 0.5f, r * 0.22f);
  }

  /**
   * Um pé de milho. Veio da cena 01 (a roça da Esperança), onde era um
   * método privado da cena; a roça plantada pelos trabalhadores na batalha
   * precisa exatamente do mesmo pé, e duas cópias divergem — foi o que já
   * aconteceu neste projeto com os sprites de unidade.
   *
   * `sway` desloca o topo: passado como seno do tempo, o milharal balança.
   */
  public static void drawMilho(Pincel g, float x, float baseY, float h, float sway, float maduro) {
    float topX = x + sway, topY = baseY - h;
    float midX = x + sway * 0.4f, midY = baseY - h * 0.45f;
    float esc = h / 26f;   // a cena 01 desenha a ~26px de altura; o resto escala

    g.lineStyle(1.7f * esc, 0x3f6b1e, 0.92f);
    g.beginPath();
    g.moveTo(x, baseY);
    g.lineTo(topX, topY);
    g.strokePath();

    folha(g, esc, midX, midY, -8, -8, 0x4d8a28);
    folha(g, esc, midX, midY - 3 * esc, 8, -7, 0x3f7a22);
    folha(g, esc, topX, topY + h * 0.22f, -6, -10, 0x4d8a28);
    folha(g, esc, topX, topY + h * 0.35f, 5, -9, 0x3f7a22);

    // espiga, com bainha e grãos marcados, só em parte dos talos — e só
    // depois que a roça amadurece
    if (maduro > 0.55f && Math.round(x) % 3 == 0) {
      float ex = midX + 2.5f * esc, ey = midY + 5 * esc;
      g.fillStyle(0x4c7a2a, 0.9f);
      g.fillEllipse(ex, ey + 1.5f * esc, 3.6f * esc, 7.5f * esc);
      g.fillStyle(0xd8bb5a, maduro);
      g.fillEllipse(ex, ey - 0.5f * esc, 2.8f * esc, 5.8f * esc);
      g.lineStyle(0.6f * esc, 0xb08c2f, 0.6f);
      for (int k = -1; k <= 1; k++) {
        g.beginPath();
        g.moveTo(ex - (1.3f - k * 1.2f) * esc, ey - 3.5f * esc);
        g.lineTo(ex - (1.3f - k * 1.2f) * esc, ey + 3 * esc);
        g.strokePath();
      }
    }
  }

  private static void folha(Pincel g, float esc, float x0, float y0,
                            float dx, float dy, int color) {
    float len = (float) Math.hypot(dx, dy);
    float px = -dy / len * 2.6f * esc, py = dx / len * 2.6f * esc;
    g.fillStyle(color, 0.9f);
    g.beginPath();
    g.moveTo(x0 - px * 0.5f, y0 - py * 0.5f);
    g.lineTo(x0 + px * 0.5f, y0 + py * 0.5f);
    g.lineTo(x0 + dx * esc, y0 + dy * esc);
    g.closePath();
    g.fillPath();
  }

  /** Despacha por espécie — o chamador não precisa saber os nomes. */
  public static void drawVegetacao(Pincel g, String kind, float x, float baseY, float h,
                                   float alpha, int variant, float extra) {
    switch (kind) {
      case "pinheiro" -> drawPinheiro(g, x, baseY, h, 0x35502f, alpha, variant);
      case "arbusto" -> drawArbusto(g, x, baseY, h, 0x5c7a3d, alpha, variant);
      case "frutifera" -> drawFrutifera(g, x, baseY, h, alpha, variant, extra);
      default -> drawAraucaria(g, x, h, Paleta.FOLIAGE, alpha, variant, baseY);
    }
  }

  // ===================================================================
  // FORTIFICAÇÕES
  // ===================================================================

  public static void drawCanhao(Pincel g, float x, float y, float S, float municao) {
    float mun = Math.max(0, Math.min(1, municao));
    int madeira = 0x4b3219, escura = 0x2c2010;
    int bronze = mun > 0 ? 0x8a6b2f : 0x4a4038;   // sem municao, o tubo apaga
    int brilho = mun > 0 ? 0xb08a3e : 0x5a5045;

    // sombra no chao
    g.fillStyle(0x000000, 0.22f);
    g.fillEllipse(x, y + 2, 34 * S, 11 * S);

    // carreta: duas longarinas em cunha, da roda ate a cauda
    g.fillStyle(madeira, 1);
    g.beginPath();
    g.moveTo(x - 16 * S, y - 7 * S);
    g.lineTo(x + 15 * S, y - 2 * S);
    g.lineTo(x + 15 * S, y + 2 * S);
    g.lineTo(x - 16 * S, y - 3 * S);
    g.closePath();
    g.fillPath();

    // tubo, inclinado para cima e apontado a oeste
    g.fillStyle(bronze, 1);
    g.beginPath();
    g.moveTo(x - 22 * S, y - 16 * S);
    g.lineTo(x + 10 * S, y - 8 * S);
    g.lineTo(x + 10 * S, y - 3 * S);
    g.lineTo(x - 22 * S, y - 12 * S);
    g.closePath();
    g.fillPath();
    // reforco da boca e a culatra
    g.fillStyle(brilho, 1);
    g.fillEllipse(x - 22 * S, y - 14 * S, 4.5f * S, 5 * S);
    g.fillCircle(x + 9 * S, y - 5.5f * S, 3.4f * S);

    // rodas: a de tras menor, para dar profundidade
    float[][] rodas = {{-4, -1, 9}, {6, 3, 7.5f}};
    for (float[] r : rodas) {
      float rx = x + r[0] * S, ry = y + r[1] * S, rr = r[2] * S;
      g.fillStyle(escura, 1);
      g.fillCircle(rx, ry, rr);
      g.fillStyle(madeira, 1);
      g.fillCircle(rx, ry, rr * 0.72f);
      g.lineStyle(1.1f, escura, 0.9f);
      for (int k = 0; k < 6; k++) {
        float a = (k / 6f) * PI * 2;
        g.beginPath();
        g.moveTo(rx, ry);
        g.lineTo(rx + cos(a) * rr * 0.68f, ry + sin(a) * rr * 0.68f);
        g.strokePath();
      }
    }
  }

  public static void drawWatchtower(Pincel g, float x, float y, float S, Opcoes opts) {
    float fw = 26 * S;              // meia-largura do losango da base
    float fh = fw * 0.5f;           // meia-altura: proporção isométrica
    float H = 78 * S;               // altura dos esteios
    float estreita = 0.72f;         // convergência para o topo
    int madeira = 0x4b3219, escura = 0x2c2010, clara = 0x6e4a28;

    // sombra no chão
    g.fillStyle(0x000000, 0.26f);
    g.fillEllipse(x, y + 2 * S, fw * 1.7f, fh * 1.7f);

    // os quatro cantos do losango, e o mesmo losango encolhido no topo
    float[][] base = {{0, -fh}, {fw, 0}, {0, fh}, {-fw, 0}};
    float[][] topo = new float[4][];
    for (int i = 0; i < 4; i++) {
      topo[i] = new float[] {base[i][0] * estreita, base[i][1] * estreita - H};
    }

    // escoras diagonais entre esteios vizinhos, antes dos esteios para
    // ficarem por trás deles
    g.lineStyle(1.6f * S, escura, 0.7f);
    for (int i = 0; i < 4; i++) {
      int j = (i + 1) % 4;
      g.beginPath();
      g.moveTo(x + base[i][0], y + base[i][1]);
      g.lineTo(x + topo[j][0], y + topo[j][1] + H * 0.42f);
      g.strokePath();
    }
    // travessas horizontais, em dois níveis
    for (float f : new float[] {0.38f, 0.68f}) {
      g.lineStyle(1.5f * S, escura, 0.8f);
      g.beginPath();
      for (int k = 0; k < 4; k++) {
        float ax = base[k][0] + (topo[k][0] - base[k][0]) * f;
        float ay = base[k][1] + (topo[k][1] - base[k][1]) * f;
        if (k == 0) {
          g.moveTo(x + ax, y + ay);
        } else {
          g.lineTo(x + ax, y + ay);
        }
      }
      g.closePath();
      g.strokePath();
    }

    // esteios
    g.lineStyle(3.4f * S, madeira, 1);
    for (int m = 0; m < 4; m++) {
      g.beginPath();
      g.moveTo(x + base[m][0], y + base[m][1]);
      g.lineTo(x + topo[m][0], y + topo[m][1]);
      g.strokePath();
    }

    // escada encostada na face voltada para o observador
    float peX = x - fw * 0.55f, peY = y + fh * 0.5f;
    float altoX = x - fw * 0.30f, altoY = y - H + fh * 0.2f;
    g.lineStyle(1.7f * S, madeira, 0.95f);
    for (float dx : new float[] {-2.6f * S, 2.6f * S}) {
      g.beginPath();
      g.moveTo(peX + dx, peY);
      g.lineTo(altoX + dx, altoY);
      g.strokePath();
    }
    g.lineStyle(1.1f * S, clara, 0.9f);
    for (int r = 1; r <= 7; r++) {
      float f2 = r / 8f;
      float rx = peX + (altoX - peX) * f2, ry = peY + (altoY - peY) * f2;
      g.beginPath();
      g.moveTo(rx - 2.6f * S, ry);
      g.lineTo(rx + 2.6f * S, ry);
      g.strokePath();
    }

    // patamar: losango de tábuas, um pouco maior que a boca dos esteios
    float pw = fw * 0.95f, ph = fh * 0.95f, py = y - H;
    float[][] plat = {{0, -ph}, {pw, 0}, {0, ph}, {-pw, 0}};
    g.fillStyle(0x4d341c, 1);
    g.beginPath();
    g.moveTo(x + plat[0][0], py + plat[0][1]);
    for (int i = 1; i < plat.length; i++) {
      g.lineTo(x + plat[i][0], py + plat[i][1]);
    }
    g.closePath();
    g.fillPath();
    // espessura do patamar
    g.fillStyle(0x33220f, 1);
    g.beginPath();
    g.moveTo(x - pw, py);
    g.lineTo(x, py + ph);
    g.lineTo(x + pw, py);
    g.lineTo(x + pw, py + 3.4f * S);
    g.lineTo(x, py + ph + 3.4f * S);
    g.lineTo(x - pw, py + 3.4f * S);
    g.closePath();
    g.fillPath();
    // tábuas
    g.lineStyle(0.8f * S, clara, 0.5f);
    for (int t = -3; t <= 3; t++) {
      float fx2 = t / 4f;
      g.beginPath();
      g.moveTo(x + pw * fx2, py - ph * (1 - Math.abs(fx2)));
      g.lineTo(x + pw * fx2, py + ph * (1 - Math.abs(fx2)));
      g.strokePath();
    }

    // guarda-corpo nas duas faces voltadas para o observador
    float railH = 13 * S;
    g.fillStyle(0x241a0e, 0.95f);
    float[][] faces = {{-pw, 0, 0, ph}, {pw, 0, 0, ph}};
    for (float[] seg : faces) {
      for (int b = 0; b <= 4; b++) {
        float f3 = b / 4f;
        float bx = x + seg[0] + (seg[2] - seg[0]) * f3;
        float by = py + seg[1] + (seg[3] - seg[1]) * f3;
        g.fillRect(bx - 0.9f * S, by - railH, 1.8f * S, railH);
      }
      g.lineStyle(1.5f * S, 0x241a0e, 0.95f);
      g.beginPath();
      g.moveTo(x + seg[0], py + seg[1] - railH);
      g.lineTo(x + seg[2], py + seg[3] - railH);
      g.strokePath();
    }

    // telhado de quatro águas
    if (!opts.falso("telhado")) {
      float ry2 = py - railH - 2 * S;
      float apice = ry2 - 20 * S;
      float beiral = 1.25f;
      float[][] cantos = {{0, -ph * beiral}, {pw * beiral, 0}, {0, ph * beiral}, {-pw * beiral, 0}};
      int[][] aguas = {{0, 1, 0x3a2a16}, {1, 2, 0x2c1e10}, {2, 3, 0x33240f}, {3, 0, 0x452f18}};
      for (int[] face : aguas) {
        g.fillStyle(face[2], 1);
        g.beginPath();
        g.moveTo(x + cantos[face[0]][0], ry2 + cantos[face[0]][1]);
        g.lineTo(x + cantos[face[1]][0], ry2 + cantos[face[1]][1]);
        g.lineTo(x, apice);
        g.closePath();
        g.fillPath();
      }
    }
  }

  /**
   * Trecho de paliçada entre dois pontos de chão, com estacas
   * pontiagudas e duas travessas. `altura` em pixels de tela.
   */
  public static void drawPalisade(Pincel g, float x1, float y1, float x2, float y2,
                                  float altura, Opcoes opts) {
    // `opts.passo || 11`: zero também cai no padrão
    float passo = opts.num("passo", 0);
    if (passo == 0) {
      passo = 11;
    }
    float dano = opts.num("dano", 0);   // 0..1
    float comp = hypot(x2 - x1, y2 - y1);
    int n = Math.max(2, Math.round(comp / passo));

    // travessas por trás das estacas
    g.lineStyle(Math.max(1.2f, altura * 0.055f), 0x3a2a16, 0.85f);
    for (float f : new float[] {0.42f, 0.74f}) {
      g.beginPath();
      g.moveTo(x1, y1 - altura * f);
      g.lineTo(x2, y2 - altura * f);
      g.strokePath();
    }

    for (int i = 0; i <= n; i++) {
      float f4 = (float) i / n;
      float px = x1 + (x2 - x1) * f4;
      float py = y1 + (y2 - y1) * f4;
      // altura irregular: estacas cortadas a mão nao ficam no esquadro
      float h = altura * (0.9f + 0.1f * Math.abs(sin(px * 0.7 + py * 0.3)));
      if (dano > 0) {
        h *= (1 - dano * 0.45f * Math.abs(cos(px * 0.5)));
      }
      float w = Math.max(2.2f, altura * 0.085f);

      g.fillStyle(0x5a4126, 1);
      g.fillRect(px - w / 2, py - h, w, h);
      // face iluminada
      g.fillStyle(0x6e5231, 1);
      g.fillRect(px - w / 2, py - h, w * 0.42f, h);
      // ponta
      g.fillStyle(0x46321d, 1);
      g.fillTriangle(px - w / 2, py - h, px + w / 2, py - h, px, py - h - w * 1.5f);
      g.lineStyle(0.7f, 0x2e2114, 0.55f);
      g.strokeRect(px - w / 2, py - h, w, h);
    }
  }

  /** Portão de duas folhas. `abertura` de 0 (fechado) a 1 (escancarado). */
  public static void drawGate(Pincel g, float x1, float y1, float x2, float y2,
                              float altura, float abertura, Opcoes opts) {
    boolean realce = opts.verdade("realce");
    float mx = (x1 + x2) / 2, my = (y1 + y2) / 2;

    // batentes, mais grossos que as estacas comuns
    for (float[] p : new float[][] {{x1, y1}, {x2, y2}}) {
      float w = Math.max(2.6f, altura * 0.12f);
      g.fillStyle(0x46321d, 1);
      g.fillRect(p[0] - w / 2, p[1] - altura * 1.12f, w, altura * 1.12f);
      g.fillStyle(0x5c4327, 1);
      g.fillRect(p[0] - w / 2, p[1] - altura * 1.12f, w * 0.4f, altura * 1.12f);
    }

    // as duas folhas giram para dentro a partir dos batentes
    float ang = abertura * 0.85f;
    for (float[] p : new float[][] {{x1, y1, 1}, {x2, y2, -1}}) {
      float hx = p[0], hy = p[1], dir = p[2];
      float lx = (mx - hx), ly = (my - hy);
      // rotação simplificada: a folha encolhe na direção do vão e avança
      // para dentro conforme abre
      float fx = hx + lx * cos(ang) - ly * 0.20f * sin(ang) * dir;
      float fy = hy + ly * cos(ang) + lx * 0.10f * sin(ang) * dir;

      g.fillStyle(realce ? 0x7a5a33 : 0x63482a, 1);
      g.beginPath();
      g.moveTo(hx, hy - altura);
      g.lineTo(fx, fy - altura);
      g.lineTo(fx, fy);
      g.lineTo(hx, hy);
      g.closePath();
      g.fillPath();

      // tábuas verticais
      g.lineStyle(0.9f, 0x3a2a16, 0.7f);
      for (int b2 = 1; b2 <= 4; b2++) {
        float f5 = b2 / 5f;
        g.beginPath();
        g.moveTo(hx + (fx - hx) * f5, hy + (fy - hy) * f5 - altura);
        g.lineTo(hx + (fx - hx) * f5, hy + (fy - hy) * f5);
        g.strokePath();
      }
      // ferragem em diagonal
      g.lineStyle(1.6f, 0x2e2114, 0.85f);
      g.beginPath();
      g.moveTo(hx, hy - altura * 0.85f);
      g.lineTo(fx, fy - altura * 0.25f);
      g.strokePath();
      // contorno
      g.lineStyle(realce ? 1.8f : 1f, realce ? Paleta.GOLD : 0x2e2114, realce ? 0.95f : 0.6f);
      g.beginPath();
      g.moveTo(hx, hy - altura);
      g.lineTo(fx, fy - altura);
      g.lineTo(fx, fy);
      g.lineTo(hx, hy);
      g.closePath();
      g.strokePath();
    }
  }
}
