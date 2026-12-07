package fronteiras.motor;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.utils.JsonValue;
import fronteiras.sim.Config;
import fronteiras.sim.Lado;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * AS CENAS NARRATIVAS, sem tela: o texto é o que o tools/textos-cenas.mjs
 * tirou de cada cena, os dois modos se comportam como na web, e o que foi
 * decidido chega à batalha como o state.configBatalha.
 */
class TelaNarrativaTest {

  private final int[] saiu = {0};

  private TelaNarrativa nova(String id) {
    return new TelaNarrativa(null, Roteiro.porId(id), () -> saiu[0]++);
  }

  @AfterEach
  void limpar() {
    System.clearProperty("jogo.escolha.04");
    System.clearProperty("jogo.escolha.05");
  }

  @Test
  void decisao6OLadoTrava() {
    TelaNarrativa c = nova("05");
    assertNull(c.lado, "a Decisão 6 começa pela escolha do lado");
    c.keyDown(Input.Keys.NUM_2);
    assertEquals("kaingang", c.lado);
    c.keyDown(Input.Keys.TAB);
    assertEquals("kaingang", c.lado, "o lado não se troca: Tab não faz nada");
    c.keyDown(Input.Keys.NUM_3);
    assertEquals(2, c.escolha);
    c.recomecar();
    assertNull(c.lado);
    c.escolherLado("colonial");
    JsonValue l = c.lado();
    assertEquals("armar", l.get("choices").get(0).getString("id"));
    assertTrue(l.getString("revealText").contains("Chagas Lima"));
  }

  @Test
  void decisoes4e5AbremNaLeituraColonialETrocamComTab() {
    for (String id : new String[] {"03", "04"}) {
      TelaNarrativa c = nova(id);
      assertEquals("colonial", c.lado, id + ": abre na colonial, como o setLens do fim do script");
      c.keyDown(Input.Keys.NUM_1);
      assertEquals(0, c.escolha);
      c.keyDown(Input.Keys.TAB);
      assertEquals("kaingang", c.lado, id + ": Tab troca a leitura");
      assertEquals(-1, c.escolha, id + ": trocar de leitura volta às escolhas");
      assertEquals(3, c.lado().get("choices").size);
    }
  }

  @Test
  void oTextoDeCadaCenaVeioDela() {
    TelaNarrativa c3 = nova("03");
    assertEquals("impor", c3.lado().get("choices").get(0).getString("id"));
    TelaNarrativa c4 = nova("04");
    assertEquals("alto_defensavel", c4.lado().get("choices").get(1).get("outcome").getString("terrenoChave"));
  }

  @Test
  void aBatalhaHerdaOTerrenoDaDecisao5EOLadoDaDecisao6() {
    assertNull(Menu.terrenoHerdado());
    System.setProperty("jogo.escolha.04", "alto|colonial");
    assertEquals(Config.Terreno.ALTO_DEFENSAVEL, Menu.terrenoHerdado());
    System.setProperty("jogo.escolha.04", "caminho|kaingang");
    assertNull(Menu.terrenoHerdado(), "a leitura Kaingang não vira terreno, como no configBatalha");
    System.setProperty("jogo.escolha.05", "retirada|kaingang");
    assertEquals(Lado.KAINGANG, Menu.ladoHerdado());
  }

  @Test
  void oHtmlViraTexto() {
    assertEquals("a\n\nb & c", TelaNarrativa.plano("a<br><br><em>b</em> &amp; c"));
  }
}
