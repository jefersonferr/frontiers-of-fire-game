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
  private final Runnable iniciarFase1;
  private float[] botaoFase1;
  private SpriteBatch lote;
  private BitmapFont titulo, data, nome, tag, botao;
  private final List<float[]> alvos = new ArrayList<>();   // x, y, w, h, grupo, opção
  private float[] botaoIniciar;

  public Menu(Tela tela, Consumer<Config> iniciar, Runnable iniciarFase1) {
    this.tela = tela;
    this.iniciar = iniciar;
    this.iniciarFase1 = iniciarFase1;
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
    Config.Terreno t = Config.Terreno.values()[escolha[1]];
    Lado l = escolha[2] == 0 ? Lado.COLONIAL : Lado.KAINGANG;
    return new Config(t, l, d, semente);
  }

  private void comecar() {
    iniciar.accept(config(System.nanoTime()));
  }

  @Override
  public boolean keyDown(int k) {
    switch (k) {
      case Input.Keys.UP -> grupo = (grupo + GRUPOS.length - 1) % GRUPOS.length;
      case Input.Keys.DOWN -> grupo = (grupo + 1) % GRUPOS.length;
      case Input.Keys.LEFT -> escolha[grupo] = (escolha[grupo] + OPCOES[grupo].length - 1) % OPCOES[grupo].length;
      case Input.Keys.RIGHT -> escolha[grupo] = (escolha[grupo] + 1) % OPCOES[grupo].length;
      case Input.Keys.ENTER, Input.Keys.NUMPAD_ENTER -> comecar();
      case Input.Keys.F -> iniciarFase1.run();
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
    float[] f1 = botaoFase1;
    if (f1 != null && v[0] >= f1[0] && v[0] <= f1[0] + f1[2] && v[1] >= f1[1] && v[1] <= f1[1] + f1[3]) {
      iniciarFase1.run();
      return true;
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
    for (int gi = 0; gi < GRUPOS.length; gi++) {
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
    // A FASE 1, antes da batalha: a marcha de Curitiba a São Felipe. O que
    // se forja na ferraria dela (as espadas) chega à batalha.
    float bh = 64, by = py + ph - bh - 40, fw = 380, fx = px + 40;
    g.fillStyle(WOOD_DARK, 1);
    g.fillRect(fx, by, fw, bh);
    g.lineStyle(1, BRASS, 1);
    g.strokeRect(fx, by, fw, bh);
    botaoFase1 = new float[] {fx, by, fw, bh};
    ts.add(new Texto(botao, "Fase 1: a marcha", fx + 24, by + 8, CREAM));
    ts.add(new Texto(tag, "Curityba a São Felipe, 1809 · tecla F", fx + 24, by + 40, CREAM_DIM));
    float bx = fx + fw + 12, bw = pw - 80 - fw - 12;
    g.fillStyle(BRASS, 1);
    g.fillRect(bx, by, bw, bh);
    g.lineStyle(1, BRASS_LIGHT, 1);
    g.strokeRect(bx, by, bw, bh);
    botaoIniciar = new float[] {bx, by, bw, bh};
    ts.add(new Texto(botao, "Iniciar a batalha", bx + 24, by + 16, INK));
    String espadas = Campanha.tecnologias().contains("espadas") ? " · com as espadas da Fase 1" : "";
    ts.add(new Texto(tag, "setas escolhem · Enter inicia a batalha · F a Fase 1 · A revê a abertura · M música · Esc sai"
        + espadas, px + 40, by - 34, CREAM_DIM));
    sr.end();
    lote.begin();
    for (Texto t : ts) {
      t.f().setColor(new Color(((t.cor() >> 16) & 0xff) / 255f, ((t.cor() >> 8) & 0xff) / 255f,
          (t.cor() & 0xff) / 255f, 1));
      t.f().draw(lote, t.s(), t.x(), t.y());
    }
    lote.end();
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
