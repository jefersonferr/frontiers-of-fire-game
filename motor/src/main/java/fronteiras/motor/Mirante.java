package fronteiras.motor;

/**
 * O MIRANTE DA DECISÃO 6 — o cenário da cena 05 ("Com quem se alinhar").
 *
 * <p>Tradução da {@code MiranteScene}: o {@code drawBackdrop} (as
 * araucárias do fundo, o monte da Atalaia com o cume mais claro, o campo
 * em faixas, o rio e a trilha) e o {@code update} (as nuvens e quem está
 * reunido, conforme o lado escolhido). Desenha no espaço de projeto da
 * cena, 900 x 506; quem chama amplia (a câmera da web usa zoom de 16/9).
 *
 * <p>A ordem das camadas é a do Phaser: as nuvens primeiro (o
 * {@code cloudGraphics} é criado antes), depois o fundo, depois a gente.
 *
 * <p>A cena 04 (a Decisão 5) usa o mesmo fundo, com outras figuras
 * ({@link #mirante04}).
 *
 * <p>Conferido por pixels contra o canvas das duas cenas pelo
 * {@code tools/espelho-cenas.mjs}.
 */
public final class Mirante {

  public static final float W = 900, H = 506;

  private static final Arte.Nuvem[] NUVENS = {
      new Arte.Nuvem(120, 55, 1.10f, 0.90f, 0.28f),
      new Arte.Nuvem(340, 30, 0.82f, 0.82f, 0.22f),
      new Arte.Nuvem(520, 68, 1.28f, 0.86f, 0.18f),
      new Arte.Nuvem(700, 40, 0.95f, 0.80f, 0.24f),
      new Arte.Nuvem(830, 90, 1.02f, 0.82f, 0.16f)};

  private static final float[][] ARVORES_DO_FUNDO = {{-20, 40}, {50, 46}, {130, 38}, {220, 48}, {300, 42},
      {400, 50}, {480, 40}, {560, 46}, {640, 41}, {730, 48}, {810, 42}, {900, 44}};

  private static final float[][] CUMEADA = {
      {-180, 0}, {-150, 8}, {-110, 28}, {-70, 56}, {-30, 88}, {0, 104}, {30, 100}, {65, 78},
      {100, 48}, {135, 20}, {165, 4}, {190, 0}};

  private Mirante() {
  }

  /**
   * O quadro inteiro da cena, no espaço de projeto.
   *
   * @param lado "colonial", "kaingang" ou qualquer outra coisa (antes de escolher)
   * @param tempo o relógio do Phaser, em ms
   */
  public static void mirante(Pincel g, String lado, float tempo) {
    Arte.drawClouds(g, NUVENS, tempo, W, Opcoes.VAZIA);
    fundo(g);
    gente(g, lado, tempo);
  }

  /**
   * A Decisão 5 (cena 04): o MESMO mirante — o drawBackdrop das duas cenas é
   * idêntico — com quem olha para o monte, conforme a leitura.
   */
  public static void mirante04(Pincel g, String lente, float tempo) {
    Arte.drawClouds(g, NUVENS, tempo, W, Opcoes.VAZIA);
    fundo(g);
    if ("colonial".equals(lente)) {
      // padre e Rocha Loures no mirante, olhando para o monte
      fila(g, 260, 300, 1, "padre", tempo, 1.0f);
      fila(g, 316, 306, 1, "soldado", tempo, 1.0f);
    } else {
      // Katui e o grupo, observando de longe pela trilha
      fila(g, 430, 292, 1, "kaingang-arqueiro", tempo, 0.85f);
      fila(g, 500, 296, 3, "kaingang", tempo, 0.8f);
    }
  }

  private static float suave(float t) {
    return t * t * (3 - 2 * t);
  }

  private static float alturaDoMonte(float dx) {
    if (dx < CUMEADA[0][0] || dx > CUMEADA[CUMEADA.length - 1][0]) return 0;
    for (int i = 0; i < CUMEADA.length - 1; i++) {
      float[] a = CUMEADA[i], b = CUMEADA[i + 1];
      if (dx >= a[0] && dx <= b[0]) {
        float t = suave((dx - a[0]) / (b[0] - a[0]));
        return a[1] + (b[1] - a[1]) * t;
      }
    }
    return 0;
  }

