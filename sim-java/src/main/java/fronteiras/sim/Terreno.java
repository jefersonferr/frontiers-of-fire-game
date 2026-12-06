package fronteiras.sim;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * O TERRENO DA BATALHA, como o movimento precisa dele.
 *
 * <p>Exportado do jogo real para {@code terreno-batalha.txt} pelo
 * {@code tools/espelho-campo.mjs}, que reexporta a cada rodada e falha se o
 * arquivo commitado divergir do que o jogo gera — a mesma guarda do mapa do
 * desenho. Em texto e não em JSON porque o núcleo não tem dependência
 * nenhuma, e um leitor de JSON seria a primeira.
 *
 * <p>Os obstáculos são TODOS os do cenário do jogo, com o raio de colisão:
 * mata, pedra, a água (o leito do rio e a lagoa viram círculos) e as
 * estruturas (paiol, capela, barracas...). A ordem é a do jogo, e importa:
 * a colisão empurra a unidade obstáculo por obstáculo, nessa ordem.
 */
public final class Terreno {

  public record Obstaculo(int id, String tipo, double x, double y, double raio) {
  }

  /** O vau: o centro (é ele que abre a passagem) e as duas cabeceiras. */
  public record Vau(double x, double y, double ax, double ay, double bx, double by) {
  }

  public record Ponto(double x, double y) {
  }

  /** Uma frente de trabalho como nasce no jogo: antes de alguém colher. */
  public record FrenteInicial(int id, String tipo, double x, double y, double quantidade,
                              boolean daAldeia, double maduro) {
  }

  /** Um trecho da muralha do lado do portão. O dano e a brecha mudam; o resto não. */
  public static final class Trecho {
    public final double x, y0, y1, yMid, maxHp;
    public double hp;
    public boolean breached;

    Trecho(double x, double y0, double y1, double maxHp) {
      this.x = x;
      this.y0 = y0;
      this.y1 = y1;
      this.yMid = (y0 + y1) / 2;
      this.maxHp = maxHp;
      this.hp = maxHp;
    }
  }

  /** CELULA_OBST no jogo: o tamanho da célula da grade de obstáculos. */
  public static final double CELULA_OBST = 140;

  public double fx, fy, fw, fh;
  public double portaoX, portaoY, portaoMeia;
  public final List<Trecho> muralha = new ArrayList<>();
  public final List<Ponto> rio = new ArrayList<>();
  public final List<Vau> vaus = new ArrayList<>();
  /** Pontos de referência de onde o povo nasce: paiol, capela, aldeia... */
  public final Map<String, Ponto> pontos = new HashMap<>();
  public final List<FrenteInicial> frentes = new ArrayList<>();
  public boolean temLagoa;
  public double lagoaX, lagoaY, lagoaRx, lagoaRy;
  private final List<Obstaculo> obstaculos = new ArrayList<>();
  private final Map<Long, List<Obstaculo>> grade = new HashMap<>();

  private Terreno() {
  }

  /** Um ponto de referência; falha alto se o terreno não o tiver. */
  public Ponto ponto(String nome) {
    Ponto p = pontos.get(nome);
    if (p == null) {
      throw new IllegalStateException("o terreno não tem o ponto " + nome);
    }
    return p;
  }

  public List<Obstaculo> obstaculos() {
    return Collections.unmodifiableList(obstaculos);
  }

  private static long chave(long i, long j) {
    return (i << 32) ^ (j & 0xffffffffL);
  }

  /**
   * Tira um obstáculo (a árvore derrubada) e refaz a grade na ordem do
   * cenário — o splice e o indexarCenario do jogo.
   */
  public boolean remover(Obstaculo o) {
    if (!obstaculos.remove(o)) return false;
    grade.clear();
    List<Obstaculo> todos = new ArrayList<>(obstaculos);
    obstaculos.clear();
    for (Obstaculo x : todos) acrescentar(x);
    return true;
  }

  /** Acrescenta à grade, no fim da lista da célula — como indexarCenario. */
  public void acrescentar(Obstaculo o) {
    obstaculos.add(o);
    long i = (long) Math.floor(o.x() / CELULA_OBST), j = (long) Math.floor(o.y() / CELULA_OBST);
    grade.computeIfAbsent(chave(i, j), k -> new ArrayList<>()).add(o);
  }

