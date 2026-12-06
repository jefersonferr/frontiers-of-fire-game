package fronteiras.motor;

import com.badlogic.gdx.Preferences;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * O SACO DA CAMPANHA no PC: o que uma fase deixa para as seguintes.
 *
 * <p>No navegador mora no {@code localStorage} ({@code src/shared/state.js},
 * {@code lerCampanha}); aqui, nas preferências do jogo — as mesmas do som e
 * da abertura. Por enquanto guarda o que a batalha já usa: as tecnologias
 * conquistadas na ferraria da Fase 1 (espadas: o dragão bate mais forte) e
 * as cenas concluídas.
 *
 * <p>Sem onde gravar (sem {@code Gdx.app}, nos testes), lê vazio e não
 * guarda nada: o jogo segue, sem campanha.
 */
final class Campanha {

  private static final String TECNOLOGIAS = "campanha.tecnologias";
  private static final String CONCLUIDAS = "campanha.concluidas";

  private Campanha() {
  }

  private static Set<String> lista(String chave) {
    try {
      String s = Som.prefs().getString(chave, "");
      Set<String> out = new LinkedHashSet<>();
      for (String p : s.split(",")) if (!p.isBlank()) out.add(p.trim());
      return out;
    } catch (RuntimeException e) {
      return new LinkedHashSet<>();
    }
  }

  private static void somar(String chave, String valor) {
    Set<String> l = lista(chave);
    if (!l.add(valor)) return;
    try {
      Preferences p = Som.prefs();
      p.putString(chave, String.join(",", l)).flush();
    } catch (RuntimeException e) {
      // sem onde gravar: vale só nesta sessão
    }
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

  static boolean concluida(String cena) {
    return lista(CONCLUIDAS).contains(cena);
  }
}
