package fronteiras.motor;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * O INGLÊS DO PC, contra o jogo aberto em inglês.
 *
 * <p>{@code cenas-en.json} foi gravado pelo {@code tools/textos-cenas.mjs}
 * com cada cena narrativa aberta com {@code ?lang=en}: o que o localize
 * devolveu e o HTML depois do init. O PC parte do mesmo português
 * ({@code cenas/NN.json}) e do mesmo dicionário ({@code i18n/en.json}) e
 * tem de chegar ao mesmo texto, objeto a objeto e seletor a seletor.
 */
class IdiomaEspelhoTest {

  private String antes;

  @BeforeEach
  void ingles() {
    antes = System.getProperty("jogo.idioma");
    System.setProperty("jogo.idioma", "en");
    Idioma.esquecer();
  }

  @AfterEach
  void limpar() {
    // volta ao que o Maven fixou (o português), para os outros testes
    if (antes == null) System.clearProperty("jogo.idioma");
    else System.setProperty("jogo.idioma", antes);
    Idioma.esquecer();
  }

  private static JsonValue ler(String recurso) throws IOException {
    try (InputStream in = IdiomaEspelhoTest.class.getResourceAsStream(recurso)) {
      assertNotNull(in, recurso + " ausente — rode node tools/textos-cenas.mjs --exportar");
      return new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
    }
  }

  @Test
  void asCenasNarrativasEmInglesSaoAsDoJogo() throws IOException {
    JsonValue en = ler("/cenas-en.json");
    List<String> falhas = new ArrayList<>();
    int objetos = 0, textos = 0;
    for (JsonValue cena = en.child; cena != null; cena = cena.next) {
      JsonValue pt = ler("/cenas/" + cena.name + ".json");
      for (JsonValue esperado = cena.get("localize").child; esperado != null; esperado = esperado.next) {
        JsonValue nosso = Idioma.localize(esperado.name, pt.get("localize").get(esperado.name));
        objetos++;
        String a = nosso.toJson(JsonWriter.OutputType.json), b = esperado.toJson(JsonWriter.OutputType.json);
        if (!a.equals(b)) falhas.add(cena.name + " " + esperado.name + ":\n    PC   " + a.substring(0, Math.min(300, a.length()))
            + "\n    jogo " + b.substring(0, Math.min(300, b.length())));
      }
      for (JsonValue esperado = cena.get("html").child; esperado != null; esperado = esperado.next) {
        if (esperado.isNull()) continue;
        String chave = pt.get("chaves").getString(esperado.name).replaceAll("#(html|title)$", "");
        String nosso = Idioma.t(chave, pt.get("html").getString(esperado.name));
        textos++;
        // o que o PC mostra é o texto plano: a marcação passa pelo mesmo plano() dos dois lados
        String a = TelaNarrativa.plano(nosso).replaceAll("\\s+", " ").trim();
        String b = TelaNarrativa.plano(esperado.asString()).replaceAll("\\s+", " ").trim();
        if (!a.equals(b)) falhas.add(cena.name + " " + esperado.name + ":\n    PC   " + a + "\n    jogo " + b);
      }
      if (!cena.get("gaveta").isNull()) {
        String g = Idioma.t(pt.getString("chaveGaveta"), pt.getString("gaveta"));
        if (!g.equals(cena.getString("gaveta"))) falhas.add(cena.name + " gaveta: " + g);
      }
    }
    assertTrue(objetos >= 5 && textos >= 50, objetos + " objetos, " + textos + " textos");
    assertTrue(falhas.isEmpty(), () -> falhas.size() + " diferença(s):\n  " + String.join("\n  ", falhas));
  }

  /**
   * Toda chave que o código do PC pede existe — no dicionário do jogo ou no
   * do PC —, e toda chave do dicionário do PC é usada. Uma chave escrita
   * errado cairia no português em silêncio; aqui ela quebra o teste.
   */
  @Test
  void asChavesDoCodigoExistem() throws IOException {
    JsonValue en = ler("/i18n/en.json");
    JsonValue pc = ler("/i18n/pc.en.json");
    java.util.regex.Pattern p = java.util.regex.Pattern.compile("Idioma\\.t\\(\"([\\w.]+)\"");
    java.util.Set<String> usadas = new java.util.TreeSet<>();
    try (var arquivos = java.nio.file.Files.list(java.nio.file.Path.of("src/main/java/fronteiras/motor"))) {
      for (java.nio.file.Path a : arquivos.toList()) {
        java.util.regex.Matcher m = p.matcher(java.nio.file.Files.readString(a));
        while (m.find()) if (!m.group(1).endsWith(".")) usadas.add(m.group(1));   // prefixo: montada abaixo
      }
    }
    // as que o código monta: por cena, lado, terreno, intensidade, prancha
    for (String c : new String[] {"01", "02", "03", "04", "05", "06", "11"}) usadas.add("cena." + c + ".nome");
    for (String l : new String[] {"colonial", "kaingang"}) usadas.add("s06.lado." + l);
    for (var t : fronteiras.sim.Config.Terreno.values()) usadas.add("terreno." + t.chaveJs());
    for (var i : fronteiras.sim.Fase1.Intensidade.values()) usadas.add("f1.nivel." + i.name().toLowerCase(java.util.Locale.ROOT));
    for (String k : new String[] {"antesDaCoroa", "jesuitas", "duasCoroas", "botelho", "rio1808", "cartas",
        "cartaRegia", "comandante", "mapa"}) {
      usadas.add("abertura.legenda." + k);
    }
    List<String> faltam = new ArrayList<>();
    for (String k : usadas) {
      JsonValue v = Idioma.busca(k.startsWith("pc.") ? pc : en, k);
      if (v == null || !v.isString()) faltam.add(k);
    }
    assertTrue(usadas.size() > 150, usadas.size() + " chaves");
    assertTrue(faltam.isEmpty(), "chaves sem tradução: " + faltam);
    List<String> sobram = new ArrayList<>();
    for (JsonValue v = pc.get("pc").child; v != null; v = v.next) if (!usadas.contains("pc." + v.name)) sobram.add(v.name);
    assertTrue(sobram.isEmpty(), "no pc.en.json sem uso: " + sobram);
  }

  @Test
  void semTraducaoFicaOPortugues() {
    assertEquals("texto de origem", Idioma.t("nao.existe", "texto de origem"));
    assertEquals("312 de alimento", Idioma.t("nao.existe", "{v} de alimento", Map.of("v", 312.0)));
    assertEquals("{w} fica", Idioma.t("nao.existe", "{w} fica", Map.of("v", 1)));
    System.setProperty("jogo.idioma", "pt");
    Idioma.esquecer();
    assertFalse(Idioma.traduzindo());
    assertEquals("Decisão 1 — a colheita", Idioma.t("gaveta.s01", "Decisão 1 — a colheita"));
  }

  @Test
  void aFusaoEPorIndice() {
    JsonValue pt = new JsonReader().parse("{\"a\":[{\"id\":\"x\",\"txt\":\"um\"},{\"id\":\"y\",\"txt\":\"dois\"}],\"n\":3}");
    JsonValue en = new JsonReader().parse("{\"a\":[{\"txt\":\"one\"}],\"m\":\"new\"}");
    JsonValue r = Idioma.funde(Idioma.copia(pt), en);
    assertEquals("{\"a\":[{\"id\":\"x\",\"txt\":\"one\"},{\"id\":\"y\",\"txt\":\"dois\"}],\"n\":3,\"m\":\"new\"}",
        r.toJson(JsonWriter.OutputType.json));
  }
}
