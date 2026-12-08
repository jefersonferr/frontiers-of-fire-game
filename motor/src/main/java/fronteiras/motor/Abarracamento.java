package fronteiras.motor;

/**
 * O ABARRACAMENTO AO ENTARDECER — o cenário da cena 03 ("A ordem do padre").
 *
 * <p>Tradução da {@code AbarracamentoScene}: as estrelas e a lua crescente
 * ({@code drawSky}), as três fileiras de araucárias do horizonte, o chão,
 * a paliçada do fundo com a passarela interna e o guarda-corpo, as seis
 * barracas e a fogueira ({@code drawStage}), as chamas ({@code drawFire}) e
 * quem está em primeiro plano, conforme a leitura.
 *
 * <p>A ordem das camadas é a do Phaser: o céu, depois o palco com a gente
 * (no mesmo Graphics), e a chama POR CIMA de tudo — o {@code fireGraphics}
 * é criado por último. A cena cria uma camada de nuvens e nunca a desenha:
 * aqui também não há nuvens.
 *
 * <p>A cena não desenha nenhuma figura feminina, e o port também não: o
 * guia de estilo veda a figura feminina deste episódio.
 *
 * <p>Conferido por pixels contra o canvas da cena pelo {@code tools/espelho-cenas.mjs}.
 */
public final class Abarracamento {

  public static final float W = 900, H = 506;

  private static final float[][] ESTRELAS = {
      {72, 48, 1.3f}, {118, 77, 1.0f}, {164, 56, 1.1f}, {208, 39, 1.0f}, {252, 68, 1.2f},
      {306, 52, 1.3f}, {352, 82, 1.0f}, {408, 46, 1.2f}, {462, 71, 1.0f}, {516, 58, 1.1f},
      {572, 37, 1.0f}, {628, 76, 1.2f}, {686, 45, 1.1f}, {742, 68, 1.0f}, {798, 50, 1.2f}, {854, 74, 1.0f}};

  private static final float[][] FUNDO = {{-28, 43}, {20, 49}, {67, 41}, {116, 53}, {182, 45}, {240, 39},
      {309, 51}, {362, 44}, {418, 56}, {490, 40}, {551, 48}, {618, 42},
      {684, 54}, {744, 39}, {801, 46}, {872, 43}, {930, 50}};
  private static final float[][] MEIO = {{-18, 47}, {38, 58}, {92, 50}, {146, 61}, {208, 54}, {256, 45},
      {321, 57}, {382, 48}, {437, 60}, {516, 46}, {570, 55}, {642, 49},
      {701, 63}, {765, 44}, {824, 56}, {885, 50}, {944, 59}};
  private static final float[][] FRENTE = {{-14, 28}, {28, 37}, {72, 31}, {119, 40}, {171, 29}, {214, 35},
      {274, 33}, {318, 42}, {363, 30}, {408, 38}, {457, 29}, {509, 36},
      {564, 31}, {612, 41}, {657, 30}, {702, 39}, {748, 28}, {796, 36},
      {846, 32}, {889, 40}, {936, 29}};

  private Abarracamento() {
  }

  /** O quadro inteiro, no espaço de projeto (900 x 506). */
  public static void abarracamento(Pincel g, String lente, float tempo) {
    ceu(g, tempo);
    palco(g);
    gente(g, lente, tempo);
    fogo(g, tempo);
  }

  private static float lerp(float a, float b, float t) {
    return a + (b - a) * t;
  }

  private static void ceu(Pincel g, float tempo) {
    // estrelas discretas já visíveis no fim de tarde
    for (int i = 0; i < ESTRELAS.length; i++) {
      float tw = (float) (0.42 + (Math.sin(tempo * 0.002 + i * 1.37) * 0.5 + 0.5) * 0.48);
      g.fillStyle(0xf8edd2, tw);
      g.fillCircle(ESTRELAS[i][0], ESTRELAS[i][1], ESTRELAS[i][2]);
    }
    // lua crescente
    g.fillStyle(0xf4efd9, 0.96f);
    g.fillCircle(788, 82, 17);
    g.fillStyle(0x6f6c88, 0.94f);
    g.fillCircle(796, 79, 15.2f);
    g.fillStyle(0xf4efd9, 0.16f);
    g.fillCircle(788, 82, 23);
  }

