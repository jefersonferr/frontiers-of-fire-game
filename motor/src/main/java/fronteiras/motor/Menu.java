package fronteiras.motor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import fronteiras.sim.Config;
import fronteiras.sim.Heranca;
import fronteiras.sim.Lado;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A TELA ANTES DA BATALHA — o painel de configuração da cena 06: a
 * dificuldade (Fácil, Médio, Difícil), o terreno tático da Decisão 5 e o
 * lado da Decisão 6, com os textos do jogo, e "Iniciar a batalha".
 *
 * <p>Teclado: setas para cima e para baixo trocam de grupo, esquerda e
 * direita trocam de opção, Enter inicia.
 */
public final class Menu extends InputAdapter {

  private static final int WOOD = 0x3a2814, WOOD_DARK = 0x201509, BRASS = 0xb0863e;
  private static final int BRASS_LIGHT = 0xe0bb6f, INK = 0x241a0e, CREAM = 0xf1e6c8, CREAM_DIM = 0xc9b98e;

  private record Opcao(String nome, String tag) {
  }

  private static final String[] GRUPOS = {"Dificuldade", "Terreno tático (Decisão 5)", "Seu lado (Decisão 6)"};
  private static final Opcao[][] OPCOES = {
      {new Opcao("Fácil", null), new Opcao("Médio", null), new Opcao("Difícil", null)},
      {new Opcao("Campo aberto", "Sem bônus defensivo — mais linhas de ataque"),
          new Opcao("Alto defensável", "Defensores com bônus de dano recebido menor"),
          new Opcao("Dois postos", "Defesa dividida — metade da guarnição chega com atraso")},
      {new Opcao("Defender o fortim", "Você comanda soldados, milicianos e os trabalhadores dentro da paliçada"),
          new Opcao("Atacar o fortim", "Você comanda o grupo escondido em algum ponto do mapa")}};

  /** O que está escolhido em cada grupo; começa como o jogo: médio, alto defensável, fortim. */
  private final int[] escolha = {1, 1, 0};
  private int grupo;
  private final Tela tela;
  private final Consumer<Config> iniciar;
  private final Runnable voltar;
  private SpriteBatch lote;
  private BitmapFont titulo, data, nome, tag, botao;
  private final List<float[]> alvos = new ArrayList<>();   // x, y, w, h, grupo, opção
  private float[] botaoIniciar;

  /** @param voltar o Esc: volta ao mapa da campanha */
  public Menu(Tela tela, Consumer<Config> iniciar, Runnable voltar) {
    this.tela = tela;
    this.iniciar = iniciar;
    this.voltar = voltar;
  }

  public void criar(OrthographicCamera ortho) {
    lote = new SpriteBatch();
    lote.setProjectionMatrix(ortho.combined);
    String acentos = "áàâãéêíóôõúüçÁÀÂÃÉÊÍÓÔÕÚÇ—–·×";
    FreeTypeFontGenerator fell = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/IMFellEnglishSC.ttf"));
    FreeTypeFontGenerator gara = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/EBGaramond.ttf"));
    titulo = Hud.fonte(fell, 54, acentos);
    data = Hud.fonte(gara, 24, acentos);
    nome = Hud.fonte(gara, 22, acentos);
    tag = Hud.fonte(gara, 17, acentos);
    botao = Hud.fonte(fell, 28, acentos);
    fell.dispose();
    gara.dispose();
  }

  /** A configuração escolhida, com a semente da partida. */
  public Config config(long semente) {
    Config.Dificuldade d = Config.Dificuldade.values()[escolha[0]];
    Config.Terreno th = terrenoHerdado();
    Config.Terreno t = th != null ? th : Config.Terreno.values()[escolha[1]];
    Lado herdado = ladoHerdado();
    Lado l = herdado != null ? herdado : escolha[2] == 0 ? Lado.COLONIAL : Lado.KAINGANG;
    return new Config(t, l, d, semente);
  }

  /**
   * O LADO QUE A PARTIDA JÁ DECIDIU, na Decisão 6 (cena 05) — o
   * aplicarEstadoHerdado da cena 06: o que já foi decidido não se pergunta
   * de novo.
   */
  static Lado ladoHerdado() {
    Progresso.Escolha e = Progresso.escolhaDe("05");
    if (e == null || e.lado() == null) return null;
    return "kaingang".equals(e.lado()) ? Lado.KAINGANG : Lado.COLONIAL;
  }

  /**
   * O TERRENO DA DECISÃO 5 (cena 04): o TERRENO_POR_ESCOLHA do state.js. Só
   * a leitura colonial escolhe terreno; a Kaingang registra posição e corte
   * de suprimento, que não viram terreno — e aí nada se herda.
   */
  static Config.Terreno terrenoHerdado() {
    Progresso.Escolha e = Progresso.escolhaDe("04");
    if (e == null) return null;
    return switch (e.id()) {
      case "campo" -> Config.Terreno.CAMPO_ABERTO;
      case "alto" -> Config.Terreno.ALTO_DEFENSAVEL;
      case "dois_postos" -> Config.Terreno.DOIS_POSTOS;
      default -> null;
    };
  }

