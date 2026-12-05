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
}
