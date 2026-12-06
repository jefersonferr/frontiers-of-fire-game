package fronteiras.sim;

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
 * O MOVIMENTO DO NÚCLEO CONTRA O MOVIMENTO DO JOGO.
 *
 * <p>A fixture {@code trajetorias.txt} foi gravada no jogo real pelo
 * {@code tools/espelho-caminho.mjs}: caminhantes andando com o moveToward
 * da cena 06, passo a passo. Aqui cada cenário é refeito com o
 * {@link Caminho} — mesmo terreno, mesmo passo de tempo, mesma ordem — e a
 * posição é comparada em cada amostra.
 *
 * <p>Inclui os casos em que o jogo NÃO chega: o portão fechado (não há
 * caminho), e dois em que a unidade emperra — contornando o fortim e
 * atravessando a lagoa. O núcleo tem de emperrar no mesmo lugar: corrigir
 * isso é decisão de jogo, e se for tomada, é nos dois.
 */
class CaminhoTest {

  /**
   * Tolerância em pixels de mundo: ZERO. Com o hypot do V8 (Caminho.hypot)
   * e o StrictMath na trigonometria, o núcleo reproduz o jogo bit a bit —
   * medido, erro 0 em todas as amostras. Qualquer diferença, por menor que
   * seja, é uma regra que não foi traduzida igual.
   */
  private static final double TOLERANCIA = 0;

  private record Andante(int id, String kind, double x, double y, double ax, double ay) {
  }

  private record Amostra(int passo, int id, double x, double y) {
  }

  private static final class Cenario {
    String nome;
    boolean portao;
    double base;
    final List<Andante> andantes = new ArrayList<>();
    final List<Amostra> amostras = new ArrayList<>();
  }

  private static double dt;
  private static int passos;

  private static List<Cenario> ler() throws IOException {
    List<Cenario> out = new ArrayList<>();
    try (InputStream in = CaminhoTest.class.getResourceAsStream("/trajetorias.txt")) {
      assertNotNull(in, "trajetorias.txt não está no classpath de teste");
      BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      Cenario c = null;
      String linha;
      while ((linha = br.readLine()) != null) {
        String[] p = linha.trim().split("\\s+");
        if (linha.startsWith("# dt")) {
          dt = Double.parseDouble(p[2]);
          passos = Integer.parseInt(p[4]);
          continue;
        }
        if (linha.startsWith("#") || linha.isBlank()) {
          continue;
        }
        switch (p[0]) {
          case "cenario" -> {
            c = new Cenario();
            c.nome = p[1];
            c.portao = "1".equals(p[2]);
            c.base = Double.parseDouble(p[3]);
            out.add(c);
          }
          case "u" -> c.andantes.add(new Andante(Integer.parseInt(p[1]), p[2],
              Double.parseDouble(p[3]), Double.parseDouble(p[4]),
              Double.parseDouble(p[5]), Double.parseDouble(p[6])));
          case "p" -> c.amostras.add(new Amostra(Integer.parseInt(p[1]), Integer.parseInt(p[2]),
              Double.parseDouble(p[3]), Double.parseDouble(p[4])));
          default -> throw new IOException("linha inesperada: " + linha);
        }
      }
    }
    return out;
  }

  @Test
  @DisplayName("o núcleo anda passo a passo como o jogo, em todos os cenários gravados")
  void trajetorias() throws IOException {
    List<Cenario> cenarios = ler();
    assertTrue(cenarios.size() >= 9, "a fixture tem " + cenarios.size() + " cenários");
    List<String> falhas = new ArrayList<>();
    StringBuilder resumo = new StringBuilder();

    for (Cenario c : cenarios) {
      Terreno terreno = Terreno.daBatalha();
      Caminho caminho = new Caminho(terreno);
      caminho.portaoAberto(c.portao);
      Map<Integer, Unidade> porId = new LinkedHashMap<>();
      Map<Integer, double[]> alvo = new LinkedHashMap<>();
      List<Unidade> grupo = new ArrayList<>();
      for (Andante a : c.andantes) {
        Unidade u = new Unidade(a.id(), Lado.COLONIAL, Tipo.porChaveJs(a.kind()), a.x(), a.y());
        grupo.add(u);
        porId.put(a.id(), u);
        alvo.put(a.id(), new double[] {a.ax(), a.ay()});
      }
      // as amostras por passo, para comparar na hora
      Map<Integer, List<Amostra>> porPasso = new LinkedHashMap<>();
      for (Amostra s : c.amostras) {
        porPasso.computeIfAbsent(s.passo(), k -> new ArrayList<>()).add(s);
      }

      double maior = 0;
      int primeiroDesvio = -1;
      double el = c.base;
      for (int k = 1; k <= passos; k++) {
        el += dt;
        for (Unidade u : grupo) {
          double[] a = alvo.get(u.id());
          caminho.moveToward(u, a[0], a[1], dt, el);
        }
        if (grupo.size() > 1) {
          caminho.separarUnidades(grupo);
        }
        List<Amostra> aqui = porPasso.get(k);
        if (aqui == null) {
          continue;
        }
        for (Amostra s : aqui) {
          Unidade u = porId.get(s.id());
          double erro = Math.hypot(u.x() - s.x(), u.y() - s.y());
          if (erro > maior) {
            maior = erro;
          }
          if (erro > TOLERANCIA && primeiroDesvio < 0) {
            primeiroDesvio = k;
            falhas.add(String.format("%s: no passo %d a unidade %d está em (%.4f, %.4f), "
                + "o jogo em (%.4f, %.4f)", c.nome, k, s.id(), u.x(), u.y(), s.x(), s.y()));
          }
        }
      }
      resumo.append(String.format("  %-22s erro máximo %.3g px%n", c.nome, maior));
    }
    System.out.print("CaminhoTest:\n" + resumo);
    assertTrue(falhas.isEmpty(), () -> "o núcleo anda diferente do jogo:\n  "
        + String.join("\n  ", falhas) + "\n" + resumo);
  }
}
