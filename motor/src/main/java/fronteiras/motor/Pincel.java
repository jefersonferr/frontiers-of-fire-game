package fronteiras.motor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.EarClippingTriangulator;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.ShortArray;

/**
 * PINCEL — a mesma API que o Phaser.Graphics oferecia, sobre a libGDX.
 *
 * Esta classe existe por um motivo medido: as 33 funções de desenho do
 * src/shared/art.js fazem 1.165 chamadas ao objeto de gráficos do Phaser,
 * e usam só 19 métodos distintos. Dez deles respondem por 96% das
 * chamadas. Reproduzir esses 19 aqui transforma a tradução do art.js —
 * 2.292 linhas, a maior peça do port — num trabalho linha a linha, em vez
 * de uma reescrita. É a diferença entre semanas e meses.
 *
 * A REGRA QUE SUSTENTA ISSO: nenhuma coordenada do art.js é convertida.
 * O Phaser cresce Y para baixo e a libGDX para cima, o que normalmente
 * obrigaria a mexer em cada um dos milhares de pontos. Em vez disso a
 * câmera é montada invertida (ver Sonda), e o eixo passa a crescer para
 * baixo também. O desenho original vale como está.
 *
 * Tudo roda num único begin(Filled): o traço não usa ShapeType.Line, e sim
 * retângulos orientados (rectLine), porque alternar o tipo do ShapeRenderer
 * no meio do quadro força um flush por troca.
 *
 * O TRAÇO IMITA O CANVAS, que é onde o Phaser desenhava: ponta reta (butt)
 * e junta em quina (miter) com limite 10, caindo para chanfro acima disso.
 * A primeira versão punha um círculo de 8 lados em cada junta — parecia
 * mais caprichado e era errado: os galhos da araucária saíam com calombos
 * octogonais nas forquilhas, que o espelho mostrou ampliado.
 *
 * E O TRAÇO TRANSLÚCIDO É PINTADO COMO UMA FORMA SÓ, como no canvas. Um
 * traço é um conjunto de retângulos e cunhas que se sobrepõem nas juntas;
 * opaco, tanto faz, mas com alfa a sobreposição acumula — no brilho do
 * riacho (alfa 0,5) cada curva ganhava um quadrado mais claro, 0,75 em vez
 * de 0,5. O canvas pinta a UNIÃO da forma. Aqui isso sai do stencil: cada
 * traço translúcido recebe um número, e só pinta onde o stencil ainda não
 * tem esse número. O primeiro triângulo a cobrir um pixel pinta e marca;
 * os que vêm depois no mesmo traço passam reto.
 */
public final class Pincel {

  private final ShapeRenderer sr;
  private final EarClippingTriangulator triangulador = new EarClippingTriangulator();
  private final FloatArray caminho = new FloatArray(512);
  /**
   * PILHA, como a do canvas. A primeira versão guardava um nível só, e
   * isso bastou até o lobo andar para a direita dentro do Mundo: o Mundo
   * faz save() para deslocar a câmera, o lobo faz o seu save() para se
   * espelhar — e sobrescrevia o do Mundo. O restore() final devolvia a
   * matriz já deslocada, o deslocamento se somava a cada quadro, e em um
   * segundo o mundo inteiro tinha saído da tela. Tela preta, sem erro.
   */
  private final java.util.ArrayDeque<Matrix4> pilha = new java.util.ArrayDeque<>();
  private boolean fechado;
  /** Número do traço translúcido corrente no stencil; ver novoQuadro. */
  private int marca = 1;

  /** cor de preenchimento */
  private float pr, pg, pb, pa = 1f;
  /** cor e espessura de traço */
  private float tr, tg, tb, ta = 1f, tw = 1f;

  public Pincel(ShapeRenderer sr) {
    this.sr = sr;
  }

  /**
   * Chamado a cada quadro, logo depois de Tela.comecar(), que zera o
   * stencil. Os traços translúcidos voltam a contar do 1.
   */
  public void novoQuadro() {
    marca = 1;
    // save() sem restore() deixa a transformação de um quadro vazar para o
    // seguinte. Melhor parar aqui, com o nome do problema, do que desenhar
    // o jogo fora da tela sem dizer nada.
    if (!pilha.isEmpty()) {
      int n = pilha.size();
      pilha.clear();
      throw new IllegalStateException("Pincel: " + n + " save() sem restore() no quadro anterior");
    }
  }

  // ---------------------------------------------------------------- cores

  public Pincel fillStyle(int rgb) {
    return fillStyle(rgb, 1f);
  }

