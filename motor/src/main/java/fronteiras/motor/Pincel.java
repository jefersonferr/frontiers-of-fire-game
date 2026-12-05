package fronteiras.motor;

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
 * no meio do quadro força um flush por troca. Linha fina continua linha
 * fina, e as juntas ganham um círculo quando a espessura justifica.
 */
public final class Pincel {

  private final ShapeRenderer sr;
  private final EarClippingTriangulator triangulador = new EarClippingTriangulator();
  private final FloatArray caminho = new FloatArray(512);
  private final Matrix4 guardado = new Matrix4();
  private boolean fechado;

  /** cor de preenchimento */
  private float pr, pg, pb, pa = 1f;
  /** cor e espessura de traço */
  private float tr, tg, tb, ta = 1f, tw = 1f;

  public Pincel(ShapeRenderer sr) {
    this.sr = sr;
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

  public Pincel strokePath() {
    int n = caminho.size / 2;
    if (n >= 2) {
      sr.setColor(tr, tg, tb, ta);
      for (int i = 0; i < n - 1; i++) {
        segmento(i, i + 1);
      }
      if (fechado && n > 2) {
        segmento(n - 1, 0);
      }
    }
    return this;
  }

  private void segmento(int i, int j) {
    float x1 = caminho.get(i * 2), y1 = caminho.get(i * 2 + 1);
    float x2 = caminho.get(j * 2), y2 = caminho.get(j * 2 + 1);
    if (x1 == x2 && y1 == y2) {
      return;
    }
    sr.rectLine(x1, y1, x2, y2, tw);
    // Junta redonda. Abaixo de ~1,5 px o círculo não aparece e só custa
    // triângulos, então fica de fora.
    if (tw > 1.5f) {
      sr.circle(x1, y1, tw / 2f, 8);
      sr.circle(x2, y2, tw / 2f, 8);
    }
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

  /** Phaser mede a elipse pelo centro e pelos diâmetros; a libGDX pelo canto. */
  public Pincel fillEllipse(float x, float y, float w, float h) {
    sr.setColor(pr, pg, pb, pa);
    sr.ellipse(x - w / 2f, y - h / 2f, w, h, segmentos(Math.max(w, h) / 2f));
    return this;
  }

  public Pincel strokeEllipse(float x, float y, float w, float h) {
    int n = segmentos(Math.max(w, h) / 2f);
    beginPath();
    for (int i = 0; i < n; i++) {
      double t = i * 2 * Math.PI / n;
      moveTo(x + (float) Math.cos(t) * w / 2f, y + (float) Math.sin(t) * h / 2f);
    }
    return closePath().strokePath();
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

  /** Mais segmentos quanto maior o raio: um tronco de 2 px não precisa de 32 lados. */
  private static int segmentos(float raio) {
    return Math.min(48, Math.max(8, (int) (raio * 0.9f)));
  }

  // ------------------------------------------------------------ transform

  public Pincel save() {
    guardado.set(sr.getTransformMatrix());
    return this;
  }

  public Pincel restore() {
    sr.setTransformMatrix(guardado);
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
