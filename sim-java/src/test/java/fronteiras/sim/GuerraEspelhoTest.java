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
 * A GUERRA DO NÚCLEO CONTRA A GUERRA DO JOGO.
 *
 * <p>A fixture {@code guerra.txt} foi gravada pelo
 * {@code tools/espelho-guerra.mjs}: a partida inteira, do nascimento a
 * 240 s, rodando a parte guerreira do update() do jogo — a vista de quem é
 * do jogador, o alarme da paliçada, quem sai da névoa, a impaciência do
 * assalto, o stepUnit de todos e o espaço pessoal. A coluna do assalto
 * espera a hora, marcha escondida, aparece, luta; a guarnição guarda o
 * posto; os trabalhadores colhem. O que o jogo sorteia no caminho (a ordem
 * de assalto espalha destinos) vem gravado e é servido ao núcleo na mesma
 * ordem.
 *
 * <p>Fica de fora o que o núcleo ainda não tem: economia (fome, fogueira,
 * produção) e padre, pajé e civis, que saem da partida gravada.
 *
 * <p>Compara cada amostra: posição, vida, viva, escondida, alvo; e a
 * muralha, as células exploradas, o alarme e as ordens de assalto.
 * Tolerância zero.
 */
class GuerraEspelhoTest {

  private static double num(String s) {
    return switch (s) {
      case "inf" -> Double.POSITIVE_INFINITY;
      case "nan" -> Double.NaN;
      default -> Double.parseDouble(s);
    };
  }

  private static Lado lado(String chave) {
    for (Lado l : Lado.values()) if (l.chaveJs().equals(chave)) return l;
    throw new IllegalArgumentException(chave);
  }

  /** Uma partida gravada: a batalha montada e o que o jogo registrou dela. */
  private static final class Partida {
    String nome;
    Batalha b;
    final Map<Integer, Unidade> porId = new LinkedHashMap<>();
    final Map<Integer, List<String[]>> amostras = new LinkedHashMap<>();
    final Map<Integer, String[]> muralha = new LinkedHashMap<>();
    final List<Double> sorteios = new ArrayList<>();
  }

  private static double dt;
  private static int passos;