  public Pincel fillStyle(int rgb, float alfa) {
    pr = ((rgb >> 16) & 0xff) / 255f;
    pg = ((rgb >> 8) & 0xff) / 255f;
    pb = (rgb & 0xff) / 255f;
    pa = alfa;
    return this;
  }

  /** Despacha o que está no lote, antes de outro desenhista (um SpriteBatch) pintar por cima. */
  public Pincel flush() {
    sr.flush();
    return this;
  }

  public Pincel lineStyle(float largura, int rgb) {
    return lineStyle(largura, rgb, 1f);
  }

  public Pincel lineStyle(float largura, int rgb, float alfa) {
    tw = Math.max(largura, 0.35f);
    tr = ((rgb >> 16) & 0xff) / 255f;
    tg = ((rgb >> 8) & 0xff) / 255f;
    tb = (rgb & 0xff) / 255f;
    ta = alfa;
    return this;
  }

  // -------------------------------------------------------------- caminho

  public Pincel beginPath() {
    caminho.clear();
    fechado = false;
    return this;
  }

  public Pincel moveTo(float x, float y) {
    caminho.add(x);
    caminho.add(y);
    return this;
  }

  public Pincel lineTo(float x, float y) {
    caminho.add(x);
    caminho.add(y);
    return this;
  }

  public Pincel closePath() {
    fechado = true;
    return this;
  }

  /**
   * Preenche o caminho. A libGDX não tem preenchimento de polígono, e as
   * formas do art.js são côncavas com frequência (o arco da porta da
   * capela, a chama da fogueira), então o caminho é triangulado por
   * orelhas e sai como triângulos. Um polígono de n pontos custa n-2
   * triângulos, o que é o mesmo que o Phaser fazia por baixo.
   */
  public Pincel fillPath() {
    if (caminho.size >= 6) {
      sr.setColor(pr, pg, pb, pa);
      if (convexo()) {
        // um polígono convexo parte-se em leque, de graça; a triangulação por
        // orelhas é O(n²) e era o grosso do custo do desenho em Java (a
        // elipse de 32 lados, as copas, os telhados). A região coberta é a
        // mesma: as duas triangulações a particionam, sem sobrepor nem deixar
        // fresta, então o pixel não muda (o espelho confere).
        int n = caminho.size / 2;
        float x0 = caminho.get(0), y0 = caminho.get(1);
        for (int i = 1; i + 1 < n; i++) {
          sr.triangle(x0, y0, caminho.get(i * 2), caminho.get(i * 2 + 1),
                      caminho.get(i * 2 + 2), caminho.get(i * 2 + 3));
        }
        return this;
      }
      ShortArray indices = triangulador.computeTriangles(caminho);
      for (int i = 0; i + 2 < indices.size; i += 3) {
        int a = indices.get(i) * 2, b = indices.get(i + 1) * 2, c = indices.get(i + 2) * 2;
        sr.triangle(caminho.get(a), caminho.get(a + 1),
                    caminho.get(b), caminho.get(b + 1),
                    caminho.get(c), caminho.get(c + 1));
      }
    }
    return this;
  }

  /**
   * O caminho é um polígono convexo simples? Todas as curvas para o mesmo
   * lado, e o contorno sobe e desce uma vez só em cada eixo — o que deixa de
   * fora o pentagrama (todas as curvas para o mesmo lado, mas se cruza) e
   * qualquer coisa côncava. Pontos repetidos e colineares não contam.
   */
  private boolean convexo() {
    int n = caminho.size / 2;
    if (n < 3) return false;
    int sinal = 0, viradasX = 0, viradasY = 0, ultimoX = 0, ultimoY = 0, primeiroX = 0, primeiroY = 0;
    for (int i = 0; i < n; i++) {
      int j = (i + 1) % n, k = (i + 2) % n;
      float ax = caminho.get(j * 2) - caminho.get(i * 2), ay = caminho.get(j * 2 + 1) - caminho.get(i * 2 + 1);
      float bx = caminho.get(k * 2) - caminho.get(j * 2), by = caminho.get(k * 2 + 1) - caminho.get(j * 2 + 1);
      double cruz = (double) ax * by - (double) ay * bx;
      if (cruz != 0) {
        int sg = cruz > 0 ? 1 : -1;
        if (sinal == 0) sinal = sg;
        else if (sg != sinal) return false;
      }
      int sx = ax > 0 ? 1 : ax < 0 ? -1 : 0, sy = ay > 0 ? 1 : ay < 0 ? -1 : 0;
      if (sx != 0) {
        if (ultimoX == 0) primeiroX = sx;
        else if (sx != ultimoX) viradasX++;
        ultimoX = sx;
      }
      if (sy != 0) {
        if (ultimoY == 0) primeiroY = sy;
        else if (sy != ultimoY) viradasY++;
        ultimoY = sy;
      }
    }
    // fechando o laço, a última direção em cada eixo encontra a primeira
    if (ultimoX != 0 && primeiroX != 0 && ultimoX != primeiroX) viradasX++;
    if (ultimoY != 0 && primeiroY != 0 && ultimoY != primeiroY) viradasY++;
    return sinal != 0 && viradasX <= 2 && viradasY <= 2;
  }

