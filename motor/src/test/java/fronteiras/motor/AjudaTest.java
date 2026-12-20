package fronteiras.motor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * A TELA DE AJUDA: o texto é o do jogo, nos dois idiomas, e a conversão do
 * HTML dele para o que a libGDX desenha não perde nada. (O desenho e o
 * atalho F1 são do jar: conferidos por foto e pelo CI, que roda sob Xvfb.)
 */
class AjudaTest {

  private String antes;

  @BeforeEach
  void guardar() {
    antes = System.getProperty("jogo.idioma");
  }

  @AfterEach
  void devolver() {
    if (antes == null) System.clearProperty("jogo.idioma");
    else System.setProperty("jogo.idioma", antes);
    Idioma.esquecer();
  }

  private static String limpa(String h) {
    return h.replaceAll("\\s+", " ").trim();
  }

  private static JsonValue ingles() throws IOException {
    try (var in = AjudaTest.class.getResourceAsStream("/ajuda-en.json")) {
      return new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
    }
  }

  @Test
  void oTextoEmInglesEOQueOJogoMostra() throws IOException {
    System.setProperty("jogo.idioma", "en");
    Idioma.esquecer();
    JsonValue web = ingles();
    for (Ajuda.Tela t : Ajuda.Tela.values()) {
      assertEquals(web.getString(t.chave), limpa(Ajuda.html(t)), t + ": o inglês do PC difere do que o jogo mostra");
    }
  }

  @Test
  void oTextoEmPortuguesEOOriginal() {
    System.setProperty("jogo.idioma", "pt");
    Idioma.esquecer();
    String b = Ajuda.html(Ajuda.Tela.BATALHA), f = Ajuda.html(Ajuda.Tela.FASE1);
    assertTrue(b.startsWith("Clique numa unidade sua"), b.substring(0, 40));
    assertTrue(f.startsWith("<strong>Clique numa pessoa</strong>"), f.substring(0, 40));
    assertNotEquals(b, f);
  }

  @Test
  void oHtmlViraMarcasSemPerderTexto() {
    assertEquals("a [#e0bb6f]Ctrl+clique[] soma", Ajuda.paraMarcas("a <strong>Ctrl+clique</strong> soma"));
    assertEquals("um\ndois", Ajuda.paraMarcas("um<br>dois"));
    assertEquals("[[x] & <y>", Ajuda.paraMarcas("[x] &amp; &lt;y&gt;"), "só o [ abre marca na libGDX: é ele que se escapa");
    // nada do texto do jogo some: tirando as marcas, sobram as mesmas palavras
    for (Ajuda.Tela t : Ajuda.Tela.values()) {
      String marcas = Ajuda.paraMarcas(Ajuda.html(t));
      assertTrue(marcas.length() > 800, t + ": " + marcas.length());
      assertTrue(!marcas.contains("<") && !marcas.contains("&amp;"), t + ": sobrou marcação");
      assertEquals(Ajuda.html(t).replaceAll("<[^>]+>", "").replace("&amp;", "&").trim().length(),
          marcas.replaceAll("\\[#e0bb6f]|\\[]", "").replace("[[", "[").length(), t + ": perdeu ou ganhou letras");
    }
  }
}
