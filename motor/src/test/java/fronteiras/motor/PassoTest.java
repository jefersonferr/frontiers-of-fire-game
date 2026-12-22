package fronteiras.motor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A fase do passo: avança com o chão andado, e parada é parada. */
class PassoTest {

  private static final long MS = 1_000_000L;

  @Test
  void naPrimeiraVezEstaParada() {
    assertTrue(Float.isNaN(new Passo().fase(1, 100, 100, 0)));
  }

  @Test
  void aFaseAvancaComADistanciaAndada() {
    Passo p = new Passo();
    p.fase(1, 0, 0, 0);
    float a = p.fase(1, Passo.CICLO / 4, 0, 16 * MS);   // um quarto do ciclo
    float b = p.fase(1, Passo.CICLO / 2, 0, 32 * MS);   // meio ciclo
    assertEquals(Math.PI / 2, a, 1e-5);
    assertEquals(Math.PI, b, 1e-5);
  }

  @Test
  void quemAndaDobradoBalancaDobrado() {
    Passo lento = new Passo(), rapido = new Passo();
    lento.fase(1, 0, 0, 0);
    rapido.fase(1, 0, 0, 0);
    assertEquals(2 * lento.fase(1, 1, 0, 16 * MS), rapido.fase(1, 2, 0, 16 * MS), 1e-5);
  }

  @Test
  void paraDeAndarDepoisDeUmInstanteSemSeMexer() {
    Passo p = new Passo();
    p.fase(1, 0, 0, 0);
    assertTrue(!Float.isNaN(p.fase(1, 3, 0, 16 * MS)));
    // um quadro sem passo do núcleo não faz a figura piscar para parada…
    assertTrue(!Float.isNaN(p.fase(1, 3, 0, 60 * MS)));
    // …mas 140 ms parada, sim
    assertTrue(Float.isNaN(p.fase(1, 3, 0, 200 * MS)));
  }

  @Test
  void umSaltoNaoEPasso() {
    Passo p = new Passo();
    p.fase(1, 0, 0, 0);
    // nasceu noutro lugar, ou o núcleo o pôs longe: não é caminhada
    assertTrue(Float.isNaN(p.fase(1, 500, 500, 16 * MS)));
  }

  @Test
  void cadaFiguraTemOSeuPasso() {
    Passo p = new Passo();
    p.fase(1, 0, 0, 0);
    p.fase(2, 0, 0, 0);
    p.fase(1, 6, 0, 16 * MS);
    assertTrue(Float.isNaN(p.fase(2, 0, 0, 16 * MS)), "o 2 não se mexeu");
  }
}
