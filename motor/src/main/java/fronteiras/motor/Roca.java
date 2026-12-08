package fronteiras.motor;

/**
 * A ROÇA DA ESPERANÇA — o cenário da cena 01 ("A colheita", Decisão 1).
 *
 * <p>Tradução da {@code RocaScene}, com a ordem de camadas do Phaser, que
 * aqui não é a óbvia: as nuvens, depois a camada DINÂMICA (a fumaça no
 * horizonte, o milharal balançando, a escarpa com o riacho e a cachoeira,
 * as duas curicacas, a escolta e os lavradores, a barra da frente) e, POR
 * CIMA dela, a camada ESTÁTICA — o {@code drawStatic} cria o seu Graphics
 * depois do dinâmico: os morros ao fundo, o Morro Morungava e as duas
 * fileiras de araucárias, que cobrem a borda de cima do campo.
 *
 * <p>A araucária desta cena é a desenhada na própria cena (verticilos com
 * tufos nas pontas), não a do art.js.
 *
 * <p>Os rótulos "×30" e "×12" são texto do Phaser, numa fonte do sistema; a
 * tela os escreve com as fontes do jogo, e o espelho de pixels os esconde
 * dos dois lados. Conferido por pixels pelo {@code tools/espelho-cenas.mjs}.
 */
public final class Roca {

  public static final float W = 900, H = 506;

  private static final Arte.Nuvem[] NUVENS = {
      new Arte.Nuvem(120, 55, 1.10f, 0.90f, 0.28f), new Arte.Nuvem(340, 30, 0.82f, 0.82f, 0.22f),
      new Arte.Nuvem(520, 68, 1.28f, 0.86f, 0.18f), new Arte.Nuvem(700, 40, 0.95f, 0.80f, 0.24f),
      new Arte.Nuvem(830, 90, 1.02f, 0.82f, 0.16f), new Arte.Nuvem(230, 105, 0.74f, 0.70f, 0.14f),
      new Arte.Nuvem(610, 110, 0.62f, 0.64f, 0.12f)};

  /** Os rótulos de contagem, em espaço de projeto: [x, y, texto]. */
  public static final Object[][] ROTULOS = {{660f, 372f, "×30"}, {260f, 272f, "×12"}};

  private Roca() {
  }

  public static void roca(Pincel g, String lente, float tempo) {
    Arte.drawClouds(g, NUVENS, tempo, W, Opcoes.VAZIA);
    dinamica(g, tempo);
    estatica(g);
  }

  private static void poli(Pincel g, float... xy) {
    g.beginPath();
    g.moveTo(xy[0], xy[1]);
    for (int i = 2; i < xy.length; i += 2) g.lineTo(xy[i], xy[i + 1]);
    g.closePath();
    g.fillPath();
  }

  private static void traco(Pincel g, float... xy) {
    g.beginPath();
    g.moveTo(xy[0], xy[1]);
    for (int i = 2; i < xy.length; i += 2) g.lineTo(xy[i], xy[i + 1]);
    g.strokePath();
  }

  // ------------------------------------------------------------ a camada estática

  private static final float[][] CUMEADA = {{-238, 0}, {-214, 4}, {-186, 12}, {-156, 25}, {-124, 42},
      {-92, 66}, {-58, 96}, {-18, 128}, {30, 142}, {82, 141}, {130, 132}, {168, 112}, {198, 82},
      {222, 40}, {238, 0}};

  private static float suave(float t) {
    return t * t * (3 - 2 * t);
  }

  private static float alturaDoMorro(float dx) {
    if (dx < CUMEADA[0][0] || dx > CUMEADA[CUMEADA.length - 1][0]) return 0;
    for (int i = 0; i < CUMEADA.length - 1; i++) {
      float[] a = CUMEADA[i], b = CUMEADA[i + 1];
      if (dx >= a[0] && dx <= b[0]) return a[1] + (b[1] - a[1]) * suave((dx - a[0]) / (b[0] - a[0]));
    }
    return 0;
  }

