package fronteiras.motor;

import static org.junit.jupiter.api.Assertions.*;

import fronteiras.sim.Fase1;
import fronteiras.sim.Fase1.Pessoa;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * A ENTRADA DA FASE 1, sem tela: a seleção e as ordens têm o mesmo idioma
 * da batalha (clique, Ctrl, caixa, duplo clique, botão armado), e cada
 * gesto chega ao núcleo pela porta que o espelho confere.
 */
class TelaFase1Test {

  private static TelaFase1 nova() {
    return new TelaFase1(null, Set.of(), () -> { });
  }

  /** O ponto de tela onde o clique acerta a pessoa: o meio do corpo. */
  private static double[] corpo(TelaFase1 t, Pessoa u) {
    double[] p = t.naTela(u.x, u.y);
    return new double[] {p[0], p[1] - 18};
  }

  private static void clicar(TelaFase1 t, double[] p, boolean ctrl, boolean alt) {
    t.soltar(new double[] {p[0], p[1], p[0], p[1]}, p[0], p[1], ctrl, alt, false);
  }

  @Test
  void cliqueSelecionaECtrlSomaETira() {
    TelaFase1 t = nova();
    // longe da multidão: o degredado 0 sozinho, para o clique não pegar o vizinho
    Pessoa a = t.f.gente.get(0), b = t.f.gente.get(13);
    a.x -= 300;
    b.x -= 600;
    clicar(t, corpo(t, a), false, false);
    assertEquals(Set.of(a.id), t.selecionados);
    clicar(t, corpo(t, b), true, false);
    assertEquals(Set.of(a.id, b.id), t.selecionados);
    clicar(t, corpo(t, a), true, false);
    assertEquals(Set.of(b.id), t.selecionados, "Ctrl no marcado tira");
  }

  @Test
  void altPegaTodosDoTipo() {
    TelaFase1 t = nova();
    Pessoa dragao = t.f.tropa.get(t.f.tropa.size() - 1);
    dragao.x -= 400;
    clicar(t, corpo(t, dragao), false, true);
    long dragoes = t.f.tropa.stream().filter(u -> "dragao".equals(u.kind)).count();
    assertEquals(dragoes, t.selecionados.size());
  }

  @Test
  void caixaPegaQuemEstaDentroPeloPe() {
    TelaFase1 t = nova();
    double[] p = t.naTela(t.f.acampamento.x, t.f.eixoY);
    t.soltar(new double[] {p[0] - 400, p[1] - 300, 0, 0}, p[0] + 400, p[1] + 300, false, false, true);
    assertEquals(t.f.todos().size(), t.selecionados.size(), "a coluna inteira cabe na caixa");
  }

  @Test
  void cliqueNaPontaDaEstradaMandaAoMachado() {
    TelaFase1 t = nova();
    Pessoa a = t.f.gente.get(0);
    t.selecionados.add(a.id);
    Pessoa dragao = t.f.tropa.get(0);
    t.selecionados.add(dragao.id);
    double[] p = t.naTela(t.f.estradaAte + 20, t.f.eixoY);
    clicar(t, p, false, false);
    assertTrue(a.naEstrada, "quem trabalha vai à picada");
    assertFalse(dragao.naEstrada, "a escolta não trabalha");
    assertEquals("estrada", t.f.marcaOrdem.tipo());
  }

  @Test
  void explorarArmadoMandaOlharEDesarma() {
    TelaFase1 t = nova();
    Pessoa a = t.f.gente.get(14);
    t.selecionados.add(a.id);
    t.armar("explorar");
    double[] p = t.naTela(t.f.vila.x - 200, t.f.eixoY + 300);
    clicar(t, p, false, false);
    assertNotNull(a.explorarAte);
    assertEquals(t.f.vila.x - 200, a.explorarAte.x, 1e-6);
    assertEquals(t.f.eixoY + 300, a.explorarAte.y, 1e-6);
    // desarmou: o próximo clique na ponta é picada de novo
    clicar(t, t.naTela(t.f.estradaAte + 20, t.f.eixoY), false, false);
    assertTrue(a.naEstrada);
  }

  @Test
  void aFaseAndaEmPassosFixos() {
    TelaFase1 t = nova();
    for (int i = 0; i < 10; i++) t.atualizar(100, Double.NaN, Double.NaN, false, false, false, false);
    assertEquals(1000, t.f.elapsed, 2 * 1000.0 / 60.0, "um segundo, em passos de 1/60 s (o resto fica para o próximo quadro)");
    double antes = t.f.elapsed;
    t.pausado = true;
    t.atualizar(100, Double.NaN, Double.NaN, false, false, false, false);
    assertEquals(antes, t.f.elapsed, "pausado não anda");
    t.pausado = false;
    // um engasgo longo não acelera o tempo: no máximo 12 passos por quadro
    t.atualizar(5000, Double.NaN, Double.NaN, false, false, false, false);
    assertEquals(antes + 12 * (1000.0 / 60.0), t.f.elapsed, 1e-6);
    assertNull(t.f.resultado);
    assertEquals(Fase1.Intensidade.BRANDA, t.f.intensidade, "começa branda, como o cursor da web");
  }
}