  public Pincel strokePath() {
    int n = caminho.size / 2;
    // Só traço com junta pode se sobrepor a si mesmo; um segmento só com
    // ponta reta é um retângulo, e opaco a sobreposição não aparece.
    boolean exclusivo = ta < 1f && n >= 3;
    if (exclusivo) {
      comecarExclusivo();
    }
    if (n >= 2) {
      sr.setColor(tr, tg, tb, ta);
      for (int i = 0; i < n - 1; i++) {
        segmento(i, i + 1);
      }
      for (int i = 1; i < n - 1; i++) {
        junta(i - 1, i, i + 1);
      }
      if (fechado && n > 2) {
        segmento(n - 1, 0);
        junta(n - 2, n - 1, 0);
        junta(n - 1, 0, 1);
      }
    }
    if (exclusivo) {
      terminarExclusivo();
    }
    return this;
  }

  private void comecarExclusivo() {
    sr.flush();
    Gdx.gl.glEnable(GL20.GL_STENCIL_TEST);
    Gdx.gl.glStencilMask(0xff);
    Gdx.gl.glStencilFunc(GL20.GL_NOTEQUAL, marca, 0xff);
    Gdx.gl.glStencilOp(GL20.GL_KEEP, GL20.GL_KEEP, GL20.GL_REPLACE);
  }

  private void terminarExclusivo() {
    sr.flush();
    Gdx.gl.glDisable(GL20.GL_STENCIL_TEST);
    // O stencil tem 8 bits. Esgotados os números, zera e recomeça — a
    // limpeza acontece uma vez a cada 255 traços, não a cada traço.
    if (++marca > 255) {
      Gdx.gl.glClearStencil(0);
      Gdx.gl.glClear(GL20.GL_STENCIL_BUFFER_BIT);
      marca = 1;
    }
  }

  private void segmento(int i, int j) {
    float x1 = caminho.get(i * 2), y1 = caminho.get(i * 2 + 1);
    float x2 = caminho.get(j * 2), y2 = caminho.get(j * 2 + 1);
    if (x1 != x2 || y1 != y2) {
      sr.rectLine(x1, y1, x2, y2, tw);
    }
  }

  /** Limite de quina do canvas: acima disso a junta vira chanfro. */
  private static final float LIMITE_QUINA = 10f;

  /**
   * Preenche a quina externa entre dois segmentos, como o canvas faz com
   * lineJoin = 'miter'. Do lado de dentro os retângulos já se sobrepõem;
   * do lado de fora fica uma cunha vazia, e é ela que entra aqui.
   */
  private void junta(int a, int b, int c) {
    float bx = caminho.get(b * 2), by = caminho.get(b * 2 + 1);
    float d1x = bx - caminho.get(a * 2), d1y = by - caminho.get(a * 2 + 1);
    float d2x = caminho.get(c * 2) - bx, d2y = caminho.get(c * 2 + 1) - by;
    float l1 = (float) Math.hypot(d1x, d1y), l2 = (float) Math.hypot(d2x, d2y);
    if (l1 < 1e-4f || l2 < 1e-4f) {
      return;
    }
    d1x /= l1;
    d1y /= l1;
    d2x /= l2;
    d2y /= l2;
    float cruz = d1x * d2y - d1y * d2x;
    if (Math.abs(cruz) < 1e-5f) {
      return;   // colineares: não há quina
    }
    float hw = tw / 2f;
    // o lado de fora é o oposto ao da curva
    float lado = cruz > 0 ? -1f : 1f;
    float n1x = -d1y * lado, n1y = d1x * lado;
    float n2x = -d2y * lado, n2y = d2x * lado;
    float ax = bx + n1x * hw, ay = by + n1y * hw;
    float cx = bx + n2x * hw, cy = by + n2y * hw;
    float mx = n1x + n2x, my = n1y + n2y;
    float ml = (float) Math.hypot(mx, my);
    if (ml < 1e-5f) {
      return;
    }
    mx /= ml;
    my /= ml;
    float cosMeio = mx * n1x + my * n1y;
    float razao = cosMeio > 1e-5f ? 1f / cosMeio : Float.MAX_VALUE;
    if (razao > LIMITE_QUINA) {
      sr.triangle(bx, by, ax, ay, cx, cy);   // chanfro
      return;
    }
    float px = bx + mx * hw * razao, py = by + my * hw * razao;
    sr.triangle(bx, by, ax, ay, px, py);
    sr.triangle(bx, by, px, py, cx, cy);
  }

