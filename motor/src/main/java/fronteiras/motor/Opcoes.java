package fronteiras.motor;

import java.util.HashMap;
import java.util.Map;

/**
 * OPÇÕES — o `opts` das funções do art.js.
 *
 * Várias funções de desenho recebem um objeto de opções no último
 * argumento ({ telhado: false }, { dano: 0.4 }, { wood, roots }). A
 * primeira tradução desdobrou esse objeto em argumentos soltos, e isso
 * abriu um buraco: a mesma cena do espelho passou a mandar coisas
 * diferentes para cada motor — o JS recebia um número onde esperava o
 * objeto e caía no padrão; o Java recebia os argumentos e desenhava outra
 * coisa. O teste aprovou, porque a diferença de cor ficou abaixo do
 * limiar. Com esta classe a assinatura Java é a do JS, argumento por
 * argumento, e a cena só pode significar uma coisa.
 *
 * Os métodos de leitura reproduzem as três formas que o art.js usa:
 *   opts.x === undefined ? padrao : opts.x    ->  num("x", padrao)
 *   opts.x !== false                          ->  !falso("x")
 *   opts.x ? 1 : 0                            ->  verdade("x")
 */
public final class Opcoes {

  public static final Opcoes VAZIA = new Opcoes(Map.of());

  private final Map<String, Object> valores;

  public Opcoes(Map<String, Object> valores) {
    this.valores = new HashMap<>(valores);
  }

  public static Opcoes de(Object... pares) {
    Map<String, Object> m = new HashMap<>();
    for (int i = 0; i + 1 < pares.length; i += 2) {
      m.put((String) pares[i], pares[i + 1]);
    }
    return new Opcoes(m);
  }

  public boolean tem(String chave) {
    return valores.containsKey(chave) && valores.get(chave) != null;
  }

  /** `opts.x === undefined ? padrao : opts.x` */
  public float num(String chave, float padrao) {
    Object v = valores.get(chave);
    return v instanceof Number n ? n.floatValue() : padrao;
  }

  /** Cor: aceita número ou o texto "0x8fa9c4" que as cenas do espelho usam. */
  public int cor(String chave, int padrao) {
    Object v = valores.get(chave);
    if (v instanceof Number n) {
      return n.intValue();
    }
    if (v instanceof String s && s.startsWith("0x")) {
      return (int) Long.parseLong(s.substring(2), 16);
    }
    return padrao;
  }

  public String texto(String chave, String padrao) {
    Object v = valores.get(chave);
    return v instanceof String s ? s : padrao;
  }

  /** `opts.x === false` — e só isso; ausente não é falso. */
  public boolean falso(String chave) {
    return Boolean.FALSE.equals(valores.get(chave));
  }

  /** Verdade no sentido do JS: presente, e não false, 0, "" ou null. */
  public boolean verdade(String chave) {
    Object v = valores.get(chave);
    if (v == null || Boolean.FALSE.equals(v)) {
      return false;
    }
    if (v instanceof Number n) {
      return n.doubleValue() != 0 && !Double.isNaN(n.doubleValue());
    }
    return !(v instanceof String s) || !s.isEmpty();
  }
}
