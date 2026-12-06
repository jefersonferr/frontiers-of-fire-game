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
 * O COMBATE DO NÚCLEO CONTRA O COMBATE DO JOGO.
 *
 * <p>A fixture {@code combate.txt} foi gravada no jogo real pelo
 * {@code tools/espelho-combate.mjs}: grupos de combate isolados, com a arma
 * de cada um tirada de uma unidade do jogo, lutando com o stepUnit e o
 * separarUnidades da cena 06. Aqui cada cenário é refeito com o
 * {@link Batalha#stepUnit} e comparado amostra a amostra: posição, vida,
 * viva ou morta, alvo marcado, e a vida de cada trecho da paliçada.
 *
 * <p>Cenários: o assalto à face oeste com o portão fechado (arco por cima
 * da cerca, mão barrada que derruba trecho até abrir brecha, guarnição na
 * guarda, torre); o mesmo com o portão aberto; dragões contra mão no campo;
 * canhão com munição contada; espera, resposta ao tiro e ordens; o atacante
 * travado que vai cortar a cerca; e a aldeia que larga o serviço para se
 * defender.
 *
 * <p>Tolerância zero, como a coleta e o caminho.
 *
 * <p>Provado por mutação: cobertura da paliçada, corpo a corpo, SEM_ACERTAR,
 * REACAO_EXTRA, dano do arco e da mão na muralha, ponto de tiro, munição do
 * canhão, "junto à cerca", chegada ao destino, revide e a guarda dentro do
 * mover — cada uma reprova no cenário que a exercita. Passam duas, e é o
 * limite honesto da fixture: REACAO_TEMPO (nenhum cenário tem pausa de
 * 5 a 7 s entre golpes) e o teto de 0,8 da redução, que é inerte no jogo
 * inteiro — 0,28 do melhor terreno + 0,42 da cerca dá 0,70.
 */
class CombateEspelhoTest {

  private record Lutador(int id, String kind, String team, double x, double y, double hp,
      double maxHp, double atk, double range, double speed, double cooldown, double guarda,
      boolean aldeia, boolean espera, boolean ordenado, int alvo, double dx, double dy, int tiros,
      double px, double py) {
  }

  private record Amostra(int passo, int id, double x, double y, double hp, boolean viva, int alvo) {
  }

  private static final class Cenario {
    String nome;
    boolean portao;
    int passos;
    double bonus;
    final List<Lutador> gente = new ArrayList<>();
    final List<Amostra> amostras = new ArrayList<>();
    final Map<Integer, double[]> muralha = new LinkedHashMap<>();
  }

  private static double dt;

  private static double num(String s) {
    return switch (s) {
      case "inf" -> Double.POSITIVE_INFINITY;
      case "nan" -> Double.NaN;
      default -> Double.parseDouble(s);
    };
  }

  private static List<Cenario> ler() throws IOException {
    List<Cenario> out = new ArrayList<>();
    try (InputStream in = CombateEspelhoTest.class.getResourceAsStream("/combate.txt")) {
      assertNotNull(in, "combate.txt não está no classpath de teste");
      BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      Cenario c = null;
      String linha;
      while ((linha = br.readLine()) != null) {
        String[] p = linha.trim().split("\\s+");
        if (linha.startsWith("# dt")) {
          dt = Double.parseDouble(p[2]);
          continue;
        }
        if (linha.startsWith("#") || linha.isBlank()) continue;
        switch (p[0]) {
          case "cenario" -> {
            c = new Cenario();
            c.nome = p[1];
            c.portao = "1".equals(p[2]);
            c.passos = Integer.parseInt(p[3]);
            c.bonus = num(p[4]);
            out.add(c);
          }
          case "u" -> c.gente.add(new Lutador(Integer.parseInt(p[1]), p[2], p[3], num(p[4]),
              num(p[5]), num(p[6]), num(p[7]), num(p[8]), num(p[9]), num(p[10]), num(p[11]),
              num(p[12]), "1".equals(p[13]), "1".equals(p[14]), "1".equals(p[15]),
              Integer.parseInt(p[16]), num(p[17]), num(p[18]), Integer.parseInt(p[19]),
              num(p[20]), num(p[21])));
          case "p" -> c.amostras.add(new Amostra(Integer.parseInt(p[1]), Integer.parseInt(p[2]),
              num(p[3]), num(p[4]), num(p[5]), "1".equals(p[6]), Integer.parseInt(p[7])));
          case "m" -> {
            double[] v = new double[p.length - 2];
            for (int i = 2; i < p.length; i++) v[i - 2] = num(p[i]);
            c.muralha.put(Integer.parseInt(p[1]), v);
          }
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
  @DisplayName("o núcleo luta como o jogo, amostra a amostra, em todos os cenários gravados")
  void combate() throws IOException {
    List<Cenario> cenarios = ler();
    assertTrue(cenarios.size() >= 8, "a fixture tem " + cenarios.size() + " cenários");
    List<String> falhas = new ArrayList<>();
    StringBuilder resumo = new StringBuilder();

    for (Cenario c : cenarios) {
      Batalha b = Batalha.vazia(Config.padrao(1));
      assertEquals(c.bonus, b.config().terreno().bonusDefesa(), 0, "bônus de defesa do terreno");
      b.abrirPortao(c.portao);
      Map<Integer, Unidade> porId = new LinkedHashMap<>();
      for (Lutador k : c.gente) {
        Unidade u = new Unidade(k.id(), lado(k.team()), Tipo.porChaveJs(k.kind()), k.x(), k.y(),
            k.maxHp());
        u.definirVida(k.hp());
        u.atk = k.atk();
        u.alcance = k.range();
        u.recarga = k.cooldown();
        u.velocidade = k.speed();
        u.guarda = k.guarda();
        if (k.aldeia()) u.marcarDaAldeia();
        u.emEspera = k.espera();
        u.ordenado = k.ordenado();
        u.alvoId = k.alvo();
        u.destX = k.dx();
        u.destY = k.dy();
        u.tiros = k.tiros();
        u.postoX = k.px();
        u.postoY = k.py();
        b.acrescentar(u);
        porId.put(k.id(), u);
      }
      b.escolherTrechoAlvo();
      List<Terreno.Trecho> muralha = b.caminho().terreno().muralha;
      Map<Integer, List<Amostra>> porPasso = new LinkedHashMap<>();
      for (Amostra s : c.amostras) porPasso.computeIfAbsent(s.passo(), x -> new ArrayList<>()).add(s);

      String primeiro = null;
      double maior = 0;
      for (int k = 1; k <= c.passos && primeiro == null; k++) {
        b.passoIsolado(dt);
        List<Amostra> aqui = porPasso.get(k);
        if (aqui == null) continue;
        for (Amostra s : aqui) {
          Unidade u = porId.get(s.id());
          double erro = Math.hypot(u.x() - s.x(), u.y() - s.y());
          maior = Math.max(maior, erro);
          if (primeiro == null && (erro > 0 || u.vida() != s.hp() || u.viva() != s.viva()
              || u.alvoId() != s.alvo())) {
            primeiro = String.format("passo %d, unidade %d: núcleo (%.9f, %.9f) vida %.4f %s alvo %d;"
                + " jogo (%.9f, %.9f) vida %.4f %s alvo %d", k, s.id(), u.x(), u.y(), u.vida(),
                u.viva() ? "viva" : "morta", u.alvoId(), s.x(), s.y(), s.hp(),
                s.viva() ? "viva" : "morta", s.alvo());
          }
        }
        double[] m = c.muralha.get(k);
        for (int i = 0; m != null && i < muralha.size() && primeiro == null; i++) {
          Terreno.Trecho seg = muralha.get(i);
          if (seg.hp != m[2 * i] || seg.breached != (m[2 * i + 1] == 1)) {
            primeiro = String.format("passo %d, trecho %d: núcleo vida %.4f%s; jogo %.4f%s", k, i,
                seg.hp, seg.breached ? " (brecha)" : "", m[2 * i], m[2 * i + 1] == 1 ? " (brecha)" : "");
          }
        }
      }
      long colonos = porId.values().stream().filter(u -> u.lado() == Lado.COLONIAL && u.viva()).count();
      long kaingang = porId.values().stream().filter(u -> u.lado() == Lado.KAINGANG && u.viva()).count();
      resumo.append(String.format("  %-24s maior erro %.2e px; vivos no fim: colonial %d, kaingang %d%n",
          c.nome, maior, colonos, kaingang));
      if (primeiro != null) falhas.add(c.nome + ": " + primeiro);
    }
    System.out.print(resumo);
    assertTrue(falhas.isEmpty(), "o núcleo luta diferente do jogo:\n  " + String.join("\n  ", falhas));
  }
}
