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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A HERANÇA DAS CENAS NARRATIVAS, contra o jogo.
 *
 * <p>{@code heranca.txt} foi gravado pelo {@code tools/espelho-heranca.mjs}:
 * a cena 06 aberta com as escolhas das cinco cenas já na partida, o que o
 * {@code heranca()} do jogo calculou e o povo no instante em que nasce. Aqui
 * o núcleo lê as mesmas escolhas ({@link Heranca#de}), tem de chegar aos
 * mesmos números, campo a campo, e povoar igual: exato onde o jogo é
 * determinístico (a guarnição, com a vida pela firmeza e a guarda pela
 * tensão; os prédios; os coletores), e pela regra onde ele sorteia — a
 * coluna do assalto, do tamanho que a força do ataque dá, e cada atacante
 * com o avanço na faixa da sua onda vezes o atraso.
 */
class HerancaEspelhoTest {

  private record Perfil(String nome, Lado lado, Config.Dificuldade dificuldade,
                        Map<String, Map<String, Double>> escolhas, String[] heranca, List<String[]> povo) {
  }

  private static List<Perfil> ler() throws IOException {
    List<Perfil> out = new ArrayList<>();
    try (InputStream in = HerancaEspelhoTest.class.getResourceAsStream("/heranca.txt")) {
      assertNotNull(in, "heranca.txt ausente — rode node tools/espelho-heranca.mjs --exportar");
      BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      String l;
      String nome = null;
      Lado lado = null;
      Config.Dificuldade dif = null;
      Map<String, Map<String, Double>> escolhas = null;
      String[] her = null;
      List<String[]> povo = null;
      while ((l = r.readLine()) != null) {
        if (l.startsWith("#")) continue;
        String[] p = l.split(" ");
        switch (p[0]) {
          case "perfil" -> {
            if (nome != null) out.add(new Perfil(nome, lado, dif, escolhas, her, povo));
            nome = p[1];
            lado = p[2].equals("kaingang") ? Lado.KAINGANG : Lado.COLONIAL;
            dif = Config.Dificuldade.valueOf(p[3].toUpperCase());
            escolhas = new LinkedHashMap<>();
            povo = new ArrayList<>();
          }
          case "escolha" -> {
            Map<String, Double> d = new LinkedHashMap<>();
            for (int i = 2; i + 1 < p.length; i += 2) d.put(p[i], Double.parseDouble(p[i + 1]));
            escolhas.put(p[1], d);
          }
          case "heranca" -> her = p;
          case "u" -> povo.add(p);
          default -> { }
        }
      }
      if (nome != null) out.add(new Perfil(nome, lado, dif, escolhas, her, povo));
    }
    return out;
  }

  private static double num(String s) {
    return "inf".equals(s) ? Double.POSITIVE_INFINITY : Double.parseDouble(s);
  }

  @Test
  @DisplayName("o heranca() do núcleo dá os mesmos números que o do jogo, campo a campo")
  void numeros() throws IOException {
    List<Perfil> ps = ler();
    assertTrue(ps.size() >= 5, "perfis: " + ps.size());
    for (Perfil pf : ps) {
      Heranca h = Heranca.de(pf.escolhas());
      String[] e = pf.heranca();
      String n = pf.nome() + ": ";
      assertEquals("1".equals(e[1]), h.jogou(), n + "jogou");
      assertEquals(num(e[2]), h.alimentoInicial(), n + "alimento inicial");
      assertEquals(num(e[3]), h.madeiraInicial(), n + "madeira inicial");
      assertEquals(num(e[4]), h.sementesIniciais(), n + "sementes iniciais");
      assertEquals(num(e[5]), h.guarda(), n + "guarda");
      assertEquals(num(e[6]), h.visao(), n + "visão");
      assertEquals(num(e[7]), h.atraso(), n + "atraso");
      assertEquals(num(e[8]), h.firmeza(), n + "firmeza");
      assertEquals(num(e[9]), h.forcaAtaque(), n + "força do ataque");
      assertEquals(num(e[10]), h.autoridade(), n + "autoridade");
    }
  }

  @Test
  @DisplayName("com a herança, o núcleo povoa como o jogo — e a despensa começa com o que ela trouxe")
  void povoar() throws IOException {
    List<String> falhas = new ArrayList<>();
    for (Perfil pf : ler()) {
      Heranca h = Heranca.de(pf.escolhas());
      Batalha b = new Batalha(new Config(Config.Terreno.ALTO_DEFENSAVEL, pf.lado(), pf.dificuldade(), 1810L)
          .comHeranca(h));
      assertEquals(h.alimentoInicial(), b.despensa(Lado.COLONIAL).alimento(), pf.nome() + ": paiol");
      assertEquals(h.madeiraInicial(), b.despensa(Lado.COLONIAL).madeira(), pf.nome() + ": lenha");
      assertEquals(h.sementesIniciais(), b.despensa(Lado.COLONIAL).sementes(), pf.nome() + ": sementes");
      List<Unidade> nucleo = b.unidades();
      List<String[]> jogo = pf.povo();
      if (jogo.size() != nucleo.size()) {
        falhas.add(pf.nome() + ": " + nucleo.size() + " unidades, o jogo " + jogo.size());
        continue;
      }
      double atraso = h.atraso();
      for (int i = 0; i < jogo.size(); i++) {
        String[] e = jogo.get(i);
        Unidade u = nucleo.get(i);
        String quem = pf.nome() + " #" + e[1] + " " + e[3];
        if (u.id() != Integer.parseInt(e[1])) falhas.add(quem + ": id " + u.id());
        if (!u.tipo().chaveJs().equals(e[3])) falhas.add(quem + ": tipo " + u.tipo().chaveJs());
        if (!u.lado().chaveJs().equals(e[2])) falhas.add(quem + ": lado " + u.lado());
        if (u.vidaMaxima() != num(e[6])) falhas.add(quem + ": vida " + u.vidaMaxima() + " (jogo " + e[6] + ")");
        if (u.guarda() != num(e[7])) falhas.add(quem + ": guarda " + u.guarda() + " (jogo " + e[7] + ")");
        if (u.escondida() != "1".equals(e[8])) falhas.add(quem + ": escondida " + u.escondida());
        if (u.chegadaMs() != num(e[10])) falhas.add(quem + ": chegada " + u.chegadaMs() + " (jogo " + e[10] + ")");
        if (!e[4].equals("-")) {
          if (u.x() != num(e[4]) || u.y() != num(e[5])) {
            falhas.add(quem + ": em (" + u.x() + ", " + u.y() + "), o jogo em (" + e[4] + ", " + e[5] + ")");
          }
        }
        // o avanço sorteado: na faixa da onda, vezes o atraso — dos dois lados
        // jogando de Kaingang, a coluna é do jogador: nasce sem avanço (0), lá e cá
        if ("1".equals(e[8]) && !e[12].equals("-") && pf.lado() == Lado.COLONIAL) {
          String g = e[12];
          double base = g.equals("isca") ? 30000 : 48000 + Integer.parseInt(g.substring(4)) * 24000;
          double lo = base * atraso, hi = (base + 6000) * atraso;
          double av = num(e[11]);
          if (av < lo || av > hi) falhas.add(quem + ": o JOGO fora da faixa? " + av + " em " + g);
          if (!g.equals(u.grupo())) falhas.add(quem + ": grupo " + u.grupo() + " (jogo " + g + ")");
          if (u.avanco < lo || u.avanco > hi) {
            falhas.add(quem + ": avanço " + u.avanco + " fora de [" + lo + ", " + hi + "] (" + g + ")");
          }
        } else if ("1".equals(e[8]) && num(e[11]) != u.avanco) {
          falhas.add(quem + ": avanço " + u.avanco + " (jogo " + e[11] + ")");
        }
      }
    }
    assertTrue(falhas.isEmpty(), () -> "o núcleo herda diferente do jogo:\n  " + String.join("\n  ", falhas));
  }
}
