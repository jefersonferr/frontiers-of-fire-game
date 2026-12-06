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
    // O JOGADOR JOGA DO LADO DA ALDEIA: a oca é dele. Do lado da máquina, a
    // produção encomendaria a próxima no mesmo quadro em que a primeira
    // nasce, e a casa nunca ficaria livre.
    var b = new Batalha(new Config(Config.Terreno.ALTO_DEFENSAVEL, Lado.KAINGANG,
        Config.Dificuldade.MEDIO, 1810L));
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
    // Este teste afirmava 23 arqueiros, e passava: o povoar antigo usava 12
    // de mãos e 23 arqueiros, e o teste tinha sido escrito a partir dele,
    // não do jogo. O EFETIVO da cena 06 é 20 e 15 (ver PovoarTest). Na
    // coluna escondida, mais os 3 coletores da aldeia, que também são de mãos.
    assertEquals(15, medio.vivosDoTipo(Lado.KAINGANG, Tipo.KAINGANG_ARQUEIRO));
    assertEquals(20 + Constantes.ALDEIA_COLETORES, medio.vivosDoTipo(Lado.KAINGANG, Tipo.KAINGANG));

    var facil = new Batalha(new Config(
        Config.Terreno.ALTO_DEFENSAVEL, Lado.COLONIAL, Config.Dificuldade.FACIL, 7L));
    assertEquals(18, facil.vivosDoTipo(Lado.COLONIAL, Tipo.SOLDADO),
        "no fácil o jogador ganha 20% de combatentes: 15 x 1,2");
    assertEquals(15, facil.vivosDoTipo(Lado.COLONIAL, Tipo.TRABALHADOR),
        "mas o trabalhador não é combatente: fica em 15");
    assertEquals(15, facil.vivosDoTipo(Lado.KAINGANG, Tipo.KAINGANG_ARQUEIRO),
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
  @DisplayName("o fortim do jogador, sem ordem nenhuma, chega à fome")
  void aFomeChega() {
    var b = new Batalha(Config.padrao(1810L));
    assertFalse(b.despensa(Lado.COLONIAL).emFome(), "no início há paiol");
    assertFalse(b.despensa(Lado.KAINGANG).emFome(), "e há o que a aldeia guardou");

    // O relógio ficou muito mais longo: o paiol seca aos 490 s (200 / 0,408)
    // e o primeiro cai 160 s depois. Era 163 s e 40 s.
    //
    // O RELÓGIO CORRE ATÉ O FIM, e não até o desfecho: a guerra decide a
    // batalha muito antes de o paiol secar, e a fome continua depois dela.
    //
    // E O FIM FICOU MAIS LONGE. Com a produção da máquina, a aldeia manda
    // reforço sem parar, a guarnição cai de 51 bocas para 17 e o paiol
    // dura mais: aos 900 s ainda há 26 de alimento. Medido: a fome chega
    // depois dos 1100 s; 1500 dá a folga dos 160 s até o primeiro morto.
    while (b.decorridoS() < 1500) b.passo();
    // A conta é em MORTOS, não em `emFome`: quando o último que come morre,
    // a ração do passo vira zero e o sinal apaga sozinho — correto, e
    // péssimo para asserção, porque some justamente no fim.
    assertTrue(b.mortosDeFome(Lado.COLONIAL) > 0,
        "sem ordem do jogador ninguém colhe, e o paiol não se enche sozinho");
  }

  /**
   * A ASSIMETRIA DA FOME SUMIU, e ela era mesmo artefato.
   *
   * <p>Na fatia 1 este teste afirmava o contrário: sem coleta modelada, a
   * aldeia colapsava perto dos 199 s, e ficou registrado por escrito que
   * isso era <b>artefato da fatia que faltava</b>, não desequilíbrio do
   * jogo — porque no jogo os quatro coletores da aldeia procuram serviço
   * sozinhos. A fatia 2 modelou a coleta, e a previsão se confirmou: a
   * aldeia passou a se sustentar.
   *
   * <p>Fica como está, invertido, porque é a prova de que o aviso estava
   * certo — e do que um teste bem escrito faz quando o modelo cresce.
   *
   * <p>O aviso da fatia 1 ficava aqui, e vale guardar a redação dele:
   * <i>"Isto é artefato da fatia que falta, não desequilíbrio do jogo. No
   * jogo os coletores da aldeia procuram serviço sozinhos, e é isso que
   * sustenta a despensa dela; este motor ainda não modela coleta."</i>
   */
  @Test
  @DisplayName("com coleta, a aldeia se sustenta — a assimetria era artefato")
  void assimetriaEhArtefato() {
    var b = new Batalha(Config.padrao(1810L));
    while (b.decorridoS() < 1500) b.passo();   // ver aFomeChega: até o fim, não até o desfecho
    assertEquals(0, b.mortosDeFome(Lado.KAINGANG),
        "os três coletores sustentam a aldeia, como o aviso da fatia 1 previa");
    assertTrue(b.mortosDeFome(Lado.COLONIAL) > 0,
        "quem passa fome agora é o fortim do jogador, que espera ordem");
  }

  @Test
  @DisplayName("com as espadas da ferraria, os dragões coloniais nascem com o ataque × 1,35")
  void espadas() {
    var sem = new Batalha(Config.padrao(1810L));
    var com = new Batalha(Config.padrao(1810L).comEspadas(true));
    for (var b : new Batalha[] {sem, com}) {
      long dragoes = b.unidades().stream().filter(u -> u.tipo() == Tipo.DRAGAO).count();
      assertTrue(dragoes > 0, "a guarnição tem dragões");
    }
    sem.unidades().stream().filter(u -> u.tipo() == Tipo.DRAGAO)
        .forEach(u -> assertEquals(8, u.ataque(), 0, "sem a ferraria, o ataque da planilha"));
    com.unidades().stream().filter(u -> u.tipo() == Tipo.DRAGAO)
        .forEach(u -> assertEquals(11, u.ataque(), 0, "8 × 1,35 = 10,8, arredondado como no jogo"));
    com.unidades().stream().filter(u -> u.tipo() == Tipo.SOLDADO)
        .forEach(u -> assertEquals(10, u.ataque(), 0, "só o dragão leva a espada"));
  }
}
