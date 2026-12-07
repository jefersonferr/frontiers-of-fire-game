package fronteiras.sim;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A CAMPANHA — as cinco fases, o mapa e o acervo de fatos — no núcleo.
 *
 * <p>Os DADOS vêm de {@code campanha.txt}, gerado do próprio
 * {@code src/shared/campanha.js} pelo {@code tools/espelho-campanha.mjs}: o
 * núcleo não guarda uma segunda cópia do texto das fases nem dos fatos.
 *
 * <p>A LÓGICA é a do {@code campanha.js}, com as mesmas duas decisões: o
 * progresso é DERIVADO das cenas concluídas (não se guarda "fase 3
 * concluída"), e o acervo tem chave própria, que sobrevive ao recomeço da
 * partida. O {@code CampanhaEspelhoTest} confere, para cada um dos 128
 * conjuntos de cenas concluídas, que a resposta é a do jogo.
 *
 * <p>Uma coisa a mais que o navegador não precisa: as cenas que EXISTEM
 * nesta versão. No PC, as cenas narrativas ainda não foram portadas; uma
 * fase sem nenhuma cena disponível aparece como {@link Estado#FORA_DESTA_VERSAO}
 * e, como a fase "a construir" do jogo, não trava a fila. Com todas as
 * cenas disponíveis, a resposta é exatamente a do navegador.
 */
public final class Campanha {

  public record Estacao(String id, double x, double y, String nome) {}

  public record Fase(String id, String de, String a, List<String> cenas, String titulo,
                     List<String> objetivos, List<String> fatos) {
    /** Trecho de estrada (de uma estação a outra), e não obra num lugar só. */
    public boolean trajeto() {
      return !de.equals(a);
    }
  }

  public record Fato(String id, String texto, String fonte) {}

  /** O estado de cada fase, para a tela desenhar sem repetir regra. */
  public enum Estado {
    CONCLUIDA("concluida"), ATUAL("atual"), FUTURA("futura"), A_CONSTRUIR("aConstruir"),
    /** Existe no jogo, mas nenhuma cena dela foi portada para esta versão. */
    FORA_DESTA_VERSAO("foraDestaVersao");

    public final String chaveJs;

    Estado(String chaveJs) {
      this.chaveJs = chaveJs;
    }
  }

  // ------------------------------------------------------------ os dados

  public static final String MAPA_IMAGEM;
  public static final double MAPA_PROPORCAO;
  public static final Map<String, Estacao> ESTACOES;
  public static final Map<String, double[][]> ROTA;
  public static final List<Fase> FASES;
  public static final Map<String, Fato> FATOS;

  static {
    String imagem = null;
    double proporcao = 0;
    Map<String, Estacao> estacoes = new LinkedHashMap<>();
    Map<String, double[][]> rota = new LinkedHashMap<>();
    List<Fase> fases = new ArrayList<>();
    Map<String, Fato> fatos = new LinkedHashMap<>();
    try (InputStream in = Campanha.class.getResourceAsStream("/campanha.txt")) {
      if (in == null) throw new IllegalStateException("campanha.txt ausente do classpath");
      BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      String l;
      while ((l = r.readLine()) != null) {
        if (l.isBlank() || l.startsWith("#")) continue;
        String[] t = l.split("\t", -1);
        switch (t[0]) {
          case "mapa" -> {
            imagem = t[1];
            proporcao = Double.parseDouble(t[2]);
          }
          case "estacao" -> estacoes.put(t[1], new Estacao(t[1], Double.parseDouble(t[2]),
              Double.parseDouble(t[3]), t[4]));
          case "rota" -> {
            double[][] pts = new double[t.length - 2][];
            for (int i = 2; i < t.length; i++) {
              String[] xy = t[i].split(" ");
              pts[i - 2] = new double[] {Double.parseDouble(xy[0]), Double.parseDouble(xy[1])};
            }
            rota.put(t[1], pts);
          }
          case "fase" -> fases.add(new Fase(t[1], t[2], t[3],
              t[4].equals("-") ? List.of() : List.of(t[4].split(",")), t[5],
              List.of(t[6].split("\\|")), List.of(t[7].split(","))));
          case "fato" -> fatos.put(t[1], new Fato(t[1], t[3], t[2]));
          default -> throw new IllegalStateException("campanha.txt: linha desconhecida: " + l);
        }
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    MAPA_IMAGEM = imagem;
    MAPA_PROPORCAO = proporcao;
    ESTACOES = java.util.Collections.unmodifiableMap(estacoes);
    ROTA = java.util.Collections.unmodifiableMap(rota);
    FASES = List.copyOf(fases);
    FATOS = java.util.Collections.unmodifiableMap(fatos);
  }

  public static Fase porId(String id) {
    for (Fase f : FASES) if (f.id().equals(id)) return f;
    return null;
  }

  /** O texto do fato sem as marcas de HTML do jogo ({@code <em>}, {@code <strong>}). */
  public static String semMarcas(String html) {
    return html.replaceAll("<[^>]+>", "");
  }

  // ------------------------------------------------------------ o estado

  /** As cenas desta versão; null quer dizer todas (o navegador). */
  private final Set<String> disponiveis;
  /** Cenas concluídas na partida (o {@code concluidas} do state.js). */
  public final Set<String> concluidas = new LinkedHashSet<>();
  /** Fases cujo anúncio já foi mostrado — mora na partida e some com ela. */
  public final List<String> anunciadas = new ArrayList<>();
  /** O acervo: fatos revelados, na ordem. Chave própria; sobrevive ao recomeço. */
  public final List<String> acervo = new ArrayList<>();

  /** A campanha do navegador: todas as cenas existem. */
  public Campanha() {
    this(null);
  }

  /** @param disponiveis as cenas que existem nesta versão (null: todas) */
  public Campanha(Collection<String> disponiveis) {
    this.disponiveis = disponiveis == null ? null : new LinkedHashSet<>(disponiveis);
  }

  /** As cenas da fase que existem nesta versão, na ordem em que a fase as pede. */
  public List<String> cenas(Fase f) {
    if (disponiveis == null) return f.cenas();
    List<String> l = new ArrayList<>();
    for (String c : f.cenas()) if (disponiveis.contains(c)) l.add(c);
    return l;
  }

  public boolean construida(Fase f) {
    return !cenas(f).isEmpty();
  }

  public boolean concluida(Fase f) {
    if (!construida(f)) return false;
    for (String c : cenas(f)) if (!concluidas.contains(c)) return false;
    return true;
  }

  /**
   * A fase corrente: a primeira construída e não concluída. Fases que não
   * existem nesta versão não travam a fila.
   */
  public Fase atual() {
    for (Fase f : FASES) if (construida(f) && !concluida(f)) return f;
    return FASES.get(FASES.size() - 1);
  }

  /** A próxima cena desta fase, ou null se ela já acabou. */
  public String proximaCena(String faseId) {
    Fase f = porId(faseId);
    if (f == null) return null;
    for (String c : cenas(f)) if (!concluidas.contains(c)) return c;
    return null;
  }

  /** Onde a expedição está: a chegada da última fase concluída, ou o ponto de partida. */
  public String posicao() {
    String onde = FASES.get(0).de();
    for (Fase f : FASES) if (concluida(f)) onde = f.a();
    return onde;
  }

  public Map<Fase, Estado> estados() {
    Fase corrente = atual();
    Map<Fase, Estado> m = new LinkedHashMap<>();
    for (Fase f : FASES) {
      Estado e;
      if (concluida(f)) e = Estado.CONCLUIDA;
      else if (!construida(f)) e = f.cenas().isEmpty() ? Estado.A_CONSTRUIR : Estado.FORA_DESTA_VERSAO;
      else if (f.id().equals(corrente.id())) e = Estado.ATUAL;
      else e = Estado.FUTURA;
      m.put(f, e);
    }
    return m;
  }

  /** Os trechos já percorridos, para o mapa pintar. */
  public List<String> percorrido() {
    List<String> l = new ArrayList<>();
    for (Fase f : FASES) if (concluida(f) && f.trajeto()) l.add(f.id());
    return l;
  }

  public boolean sabido(String fatoId) {
    return acervo.contains(fatoId);
  }

  /** Revela os fatos de uma fase. Devolve só os novos. */
  public List<String> revelar(String faseId) {
    Fase f = porId(faseId);
    if (f == null) return List.of();
    List<String> novos = new ArrayList<>();
    for (String id : f.fatos()) if (!acervo.contains(id)) novos.add(id);
    acervo.addAll(novos);
    return novos;
  }

  /** As fases concluídas cujo anúncio ainda não foi mostrado. */
  public List<Fase> anunciosPendentes() {
    List<Fase> l = new ArrayList<>();
    for (Fase f : FASES) if (concluida(f) && !anunciadas.contains(f.id())) l.add(f);
    return l;
  }

  public void marcarAnunciada(String faseId) {
    if (!anunciadas.contains(faseId)) anunciadas.add(faseId);
  }

  /** Recomeçar a partida: as cenas e os anúncios somem; o acervo, não. */
  public void reiniciar() {
    concluidas.clear();
    anunciadas.clear();
  }

  /** Atalho para listas vindas de texto ("a,b,c"). */
  public static List<String> lista(String s) {
    if (s == null || s.isBlank() || s.equals("-")) return new ArrayList<>();
    return new ArrayList<>(Arrays.asList(s.split(",")));
  }
}
