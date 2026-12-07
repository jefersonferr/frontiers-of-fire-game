package fronteiras.motor;

/**
 * O FORTIM RECÉM-ERGUIDO — o cenário da cena 02 ("O primeiro encontro",
 * Decisão 3).
 *
 * <p>Tradução da {@code FortimScene}, na ordem das camadas do Phaser: as
 * nuvens, o fundo (as araucárias do horizonte e o campo), o lobo-guará que
 * cruza o campo, a frente estática (as araucárias da frente, a paliçada com
 * a passarela, a torre com a sentinela, o portão, o barracão, a capela, as
 * araucárias de dentro e os mosquetes encostados) e, por último, a camada
 * dinâmica: o soldado que patrulha a passarela, o pedaço da paliçada da
 * frente que o tapa, a guarda, o padre e o grupo Kaingang.
 *
 * <p>Os rótulos "×5" e "×3" são texto do Phaser; a tela os escreve com as
 * fontes do jogo, e o espelho de pixels os esconde dos dois lados.
 * Conferido por pixels pelo {@code tools/espelho-cenas.mjs}.
 */
public final class Fortim02 {

  public static final float W = 900, H = 506;

  private static final Arte.Nuvem[] NUVENS = {
      new Arte.Nuvem(120, 55, 1.10f, 0.90f, 0.28f), new Arte.Nuvem(340, 30, 0.82f, 0.82f, 0.22f),
      new Arte.Nuvem(520, 68, 1.28f, 0.86f, 0.18f), new Arte.Nuvem(700, 40, 0.95f, 0.80f, 0.24f),
      new Arte.Nuvem(830, 90, 1.02f, 0.82f, 0.16f), new Arte.Nuvem(230, 105, 0.74f, 0.70f, 0.14f),
      new Arte.Nuvem(610, 110, 0.62f, 0.64f, 0.12f)};

  /** Os rótulos de contagem, em espaço de projeto: [x, y, texto]. */
  public static final Object[][] ROTULOS = {{300f, 350f, "×5"}, {652f, 372f, "×3"}};

  private static final Opcoes MADEIRA = Opcoes.de("wood", 0x5a4126);

  private Fortim02() {
  }

  public static void fortim02(Pincel g, String lente, float tempo) {
    Arte.drawClouds(g, NUVENS, tempo, W, Opcoes.VAZIA);
    fundo(g);
    Arte.drawLoboGuara(g, (float) ((W + 80) - ((tempo * 0.028) % (W + 160))), 222, 0.72f, tempo, 0, 0);
    frente(g);
    soldadoNaPassarela(g, tempo);
    palicadaQueTapa(g);
    fila(g, 646, 400, 3, "soldado", tempo);
    fila(g, 700, 400, 1, "padre", tempo);
    fila(g, 300, 380, 5, "kaingang", tempo);
  }

  private static void fila(Pincel g, float x, float y, int n, String kind, float tempo) {
    Arte.drawFigureRow(g, x, y, n, kind, tempo, 1, Opcoes.de("pose", "rest"));
  }