  /** A araucária desenhada nesta cena: tronco alto, verticilos e tufos nas pontas. */
  private static void araucaria(Pincel g, float x, float h, int cor, float alfa, int variante) {
    float base = 205, topo = base - h;
    int madeira = 0x5a4126;
    float lean = (float) (Math.sin((x + variante * 31) * 0.08) * h * 0.012);
    float tronco = Math.max(1.5f, h * 0.030f);
    g.lineStyle(tronco, madeira, alfa);
    traco(g, x, base, x + lean, topo + h * 0.06f);
    g.lineStyle(Math.max(1, tronco * 0.55f), madeira, alfa * 0.72f);
    traco(g, x, base - 1, x - h * 0.055f, base + 4);
    traco(g, x, base - 1, x + h * 0.055f, base + 4);
    float[][] andares = {
        {topo + h * 0.09f, h * 0.18f, h * 0.020f, 2}, {topo + h * 0.19f, h * 0.34f, h * 0.025f, 3},
        {topo + h * 0.31f, h * 0.43f, h * 0.032f, 4}, {topo + h * 0.43f, h * 0.36f, h * 0.025f, 3}};
    g.fillStyle(cor, alfa);
    float topR = Math.max(2.0f, h * 0.046f);
    g.fillCircle(x + lean, topo + h * 0.045f, topR * 1.15f);
    g.fillCircle(x + lean - topR * 0.85f, topo + h * 0.065f, topR);
    g.fillCircle(x + lean + topR * 0.85f, topo + h * 0.065f, topR);
    for (int li = 0; li < andares.length; li++) {
      float y = andares[li][0], meia = andares[li][1], lift = andares[li][2];
      int tufos = (int) andares[li][3];
      float cx = x + lean * (1 - li * 0.08f);
      float galho = Math.max(1.0f, h * 0.017f);
      float tufoR = Math.max(1.9f, h * (0.040f + li * 0.002f));
      g.lineStyle(galho, madeira, Math.min(1, alfa * 0.96f));
      traco(g, cx, y, cx - meia * 0.52f, y + lift * 0.30f, cx - meia, y - lift);
      traco(g, cx, y, cx + meia * 0.52f, y + lift * 0.30f, cx + meia, y - lift);
      g.fillStyle(cor, alfa);
      for (int k = 1; k <= tufos; k++) {
        float f = (float) k / tufos;
        float wobble = (((k + li + variante) % 2) != 0 ? -1 : 1) * tufoR * 0.14f;
        float yy = y - lift * f + wobble;
        float rr = tufoR * (0.82f + f * 0.20f);
        g.fillCircle(cx - meia * f, yy, rr);
        g.fillCircle(cx + meia * f, yy, rr);
      }
      g.fillCircle(cx, y, tufoR * 0.78f);   // li < 4, sempre
    }
  }

  private static void estatica(Pincel g) {
    // morros baixos e distantes, quase sumindo na neblina
    g.fillStyle(0xa8b8a0, 0.4f);
    g.beginPath();
    g.moveTo(0, 215);
    for (float x = 0; x <= W; x += 8) {
      g.lineTo(x, (float) (195 + Math.sin(x * 0.007) * 8 + Math.sin(x * 0.019 + 2) * 4));
    }
    g.lineTo(W, 215);
    g.closePath();
    g.fillPath();
    // o Morro Morungava
    float cx = 655, chao = 208, ini = CUMEADA[0][0], fim = CUMEADA[CUMEADA.length - 1][0];
    g.fillStyle(0x1e3016, 0.95f);
    g.beginPath();
    g.moveTo(cx + ini, chao);
    for (float dx = ini; dx <= fim; dx += 4) g.lineTo(cx + dx, chao - alturaDoMorro(dx));
    g.lineTo(cx + fim, chao);
    g.closePath();
    g.fillPath();
    float[][] fundo = {{-40, 56}, {146, 61}, {208, 55}, {270, 59}, {334, 63}, {400, 56}, {466, 60},
        {532, 57}, {598, 62}, {664, 55}, {728, 61}, {792, 58}, {856, 60}, {920, 56}};
    for (int i = 0; i < fundo.length; i++) araucaria(g, fundo[i][0], fundo[i][1], 0x4a6b3e, 0.80f, i);
    float[][] frente = {{164, 40}, {220, 35}, {276, 39}, {332, 34}, {388, 38}, {444, 36}, {500, 41},
        {556, 35}, {612, 39}, {668, 34}, {724, 38}, {780, 36}, {836, 40}, {892, 35}, {948, 38}};
    for (int i = 0; i < frente.length; i++) araucaria(g, frente[i][0], frente[i][1], 0x36552f, 0.93f, i + 20);
    g.fillStyle(0x1e3016, 0.85f);
    g.fillRect(0, 196, W, 16);
  }

