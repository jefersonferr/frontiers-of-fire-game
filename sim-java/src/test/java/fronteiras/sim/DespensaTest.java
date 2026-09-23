package fronteiras.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A DESPENSA, AMARRADA AO QUE FOI MEDIDO NO NAVEGADOR.
 *
 * <p>Estes números não saíram de cálculo: foram cronometrados no Chromium,
 * no jogo rodando, e estão registrados no guia de estilo. É o que torna
 * este motor comparável ao jogo em vez de apenas autoconsistente.
 */
class DespensaTest {

  private static final double PASSO = Batalha.PASSO_MS;

  @Test
  @DisplayName("51 bocas comem 0,408 por segundo")
  void taxaDeRacao() {
    // Era 1,224/s, com RACAO em 0,000024. A ração caiu a um terço para a
    // batalha poder durar meia hora: sem isso o paiol secava em 2,7 minutos
    // e a partida inteira durava 3,6. Ver o commit do equilíbrio.
    Despensa d = new Despensa(1000, 0, 0);
    double antes = d.alimento();
    for (int i = 0; i < 60; i++) d.consumirRacao(51, PASSO);
    double porSegundo = antes - d.alimento();
    assertEquals(0.408, porSegundo, 0.001,
        "51 bocas x 0,000008 x 1000 = 0,408 por segundo");
    assertFalse(d.emFome(), "com 1000 na despensa não há fome");
  }

  @Test
  @DisplayName("a despensa seca acende a fome, e a cheia apaga no mesmo passo")
  void fomeLigaEDesliga() {
    // O que se confere é que a despensa seca em fração de segundo e o
    // sinal acende junto. Com a ração a um terço, 51 bocas comem 0,0068
    // por passo, então 0,3 dura 44 passos — 0,73 s.
    Despensa d = new Despensa(0.3, 0, 0);
    int passos = 0;
    while (!d.emFome() && passos < 600) {
      d.consumirRacao(51, PASSO);
      passos++;
    }
    assertTrue(d.emFome(), "com 0,3 de alimento e 51 bocas, seca em fração de segundo");
    assertEquals(0.75, passos * PASSO / 1000.0, 0.2,
        "0,3 de alimento a 0,0068 por passo dura 44 passos, que é 0,73 s");
    assertEquals(0, d.alimento(), 1e-9, "a despensa não fica negativa");

    d.guardarAlimento(400);
    d.consumirRacao(51, PASSO);
    assertFalse(d.emFome(), "despensa cheia apaga a fome no mesmo passo, sem carência");
  }

  @Test
  @DisplayName("um trabalhador de 40 de vida cai em 160 s de fome")
  void relogioDaFome() {
    Unidade trab = new Unidade(0, Lado.COLONIAL, Tipo.TRABALHADOR, 0, 0);
    double perdaPorPasso = Constantes.FOME_DANO * PASSO;
    int passos = 0;
    while (trab.viva() && passos < 100_000) {
      trab.ferir(perdaPorPasso);
      passos++;
    }
    double segundos = passos * PASSO / 1000.0;
    assertFalse(trab.viva(), "a fome mata");
    // Era 40,2 s, com FOME_DANO em 0,0010. A 0,00025 são 0,25 de vida por
    // segundo: o trabalhador leva 160 s, o soldado de 60 leva 240 e o
    // dragão de 100 leva 400. A janela entre o aviso e o primeiro caixão é
    // onde a decisão do jogador cabe — antes não cabia nada.
    assertEquals(160.0, segundos, 0.5,
        "40 de vida a 0,25 por segundo cai em 160 s");
  }

  @Test
  @DisplayName("uma fogueira queima 0,04 por segundo; duas, 0,08")
  void queimaDeLenha() {
    Despensa uma = new Despensa(0, 1000, 0);
    Despensa duas = new Despensa(0, 1000, 0);
    for (int i = 0; i < 60; i++) {
      uma.queimarFogueiras(1, PASSO);
      duas.queimarFogueiras(2, PASSO);
    }
    // Era 0,12 e 0,24. A taxa antiga queimaria 432 de madeira numa partida
    // de meia hora — mais que o dobro do que há para construir com.
    assertEquals(0.04, 1000 - uma.madeira(), 0.001, "a fogueira da aldeia");
    assertEquals(0.08, 1000 - duas.madeira(), 0.001, "as duas do abarracamento");
  }

  @Test
  @DisplayName("pagar não tira nada quando falta um dos dois")
  void pagamentoEhTudoOuNada() {
    Despensa d = new Despensa(100, 10, 0);
    assertFalse(d.pagar(60, 25), "faltando madeira, a encomenda não entra");
    assertEquals(100, d.alimento(), 1e-9, "e o alimento não foi tocado");
    assertEquals(10, d.madeira(), 1e-9, "nem a madeira");

    assertTrue(d.pagar(60, 10), "com os dois, paga");
    assertEquals(40, d.alimento(), 1e-9);
    assertEquals(0, d.madeira(), 1e-9);
  }

  @Test
  @DisplayName("a falta é lida contra a RESERVA, por tipo de rendimento")
  void faltaSegueAReserva() {
    Despensa apertada = new Despensa(50, 50, 0);
    assertTrue(apertada.falta(Despensa.Rendimento.MADEIRA));
    assertTrue(apertada.falta(Despensa.Rendimento.ALIMENTO));

    Despensa folgada = new Despensa(500, 500, 0);
    assertFalse(folgada.falta(Despensa.Rendimento.MADEIRA));
    assertFalse(folgada.falta(Despensa.Rendimento.ALIMENTO));

    // exatamente na borda: a reserva é um piso, e estar NELA já não é falta
    Despensa naBorda = new Despensa(Constantes.RESERVA_ALIMENTO, Constantes.RESERVA_MADEIRA, 0);
    assertFalse(naBorda.falta(Despensa.Rendimento.MADEIRA));
    assertFalse(naBorda.falta(Despensa.Rendimento.ALIMENTO));
  }

  @Test
  @DisplayName("semente é insumo: sai do saco e não volta")
  void semente() {
    Despensa d = new Despensa(0, 0, 12);
    assertTrue(d.gastarSemente());
    assertEquals(8, d.sementes());
    assertTrue(d.gastarSemente());
    assertEquals(4, d.sementes());
    assertTrue(d.gastarSemente());
    assertEquals(0, d.sementes());
    assertFalse(d.gastarSemente(), "sem semente, não há talhão novo");
  }
}
