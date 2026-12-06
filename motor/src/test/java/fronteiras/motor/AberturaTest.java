package fronteiras.motor;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.Input;
import org.junit.jupiter.api.Test;

/** O relógio da abertura, sem tela: troca de prancha, teclas e o fim. */
class AberturaTest {

  private static Abertura nova(int[] terminou) {
    Abertura a = new Abertura(null, () -> terminou[0]++);
    a.comecar();
    return a;
  }

  @Test
  void avancaSozinhaNoTempoDeCadaPrancha() {
    int[] fim = {0};
    Abertura a = nova(fim);
    assertEquals(0, a.atual());
    a.atualizar(7990);
    assertEquals(0, a.atual(), "a primeira dura 8 s");
    a.atualizar(20);
    assertEquals(1, a.atual());
    // um salto grande anda em passos: cai na prancha certa
    a.atualizar(11000 + 10500);
    assertEquals(3, a.atual());
  }

  @Test
  void teclasNavegamEEscFecha() {
    int[] fim = {0};
    Abertura a = nova(fim);
    a.keyDown(Input.Keys.RIGHT);
    a.keyDown(Input.Keys.SPACE);
    assertEquals(2, a.atual());
    a.keyDown(Input.Keys.LEFT);
    assertEquals(1, a.atual());
    a.keyDown(Input.Keys.LEFT);
    a.keyDown(Input.Keys.LEFT);
    assertEquals(0, a.atual(), "não volta antes da primeira");
    a.keyDown(Input.Keys.ESCAPE);
    assertTrue(a.ativa(), "ainda saindo, em fade");
    a.atualizar(399);
    assertEquals(0, fim[0]);
    a.atualizar(2);
    assertFalse(a.ativa());
    assertEquals(1, fim[0], "avisa o jogo uma vez só");
    a.atualizar(1000);
    assertEquals(1, fim[0]);
  }

  @Test
  void terminaDepoisDaUltimaPrancha() {
    int[] fim = {0};
    Abertura a = nova(fim);
    a.atualizar(8000 + 11000 + 10500 + 11000 * 3 + 11500 + 11000 * 2 + 9500 + 400 + 50);
    assertFalse(a.ativa());
    assertEquals(1, fim[0]);
  }
}
