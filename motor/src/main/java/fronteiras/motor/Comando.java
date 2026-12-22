package fronteiras.motor;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import fronteiras.sim.Batalha;
import fronteiras.sim.Frente;
import fronteiras.sim.Lado;
import fronteiras.sim.Receita;
import fronteiras.sim.Tipo;
import fronteiras.sim.Unidade;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * O JOGADOR NO TABULEIRO: seleção e ordens, como os handlers de ponteiro da
 * cena 06 (pointerdown, pointermove, pointerup).
 *
 * <p>Botão esquerdo: clique seleciona uma unidade sua (Ctrl soma ou tira,
 * Alt ou duplo clique pega todas do mesmo tipo); arrastar seleciona numa
 * caixa (Ctrl soma). Com seleção, o clique dá a ordem: no inimigo, atacar;
 * numa frente de trabalho, colher; no chão, ir — em formação, e o ponto
 * vira o novo posto. Clique no portão abre e fecha. Botão direito limpa a
 * seleção e desarma o modo.
 *
 * <p>Teclado (no lugar dos botões do HUD do jogo, que ainda não existem
 * no desktop): com um prédio seu selecionado, 1 e 2 encomendam a primeira
 * e a segunda receita e X cancela; R arma o plantio (com trabalhador
 * selecionado), C a catequese (com o capelão), U a cura (com capelão ou
 * pajé) — o próximo clique escolhe onde ou quem.
 *
 * <p>Ficam de fora, por enquanto, as ordens que dependem de partes que o
 * núcleo não tem: caçar lobo (fauna), pescar num ponto novo do rio e
 * promover uma árvore do cenário a frente de trabalho.
 *
 * <p>Coordenadas: o que chega aqui já é tela VIRTUAL (1600 x 900, Y para
 * baixo), convertida pela Tela; o mundo sai pela projeção do Campo menos
 * a câmera — o worldToScreen e o screenToWorld do jogo.
 */
public final class Comando extends InputAdapter {

  /** DRAG_THRESHOLD do jogo, em pixels de tela. */
  private static final double ARRASTO = 6;
  /** O duplo clique do jogo: 380 ms no mesmo alvo. */
  private static final long DUPLO_MS = 380;
  /** ALTURA_PORTAO do jogo: o portão tem altura, e o clique vale nela. */
  private static final double ALTURA_PORTAO = 54;

  private final Batalha b;
  private final Mapa mapa;
  private final Camera camera;
  private final Tela tela;
  private final Lado eu;

  /** Na ordem em que entraram, como o selectedIds do jogo. */
  public final List<Integer> selecionados = new ArrayList<>();
  private double[] inicio, atual;
  private boolean arrastando;
  public boolean plantando, catequizando, curando;
  private int ultimoCliqueId = -1;
  private long ultimoCliqueEm;
  private boolean ctrl, alt;

  public Comando(Batalha b, Mapa mapa, Camera camera, Tela tela) {
    this.b = b;
    this.mapa = mapa;
    this.camera = camera;
    this.tela = tela;
    this.eu = b.config().lado();
  }

  // ------------------------------------------------------- projeção

  private double[] naTela(double x, double y) {
    Arte.Ponto p = Campo.proj(x, y);
    return new double[] {p.x() - camera.camRX, p.y() - camera.camRY};
  }

  private double[] noMundo(double sx, double sy) {
    return Campo.desproj(sx + camera.camRX, sy + camera.camRY);
  }

  // ---------------------------------------------------- entrada bruta

  @Override
  public boolean keyDown(int k) {
    if (k == Input.Keys.CONTROL_LEFT || k == Input.Keys.CONTROL_RIGHT) ctrl = true;
    if (k == Input.Keys.ALT_LEFT || k == Input.Keys.ALT_RIGHT) alt = true;
    if (b.desfecho() != Batalha.Desfecho.INDEFINIDO) return false;
    List<Unidade> sel = selecao();
    Unidade predio = sel.stream().filter(u -> u.tipo().ehPredio()).findFirst().orElse(null);
    switch (k) {
      case Input.Keys.NUM_1, Input.Keys.NUM_2 -> {
        if (predio == null) return false;
        List<Receita> rs = Receita.de(predio.tipo());
        int i = k == Input.Keys.NUM_1 ? 0 : 1;
        if (i < rs.size()) b.encomendar(predio, rs.get(i).forma());
        return true;
      }
      case Input.Keys.X -> {
        if (predio != null) b.cancelarEncomenda(predio);
        return predio != null;
      }
      case Input.Keys.R -> {
        plantando = sel.stream().anyMatch(u -> u.tipo() == Tipo.TRABALHADOR || u.tipo() == Tipo.ALDEAO);
        catequizando = curando = false;
        return true;
      }
      case Input.Keys.C -> {
        catequizando = sel.stream().anyMatch(u -> u.tipo() == Tipo.PADRE);
        plantando = curando = false;
        return true;
      }
      case Input.Keys.U -> {
        curando = sel.stream().anyMatch(u -> u.tipo() == Tipo.PADRE || u.tipo() == Tipo.PAJE);
        plantando = catequizando = false;
        return true;
      }
      default -> {
        return false;
      }
    }
  }

