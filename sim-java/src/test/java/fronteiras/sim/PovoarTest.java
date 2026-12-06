package fronteiras.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * QUEM NASCE ONDE, contra o jogo.
 *
 * <p>{@code povo-inicial.txt} é o povo da cena 06 no instante em que nasce,
 * exportado antes do primeiro quadro pelo {@code tools/espelho-campo.mjs}.
 * Onde o jogo é determinístico — a guarnição inteira, os prédios, os
 * coletores da aldeia — a posição tem de bater no último bit. Onde ele
 * sorteia com Math.random — a coluna do assalto e os civis da aldeia — o
 * arquivo não traz posição, e o teste confere a regra: quantos, de que
 * tipo, escondidos ou não, com que guarda, e se caíram onde a fórmula
 * permite.
 */
class PovoarTest {

  private record Esperado(int id, String lado, String tipo, Double x, Double y, double vida,
                          double guarda, boolean escondida, boolean daAldeia, double chegada) {
  }

  private static List<Esperado> ler() throws IOException {
    List<Esperado> out = new ArrayList<>();
    try (InputStream in = PovoarTest.class.getResourceAsStream("/povo-inicial.txt")) {
      assertNotNull(in, "povo-inicial.txt não está no classpath de teste");
      BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      String linha;
      while ((linha = br.readLine()) != null) {
        if (!linha.startsWith("u ")) {
          continue;
        }
        String[] p = linha.split(" ");
        out.add(new Esperado(Integer.parseInt(p[1]), p[2], p[3],
            "-".equals(p[4]) ? null : Double.parseDouble(p[4]),
            "-".equals(p[5]) ? null : Double.parseDouble(p[5]),
            num(p[6]), num(p[7]), "1".equals(p[8]), "1".equals(p[9]), num(p[10])));
      }
    }
    return out;
  }

  private static double num(String s) {
    return "inf".equals(s) ? Double.POSITIVE_INFINITY : Double.parseDouble(s);
  }

  @Test
  @DisplayName("o núcleo cria o mesmo povo que o jogo, na mesma ordem e nas mesmas posições")
  void mesmoPovo() throws IOException {
    List<Esperado> jogo = ler();
    Batalha b = new Batalha(Config.padrao(1810L));   // alto defensável, médio, colonial
    List<Unidade> nucleo = b.unidades();
    assertEquals(jogo.size(), nucleo.size(), "quantas unidades nascem");

    Terreno t = b.caminho().terreno();
    double fcx = t.fx + t.fw / 2;
    Terreno.Ponto aldeia = t.ponto("aldeia");
    List<String> falhas = new ArrayList<>();
    int exatas = 0, sorteadas = 0;
    for (int i = 0; i < jogo.size(); i++) {
      Esperado e = jogo.get(i);
      Unidade u = nucleo.get(i);
      String quem = "#" + e.id() + " " + e.tipo();
      if (u.id() != e.id()) falhas.add(quem + ": id " + u.id());
      if (!u.lado().chaveJs().equals(e.lado())) falhas.add(quem + ": lado " + u.lado());
      if (!u.tipo().chaveJs().equals(e.tipo())) falhas.add(quem + ": tipo " + u.tipo().chaveJs());
      if (u.vidaMaxima() != e.vida()) falhas.add(quem + ": vida " + u.vidaMaxima() + " (jogo " + e.vida() + ")");
      if (u.guarda() != e.guarda()) falhas.add(quem + ": guarda " + u.guarda() + " (jogo " + e.guarda() + ")");
      if (u.escondida() != e.escondida()) falhas.add(quem + ": escondida " + u.escondida());
      if (u.daAldeia() != e.daAldeia()) falhas.add(quem + ": daAldeia " + u.daAldeia());
      if (u.chegadaMs() != e.chegada()) falhas.add(quem + ": chegada " + u.chegadaMs());
      if (e.x() != null) {
        exatas++;
        if (u.x() != e.x() || u.y() != e.y()) {
          falhas.add(String.format("%s: em (%s, %s), o jogo em (%s, %s)", quem,
              u.x(), u.y(), e.x(), e.y()));
        }
      } else {
        sorteadas++;
        if (e.escondida()) {
          // a coluna do assalto: a oeste do fortim, dentro do mapa
          if (!(u.x() < fcx - 500 && u.x() >= 40 && u.y() >= 40 && u.y() <= Constantes.WORLD_H - 40)) {
            falhas.add(quem + ": coluna do assalto fora do lugar, em (" + u.x() + ", " + u.y() + ")");
          }
        } else {
          // civis: no anel em volta da aldeia que a fórmula permite
          double raio = "aldeia-mulher".equals(e.tipo()) ? 120 : 88;
          double dx = (u.x() - aldeia.x()) / raio, dy = (u.y() - aldeia.y()) / (raio * 0.55);
          double r = Math.hypot(dx, dy);
          if (r < 0.5 - 1e-9 || r > 1.1 + 1e-9) {
            falhas.add(quem + ": fora do anel da aldeia (" + r + ")");
          }
        }
      }
    }
    System.out.printf("PovoarTest: %d unidades, %d em posição exata, %d sorteadas conferidas pela regra%n",
        jogo.size(), exatas, sorteadas);
    assertTrue(falhas.isEmpty(), () -> "o núcleo povoa diferente do jogo:\n  "
        + String.join("\n  ", falhas));
  }

  @Test
  @DisplayName("a coluna do assalto tem o EFETIVO do jogo: 20 de mãos e 15 arqueiros")
  void efetivoDoAssalto() {
    Batalha b = new Batalha(Config.padrao(1810L));
    long maos = b.unidades().stream().filter(u -> u.escondida() && u.tipo() == Tipo.KAINGANG).count();
    long arcos = b.unidades().stream().filter(u -> u.escondida() && u.tipo() == Tipo.KAINGANG_ARQUEIRO).count();
    assertEquals(20, maos, "kaingang de mãos na coluna");
    assertEquals(15, arcos, "arqueiros na coluna");
  }
}
