package fronteiras.motor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import fronteiras.sim.Fase1;
import fronteiras.sim.Fase1.Canteiro;
import fronteiras.sim.Fase1.Frente;
import fronteiras.sim.Fase1.Obra;
import fronteiras.sim.Fase1.Pessoa;
import fronteiras.sim.Fase1.Tecnologia;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * A FASE 1 NUMA JANELA DE PC — o trajeto de Curitiba a São Felipe.
 *
 * <p>O núcleo ({@link Fase1}) é a cena 11 conferida bit a bit contra o jogo
 * ({@code Fase1EspelhoTest}); esta tela é o resto da cena: o
 * {@code desenhar} (o chão, a faixa aberta, o leito, a boca do sertão, o
 * sítio, o mato por colunas, as frentes, a rua de Curitiba, os carros, a
 * fogueira, os canteiros, as obras, a gente, a marca da ordem e a névoa),
 * a câmera (que acompanha a coluna até o jogador tocar nela), a seleção e
 * as ordens (o mesmo idioma da batalha), e o que no navegador é HTML: a
 * barra de cima, o painel (objetivos, medidores, intensidade e
 * tecnologias, que na web mora na gaveta), o rodapé da seleção, a faixa de
 * aviso, o minimapa e o fim da fase.
 *
 * <p>O tempo anda em passos fixos de 1/60 s, como a batalha: com passo
 * variável a mesma fase andaria diferente em máquinas diferentes.
 *
 * <p>Teclado: T marca quem trabalha, Esc desmarca (e, sem ninguém marcado,
 * volta ao mapa), espaço pausa, 1 2 3 escolhem a intensidade, H esconde o
 * painel, setas e borda rolam a câmera, Enter no fim volta ao mapa.
 */
public final class TelaFase1 extends InputAdapter {

  static final float VIEW_W = Campo.VIEW_W, VIEW_H = Campo.VIEW_H;
  private static final double PASSO_MS = 1000.0 / 60.0;
  private static final int MAX_PASSOS = 12;
  private static final double BORDA_ROLAGEM = 42;
  private static final double ARRASTO_MIN = 6;

  // a paleta do ui.css, a mesma do HUD da batalha
  private static final int WOOD = 0x3a2814, WOOD_DARK = 0x201509, BRASS = 0xb0863e, BRASS_LIGHT = 0xe0bb6f;
  private static final int INK = 0x241a0e, CREAM = 0xf1e6c8, CREAM_DIM = 0xc9b98e;
  private static final int CHIP = 0x181006, FOME = 0x601e0c, FOME_BORDA = 0xc9603a;
  private static final int AVISO_GRAVE = 0x6b1f12;

  private final Tela tela;
  private final Runnable aoSair;
  public final Fase1 f;

  private double camX, camY;
  private boolean cameraSolta;
  public boolean pausado;
  private double acumulado;
  /** Quem está marcado, por id. */
  public final Set<Integer> selecionados = new LinkedHashSet<>();
  private double[] arrasto;   // x0, y0, x1, y1
  private boolean virouCaixa;
  /** "explorar", "construir" ou null — o botão armado do rodapé. */
  private String armado;
  private boolean menuObras;
  private boolean painel = true;
  private int ultimoId = -1;
  private double ultimoEm = -1e9;
  private boolean ponteiroDentro;
  private boolean anunciouFim;

  private final Map<Integer, List<Fase1.Mato>> matoPorColuna = new HashMap<>();

  private SpriteBatch lote;
  private BitmapFont rotulo, valor, botao, titulo, texto;
  private final GlyphLayout medida = new GlyphLayout();
  private final List<Botao> botoes = new ArrayList<>();
  private final List<Texto> textos = new ArrayList<>();

  private record Botao(float x, float y, float w, float h, boolean ativo, Runnable acao) {
    boolean contem(double px, double py) {
      return px >= x && px <= x + w && py >= y && py <= y + h;
    }
  }

  private record Texto(BitmapFont fonte, String texto, float x, float y, int cor, float largura) {
  }

  public TelaFase1(Tela tela, Set<String> tecnologias, Runnable aoSair) {
    this.tela = tela;
    this.aoSair = aoSair;
    this.f = new Fase1(tecnologias);
    this.txtObras = Idioma.localize("f1.obras", obrasPt());
    this.txtTec = Idioma.localize("f1.tecnologias", tecPt());
    for (Fase1.Mato m : f.mato) {
      matoPorColuna.computeIfAbsent((int) Math.floor(m.x() / Fase1.COLUNA_MATO), k -> new ArrayList<>()).add(m);
    }
    // a câmera abre NA VILA: é de lá que a expedição parte
    camX = Fase1.projX(f.vila.x - 120, f.eixoY) - VIEW_W / 2;
    camY = Fase1.projY(f.vila.x - 120, f.eixoY) - VIEW_H / 2;
  }

  private OrthographicCamera ortho;

  public void criar(OrthographicCamera ortho) {
    this.ortho = ortho;
    sprites = new Sprites(tela);
    lote = new SpriteBatch();
    lote.setProjectionMatrix(ortho.combined);
    String acentos = "áàâãéêíóôõúüçÁÀÂÃÉÊÍÓÔÕÚÇ—–·×";
    FreeTypeFontGenerator fell = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/IMFellEnglishSC.ttf"));
    FreeTypeFontGenerator gara = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/EBGaramond.ttf"));
    rotulo = Hud.fonte(gara, 15, acentos);
    texto = Hud.fonte(gara, 17, acentos);
    valor = Hud.fonte(fell, 20, acentos);
    botao = Hud.fonte(fell, 16, acentos);
    titulo = Hud.fonte(fell, 34, acentos);
    fell.dispose();
    gara.dispose();
  }

  // ================================================================ tempo

  /** Anda a fase: passos fixos, quantos couberem no tempo que passou. */
  public void atualizar(double dtMs, double px, double py, boolean esq, boolean dir, boolean cima,
                        boolean baixo) {
    camera(Math.min(48, dtMs), px, py, esq, dir, cima, baixo);
    if (pausado || f.resultado != null) return;
    acumulado += dtMs;
    int passos = 0;
    while (acumulado >= PASSO_MS && passos < MAX_PASSOS) {
      f.passo(PASSO_MS);
      acumulado -= PASSO_MS;
      passos++;
    }
    if (passos == MAX_PASSOS) acumulado = 0;
    if (f.resultado != null && !anunciouFim) {
      anunciouFim = true;
      if ("vitoria".equals(f.resultado)) Progresso.concluir("11");
    }
  }

  /** Adianta a fase sem tela (fotos de conferência). */
  public void adiantar(double ms) {
    boolean robo = Boolean.getBoolean("jogo.robo");   // encomenda as obras, como o robô do espelho
    while (f.elapsed < ms && f.resultado == null) {
      f.passo(PASSO_MS);
      if (robo) for (Obra o : Fase1.OBRAS) f.construir(o);
    }
  }

  private void camera(double dt, double px, double py, boolean esq, boolean dir, boolean cima,
                      boolean baixo) {
    double v = 0.85;
    boolean mexeu = esq || dir || cima || baixo;
    if (ponteiroDentro && !Double.isNaN(px)) {
      if (px < BORDA_ROLAGEM) { camX -= v * dt; mexeu = true; }
      if (px > VIEW_W - BORDA_ROLAGEM) { camX += v * dt; mexeu = true; }
      if (py < BORDA_ROLAGEM) { camY -= v * dt; mexeu = true; }
      if (py > VIEW_H - BORDA_ROLAGEM) { camY += v * dt; mexeu = true; }
    }
    if (mexeu) cameraSolta = true;
    if (esq) camX -= v * dt;
    if (dir) camX += v * dt;
    if (cima) camY -= v * dt;
    if (baixo) camY += v * dt;
    // A CÂMERA ACOMPANHA A COLUNA enquanto ela marcha, até o jogador tocar nela
    if (f.marchaInicial && !cameraSolta) {
      camX = Fase1.projX(f.acampamento.x, f.eixoY) - VIEW_W * 0.55;
      camY = Fase1.projY(f.acampamento.x, f.eixoY) - VIEW_H / 2;
    }
    double ax = Fase1.projX(0, Fase1.WORLD_H), bx = Fase1.projX(Fase1.WORLD_W, 0);
    camX = Math.max(ax - 60, Math.min(bx - VIEW_W + 60, camX));
    camY = Math.max(-40, Math.min(Fase1.projY(Fase1.WORLD_W, Fase1.WORLD_H) - VIEW_H + 60, camY));
  }

