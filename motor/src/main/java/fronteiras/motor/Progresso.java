package fronteiras.motor;

import com.badlogic.gdx.Preferences;
import fronteiras.sim.Campanha;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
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

  /** As cenas que existem no PC: a Fase 1 e a batalha. As narrativas, ainda não. */
  static final List<String> CENAS_DO_PC = List.of("11", "06");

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

  /** Recomeçar a partida: cenas, anúncios e tecnologias somem; o acervo fica. */
  static void reiniciar() {
    gravar(CONCLUIDAS, List.of());
    gravar(ANUNCIADAS, List.of());
    gravar(TECNOLOGIAS, List.of());
  }
}
