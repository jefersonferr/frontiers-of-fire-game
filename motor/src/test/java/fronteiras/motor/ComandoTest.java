package fronteiras.motor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fronteiras.sim.Batalha;
import fronteiras.sim.Config;
import fronteiras.sim.Frente;
import fronteiras.sim.Lado;
import fronteiras.sim.Tipo;
import fronteiras.sim.Unidade;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A ENTRADA DO JOGADOR, sem janela: o Comando recebe cliques em tela
 * virtual e o teste confere o que chega ao núcleo — a mesma regra dos
 * handlers de ponteiro da cena 06.
 */
class ComandoTest {

  private Batalha b;
  private Camera cam;
  private Comando c;

  @BeforeEach
  void montar() {
    b = new Batalha(Config.padrao(1810L));
    Mapa m = Mapa.daBatalha();
    // a câmera em cima do fortim, como a partida começa
    cam = new Camera(m.camX, m.camY);
    c = new Comando(b, m, cam, null);
  }

  private double[] naTela(Unidade u) {
    Arte.Ponto p = Campo.proj(u.x(), u.y());
    return new double[] {p.x() - cam.camRX, p.y() - cam.camRY};
  }

  private void clicar(double x, double y) {
    c.apertar(x, y);
    c.soltar(x, y, false, false, 0);
  }

  private List<Unidade> doTipo(Tipo t) {
    return b.unidades().stream().filter(u -> u.tipo() == t && u.lado() == Lado.COLONIAL).toList();
  }

  @Test
  @DisplayName("clique numa unidade sua seleciona só ela; duplo clique pega todas do tipo")
  void cliqueEDuplo() {
    Unidade s = doTipo(Tipo.SOLDADO).get(0);
    double[] p = naTela(s);
    clicar(p[0], p[1]);
    assertEquals(List.of(s.id()), c.selecionados);
    c.apertar(p[0], p[1]);
    c.soltar(p[0], p[1], false, false, 100);   // 100 ms depois: duplo
    assertEquals(doTipo(Tipo.SOLDADO).size(), c.selecionados.size(), "o duplo clique pega os soldados");
  }

  @Test
  @DisplayName("arrastar seleciona quem está na caixa, só do seu lado e que anda")
  void caixa() {
    c.apertar(0, 0);
    c.arrastar(Campo.VIEW_W, Campo.VIEW_H);
    c.soltar(Campo.VIEW_W, Campo.VIEW_H, false, false, 0);
    long esperado = b.unidades().stream().filter(u -> u.viva() && u.lado() == Lado.COLONIAL
        && u.passo() != 0 && !u.escondida()).filter(u -> {
          double[] p = naTela(u);
          return p[0] >= 0 && p[0] <= Campo.VIEW_W && p[1] >= 0 && p[1] <= Campo.VIEW_H;
        }).count();
    assertTrue(esperado > 30, "a tela do começo mostra a guarnição: " + esperado);
    assertEquals(esperado, c.selecionados.size());
    assertTrue(c.selecao().stream().allMatch(u -> u.lado() == Lado.COLONIAL && u.passo() != 0));
  }

  @Test
  @DisplayName("com seleção, o clique no chão manda ir em formação, e o ponto vira o posto")
  void ir() {
    List<Unidade> sold = doTipo(Tipo.SOLDADO).subList(0, 4);
    for (Unidade s : sold) c.selecionados.add(s.id());
    double px = 500, py = 600;
    clicar(px, py);
    double[] centro = Campo.desproj(px + cam.camRX, py + cam.camRY);
    for (Unidade s : sold) {
      assertTrue(s.temDestino() && s.ordenado());
      assertEquals(s.destX(), s.postoX(), 0, "o destino vira o novo posto");
      assertTrue(Math.hypot(s.destX() - centro[0], s.destY() - centro[1]) < 60, "em volta do clique");
    }
    assertEquals(4, sold.stream().map(u -> u.destX() + "," + u.destY()).distinct().count(),
        "cada um no seu lugar da formação");
  }

