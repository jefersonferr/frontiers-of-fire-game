package fronteiras.motor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import fronteiras.sim.Batalha;
import fronteiras.sim.Lado;
import fronteiras.sim.Receita;
import fronteiras.sim.Terreno;
import fronteiras.sim.Tipo;
import fronteiras.sim.Unidade;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * O HUD DA BATALHA, desenhado: a barra de cima e o rodapé da seleção, como
 * o HTML da cena 06 — os mesmos chips, os mesmos botões, as mesmas regras
 * de quando cada um aparece e quando fica desabilitado (atualizarBotoes),
 * nas fontes do jogo (IM Fell English SC e EB Garamond, OFL).
 *
 * <p>Os botões chamam as mesmas portas do núcleo que o Comando e os
 * espelhos usam. O que o jogo diz com emoji (🪵 🌽 🌱) aqui vai por
 * extenso: as fontes do jogo não têm esses desenhos.
 */
public final class Hud extends InputAdapter {

  // a paleta do ui.css
  private static final int WOOD_DARK = 0x201509, BRASS = 0xb0863e, BRASS_LIGHT = 0xe0bb6f;
  private static final int INK = 0x241a0e, CREAM = 0xf1e6c8, CREAM_DIM = 0xc9b98e;
  private static final int CHIP = 0x181006, FOME = 0x601e0c, FOME_BORDA = 0xc9603a;

  private final Batalha b;
  private final Comando c;
  private final Tela tela;
  private SpriteBatch lote;
  private BitmapFont rotulo, valor, botao, titulo;
  private final GlyphLayout medida = new GlyphLayout();
  /** Os botões do quadro, para o clique saber o que está onde. */
  private final List<Botao> botoes = new ArrayList<>();
  public boolean pausado;

  private record Botao(float x, float y, float w, float h, String nome, String custo,
                       boolean ativo, boolean armado, Runnable acao) {
    boolean contem(double px, double py) {
      return px >= x && px <= x + w && py >= y && py <= y + h;
    }
  }

  public Hud(Batalha b, Comando c, Tela tela) {
    this.b = b;
    this.c = c;
    this.tela = tela;
  }

  /** Gera as fontes: precisa do GL, por isso fora do construtor. */
  public void criar(OrthographicCamera ortho) {
    lote = new SpriteBatch();
    lote.setProjectionMatrix(ortho.combined);
    String acentos = "áàâãéêíóôõúüçÁÀÂÃÉÊÍÓÔÕÚÇ—–·×";
    FreeTypeFontGenerator fell = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/IMFellEnglishSC.ttf"));
    FreeTypeFontGenerator gara = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/EBGaramond.ttf"));
    rotulo = fonte(gara, 15, acentos);
    valor = fonte(fell, 20, acentos);
    botao = fonte(fell, 16, acentos);
    titulo = fonte(fell, 34, acentos);
    fell.dispose();
    gara.dispose();
  }

  private static BitmapFont fonte(FreeTypeFontGenerator g, int px, String extra) {
    FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
    p.size = px;
    p.flip = true;   // a câmera é de Y para baixo, como a tela do jogo
    p.characters = FreeTypeFontGenerator.DEFAULT_CHARS + extra;
    p.minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
    p.magFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
    return g.generateFont(p);
  }

  // ------------------------------------------------------------ entrada

  @Override
  public boolean touchDown(int wx, int wy, int pointer, int bt) {
    if (bt != Input.Buttons.LEFT || tela == null) return false;
    double[] v = tela.paraVirtual(wx, wy);
    return dentroDeBotao(v[0], v[1]) != null || sobreOHud(v[0], v[1]);
  }

  @Override
  public boolean touchUp(int wx, int wy, int pointer, int bt) {
    if (bt != Input.Buttons.LEFT || tela == null) return false;
    double[] v = tela.paraVirtual(wx, wy);
    return clicar(v[0], v[1]);
  }

  /** Um clique em tela virtual: true se o HUD o tomou para si. */
  public boolean clicar(double px, double py) {
    Botao bt = dentroDeBotao(px, py);
    if (bt != null) {
      if (bt.ativo()) bt.acao().run();
      return true;
    }
    return sobreOHud(px, py);
  }

  private Botao dentroDeBotao(double px, double py) {
    for (Botao bt : botoes) if (bt.contem(px, py)) return bt;
    return null;
  }

  private float rodapeY = Float.MAX_VALUE;

  private boolean sobreOHud(double px, double py) {
    return py < 64 || py >= rodapeY;
  }

  // ------------------------------------------------------------ desenho

