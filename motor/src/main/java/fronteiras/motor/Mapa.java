package fronteiras.motor;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * O MAPA DA BATALHA, como dado.
 *
 * O cenário da cena 06 não sai de uma função só: spawnCenario semeia a
 * mata, e depois outras etapas tiram árvore do leito do rio, abrem
 * clareira para as frentes, assentam o vau. Reproduzir esse encadeamento
 * em Java para bater pixel a pixel seria uma segunda cópia de dezenas de
 * regras de layout — a cópia que apodrece.
 *
 * Em vez disso o mapa é exportado do jogo real (tools/espelho-campo.mjs
 * --exportar) para mapa-batalha.json, e o mesmo espelho reexporta a cada
 * rodada e FALHA se o arquivo commitado divergir do que o jogo gera hoje.
 * É como um jogo de PC guarda uma fase: dado, não código. E a paridade é
 * garantida por teste, não por esperança.
 */
public final class Mapa {

  public record Ponto(double x, double y) {
  }

  public record Lagoa(double x, double y, double rx, double ry) {
  }

  public record Vau(Ponto a, Ponto b, double variante) {
  }

  /** Árvore, moita ou pedra: só paisagem e obstáculo, não fonte de trabalho. */
  public record Item(String tipo, double x, double y, double h, int variante) {
  }

  public final String terreno;
  public final double fx, fy, fw, fh;
  public final List<Ponto> riacho;
  public final Lagoa lagoa;
  public final List<Vau> vaus;
  public final List<Item> cenario;
  /** A câmera com que a batalha começa, já limitada e arredondada. */
  public final double camX, camY;

  // A mobília fixa: o que o jogo monta uma vez e o núcleo não modela.
  public final Retrato.Ponto paiol, capela, aldeia, fogueiraAldeia, portaoA, portaoB;
  public final List<Retrato.Ponto> barracas = new ArrayList<>();
  public final List<Retrato.Ponto> fogueiras = new ArrayList<>();
  public final List<Retrato.Oca> ocas = new ArrayList<>();
  public final List<Retrato.Peca> pecas = new ArrayList<>();
  /** Os trechos da muralha, inteiros: o dano é do núcleo, quando houver combate. */
  public final List<Retrato.Trecho> muralha = new ArrayList<>();

  private Mapa(JsonValue v) {
    terreno = v.getString("terreno");
    JsonValue f = v.get("fortim");
    fx = f.getDouble("x");
    fy = f.getDouble("y");
    fw = f.getDouble("w");
    fh = f.getDouble("h");
    riacho = new ArrayList<>();
    if (v.get("riacho") != null && !v.get("riacho").isNull()) {
      for (JsonValue p = v.get("riacho").child; p != null; p = p.next) {
        riacho.add(new Ponto(p.getDouble("x"), p.getDouble("y")));
      }
    }
    JsonValue l = v.get("lagoa");
    lagoa = (l == null || l.isNull()) ? null
        : new Lagoa(l.getDouble("x"), l.getDouble("y"), l.getDouble("rx"), l.getDouble("ry"));
    vaus = new ArrayList<>();
    if (v.get("vaus") != null && !v.get("vaus").isNull()) {
      for (JsonValue u = v.get("vaus").child; u != null; u = u.next) {
        JsonValue a = u.get("a"), b = u.get("b");
        vaus.add(new Vau(new Ponto(a.getDouble("x"), a.getDouble("y")),
            new Ponto(b.getDouble("x"), b.getDouble("y")), u.getDouble("variante", 0)));
      }
    }
    cenario = new ArrayList<>();
    for (JsonValue o = v.get("cenario").child; o != null; o = o.next) {
      cenario.add(new Item(o.getString("tipo"), o.getDouble("x"), o.getDouble("y"),
          o.getDouble("h"), o.getInt("variante")));
    }
    JsonValue c = v.get("camera");
    camX = c.getDouble("x");
    camY = c.getDouble("y");

    paiol = pto(v.get("paiol"));
    capela = pto(v.get("capela"));
    aldeia = pto(v.get("aldeia"));
    fogueiraAldeia = pto(v.get("fogueiraAldeia"));
    portaoA = pto(v.get("portao").get("a"));
    portaoB = pto(v.get("portao").get("b"));
    for (JsonValue b = v.get("barracas").child; b != null; b = b.next) {
      barracas.add(pto(b));
    }
    for (JsonValue b = v.get("fogueiras").child; b != null; b = b.next) {
      fogueiras.add(pto(b));
    }
    for (JsonValue o = v.get("ocas").child; o != null; o = o.next) {
      ocas.add(new Retrato.Oca(o.getDouble("x"), o.getDouble("y"), o.getInt("variante", 0)));
    }
    for (JsonValue k = v.get("pecas").child; k != null; k = k.next) {
      pecas.add(new Retrato.Peca(pto(k.get("p0")), pto(k.get("p1")), k.getDouble("altura"),
          k.getDouble("d")));
    }
    for (JsonValue t = v.get("muralha").child; t != null; t = t.next) {
      double hp = t.getDouble("maxHp");
      muralha.add(new Retrato.Trecho(t.getDouble("x"), t.getDouble("y0"), t.getDouble("y1"),
          hp, hp, false));
    }
  }

  private static Retrato.Ponto pto(JsonValue v) {
    return (v == null || v.isNull()) ? null : new Retrato.Ponto(v.getDouble("x"), v.getDouble("y"));
  }

  private static Mapa daBatalha;

  /** O mapa da cena 06, lido uma vez do classpath. */
  public static synchronized Mapa daBatalha() {
    if (daBatalha == null) {
      try (InputStream in = Mapa.class.getResourceAsStream("/mapa-batalha.json")) {
        if (in == null) {
          throw new IllegalStateException("mapa-batalha.json não está no classpath — "
              + "rode tools/espelho-campo.mjs --exportar");
        }
        daBatalha = new Mapa(new JsonReader().parse(
            new String(in.readAllBytes(), StandardCharsets.UTF_8)));
      } catch (IOException e) {
        throw new IllegalStateException("não li mapa-batalha.json", e);
      }
    }
    return daBatalha;
  }
}
