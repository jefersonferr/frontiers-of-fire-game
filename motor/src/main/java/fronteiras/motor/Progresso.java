package fronteiras.motor;

import com.badlogic.gdx.Preferences;
import fronteiras.sim.Campanha;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * O PROGRESSO DA CAMPANHA no PC, guardado nas preferências do jogo — as
 * mesmas do som e da abertura.
 *
 * <p>No navegador isto mora no {@code localStorage}, em duas chaves, e aqui
 * também são duas partes: a PARTIDA ({@code state.js}: as cenas concluídas,
 * os anúncios já vistos e o saco da campanha com as tecnologias), que o
 * "Recomeçar" apaga; e o ACERVO ({@code campanha.js}: os fatos revelados),
 * que sobrevive a ele de propósito — perder a campanha custa a campanha,
 * não o que já foi descoberto.
 *
 * <p>Sem onde gravar (sem {@code Gdx.app}, nos testes), lê vazio e não
 * guarda nada: o jogo segue, sem campanha.
 */
final class Progresso {

  /** As cenas que existem no PC: todas as do jogo — a Fase 1, as cinco narrativas e a batalha. */
  static final List<String> CENAS_DO_PC = List.of("11", "01", "02", "03", "04", "05", "06");

  private static final String TECNOLOGIAS = "campanha.tecnologias";
  private static final String CONCLUIDAS = "campanha.concluidas";
  private static final String ANUNCIADAS = "campanha.anunciadas";
  private static final String ACERVO = "acervo";

  private Progresso() {
  }

  private static Set<String> lista(String chave) {
    try {
      return new LinkedHashSet<>(Campanha.lista(Som.prefs().getString(chave, "")));
    } catch (RuntimeException e) {
      return new LinkedHashSet<>();
    }
  }

  private static void gravar(String chave, Iterable<String> valores) {
    // a foto de conferência nunca mexe no progresso de quem joga nesta máquina
    if (System.getProperty("jogo.foto") != null) return;
    try {
      Preferences p = Som.prefs();
      p.putString(chave, String.join(",", valores)).flush();
    } catch (RuntimeException e) {
      // sem onde gravar: vale só nesta sessão
    }
  }

  private static void somar(String chave, String valor) {
    Set<String> l = lista(chave);
    if (l.add(valor)) gravar(chave, l);
  }

  /** As tecnologias da partida. -Djogo.tecnologias=espadas,ferraduras força (fotos e testes). */
  static Set<String> tecnologias() {
    String forcado = System.getProperty("jogo.tecnologias");
    if (forcado != null) return new LinkedHashSet<>(Arrays.asList(forcado.split(",")));
    return lista(TECNOLOGIAS);
  }

  static void ganharTecnologia(String id) {
    somar(TECNOLOGIAS, id);
  }

  static void concluir(String cena) {
    somar(CONCLUIDAS, cena);
  }

  /** A campanha desta máquina, com as cenas do PC. -Djogo.concluidas=11 força (fotos). */
  static Campanha carregar() {
    Campanha c = new Campanha(CENAS_DO_PC);
    String forcado = System.getProperty("jogo.concluidas");
    c.concluidas.addAll(forcado != null ? Campanha.lista(forcado) : lista(CONCLUIDAS));
    String anunciadas = System.getProperty("jogo.anunciadas");
    c.anunciadas.addAll(anunciadas != null ? Campanha.lista(anunciadas) : lista(ANUNCIADAS));
    String acervo = System.getProperty("jogo.acervo");
    c.acervo.addAll(acervo != null ? Campanha.lista(acervo) : lista(ACERVO));
    return c;
  }

  /** Guarda o que o mapa mexe: anúncios vistos e o acervo. */
  static void guardar(Campanha c) {
    // progresso forçado (fotos, testes) não grava: senão uma foto da campanha
    // concluída deixava o acervo cheio na máquina — aconteceu
    if (System.getProperty("jogo.concluidas") != null || System.getProperty("jogo.anunciadas") != null
        || System.getProperty("jogo.acervo") != null) {
      return;
    }
    gravar(ANUNCIADAS, c.anunciadas);
    gravar(ACERVO, c.acervo);
  }

