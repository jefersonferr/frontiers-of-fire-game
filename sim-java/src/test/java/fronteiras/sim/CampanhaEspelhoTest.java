package fronteiras.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A CAMPANHA DO NÚCLEO CONTRA O CAMPANHA.JS.
 *
 * <p>A fixture {@code campanha-estados.txt} é a resposta do campanha.js de
 * verdade (rodado no Node pelo {@code tools/espelho-campanha.mjs}) para cada
 * um dos 128 conjuntos de cenas concluídas, com e sem o primeiro anúncio já
 * visto, e uma sequência de revelar(). O núcleo, com todas as cenas
 * disponíveis, tem de responder igual em tudo.
 */
class CampanhaEspelhoTest {

  private static List<String> linhas() throws IOException {
    List<String> out = new ArrayList<>();
    try (InputStream in = CampanhaEspelhoTest.class.getResourceAsStream("/campanha-estados.txt")) {
      assertNotNull(in, "fixture ausente — rode node tools/espelho-campanha.mjs --exportar");
      BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      String l;
      while ((l = r.readLine()) != null) if (!l.startsWith("#")) out.add(l);
    }
    return out;
  }

  private static String ou(List<String> l) {
    return l.isEmpty() ? "-" : String.join(",", l);
  }

  @Test
  @DisplayName("os 128 conjuntos de cenas: estados, fase corrente, próxima cena, posição, rota e anúncios")
  void estados() throws IOException {
    int conferidos = 0;
    for (String l : linhas()) {
      String[] t = l.split(" ");
      if (!t[0].equals("e")) continue;
      Campanha c = new Campanha();
      c.concluidas.addAll(Campanha.lista(t[1]));
      if (t[2].equals("primeiro")) c.marcarAnunciada(c.anunciosPendentes().get(0).id());
      String onde = "cenas " + t[1] + ", anúncios " + t[2];
      String estados = c.estados().entrySet().stream()
          .map(e -> e.getKey().id() + ":" + e.getValue().chaveJs).collect(Collectors.joining(","));
      assertEquals(t[3], estados, onde + ": estados");
      Campanha.Fase atual = c.atual();
      assertEquals(t[4], atual.id(), onde + ": fase corrente");
      String prox = c.proximaCena(atual.id());
      assertEquals(t[5], prox == null ? "-" : prox, onde + ": próxima cena");
      assertEquals(t[6], c.posicao(), onde + ": posição");
      assertEquals(t[7], ou(c.percorrido()), onde + ": percorrido");
      assertEquals(t[8], ou(c.anunciosPendentes().stream().map(Campanha.Fase::id).toList()),
          onde + ": anúncios pendentes");
      conferidos++;
    }
    assertTrue(conferidos >= 128, "conferidos: " + conferidos);
  }

  @Test
  @DisplayName("revelar devolve só o novo, e o acervo guarda na ordem")
  void acervo() throws IOException {
    Campanha c = new Campanha();
    int n = 0;
    for (String l : linhas()) {
      String[] t = l.split(" ");
      if (!t[0].equals("r")) continue;
      assertEquals(t[2], ou(c.revelar(t[1])), "revelar " + t[1]);
      assertEquals(t[3], ou(c.acervo), "acervo depois de " + t[1]);
      n++;
    }
    assertTrue(n > 0);
  }

  @Test
  @DisplayName("os dados vêm do campanha.js: cinco fases, quatro estações, a rota e os fatos com fonte")
  void dados() {
    assertEquals(5, Campanha.FASES.size());
    assertEquals(4, Campanha.ESTACOES.size());
    assertEquals(3, Campanha.ROTA.size());
    for (Campanha.Fase f : Campanha.FASES) {
      for (String id : f.fatos()) {
        Campanha.Fato fato = Campanha.FATOS.get(id);
        assertNotNull(fato, f.id() + " cita fato inexistente " + id);
        assertFalse(fato.fonte().isBlank(), "fato sem fonte não entra: " + id);
      }
    }
    assertEquals("Coranbang-rê", Campanha.semMarcas("<em>Coranbang-rê</em>"));
  }

  @Test
  @DisplayName("no PC, a fase sem cena portada fica fora desta versão e não trava a fila")
  void soAsCenasDoPc() {
    Campanha c = new Campanha(Set.of("11", "06"));
    Map<Campanha.Fase, Campanha.Estado> e = c.estados();
    assertEquals(Campanha.Estado.ATUAL, e.get(Campanha.porId("F1")));
    assertEquals(Campanha.Estado.A_CONSTRUIR, e.get(Campanha.porId("F2")));
    assertEquals(Campanha.Estado.FORA_DESTA_VERSAO, e.get(Campanha.porId("F3")));
    assertEquals(Campanha.Estado.FORA_DESTA_VERSAO, e.get(Campanha.porId("F4")));
    assertEquals(Campanha.Estado.FUTURA, e.get(Campanha.porId("F5")));
    c.concluidas.add("11");
    assertEquals("F5", c.atual().id(), "depois da Fase 1, a batalha");
    assertEquals("06", c.proximaCena("F5"), "a cena 05 é narrativa: no PC a fase pede só a 06");
    assertEquals("saoFelipe", c.posicao());
    assertEquals(List.of("F1"), c.percorrido());
    c.concluidas.add("06");
    assertEquals(Campanha.Estado.CONCLUIDA, c.estados().get(Campanha.porId("F5")));
    assertEquals("atalaia", c.posicao());
    c.acervo.add("f1.ferro");
    c.reiniciar();
    assertTrue(c.concluidas.isEmpty());
    assertEquals(List.of("f1.ferro"), c.acervo, "o acervo sobrevive ao recomeço");
  }
}