  /** Os grupos que ainda se perguntam, na ordem: o que veio da partida não se pergunta. */
  private List<Integer> grupos() {
    List<Integer> l = new ArrayList<>(List.of(0));
    if (terrenoHerdado() == null) l.add(1);
    if (ladoHerdado() == null) l.add(2);
    return l;
  }

  /** O grupo vizinho entre os que ainda se perguntam. */
  private int vizinho(int passo) {
    List<Integer> gs = grupos();
    int i = Math.max(0, gs.indexOf(grupo));
    return gs.get((i + passo + gs.size()) % gs.size());
  }

  private void comecar() {
    iniciar.accept(config(System.nanoTime()));
  }

  @Override
  public boolean keyDown(int k) {
    switch (k) {
      case Input.Keys.UP -> grupo = vizinho(-1);
      case Input.Keys.DOWN -> grupo = vizinho(1);
      case Input.Keys.LEFT -> escolha[grupo] = (escolha[grupo] + OPCOES[grupo].length - 1) % OPCOES[grupo].length;
      case Input.Keys.RIGHT -> escolha[grupo] = (escolha[grupo] + 1) % OPCOES[grupo].length;
      case Input.Keys.ENTER, Input.Keys.NUMPAD_ENTER -> comecar();
      case Input.Keys.ESCAPE -> voltar.run();
      default -> {
        return false;
      }
    }
    return true;
  }

  @Override
  public boolean touchUp(int wx, int wy, int pointer, int bt) {
    if (bt != Input.Buttons.LEFT) return false;
    double[] v = tela.paraVirtual(wx, wy);
    for (float[] a : alvos) {
      if (v[0] >= a[0] && v[0] <= a[0] + a[2] && v[1] >= a[1] && v[1] <= a[1] + a[3]) {
        grupo = (int) a[4];
        escolha[grupo] = (int) a[5];
        return true;
      }
    }
    float[] b = botaoIniciar;
    if (b != null && v[0] >= b[0] && v[0] <= b[0] + b[2] && v[1] >= b[1] && v[1] <= b[1] + b[3]) {
      comecar();
      return true;
    }
    return false;
  }

  private record Texto(BitmapFont f, String s, float x, float y, int cor) {
  }

  public void desenhar(ShapeRenderer sr, Pincel g) {
    alvos.clear();
    List<Texto> ts = new ArrayList<>();
    sr.begin(ShapeRenderer.ShapeType.Filled);
    g.fillStyle(WOOD_DARK, 1);
    g.fillRect(0, 0, Campo.VIEW_W, Campo.VIEW_H);
    float pw = 980, px = (Campo.VIEW_W - pw) / 2, py = 60, ph = 780;
    g.fillStyle(WOOD, 1);
    g.fillRect(px, py, pw, ph);
    g.lineStyle(2, BRASS, 1);
    g.strokeRect(px, py, pw, ph);
    ts.add(new Texto(titulo, "Fortim Atalaia", px + 40, py + 30, BRASS_LIGHT));
    ts.add(new Texto(data, "29 de agosto de 1810", px + 44, py + 98, CREAM_DIM));

    float y = py + 160;
    if (!grupos().contains(grupo)) grupo = 0;
    for (int gi : grupos()) {
      ts.add(new Texto(nome, GRUPOS[gi], px + 40, y, gi == grupo ? BRASS_LIGHT : CREAM_DIM));
      y += 36;
      Opcao[] os = OPCOES[gi];
      float gap = 8, bw = (pw - 80 - gap * (os.length - 1)) / os.length;
      float bh = os[0].tag() == null ? 48 : 84;
      for (int oi = 0; oi < os.length; oi++) {
        float bx = px + 40 + oi * (bw + gap);
        boolean ativo = escolha[gi] == oi;
        g.fillStyle(ativo ? BRASS : WOOD_DARK, 1);
        g.fillRect(bx, y, bw, bh);
        g.lineStyle(ativo ? 2 : 1, ativo ? BRASS_LIGHT : BRASS, 1);
        g.strokeRect(bx, y, bw, bh);
        ts.add(new Texto(nome, os[oi].nome(), bx + 12, y + 10, ativo ? INK : CREAM));
        if (os[oi].tag() != null) {
          // a quebra acompanha a largura da caixa (eram 34 letras fixas, e a
          // caixa larga de "Defender o fortim" transbordava numa terceira linha)
          ts.add(new Texto(tag, quebrar(os[oi].tag(), (int) (bw / 8.6f)), bx + 12, y + 40, ativo ? INK : CREAM_DIM));
        }
        alvos.add(new float[] {bx, y, bw, bh, gi, oi});
      }
      y += bh + 30;
    }
    // O QUE JÁ FOI DECIDIDO NÃO SE PERGUNTA DE NOVO: fica só o que a partida trouxe, em texto
    List<String> partes = new ArrayList<>();
    Config.Terreno th = terrenoHerdado();
    if (th != null) partes.add("terreno " + OPCOES[1][th.ordinal()].nome().toLowerCase() + ", da Decisão 5");
    Lado herdado = ladoHerdado();
    if (herdado != null) {
      partes.add("lado " + (herdado == Lado.KAINGANG ? "parcialidades Kaingang" : "expedição colonial")
          + ", da Decisão 6");
    }
    if (!partes.isEmpty()) {
      ts.add(new Texto(nome, "Da sua partida: " + String.join(" e ", partes) + ".", px + 40, y, BRASS_LIGHT));
      // e, se as cenas narrativas foram jogadas, o que elas deixaram (o textoDaHeranca)
      Heranca h = Heranca.de(Progresso.escolhas());
      if (h.jogou()) {
        float ly = y + 34;
        for (String linha : linhasDaHeranca(h)) {
          ts.add(new Texto(tag, "·  " + linha, px + 52, ly, CREAM_DIM));
          ly += 23;
        }
      }
    }
    float bh = 64, by = py + ph - bh - 40, bx = px + 40, bw = pw - 80;
    g.fillStyle(BRASS, 1);
    g.fillRect(bx, by, bw, bh);
    g.lineStyle(1, BRASS_LIGHT, 1);
    g.strokeRect(bx, by, bw, bh);
    botaoIniciar = new float[] {bx, by, bw, bh};
    ts.add(new Texto(botao, "Iniciar a batalha", bx + 24, by + 16, INK));
    // o que se forjou na ferraria da Fase 1 chega à batalha
    String espadas = Progresso.tecnologias().contains("espadas")
        ? " · os dragões trazem as espadas forjadas na Fase 1" : "";
    ts.add(new Texto(tag, "setas escolhem · Enter inicia · M música · Esc volta ao mapa" + espadas,
        px + 40, by - 34, CREAM_DIM));
    sr.end();
    lote.begin();
    for (Texto t : ts) {
      t.f().setColor(new Color(((t.cor() >> 16) & 0xff) / 255f, ((t.cor() >> 8) & 0xff) / 255f,
          (t.cor() & 0xff) / 255f, 1));
      t.f().draw(lote, t.s(), t.x(), t.y());
    }
    lote.end();
  }