  /** Centra a câmera num ponto do mundo (o minimapa, e as fotos). */
  public void centrarEm(double x, double y) {
    camX = Fase1.projX(x, y) - VIEW_W / 2;
    camY = Fase1.projY(x, y) - VIEW_H / 2;
    cameraSolta = true;
  }

  // ============================================================ projeção

  private float tx(double x, double y) {
    return (float) (Fase1.projX(x, y) - camX);
  }

  private float ty(double x, double y) {
    return (float) (Fase1.projY(x, y) - camY);
  }

  private double[] telaParaMundo(double sx, double sy) {
    double dx = sx + camX - Fase1.ISO_OX, dy = sy + camY - Fase1.ISO_OY;
    return new double[] {(dx / Fase1.ISO_KX + dy / Fase1.ISO_KY) / 2,
        (dy / Fase1.ISO_KY - dx / Fase1.ISO_KX) / 2};
  }

  /** Fora da tela, em coordenadas de projeção (o fora() do desenhar). */
  private boolean fora(double px, double py, double m) {
    return px - camX < -m || px - camX > VIEW_W + m || py - camY < -m || py - camY > VIEW_H + m;
  }

  // ============================================================ entrada

  @Override
  public boolean mouseMoved(int wx, int wy) {
    ponteiroDentro = true;
    return false;
  }

  @Override
  public boolean touchDown(int wx, int wy, int pointer, int bt) {
    double[] v = tela.paraVirtual(wx, wy);
    ponteiroDentro = true;
    if (f.resultado != null) return true;
    boolean mod = modificador();
    if (bt == Input.Buttons.RIGHT && !mod) {
      selecionados.clear();
      armado = null;
      return true;
    }
    if (bt != Input.Buttons.LEFT) return false;
    if (botaoEm(v[0], v[1]) != null || sobreOHud(v[0], v[1])) return true;
    arrasto = new double[] {v[0], v[1], v[0], v[1]};
    virouCaixa = false;
    return true;
  }

  @Override
  public boolean touchDragged(int wx, int wy, int pointer) {
    if (arrasto == null) return false;
    double[] v = tela.paraVirtual(wx, wy);
    arrasto[2] = v[0];
    arrasto[3] = v[1];
    if (Math.hypot(v[0] - arrasto[0], v[1] - arrasto[1]) > ARRASTO_MIN) virouCaixa = true;
    return true;
  }

  @Override
  public boolean touchUp(int wx, int wy, int pointer, int bt) {
    if (bt != Input.Buttons.LEFT) return false;
    double[] v = tela.paraVirtual(wx, wy);
    if (arrasto == null) return clicarNoHud(v[0], v[1]);
    double[] a = arrasto;
    arrasto = null;
    soltar(a, v[0], v[1], modificador(), alt());
    return true;
  }

