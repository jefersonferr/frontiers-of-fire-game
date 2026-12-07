package fronteiras.motor;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.Input;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * O MAPA DA CAMPANHA, sem tela: o Enter começa a fase corrente pela cena
 * certa, e o anúncio revela os fatos antes de ser fechado. O progresso vem
 * de -Djogo.concluidas (sem Gdx.app não há preferências).
 */
class TelaMapaTest {

  private final List<String> abertas = new ArrayList<>();

  private TelaMapa mapa(String concluidas, String anunciadas) {
    System.setProperty("jogo.concluidas", concluidas);
    System.setProperty("jogo.anunciadas", anunciadas);
    System.setProperty("jogo.acervo", "-");
    return new TelaMapa(null, abertas::add, () -> { }, () -> { }, () -> { });
  }

  @AfterEach
  void limpar() {
    System.clearProperty("jogo.concluidas");
    System.clearProperty("jogo.anunciadas");
    System.clearProperty("jogo.acervo");
  }

  @Test
  void comecaPelaFase1() {
    TelaMapa m = mapa("-", "-");
    m.keyDown(Input.Keys.ENTER);
    assertEquals(List.of("11"), abertas);
  }

  @Test
  void depoisDaFase1AnunciaERevelaEDepoisVaiABatalha() {
    TelaMapa m = mapa("11", "-");
    // o anúncio está na tela, e o acervo já tem os fatos da Fase 1
    assertTrue(m.c.acervo.containsAll(List.of("f1.degredados", "f1.ferro")));
    m.keyDown(Input.Keys.ENTER);   // fecha o anúncio, não começa nada
    assertTrue(abertas.isEmpty());
    assertTrue(m.c.anunciadas.contains("F1"));
    m.keyDown(Input.Keys.ENTER);
    assertEquals(List.of("01"), abertas, "a Fase 3 começa pela roça da Esperança");
  }

  @Test
  void aOrdemDaCampanhaNoPcEAMesmaDoNavegador() {
    String[][] passos = {{"11,01", "04"}, {"11,01,04", "02"}, {"11,01,04,02", "03"},
        {"11,01,04,02,03", "05"}, {"11,01,04,02,03,05", "06"}};
    for (String[] p : passos) {
      abertas.clear();
      TelaMapa m = mapa(p[0], "F1,F3,F4");
      m.keyDown(Input.Keys.ENTER);
      assertEquals(List.of(p[1]), abertas, "concluídas " + p[0]);
    }
  }

  @Test
  void campanhaInteiraNaoAbreNada() {
    TelaMapa m = mapa("11,01,04,02,03,05,06", "F1,F3,F4,F5");
    m.keyDown(Input.Keys.ENTER);
    assertTrue(abertas.isEmpty(), "tudo concluído: não há fase corrente a começar");
    assertEquals("atalaia", m.c.posicao());
  }
}
