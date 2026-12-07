package fronteiras.motor;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.utils.JsonValue;
import org.junit.jupiter.api.Test;

/**
 * A DECISÃO 6, sem tela: o texto é o que o tools/textos-cenas.mjs tirou da
 * cena, o lado trava, as decisões mexem nos medidores como no jogo, e
 * recomeçar volta ao começo.
 */
class TelaCena05Test {

  private final int[] saiu = {0};

  private TelaCena05 nova() {
    return new TelaCena05(null, () -> saiu[0]++);
  }

  @Test
  void oTextoVeioDaCena() {
    TelaCena05 c = nova();
    c.escolherLado("colonial");
    JsonValue l = c.lado();
    assertEquals(3, l.get("choices").size, "três decisões de cada lado");
    assertEquals("armar", l.get("choices").get(0).getString("id"));
    assertTrue(l.getString("revealText").contains("Chagas Lima"));
    c.escolherLado("kaingang");
    assertEquals("aliancakaingang", c.lado().get("choices").get(1).getString("id"));
  }

  @Test
  void teclasEscolhemOLadoEDepoisADecisao() {
    TelaCena05 c = nova();
    c.keyDown(Input.Keys.NUM_2);
    assertEquals("kaingang", c.lado);
    assertEquals(-1, c.escolha);
    c.keyDown(Input.Keys.NUM_3);
    assertEquals(2, c.escolha, "a retirada");
    c.keyDown(Input.Keys.NUM_1);
    assertEquals(2, c.escolha, "decidida, as teclas não trocam a decisão");
    c.keyDown(Input.Keys.ENTER);
    assertEquals(1, saiu[0], "Enter no resultado volta ao mapa");
  }

  @Test
  void tentarOutraEMesmoLadoERecomecarEsquece() {
    TelaCena05 c = nova();
    c.escolherLado("colonial");
    c.decidir(0);
    c.tentarOutra();
    assertEquals("colonial", c.lado, "o lado continua travado");
    assertEquals(-1, c.escolha);
    c.recomecar();
    assertNull(c.lado);
  }

  @Test
  void oHtmlViraTexto() {
    assertEquals("a\n\nb & c", TelaCena05.plano("a<br><br><em>b</em> &amp; c"));
  }
}