  private static List<Partida> ler() throws IOException {
    List<Partida> out = new ArrayList<>();
    try (InputStream in = GuerraEspelhoTest.class.getResourceAsStream("/guerra.txt")) {
      assertNotNull(in, "guerra.txt não está no classpath de teste");
      BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      Partida pt = null;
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
          case "partida" -> {
            pt = new Partida();
            pt.nome = p[1];
            Config pad = Config.padrao(1);
            pt.b = Batalha.vazia(new Config(pad.terreno(), lado(p[2]), pad.dificuldade(), 1));
            pt.b.definirAssaltoPronto(num(p[3]));
            assertEquals(Heranca.NEUTRA.visao(), num(p[4]), 0, "visão da herança");
            pt.b.despensa(Lado.COLONIAL).definir(200, 200);
            pt.b.despensa(Lado.KAINGANG).definir(100, 100);
            out.add(pt);
          }
          case "u" -> {
            Unidade u = new Unidade(Integer.parseInt(p[1]), lado(p[3]), Tipo.porChaveJs(p[2]),
                num(p[4]), num(p[5]), num(p[7]));
            u.definirVida(num(p[6]));
            u.atk = num(p[8]);
            u.alcance = num(p[9]);
            u.velocidade = num(p[10]);
            u.recarga = num(p[11]);
            u.guarda = num(p[12]);
            u.postoX = num(p[13]);
            u.postoY = num(p[14]);
            u.escondida = "1".equals(p[15]);
            if ("1".equals(p[16])) u.marcarDaAldeia();
            u.chegadaMs = num(p[17]);
            u.avanco = num(p[18]);
            u.avancarParaX = num(p[19]);
            u.avancarParaY = num(p[20]);
            u.marchaAte = num(p[21]);
            u.tiros = Integer.parseInt(p[22]);
            pt.b.acrescentar(u);
            pt.porId.put(u.id(), u);
          }
          case "p" -> pt.amostras.computeIfAbsent(Integer.parseInt(p[1]), k -> new ArrayList<>()).add(p);
          case "m" -> pt.muralha.put(Integer.parseInt(p[1]), p);
          case "r" -> {
            for (int i = 1; i < p.length; i++) pt.sorteios.add(Double.parseDouble(p[i]));
          }
          default -> throw new IOException("linha inesperada: " + linha);
        }
      }
    }
    return out;
  }

  @Test
  @DisplayName("o núcleo guerreia como o jogo, do nascimento a 240 s, amostra a amostra")
  void guerra() throws IOException {
    List<Partida> partidas = ler();
    assertTrue(partidas.size() >= 3, "a fixture tem " + partidas.size() + " partidas");
    List<String> falhas = new ArrayList<>();
    for (Partida pt : partidas) {
      String f = rodar(pt);
      if (f != null) falhas.add(pt.nome + ": " + f);
    }
    assertTrue(falhas.isEmpty(), "o núcleo guerreia diferente do jogo:\n  " + String.join("\n  ", falhas));
  }

  private static String rodar(Partida pt) {
    Batalha b = pt.b;
    int[] proximo = {0};
    b.aleatorio = () -> {
      if (proximo[0] >= pt.sorteios.size()) throw new IllegalStateException("o núcleo sorteou mais que o jogo");
      return pt.sorteios.get(proximo[0]++);
    };
    b.escolherTrechoAlvo();
    List<Terreno.Trecho> trechos = b.caminho().terreno().muralha;

    String primeiro = null;
    double maior = 0;
    for (int k = 1; k <= passos && primeiro == null; k++) {
      b.passoDeGuerra(dt);
      List<String[]> aqui = pt.amostras.get(k);
      if (aqui == null) continue;
      for (String[] s : aqui) {
        Unidade u = pt.porId.get(Integer.parseInt(s[2]));
        if (u == null) { primeiro = "passo " + k + ": unidade " + s[2] + " não existe no núcleo"; break; }
        double erro = Math.hypot(u.x() - num(s[3]), u.y() - num(s[4]));
        maior = Math.max(maior, erro);
        boolean difere = erro > 0 || u.vida() != num(s[5]) || u.viva() != "1".equals(s[6])
            || u.escondida() != "1".equals(s[7]) || u.alvoId() != Integer.parseInt(s[8]);
        if (difere) {
          primeiro = String.format("passo %d, %s %d: núcleo (%.6f, %.6f) vida %.3f %s%s alvo %d; "
              + "jogo (%s, %s) vida %s %s%s alvo %s", k, u.tipo().chaveJs(), u.id(), u.x(), u.y(),
              u.vida(), u.viva() ? "viva" : "morta", u.escondida() ? " escondida" : "", u.alvoId(),
              s[3], s[4], s[5], "1".equals(s[6]) ? "viva" : "morta", "1".equals(s[7]) ? " escondida" : "",
              s[8]);
          break;
        }
      }
      String[] m = pt.muralha.get(k);
      if (m != null && primeiro == null) {
        for (int i = 0; i < trechos.size(); i++) {
          Terreno.Trecho seg = trechos.get(i);
          if (seg.hp != num(m[2 + 2 * i]) || seg.breached != "1".equals(m[3 + 2 * i])) {
            primeiro = "passo " + k + ", trecho " + i + ": núcleo " + seg.hp + ", jogo " + m[2 + 2 * i];
          }
        }
        int base = 2 + 2 * trechos.size();
        if (primeiro == null && (b.celulasExploradas() != Integer.parseInt(m[base])
            || b.alarmeDado() != "1".equals(m[base + 1])
            || b.ordensDeAssalto() != Integer.parseInt(m[base + 2]))) {
          primeiro = String.format("passo %d: núcleo %d células, alarme %s, %d ordens; jogo %s, %s, %s",
              k, b.celulasExploradas(), b.alarmeDado(), b.ordensDeAssalto(), m[base], m[base + 1], m[base + 2]);
        }
      }
    }
    if (primeiro == null && proximo[0] != pt.sorteios.size()) {
      primeiro = "o núcleo usou " + proximo[0] + " de " + pt.sorteios.size() + " sorteios";
    }
    long colonos = pt.porId.values().stream().filter(u -> u.viva() && u.lado() == Lado.COLONIAL
        && u.entraNaBatalha() && u.passo() > 0).count();
    long kaingang = pt.porId.values().stream().filter(u -> u.viva() && u.lado() == Lado.KAINGANG
        && u.entraNaBatalha() && u.passo() > 0).count();
    System.out.printf("  %-14s %d unidades, maior erro %.2e px; no fim, combatentes coloniais %d,"
        + " kaingang %d; alarme %s; %d ordem(ns) de assalto; %d sorteio(s)%n",
        pt.nome, pt.porId.size(), maior, colonos, kaingang, b.alarmeDado(), b.ordensDeAssalto(),
        pt.sorteios.size());
    return primeiro;
  }
}