  // ------------------------------------------------------------ a camada dinâmica

  private static void dinamica(Pincel g, float t) {
    // a fumaça dos Kaingang, um único ponto atrás da mata
    float drift = (float) (Math.sin(t * 0.0006) * 3);
    g.fillStyle(0x3a352c, 0.6f);
    g.fillCircle(700 + drift, 168, 5.5f);
    g.fillStyle(0x3a352c, 0.45f);
    g.fillCircle(700 + drift * 1.3f, 168 - 7, 4);
    g.fillStyle(0x3a352c, 0.3f);
    g.fillCircle(700 + drift * 1.6f, 168 - 13, 3);
    // o milharal
    g.fillStyle(0x8a9a5a, 1);
    g.fillRect(0, 210, W, H - 210);
    g.fillStyle(0x7c8c4e, 0.4f);
    for (float gx = 0; gx < W; gx += 40) g.fillRect(gx, 210, 20, H - 210);
    float balanco = (float) (Math.sin(t * 0.0012) * 3);
    float[] fileiras = {222, 248, 276, 306, 340};
    for (int ri = 0; ri < fileiras.length; ri++) {
      float alt = 15 + ri * 6.5f;
      float sway = balanco * ((ri + 1f) / fileiras.length);
      float desloc = (ri % 2) * 7;
      for (float x = 12 + desloc; x < W - 10; x += 15) Arte.drawMilho(g, x, fileiras[ri], alt, sway, 1);
    }
    escarpa(g, t);
    float vao = W + 120;
    float bx1 = (float) (-60 + ((t * 0.072 + 0) % vao));
    float bx2 = (float) (-120 + ((t * 0.080 + 260) % (W + 180)));
    curicaca(g, bx1, (float) (110 + Math.sin(t * 0.0021 + 0.6) * 5), 0.364f, 1, t, 0.0f);
    curicaca(g, bx2, (float) (94 + Math.sin(t * 0.0025 + 1.9) * 6), 0.294f, 1, t, 1.8f);
    // a escolta no carreador e os lavradores dentro da roça
    Arte.drawFigureRow(g, 660, 400, 5, "soldado", t, 1, Opcoes.de("ringAlpha", 0.55));
    Arte.drawFigureRow(g, 260, 300, 6, "colono", t, 1, Opcoes.de("ringAlpha", 0.55));
    g.fillStyle(0x8b6f47, 1);
    g.fillRect(0, H - 26, W, 26);
  }

