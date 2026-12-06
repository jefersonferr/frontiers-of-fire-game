package fronteiras.motor;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * RETRATO — o estado do mundo num quadro, do jeito que o desenho precisa.
 *
 * É a fronteira entre a regra e a tela. O Mundo desenha um Retrato e não
 * sabe de onde ele veio: no espelho, ele é exportado do jogo real no
 * navegador; no jogo, vai ser preenchido pelo núcleo (fronteiras.sim).
 * Com isso o desenho é verificado contra o jogo de verdade ANTES de o
 * núcleo ter combate — as unidades do JS nascem com Math.random, e nenhum
 * motor reproduziria as mesmas posições; o retrato contorna isso.
 *
 * Os nomes dos campos são os do JS, para a comparação lado a lado.
 */
public final class Retrato {

  public record Ponto(double x, double y) {
  }

  public record Trecho(double x, double y0, double y1, double hp, double maxHp,
                       boolean breached) {
  }

  public record Peca(Ponto p0, Ponto p1, double altura, double d) {
  }

  public record Frente(String tipo, double x, double y, double amount, double maxAmount,
                       int variante, int id, double maduro) {
  }

  public record Oca(double x, double y, int variante) {
  }

  public record Lobo(double x, double y, double fase, double dir) {
  }

  public record Unidade(int id, String team, String kind, double x, double y, double hp,
                        double maxHp, boolean alive, boolean hidden, double carrying,
                        String carryType, double arrivalDelay, double tiros,
                        double formandoRestante, double formandoTotal, int variante) {
    public boolean formando() {
      return formandoTotal > 0;
    }
  }

  public double elapsed;
  public String lado;
  public List<Integer> selecionados = new ArrayList<>();
  public List<Trecho> muralha = new ArrayList<>();
  public Ponto portaoA, portaoB;
  public double portaoAbertura;
  public boolean portaoRealce;
  public List<Peca> pecas = new ArrayList<>();
  public List<Frente> frentes = new ArrayList<>();
  public Ponto aldeia, fogueiraAldeia;
  public List<Oca> ocas = new ArrayList<>();
  public double lenhaAldeia;
  public Ponto paiol, capela;
  public List<Ponto> barracas = new ArrayList<>();
  public List<Ponto> fogueiras = new ArrayList<>();
  public double lenha;
  public List<Lobo> lobos = new ArrayList<>();
  public List<Unidade> unidades = new ArrayList<>();

  private static Ponto ponto(JsonValue v) {
    return (v == null || v.isNull()) ? null : new Ponto(v.getDouble("x"), v.getDouble("y"));
  }

  public static Retrato ler(String arquivo) {
    JsonValue v;
    try {
      v = new JsonReader().parse(Files.readString(Path.of(arquivo)));
    } catch (IOException e) {
      throw new IllegalStateException("não li o retrato " + arquivo, e);
    }
    Retrato r = new Retrato();
    r.elapsed = v.getDouble("elapsed");
    r.lado = v.getString("lado");
    for (JsonValue s = v.get("selecionados").child; s != null; s = s.next) {
      r.selecionados.add(s.asInt());
    }
    for (JsonValue t = v.get("muralha").child; t != null; t = t.next) {
      r.muralha.add(new Trecho(t.getDouble("x"), t.getDouble("y0"), t.getDouble("y1"),
          t.getDouble("hp"), t.getDouble("maxHp"), t.getBoolean("breached")));
    }
    JsonValue p = v.get("portao");
    r.portaoA = ponto(p.get("a"));
    r.portaoB = ponto(p.get("b"));
    r.portaoAbertura = p.getDouble("abertura");
    r.portaoRealce = p.getBoolean("realce");
    for (JsonValue c = v.get("pecas").child; c != null; c = c.next) {
      r.pecas.add(new Peca(ponto(c.get("p0")), ponto(c.get("p1")), c.getDouble("altura"),
          c.getDouble("d")));
    }
    for (JsonValue f = v.get("frentes").child; f != null; f = f.next) {
      r.frentes.add(new Frente(f.getString("tipo"), f.getDouble("x"), f.getDouble("y"),
          f.getDouble("amount"), f.getDouble("maxAmount"), f.getInt("variante", 0),
          f.getInt("id"), f.getDouble("maduro", 1)));
    }
    r.aldeia = ponto(v.get("aldeia"));
    r.fogueiraAldeia = ponto(v.get("fogueiraAldeia"));
    for (JsonValue o = v.get("ocas").child; o != null; o = o.next) {
      r.ocas.add(new Oca(o.getDouble("x"), o.getDouble("y"), o.getInt("variante", 0)));
    }
    r.lenhaAldeia = v.getDouble("lenhaAldeia");
    r.paiol = ponto(v.get("paiol"));
    r.capela = ponto(v.get("capela"));
    for (JsonValue b = v.get("barracas").child; b != null; b = b.next) {
      r.barracas.add(ponto(b));
    }
    for (JsonValue b = v.get("fogueiras").child; b != null; b = b.next) {
      r.fogueiras.add(ponto(b));
    }
    r.lenha = v.getDouble("lenha");
    for (JsonValue l = v.get("lobos").child; l != null; l = l.next) {
      r.lobos.add(new Lobo(l.getDouble("x"), l.getDouble("y"), l.getDouble("fase", 0),
          l.getDouble("dir", 0)));
    }
    for (JsonValue u = v.get("unidades").child; u != null; u = u.next) {
      JsonValue fo = u.get("formando");
      boolean temF = fo != null && !fo.isNull();
      r.unidades.add(new Unidade(u.getInt("id"), u.getString("team"), u.getString("kind"),
          u.getDouble("x"), u.getDouble("y"), u.getDouble("hp"), u.getDouble("maxHp"),
          u.getBoolean("alive"), u.getBoolean("hidden", false), u.getDouble("carrying", 0),
          u.getString("carryType", ""), u.getDouble("arrivalDelay", 0), u.getDouble("tiros", 0),
          temF ? fo.getDouble("restante") : 0, temF ? fo.getDouble("total") : 0,
          u.getInt("variante", 0)));
    }
    return r;
  }
}