  /** Desenha tudo; o ShapeRenderer chega encerrado e sai encerrado. */
  public void desenhar(ShapeRenderer sr, Pincel g) {
    botoes.clear();
    List<Texto> textos = new ArrayList<>();
    sr.begin(ShapeRenderer.ShapeType.Filled);
    barraDeCima(g, textos);
    rodape(g, textos);
    desfecho(g, textos);
    sr.end();
    lote.begin();
    for (Texto t : textos) {
      t.fonte.setColor(cor(t.cor, 1));
      t.fonte.draw(lote, t.texto, t.x, t.y);
    }
    lote.end();
  }

  private record Texto(BitmapFont fonte, String texto, float x, float y, int cor) {
  }

  private static Color cor(int rgb, float a) {
    return new Color(((rgb >> 16) & 0xff) / 255f, ((rgb >> 8) & 0xff) / 255f, (rgb & 0xff) / 255f, a);
  }

  private float largura(BitmapFont f, String s) {
    medida.setText(f, s);
    return medida.width;
  }

  private void chip(Pincel g, float x, float y, float w, float h, boolean fome) {
    g.fillStyle(fome ? FOME : CHIP, fome ? 0.88f : 0.82f);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, fome ? FOME_BORDA : BRASS, 1);
    g.strokeRect(x, y, w, h);
  }

  private void barraDeCima(Pincel g, List<Texto> t) {
    Lado eu = Lado.COLONIAL;
    long meus = b.unidades().stream().filter(u -> u.lado() == eu && u.viva() && u.entraNaBatalha()).count();
    long trab = b.unidades().stream().filter(u -> u.lado() == eu && u.viva()
        && (u.tipo() == Tipo.TRABALHADOR || u.tipo() == Tipo.ALDEAO || u.tipo() == Tipo.PADRE)).count();
    long inimigos = b.unidades().stream().filter(u -> u.lado() != eu && u.viva() && !u.escondida()
        && u.entraNaBatalha()).count();
    double hp = 0, max = 0;
    for (Terreno.Trecho s : b.caminho().terreno().muralha) {
      max += s.maxHp;
      hp += s.breached ? 0 : s.hp;
    }
    double pct = max > 0 ? hp / max : 0;

    float x = 10, y = 8, h = 48;
    String[][] grandes = {{"Seus combatentes", String.valueOf(meus)},
        {"Trabalhadores", String.valueOf(trab)}, {"Inimigos à vista", String.valueOf(inimigos)}};
    for (String[] gr : grandes) {
      chip(g, x, y, 168, h, false);
      t.add(new Texto(rotulo, gr[0], x + 9, y + 5, CREAM_DIM));
      t.add(new Texto(valor, gr[1], x + 9, y + 22, BRASS_LIGHT));
      x += 176;
    }
    chip(g, x, y, 200, h, false);
    t.add(new Texto(rotulo, "Muralha", x + 9, y + 5, CREAM_DIM));
    g.fillStyle(0x000000, 0.5f);
    g.fillRect(x + 9, y + 30, 182, 8);
    int corBarra = pct < 0.30 ? 0x963826 : pct < 0.65 ? 0xb8862f : 0x5c7a3d;
    g.fillStyle(corBarra, 1);
    g.fillRect(x + 9, y + 30, (float) (182 * pct), 8);
    x += 208;

    var dc = b.despensa(eu);
    boolean fome = dc.emFome();
    String[][] minis = {{"Madeira", String.valueOf((int) Math.floor(dc.madeira()))},
        {"Alimento", String.valueOf((int) Math.floor(dc.alimento()))},
        {"Sementes", String.valueOf(dc.sementes())}};
    for (int i = 0; i < minis.length; i++) {
      boolean f = i == 1 && fome;
      // a fome pulsa, como no CSS (1,1 s)
      if (f) {
        float a = (float) (0.35 + 0.3 * Math.sin(b.decorridoMs() / 1100.0 * Math.PI * 2));
        g.fillStyle(FOME_BORDA, a);
        g.fillRect(x - 3, y - 3, 150, h + 6);
      }
      chip(g, x, y, 144, h, f);
      t.add(new Texto(rotulo, minis[i][0], x + 9, y + 5, f ? 0xffd9b0 : CREAM_DIM));
      t.add(new Texto(valor, minis[i][1], x + 9, y + 22, f ? 0xffd9b0 : BRASS_LIGHT));
      x += 152;
    }
    // pausa
    String nome = pausado ? "Continuar" : "Pausar";
    botao(g, t, x, y, 132, h, nome, "espaço", true, pausado, () -> pausado = !pausado);
    // relógio da partida
    int s = (int) b.decorridoS();
    String hora = String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    float lw = Math.max(70, largura(valor, hora) + 24);
    chip(g, Campo.VIEW_W - 10 - lw, y, lw, h, false);
    t.add(new Texto(rotulo, "Tempo", Campo.VIEW_W - 10 - lw + 9, y + 5, CREAM_DIM));
    t.add(new Texto(valor, hora, Campo.VIEW_W - 10 - lw + 9, y + 22, BRASS_LIGHT));
  }

  private void botao(Pincel g, List<Texto> t, float x, float y, float w, float h, String nome,
                     String custo, boolean ativo, boolean armado, Runnable acao) {
    g.fillStyle(armado ? BRASS : WOOD_DARK, ativo ? 0.95f : 0.5f);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, armado ? BRASS_LIGHT : BRASS, ativo ? 1 : 0.45f);
    g.strokeRect(x, y, w, h);
    int corNome = armado ? INK : ativo ? CREAM : CREAM_DIM;
    t.add(new Texto(botao, nome, x + 9, y + 6, corNome));
    if (custo != null) t.add(new Texto(rotulo, custo, x + 9, y + h - 21, armado ? INK : CREAM_DIM));
    botoes.add(new Botao(x, y, w, h, nome, custo, ativo, armado, acao));
  }

  /** O rodapé da seleção: a ficha e os botões que o atualizarBotoes mostra. */
  private void rodape(Pincel g, List<Texto> t) {
    List<Unidade> sel = c.selecao();
    if (sel.isEmpty() || b.desfecho() != Batalha.Desfecho.INDEFINIDO) {
      rodapeY = Float.MAX_VALUE;
      c.plantando = c.catequizando = c.curando = false;
      return;
    }
    float h = 64, y = Campo.VIEW_H - h - 10;
    rodapeY = y - 4;
    g.fillStyle(CHIP, 0.86f);
    g.fillRect(10, y - 4, Campo.VIEW_W - 20, h + 8);
    g.lineStyle(1, BRASS, 1);
    g.strokeRect(10, y - 4, Campo.VIEW_W - 20, h + 8);

    // a ficha: o tipo mais comum e quantos
    Unidade u0 = sel.get(0);
    long iguais = sel.stream().filter(u -> u.tipo() == u0.tipo()).count();
    String quem = nomeDe(u0.tipo()) + (sel.size() > 1 ? "  ×" + sel.size() : "");
    t.add(new Texto(valor, quem, 24, y + 6, BRASS_LIGHT));
    String vida = sel.size() == 1
        ? String.format(Locale.ROOT, "vida %d de %d", (int) Math.ceil(u0.vida()), (int) u0.vidaMaxima())
        : iguais == sel.size() ? "" : "tipos diferentes";
    t.add(new Texto(rotulo, vida, 24, y + 36, CREAM_DIM));

    float x = 300, bw = 118, bh = h;
    var dc = b.despensa(Lado.COLONIAL);
    Unidade padre = sel.stream().filter(u -> u.tipo() == Tipo.PADRE).findFirst().orElse(null);
    if (padre != null) {
      botao(g, t, x, y, bw, bh, "Catequizar", "clique", padre.descanso() <= 0, c.catequizando,
          () -> { c.catequizando = !c.catequizando; c.curando = c.plantando = false; });
      x += bw + 6;
    }
    Unidade tratador = sel.stream().filter(u -> (u.tipo() == Tipo.PAJE || u.tipo() == Tipo.PADRE)
        && u.lado() == Lado.COLONIAL).findFirst().orElse(null);
    if (tratador != null) {
      botao(g, t, x, y, bw, bh, "Tratar", "clique", tratador.descanso() <= 0, c.curando,
          () -> { c.curando = !c.curando; c.catequizando = c.plantando = false; });
      x += bw + 6;
    }
    boolean comTrabalhador = sel.stream().anyMatch(u -> u.tipo() == Tipo.TRABALHADOR || u.tipo() == Tipo.ALDEAO);
    if (comTrabalhador) {
      botao(g, t, x, y, bw, bh, "2ª torre", "madeira 100",
          !b.segundaTorre() && dc.madeira() >= 100, false, b::construirTorre);
      x += bw + 6;
      boolean muralhaInteira = b.caminho().terreno().muralha.stream().allMatch(s -> !s.breached && s.hp >= s.maxHp);
      botao(g, t, x, y, bw, bh, "Muralha", "madeira 40", dc.madeira() >= 40 && !muralhaInteira, false,
          b::consertarMuralha);
      x += bw + 6;
      botao(g, t, x, y, bw, bh, "Torre", "madeira 60", dc.madeira() >= 60 && b.torreMaisBatida() != null,
          false, b::consertarTorre);
      x += bw + 6;
      botao(g, t, x, y, bw, bh, "Roça", "sementes 4", dc.sementes() >= 4, c.plantando,
          () -> { c.plantando = !c.plantando; c.catequizando = c.curando = false; });
      x += bw + 6;
      if (!b.quartelPronto()) {
        botao(g, t, x, y, bw, bh, "Quartel", "madeira 90", dc.madeira() >= 90, false, b::construirQuartel);
        x += bw + 6;
      }
    }
    Unidade predio = sel.stream().filter(u -> u.tipo().ehPredio() && u.lado() == Lado.COLONIAL)
        .findFirst().orElse(null);
    if (predio != null) {
      List<Receita> rs = Receita.de(predio.tipo());
      for (Receita r : rs) {
        String custo = r.madeira() > 0 ? "alimento " + r.alimento() + " · madeira " + r.madeira()
            : "alimento " + r.alimento();
        boolean ok = predio.encomenda() == null && dc.alimento() >= r.alimento() && dc.madeira() >= r.madeira();
        botao(g, t, x, y, bw + 40, bh, nomeDe(r.forma()), custo, ok, false,
            () -> b.encomendar(predio, r.forma()));
        x += bw + 46;
      }
      if (predio.encomenda() != null) {
        int falta = (int) Math.max(0, Math.round(predio.encomenda().restanteMs() / 1000));
        botao(g, t, x, y, bw, bh, "Cancelar", falta + " s", true, false, () -> b.cancelarEncomenda(predio));
        x += bw + 6;
      }
    }
    List<Unidade> lutam = sel.stream().filter(u -> u.lado() == Lado.COLONIAL && u.ataque() > 0 && u.passo() > 0).toList();
    if (!lutam.isEmpty()) {
      long emEspera = lutam.stream().filter(Unidade::emEspera).count();
      botao(g, t, x, y, bw, bh, "Atacar", "engaja sozinho", true, emEspera == 0,
          () -> b.mudarPostura(lutam, false));
      x += bw + 6;
      botao(g, t, x, y, bw, bh, "Esperar", "só por ordem", true, emEspera == lutam.size(),
          () -> b.mudarPostura(lutam, true));
    }
  }

  private void desfecho(Pincel g, List<Texto> t) {
    if (b.desfecho() == Batalha.Desfecho.INDEFINIDO) return;
    boolean vitoria = b.desfecho() == Batalha.Desfecho.KAINGANG_ACABOU;
    String linha = vitoria ? "O fortim resistiu" : "O fortim caiu";
    float w = 560, h = 110, x = (Campo.VIEW_W - w) / 2, y = Campo.VIEW_H / 2f - h;
    g.fillStyle(WOOD_DARK, 0.92f);
    g.fillRect(x, y, w, h);
    g.lineStyle(2, BRASS, 1);
    g.strokeRect(x, y, w, h);
    t.add(new Texto(titulo, linha, x + (w - largura(titulo, linha)) / 2, y + 18, BRASS_LIGHT));
    String sub = "Esc para sair";
    t.add(new Texto(rotulo, sub, x + (w - largura(rotulo, sub)) / 2, y + 72, CREAM_DIM));
  }

  /** O fichaDe do jogo: como cada tipo se chama na tela. */
  static String nomeDe(Tipo k) {
    return switch (k) {
      case SOLDADO -> "Soldado";
      case MILICIANO -> "Miliciano";
      case CANHAO -> "Canhão";
      case DRAGAO -> "Dragão a cavalo";
      case KAINGANG -> "Kaingang";
      case KAINGANG_ARQUEIRO -> "Kaingang arqueiro";
      case TORRE -> "Torre de vigia";
      case OCA_GRANDE -> "Oca-grande";
      case OCA -> "Oca";
      case CASA_COMANDO -> "Casa do Comando";
      case QUARTEL -> "Quartel";
      case TRABALHADOR -> "Trabalhador";
      case ALDEAO -> "Aldeão";
      case PADRE -> "Capelão";
      case PAJE -> "Pajé (kujà)";
      case ALDEIA_MULHER -> "Moradora da aldeia";
      case ALDEIA_CRIANCA -> "Criança da aldeia";
    };
  }

  public void dispose() {
    if (lote != null) lote.dispose();
    for (BitmapFont f : new BitmapFont[] {rotulo, valor, botao, titulo}) if (f != null) f.dispose();
  }
}