  private static void arvore(Pincel g, float x, float h, int cor, float alfa, int variante, float base) {
    Arte.drawAraucaria(g, x, h, cor, alfa, variante, base, MADEIRA);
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

  private static void fundo(Pincel g) {
    g.fillStyle(0x8fa0a0, 0.22f);
    g.fillRect(0, 170, W, 12);
    float[][] fundo = {{-28, 43}, {20, 49}, {67, 41}, {116, 53}, {182, 45}, {240, 39}, {309, 51}, {362, 44},
        {418, 56}, {490, 40}, {551, 48}, {618, 42}, {684, 54}, {744, 39}, {801, 46}, {872, 43}, {930, 50}};
    for (int i = 0; i < fundo.length; i++) arvore(g, fundo[i][0], fundo[i][1], 0x58725a, 0.45f, i, 186);
    g.fillStyle(0x627652, 0.35f);
    g.fillRect(0, 183, W, 7);
    float[][] meio = {{-18, 47}, {38, 58}, {92, 50}, {146, 61}, {208, 54}, {256, 45}, {321, 57}, {382, 48},
        {437, 60}, {516, 46}, {570, 55}, {642, 49}, {701, 63}, {765, 44}, {824, 56}, {885, 50}, {944, 59}};
    for (int i = 0; i < meio.length; i++) arvore(g, meio[i][0], meio[i][1], 0x49633d, 0.68f, i + 10, 194);
    g.fillStyle(0x4f5d38, 0.55f);
    g.fillRect(0, 191, W, 9);
    g.fillStyle(0x4a3c1e, 0.70f);
    g.fillRect(0, 198, W, 10);
    g.fillStyle(0x8a9a5a, 1);
    g.fillRect(0, 205, W, H - 205);
    g.fillStyle(0x7c8c4e, 0.4f);
    for (float x = 0; x < W; x += 40) g.fillRect(x, 205, 20, H - 205);
  }

  private static void segmentoDePalicada(Pincel g, float bax, float bay, float bbx, float bby, float tax,
                                         float tay, float tbx, float tby, float espaco, float estaca, int cor,
                                         int travessa, float alfa) {
    double run = Math.hypot(bbx - bax, bby - bay);
    int n = Math.max(2, (int) Math.floor(run / espaco));
    g.lineStyle(estaca, cor, alfa);
    g.fillStyle(cor, alfa);
    for (int i = 0; i <= n; i++) {
      float t = (float) i / n;
      float bx = bax + (bbx - bax) * t, by = bay + (bby - bay) * t;
      float tx = tax + (tbx - tax) * t, ty = tay + (tby - tay) * t;
      float ponta = i % 2 == 0 ? 4 : 0;
      traco(g, bx, by, tx, ty - ponta);
      g.fillTriangle(tx - 3.1f, ty - ponta, tx + 3.1f, ty - ponta, tx, ty - ponta - 6);
    }
    g.lineStyle(Math.max(2, estaca * 0.74f), travessa, alfa * 0.84f);
    for (float fr : new float[] {0.18f, 0.56f}) {
      float ax = tax + (bax - tax) * fr, ay = tay + (bay - tay) * fr;
      float bx = tbx + (bbx - tbx) * fr, by = tby + (bby - tby) * fr;
      traco(g, ax + (bx - ax) * 0.02f, ay + (by - ay) * 0.02f, bx - (bx - ax) * 0.02f, by - (by - ay) * 0.02f);
    }
  }

  private static void passarela(Pincel g, float oaX, float oaY, float obX, float obY, float iaX, float iaY,
                                float ibX, float ibY, int postes, float alfa) {
    g.fillStyle(0x775636, alfa);
    poli(g, oaX, oaY, obX, obY, ibX, ibY, iaX, iaY);
    g.lineStyle(1.6f, 0x5e4227, alfa * 0.95f);
    g.beginPath();
    g.moveTo(oaX, oaY);
    g.lineTo(obX, obY);
    g.lineTo(ibX, ibY);
    g.lineTo(iaX, iaY);
    g.closePath();
    g.strokePath();
    g.fillStyle(0x4f3620, alfa * 0.32f);
    poli(g, oaX, oaY + 2, obX, obY + 2, ibX, ibY + 4, iaX, iaY + 4);
    g.lineStyle(1.0f, 0x5b4026, alfa * 0.68f);
    for (int i = 1; i < postes * 2; i++) {
      float t = (float) i / (postes * 2);
      traco(g, oaX + (iaX - oaX) * t, oaY + (iaY - oaY) * t, obX + (ibX - obX) * t, obY + (ibY - obY) * t);
    }
    for (int i = 0; i <= postes; i++) {
      float t = (float) i / postes;
      float ox = oaX + (obX - oaX) * t, oy = oaY + (obY - oaY) * t;
      float ix = iaX + (ibX - iaX) * t, iy = iaY + (ibY - iaY) * t;
      float mx = ox + (ix - ox) * 0.36f, my = oy + (iy - oy) * 0.36f + 2;
      g.lineStyle(1.9f, 0x6a4b2c, alfa * 0.86f);
      traco(g, mx, my, ix - 1.0f, iy + 7.5f);
      traco(g, mx, my, ix + 4.0f, iy + 0.6f);
      g.lineStyle(1.2f, 0x533820, alfa * 0.70f);
      traco(g, ix - 0.3f, iy + 7.0f, ix + 3.7f, iy + 0.9f);
    }
    for (int i = 0; i <= postes; i++) {
      float t = (float) i / postes;
      float ix = iaX + (ibX - iaX) * t, iy = iaY + (ibY - iaY) * t;
      g.lineStyle(2.0f, 0x6a4b2c, alfa * 0.95f);
      traco(g, ix, iy, ix, iy - 13);
    }
    g.lineStyle(2.1f, 0x6f5130, alfa * 0.95f);
    traco(g, iaX, iaY - 13, ibX, ibY - 13);
    traco(g, iaX, iaY - 6.5f, ibX, ibY - 6.5f);
    for (int i = 0; i < postes; i++) {
      float t0 = (float) i / postes, t1 = (float) (i + 1) / postes;
      float x0 = iaX + (ibX - iaX) * t0, y0 = iaY + (ibY - iaY) * t0;
      float x1 = iaX + (ibX - iaX) * t1, y1 = iaY + (ibY - iaY) * t1;
      g.lineStyle(1.25f, 0x7a5a38, alfa * 0.7f);
      traco(g, x0, y0 - 6.5f, (x0 + x1) / 2, (y0 + y1) / 2 - 13, x1, y1 - 6.5f);
    }
  }

  private static void frente(Pincel g) {
    float[][] frente = {{-14, 28}, {28, 37}, {72, 31}, {119, 40}, {171, 29}, {214, 35}, {274, 33}, {318, 42},
        {363, 30}, {408, 38}, {457, 29}, {509, 36}, {564, 31}, {612, 41}, {657, 30}, {702, 39}, {748, 28},
        {796, 36}, {846, 32}, {889, 40}, {936, 29}};
    for (int i = 0; i < frente.length; i++) arvore(g, frente[i][0], frente[i][1], 0x36552f, 0.92f, i + 20, 200);

    float cercaTopo = 328, cercaBase = 432, portaoE = 410, portaoD = 530;
    float frenteE = 36, frenteD = 872, fundoE = 178, fundoD = 760, fundoTopo = 246, fundoBase = 292;
    segmentoDePalicada(g, fundoE, fundoBase, fundoD, fundoBase, fundoE, fundoTopo, fundoD, fundoTopo, 8, 4.4f,
        0x5f472c, 0x45311c, 0.82f);
    segmentoDePalicada(g, frenteE, cercaBase, fundoE, fundoBase, frenteE, cercaTopo, fundoE, fundoTopo, 9, 4.9f,
        0x654a2e, 0x46321d, 0.86f);
    segmentoDePalicada(g, frenteD, cercaBase, fundoD, fundoBase, frenteD, cercaTopo, fundoD, fundoTopo, 9, 4.9f,
        0x654a2e, 0x46321d, 0.86f);
    g.fillStyle(0x52371f, 0.95f);
    float[][] cantos = {{frenteE, cercaTopo, cercaBase}, {frenteD, cercaTopo, cercaBase},
        {fundoE, fundoTopo, fundoBase}, {fundoD, fundoTopo, fundoBase}};
    for (float[] c : cantos) g.fillRect(c[0] - 4, c[1] - 6, 8, c[2] - c[1] + 10);
    g.lineStyle(2.3f, 0x3b2817, 0.42f);
    traco(g, frenteE, cercaTopo + 14, fundoE, fundoTopo + 11);
    traco(g, frenteD, cercaTopo + 14, fundoD, fundoTopo + 11);
    traco(g, fundoE, fundoTopo + 13, fundoD, fundoTopo + 13);
    passarela(g, fundoE + 6, fundoTopo + 10, fundoD - 6, fundoTopo + 10, fundoE + 20, fundoTopo + 21,
        fundoD - 20, fundoTopo + 21, 10, 0.94f);
    passarela(g, frenteE + 14, cercaTopo + 11, portaoE - 10, cercaTopo + 11, frenteE + 34, cercaTopo + 25,
        portaoE - 26, cercaTopo + 25, 6, 0.92f);
    passarela(g, portaoD + 10, cercaTopo + 11, frenteD - 14, cercaTopo + 11, portaoD + 26, cercaTopo + 25,
        frenteD - 34, cercaTopo + 25, 6, 0.92f);
    passarela(g, frenteE + 8, cercaTopo + 12, fundoE + 6, fundoTopo + 11, frenteE + 26, cercaTopo + 26,
        fundoE + 19, fundoTopo + 22, 7, 0.93f);
    passarela(g, fundoD - 6, fundoTopo + 11, frenteD - 8, cercaTopo + 12, fundoD - 19, fundoTopo + 22,
        frenteD - 26, cercaTopo + 26, 7, 0.93f);

    torre(g, cercaBase);

    segmentoDePalicada(g, frenteE, cercaBase, portaoE, cercaBase, frenteE, cercaTopo, portaoE, cercaTopo, 9, 6,
        0x6b4f30, 0x4a341e, 1);
    segmentoDePalicada(g, portaoD, cercaBase, frenteD, cercaBase, portaoD, cercaTopo, frenteD, cercaTopo, 9, 6,
        0x6b4f30, 0x4a341e, 1);
    // o portão
    g.fillStyle(0x1c1408, 1);
    g.fillRect(portaoE - 9, cercaTopo - 14, 9, cercaBase - cercaTopo + 14);
    g.fillRect(portaoD, cercaTopo - 14, 9, cercaBase - cercaTopo + 14);
    float meio = (portaoE + portaoD) / 2;
    g.fillStyle(0x4d341c, 1);
    g.fillRect(portaoE, cercaTopo - 4, meio - portaoE, cercaBase - cercaTopo + 4);
    g.fillRect(meio, cercaTopo - 4, portaoD - meio, cercaBase - cercaTopo + 4);
    g.lineStyle(3, 0x1c1408, 1);
    traco(g, meio, cercaTopo - 4, meio, cercaBase);
    g.lineStyle(1.4f, 0x2c1e10, 0.75f);
    for (float gx : new float[] {portaoE + 10, portaoE + 24, meio + 24, portaoD - 10}) {
      traco(g, gx, cercaTopo + 2, gx, cercaBase - 4);
    }
    g.lineStyle(2, 0x2c1e10, 0.7f);
    traco(g, portaoE + 4, cercaBase - 4, meio - 4, cercaTopo);
    traco(g, meio + 4, cercaTopo, portaoD - 4, cercaBase - 4);

    barracaoECapela(g);
    arvore(g, 242, 94, 0x43673a, 0.84f, 42, 286);
    arvore(g, 836, 114, 0x34552c, 0.93f, 43, 296);
    arvore(g, 886, 88, 0x44683b, 0.82f, 44, 284);

    // os mosquetes encostados na paliçada
    float[] xs = {560, 580, 600};
    for (int mi = 0; mi < xs.length; mi++) {
      float mx = xs[mi], ponta = cercaTopo + 26 - mi * 2;
      g.lineStyle(2.6f, 0x1a1208, 1);
      traco(g, mx, cercaBase - 2, mx + 11, ponta);
      g.fillStyle(0x3a2712, 1);
      poli(g, mx - 3, cercaBase - 2, mx + 3.5f, cercaBase - 2, mx + 2, cercaBase - 16, mx - 1.5f, cercaBase - 16);
      float lx = mx + 5.5f, ly = ponta + (cercaBase - 2 - ponta) * 0.62f;
      g.fillStyle(0x8a7a52, 1);
      g.fillRect(lx - 2, ly - 1.4f, 4.4f, 2.8f);
      g.fillStyle(0x1a1208, 1);
      g.fillTriangle(lx + 1, ly - 2.6f, lx + 3.4f, ly - 4.4f, lx + 3.6f, ly - 1.6f);
      g.lineStyle(1.6f, 0x4a4438, 1);
      traco(g, mx + 8, ponta + 5, mx + 11, ponta);
      g.fillStyle(0x2c2820, 1);
      g.fillCircle(mx + 11, ponta, 1.3f);
      g.lineStyle(0.8f, 0x8a7a52, 0.8f);
      traco(g, mx - 0.5f, cercaBase - 4, mx + 9.5f, ponta + 3);
    }
  }

  private static void torre(Pincel g, float chao) {
    float tx = 112, postH = 128, platW = 68, topo = chao - postH;
    g.lineStyle(5.2f, 0x3a2a16, 1);
    for (float dx : new float[] {-26, -9, 9, 26}) traco(g, tx + dx, chao, tx + dx * 0.65f, topo);
    g.lineStyle(2.1f, 0x2c2010, 0.78f);
    for (float[] ab : new float[][] {{-23, -5}, {5, 23}}) {
      traco(g, tx + ab[0], chao - 12, tx + ab[1], topo + 28);
      traco(g, tx + ab[1], chao - 12, tx + ab[0], topo + 34);
    }
    for (float ty : new float[] {topo + 33, topo + 62, topo + 92}) traco(g, tx - 19, ty, tx + 19, ty - 4);
    g.lineStyle(2.2f, 0x4b3219, 0.90f);
    traco(g, tx - 15, chao, tx - 8.5f, topo + 10);
    traco(g, tx - 6, chao, tx - 0.5f, topo + 10);
    g.lineStyle(1.3f, 0x5a4126, 0.9f);
    for (float ry : new float[] {chao - 16, chao - 34, chao - 52, chao - 70, chao - 88, chao - 106}) {
      float k = (chao - ry) / postH;
      traco(g, (tx - 15) + 6.5f * k, ry, (tx - 6) + 5.5f * k, ry - 0.7f);
    }
    g.fillStyle(0x4d341c, 1);
    g.fillRect(tx - platW / 2, topo - 8, platW, 12);
    g.lineStyle(1.1f, 0x6e4a28, 0.65f);
    for (float px = -platW / 2 + 6; px < platW / 2; px += 8) traco(g, tx + px, topo - 7, tx + px, topo + 3);
    g.fillStyle(0x241a0e, 0.94f);
    for (int i = -3; i <= 3; i++) g.fillRect(tx + i * 9 - 1.4f, topo - 24, 2.8f, 16);
    g.fillRect(tx - 31, topo - 10, 62, 3.2f);
    g.fillRect(tx - 31, topo - 24, 62, 2.8f);
    g.fillStyle(0x2c1e10, 1);
    g.fillTriangle(tx - platW / 2 - 6, topo - 24, tx + platW / 2 + 6, topo - 24, tx, topo - 47);
    g.fillStyle(0x201408, 0.35f);
    g.fillTriangle(tx - 8, topo - 22, tx + 8, topo - 22, tx, topo - 34);
    g.lineStyle(1.2f, 0x4d341c, 0.75f);
    traco(g, tx, topo - 24, tx, topo - 44);
    // a sentinela na plataforma
    float sx = tx + 2, sy = topo - 4;
    g.fillStyle(0x18120a, 0.95f);
    g.fillRect(sx - 3.2f, sy + 12.5f, 2.5f, 6.5f);
    g.fillRect(sx + 0.8f, sy + 12.5f, 2.5f, 6.5f);
    g.fillStyle(0xb8b0a0, 0.95f);
    g.fillRect(sx - 3.2f, sy + 8.5f, 2.5f, 4.8f);
    g.fillRect(sx + 0.8f, sy + 8.5f, 2.5f, 4.8f);
    g.fillStyle(0x3b4a63, 1);
    g.fillRect(sx - 4.6f, sy, 9.2f, 12.8f);
    g.fillStyle(0x8f2d24, 0.90f);
    g.fillRect(sx - 1.1f, sy, 2.2f, 12.8f);
    g.fillStyle(0x241a0e, 0.9f);
    g.fillRect(sx - 4.6f, sy + 7.8f, 9.2f, 1.8f);
    g.fillStyle(0x3b4a63, 0.96f);
    g.fillRect(sx - 7.0f, sy + 2.0f, 2.5f, 7.6f);
    poli(g, sx + 3.5f, sy + 2.8f, sx + 8.9f, sy - 0.4f, sx + 10.0f, sy + 1.0f, sx + 4.3f, sy + 5.7f);
    g.fillStyle(0xcfa876, 1);
    g.fillCircle(sx, sy - 3.2f, 3.1f);
    g.fillStyle(0x1c1712, 1);
    poli(g, sx - 5.0f, sy - 5.3f, sx, sy - 9.4f, sx + 5.0f, sy - 5.3f, sx + 2.5f, sy - 4.1f, sx, sy - 6.1f,
        sx - 2.5f, sy - 4.1f);
    g.fillStyle(0x0f0b08, 0.45f);
    g.fillCircle(sx + 1.3f, sy - 2.4f, 2.0f);
    g.lineStyle(1.35f, 0x1a1208, 1);
    traco(g, sx + 8.2f, sy + 0.2f, sx + 17.4f, sy - 6.8f);
    g.lineStyle(0.9f, 0x8a7a52, 0.9f);
    traco(g, sx + 8.0f, sy + 1.2f, sx + 16.0f, sy - 4.8f);
    g.fillStyle(0xcfcfc4, 1);
    g.fillCircle(sx + 17.4f, sy - 6.8f, 0.9f);
  }

  private static void barracaoECapela(Pincel g) {
    float x0 = 476, x1 = 636, topo = 267, base = 301, ddx = 20, ddy = -10;
    g.fillStyle(0x5a4126, 1);
    poli(g, x0, topo, x1, topo, x1, base, x0, base);
    g.fillStyle(0x47311d, 0.92f);
    poli(g, x1, topo, x1 + ddx, topo + ddy, x1 + ddx, base + ddy, x1, base);
    g.fillStyle(0x2c1e10, 1);
    float cume = topo - 27;
    poli(g, x0 - 4, topo, (x0 + x1) / 2, cume, x1 + 5, topo);
    g.fillStyle(0x3b2717, 1);
    poli(g, (x0 + x1) / 2, cume, x1 + 5, topo, x1 + ddx + 5, topo + ddy, (x0 + x1) / 2 + ddx * 0.62f, cume + ddy * 0.72f);
    g.lineStyle(1.1f, 0x3a2a16, 0.62f);
    for (float x = x0 + 14; x < x1; x += 14) traco(g, x, topo + 1, x, base - 2);
    g.fillStyle(0x241a0e, 0.9f);
    g.fillRect(x0 + 22, topo + 8, 12, 26);
    for (float wx : new float[] {x0 + 56, x0 + 104, x0 + 142}) g.fillRect(wx, topo + 8, 9, 8);
    g.fillStyle(0x1b130c, 0.4f);
    g.fillRect(x1 + 4, topo + 8, 7, base - topo - 4);
    // a capela
    float c0 = 676, c1 = 714, ct = 265, cb = 299, cdx = 14, cdy = -9;
    g.fillStyle(0x5a4126, 1);
    g.fillRect(c0, ct, c1 - c0, cb - ct);
    g.fillStyle(0x47311d, 0.92f);
    poli(g, c1, ct, c1 + cdx, ct + cdy, c1 + cdx, cb + cdy, c1, cb);
    g.fillStyle(0x241a0e, 1);
    float pico = (c0 + c1) / 2, cume2 = ct - 34;
    g.fillTriangle(c0 - 4, ct, c1 + 4, ct, pico, cume2);
    g.fillStyle(0x382519, 1);
    poli(g, pico, cume2, c1 + 4, ct, c1 + cdx + 4, ct + cdy, pico + cdx * 0.58f, cume2 + cdy * 0.68f);
    g.fillStyle(0x241a0e, 0.86f);
    g.fillRect(c0 + 14, ct + 14, 9, 20);
    g.lineStyle(2, 0x241a0e, 1);
    float cy = cume2 - 4;
    traco(g, pico, cy, pico, cy - 12);
    traco(g, pico - 4.4f, cy - 8, pico + 4.4f, cy - 8);
  }

  private static void soldadoNaPassarela(Pincel g, float t) {
    float ronda = (float) (Math.sin(t * 0.0008) * 0.5 + 0.5);
    float x = 654 + ronda * 92;
    float y = (float) (325 + Math.sin(t * 0.004 + ronda * 4) * 1.0);
    int pele = 0xcfa876, casaca = 0x3b4a63;
    g.fillStyle(0x000000, 0.08f);
    g.fillEllipse(x + 1, y + 16, 11, 3.2f);
    g.fillStyle(casaca, 0.98f);
    g.fillRect(x - 7, y + 4, 14, 10);
    g.fillStyle(0x8f2d24, 0.92f);
    g.fillRect(x - 2, y + 4, 4, 10);
    g.fillStyle(0x241a0e, 0.9f);
    g.fillRect(x - 7, y + 10.8f, 14, 1.8f);
    g.fillStyle(casaca, 0.95f);
    g.fillRect(x - 9, y + 5, 3, 7.5f);
    g.fillStyle(casaca, 0.98f);
    poli(g, x + 4, y + 6, x + 12, y + 6, x + 12, y + 9.8f, x + 6, y + 9.8f);
    g.fillStyle(pele, 1);
    g.fillCircle(x + 12.3f, y + 8.0f, 1.4f);
    g.fillStyle(pele, 1);
    g.fillCircle(x, y - 1.8f, 4.8f);
    g.fillStyle(0x000000, 0.16f);
    g.fillCircle(x + 2, y - 0.8f, 3.2f);
    g.fillStyle(0x1c1712, 1);
    poli(g, x - 7, y - 3.8f, x, y - 8.8f, x + 7, y - 3.8f, x + 4, y - 2.1f, x, y - 5.2f, x - 4, y - 2.1f);
    g.fillStyle(0xd9b968, 0.95f);
    g.fillCircle(x, y - 6.5f, 1.0f);
    g.lineStyle(1.9f, 0x2a1b10, 1);
    traco(g, x + 10, y + 6.5f, x + 34, y + 1.5f);
    g.lineStyle(1.1f, 0x8a6b45, 0.95f);
    traco(g, x + 11, y + 7.8f, x + 31, y + 3.5f);
    g.fillStyle(0xcfcfc4, 1);
    g.fillCircle(x + 34.2f, y + 1.5f, 0.9f);
    float passo = (float) (Math.sin(t * 0.006) * 1.0);
    g.lineStyle(1.0f, 0x2a1b10, 0.35f);
    traco(g, x - 2, y + 13, x - 4 + passo, y + 17);
    traco(g, x + 2, y + 13, x + 4 - passo, y + 17);
  }

  /** O trecho da paliçada da frente que passa na frente do soldado da passarela. */
  private static void palicadaQueTapa(Pincel g) {
    float ini = 656, fim = 746;
    g.lineStyle(6, 0x6b4f30, 1);
    for (float sx = ini; sx <= fim; sx += 9) {
      float ponta = (Math.round((sx - ini) / 9) % 2 == 0) ? 5 : 0;
      traco(g, sx, 432, sx, 328 - ponta);
    }
    g.fillStyle(0x6b4f30, 1);
    for (float sx = ini; sx <= fim; sx += 9) {
      float ponta = (Math.round((sx - ini) / 9) % 2 == 0) ? 5 : 0;
      g.fillTriangle(sx - 4, 328 - ponta, sx + 4, 328 - ponta, sx, 321 - ponta);
    }
    g.lineStyle(4.4f, 0x4a341e, 0.88f);
    traco(g, ini - 4, 346, fim + 4, 346);
    traco(g, ini - 4, 386, fim + 4, 386);
  }
}