  public static void fundo(Pincel g) {
    for (int i = 0; i < ARVORES_DO_FUNDO.length; i++) {
      Arte.drawAraucaria(g, ARVORES_DO_FUNDO[i][0], ARVORES_DO_FUNDO[i][1], 0x4c5a44, 0.5f, i, 176);
    }
    g.fillStyle(0x3c4a3a, 0.5f);
    g.fillRect(0, 182, W, 8);

    float cx = 700, chao = 210;
    float ini = CUMEADA[0][0], fim = CUMEADA[CUMEADA.length - 1][0];
    g.fillStyle(0x5a6b48, 0.92f);
    g.beginPath();
    g.moveTo(cx + ini, chao);
    for (float dx = ini; dx <= fim; dx += 4) g.lineTo(cx + dx, chao - alturaDoMonte(dx));
    g.lineTo(cx + fim, chao);
    g.closePath();
    g.fillPath();
    // o cume mais claro
    g.fillStyle(0x76835c, 0.7f);
    g.beginPath();
    g.moveTo(cx - 22, chao - alturaDoMonte(-22) + 4);
    for (float dx = -22; dx <= 22; dx += 4) g.lineTo(cx + dx, chao - alturaDoMonte(dx) + 4);
    g.lineTo(22 + cx, chao - alturaDoMonte(22) + 14);
    g.lineTo(cx - 22, chao - alturaDoMonte(-22) + 14);
    g.closePath();
    g.fillPath();

    // o campo, em faixas
    g.fillStyle(0x8a9a5a, 1);
    g.fillRect(0, 214, W, H - 214);
    g.fillStyle(0x7c8c4e, 0.35f);
    for (float x = 0; x < W; x += 40) g.fillRect(x, 214, 20, H - 214);

    // o rio: o passo acumula em double, como no JS, para dar os mesmos pontos
    java.util.List<float[]> rio = new java.util.ArrayList<>();
    for (double t = 0; t <= 1; t += 0.04) {
      rio.add(new float[] {(float) (40 + t * 560), (float) (260 + Math.sin(t * 6.2) * 14 + t * 90)});
    }
    g.lineStyle(14, 0x6f96b0, 0.55f);
    g.beginPath();
    g.moveTo(rio.get(0)[0], rio.get(0)[1]);
    for (int i = 1; i < rio.size(); i++) g.lineTo(rio.get(i)[0], rio.get(i)[1]);
    g.strokePath();
    g.lineStyle(6, 0x8fb9c5, 0.5f);
    g.beginPath();
    g.moveTo(rio.get(0)[0], rio.get(0)[1] - 2);
    for (int i = 1; i < rio.size(); i++) g.lineTo(rio.get(i)[0], rio.get(i)[1] - 2);
    g.strokePath();

    // a trilha até o pé do monte
    g.lineStyle(5, 0x8a744a, 0.55f);
    g.beginPath();
    g.moveTo(120, 300);
    g.lineTo(340, 280);
    g.lineTo(560, 260);
    g.lineTo(cx - 60, chao - 6);
    g.strokePath();
  }

  private static void fila(Pincel g, float x, float y, int n, String kind, float tempo, float escala) {
    Arte.drawFigureRow(g, x, y, n, kind, tempo, escala, Opcoes.de("pose", "rest"));
  }

  public static void gente(Pincel g, String lado, float tempo) {
    if ("colonial".equals(lado)) {
      // padre, Rocha Loures e escolta reunidos — decisão coletiva sobre as parcialidades
      fila(g, 250, 300, 1, "padre", tempo, 1.0f);
      fila(g, 306, 306, 2, "soldado", tempo, 1.0f);
      fila(g, 560, 292, 3, "kaingang", tempo, 0.7f);
    } else if ("kaingang".equals(lado)) {
      // Katui reunindo as parcialidades
      fila(g, 400, 296, 1, "kaingang-arqueiro", tempo, 0.95f);
      fila(g, 470, 300, 3, "kaingang", tempo, 0.85f);
      fila(g, 300, 304, 3, "kaingang", tempo, 0.78f);
    } else {
      // antes de escolher o lado — o mirante vazio, à espera da decisão
      fila(g, 430, 300, 1, "kaingang-arqueiro", tempo, 0.6f);
    }
  }
}