  /**
   * obstaculosPerto: as células vizinhas, em i e depois em j, cada uma com
   * os seus obstáculos na ordem do cenário.
   */
  public List<Obstaculo> perto(double x, double y) {
    double c = CELULA_OBST;
    long i0 = (long) Math.floor((x - c) / c), i1 = (long) Math.floor((x + c) / c);
    long j0 = (long) Math.floor((y - c) / c), j1 = (long) Math.floor((y + c) / c);
    List<Obstaculo> out = new ArrayList<>();
    for (long i = i0; i <= i1; i++) {
      for (long j = j0; j <= j1; j++) {
        List<Obstaculo> lista = grade.get(chave(i, j));
        if (lista != null) {
          out.addAll(lista);
        }
      }
    }
    return out;
  }

  private static Terreno daBatalha;

  /** O terreno da cena 06, lido uma vez. Cada Batalha leva a sua cópia da muralha. */
  public static synchronized Terreno daBatalha() {
    if (daBatalha == null) {
      try (InputStream in = Terreno.class.getResourceAsStream("/terreno-batalha.txt")) {
        if (in == null) {
          throw new IllegalStateException("terreno-batalha.txt não está no classpath — "
              + "rode tools/espelho-campo.mjs --exportar");
        }
        daBatalha = ler(new InputStreamReader(in, StandardCharsets.UTF_8));
      } catch (IOException e) {
        throw new IllegalStateException("não li terreno-batalha.txt", e);
      }
    }
    return daBatalha.copia();
  }

  /** Mesmos obstáculos (imutáveis, compartilhados); muralha própria, que apanha. */
  public Terreno copia() {
    Terreno t = new Terreno();
    t.fx = fx;
    t.fy = fy;
    t.fw = fw;
    t.fh = fh;
    t.portaoX = portaoX;
    t.portaoY = portaoY;
    t.portaoMeia = portaoMeia;
    for (Trecho w : muralha) {
      t.muralha.add(new Trecho(w.x, w.y0, w.y1, w.maxHp));
    }
    t.rio.addAll(rio);
    t.vaus.addAll(vaus);
    t.pontos.putAll(pontos);
    t.frentes.addAll(frentes);
    t.temLagoa = temLagoa;
    t.lagoaX = lagoaX;
    t.lagoaY = lagoaY;
    t.lagoaRx = lagoaRx;
    t.lagoaRy = lagoaRy;
    for (Obstaculo o : obstaculos) {
      t.acrescentar(o);
    }
    return t;
  }

  public static Terreno ler(Reader leitor) throws IOException {
    Terreno t = new Terreno();
    BufferedReader br = new BufferedReader(leitor);
    String linha;
    int n = 0;
    while ((linha = br.readLine()) != null) {
      n++;
      if (linha.isBlank() || linha.startsWith("#")) {
        continue;
      }
      String[] c = linha.trim().split(" ");
      try {
        switch (c[0]) {
          case "fortim" -> {
            t.fx = d(c[1]);
            t.fy = d(c[2]);
            t.fw = d(c[3]);
            t.fh = d(c[4]);
          }
          case "portao" -> {
            t.portaoX = d(c[1]);
            t.portaoY = d(c[2]);
            t.portaoMeia = d(c[3]);
          }
          case "trecho" -> t.muralha.add(new Trecho(d(c[1]), d(c[2]), d(c[3]), d(c[4])));
          case "rio" -> t.rio.add(new Ponto(d(c[1]), d(c[2])));
          case "ponto" -> t.pontos.put(c[1], new Ponto(d(c[2]), d(c[3])));
          case "frente" -> t.frentes.add(new FrenteInicial(Integer.parseInt(c[1]), c[2],
              d(c[3]), d(c[4]), d(c[5]), "1".equals(c[6]), d(c[7])));
          case "vau" -> t.vaus.add(new Vau(d(c[1]), d(c[2]), d(c[3]), d(c[4]), d(c[5]), d(c[6])));
          case "lagoa" -> {
            t.temLagoa = true;
            t.lagoaX = d(c[1]);
            t.lagoaY = d(c[2]);
            t.lagoaRx = d(c[3]);
            t.lagoaRy = d(c[4]);
          }
          case "obstaculo" -> t.acrescentar(
              new Obstaculo(Integer.parseInt(c[1]), c[2], d(c[3]), d(c[4]), d(c[5])));
          default -> throw new IOException("linha " + n + ": tipo desconhecido " + c[0]);
        }
      } catch (RuntimeException e) {
        throw new IOException("linha " + n + " ilegível: " + linha, e);
      }
    }
    return t;
  }

  private static double d(String s) {
    return Double.parseDouble(s);
  }
}
