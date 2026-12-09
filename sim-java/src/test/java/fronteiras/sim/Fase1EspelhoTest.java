package fronteiras.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A FASE 1 DO NÚCLEO CONTRA A FASE 1 DO JOGO.
 *
 * <p>A fixture {@code fase1.txt} foi gravada pelo {@code tools/espelho-fase1.mjs}
 * andando o passo da cena 11 quadro a quadro, com um robô encomendando as
 * obras e, numa das partidas, um roteiro de ordens do jogador. Aqui o mundo
 * é conferido no instante zero (frentes, mato, a rua de Curitiba, os
 * lugares das obras, a névoa) e cada partida é refeita com
 * {@link Fase1#passo}: estoques, estrada, acampamento, deserções, frentes,
 * névoa, canteiros, tecnologias, carros e cada pessoa, em cada amostra.
 * Tolerância zero.
 */
class Fase1EspelhoTest {

  private static final List<String> LINHAS = new ArrayList<>();

  @BeforeAll
  static void ler() throws IOException {
    try (InputStream in = Fase1EspelhoTest.class.getResourceAsStream("/fase1.txt")) {
      assertNotNull(in, "fixture fase1.txt ausente — rode node tools/espelho-fase1.mjs --exportar");
      BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      String l;
      while ((l = r.readLine()) != null) if (!l.startsWith("#")) LINHAS.add(l);
    }
  }

  // ------------------------------------------------- comparar como o JS escreve

  private static boolean numero(String s) {
    return !s.isEmpty() && (Character.isDigit(s.charAt(0)) || s.charAt(0) == '-' && s.length() > 1);
  }

  /** Compara token a token; números pelo valor exato, o resto pelo texto. */
  private static void igual(String esperado, String obtido, String onde) {
    String[] a = esperado.split("[ ,:]"), b = obtido.split("[ ,:]");
    if (a.length != b.length) fail(onde + "\n  jogo:   " + esperado + "\n  núcleo: " + obtido);
    for (int i = 0; i < a.length; i++) {
      boolean ok = numero(a[i]) && numero(b[i])
          ? Double.parseDouble(a[i]) == Double.parseDouble(b[i])
          : a[i].equals(b[i]);
      if (!ok) {
        fail(onde + " (campo " + i + ": jogo " + a[i] + ", núcleo " + b[i] + ")\n  jogo:   "
            + esperado + "\n  núcleo: " + obtido);
      }
    }
  }

  private static String n(double v) {
    return Double.toString(v);
  }

  private static String geral(Fase1 f, int k) {
    String feitas = Fase1.OBRAS.stream().map(Fase1.Obra::id).filter(f.feitas::contains)
        .collect(Collectors.joining(","));
    String cant = f.canteiros.stream().map(c -> c.id + ":" + n(c.feito)).collect(Collectors.joining(","));
    double resta = 0;
    for (Fase1.Frente fr : f.frentes) resta += fr.resta;
    String carros = f.carros.stream().map(c -> n(c.x) + ":" + n(c.y)).collect(Collectors.joining(","));
    String tecs = String.join(",", new TreeSet<>(f.tecnologias));
    return "a " + k + " " + n(f.elapsed) + " " + n(f.madeira) + " " + n(f.alimento) + " " + n(f.ferro)
        + " " + n(f.estradaAte) + " " + n(f.acampamento.x) + " " + f.desertaram + " "
        + (f.marchaInicial ? 1 : 0) + " " + (f.descobriuBotelho ? 1 : 0) + " " + (f.fome ? 1 : 0)
        + " " + n(resta) + " " + f.quantasExploradas() + " " + (feitas.isEmpty() ? "-" : feitas)
        + " " + (cant.isEmpty() ? "-" : cant) + " " + (tecs.isEmpty() ? "-" : tecs) + " " + carros;
  }

  private static String pessoa(int k, Fase1.Pessoa u) {
    return "p " + k + " " + u.id + " " + n(u.x) + " " + n(u.y) + " " + n(u.carga) + " " + n(u.cd)
        + " " + (u.viva ? 1 : 0) + " " + u.frente + " " + (u.naEstrada ? 1 : 0) + " " + n(u.revolta)
        + " " + (u.obra == null ? "-" : u.obra) + " "
        + (u.explorarAte == null ? "- -" : n(u.explorarAte.x) + " " + n(u.explorarAte.y));
  }

  // ------------------------------------------------------------------ o mundo

  @Test
  @DisplayName("o mundo nasce como o do jogo: frentes, mato, a vila, os lugares e a névoa")
  void mundo() {
    Fase1 f = new Fase1();
    int ifr = 0, im = 0, ic = 0;
    for (String l : LINHAS) {
      String[] t = l.split(" ");
      switch (t[0]) {
        case "mundo" -> igual(l, "mundo " + n(f.vila.x) + " " + n(f.vila.y) + " " + n(f.eixoY) + " "
            + n(f.estradaAte) + " " + n(f.sitio.x) + " " + n(f.sitio.y) + " " + n(f.acampamento.x)
            + " " + n(f.botelho.x) + " " + n(f.botelho.y), "mundo");
        case "frente" -> {
          Fase1.Frente fr = f.frentes.get(ifr++);
          igual(l, "frente " + fr.id + " " + fr.tipo() + " " + n(fr.x) + " " + n(fr.y) + " "
              + n(fr.resta) + " " + fr.variante, "frente " + fr.id);
        }
        case "mato" -> {
          Fase1.Mato m = f.mato.get(im++);
          igual(l, "mato " + n(m.x()) + " " + n(m.y()) + " " + m.tipo() + " " + n(m.h()) + " "
              + m.variante(), "mato " + (im - 1));
        }
        case "casa" -> {
          Fase1.Casa c = f.vilaCasas.get(ic++);
          igual(l, "casa " + n(c.x()) + " " + n(c.y()) + " " + (c.igreja() ? 1 : 0) + " "
              + c.variante(), "casa " + (ic - 1));
        }
        case "lugar" -> {
          Fase1.Ponto p = f.lugarDaObra.get(t[1]);
          igual(l, "lugar " + t[1] + " " + n(p.x) + " " + n(p.y), "lugar " + t[1]);
        }
        case "exploradas" -> {
          Set<String> jogo = new HashSet<>(Arrays.asList(t).subList(1, t.length));
          Set<String> nucleo = new HashSet<>();
          for (int i = -20; i < 60; i++) {
            for (int j = -20; j < 30; j++) if (f.exploradaCelula(i, j)) nucleo.add(i + "," + j);
          }
          assertEquals(f.quantasExploradas(), nucleo.size(), "células fora da janela conferida");
          assertEquals(new TreeSet<>(jogo), new TreeSet<>(nucleo), "névoa no instante zero");
        }
        default -> { }
      }
    }
    assertEquals(f.frentes.size(), ifr, "quantas frentes");
    assertEquals(f.mato.size(), im, "quantas árvores");
    assertEquals(f.vilaCasas.size(), ic, "quantas casas");
    assertTrue(ifr > 0 && im > 0, "a fixture tem o mundo");
  }

  // --------------------------------------------------------------- as partidas

  @Test
  @DisplayName("cada partida anda como no jogo, amostra por amostra, até o desfecho")
  void partidas() {
    int partidas = 0, amostras = 0;
    for (int i = 0; i < LINHAS.size(); i++) {
      if (!LINHAS.get(i).startsWith("partida ")) continue;
      String[] cab = LINHAS.get(i).split(" ");
      String nome = cab[1];
      double dt = Double.parseDouble(cab[2]);
      Set<String> tecs = cab[4].equals("-") ? Set.of() : new LinkedHashSet<>(Arrays.asList(cab[4].split(",")));
      boolean robo = cab[5].equals("1"), tec = cab[6].equals("1");
      Fase1 f = new Fase1(tecs, cab.length > 7 ? Long.parseLong(cab[7]) : 1);
      f.intensidade = Fase1.Intensidade.values()[Integer.parseInt(cab[3])];

      // o que a partida gravou, por passo
      Map<Integer, List<String>> porPasso = new HashMap<>();
      String fim = null;
      int j = i + 1;
      for (; j < LINHAS.size() && !LINHAS.get(j).startsWith("partida "); j++) {
        String l = LINHAS.get(j);
        if (l.startsWith("fim ")) { fim = l; continue; }
        String[] t = l.split(" ");
        if (t[0].equals("a") || t[0].equals("p") || t[0].equals("ordem")) {
          porPasso.computeIfAbsent(Integer.parseInt(t[1]), x -> new ArrayList<>()).add(l);
        }
      }
      assertNotNull(fim, nome + ": sem linha de fim");
      String[] tf = fim.split(" ");
      int ultimo = Integer.parseInt(tf[1]);

      conferir(f, 0, porPasso.get(0), nome);
      int k = 0;
      while (f.resultado == null && k < ultimo) {
        k++;
        f.passo(dt);
        if (f.resultado != null) break;
        if (robo) for (Fase1.Obra o : Fase1.OBRAS) f.construir(o);
        if (tec) for (Fase1.Tecnologia t : Fase1.TECNOLOGIAS) f.conquistar(t);
        List<String> doPasso = porPasso.get(k);
        if (doPasso != null) {
          for (String l : doPasso) if (l.startsWith("ordem ")) ordenar(f, l);
          conferir(f, k, doPasso, nome);
          amostras++;
        }
      }
      assertEquals(ultimo, k, nome + ": o passo em que acabou");
      assertEquals(tf[2], f.resultado == null ? "-" : f.resultado, nome + ": desfecho");
      assertEquals(Double.parseDouble(tf[3]), f.elapsed, nome + ": tempo no fim");
      conferir(f, k, porPasso.get(k), nome);
      partidas++;
      i = j - 1;
    }
    assertTrue(partidas >= 5, "a fixture tem as cinco partidas");
    assertTrue(amostras > 1000, "amostras conferidas: " + amostras);
  }

  /** A ordem do roteiro, com o alvo que o jogo resolveu. */
  private static void ordenar(Fase1 f, String l) {
    String[] t = l.split(" ");
    String armado = t[2].equals("-") ? null : t[2];
    double x = Double.parseDouble(t[3]), y = Double.parseDouble(t[4]);
    int frente = Integer.parseInt(t[5]);
    Fase1.Canteiro c = t[6].equals("-") ? null : f.canteiroDe(t[6]);
    Set<Integer> ids = new HashSet<>();
    for (String s : t[7].split(",")) ids.add(Integer.parseInt(s));
    // a seleção do jogo: todos() filtrado, na ordem de todos()
    List<Fase1.Pessoa> escolhidos = new ArrayList<>();
    for (Fase1.Pessoa u : f.todos()) if (u.viva && ids.contains(u.id)) escolhidos.add(u);
    f.ordenar(x, y, frente < 0 ? null : f.frentePorId(frente), c, escolhidos, armado);
  }

  private static void conferir(Fase1 f, int k, List<String> esperado, String nome) {
    if (esperado == null) return;
    for (String l : esperado) {
      if (l.startsWith("a ")) {
        igual(l, geral(f, k), nome + " passo " + k + " (geral)");
      } else if (l.startsWith("p ")) {
        int id = Integer.parseInt(l.split(" ")[2]);
        igual(l, pessoa(k, f.pessoaPorId(id)), nome + " passo " + k + " pessoa " + id);
      }
    }
  }
}