  @Override
  public boolean keyUp(int k) {
    if (k == Input.Keys.CONTROL_LEFT || k == Input.Keys.CONTROL_RIGHT) ctrl = false;
    if (k == Input.Keys.ALT_LEFT || k == Input.Keys.ALT_RIGHT) alt = false;
    return false;
  }

  @Override
  public boolean touchDown(int wx, int wy, int pointer, int botao) {
    if (b.desfecho() != Batalha.Desfecho.INDEFINIDO) return false;
    if (botao == Input.Buttons.RIGHT) {
      selecionados.clear();
      plantando = catequizando = curando = false;
      return true;
    }
    if (botao != Input.Buttons.LEFT) return false;
    double[] v = tela.paraVirtual(wx, wy);
    apertar(v[0], v[1]);
    return true;
  }

  /** O pointerdown do botão esquerdo, em tela virtual. */
  public void apertar(double px, double py) {
    inicio = new double[] {px, py};
    atual = inicio;
    arrastando = false;
  }

  /** O pointermove com o botão apertado, em tela virtual. */
  public void arrastar(double px, double py) {
    if (inicio == null) return;
    atual = new double[] {px, py};
    if (!arrastando && Math.hypot(atual[0] - inicio[0], atual[1] - inicio[1]) > ARRASTO) {
      arrastando = true;
    }
  }

  @Override
  public boolean touchDragged(int wx, int wy, int pointer) {
    if (inicio == null) return false;
    double[] v = tela.paraVirtual(wx, wy);
    arrastar(v[0], v[1]);
    return true;
  }

  @Override
  public boolean touchUp(int wx, int wy, int pointer, int botao) {
    if (inicio == null || botao != Input.Buttons.LEFT) return false;
    double[] v = tela.paraVirtual(wx, wy);
    soltar(v[0], v[1], ctrl, alt, System.currentTimeMillis());
    return true;
  }

  /** A caixa de seleção em curso, em tela virtual, ou null. */
  public double[] caixa() {
    if (!arrastando || inicio == null || atual == null) return null;
    return new double[] {Math.min(inicio[0], atual[0]), Math.min(inicio[1], atual[1]),
        Math.abs(atual[0] - inicio[0]), Math.abs(atual[1] - inicio[1])};
  }

  // ------------------------------------------------- o pointerup do jogo

