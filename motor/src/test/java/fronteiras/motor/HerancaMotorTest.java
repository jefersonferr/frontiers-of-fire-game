package fronteiras.motor;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.Input;
import fronteiras.sim.Heranca;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * A HERANÇA, do lado do motor: jogar as cenas narrativas no PC grava os
 * mesmos números que o registrarEscolha da web grava, e com eles a batalha
 * chega à mesma herança que o jogo calculou — conferido contra a fixture
 * do {@code tools/espelho-heranca.mjs} (que o núcleo confere no
 * {@code HerancaEspelhoTest}).
 */
class HerancaMotorTest {

  private static final String[] CENAS = {"01", "02", "03", "04", "05"};

  @AfterEach
  void limpar() {
    for (String c : CENAS) System.clearProperty("jogo.escolha." + c);
  }

  /** Os perfis da fixture: escolhas por cena e a linha "heranca" do jogo. */
  private static Map<String, Object[]> fixture() throws IOException {
    Map<String, Object[]> out = new LinkedHashMap<>();
    Object[] atual = null;
    for (String l : Files.readAllLines(Path.of("../sim-java/src/test/resources/heranca.txt"), StandardCharsets.UTF_8)) {
      String[] p = l.split(" ");
      switch (p[0]) {
        case "perfil" -> out.put(p[1], atual = new Object[] {new LinkedHashMap<String, Map<String, Double>>(), null});
        case "escolha" -> {
          Map<String, Double> d = new LinkedHashMap<>();
          for (int i = 2; i + 1 < p.length; i += 2) d.put(p[i], Double.parseDouble(p[i + 1]));
          @SuppressWarnings("unchecked")
          Map<String, Map<String, Double>> e = (Map<String, Map<String, Double>>) atual[0];
          e.put(p[1], d);
        }
        case "heranca" -> atual[1] = p;
        default -> { }
      }
    }
    return out;
  }

  /** Joga a escolha {@code n} (1..3) de uma cena, na leitura dada, e devolve o que ela grava. */
  private static Map<String, Double> jogar(String cena, String leitura, int n) {
    TelaNarrativa t = new TelaNarrativa(null, Roteiro.porId(cena), () -> { });
    if (cena.equals("05")) t.escolherLado(leitura);
    else if (leitura != null && !leitura.equals(t.lado)) t.keyDown(Input.Keys.TAB);
    t.keyDown(Input.Keys.NUM_1 + n - 1);
    assertEquals(n - 1, t.escolha, cena + ": escolha");
    return t.numerosDaEscolha();
  }

  @Test
  void jogarAsCenasGravaOsNumerosDaWebEAHerancaBate() throws IOException {
    Map<String, Object[]> fx = fixture();
    // os mesmos caminhos do ESCOLHAS do tools/espelho-comum.mjs
    Map<String, List<Object[]>> perfis = Map.of(
        "alta", List.of(new Object[] {"01", null, 1}, new Object[] {"02", null, 1},
            new Object[] {"03", "colonial", 1}, new Object[] {"04", "kaingang", 3}, new Object[] {"05", "colonial", 1}),
        "baixa", List.of(new Object[] {"01", null, 2}, new Object[] {"02", null, 2},
            new Object[] {"03", "kaingang", 2}, new Object[] {"04", "kaingang", 2}, new Object[] {"05", "colonial", 2}),
        "forca-baixa", List.<Object[]>of(new Object[] {"03", "colonial", 2}),
        "kaingang-alta", List.of(new Object[] {"03", "colonial", 1}, new Object[] {"05", "kaingang", 2}));
    for (var pf : perfis.entrySet()) {
      Map<String, Map<String, Double>> gravado = new LinkedHashMap<>();
      for (Object[] j : pf.getValue()) {
        Map<String, Double> nums = jogar((String) j[0], (String) j[1], (Integer) j[2]);
        // ida e volta pelo que fica nas preferências
        String s = Progresso.codificar("x", (String) j[1], nums);
        gravado.put((String) j[0], Progresso.decodificar(s).numeros());
      }
      Object[] f = fx.get(pf.getKey());
      assertEquals(f[0], gravado, pf.getKey() + ": os números gravados diferem dos da web");
      Heranca h = Heranca.de(gravado);
      String[] e = (String[]) f[1];
      assertEquals(Double.parseDouble(e[5]), h.guarda(), pf.getKey() + ": guarda");
      assertEquals(Double.parseDouble(e[9]), h.forcaAtaque(), pf.getKey() + ": força");
      assertEquals(Double.parseDouble(e[2]), h.alimentoInicial(), pf.getKey() + ": paiol");
    }
  }

  @Test
  void aBatalhaLeAsEscolhasGravadas() {
    assertFalse(Heranca.de(Progresso.escolhas()).jogou(), "sem partida, a herança é a neutra");
    System.setProperty("jogo.escolha.01", "agora||suprimento=78.0;tensao=62.0;dias=55.0");
    System.setProperty("jogo.escolha.02", "exibir||confianca=30.0;informacao=78.0");
    Heranca h = Heranca.de(Progresso.escolhas());
    assertTrue(h.jogou());
    assertEquals(312, h.alimentoInicial());
    assertEquals(1.1400000000000001, h.visao());
    // uma escolha gravada antes dos números (formato id|lado) vale como 50
    System.setProperty("jogo.escolha.01", "agora|");
    assertEquals(200, Heranca.de(Progresso.escolhas()).alimentoInicial());
  }

  @Test
  void oMenuDizOQueAPartidaDeixou() {
    System.setProperty("jogo.escolha.01", "agora||suprimento=78;tensao=62;dias=55");
    System.setProperty("jogo.escolha.02", "exibir||confianca=30;informacao=78");
    System.setProperty("jogo.escolha.03", "impor|colonial|autoridade=78;atrito=62");
    List<String> l = Menu.linhasDaHeranca(Heranca.de(Progresso.escolhas()));
    assertEquals(List.of(
        "312 de alimento já no paiol, do milho salvo na Decisão 1",
        "210 de madeira em estoque, pelo suprimento da Decisão 5",
        "17 sementes guardadas da mesma roça — dá para 4 talhões",
        "Tropa tensa: a guarnição persegue mais longe do posto",
        "A vigia sabe de onde vem: enxerga mais longe da torre",
        "O assalto vem mais cedo",
        "Milicianos e trabalhadores aguentam mais",
        "O assalto vem 3% maior"), l);
    assertEquals(7, Menu.linhasDaHeranca(Heranca.NEUTRA).size(), "a força neutra não aparece");
    // as faixas do cmp: acima de 58 é alto, abaixo de 42 é baixo, e 42 e 58 ainda são o comum
    for (double[] c : new double[][] {{58, 0}, {42, 0}, {58.5, 1}, {41.5, -1}, {55, 0}}) {
      Heranca h = new Heranca(50, c[0], 50, 50, 50, 50, 50, 50, true);
      String esperado = c[1] > 0 ? "Tropa tensa: a guarnição persegue mais longe do posto"
          : c[1] < 0 ? "Tropa calma: a guarnição segura a linha da muralha" : "Tropa em tensão comum";
      assertEquals(esperado, Menu.linhasDaHeranca(h).get(3), "tensão " + c[0]);
    }
  }
}
