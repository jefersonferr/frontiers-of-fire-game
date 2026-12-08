package fronteiras.motor;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * O IDIOMA — o {@code src/shared/i18n.js} do jogo, no PC.
 *
 * <p>O mesmo desenho: o português é o idioma de origem e mora onde já
 * morava (no código das telas e nos textos tirados das cenas); o inglês é
 * uma SOBREPOSIÇÃO por chave, e uma chave sem tradução cai no português. O
 * dicionário é o do jogo — {@code i18n/en.json}, gravado do {@code en.js}
 * pelo {@code tools/textos-i18n.mjs} —, com as mesmas chaves: ninguém
 * traduz duas vezes.
 *
 * <p>{@link #t} e {@link #localize} seguem o JS ao pé da letra, inclusive a
 * fusão de listas POR ÍNDICE (a tradução de uma lista de escolhas traz só
 * os textos; ids e números continuam vindo do português). Conferido contra
 * as cenas abertas em inglês pelo {@code IdiomaEspelhoTest}.
 *
 * <p>Como na web, a troca de idioma não traduz a tela aberta: a tela é
 * remontada (lá, a página recarrega), e nada fica meio traduzido.
 */
public final class Idioma {

  public static final String ORIGEM = "pt-BR";
  public static final String INGLES = "en";
  private static final String CHAVE = "idioma";

  private static JsonValue ingles;
  private static String atual;

  private Idioma() {
  }

  private static JsonValue dicionario() {
    if (ingles == null) {
      try (InputStream in = Idioma.class.getResourceAsStream("/i18n/en.json")) {
        ingles = in == null ? new JsonValue(JsonValue.ValueType.object)
            : new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
      } catch (IOException e) {
        ingles = new JsonValue(JsonValue.ValueType.object);
      }
      // o que só o PC diz (teclas, janelas que a web não tem) mora à parte,
      // sob "pc.": o en.json é do jogo e não se edita à mão
      try (InputStream in = Idioma.class.getResourceAsStream("/i18n/pc.en.json")) {
        if (in != null) {
          ingles = funde(ingles, new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
        }
      } catch (IOException e) {
        // sem a parte do PC: esses textos ficam em português
      }
    }
    return ingles;
  }

  /** O normaliza do JS: pt e pt-* viram pt-BR; en e en-* viram en; o resto, nada. */
  static String normaliza(String loc) {
    if (loc == null || loc.isBlank()) return null;
    if (loc.equals(ORIGEM) || loc.equals(INGLES)) return loc;
    String curto = loc.toLowerCase(Locale.ROOT).split("[-_]")[0];
    if (curto.equals("pt")) return ORIGEM;
    if (curto.equals("en")) return INGLES;
    return null;
  }

  /**
   * O detecta do JS: o forçado (-Djogo.idioma, como o ?lang=) manda mais
   * que o guardado, que manda mais que o do sistema; sem nenhum, português.
   */
  static String detecta() {
    String forcado = normaliza(System.getProperty("jogo.idioma"));
    if (forcado != null) return forcado;
    // a foto de conferência é contra o jogo em português: não segue a máquina
    if (System.getProperty("jogo.foto") != null) return ORIGEM;
    String salvo = null;
    try {
      salvo = normaliza(Som.prefs().getString(CHAVE, ""));
    } catch (RuntimeException e) {
      // sem preferências (testes): segue para o sistema
    }
    if (salvo != null) return salvo;
    String doSistema = normaliza(Locale.getDefault().getLanguage());
    return doSistema != null ? doSistema : ORIGEM;
  }

  public static String locale() {
    if (atual == null) atual = detecta();
    return atual;
  }

  public static boolean traduzindo() {
    return !ORIGEM.equals(locale());
  }

  /** Troca e guarda o idioma; quem chama remonta a tela. A foto de conferência não grava. */
  public static void definir(String loc) {
    String n = normaliza(loc);
    if (n == null) return;
    atual = n;
    if (System.getProperty("jogo.foto") != null) return;
    try {
      Som.prefs().putString(CHAVE, n).flush();
    } catch (RuntimeException e) {
      // sem onde gravar: vale nesta sessão
    }
  }

  /** O outro idioma: são dois. */
  public static String outro() {
    return traduzindo() ? ORIGEM : INGLES;
  }

  /** Para os testes: esquece o idioma detectado. */
  static void esquecer() {
    atual = null;
  }

  static JsonValue busca(JsonValue dict, String chave) {
    JsonValue no = dict;
    for (String parte : chave.split("\\.")) {
      if (no == null || !(no.isObject() || no.isArray())) return null;
      no = no.isArray() && parte.matches("\\d+") ? no.get(Integer.parseInt(parte)) : no.get(parte);
      if (no == null) return null;
    }
    return no;
  }

  /** O texto de uma chave; {@code pt} é o português de origem e o que fica quando falta tradução. */
  public static String t(String chave, String pt) {
    return t(chave, pt, null);
  }

  public static String t(String chave, String pt, Map<String, ?> vars) {
    if (!traduzindo()) return interpola(pt, vars);
    JsonValue v = busca(dicionario(), chave);
    return interpola(v != null && v.isString() ? v.asString() : pt, vars);
  }

  private static final Pattern VAR = Pattern.compile("\\{(\\w+)\\}");

  /** O interpola do JS: {nome} vira o valor; um nome sem valor fica como está. */
  static String interpola(String txt, Map<String, ?> vars) {
    if (vars == null || txt == null) return txt;
    Matcher m = VAR.matcher(txt);
    StringBuilder sb = new StringBuilder();
    while (m.find()) {
      Object v = vars.get(m.group(1));
      m.appendReplacement(sb, Matcher.quoteReplacement(v == null ? m.group() : comoJs(v)));
    }
    m.appendTail(sb);
    return sb.toString();
  }

  /** O String() do JS para números: 312, não 312.0. */
  static String comoJs(Object v) {
    if (v instanceof Double d && d == Math.rint(d) && !Double.isInfinite(d)) return String.valueOf(d.longValue());
    if (v instanceof Float f && f == Math.rint(f) && !Float.isInfinite(f)) return String.valueOf((long) (float) f);
    return String.valueOf(v);
  }

  /**
   * Sobrepõe a tradução a um objeto de conteúdo inteiro, sem tocar no
   * original: o localize do JS.
   */
  public static JsonValue localize(String prefixo, JsonValue pt) {
    if (!traduzindo()) return pt;
    JsonValue over = busca(dicionario(), prefixo);
    if (over == null) return pt;
    return funde(copia(pt), over);
  }

  /** Cópia funda, nó a nó (o JSON.parse(JSON.stringify()) do JS). */
  static JsonValue copia(JsonValue v) {
    JsonValue c;
    switch (v.type()) {
      case object, array -> {
        c = new JsonValue(v.type());
        for (JsonValue f = v.child; f != null; f = f.next) {
          JsonValue cf = copia(f);
          if (v.isObject()) c.addChild(f.name, cf);
          else c.addChild(cf);
        }
      }
      case stringValue -> c = new JsonValue(v.asString());
      case doubleValue -> c = new JsonValue(v.asDouble(), v.toString());
      case longValue -> c = new JsonValue(v.asLong(), v.toString());
      case booleanValue -> c = new JsonValue(v.asBoolean());
      default -> c = new JsonValue(JsonValue.ValueType.nullValue);
    }
    return c;
  }

  private static boolean objeto(JsonValue v) {
    // o typeof v === 'object' do JS: objeto ou lista, não nulo
    return v != null && (v.isObject() || v.isArray());
  }

  /** O funde do JS: listas por índice, objetos chave a chave, sem apagar irmãos. */
  static JsonValue funde(JsonValue alvo, JsonValue novo) {
    if (novo.isArray()) {
      if (alvo == null || !alvo.isArray()) return copia(novo);
      JsonValue saida = copia(alvo);
      int i = 0;
      for (JsonValue v = novo.child; v != null; v = v.next, i++) {
        if (v.isNull()) continue;
        JsonValue base = i < saida.size ? saida.get(i) : null;
        JsonValue valor = objeto(v) && objeto(base) ? funde(base, v) : copia(v);
        por(saida, i, null, valor);
      }
      return saida;
    }
    for (JsonValue v = novo.child; v != null; v = v.next) {
      String k = v.name;
      JsonValue valor;
      if (objeto(v)) {
        JsonValue base = alvo.get(k);
        if (v.isArray()) {
          valor = funde(base != null && base.isArray() ? base : new JsonValue(JsonValue.ValueType.array), v);
        } else {
          valor = funde(base != null && base.isObject() ? base : new JsonValue(JsonValue.ValueType.object), v);
        }
      } else {
        valor = copia(v);
      }
      por(alvo, -1, k, valor);
    }
    return alvo;
  }

  /** Põe {@code valor} no lugar do filho (por índice ou nome), mantendo a ordem; senão, no fim. */
  private static void por(JsonValue pai, int indice, String nome, JsonValue valor) {
    JsonValue velho = indice >= 0 ? (indice < pai.size ? pai.get(indice) : null) : pai.get(nome);
    if (velho == valor) return;
    valor.name = nome;
    valor.parent = pai;
    if (velho == null) {
      // além do fim de uma lista: o JS deixa buracos, que o JSON escreve como null
      while (indice > pai.size) pai.addChild(new JsonValue(JsonValue.ValueType.nullValue));
      valor.next = null;
      valor.prev = null;
      if (nome != null) pai.addChild(nome, valor);
      else pai.addChild(valor);
      return;
    }
    valor.prev = velho.prev;
    valor.next = velho.next;
    if (velho.prev != null) velho.prev.next = valor;
    else pai.child = valor;
    if (velho.next != null) velho.next.prev = valor;
  }
}