  /** O clique (ou o fim do arrasto) em (px, py) de tela virtual. */
  public void soltar(double px, double py, boolean soma, boolean lote, long agora) {
    if (b.desfecho() != Batalha.Desfecho.INDEFINIDO || inicio == null) return;
    if (arrastando) {
      double x0 = Math.min(inicio[0], px), x1 = Math.max(inicio[0], px);
      double y0 = Math.min(inicio[1], py), y1 = Math.max(inicio[1], py);
      List<Integer> dentro = new ArrayList<>();
      for (Unidade u : b.unidades()) {
        if (!u.viva() || u.lado() != eu || u.passo() == 0 || u.escondida()) continue;
        double[] s = naTela(u.x(), u.y());
        if (s[0] >= x0 && s[0] <= x1 && s[1] >= y0 && s[1] <= y1) dentro.add(u.id());
      }
      if (!dentro.isEmpty()) {
        if (soma) {
          for (int id : dentro) if (!selecionados.contains(id)) selecionados.add(id);
        } else {
          selecionados.clear();
          selecionados.addAll(dentro);
        }
      }
      inicio = atual = null;
      arrastando = false;
      return;
    }
    inicio = atual = null;
    arrastando = false;

    // o portão é do fortim: jogando de kaingang o clique nele não abre nada
    // (quem guarda a paliçada é que decide), mas também não vira ordem
    if (sobreOPortao(px, py)) {
      if (eu == Lado.COLONIAL) b.abrirPortao(!b.portaoAberto());
      return;
    }
    if (curando) {
      Unidade tratador = selecao().stream()
          .filter(u -> (u.tipo() == Tipo.PAJE || u.tipo() == Tipo.PADRE) && u.lado() == eu)
          .findFirst().orElse(null);
      Unidade alvo = tratador == null ? null
          : unidadeEm(px, py, o -> b.podeSerCurado(o, tratador), 16 * Mundo.AMPLIACAO);
      curando = false;
      if (alvo != null) b.mandarCurar(tratador, alvo);
      return;
    }
    if (catequizando) {
      Unidade alvo = unidadeEm(px, py, b::podeSerCatequizado, 16 * Mundo.AMPLIACAO);
      catequizando = false;
      Unidade padre = selecao().stream().filter(u -> u.tipo() == Tipo.PADRE).findFirst().orElse(null);
      if (alvo != null && padre != null) b.mandarCatequese(padre, alvo);
      return;
    }
    if (plantando) {
      plantando = false;
      List<Unidade> livres = selecao().stream()
          .filter(u -> u.tipo() == Tipo.TRABALHADOR || u.tipo() == Tipo.ALDEAO).toList();
      double[] w = noMundo(px, py);
      b.mandarPlantar(livres, w[0], w[1]);
      return;
    }

    Unidade inimigo = unidadeEm(px, py, u -> u.lado() != eu && u.viva() && !u.escondida(), 16 * Mundo.AMPLIACAO);
    if (inimigo == null) {
      inimigo = unidadeEm(px, py, u -> u.lado() != eu && u.viva() && u.tipo().ehPredio(), 44);
    }
    Unidade meu = unidadeEm(px, py, u -> u.lado() == eu && u.viva() && u.passo() != 0, 16);
    if (meu == null) {
      meu = unidadeEm(px, py, u -> u.lado() == eu && u.viva() && u.tipo().ehPredio(), 44);
    }
    Frente frente = frenteEm(px, py);

    if (meu != null) {
      boolean duplo = ultimoCliqueId == meu.id() && agora - ultimoCliqueEm < DUPLO_MS;
      if (soma) {
        if (selecionados.contains(meu.id())) selecionados.remove(Integer.valueOf(meu.id()));
        else selecionados.add(meu.id());
      } else {
        selecionados.clear();
        selecionados.add(meu.id());
        if (lote || duplo) selecionarPorTipo();
      }
      ultimoCliqueId = meu.id();
      ultimoCliqueEm = agora;
      return;
    }
    List<Unidade> sel = selecao();
    if (sel.isEmpty()) return;
    if (inimigo != null && (inimigo.tipo() == Tipo.ALDEIA_MULHER || inimigo.tipo() == Tipo.ALDEIA_CRIANCA)) {
      return;   // civil não é alvo
    }
    fronteiras.sim.Terreno.Obstaculo arvore = frente == null ? cenarioEm(px, py) : null;
    Batalha.Lobo lobo = (frente == null && arvore == null) ? loboEm(px, py) : null;
    boolean comColetor = sel.stream().anyMatch(Unidade::coleta);
    double[] w0 = noMundo(px, py);
    if (inimigo != null) {
      b.mandarAtacar(sel, inimigo);
    } else if (lobo != null && comColetor) {
      b.cacarLobo(lobo, sel);
    } else if (frente != null && comColetor) {
      b.mandarColher(sel, frente);
    } else if (arvore != null && comColetor) {
      b.colherArvore(arvore, sel);
    } else if (b.pescarEm(w0[0], w0[1], sel)) {
      // clique na água: foi pescar
    } else {
      int cols = (int) Math.ceil(Math.sqrt(sel.size()));
      int linhas = (int) Math.ceil(sel.size() / (double) cols);
      for (int i = 0; i < sel.size(); i++) {
        int row = i / cols, col = i % cols;
        double offX = (col - (cols - 1) / 2.0) * 22;
        double offY = (row - (linhas - 1) / 2.0) * 22;
        double[] w = noMundo(px + offX, py + offY);
        b.mandarIr(sel.get(i), w[0], w[1]);
      }
    }
  }