  /**
   * O {@code textoDaHeranca} da cena 06: o que a partida deixou para a
   * batalha, em frases — um medidor acima de 58 é "alto", abaixo de 42
   * "baixo"; a força do assalto só aparece se mudou.
   */
  static List<String> linhasDaHeranca(Heranca h) {
    List<String> l = new ArrayList<>();
    l.add(fmt(h.alimentoInicial()) + " de alimento já no paiol, do milho salvo na Decisão 1");
    l.add(fmt(h.madeiraInicial()) + " de madeira em estoque, pelo suprimento da Decisão 5");
    l.add(h.sementesIniciais() + " sementes guardadas da mesma roça — dá para " + (h.sementesIniciais() / 4)
        + " talhões");
    l.add(cmp(h.tensao(), "Tropa tensa: a guarnição persegue mais longe do posto",
        "Tropa calma: a guarnição segura a linha da muralha", "Tropa em tensão comum"));
    l.add(cmp(h.informacao(), "A vigia sabe de onde vem: enxerga mais longe da torre",
        "Pouca informação: a coluna só é avistada de perto", "Informação comum sobre o que vem pelo mato"));
    l.add(cmp(h.confianca(), "O assalto demora mais a vir", "O assalto vem mais cedo",
        "O assalto vem no tempo esperado"));
    l.add(cmp(h.autoridade(), "Milicianos e trabalhadores aguentam mais", "Milicianos e trabalhadores cedem antes",
        "Milicianos e trabalhadores no normal"));
    long fa = Math.round((h.forcaAtaque() - 1) * 100);
    if (fa != 0) l.add(fa > 0 ? "O assalto vem " + fa + "% maior" : "O assalto vem " + -fa + "% menor");
    return l;
  }

  private static String cmp(double v, String alto, String baixo, String neutro) {
    return v > 58 ? alto : v < 42 ? baixo : neutro;
  }

  private static String fmt(double v) {
    return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
  }

  /** Quebra o texto em linhas de até n caracteres, nas palavras. */
  private static String quebrar(String s, int n) {
    StringBuilder out = new StringBuilder();
    int linha = 0;
    for (String w : s.split(" ")) {
      if (linha > 0 && linha + 1 + w.length() > n) { out.append('\n'); linha = 0; }
      else if (linha > 0) { out.append(' '); linha++; }
      out.append(w);
      linha += w.length();
    }
    return out.toString();
  }

  public void dispose() {
    if (lote != null) lote.dispose();
    for (BitmapFont f : new BitmapFont[] {titulo, data, nome, tag, botao}) if (f != null) f.dispose();
  }
}