  private static void escarpa(Pincel g, float t) {
    g.fillStyle(0x4e3c2c, 0.98f);
    poli(g, 0, 138, 24, 136, 46, 137, 67, 138, 81, 141, 85, 152, 82, 165, 78, 179, 72, 191, 65, 198, 0, 198);
    g.fillStyle(0x314722, 1);
    poli(g, 0, 133, 18, 132, 35, 133, 52, 135, 67, 137, 80, 141, 85, 147, 0, 147);
    g.fillStyle(0x20180f, 0.58f);
    poli(g, 49, 148, 73, 148, 72, 163, 69, 177, 65, 189, 59, 196, 47, 196, 45, 183, 46, 168, 47, 156);
    g.fillStyle(0x66503b, 0.95f);
    float[][] pedras = {{13, 152, 16, 9}, {28, 160, 19, 10}, {20, 176, 15, 9}, {39, 147, 13, 8},
        {53, 157, 14, 9}, {57, 173, 13, 8}, {31, 188, 17, 8}};
    for (float[] p : pedras) {
      float x = p[0], y = p[1], w = p[2], h = p[3];
      poli(g, x, y, x + w * 0.72f, y - 2, x + w, y + h * 0.38f, x + w * 0.66f, y + h, x + 1, y + h * 0.84f);
    }
    g.fillStyle(0x7a6248, 0.78f);
    float[][] lumes = {{10, 151, 8, 4}, {26, 159, 9, 4}, {50, 156, 8, 4}, {54, 172, 7, 4}, {29, 187, 8, 3}};
    for (float[] p : lumes) g.fillEllipse(p[0], p[1], p[2], p[3]);
    g.lineStyle(1.2f, 0x3a2a1d, 0.45f);
    float[][] fendas = {{18, 146, 15}, {35, 150, 21}, {58, 152, 24}, {25, 171, 17}, {49, 167, 20}};
    for (float[] f : fendas) traco(g, f[0], f[1], f[0] - 2, f[1] + f[2] * 0.35f, f[0] + 1, f[1] + f[2] * 0.7f);
    g.lineStyle(0.9f, 0x80634b, 0.38f);
    float[] estrias = {8, 17, 28, 39, 52, 67};
    for (int i = 0; i < estrias.length; i++) {
      float rx = estrias[i];
      traco(g, rx, 154 + (i % 3) * 3, rx - 1 - (i % 2), 171 + i * 3, rx - 3, 194 + i * 1.2f);
    }
    // o riacho no topo da escarpa
    double fase = t * 0.0022;
    g.lineStyle(5, 0x8fb9c5, 0.74f);
    traco(g, 6, 147, 18, (float) (146 + Math.sin(fase) * 0.6), 30, (float) (146.5 + Math.sin(fase + 0.8) * 0.6),
        41, (float) (145 + Math.sin(fase + 1.5) * 0.7), 50, (float) (145.5 + Math.sin(fase + 2.1) * 0.6), 55, 144.5f);
    g.lineStyle(1.8f, 0xe9f7fb, 0.62f);
    traco(g, 7, 146.2f, 19, (float) (145.2 + Math.sin(fase + 0.3) * 0.5), 31, (float) (145.8 + Math.sin(fase + 1.0) * 0.5),
        42, (float) (144.4 + Math.sin(fase + 1.8) * 0.6), 55, 143.8f);
    for (int i = 0; i < 4; i++) {
      double tt = (t * 0.00028 + i / 4.0) % 1;
      g.fillStyle(0xf5fdff, 0.48f);
      g.fillCircle((float) (9 + tt * 43), (float) (146.5 - tt * 2.1 + Math.sin(tt * 12 + fase) * 0.8), 1.1f);
    }
    // a queda d'água
    float topo = 145, fundo = 194, fx = 56;
    int segs = 8;
    float[] px = new float[segs + 1], py = new float[segs + 1];
    for (int i = 0; i <= segs; i++) {
      double k = (double) i / segs;
      double bend = Math.sin(k * 4.7 + t * 0.0017) * (1.1 + k * 1.0);
      double drift = Math.sin(k * 2.3) * 1.2 - k * 1.6;
      px[i] = (float) (fx + bend + drift);
      py[i] = (float) (topo + (fundo - topo) * k);
    }
    g.lineStyle(7, 0xdceff7, 0.86f);
    g.beginPath();
    g.moveTo(px[0], py[0]);
    for (int i = 1; i <= segs; i++) g.lineTo(px[i], py[i]);
    g.strokePath();
    g.lineStyle(3.4f, 0xf5fbff, 0.72f);
    g.beginPath();
    g.moveTo(px[0] + 0.5f, py[0]);
    // o slice(1) do JS: o índice do forEach recomeça em 0
    for (int i = 1; i <= segs; i++) g.lineTo((float) (px[i] + Math.sin(t * 0.002 + (i - 1)) * 0.7), py[i]);
    g.strokePath();
    g.lineStyle(1.3f, 0xffffff, 0.62f);
    g.beginPath();
    for (int i = 0; i <= segs; i++) {
      float hx = (float) (px[i] - 1.2 + Math.sin(t * 0.003 + i * 1.3) * 0.9);
      if (i == 0) g.moveTo(hx, py[i] + 0.5f);
      else g.lineTo(hx, py[i] + 0.5f);
    }
    g.strokePath();
    for (int i = 0; i < 5; i++) {
      double k = (t * (0.00034 + i * 0.000012) + i / 5.0) % 1;
      float y = (float) (topo + 3 + k * (fundo - topo - 5));
      float x = (float) (fx - k * 1.6 + Math.sin(k * 15 + i) * 1.6);
      g.fillStyle(0xffffff, 0.42f);
      g.fillEllipse(x, y, 1.0f, 2.8f);
    }
    float nevoa = (float) ((Math.sin(t * 0.002) + 1) * 0.5);
    g.fillStyle(0xffffff, 0.44f);
    g.fillEllipse(54, 195, 18 + nevoa * 2.5f, 5.5f);
    g.fillStyle(0xdceef7, 0.24f);
    g.fillEllipse(57, 197, 26 + nevoa * 4, 8.5f);
    g.fillStyle(0x365326, 0.98f);
    g.fillCircle(12, 194, 11);
    g.fillCircle(27, 196, 12);
    g.fillCircle(2, 197, 9);
    g.fillCircle(70, 149, 4.5f);
    g.fillCircle(62, 147, 4);
  }