  @Test
  @DisplayName("o clique numa frente manda colher só quem coleta")
  void colher() {
    Unidade t = doTipo(Tipo.TRABALHADOR).get(0);
    Unidade s = doTipo(Tipo.SOLDADO).get(0);
    c.selecionados.add(t.id());
    c.selecionados.add(s.id());
    Frente roca = b.frentes().stream().filter(f -> !f.daAldeia()).min((x, y) ->
        Double.compare(Math.hypot(x.x() - t.x(), x.y() - t.y()), Math.hypot(y.x() - t.x(), y.y() - t.y())))
        .orElseThrow();
    Arte.Ponto p = Campo.proj(roca.x(), roca.y());
    clicar(p.x() - cam.camRX, p.y() - cam.camRY);
    assertEquals(roca.id(), t.frenteId());
    assertEquals(-1, s.frenteId(), "soldado não colhe");
  }

  @Test
  @DisplayName("o clique num inimigo visível manda atacar quem combate")
  void atacar() {
    // a aldeia não vem à vista sozinha: um coletor dela, posto perto do fortim
    Unidade k = b.unidades().stream().filter(u -> u.lado() == Lado.KAINGANG
        && u.tipo() == Tipo.KAINGANG && u.daAldeia()).findFirst().orElseThrow();
    Unidade s = doTipo(Tipo.SOLDADO).get(0);
    Unidade t = doTipo(Tipo.TRABALHADOR).get(0);
    k.posicionar(s.x() - 120, s.y());
    c.selecionados.add(s.id());
    c.selecionados.add(t.id());
    double[] p = naTela(k);
    clicar(p[0], p[1]);
    assertEquals(k.id(), s.alvoId());
    assertEquals(-1, t.alvoId(), "trabalhador não ataca");
  }

  @Test
  @DisplayName("o clique no portão abre e fecha")
  void portao() {
    Mapa m = Mapa.daBatalha();
    Arte.Ponto a = Campo.proj(m.portaoA.x(), m.portaoA.y());
    Arte.Ponto z = Campo.proj(m.portaoB.x(), m.portaoB.y());
    double x = (a.x() + z.x()) / 2 - cam.camRX, y = (a.y() + z.y()) / 2 - cam.camRY - 20;
    assertFalse(b.portaoAberto());
    clicar(x, y);
    assertTrue(b.portaoAberto());
    clicar(x, y);
    assertFalse(b.portaoAberto());
  }

  @Test
  @DisplayName("R e o clique mandam plantar, e a semente sai do saco")
  void plantar() {
    Unidade t = doTipo(Tipo.TRABALHADOR).get(0);
    c.selecionados.add(t.id());
    int antes = b.despensa(Lado.COLONIAL).sementes();
    c.keyDown(com.badlogic.gdx.Input.Keys.R);
    assertTrue(c.plantando);
    // um ponto livre dentro do pátio — o mesmo em que a partida "ordens"
    // do espelho planta, conferida contra o jogo
    double[] alvo = {2960, 1180};
    Arte.Ponto p = Campo.proj(alvo[0], alvo[1]);
    clicar(p.x() - cam.camRX, p.y() - cam.camRY);
    assertFalse(c.plantando);
    assertEquals(antes - 4, b.despensa(Lado.COLONIAL).sementes(), "CUSTO_SEMENTE");
  }

  @Test
  @DisplayName("com a Casa do Comando selecionada, 2 encomenda um miliciano e X devolve")
  void encomendar() {
    Unidade casa = b.predio(Lado.COLONIAL, Tipo.CASA_COMANDO);
    assertNotNull(casa);
    c.selecionados.add(casa.id());
    double antes = b.despensa(Lado.COLONIAL).alimento();
    c.keyDown(com.badlogic.gdx.Input.Keys.NUM_2);
    assertNotNull(casa.encomenda());
    assertEquals(Tipo.MILICIANO, casa.encomenda().receita().forma());
    assertEquals(antes - 140, b.despensa(Lado.COLONIAL).alimento(), 1e-9);
    c.keyDown(com.badlogic.gdx.Input.Keys.X);
    assertEquals(null, casa.encomenda());
    assertEquals(antes, b.despensa(Lado.COLONIAL).alimento(), 1e-9);
  }