  /** Barraca de lona simples — só arquitetura, nenhuma figura associada a ela. */
  private static void barraca(Pincel g, float x, float base, float w, float h) {
    g.fillStyle(0x8a7658, 1);
    g.beginPath();
    g.moveTo(x - w / 2, base);
    g.lineTo(x, base - h);
    g.lineTo(x + w / 2, base);
    g.closePath();
    g.fillPath();
    g.fillStyle(0x6b5a40, 0.55f);
    g.beginPath();
    g.moveTo(x, base - h);
    g.lineTo(x + w / 2, base);
    g.lineTo(x + w * 0.18f, base);
    g.closePath();
    g.fillPath();
    g.lineStyle(1.2f, 0x4a3c28, 0.7f);
    g.beginPath();
    g.moveTo(x - w * 0.12f, base);
    g.lineTo(x - w * 0.05f, base - h * 0.86f);
    g.strokePath();
    g.beginPath();
    g.moveTo(x + w * 0.12f, base);
    g.lineTo(x + w * 0.05f, base - h * 0.86f);
    g.strokePath();
  }

  private static void palicadaEPassarela(Pincel g) {
    float iniX = -28, fimX = W + 28;
    float topoE = 226, topoD = 230, baseE = 304, baseD = 308;
    g.lineStyle(5.0f, 0x62462a, 1);
    for (float x = iniX; x <= fimX; x += 12) {
      float t = (x - iniX) / (fimX - iniX);
      float topo = lerp(topoE, topoD, t), base = lerp(baseE, baseD, t);
      float ponta = (Math.round((x - iniX) / 12) % 2 == 0) ? 5.5f : 0;
      g.beginPath();
      g.moveTo(x, base);
      g.lineTo(x, topo - ponta);
      g.strokePath();
      g.fillStyle(0x62462a, 1);
      g.fillTriangle(x - 3.3f, topo - ponta, x + 3.3f, topo - ponta, x, topo - ponta - 6.5f);
    }
    g.lineStyle(4.0f, 0x4a341e, 0.88f);
    g.beginPath();
    g.moveTo(iniX, 252);
    g.lineTo(fimX, 256);
    g.strokePath();
    g.beginPath();
    g.moveTo(iniX, 279);
    g.lineTo(fimX, 283);
    g.strokePath();
    // o piso da passarela interna
    g.fillStyle(0x775636, 0.98f);
    g.beginPath();
    g.moveTo(-14, 255);
    g.lineTo(W + 14, 259);
    g.lineTo(W - 6, 272);
    g.lineTo(6, 268);
    g.closePath();
    g.fillPath();
    g.lineStyle(0.9f, 0x5b4026, 0.62f);
    // o passo acumula em double, como no JS
    for (double t = 0.02; t < 1; t += 0.038) {
      float tt = (float) t;
      g.beginPath();
      g.moveTo(lerp(-14, 6, tt), lerp(255, 268, tt));
      g.lineTo(lerp(W + 14, W - 6, tt), lerp(259, 272, tt));
      g.strokePath();
    }
    // o guarda-corpo e as mãos francesas
    for (float x = 10; x <= W - 10; x += 38) {
      float t = (x - 10) / ((W - 10) - 10);
      float y = lerp(266.5f, 270.5f, t);
      g.lineStyle(1.7f, 0x6a4b2c, 0.96f);
      g.beginPath();
      g.moveTo(x, y);
      g.lineTo(x, y - 14.5f);
      g.strokePath();
      g.lineStyle(1.45f, 0x65482b, 0.72f);
      g.beginPath();
      g.moveTo(x - 1, y + 1.3f);
      g.lineTo(x - 6, y + 9);
      g.strokePath();
      g.beginPath();
      g.moveTo(x - 1, y + 1.3f);
      g.lineTo(x + 5, y + 9);
      g.strokePath();
    }
    g.lineStyle(2.1f, 0x6f5130, 0.94f);
    g.beginPath();
    g.moveTo(6, 255);
    g.lineTo(W - 6, 259);
    g.strokePath();
    g.beginPath();
    g.moveTo(6, 263);
    g.lineTo(W - 6, 267);
    g.strokePath();
  }

