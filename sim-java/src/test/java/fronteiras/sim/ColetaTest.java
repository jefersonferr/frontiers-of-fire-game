package fronteiras.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A COLETA, AMARRADA AO QUE FOI CRONOMETRADO NO JOGO.
 *
 * <p>Esta é a defesa da geometria. O {@code EspelhamentoTest} não cobre
 * coordenada — seriam dezenas de valores derivados uns dos outros, e um
 * teste de texto sobre eles quebraria em qualquer reorganização do layout.
 * O que se confere aqui é o <b>efeito</b> daquela geometria: a taxa de
 * entrega. Se as distâncias estiverem erradas, a taxa não bate.
 *
 * <p>Os alvos vêm de medições no Chromium, com o jogo rodando, registradas
 * no guia de estilo:
 *
 * <ul>
 *   <li>fortim, 14–15 trabalhadores no serviço e portão aberto:
 *       <b>10,33 de alimento/s</b> e <b>3,11 de madeira/s</b> líquidos;</li>
 *   <li>aldeia, os 4 coletores: <b>11,39 de alimento/s</b> líquido.</li>
 * </ul>
 *
 * <p>A tolerância é larga de propósito — ±40%. O motor aproxima o
 * congestionamento por um fator medido em vez de simular a separação de
 * unidades, e não pretende casar na terceira casa: o que ele precisa é
 * estar na mesma ordem de grandeza e reagir na mesma direção. Errar isso
 * por um fator de dois seria geometria errada; errar por 20% é o preço da
 * aproximação, e está declarado.
 */
class ColetaTest {

  /** Roda {@code segundos} de simulação e devolve a batalha. */
  private static Batalha rodar(Batalha b, double segundos) {
    int passos = (int) (segundos * 1000 / Batalha.PASSO_MS);
    for (int i = 0; i < passos; i++) b.passo();
    return b;
  }

  @Test
  @DisplayName("o mapa tem as frentes do jogo, dos dois lados")
  void mapaSemeado() {
    var b = new Batalha(Config.padrao(1810L));
    var f = b.frentes();
    assertEquals(35, f.size(), "são 35 frentes semeadas, como no jogo");

    long daAldeia = f.stream().filter(Frente::daAldeia).count();
    assertEquals(12, daAldeia, "3 fruta + 3 caça + 3 madeira + 3 pesca ao pé da aldeia");

    long madeira = f.stream().filter(x -> x.tipo() == Trabalho.MADEIRA).count();
    assertEquals(11, madeira, "8 do fortim e 3 da aldeia");
    long pesca = f.stream().filter(x -> x.tipo() == Trabalho.PESCA).count();
    assertEquals(6, pesca, "3 no rio da aldeia e 3 na lagoa");

    // as duas roças são as únicas frentes DENTRO da paliçada
    long dentro = f.stream().filter(x -> Geometria.dentroDoForte(x.x(), x.y())).count();
    assertEquals(2, dentro, "só as duas roças ficam dentro do fortim");
  }

  /**
   * O FORTIM DA MÁQUINA ABRE O PORTÃO PARA TRABALHAR. Este teste afirmava
   * que, com o portão fechado, a máquina só mandava gente às duas roças de
   * dentro — e era verdade enquanto o núcleo não tinha o comandarFortim. O
   * jogo abre o portão quando não há ameaça perto, e a turma vai à lenha.
   * A regra do portão fechado continua guardada, bit a bit, pelo cenário
   * fortim-maquina-fechado do ColetaEspelhoTest.
   */
  @Test
  @DisplayName("jogando de kaingang, o fortim da máquina abre o portão e a turma sai à lenha")
  void maquinaAbreOPortao() {
    var b = new Batalha(new Config(
        Config.Terreno.ALTO_DEFENSAVEL, Lado.KAINGANG, Config.Dificuldade.MEDIO, 1810L));
    assertFalse(b.portaoAberto(), "o portão começa fechado, como no jogo");
    rodar(b, 8);
    assertTrue(b.portaoAberto(), "sem ameaça perto, a máquina abre");
    long foraDaRoca = b.unidades().stream()
        .filter(u -> u.viva() && u.tipo() == Tipo.TRABALHADOR && u.frenteId() >= 0)
        .filter(u -> b.frente(u.frenteId()).tipo() != Trabalho.PLANTIO)
        .count();
    assertTrue(foraDaRoca > 0, "e há quem vá a uma frente de fora da paliçada");
  }

  @Test
  @DisplayName("com o portão aberto e a madeira em falta, a turma vai à lenha")
  void urgenciaLevaALenha() {
    var b = new Batalha(new Config(
        Config.Terreno.ALTO_DEFENSAVEL, Lado.KAINGANG, Config.Dificuldade.MEDIO, 1810L));
    b.abrirPortao(true);
    // abaixo da RESERVA de madeira (100), como no cenário medido no jogo
    b.despensa(Lado.COLONIAL).pagar(0, (int) (b.despensa(Lado.COLONIAL).madeira() - 40));
    rodar(b, 8);

    long naLenha = b.unidades().stream()
        .filter(u -> u.viva() && u.tipo() == Tipo.TRABALHADOR && u.frenteId() >= 0)
        .filter(u -> b.frente(u.frenteId()).tipo() == Trabalho.MADEIRA)
        .count();
    assertTrue(naLenha >= 8,
        "com a madeira em 40 e o portão aberto, a maioria vai cortar lenha; foram " + naLenha);
  }