  @Test
  @DisplayName("botão direito limpa a seleção e desarma o modo")
  void direito() {
    c.selecionados.add(doTipo(Tipo.TRABALHADOR).get(0).id());
    c.keyDown(com.badlogic.gdx.Input.Keys.R);
    c.touchDown(0, 0, 0, com.badlogic.gdx.Input.Buttons.RIGHT);
    assertTrue(c.selecionados.isEmpty());
    assertFalse(c.plantando);
  }

  private void clicarNoMundo(double wx, double wy, double alturaAcima) {
    Arte.Ponto p = Campo.proj(wx, wy);
    clicar(p.x() - cam.camRX, p.y() - cam.camRY - alturaAcima);
  }

  @Test
  @DisplayName("o clique no lobo com trabalhador selecionado vira uma frente de caça")
  void cacar() {
    Unidade t = doTipo(Tipo.TRABALHADOR).get(0);
    c.selecionados.add(t.id());
    Batalha.Lobo l = b.lobos().get(0);
    int antes = b.frentes().size();
    cam.centrarEm(l.x(), l.y());
    clicarNoMundo(l.x(), l.y(), 10);
    assertEquals(antes + 1, b.frentes().size());
    assertEquals(2, b.lobos().size(), "o lobo sai do campo");
    Frente f = b.frente(t.frenteId());
    assertNotNull(f);
    assertEquals("caca", f.tipo().chaveJs());
    assertEquals(fronteiras.sim.Constantes.LOBO_RENDE, f.quantidade(), 0);
  }

  @Test
  @DisplayName("na árvore: pinhão deixa de pé; madeira derruba e tira do caminho")
  void arvore() {
    Unidade t1 = doTipo(Tipo.TRABALHADOR).get(0), t2 = doTipo(Tipo.TRABALHADOR).get(1);
    var obs = b.caminho().terreno().obstaculos().stream()
        .filter(o -> o.tipo().equals("araucaria")).limit(2).toList();
    Mapa m = Mapa.daBatalha();
    // pinhão (o modo de quem começa)
    c.selecionados.add(t1.id());
    var a = obs.get(0);
    cam.centrarEm(a.x(), a.y());
    clicarNoMundo(a.x(), a.y(), RetratoDoNucleo.itemEm(m, a.x(), a.y()).h() * 0.45);
    assertEquals("pinhao", b.frente(t1.frenteId()).tipo().chaveJs());
    assertTrue(b.caminho().terreno().obstaculos().contains(a), "a araucária fica de pé");
    // madeira
    c.selecionados.clear();
    c.selecionados.add(t2.id());
    b.marcarModoArvore(List.of(t2), "madeira");
    var z = obs.get(1);
    cam.centrarEm(z.x(), z.y());
    clicarNoMundo(z.x(), z.y(), RetratoDoNucleo.itemEm(m, z.x(), z.y()).h() * 0.45);
    assertEquals("madeira", b.frente(t2.frenteId()).tipo().chaveJs());
    assertFalse(b.caminho().terreno().obstaculos().contains(z), "derrubada, sai do caminho");
    assertEquals(1, RetratoDoNucleo.derrubados(b, m).size(), "e a camada fixa deixa de pintá-la");
  }

  @Test
  @DisplayName("o clique no rio, longe de pesqueiro, abre um na margem")
  void pescar() {
    Unidade t = doTipo(Tipo.TRABALHADOR).get(0);
    c.selecionados.add(t.id());
    int antes = b.frentes().size();
    cam.centrarEm(2214, 897);
    clicarNoMundo(2214, 897, 0);
    assertEquals(antes + 1, b.frentes().size());
    Frente f = b.frente(t.frenteId());
    assertEquals("pesca", f.tipo().chaveJs());
    assertFalse(b.caminho().naAgua(f.x(), f.y(), 6), "na margem, não dentro d'água");
  }
}