  /** A curicaca em voo: corpo estreito, asas largas, bico longo curvado. */
  private static void curicaca(Pincel g, float x, float y, float s, float dir, float tempo, float fase) {
    int c = 0x1d1c19;
    float flap = (float) (Math.sin(tempo * 0.004 + fase) * 2.2);
    g.fillStyle(c, 0.92f);
    g.fillEllipse(x, y, 26 * s, 8 * s);
    poli(g, x + -11 * s * dir, y + 1 * s, x + -20 * s * dir, y + 4 * s, x + -12 * s * dir, y + -2 * s);
    poli(g, x + 8 * s * dir, y - 2 * s, x + 15 * s * dir, y - 5 * s, x + 18 * s * dir, y - 2 * s,
        x + 10 * s * dir, y + 2 * s);
    g.fillCircle(x + 17 * s * dir, y - 4 * s, 2.8f * s);
    poli(g, x + -1 * s * dir, y - 2 * s, x + -6 * s * dir, y + (-12 - flap) * s,
        x + -8 * s * dir, y + (-25 - flap * 1.2f) * s, x + -3 * s * dir, y + (-22 - flap) * s,
        x + 2 * s * dir, y + (-10 - flap * 0.35f) * s, x + 5 * s * dir, y - 3 * s);
    for (int k = 0; k < 4; k++) {
      poli(g, x + (-7 + k * 1.5f) * s * dir, y + (-21 - flap) * s,
          x + (-11 + k * 1.7f) * s * dir, y + (-29 - flap * 1.1f + k) * s,
          x + (-5 + k * 1.2f) * s * dir, y + (-22 - flap) * s);
    }
    poli(g, x + -4 * s * dir, y, x + -14 * s * dir, y + (-7 + flap * 0.25f) * s,
        x + -27 * s * dir, y + (-13 + flap * 0.45f) * s, x + -22 * s * dir, y + (-5 + flap * 0.2f) * s,
        x + -10 * s * dir, y + 3 * s);
    g.lineStyle(Math.max(1, 1.4f * s), c, 0.95f);
    traco(g, x + 19 * s * dir, y - 4 * s, x + 28 * s * dir, y - 2 * s, x + 36 * s * dir, y + 1 * s,
        x + 41 * s * dir, y + 5 * s);
  }
}