  /** Recomeçar a partida: cenas, escolhas, anúncios e tecnologias somem; o acervo fica. */
  static void reiniciar() {
    gravar(CONCLUIDAS, List.of());
    gravar(ANUNCIADAS, List.of());
    gravar(TECNOLOGIAS, List.of());
    for (String c : List.of("01", "02", "03", "04", "05")) gravar(ESCOLHA + c, List.of());
  }

  // --------------------------------------------- as escolhas das cenas

  private static final String ESCOLHA = "campanha.escolha.";

  /**
   * A escolha registrada numa cena: o id, o lado (quando a cena tem lado) e
   * os números que o registrarEscolha guarda junto — os medidores do
   * resultado, que a batalha herda ({@link fronteiras.sim.Heranca}).
   */
  record Escolha(String id, String lado, Map<String, Double> numeros) {
    Escolha(String id, String lado) {
      this(id, lado, Map.of());
    }
  }

  /** O registrarEscolha do state.js: guarda a escolha e marca a cena concluída. */
  static void registrarEscolha(String cena, String id, String lado) {
    registrarEscolha(cena, id, lado, Map.of());
  }

  /** Com os números do resultado: gravados como {@code id|lado|chave=valor;chave=valor}. */
  static void registrarEscolha(String cena, String id, String lado, Map<String, Double> numeros) {
    gravar(ESCOLHA + cena, List.of(codificar(id, lado, numeros)));
    concluir(cena);
  }

  static String codificar(String id, String lado, Map<String, Double> numeros) {
    StringBuilder sb = new StringBuilder(id).append('|').append(lado == null ? "" : lado).append('|');
    String sep = "";
    for (Map.Entry<String, Double> e : numeros.entrySet()) {
      if (e.getValue() == null || e.getValue().isNaN()) continue;
      sb.append(sep).append(e.getKey()).append('=').append(e.getValue());
      sep = ";";
    }
    return sb.toString();
  }

  static Escolha decodificar(String s) {
    if (s == null || s.isBlank()) return null;
    String[] t = s.split("\\|", -1);
    Map<String, Double> nums = new LinkedHashMap<>();
    if (t.length > 2 && !t[2].isBlank()) {
      for (String kv : t[2].split(";")) {
        int i = kv.indexOf('=');
        if (i <= 0) continue;
        try {
          nums.put(kv.substring(0, i), Double.parseDouble(kv.substring(i + 1)));
        } catch (NumberFormatException e) {
          // um número ilegível vale como não registrado: a herança lê 50
        }
      }
    }
    return new Escolha(t[0], t.length > 1 && !t[1].isBlank() ? t[1] : null, nums);
  }

  /** -Djogo.escolha.05=armar|colonial|aliados=70 força (fotos e testes). */
  static Escolha escolhaDe(String cena) {
    String s = System.getProperty("jogo.escolha." + cena);
    if (s == null) {
      try {
        s = Som.prefs().getString(ESCOLHA + cena, "");
      } catch (RuntimeException e) {
        s = "";
      }
    }
    return decodificar(s);
  }

  /** Os números de cada cena narrativa jogada, como o {@code heranca()} os lê. */
  static Map<String, Map<String, Double>> escolhas() {
    Map<String, Map<String, Double>> m = new LinkedHashMap<>();
    for (String c : List.of("01", "02", "03", "04", "05")) {
      Escolha e = escolhaDe(c);
      if (e != null) m.put(c, e.numeros());
    }
    return m;
  }

  /** O esquecerCena do state.js: a cena volta a não ter sido jogada. */
  static void esquecerCena(String cena) {
    gravar(ESCOLHA + cena, List.of());
    Set<String> l = lista(CONCLUIDAS);
    if (l.remove(cena)) gravar(CONCLUIDAS, l);
  }
}