  @Test
  @DisplayName("a aldeia entrega na ordem de grandeza medida no navegador")
  void taxaDaAldeia() {
    var b = new Batalha(Config.padrao(1810L));   // jogador colonial: a aldeia é da máquina
    rodar(b, 20);                                 // deixa a primeira viagem acontecer
    double antes = b.colhido(Lado.KAINGANG);
    double t0 = b.decorridoS();
    rodar(b, 60);
    double porSegundo = (b.colhido(Lado.KAINGANG) - antes) / (b.decorridoS() - t0);

    // REFERÊNCIA REMEDIDA em 2026-12-06 com tools/medir-coleta.mjs: 9,24/s,
    // com 5,1 coletores em média (a máquina da aldeia forma gente). A antiga,
    // 11,39/s, era de uma versão anterior da economia e tinha vencido. O
    // núcleo tem 3 coletores e chega perto do total — mas por coletor rende
    // 3,2/s contra 1,82/s do jogo: o total bate por coincidência. A regra de
    // coleta do jogo (stepVillager) ainda não foi portada.
    System.out.printf(java.util.Locale.ROOT, "taxa da aldeia: %.2f/s (jogo: 9,24/s)%n", porSegundo);
    assertEquals(9.24, porSegundo, 9.24 * 0.40,
        "medido no jogo: a aldeia entrega 9,24/s; o motor deu " + porSegundo);
  }

  @Test
  @DisplayName("o fortim da máquina, com o portão aberto, entrega na ordem medida")
  void taxaDoFortim() {
    var b = new Batalha(new Config(
        Config.Terreno.ALTO_DEFENSAVEL, Lado.KAINGANG, Config.Dificuldade.MEDIO, 1810L));
    b.abrirPortao(true);
    rodar(b, 30);                                 // a viagem do fortim é longa
    double antes = b.colhido(Lado.COLONIAL);
    double t0 = b.decorridoS();
    rodar(b, 60);
    double porSegundo = (b.colhido(Lado.COLONIAL) - antes) / (b.decorridoS() - t0);

    // REFERÊNCIA REMEDIDA em 2026-12-06 com tools/medir-coleta.mjs: 18,00/s
    // somando alimento e madeira, com 19,2 trabalhadores em média — a
    // máquina do fortim forma gente. A antiga (13,44/s com 14–15) tinha
    // vencido. O núcleo, sem a IA de produção, fica com 15; por trabalhador
    // rende 1,11/s contra 0,94/s do jogo (+18%).
    System.out.printf(java.util.Locale.ROOT, "taxa do fortim: %.2f/s (jogo: 18,00/s)%n", porSegundo);
    assertEquals(18.00, porSegundo, 18.00 * 0.40,
        "medido no jogo: 18,00/s somando alimento e madeira; o motor deu " + porSegundo);
  }

  @Test
  @DisplayName("a frente esgota, e quem estava nela procura outra")
  void frenteEsgota() {
    var b = new Batalha(Config.padrao(1810L));
    Frente alvo = b.frentes().stream()
        .filter(f -> f.daAldeia() && f.tipo() == Trabalho.FRUTA).findFirst().orElseThrow();
    // deixa quase seca: uma viagem e acaba
    alvo.tirar(alvo.quantidade() - 5);
    rodar(b, 40);

    assertTrue(alvo.acabou(), "a frente quase seca acaba");
    long presos = b.unidades().stream()
        .filter(u -> u.viva() && u.frenteId() == alvo.id()).count();
    assertEquals(0, presos, "e ninguém fica preso numa frente que acabou");
  }

  @Test
  @DisplayName("com coleta, a aldeia deixa de morrer de fome")
  void coletaSustentaAAldeia() {
    var b = new Batalha(Config.padrao(1810L));
    rodar(b, 300);

    assertEquals(0, b.mortosDeFome(Lado.KAINGANG),
        "os três coletores sustentam a aldeia por cinco minutos");
    assertTrue(b.despensa(Lado.KAINGANG).alimento() > 0,
        "e a despensa dela não zera");
  }

  @Test
  @DisplayName("o fortim do JOGADOR continua esperando ordem, e por isso passa fome")
  void fortimDoJogadorEspera() {
    var b = new Batalha(Config.padrao(1810L));   // jogador colonial
    // Com a guerra e a produção da máquina no núcleo, a guarnição cai e o
    // paiol dura mais: a fome chega depois dos 1100 s (ver BatalhaTest).
    rodar(b, 1500);

    long trabalhando = b.unidades().stream()
        .filter(u -> u.viva() && u.tipo() == Tipo.TRABALHADOR && u.frenteId() >= 0).count();
    assertEquals(0, trabalhando,
        "sem ordem do jogador, o trabalhador do fortim não sai sozinho");
    assertTrue(b.mortosDeFome(Lado.COLONIAL) > 0,
        "e é por isso que o fortim do jogador passa fome se ninguém mandar colher");
  }

  @Test
  @DisplayName("uma ordem explícita põe o trabalhador do jogador no serviço")
  void ordemExplicita() {
    var b = new Batalha(Config.padrao(1810L));
    b.abrirPortao(true);
    Unidade trab = b.unidades().stream()
        .filter(u -> u.viva() && u.tipo() == Tipo.TRABALHADOR).findFirst().orElseThrow();
    assertTrue(b.procurarTrabalho(trab), "há frente alcançável com o portão aberto");
    assertNotNull(b.frente(trab.frenteId()));

    double antes = b.colhido(Lado.COLONIAL);
    rodar(b, 90);
    assertTrue(b.colhido(Lado.COLONIAL) > antes,
        "e o que ele traz entra no paiol");
  }
}
