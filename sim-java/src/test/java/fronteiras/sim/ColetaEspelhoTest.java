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
 * A COLETA DO NÚCLEO CONTRA A COLETA DO JOGO.
 *
 * <p>A fixture {@code coleta.txt} foi gravada no jogo real pelo
 * {@code tools/espelho-coleta.mjs}: grupos de coletores isolados trabalhando
 * 60 s com o stepUnit e o separarUnidades da cena 06. Aqui cada cenário é
 * refeito com o {@link Batalha#passoSoColeta} e comparado amostra a amostra:
 * posição, carga, frente escolhida, e o estoque no fim.
 *
 * <p>Os cenários cobrem a regra inteira: a aldeia colhendo sozinha, com e
 * sem comida (a urgência puxa para o que falta); os trabalhadores da
 * máquina com o portão aberto, fechado, e fechando no meio (quem fica fora
 * com carga espera junto ao portão); sem comida; começando junto às frentes
 * da aldeia (o custo de trabalhar no quintal dos outros); e os
 * trabalhadores do jogador, que sem ordem esperam no portão e não colhem.
 *
 * <p>Provado por mutação: mudar a penalidade do outro lado, o custo de
 * frente ocupada, a urgência, o ponto de espera fora do portão ou a regra
 * de alcance faz este teste falhar.
 */
class ColetaEspelhoTest {

  /**
   * Tolerância em pixels de mundo: ZERO. Com o hypot do V8 (Caminho.hypot)
   * e o StrictMath na trigonometria, o núcleo reproduz o jogo bit a bit —
   * medido, erro 0 em todas as amostras. Qualquer diferença, por menor que
   * seja, é uma regra que não foi traduzida igual.
   */
  private static final double TOLERANCIA = 0;

  private record Coletor(int id, String kind, String team, double x, double y, boolean daAldeia) {
  }

  private record Amostra(int passo, int id, double x, double y, double carga, int frente) {
  }

  private static final class Cenario {
    String nome;
    String ladoJogador;
    boolean portao;
    double[] estoque;
    double[] fim;
    /** Passo em que o portão fecha no meio do cenário, ou -1. */
    int fechaEm = -1;
    final List<Coletor> coletores = new ArrayList<>();
    final List<Amostra> amostras = new ArrayList<>();
  }

  private static double dt;
  private static int passos;

  private static double[] numeros(String[] p) {
    double[] v = new double[p.length - 1];
    for (int i = 1; i < p.length; i++) v[i - 1] = Double.parseDouble(p[i]);
    return v;
  }

  private static List<Cenario> ler() throws IOException {
    List<Cenario> out = new ArrayList<>();
    try (InputStream in = ColetaEspelhoTest.class.getResourceAsStream("/coleta.txt")) {
      assertNotNull(in, "coleta.txt não está no classpath de teste");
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
        if (linha.startsWith("#") || linha.isBlank()) continue;
        switch (p[0]) {
          case "cenario" -> {
            c = new Cenario();
            c.nome = p[1];
            c.ladoJogador = p[2];
            c.portao = "1".equals(p[3]);
            out.add(c);
          }
          case "estoque" -> c.estoque = numeros(p);
          case "fim" -> c.fim = numeros(p);
          case "evento" -> c.fechaEm = Integer.parseInt(p[1]);
          case "u" -> c.coletores.add(new Coletor(Integer.parseInt(p[1]), p[2], p[3],
              Double.parseDouble(p[4]), Double.parseDouble(p[5]), "1".equals(p[6])));
          case "p" -> c.amostras.add(new Amostra(Integer.parseInt(p[1]), Integer.parseInt(p[2]),
              Double.parseDouble(p[3]), Double.parseDouble(p[4]),
              Double.parseDouble(p[5]), Integer.parseInt(p[6])));
          default -> throw new IOException("linha inesperada: " + linha);
        }
      }
    }
    return out;
  }

  private static Lado lado(String chave) {
    for (Lado l : Lado.values()) if (l.chaveJs().equals(chave)) return l;
    throw new IllegalArgumentException(chave);
  }

  @Test
  @DisplayName("o núcleo coleta como o jogo, amostra a amostra, em todos os cenários gravados")
  void coleta() throws IOException {
    List<Cenario> cenarios = ler();
    assertTrue(cenarios.size() >= 4, "a fixture tem " + cenarios.size() + " cenários");
    List<String> falhas = new ArrayList<>();
    StringBuilder resumo = new StringBuilder();

    for (Cenario c : cenarios) {
      Config p = Config.padrao(1);
      Config cfg = new Config(p.terreno(), lado(c.ladoJogador), p.dificuldade(), 1);
      Batalha b = Batalha.vazia(cfg);
      b.abrirPortao(c.portao);
      b.despensa(Lado.COLONIAL).definir(c.estoque[0], c.estoque[1]);
      b.despensa(Lado.KAINGANG).definir(c.estoque[2], c.estoque[3]);
      Map<Integer, Unidade> porId = new LinkedHashMap<>();
      for (Coletor k : c.coletores) {
        Unidade u = new Unidade(k.id(), lado(k.team()), Tipo.porChaveJs(k.kind()), k.x(), k.y());
        if (k.daAldeia()) u.marcarDaAldeia();
        b.acrescentar(u);
        porId.put(k.id(), u);
      }
      Map<Integer, List<Amostra>> porPasso = new LinkedHashMap<>();
      for (Amostra s : c.amostras) porPasso.computeIfAbsent(s.passo(), x -> new ArrayList<>()).add(s);

      double maior = 0;
      String primeiro = null;
      for (int k = 1; k <= passos; k++) {
        if (k == c.fechaEm) b.abrirPortao(false);
        b.passoSoColeta(dt);
        List<Amostra> aqui = porPasso.get(k);
        if (aqui == null) continue;
        for (Amostra s : aqui) {
          Unidade u = porId.get(s.id());
          double erro = Math.hypot(u.x() - s.x(), u.y() - s.y());
          maior = Math.max(maior, erro);
          boolean difere = erro > TOLERANCIA || Math.abs(u.carga() - s.carga()) > 1e-9
              || u.frenteId() != s.frente();
          if (difere && primeiro == null) {
            primeiro = String.format("passo %d, unidade %d: núcleo (%.9f, %.9f) carga %.0f frente %d;"
                + " jogo (%.9f, %.9f) carga %.0f frente %d", k, s.id(), u.x(), u.y(), u.carga(),
                u.frenteId(), s.x(), s.y(), s.carga(), s.frente());
          }
        }
      }
      double[] fim = {
        b.despensa(Lado.COLONIAL).alimento(), b.despensa(Lado.COLONIAL).madeira(),
        b.despensa(Lado.KAINGANG).alimento(), b.despensa(Lado.KAINGANG).madeira()
      };
      for (int i = 0; i < 4; i++) {
        if (Math.abs(fim[i] - c.fim[i]) > 1e-6 && primeiro == null) {
          primeiro = String.format("estoque %d no fim: núcleo %.3f, jogo %.3f", i, fim[i], c.fim[i]);
        }
      }
      resumo.append(String.format("  %-24s %2d coletores, maior erro %.2e px%n",
          c.nome, c.coletores.size(), maior));
      if (primeiro != null) falhas.add(c.nome + ": " + primeiro);
    }
    System.out.print(resumo);
    assertTrue(falhas.isEmpty(), "o núcleo coleta diferente do jogo:\n  " + String.join("\n  ", falhas));
  }
}