  /** As unidades selecionadas e vivas, na ordem da lista do núcleo. */
  public List<Unidade> selecao() {
    List<Unidade> out = new ArrayList<>();
    for (Unidade u : b.unidades()) if (u.viva() && selecionados.contains(u.id())) out.add(u);
    return out;
  }

  private void selecionarPorTipo() {
    List<Unidade> base = selecao();
    if (base.isEmpty()) return;
    selecionados.clear();
    for (Unidade u : b.unidades()) {
      if (!u.viva() || u.lado() != eu || u.escondida() || u.passo() == 0) continue;
      if (base.stream().anyMatch(o -> o.tipo() == u.tipo())) selecionados.add(u.id());
    }
  }

  private Unidade unidadeEm(double px, double py, Predicate<Unidade> filtro, double raio) {
    Unidade achou = null;
    double melhor = raio;
    for (Unidade u : b.unidades()) {
      if (!filtro.test(u)) continue;
      double[] s = naTela(u.x(), u.y());
      double d = Math.hypot(s[0] - px, s[1] - py);
      if (d < melhor) { melhor = d; achou = u; }
    }
    return achou;
  }

  private Frente frenteEm(double px, double py) {
    Frente achou = null;
    double melhor = 18;
    for (Frente f : b.frentes()) {
      if (f.acabou()) continue;
      double[] s = naTela(f.x(), f.y());
      double d = Math.hypot(s[0] - px, s[1] - py);
      if (d < melhor) { melhor = d; achou = f; }
    }
    return achou;
  }

  /**
   * A árvore do cenário sob o ponteiro (araucária, pinheiro, frutífera) —
   * o cenarioAt do jogo, que mira o meio da copa (o chão menos 45% da altura).
   */
  private fronteiras.sim.Terreno.Obstaculo cenarioEm(double px, double py) {
    fronteiras.sim.Terreno.Obstaculo achou = null;
    double melhor = 26;
    for (fronteiras.sim.Terreno.Obstaculo o : b.caminho().terreno().obstaculos()) {
      if (!o.tipo().equals("araucaria") && !o.tipo().equals("pinheiro") && !o.tipo().equals("frutifera")) continue;
      Mapa.Item it = RetratoDoNucleo.itemEm(mapa, o.x(), o.y());
      double h = it == null ? 0 : it.h();
      double[] s = naTela(o.x(), o.y());
      double d = Math.hypot(s[0] - px, (s[1] - h * 0.45) - py);
      if (d < melhor) { melhor = d; achou = o; }
    }
    return achou;
  }

  /** O lobo sob o ponteiro — o loboAt do jogo. */
  private Batalha.Lobo loboEm(double px, double py) {
    Batalha.Lobo achou = null;
    double melhor = 26;
    for (Batalha.Lobo l : b.lobos()) {
      double[] s = naTela(l.x(), l.y());
      double d = Math.hypot(s[0] - px, (s[1] - 10) - py);
      if (d < melhor) { melhor = d; achou = l; }
    }
    return achou;
  }

  /** O clique está no portão? A faixa entre o chão e o topo, perto da linha dele. */
  private boolean sobreOPortao(double px, double py) {
    if (mapa.portaoA == null) return false;
    double[] a = naTela(mapa.portaoA.x(), mapa.portaoA.y());
    double[] c = naTela(mapa.portaoB.x(), mapa.portaoB.y());
    double vx = c[0] - a[0], vy = c[1] - a[1];
    double comp2 = vx * vx + vy * vy;
    double t = comp2 > 0 ? ((px - a[0]) * vx + (py - a[1]) * vy) / comp2 : 0;
    t = Math.max(0, Math.min(1, t));
    double cx = a[0] + vx * t, cy = a[1] + vy * t;
    return Math.abs(px - cx) < 24 && py < cy + 12 && py > cy - ALTURA_PORTAO - 14;
  }

  /** A caixa de seleção, como o uiGraphics do jogo a desenha. */
  public void desenhar(Pincel g) {
    double[] c = caixa();
    if (c == null) return;
    g.lineStyle(1.4f, 0xe0bb6f, 0.85f);
    g.strokeRect((float) c[0], (float) c[1], (float) c[2], (float) c[3]);
    g.fillStyle(0xe0bb6f, 0.08f);
    g.fillRect((float) c[0], (float) c[1], (float) c[2], (float) c[3]);
  }
}