  private static void palco(Pincel g) {
    g.fillStyle(0x8fa0a0, 0.22f);
    g.fillRect(0, 206, W, 12);
    for (int i = 0; i < FUNDO.length; i++) Arte.drawAraucaria(g, FUNDO[i][0], FUNDO[i][1], 0x58725a, 0.45f, i, 222);
    g.fillStyle(0x627652, 0.35f);
    g.fillRect(0, 219, W, 7);
    for (int i = 0; i < MEIO.length; i++) Arte.drawAraucaria(g, MEIO[i][0], MEIO[i][1], 0x49633d, 0.68f, i + 10, 230);
    g.fillStyle(0x4f5d38, 0.55f);
    g.fillRect(0, 227, W, 9);
    for (int i = 0; i < FRENTE.length; i++) {
      Arte.drawAraucaria(g, FRENTE[i][0], FRENTE[i][1], 0x36552f, 0.92f, i + 20, 236);
    }
    g.fillStyle(0x4a3c1e, 0.70f);
    g.fillRect(0, 234, W, 11);
    // o chão do abarracamento, visto de dentro do fortim
    g.fillStyle(0x817850, 1);
    g.fillRect(0, 245, W, H - 245);
    g.fillStyle(0x6f6844, 0.24f);
    for (float x = 0; x < W; x += 44) g.fillRect(x, 245, 22, H - 245);
    palicadaEPassarela(g);
    barraca(g, 116, 420, 98, 84);
    barraca(g, 236, 404, 92, 78);
    barraca(g, 356, 392, 84, 72);
    barraca(g, 500, 390, 90, 74);
    barraca(g, 646, 400, 96, 78);
    barraca(g, 786, 384, 80, 64);
    // a fogueira maior: o leito e as achas
    g.fillStyle(0x352617, 1);
    g.fillEllipse(442, 422, 54, 12);
    g.lineStyle(4.2f, 0x24180f, 1);
    float[][] achas = {{-15, -1}, {13, -2}, {0, 5}, {-6, 4}, {6, 4}};
    for (float[] a : achas) {
      g.beginPath();
      g.moveTo(442 + a[0] - 12, 422 + a[1] + 5);
      g.lineTo(442 + a[0] + 12, 422 + a[1] - 5);
      g.strokePath();
    }
  }

  private static void fila(Pincel g, float x, float y, int n, String kind, float tempo, float escala) {
    Arte.drawFigureRow(g, x, y, n, kind, tempo, escala, Opcoes.de("pose", "rest"));
  }

  private static void gente(Pincel g, String lente, float tempo) {
    if ("colonial".equals(lente)) {
      // padre e três soldados em primeiro plano; o grupo Kaingang e o arqueiro, ao lado
      fila(g, 304, 430, 3, "soldado", tempo, 1.0f);
      fila(g, 534, 422, 1, "padre", tempo, 1.0f);
      fila(g, 652, 418, 3, "kaingang", tempo, 0.98f);
      fila(g, 764, 412, 1, "kaingang-arqueiro", tempo, 1.02f);
    } else {
      // na leitura Kaingang, o grupo indígena ganha o primeiro plano
      fila(g, 286, 420, 3, "kaingang", tempo, 1.0f);
      fila(g, 414, 414, 1, "kaingang-arqueiro", tempo, 1.05f);
      fila(g, 590, 426, 1, "padre", tempo, 0.92f);
      fila(g, 724, 432, 3, "soldado", tempo, 0.94f);
    }
  }

  private static void fogo(Pincel g, float tempo) {
    float fx = 442, fy = 414;
    float flick = (float) (Math.sin(tempo * 0.012) * 3.4 + Math.sin(tempo * 0.021 + 1) * 2.4);
    g.fillStyle(0xb9471f, 0.24f);
    g.fillEllipse(fx, fy + 11, 72, 20);
    g.fillStyle(0xd68a2a, 0.90f);
    g.fillTriangle(fx - 16, fy + 5, fx + 16, fy + 5, fx + flick * 0.45f, fy - 30 - flick);
    g.fillStyle(0xea9f30, 0.94f);
    g.fillTriangle(fx - 10, fy + 5, fx + 8, fy + 5, fx - 5 + flick * 0.30f, fy - 23 - flick * 0.6f);
    g.fillTriangle(fx - 3, fy + 5, fx + 18, fy + 5, fx + 11 + flick * 0.25f, fy - 20 - flick * 0.45f);
    g.fillStyle(0xf3c258, 0.92f);
    g.fillTriangle(fx - 7, fy + 5, fx + 7, fy + 5, fx + flick * 0.20f, fy - 17 - flick * 0.5f);
    g.fillStyle(0xfff0c8, 0.92f);
    g.fillCircle(fx, fy - 7, 3.5f);
    g.fillCircle(fx + 7, fy - 9, 2.4f);
    g.fillStyle(0x000000, 0.14f);
    g.fillEllipse(fx, fy + 13, 48, 9);
  }
}
