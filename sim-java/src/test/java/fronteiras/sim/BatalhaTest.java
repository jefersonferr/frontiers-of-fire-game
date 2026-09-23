package fronteiras.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BatalhaTest {

  @Test
  @DisplayName("a mesma semente monta o mesmo tabuleiro e dá o mesmo fim")
  void determinismo() {
    var a = new Batalha(Config.padrao(1810L));
    var b = new Batalha(Config.padrao(1810L));
    a.rodarAte(300);
    b.rodarAte(300);

    assertEquals(a.desfecho(), b.desfecho());
    assertEquals(a.decorridoS(), b.decorridoS(), 1e-9);
    assertEquals(a.mortosDeFome(Lado.COLONIAL), b.mortosDeFome(Lado.COLONIAL));
    assertEquals(a.despensa(Lado.COLONIAL).alimento(),
        b.despensa(Lado.COLONIAL).alimento(), 1e-9);
    // e as posições, que é onde o sorteio entra
    var ua = a.unidades();
    var ub = b.unidades();
    assertEquals(ua.size(), ub.size());
    for (int i = 0; i < ua.size(); i++) {
      assertEquals(ua.get(i).x(), ub.get(i).x(), 1e-12);
      assertEquals(ua.get(i).y(), ub.get(i).y(), 1e-12);
    }
  }

  @Test
  @DisplayName("sementes diferentes montam tabuleiros diferentes")
  void sementeMuda() {
    var a = new Batalha(Config.padrao(1L));
    var b = new Batalha(Config.padrao(2L));
    boolean algumaDiferenca = false;
    for (int i = 0; i < a.unidades().size(); i++) {
      if (Math.abs(a.unidades().get(i).x() - b.unidades().get(i).x()) > 1e-9) {
        algumaDiferenca = true;
        break;
      }
    }
    assertTrue(algumaDiferenca, "semente diferente tem de mudar o sorteio");
  }

  @Test
  @DisplayName("prédio não come, e por isso não entra na conta de bocas")
  void predioNaoCome() {
    var b = new Batalha(Config.padrao(1810L));
    long prediosVivos = b.unidades().stream()
        .filter(u -> u.viva() && u.tipo().ehPredio()).count();
    assertTrue(prediosVivos >= 2, "há ao menos a Casa do Comando e a oca-grande");

    int bocas = b.bocas(Lado.COLONIAL) + b.bocas(Lado.KAINGANG);
    long gente = b.unidades().stream()
        .filter(u -> u.viva() && u.tipo().comeRacao()).count();
    assertEquals(gente, bocas, "bocas conta gente, e só gente");

    // a torre também não come
    assertFalse(Tipo.TORRE.comeRacao());
    assertFalse(Tipo.OCA_GRANDE.comeRacao());
    assertFalse(Tipo.QUARTEL.comeRacao());
    assertTrue(Tipo.PADRE.comeRacao(), "a fome não poupa o capelão");
    assertTrue(Tipo.ALDEIA_CRIANCA.comeRacao(), "nem a população civil");
  }

  @Test
  @DisplayName("prédio não entra na conta que decide a batalha")
  void predioNaoEhCombatente() {
    assertFalse(Tipo.CASA_COMANDO.entraNaBatalha());
    assertFalse(Tipo.OCA_GRANDE.entraNaBatalha());
    assertFalse(Tipo.OCA.entraNaBatalha());
    assertFalse(Tipo.QUARTEL.entraNaBatalha());
    // a TORRE entra, como sempre entrou no jogo: ela atira
    assertTrue(Tipo.TORRE.entraNaBatalha());
    assertFalse(Tipo.TRABALHADOR.entraNaBatalha());
    assertTrue(Tipo.SOLDADO.entraNaBatalha());
  }

  @Test
  @DisplayName("a encomenda paga na entrada e entrega gente no fim do tempo")
  void encomendaPagaEEntrega() {
    var b = new Batalha(Config.padrao(1810L));
    Unidade oca = b.predio(Lado.KAINGANG, Tipo.OCA_GRANDE);
    assertNotNull(oca);

    double aliAntes = b.despensa(Lado.KAINGANG).alimento();
    double madAntes = b.despensa(Lado.KAINGANG).madeira();
    int antes = b.vivosDoTipo(Lado.KAINGANG, Tipo.KAINGANG_ARQUEIRO);

    assertTrue(b.encomendar(oca, Tipo.KAINGANG_ARQUEIRO));
    assertEquals(65, aliAntes - b.despensa(Lado.KAINGANG).alimento(), 1e-9,
        "o arqueiro custa 65 de alimento, pagos na entrada");
    assertEquals(30, madAntes - b.despensa(Lado.KAINGANG).madeira(), 1e-9,
        "e 30 de madeira");
    assertFalse(b.encomendar(oca, Tipo.KAINGANG),
        "um prédio forma um de cada vez");

    // 12 s de receita, com folga para o ritmo do médio (1,0)
    for (int i = 0; i < 60 * 13; i++) b.passo();
    assertEquals(antes + 1, b.vivosDoTipo(Lado.KAINGANG, Tipo.KAINGANG_ARQUEIRO),
        "passado o tempo, o arqueiro nasce");
    assertEquals(null, oca.encomenda(), "e a casa fica livre para a próxima");
  }

  @Test
  @DisplayName("cancelar devolve tudo o que foi pago")
  void cancelamentoDevolve() {
    var b = new Batalha(Config.padrao(1810L));
    Unidade quartel = new Unidade(9999, Lado.COLONIAL, Tipo.QUARTEL, 0, 0);
    // o quartel não existe de saída no jogo; aqui entra a mão para o teste
    double aliAntes = b.despensa(Lado.COLONIAL).alimento();
    b.despensa(Lado.COLONIAL).guardarMadeira(100);
    double madAntes = b.despensa(Lado.COLONIAL).madeira();

    assertTrue(b.encomendar(quartel, Tipo.DRAGAO));
    assertNotEquals(aliAntes, b.despensa(Lado.COLONIAL).alimento());

    b.cancelarEncomenda(quartel);
    assertEquals(aliAntes, b.despensa(Lado.COLONIAL).alimento(), 1e-9);
    assertEquals(madAntes, b.despensa(Lado.COLONIAL).madeira(), 1e-9);
    assertEquals(null, quartel.encomenda());
  }

  @Test
  @DisplayName("o efetivo inicial é o do jogo, e a dificuldade mexe só no do jogador")
  void efetivoEDificuldade() {
    var medio = new Batalha(new Config(
        Config.Terreno.ALTO_DEFENSAVEL, Lado.COLONIAL, Config.Dificuldade.MEDIO, 7L));
    assertEquals(15, medio.vivosDoTipo(Lado.COLONIAL, Tipo.SOLDADO));
    assertEquals(14, medio.vivosDoTipo(Lado.COLONIAL, Tipo.DRAGAO));
    assertEquals(15, medio.vivosDoTipo(Lado.COLONIAL, Tipo.TRABALHADOR));
    assertEquals(23, medio.vivosDoTipo(Lado.KAINGANG, Tipo.KAINGANG_ARQUEIRO));

    var facil = new Batalha(new Config(
        Config.Terreno.ALTO_DEFENSAVEL, Lado.COLONIAL, Config.Dificuldade.FACIL, 7L));
    assertEquals(18, facil.vivosDoTipo(Lado.COLONIAL, Tipo.SOLDADO),
        "no fácil o jogador ganha 20% de combatentes: 15 x 1,2");
    assertEquals(15, facil.vivosDoTipo(Lado.COLONIAL, Tipo.TRABALHADOR),
        "mas o trabalhador não é combatente: fica em 15");
    assertEquals(23, facil.vivosDoTipo(Lado.KAINGANG, Tipo.KAINGANG_ARQUEIRO),
        "e o efetivo do outro lado não muda");
  }

  @Test
  @DisplayName("o ritmo da dificuldade muda o tempo de simulação por passo")
  void ritmo() {
    for (Config.Dificuldade d : Config.Dificuldade.values()) {
      var b = new Batalha(new Config(
          Config.Terreno.ALTO_DEFENSAVEL, Lado.COLONIAL, d, 1810L));
      for (int i = 0; i < 60; i++) b.passo();
      assertEquals(d.ritmo(), b.decorridoS(), 0.01,
          "60 passos valem 1 s x ritmo em " + d.chaveJs());
    }
  }

  @Test
  @DisplayName("sem ninguém colhendo, os dois lados chegam à fome")
  void aFomeChega() {
    var b = new Batalha(Config.padrao(1810L));
    assertFalse(b.despensa(Lado.COLONIAL).emFome(), "no início há paiol");
    assertFalse(b.despensa(Lado.KAINGANG).emFome(), "e há o que a aldeia guardou");

    // A janela era de 400 s. Com a ração dividida por três e o dano de
    // fome por quatro — ver "A batalha de meia hora" no guia —, o paiol de
    // 200 com 51 bocas a 0,408/s leva ~490 s só para seca, e o primeiro
    // caixão vem 160 s depois disso.
    b.rodarAte(1400);
    assertTrue(b.despensa(Lado.COLONIAL).emFome(), "o paiol seca");
    assertTrue(b.mortosDeFome(Lado.KAINGANG) > 0, "e a fome cobra");
  }

  /**
   * A ASSIMETRIA DA FOME, e por que ela NÃO é uma conclusão sobre o jogo.
   *
   * <p>Rodando sem ninguém colher, a aldeia acaba primeiro: ela guarda 170
   * contra as 200 do paiol, e a gente dela é mais frágil — o índio de mãos
   * tem 40 de vida e o arqueiro 60, contra 60 do soldado e 100 do dragão.
   * Com o mesmo dano por segundo, morre antes quem tem menos vida.
   *
   * <p><b>Isto é artefato da fatia que falta, não desequilíbrio do jogo.</b>
   * No jogo os quatro coletores da aldeia procuram serviço sozinhos, e é
   * isso que sustenta a despensa dela; este motor ainda não modela coleta.
   * O teste existe para fixar o comportamento atual e para que a conclusão
   * errada não seja tirada dele.
   */
  @Test
  @DisplayName("sem coleta, a aldeia acaba antes — e isso é a fatia que falta")
  void assimetriaEhArtefato() {
    var b = new Batalha(Config.padrao(1810L));
    assertEquals(Batalha.Desfecho.KAINGANG_ACABOU, b.rodarAte(1400),
        "sem coleta modelada, quem tem menos despensa e menos vida cai antes");
    assertTrue(b.decorridoS() < 1200, "e cai antes dos 1200 s");
    // Esta linha já exigiu que o fortim estivesse INTEIRO quando a aldeia
    // acaba. Com a ração e o dano de fome rebalanceados, a fome demora tanto
    // que, quando a aldeia cai, o fortim também já enterrou gente. O que
    // continua verdadeiro — e é o que o teste existe para fixar — é a ORDEM:
    // a aldeia sofre primeiro e mais, porque guarda menos e tem gente mais
    // frágil.
    assertTrue(b.mortosDeFome(Lado.KAINGANG) > b.mortosDeFome(Lado.COLONIAL),
        "a aldeia perde mais para a fome que o fortim, que é a assimetria do teste");
  }
}