  private static boolean modificador() {
    return Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT)
        || Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)
        || Gdx.input.isKeyPressed(Input.Keys.SYM);
  }

  private static boolean alt() {
    return Gdx.input.isKeyPressed(Input.Keys.ALT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.ALT_RIGHT);
  }

  /** Para o teste: o gesto de soltar como se o arrasto tivesse sido (ou não) caixa. */
  void soltar(double[] a, double sx, double sy, boolean soma, boolean alt, boolean caixa) {
    virouCaixa = caixa;
    soltar(a, sx, sy, soma, alt);
  }

  /** Arma um botão do rodapé ("explorar", "construir"), como o clique nele. */
  void armar(String modo) {
    armado = modo;
  }

  /** Posição de tela de um ponto do mundo (para o teste clicar onde as coisas estão). */
  double[] naTela(double x, double y) {
    return new double[] {tx(x, y), ty(x, y)};
  }

  /** O pointerup do jogo: caixa, seleção de pessoa, ou ordem. */
  void soltar(double[] a, double sx, double sy, boolean soma, boolean alt) {
    if (virouCaixa) {
      selecionarNaCaixa(a[0], a[1], sx, sy, soma);
      return;
    }
    Pessoa quem = pessoaEm(sx, sy);
    if (quem != null) {
      boolean mesmoTipo = alt || (f.elapsed - ultimoEm < 350 && ultimoId == quem.id);
      ultimoId = quem.id;
      ultimoEm = f.elapsed;
      if (mesmoTipo) {
        String chave = quem.tropa() ? quem.kind : quem.classe;
        selecionados.clear();
        for (Pessoa o : f.todos()) {
          if (o.viva && (o.tropa() ? o.kind : o.classe).equals(chave)) selecionados.add(o.id);
        }
        return;
      }
      if (soma) {
        if (!selecionados.remove(quem.id)) selecionados.add(quem.id);
      } else {
        selecionados.clear();
        selecionados.add(quem.id);
      }
      return;
    }
    if (!selecionados.isEmpty()) ordenar(sx, sy);
  }

  @Override
  public boolean keyDown(int k) {
    if (f.resultado != null) {
      if (k == Input.Keys.ENTER || k == Input.Keys.NUMPAD_ENTER || k == Input.Keys.ESCAPE) aoSair.run();
      return true;
    }
    switch (k) {
      case Input.Keys.T -> {
        selecionados.clear();
        for (Pessoa u : f.vivos()) selecionados.add(u.id);
      }
      case Input.Keys.ESCAPE -> {
        if (selecionados.isEmpty() && armado == null) aoSair.run();
        selecionados.clear();
        armado = null;
      }
      case Input.Keys.SPACE -> pausado = !pausado;
      case Input.Keys.NUM_1, Input.Keys.NUMPAD_1 -> f.intensidade = Fase1.Intensidade.BRANDA;
      case Input.Keys.NUM_2, Input.Keys.NUMPAD_2 -> f.intensidade = Fase1.Intensidade.FIRME;
      case Input.Keys.NUM_3, Input.Keys.NUMPAD_3 -> f.intensidade = Fase1.Intensidade.FORCADA;
      case Input.Keys.H -> painel = !painel;
      default -> {
        return false;
      }
    }
    return true;
  }

  // -------------------------------------------------------- testes de tela

  /** Quem está debaixo do cursor, medido em pixels de tela, do meio do corpo. */
  Pessoa pessoaEm(double sx, double sy) {
    Pessoa melhor = null;
    double perto = 30;
    for (Pessoa u : f.todos()) {
      if (!u.viva) continue;
      double d = Math.hypot(tx(u.x, u.y) - sx, (ty(u.x, u.y) - 18) - sy);
      if (d < perto) {
        perto = d;
        melhor = u;
      }
    }
    return melhor;
  }

  private Canteiro canteiroEm(double sx, double sy) {
    Canteiro melhor = null;
    double perto = 40;
    for (Canteiro k : f.canteiros) {
      if (k.feito >= k.esforco) continue;
      Fase1.Ponto lug = f.lugarDaObra.get(k.id);
      double d = Math.hypot(tx(lug.x, lug.y) - sx, (ty(lug.x, lug.y) - 10) - sy);
      if (d < perto) {
        perto = d;
        melhor = k;
      }
    }
    return melhor;
  }

  private Frente frenteEm(double sx, double sy) {
    Frente melhor = null;
    double perto = 34;
    for (Frente fr : f.frentes) {
      if (fr.resta <= 0 || !f.explorado(fr.x, fr.y) || !f.acessivel(fr.x, fr.y)) continue;
      double d = Math.hypot(tx(fr.x, fr.y) - sx, (ty(fr.x, fr.y) - 14) - sy);
      if (d < perto) {
        perto = d;
        melhor = fr;
      }
    }
    return melhor;
  }

  private void selecionarNaCaixa(double x0, double y0, double x1, double y1, boolean soma) {
    double ax = Math.min(x0, x1), bx = Math.max(x0, x1), ay = Math.min(y0, y1), by = Math.max(y0, y1);
    List<Integer> dentro = new ArrayList<>();
    for (Pessoa u : f.todos()) {
      if (!u.viva) continue;
      double px = tx(u.x, u.y), py = ty(u.x, u.y);
      if (px >= ax && px <= bx && py >= ay && py <= by) dentro.add(u.id);
    }
    if (!soma) selecionados.clear();
    selecionados.addAll(dentro);
  }

  /** A seleção do jogo: todos() filtrado, na ordem de todos(). */
  public List<Pessoa> selecao() {
    List<Pessoa> l = new ArrayList<>();
    for (Pessoa u : f.todos()) if (u.viva && selecionados.contains(u.id)) l.add(u);
    return l;
  }

  private void ordenar(double sx, double sy) {
    double[] m = telaParaMundo(sx, sy);
    String era = armado;
    f.ordenar(m[0], m[1], frenteEm(sx, sy), canteiroEm(sx, sy), selecao(), era);
    if (era != null) armado = null;
  }

  // ============================================================ desenho

  /** O quadro inteiro: o mundo, a névoa e a interface. O ShapeRenderer chega encerrado. */
  public void desenhar(ShapeRenderer sr, Pincel g) {
    sr.begin(ShapeRenderer.ShapeType.Filled);
    mundo(g);   // tx e ty já descontam a câmera
    caixaDeSelecao(g);
    sr.end();
    interfaceDaFase(sr, g);
  }

  private static final boolean SEM_SPRITES = Boolean.getBoolean("jogo.semSprites");
  private Sprites sprites;
  private final Passo passos = new Passo();

  void salvarFolha(String arquivo) {
    if (sprites != null) sprites.salvarFolha(arquivo);
  }

  String resumoDosSprites() {
    return sprites == null ? "sem sprites" : sprites.resumo();
  }

  String verificarSprites() {
    return sprites == null ? "sem sprites" : sprites.verificar(f.mato);
  }

  private void mundo(Pincel g) {
    double el = f.elapsed;
    // chão
    g.fillStyle(0x47552f, 1);
    quad(g, 0, 0, Fase1.WORLD_W, 0, Fase1.WORLD_W, Fase1.WORLD_H, 0, Fase1.WORLD_H);

    // a faixa aberta e o leito da estrada
    double fx0 = f.estradaAte, fx1 = Fase1.WORLD_W;
    double fy0 = f.eixoY - Fase1.CORREDOR, fy1 = f.eixoY + Fase1.CORREDOR;
    g.fillStyle(0x6d7c47, 1);
    quad(g, fx0, fy0, fx1, fy0, fx1, fy1, fx0, fy1);
    g.fillStyle(0x8a7247, 1);
    quad(g, fx0, f.eixoY - 26, fx1, f.eixoY - 26, fx1, f.eixoY + 26, fx0, f.eixoY + 26);

    // a boca do sertão
    if (!f.chegouAoSitio()) {
      if (!fora(Fase1.projX(f.estradaAte, f.eixoY), Fase1.projY(f.estradaAte, f.eixoY), 120)) {
        g.lineStyle(3, 0xc9881f, 0.8f);
        g.beginPath();
        g.moveTo(tx(f.estradaAte, f.eixoY - Fase1.CORREDOR), ty(f.estradaAte, f.eixoY - Fase1.CORREDOR));
        g.lineTo(tx(f.estradaAte, f.eixoY + Fase1.CORREDOR), ty(f.estradaAte, f.eixoY + Fase1.CORREDOR));
        g.strokePath();
      }
    }

    // o sítio de São Felipe, marcado desde o começo
    if (!fora(Fase1.projX(f.sitio.x, f.sitio.y), Fase1.projY(f.sitio.x, f.sitio.y), 160)) {
      g.lineStyle(2, 0xe0bb6f, f.chegouAoSitio() ? 0.9f : 0.4f);
      g.strokeEllipse(tx(f.sitio.x, f.sitio.y), ty(f.sitio.x, f.sitio.y), 150, 66);
    }

    // o mato — só as colunas que a câmera alcança
    double[] a = telaParaMundo(0, 0), b = telaParaMundo(VIEW_W, 0);
    double[] c = telaParaMundo(0, VIEW_H), d = telaParaMundo(VIEW_W, VIEW_H);
    double x0 = Math.min(Math.min(a[0], b[0]), Math.min(c[0], d[0])) - 120;
    double x1 = Math.max(Math.max(a[0], b[0]), Math.max(c[0], d[0])) + 120;
    int c0 = (int) Math.floor(x0 / Fase1.COLUNA_MATO), c1 = (int) Math.floor(x1 / Fase1.COLUNA_MATO);
    // o mato pintado uma vez (Sprites): as árvores já na folha saem como sprite, numa
    // chamada só; as que ainda não foram pintadas (o orçamento do quadro) saem pelo
    // desenho direto — para nenhuma esperar nem aparecer depois das outras
    sprites.novoQuadro();
    List<Sprites.Celula> celulas = new ArrayList<>();
    List<float[]> posicoes = new ArrayList<>();
    boolean pintouAgora = false;
    for (int col = c0; col <= c1; col++) {
      List<Fase1.Mato> lote = matoPorColuna.get(col);
      if (lote == null) continue;
      for (Fase1.Mato m : lote) {
        if (fora(Fase1.projX(m.x(), m.y()), Fase1.projY(m.x(), m.y()), 70) || !f.explorado(m.x(), m.y())) continue;
        float px = tx(m.x(), m.y()), py = ty(m.x(), m.y());
        Sprites.Celula cel = SEM_SPRITES ? null : sprites.obter(m);
        if (cel != null) {
          celulas.add(cel);
          posicoes.add(new float[] {px, py});
        } else {
          Arte.drawVegetacao(g, m.tipo(), px, py, (float) m.h(), 1, m.variante(), 0);
        }
      }
    }
    if (!celulas.isEmpty()) {
      g.flush();
      sprites.desenhar(ortho, celulas, posicoes);
    }

    // a ruína, quando achada
    if (f.descobriuBotelho && !fora(Fase1.projX(f.botelho.x, f.botelho.y), Fase1.projY(f.botelho.x, f.botelho.y), 90)) {
      float px = tx(f.botelho.x, f.botelho.y), py = ty(f.botelho.x, f.botelho.y);
      g.fillStyle(0x6d6356, 1);
      g.fillRect(px - 26, py - 10, 52, 9);
      g.fillRect(px - 18, py - 19, 12, 10);
      g.fillRect(px + 7, py - 17, 10, 8);
    }

    // as frentes, com o anel que as distingue do mato
    for (Frente fr : f.frentes) {
      if (fr.resta <= 0 || !f.explorado(fr.x, fr.y)) continue;
      if (fora(Fase1.projX(fr.x, fr.y), Fase1.projY(fr.x, fr.y), 70)) continue;
      float px = tx(fr.x, fr.y), py = ty(fr.x, fr.y);
      float pct = (float) (fr.resta / 240);
      g.lineStyle(1.4f, fr.madeira ? 0xb0863e : 0x7a9c4e, 0.55f);
      g.strokeEllipse(px, py + 2, 26, 11);
      if (fr.madeira) Arte.drawVegetacao(g, "araucaria", px, py, 44 * (0.6f + pct * 0.4f), 1, fr.variante, 0);
      else Arte.drawVegetacao(g, "frutifera", px, py, 32, 0.95f, fr.variante, pct);
    }

    // a rua de Curitiba
    for (Fase1.Casa cs : f.vilaCasas) {
      if (fora(Fase1.projX(cs.x(), cs.y()), Fase1.projY(cs.x(), cs.y()), 110)) continue;
      if (cs.igreja()) Arte.drawCapela(g, tx(cs.x(), cs.y()), ty(cs.x(), cs.y()), 0.95f);
      else Arte.drawCasaVila(g, tx(cs.x(), cs.y()), ty(cs.x(), cs.y()), 0.95f, cs.variante());
    }

    // os carros de boi da bagagem
    for (Fase1.Carro cr : f.carros) {
      if (fora(Fase1.projX(cr.x, cr.y), Fase1.projY(cr.x, cr.y), 110)) continue;
      Arte.drawCarroDeBoi(g, tx(cr.x, cr.y), ty(cr.x, cr.y), 0.8f, cr.carregado, -1, (float) el, cr.id);
    }

    // o acampamento e os canteiros
    Arte.drawFogueira(g, tx(f.acampamento.x, f.acampamento.y), ty(f.acampamento.x, f.acampamento.y), 0.8f,
        f.alimento > 0 ? 1 : 0.2f, (float) el, 3);
    for (Canteiro k : f.canteiros) {
      if (f.feitas.contains(k.id)) continue;
      Fase1.Ponto lug = f.lugarDaObra.get(k.id);
      if (fora(Fase1.projX(lug.x, lug.y), Fase1.projY(lug.x, lug.y), 110)) continue;
      float px = tx(lug.x, lug.y), py = ty(lug.x, lug.y);
      float frac = (float) Math.min(1, k.feito / k.esforco);
      g.fillStyle(0x6b5a3c, 0.5f);
      g.fillEllipse(px, py + 2, 62, 22);
      g.fillStyle(0x4b3219, 1);
      int[] dxs = {-20, -7, 7, 20};
      for (int i = 0; i < dxs.length; i++) {
        float alt = (14 + (i % 2) * 6) * (0.35f + frac * 0.65f);
        g.fillRect(px + dxs[i], py - alt, 3.4f, alt);
      }
      if (frac > 0.5f) {
        g.fillStyle(0x5a3d1f, 1);
        g.fillRect(px - 23, py - 20 * (0.35f + frac * 0.65f), 46, 3);
      }
      g.fillStyle(0x000000, 0.5f);
      g.fillRect(px - 22, py + 5, 44, 4);
      g.fillStyle(0xe0bb6f, 1);
      g.fillRect(px - 22, py + 5, 44 * frac, 4);
    }

    // as obras são São Felipe, no sítio
    for (int ix = 0; ix < Fase1.OBRAS.size(); ix++) {
      Obra o = Fase1.OBRAS.get(ix);
      if (!f.feitas.contains(o.id())) continue;
      Fase1.Ponto lug = f.lugarDaObra.get(o.id());
      if (fora(Fase1.projX(lug.x, lug.y), Fase1.projY(lug.x, lug.y), 90)) continue;
      float px = tx(lug.x, lug.y), py = ty(lug.x, lug.y);
      switch (o.art()) {
        case "roca" -> Arte.drawRoca(g, px, py, 40, 1, (float) el, ix);
        case "capela" -> Arte.drawCapela(g, px, py, 0.7f);
        case "paiol" -> Arte.drawPaiol(g, px, py, 0.62f, 0.8f);
        case "quartel" -> Arte.drawQuartel(g, px, py, 0.72f);
        case "ferraria" -> Arte.drawFerraria(g, px, py, 0.85f);
        case "barraca" -> Arte.drawBarraca(g, px, py, 0.8f);
        case "monjolo" -> Arte.drawMonjolo(g, px, py, 0.9f);
        case "acude" -> Arte.drawLagoa(g, px, py, 52, 23);
        default -> { }
      }
    }

    // a gente
    for (Pessoa u : f.todos()) {
      if (!u.viva) continue;
      if (fora(Fase1.projX(u.x, u.y), Fase1.projY(u.x, u.y), 46)) continue;
      float px = tx(u.x, u.y), py = ty(u.x, u.y);
      if (selecionados.contains(u.id)) {
        g.lineStyle(1.6f, u.trabalha ? 0xe0bb6f : 0x9fb6d8, 0.95f);
        g.strokeEllipse(px, py + 1, 19, 8);
      }
      String kind = u.tropa() ? u.kind : (u.classe.equals("degredado") ? "trabalhador" : "colono");
      float fase = passos.fase(u.id, u.x, u.y);
      Arte.drawFigure(g, kind, px, py, ("dragao".equals(u.kind) ? 0.55f : 0.5f) * Mundo.AMPLIACAO, (float) el, u.id,
          Float.isNaN(fase) ? Opcoes.de("anchor", "ground", "pose", "rest", "espelho", true)
              : Opcoes.de("anchor", "ground", "pose", "rest", "espelho", true, "andar", fase));
      if (u.carga > 0) {
        g.fillStyle(u.cargaMadeira ? 0x6b4f30 : 0x7a9c4e, 1);
        g.fillCircle(px + 7 * Mundo.AMPLIACAO, py - 30 * Mundo.AMPLIACAO, 3.2f * Mundo.AMPLIACAO);
      }
    }

    // a marca da ordem: um anel que abre e some
    Fase1.Marca mo = f.marcaOrdem;
    if (mo != null) {
      double idade = el - mo.em();
      if (idade < 900) {
        float k = (float) (idade / 900);
        g.lineStyle(2, "trabalho".equals(mo.tipo()) ? 0x7a9c4e : 0xe0bb6f, 1 - k);
        g.strokeEllipse(tx(mo.x(), mo.y()), ty(mo.x(), mo.y()), 14 + k * 26, 7 + k * 13);
      }
    }

    // a névoa
    double cc = Fase1.CELULA;
    g.fillStyle(0x0a0d08, 0.9f);
    for (int i = 0; i < Math.ceil(Fase1.WORLD_W / cc); i++) {
      for (int j = 0; j < Math.ceil(Fase1.WORLD_H / cc); j++) {
        if (f.exploradaCelula(i, j)) continue;
        double q0x = Fase1.projX(i * cc, j * cc), q0y = Fase1.projY(i * cc, j * cc);
        double q2x = Fase1.projX((i + 1) * cc, (j + 1) * cc), q2y = Fase1.projY((i + 1) * cc, (j + 1) * cc);
        if (fora(q0x, q0y, 200) && fora(q2x, q2y, 200)) continue;
        quad(g, i * cc, j * cc, (i + 1) * cc, j * cc, (i + 1) * cc, (j + 1) * cc, i * cc, (j + 1) * cc);
      }
    }
  }

  /** Um quadrilátero do mundo, projetado. */
  private void quad(Pincel g, double ax, double ay, double bx, double by, double cx, double cy,
                    double dx, double dy) {
    g.beginPath();
    g.moveTo(tx(ax, ay), ty(ax, ay));
    g.lineTo(tx(bx, by), ty(bx, by));
    g.lineTo(tx(cx, cy), ty(cx, cy));
    g.lineTo(tx(dx, dy), ty(dx, dy));
    g.closePath();
    g.fillPath();
  }

  private void caixaDeSelecao(Pincel g) {
    if (arrasto == null || !virouCaixa) return;
    float bx = (float) Math.min(arrasto[0], arrasto[2]), by = (float) Math.min(arrasto[1], arrasto[3]);
    float bw = (float) Math.abs(arrasto[2] - arrasto[0]), bh = (float) Math.abs(arrasto[3] - arrasto[1]);
    g.fillStyle(0xe0bb6f, 0.12f);
    g.fillRect(bx, by, bw, bh);
    g.lineStyle(1.5f, 0xe0bb6f, 0.9f);
    g.strokeRect(bx, by, bw, bh);
  }

  // ========================================================== a interface

  private static final float PAINEL_X = 10, PAINEL_Y = 66, PAINEL_W = 330;
  static final float MINI_W = 320, MINI_H = 80, MINI_X = VIEW_W - 10 - MINI_W, MINI_Y = 66;
  private float rodapeY = Float.MAX_VALUE, rodapeX;
  private float painelAte;

  private void interfaceDaFase(ShapeRenderer sr, Pincel g) {
    botoes.clear();
    textos.clear();
    Gdx.gl.glEnable(GL20.GL_BLEND);
    sr.begin(ShapeRenderer.ShapeType.Filled);
    barraDeCima(g);
    if (painel) painel(g);
    minimapa(g);
    rodape(g);
    faixa(g);
    if (f.resultado != null) {
      // o painel do fim cobre tudo: o texto do resto não pode furar o véu
      textos.clear();
      botoes.clear();
    }
    fim(g);
    sr.end();
    lote.begin();
    for (Texto t : textos) {
      t.fonte().setColor(cor(t.cor()));
      if (t.largura() > 0) {
        t.fonte().draw(lote, t.texto(), t.x(), t.y(), t.largura(), com.badlogic.gdx.utils.Align.left, true);
      } else {
        t.fonte().draw(lote, t.texto(), t.x(), t.y());
      }
    }
    lote.end();
  }

  private static Color cor(int rgb) {
    return new Color(((rgb >> 16) & 0xff) / 255f, ((rgb >> 8) & 0xff) / 255f, (rgb & 0xff) / 255f, 1);
  }

  private void txt(BitmapFont fonte, String s, float x, float y, int cor) {
    textos.add(new Texto(fonte, s, x, y, cor, 0));
  }

  /** Texto que quebra em linhas na largura dada; devolve a altura. */
  private float bloco(BitmapFont fonte, String s, float x, float y, float largura, int cor) {
    textos.add(new Texto(fonte, s, x, y, cor, largura));
    medida.setText(fonte, s, cor(cor), largura, com.badlogic.gdx.utils.Align.left, true);
    return medida.height;
  }

  private float largura(BitmapFont fonte, String s) {
    medida.setText(fonte, s);
    return medida.width;
  }

  private void chip(Pincel g, float x, float y, float w, float h, boolean fome) {
    g.fillStyle(fome ? FOME : CHIP, fome ? 0.88f : 0.82f);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, fome ? FOME_BORDA : BRASS, 1);
    g.strokeRect(x, y, w, h);
  }

  private void botaoUi(Pincel g, float x, float y, float w, float h, String nome, String sub,
                       boolean ativo, boolean armadoAgora, Runnable acao) {
    g.fillStyle(armadoAgora ? BRASS : WOOD_DARK, ativo ? 0.95f : 0.5f);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, armadoAgora ? BRASS_LIGHT : BRASS, ativo ? 1 : 0.45f);
    g.strokeRect(x, y, w, h);
    int corNome = armadoAgora ? INK : ativo ? CREAM : CREAM_DIM;
    txt(botao, nome, x + 9, y + (sub == null ? (h - 18) / 2 : 5), corNome);
    if (sub != null) txt(rotulo, sub, x + 9, y + h - 20, armadoAgora ? INK : CREAM_DIM);
    botoes.add(new Botao(x, y, w, h, ativo, acao));
  }

  private void barraDeCima(Pincel g) {
    float x = 10, y = 8, h = 50;
    boolean fome = f.fome;
    double total = f.vilaX0 - f.sitio.x, feito = f.vilaX0 - f.estradaAte;
    long estrada = Math.max(0, Math.min(100, Math.round(feito / total * 100)));
    String[][] chips = {
        {Idioma.t("pc.madeiraC", "Madeira"), String.valueOf((long) Math.floor(f.madeira))},
        {Idioma.t("pc.alimentoC", "Alimento"), String.valueOf((long) Math.floor(f.alimento))},
        {Idioma.t("pc.ferroC", "Ferro"), String.valueOf((long) Math.floor(f.ferro))},
        {Idioma.t("pc.gente", "Gente"), String.valueOf(f.bocas())},
        {Idioma.t("pc.estrada", "Estrada"), estrada + "%"},
        {Idioma.t("pc.obras", "Obras"), f.feitas.size() + "/" + Fase1.OBRAS.size()}};
    for (int i = 0; i < chips.length; i++) {
      boolean fm = i == 1 && fome;
      if (fm) {
        float a = (float) (0.35 + 0.3 * Math.sin(f.elapsed / 1100.0 * Math.PI * 2));
        g.fillStyle(FOME_BORDA, a);
        g.fillRect(x - 3, y - 3, 132, h + 6);
      }
      chip(g, x, y, 126, h, fm);
      txt(rotulo, chips[i][0], x + 9, y + 5, fm ? 0xffd9b0 : CREAM_DIM);
      txt(valor, chips[i][1], x + 9, y + 23, fm ? 0xffd9b0 : BRASS_LIGHT);
      x += 134;
    }
    botaoUi(g, x, y, 132, h, pausado ? Idioma.t("f1.continuar", "Continuar") : Idioma.t("f1.pausar", "Pausar"),
        Idioma.t("pc.espaco", "espaço"), true, pausado,
        () -> pausado = !pausado);
    x += 140;
    botaoUi(g, x, y, 132, h, painel ? Idioma.t("pc.esconderPainel", "Esconder painel") : Idioma.t("pc.mostrarPainel", "Mostrar painel"), "H", true, false,
        () -> painel = !painel);
    int s = (int) (f.elapsed / 1000);
    String hora = String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    float lw = Math.max(70, largura(valor, hora) + 24);
    chip(g, VIEW_W - 10 - lw, y, lw, h, false);
    txt(rotulo, Idioma.t("pc.tempo", "Tempo"), VIEW_W - 10 - lw + 9, y + 5, CREAM_DIM);
    txt(valor, hora, VIEW_W - 10 - lw + 9, y + 23, BRASS_LIGHT);
  }

  /** O painel da fase — o que na web é o bloco de texto da gaveta. */
  private void painel(Pincel g) {
    float x = PAINEL_X, y = PAINEL_Y, w = PAINEL_W, pad = 14;
    // o fundo é desenhado depois de saber a altura: os textos vão numa
    // lista à parte e os retângulos do conteúdo também
    List<Runnable> conteudo = new ArrayList<>();
    float cy = y + pad;

    final float ty0 = cy;
    conteudo.add(() -> txt(titulo, Idioma.t("f1.gavetaTitulo", "A marcha"), x + pad, ty0 - 4, BRASS_LIGHT));
    cy += 36;
    final float tl = cy;
    conteudo.add(() -> txt(rotulo, Idioma.t("pc.curitybaData", "Curityba · 1809"), x + pad, tl, CREAM_DIM));
    cy += 22;

    if (!f.chegouAoSitio()) {
      long falta = Math.max(0, Math.round(f.estradaAte - f.sitio.x));
      String av = TelaNarrativa.plano(Idioma.t("f1.avisoEstrada",
          "São Felipe fica no fim do caminho: <strong>nenhuma obra pode ser "
          + "levantada antes de a estrada chegar ao sítio</strong>. Faltam {m} "
          + "passos — marque gente e clique na boca do sertão para pôr mais "
          + "machados na picada.", Map.of("m", falta)));
      medida.setText(rotulo, av, cor(CREAM), w - 2 * pad - 12, com.badlogic.gdx.utils.Align.left, true);
      final float ah = medida.height + 14, ay = cy;
      conteudo.add(() -> {
        g.fillStyle(0x4a2d12, 0.9f);
        g.fillRect(x + pad, ay, w - 2 * pad, ah);
        g.lineStyle(1, 0xc9881f, 0.8f);
        g.strokeRect(x + pad, ay, w - 2 * pad, ah);
        bloco(rotulo, av, x + pad + 6, ay + 6, w - 2 * pad - 12, CREAM);
      });
      cy += ah + 10;
    }

    final float to = cy;
    conteudo.add(() -> txt(valor, Idioma.t("f1.objetivos", "Objetivos"), x + pad, to, BRASS_LIGHT));
    cy += 26;
    for (Obra o : Fase1.OBRAS) {
      final float oy = cy;
      boolean feita = f.feitas.contains(o.id());
      Canteiro emObra = f.canteiroDe(o.id());
      conteudo.add(() -> {
        // a marca: um visto de latão na obra de pé, um ponto na que falta
        if (feita) {
          g.lineStyle(2, BRASS_LIGHT, 1);
          g.beginPath();
          g.moveTo(x + pad, oy + 13);
          g.lineTo(x + pad + 4, oy + 18);
          g.lineTo(x + pad + 11, oy + 7);
          g.strokePath();
        } else {
          g.fillStyle(CREAM_DIM, 1);
          g.fillCircle(x + pad + 5, oy + 13, 2);
        }
        txt(texto, nomeObra(o), x + pad + 18, oy + 3, feita ? CREAM_DIM : CREAM);
        if (feita) return;
        if (emObra != null) {
          long pct = Math.round(emObra.feito / emObra.esforco * 100);
          int quantos = 0;
          Fase1.Ponto lug = f.lugarDaObra.get(o.id());
          for (Pessoa u : f.vivos()) {
            if (Math.hypot(lug.x - u.x, lug.y - u.y) <= Fase1.OBRA_ALCANCE) quantos++;
          }
          float bx = x + 170, bw = 60;
          g.fillStyle(0x000000, 0.5f);
          g.fillRect(bx, oy + 9, bw, 6);
          g.fillStyle(BRASS_LIGHT, 1);
          g.fillRect(bx, oy + 9, bw * pct / 100f, 6);
          txt(rotulo, pct + "% · " + (quantos > 0 ? Idioma.t("f1.naObra", "{n} na obra", Map.of("n", quantos))
              : Idioma.t("f1.semGente", "sem ninguém")), bx + bw + 6,
              oy + 3, CREAM_DIM);
        } else {
          String custo = Hud.custo("madeira", (int) o.madeira())
              + (o.alimento() > 0 ? " · " + Hud.custo("alimento", (int) o.alimento()) : "");
          txt(rotulo, custo, x + pad + 18, oy + 19, f.podeObra(o) ? CREAM_DIM : 0x8a7a58);
          botaoUi(g, x + w - pad - 72, oy + 3, 72, 28, Idioma.t("f1.erguerCurto", "Erguer"), null, f.podeObra(o), false,
              () -> f.construir(o));
        }
      });
      cy += feita || emObra != null ? 24 : 35;
    }
    cy += 4;

    // os medidores
    double rev = 0;
    int degs = 0;
    for (Pessoa u : f.vivos()) {
      if (!u.classe.equals("degredado")) continue;
      rev += u.revolta / u.limite;
      degs++;
    }
    long pr = degs > 0 ? Math.round(rev / degs * 100) : 0;
    long pp = Math.round(f.paciencia * 100);
    final float my = cy;
    conteudo.add(() -> {
      medidor(g, x + pad, my, w - 2 * pad, Idioma.t("f1.medRevolta", "Revolta dos degredados"), pr,
          pr > 66 ? 0x963826 : pr > 33 ? 0xb8862f : 0x5c7a3d);
      medidor(g, x + pad, my + 36, w - 2 * pad, Idioma.t("f1.medPaciencia", "Paciência dos voluntários"), pp,
          pp < 25 ? 0x963826 : pp < 55 ? 0xb8862f : 0x5c7a3d);
    });
    cy += 74;

    // a intensidade
    final float iy = cy;
    conteudo.add(() -> {
      txt(rotulo, Idioma.t("f1.intensidade", "Intensidade do trabalho") + " (1 2 3)", x + pad, iy, CREAM_DIM);
      Fase1.Intensidade[] vs = Fase1.Intensidade.values();
      float bw = (w - 2 * pad - 2 * 6) / 3;
      for (int i = 0; i < vs.length; i++) {
        Fase1.Intensidade it = vs[i];
        botaoUi(g, x + pad + i * (bw + 6), iy + 20, bw, 28, Idioma.t("f1.nivel." + it.name().toLowerCase(java.util.Locale.ROOT), it.rotulo), null, true, f.intensidade == it,
            () -> f.intensidade = it);
      }
    });
    cy += 56;

    // as tecnologias
    final float tt = cy;
    conteudo.add(() -> txt(valor, Idioma.t("f1.tecnologiasTitulo", "Tecnologias da ferraria"), x + pad, tt, BRASS_LIGHT));
    cy += 28;
    for (Tecnologia t : Fase1.TECNOLOGIAS) {
      final float yy = cy;
      boolean tem = f.tecnologias.contains(t.id());
      medida.setText(rotulo, efeitoTec(t), cor(CREAM), w - 2 * pad - 124, com.badlogic.gdx.utils.Align.left, true);
      float hh = Math.max(46, medida.height + 26);
      conteudo.add(() -> {
        txt(botao, nomeTec(t), x + pad, yy, tem ? BRASS_LIGHT : CREAM);
        bloco(rotulo, efeitoTec(t), x + pad, yy + 20, w - 2 * pad - 124, CREAM_DIM);
        if (tem) {
          txt(rotulo, Idioma.t("f1.conquistada", "conquistada"), x + w - pad - 110, yy + 4, BRASS_LIGHT);
        } else {
          String custo = Idioma.t("pc.ferro", "ferro") + " " + (int) t.ferro()
              + (t.madeira() > 0 ? " · " + Idioma.t("pc.mad", "mad.") + " " + (int) t.madeira() : "")
              + (t.alimento() > 0 ? " · " + Idioma.t("pc.alim", "alim.") + " " + (int) t.alimento() : "");
          botaoUi(g, x + w - pad - 116, yy, 116, 40, Idioma.t("pc.forjar", "Forjar"), custo, f.podeTec(t), false, () -> {
            if (f.conquistar(t)) Progresso.ganharTecnologia(t.id());
          });
        }
      });
      cy += hh;
    }
    if (!f.feitas.contains("ferraria")) {
      final float ny = cy;
      conteudo.add(() -> txt(rotulo, Idioma.t("pc.dependemFerraria", "Dependem da ferraria de pé. O ferro não se repõe."), x + pad, ny, CREAM_DIM));
      cy += 22;
    }
    cy += pad;
    painelAte = cy;

    g.fillStyle(WOOD, 0.94f);
    g.fillRect(x, y, w, cy - y);
    g.lineStyle(1, BRASS, 1);
    g.strokeRect(x, y, w, cy - y);
    for (Runnable r : conteudo) r.run();
  }

  private void medidor(Pincel g, float x, float y, float w, String nome, long pct, int corBarra) {
    txt(rotulo, nome, x, y, CREAM_DIM);
    txt(rotulo, pct + "%", x + w - largura(rotulo, pct + "%"), y, CREAM);
    g.fillStyle(0x000000, 0.5f);
    g.fillRect(x, y + 20, w, 8);
    g.fillStyle(corBarra, 1);
    g.fillRect(x, y + 20, w * Math.min(100, pct) / 100f, 8);
  }

  /** O minimapa da marcha, em planta: não fura a névoa, mas a vila e o sítio aparecem sempre. */
  private void minimapa(Pincel g) {
    float ox = MINI_X, oy = MINI_Y, W = MINI_W, H = MINI_H;
    double ex = W / Fase1.WORLD_W, ey = H / Fase1.WORLD_H;
    g.fillStyle(0x3c4727, 1);
    g.fillRect(ox, oy, W, H);
    g.fillStyle(0x6d7c47, 1);
    g.fillRect((float) (ox + f.estradaAte * ex), (float) (oy + (f.eixoY - Fase1.CORREDOR) * ey),
        (float) ((Fase1.WORLD_W - f.estradaAte) * ex), (float) (Fase1.CORREDOR * 2 * ey));
    g.fillStyle(0x8a7247, 1);
    g.fillRect((float) (ox + f.estradaAte * ex), (float) (oy + (f.eixoY - 26) * ey),
        (float) ((Fase1.WORLD_W - f.estradaAte) * ex), (float) Math.max(1.5, 52 * ey));
    for (Frente fr : f.frentes) {
      if (fr.resta <= 0 || !f.explorado(fr.x, fr.y)) continue;
      g.fillStyle(fr.madeira ? 0x3f6b33 : 0x9a8a2e, 1);
      g.fillRect((float) (ox + fr.x * ex - 1.5), (float) (oy + fr.y * ey - 1.5), 3, 3);
    }
    double c = Fase1.CELULA, cw = c * ex, ch = c * ey;
    g.fillStyle(0x0a0d08, 0.86f);
    for (int i = 0; i < Math.ceil(Fase1.WORLD_W / c); i++) {
      for (int j = 0; j < Math.ceil(Fase1.WORLD_H / c); j++) {
        if (f.exploradaCelula(i, j)) continue;
        g.fillRect((float) (ox + i * cw), (float) (oy + j * ch), (float) Math.ceil(cw) + 0.5f,
            (float) Math.ceil(ch) + 0.5f);
      }
    }
    g.fillStyle(0xd8cdb4, 1);
    g.fillRect((float) (ox + f.vila.x * ex - 4), (float) (oy + f.eixoY * ey - 3), 8, 6);
    g.lineStyle(1.4f, 0xe0bb6f, f.chegouAoSitio() ? 1 : 0.55f);
    g.strokeEllipse((float) (ox + f.sitio.x * ex), (float) (oy + f.eixoY * ey), 10, 10);
    if (!f.chegouAoSitio()) {
      g.lineStyle(1.6f, 0xc9881f, 1);
      g.beginPath();
      g.moveTo((float) (ox + f.estradaAte * ex), (float) (oy + (f.eixoY - Fase1.CORREDOR) * ey));
      g.lineTo((float) (ox + f.estradaAte * ex), (float) (oy + (f.eixoY + Fase1.CORREDOR) * ey));
      g.strokePath();
    }
    for (Pessoa u : f.todos()) {
      if (!u.viva) continue;
      g.fillStyle(u.trabalha ? 0xe0bb6f : 0x9fb6d8, 1);
      g.fillCircle((float) (ox + u.x * ex), (float) (oy + u.y * ey), u.trabalha ? 1.5f : 1.2f);
    }
    // o losango da tela, preso ao mundo
    double[][] cs = {telaParaMundo(0, 0), telaParaMundo(VIEW_W, 0), telaParaMundo(VIEW_W, VIEW_H),
        telaParaMundo(0, VIEW_H)};
    g.lineStyle(1, 0xf3e7c9, 0.9f);
    g.beginPath();
    for (int k = 0; k < cs.length; k++) {
      float px = (float) (ox + Math.max(0, Math.min(Fase1.WORLD_W, cs[k][0])) * ex);
      float py = (float) (oy + Math.max(0, Math.min(Fase1.WORLD_H, cs[k][1])) * ey);
      if (k == 0) g.moveTo(px, py); else g.lineTo(px, py);
    }
    g.closePath();
    g.strokePath();
    g.lineStyle(1, BRASS, 1);
    g.strokeRect(ox, oy, W, H);
  }

  /** A ficha de quem está marcado e as ordens que o grupo aceita. */
  private void rodape(Pincel g) {
    List<Pessoa> sel = selecao();
    if (sel.isEmpty()) {
      rodapeY = Float.MAX_VALUE;
      menuObras = false;
      return;
    }
    // ao lado do painel, quando ele está aberto: o painel não some debaixo
    float x = painel ? PAINEL_X + PAINEL_W + 10 : 10;
    float h = 112, y = VIEW_H - h - 10, w = VIEW_W - 10 - x;
    rodapeY = y;
    rodapeX = x;
    g.fillStyle(WOOD, 0.95f);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, BRASS, 1);
    g.strokeRect(x, y, w, h);

    List<Pessoa> tropas = new ArrayList<>(), obreiros = new ArrayList<>();
    for (Pessoa u : sel) (u.tropa() ? tropas : obreiros).add(u);
    Pessoa um = sel.size() == 1 ? sel.get(0) : null;
    String nome = um != null ? tipo(um) : Idioma.t("f1.marcados", "{n} marcados", Map.of("n", sel.size()));
    txt(titulo, nome, x + 16, y + 8, BRASS_LIGHT);
    if (um == null) txt(rotulo, Idioma.t("pc.trabalhamEscolta", "{t} trabalham · {e} de escolta",
        Map.of("t", obreiros.size(), "e", tropas.size())), x + 16, y + 50, CREAM_DIM);

    // a barra: o que sobra de paciência de quem está marcado
    double frac = 1;
    if (!obreiros.isEmpty()) {
      double soma = 0;
      int n = 0;
      for (Pessoa u : obreiros) {
        if (!u.classe.equals("degredado")) continue;
        soma += u.revolta / u.limite;
        n++;
      }
      frac = n > 0 ? 1 - soma / n : f.paciencia;
    }
    frac = Math.max(0, Math.min(1, frac));
    g.fillStyle(0x000000, 0.5f);
    g.fillRect(x + 16, y + 72, 220, 8);
    g.fillStyle(frac < 0.25 ? 0x963826 : frac < 0.55 ? 0xb8862f : 0x5c7a3d, 1);
    g.fillRect(x + 16, y + 72, (float) (220 * frac), 8);

    // os atributos
    List<String[]> attrs = new ArrayList<>();
    if (!tropas.isEmpty() && obreiros.isEmpty()) {
      attrs.add(new String[] {Idioma.t("f1.attr.papel", "papel"), Idioma.t("f1.attr.escolta", "escolta")});
      attrs.add(new String[] {Idioma.t("f1.attr.trabalha", "trabalha"), Idioma.t("f1.attr.nao", "não")});
    } else {
      int cortando = 0, colhendo = 0, naPicada = 0, naObra = 0, indo = 0, voltando = 0;
      for (Pessoa u : obreiros) {
        if (u.carga > 0) { voltando++; continue; }
        if (u.explorarAte != null) { indo++; continue; }
        if (u.naEstrada && u.comVaga) { naPicada++; continue; }
        if (f.canteiroDaPessoa(u) != null) { naObra++; continue; }
        if (u.frente >= 0) {
          Frente fr = f.frentePorId(u.frente);
          if (fr != null && fr.madeira) cortando++; else if (fr != null) colhendo++;
        }
      }
      if (naObra > 0) attrs.add(new String[] {Idioma.t("f1.attr.obra", "na obra"), "" + naObra});
      if (naPicada > 0) attrs.add(new String[] {Idioma.t("f1.attr.picada", "na picada"), "" + naPicada});
      if (cortando > 0) attrs.add(new String[] {Idioma.t("f1.attr.madeira", "na madeira"), "" + cortando});
      if (colhendo > 0) attrs.add(new String[] {Idioma.t("f1.attr.comida", "na comida"), "" + colhendo});
      if (voltando > 0) attrs.add(new String[] {Idioma.t("f1.attr.carga", "com carga"), "" + voltando});
      if (indo > 0) attrs.add(new String[] {Idioma.t("f1.attr.indo", "a caminho"), "" + indo});
      if (!tropas.isEmpty()) attrs.add(new String[] {Idioma.t("f1.attr.escoltaN", "de escolta"), "" + tropas.size()});
      if (attrs.isEmpty()) attrs.add(new String[] {Idioma.t("f1.attr.estado", "estado"), f.marchaInicial ? Idioma.t("f1.attr.marchando", "em marcha") : Idioma.t("f1.attr.semServico", "sem serviço")});
    }
    float ax = x + 256;
    for (int i = 0; i < attrs.size(); i++) {
      float cx = ax + (i % 2) * 150, cy = y + 16 + (i / 2) * 26;
      txt(rotulo, attrs.get(i)[0], cx, cy + 2, CREAM_DIM);
      txt(texto, attrs.get(i)[1], cx + 82, cy, CREAM);
    }

    // as ordens
    float bx = x + 560, by = y + 14, bw = 126, bh = 84, gap = 8;
    List<Object[]> acoes = new ArrayList<>();
    if (menuObras && !obreiros.isEmpty() && f.chegouAoSitio()) {
      acoes.add(new Object[] {Idioma.t("f1.acao.voltar", "Voltar"), Idioma.t("pc.asOrdens", "às ordens"), true, false, (Runnable) () -> menuObras = false});
      boolean alguma = false;
      Obra menor = null;
      for (Obra o : Fase1.OBRAS) {
        if (f.feitas.contains(o.id()) || f.canteiroDe(o.id()) != null) continue;
        boolean pode = f.podeObra(o);
        alguma |= pode;
        if (menor == null || o.madeira() < menor.madeira()) menor = o;
        String custo = Idioma.t("pc.mad", "mad.") + " " + (int) o.madeira()
            + (o.alimento() > 0 ? " · " + Idioma.t("pc.alim", "alim.") + " " + (int) o.alimento() : "");
        acoes.add(new Object[] {nomeObra(o), custo, pode, false, (Runnable) () -> {
          if (f.erguer(o, selecao())) menuObras = false;
        }});
      }
      if (menor == null) {
        txt(texto, Idioma.t("f1.menuVazio", "Não falta obra nenhuma por encomendar."), bx + bw + gap + 10, by + 30, CREAM_DIM);
      } else if (!alguma) {
        txt(rotulo, Idioma.t("f1.faltaMaterial", "Falta material: a obra mais barata pede {m} de madeira e há {h}. "
            + "A turma colhe sozinha.", Map.of("m", (int) menor.madeira(), "h", (long) Math.floor(f.madeira))), bx, by + bh + 2, CREAM_DIM);
      }
    } else {
      if (!obreiros.isEmpty()) {
        boolean temCanteiro = f.canteiros.stream().anyMatch(Canteiro::aberto);
        acoes.add(new Object[] {Idioma.t("f1.acao.erguer", "Erguer"), f.chegouAoSitio() ? Idioma.t("pc.escolherObra", "escolher a obra")
            : Idioma.t("pc.semEstrada", "sem estrada ainda"),
            f.chegouAoSitio(), menuObras, (Runnable) () -> menuObras = !menuObras});
        if (temCanteiro) {
          acoes.add(new Object[] {Idioma.t("f1.acao.construir", "Ao canteiro"), Idioma.t("pc.cliqueCanteiro", "clique num canteiro"), true, "construir".equals(armado),
              (Runnable) () -> armado = "construir".equals(armado) ? null : "construir"});
        }
        if (!f.chegouAoSitio()) {
          acoes.add(new Object[] {Idioma.t("f1.acao.picada", "Picada"), Idioma.t("pc.pontaEstrada", "à ponta da estrada"), true, false,
              (Runnable) () -> f.picada(selecao())});
        }
        acoes.add(new Object[] {Idioma.t("f1.acao.explorar", "Explorar"), Idioma.t("pc.cliqueCampo", "clique no campo"), true, "explorar".equals(armado),
            (Runnable) () -> armado = "explorar".equals(armado) ? null : "explorar"});
        acoes.add(new Object[] {Idioma.t("f1.acao.colher", "Ao serviço"), Idioma.t("pc.trabalhoQueAchar", "trabalho que achar"), true, false, (Runnable) () -> {
          f.aoServico(selecao());
          armado = null;
        }});
      }
      if (!tropas.isEmpty()) {
        acoes.add(new Object[] {Idioma.t("f1.acao.escoltar", "Ao posto"), Idioma.t("pc.escoltaVolta", "a escolta volta"), true, false, (Runnable) () -> f.aoPosto(selecao())});
      }
    }
    for (int i = 0; i < acoes.size(); i++) {
      Object[] a = acoes.get(i);
      float w2 = Math.min(bw, (x + w - 10 - bx) / acoes.size() - gap);
      botaoUi(g, bx + i * (w2 + gap), by, w2, bh, (String) a[0], (String) a[1], (Boolean) a[2],
          (Boolean) a[3], (Runnable) a[4]);
    }
  }

  private static String tipo(Pessoa u) {
    if (u.tropa()) {
      return switch (u.kind) {
        case "soldado" -> Idioma.t("f1.tipo.soldado", "Soldado");
        case "miliciano" -> Idioma.t("f1.tipo.miliciano", "Miliciano");
        case "dragao" -> Idioma.t("f1.tipo.dragao", "Dragão");
        default -> u.kind;
      };
    }
    return u.classe.equals("degredado") ? Idioma.t("f1.tipo.degredado", "Degredado")
        : Idioma.t("f1.tipo.voluntario", "Voluntário");
  }

  // os nomes no idioma corrente: o localize de f1.obras e f1.tecnologias, como a cena
  private final com.badlogic.gdx.utils.JsonValue txtObras, txtTec;

  private static com.badlogic.gdx.utils.JsonValue obrasPt() {
    var o = new com.badlogic.gdx.utils.JsonValue(com.badlogic.gdx.utils.JsonValue.ValueType.object);
    for (Fase1.Obra ob : Fase1.OBRAS) o.addChild(ob.id(), new com.badlogic.gdx.utils.JsonValue(ob.nome()));
    return o;
  }

  private static com.badlogic.gdx.utils.JsonValue tecPt() {
    var o = new com.badlogic.gdx.utils.JsonValue(com.badlogic.gdx.utils.JsonValue.ValueType.object);
    for (Tecnologia t : Fase1.TECNOLOGIAS) {
      var v = new com.badlogic.gdx.utils.JsonValue(com.badlogic.gdx.utils.JsonValue.ValueType.object);
      v.addChild("nome", new com.badlogic.gdx.utils.JsonValue(t.nome()));
      v.addChild("efeito", new com.badlogic.gdx.utils.JsonValue(t.efeito()));
      o.addChild(t.id(), v);
    }
    return o;
  }

  String nomeObra(Fase1.Obra o) {
    return txtObras.getString(o.id(), o.nome());
  }

  String nomeTec(Tecnologia t) {
    return txtTec.get(t.id()).getString("nome");
  }

  String efeitoTec(Tecnologia t) {
    return txtTec.get(t.id()).getString("efeito");
  }

  /** O aviso no idioma corrente: o núcleo guarda a chave do jogo junto do português. */
  String textoDoAviso(Fase1.Aviso a) {
    if ("f1.obraPronta".equals(a.chave())) {
      for (Fase1.Obra o : Fase1.OBRAS) {
        if (a.texto().equals(o.nome() + " de pé.")) {
          return Idioma.t(a.chave(), "{obra} de pé.", Map.of("obra", nomeObra(o)));
        }
      }
    }
    return Idioma.t(a.chave(), a.texto());
  }

  /** A faixa: o impasse manda em qualquer outro aviso. */
  private void faixa(Pincel g) {
    String msg = null;
    boolean grave = false;
    if (f.semOndeTrabalhar()) {
      msg = Idioma.t("f1.semFrente", "Não há mais o que cortar nem o que colher no que já se conhece. "
          + "Clique no campo para mandar explorar — ou a expedição para por aqui.");
      grave = true;
    } else if (f.aviso != null && f.elapsed - f.aviso.em() < 7000) {
      msg = textoDoAviso(f.aviso);
    }
    if (msg == null) return;
    float w = Math.min(900, largura(texto, msg) + 40), h = 40;
    float x = (VIEW_W - w) / 2, y = Math.min(rodapeY, VIEW_H) - h - 14;
    g.fillStyle(grave ? AVISO_GRAVE : CHIP, 0.92f);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, grave ? FOME_BORDA : BRASS, 1);
    g.strokeRect(x, y, w, h);
    medida.setText(texto, msg, cor(CREAM), w - 40, com.badlogic.gdx.utils.Align.center, true);
    textos.add(new Texto(texto, msg, x + 20, y + (h - medida.height) / 2 - 2, CREAM, 0));
  }

  /** O painel do fim: a vitória com o resumo; a derrota com o que a história guardou. */
  private void fim(Pincel g) {
    if (f.resultado == null) return;
    g.fillStyle(0x000000, 0.55f);
    g.fillRect(0, 0, VIEW_W, VIEW_H);
    float w = 760, h = 300, x = (VIEW_W - w) / 2, y = (VIEW_H - h) / 2;
    g.fillStyle(WOOD, 0.98f);
    g.fillRect(x, y, w, h);
    g.lineStyle(2, BRASS, 1);
    g.strokeRect(x, y, w, h);
    if ("vitoria".equals(f.resultado)) {
      txt(titulo, Idioma.t("f1.fimTitulo", "Trajeto Curitiba até São Felipe concluído"), x + 30, y + 30, BRASS_LIGHT);
      bloco(texto, Idioma.t("f1.fimResumo", "Oito obras de pé, {min} minutos de marcha, {d} desertores.",
          Map.of("min", String.format(Locale.ROOT, "%.1f", f.elapsed / 60000), "d", f.desertaram)),
          x + 30, y + 96, w - 60, CREAM);
      if (!f.tecnologias.isEmpty()) {
        List<String> nomes = new ArrayList<>();
        for (Tecnologia t : Fase1.TECNOLOGIAS) if (f.tecnologias.contains(t.id())) nomes.add(nomeTec(t));
        bloco(texto, Idioma.t("pc.tecnologiasSeguem", "Tecnologias que seguem com a expedição: {lista}.",
            Map.of("lista", String.join(", ", nomes))), x + 30, y + 136, w - 60, CREAM_DIM);
      }
    } else {
      txt(titulo, Idioma.t("f1.fimDerrota", "A expedição se dissolveu"), x + 30, y + 30, BRASS_LIGHT);
      bloco(texto, TelaNarrativa.plano(Idioma.t("f1.fimDerrotaTexto",
          "Sem gente, não há marcha: esta partida acaba aqui. <strong>O que está "
          + "documentado não muda com isso</strong> — a expedição de 1810 chegou aos "
          + "campos, o Fortim Atalaia foi erguido em 17 de junho, resistiu ao ataque "
          + "de 29 de agosto, e a freguesia foi fundada em 9 de dezembro de 1819.")),
          x + 30, y + 96, w - 60, CREAM);
    }
    txt(rotulo, Idioma.t("pc.enterVoltaMapa", "Enter volta ao mapa da campanha"), x + 30, y + h - 40, CREAM_DIM);
  }

  // ------------------------------------------------------------ o HUD toma o clique

  private Botao botaoEm(double px, double py) {
    for (Botao b : botoes) if (b.contem(px, py)) return b;
    return null;
  }

  private boolean noMinimapa(double px, double py) {
    return px >= MINI_X && px <= MINI_X + MINI_W && py >= MINI_Y && py <= MINI_Y + MINI_H;
  }

  private boolean sobreOHud(double px, double py) {
    return py < 62 || (py >= rodapeY && px >= rodapeX) || noMinimapa(px, py)
        || (painel && px >= PAINEL_X && px <= PAINEL_X + PAINEL_W && py >= PAINEL_Y && py <= painelAte);
  }

  private boolean clicarNoHud(double px, double py) {
    if (noMinimapa(px, py)) {
      double fx = Math.max(0, Math.min(1, (px - MINI_X) / MINI_W));
      double fy = Math.max(0, Math.min(1, (py - MINI_Y) / MINI_H));
      centrarEm(fx * Fase1.WORLD_W, fy * Fase1.WORLD_H);
      return true;
    }
    Botao b = botaoEm(px, py);
    if (b != null) {
      if (b.ativo()) b.acao().run();
      return true;
    }
    return sobreOHud(px, py);
  }

  public void dispose() {
    if (lote != null) lote.dispose();
    if (sprites != null) sprites.dispose();
    for (BitmapFont fo : new BitmapFont[] {rotulo, valor, botao, titulo, texto}) if (fo != null) fo.dispose();
  }
}