  // --------------------------------------------------------------- formas

  public Pincel fillRect(float x, float y, float w, float h) {
    sr.setColor(pr, pg, pb, pa);
    sr.rect(x, y, w, h);
    return this;
  }

  public Pincel strokeRect(float x, float y, float w, float h) {
    return beginPath().moveTo(x, y).lineTo(x + w, y)
        .lineTo(x + w, y + h).lineTo(x, y + h).closePath().strokePath();
  }

  public Pincel fillCircle(float x, float y, float raio) {
    sr.setColor(pr, pg, pb, pa);
    sr.circle(x, y, raio, segmentos(raio));
    return this;
  }

  /**
   * A ELIPSE DO PHASER NÃO É ELIPSE: é um polígono de 32 pontos. Está no
   * código do Phaser 3.70 — fillEllipse e strokeEllipse fazem
   * `new Ellipse(...).getPoints(32)` e preenchem os pontos. Só o círculo é
   * arco de verdade (fillCircle chama arc, que vira ctx.arc). O desenho do
   * jogo foi afinado em cima do 32-ágono, então é ele que vai aqui; numa
   * lagoa de 320 px a flecha de cada lado passa de meio pixel.
   */
  private static final int LADOS_ELIPSE = 32;

  public Pincel fillEllipse(float x, float y, float w, float h) {
    pontosElipse(x, y, w, h);
    return closePath().fillPath();
  }

  public Pincel strokeEllipse(float x, float y, float w, float h) {
    pontosElipse(x, y, w, h);
    return closePath().strokePath();
  }

  /** Ellipse.getPoints do Phaser: ângulo i/n·2π, a partir da direita. */
  private void pontosElipse(float x, float y, float w, float h) {
    beginPath();
    for (int i = 0; i < LADOS_ELIPSE; i++) {
      lineTo(x + (float) (w / 2.0 * COS_ELIPSE[i]), y + (float) (h / 2.0 * SIN_ELIPSE[i]));
    }
  }

  /** Os senos e cossenos dos 32 ângulos, calculados uma vez, pela mesma expressão de antes. */
  private static final double[] COS_ELIPSE = new double[LADOS_ELIPSE], SIN_ELIPSE = new double[LADOS_ELIPSE];

  static {
    for (int i = 0; i < LADOS_ELIPSE; i++) {
      double a = (double) i / LADOS_ELIPSE * 2 * Math.PI;
      COS_ELIPSE[i] = Math.cos(a);
      SIN_ELIPSE[i] = Math.sin(a);
    }
  }

  public Pincel fillTriangle(float x1, float y1, float x2, float y2, float x3, float y3) {
    sr.setColor(pr, pg, pb, pa);
    sr.triangle(x1, y1, x2, y2, x3, y3);
    return this;
  }

  /** Arco amostrado dentro do caminho, como o Phaser faz. Ângulos em radianos. */
  public Pincel arc(float x, float y, float raio, float de, float ate) {
    int n = Math.max(6, segmentos(raio) / 2);
    for (int i = 0; i <= n; i++) {
      float t = de + (ate - de) * i / n;
      lineTo(x + (float) Math.cos(t) * raio, y + (float) Math.sin(t) * raio);
    }
    return this;
  }

  /**
   * Um segmento a cada ~2,5 px de perímetro. O canvas desenha o arco exato;
   * com a regra antiga (0,9 por px de raio) um tufo de 10 px de raio saía
   * eneagonal, e lado reto em contorno de tufo é visível.
   */
  private static int segmentos(float raio) {
    return Math.min(128, Math.max(12, (int) Math.ceil(2 * Math.PI * raio / 2.5)));
  }

  // ------------------------------------------------------------ transform

  public Pincel save() {
    pilha.push(sr.getTransformMatrix().cpy());
    return this;
  }

  public Pincel restore() {
    if (pilha.isEmpty()) {
      throw new IllegalStateException("Pincel: restore() sem save()");
    }
    sr.setTransformMatrix(pilha.pop());
    return this;
  }

  public Pincel translateCanvas(float x, float y) {
    Matrix4 m = sr.getTransformMatrix().cpy().translate(x, y, 0);
    sr.setTransformMatrix(m);
    return this;
  }

  public Pincel scaleCanvas(float sx, float sy) {
    Matrix4 m = sr.getTransformMatrix().cpy().scale(sx, sy, 1f);
    sr.setTransformMatrix(m);
    return this;
  }
}
