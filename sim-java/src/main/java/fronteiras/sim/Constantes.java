package fronteiras.sim;

/**
 * OS NÚMEROS DO JOGO, NUM LUGAR SÓ.
 *
 * <p>Esta classe é uma cópia — e cópia de número é a coisa que mais
 * apodrece num projeto. A defesa é o {@code ConstantesEspelhamTest}, que lê
 * {@code cenas/06-batalha-atalaia.html} e falha se algum valor daqui
 * discordar do que o jogo usa. Mexer num número no JS sem mexer aqui quebra
 * o build, que é exatamente o que se quer.
 *
 * <p>Por isso a regra: <b>todo valor daqui tem de existir com o mesmo nome
 * no JS</b>. Número que só o Java conhece não é constante do jogo, é
 * decisão do motor, e mora na classe que a usa.
 */
public final class Constantes {

  private Constantes() {}

  // ------------------------------------------------------------------
  // RAÇÃO E FOME
  // ------------------------------------------------------------------

  /** Alimento que cada pessoa viva tira da despensa por ms de simulação. */
  public static final double RACAO = 0.000008;

  /** Vida perdida por ms, por pessoa, enquanto a despensa está seca. */
  public static final double FOME_DANO = 0.00025;

  /** Madeira que UMA fogueira queima por ms de simulação. */
  public static final double FOGUEIRA_CONSUMO = 0.00004;

  // ------------------------------------------------------------------
  // ESTOQUES E CUSTOS
  // ------------------------------------------------------------------

  public static final double ALDEIA_INICIAL_ALIMENTO = 170;
  public static final double ALDEIA_INICIAL_MADEIRA = 120;

  public static final int CUSTO_TORRE = 100;
  public static final int CUSTO_MURALHA = 40;
  public static final int CUSTO_CONSERTO_TORRE = 60;
  public static final int CUSTO_QUARTEL = 90;
  public static final int CUSTO_OCA = 45;
  public static final int CUSTO_SEMENTE = 4;
  public static final int MAX_OCAS_NOVAS = 4;

  // ------------------------------------------------------------------
  // ESCOLHA DE FRENTE DE TRABALHO
  // ------------------------------------------------------------------

  /** Abaixo disto, quem procura serviço vai atrás do que falta. */
  public static final double RESERVA_MADEIRA = 100;
  public static final double RESERVA_ALIMENTO = 120;

  /** Desconto no custo da frente que rende o que está faltando. */
  public static final double URGENCIA = 700;

  /** O quanto se anda atrás de serviço, em unidades de mundo. */
  public static final double ALCANCE_TRABALHO = 1500;

  /**
   * Passo de quem COLETA NA ALDEIA.
   *
   * <p>A planilha dá 0,077 ao índio de mãos, e esse número vale para a
   * coluna de assalto. Quem vive na aldeia e trabalha nela anda um pouco
   * mais: conhece o mato em volta e não está marchando para lugar nenhum.
   */
  public static final double ALDEIA_PASSO = 0.092;

  /** Rendimento de um pesqueiro aberto no clique sobre a água. */
  public static final int PESCA_NOVA = 260;

  // ------------------------------------------------------------------
  // POPULAÇÃO DA ALDEIA
  // ------------------------------------------------------------------

  public static final int ALDEIA_MULHER = 6;
  public static final int ALDEIA_CRIANCA = 5;
  public static final int ALDEIA_OCAS = 5;
  // De 4 para 3 pelo rebalanceio medido: uma mão a menos na aldeia vale 39
  // pontos de taxa de vitória do fortim, porque é dela que sai a reposição
  // que decide a partida. Ver "Rebalanceio pelo efetivo" no guia de estilo.
  public static final int ALDEIA_COLETORES = 3;

  // ------------------------------------------------------------------
  // MUNDO
  // ------------------------------------------------------------------

  public static final int WORLD_W = 3400;
  public static final int WORLD_H = 2000;

  // ------------------------------------------------------------------
  // HERANÇA DAS DECISÕES 1 A 5
  //
  // O jogo deriva os estoques iniciais dos medidores das cenas
  // narrativas. Sem partida jogada, todo medidor vale 50 — e é esse o
  // caso que o motor toma como padrão. As fórmulas estão em heranca().
  // ------------------------------------------------------------------

  /** {@code alimentoInicial: Math.round(suprimento * 4)} */
  public static double alimentoInicial(double suprimento) {
    return Math.round(suprimento * 4);
  }

  /** {@code madeiraInicial: Math.round(60 + (100 - corte) * 3.0)} */
  public static double madeiraInicial(double corte) {
    return Math.round(60 + (100 - corte) * 3.0);
  }

  /** {@code sementesIniciais: Math.max(4, Math.round(4 + suprimento / 6))} */
  public static int sementesIniciais(double suprimento) {
    return (int) Math.max(4, Math.round(4 + suprimento / 6));
  }

  // ------------------------------------------------------------------
  // movimento (ver Caminho) — os nomes são os da cena 06
  // ------------------------------------------------------------------

  /** Quão à frente a unidade sonda o caminho antes de desviar. */
  public static final double SONDA_DESVIO = 34;
  /** Quanto tempo o lado escolhido para contornar um obstáculo vale, em ms. */
  public static final double TEMPO_DESVIO = 1400;
  /** Raio, em torno do centro de um vau, em que a água deixa de ser água. */
  public static final double VAU_VAO = 62;
  /** O corpo da unidade, para colisão com obstáculo. */
  public static final double RAIO_UNIDADE = 5;
  /** Meio espaço pessoal: duas pessoas não ficam a menos de 2x isto. */
  public static final double RAIO_PESSOAL = 9;

  // ------------------------------------------------------------------
  // nascimento (ver Batalha.povoar)
  // ------------------------------------------------------------------

  /** Raio de guarda da guarnição: até onde sai do posto atrás de alvo. */
  public static final double GUARDA_FORTIM = 110;
  /** Prazo da marcha do assalto, contado a partir da partida, em ms. */
  public static final double MARCHA_PRAZO = 150000;

  /**
   * heranca().firmeza: a vida de trabalhador e miliciano escala com a
   * autoridade da cena 03. Sem partida narrativa, autoridade 50.
   */
  public static double firmeza(int autoridade) {
    return 0.85 + autoridade / 100.0 * 0.3;
  }

  /** heranca().visao: a informação da cena 04 alarga o que se vê. */
  public static double visao(int informacao) {
    return 1 + (informacao - 50) / 100.0 * 0.5;
  }

  /** heranca().guarda: a tensão das cenas 01 e 03 alarga a guarda. */
  public static double guarda(int tensao) {
    return Math.round(GUARDA_FORTIM * (1 + (tensao - 50) / 100.0 * 0.7));
  }

  /** heranca().forcaAtaque: atrito (03) e confiança das parcialidades (05). */
  public static double forcaAtaque(int atrito, int unidade) {
    return 1 + ((atrito - 50) + (unidade - 50)) / 400.0;
  }

  // --- combate --------------------------------------------------------
  /** Tiros de cada canhão. Sem munição a peça fica de pé, mas cala. */
  public static final int CANHAO_TIROS = 6;
  /**
   * O que o tiro de fora perde contra quem está atrás da paliçada. 0,42 foi
   * medido no jogo: 0,45 fazia o fortim resistir sempre, 0,32 cair sempre.
   */
  public static final double COBERTURA_PALICADA = 0.42;
  /** Alcance até o qual a arma é de mão — e a cerca a barra. */
  public static final double CORPO_A_CORPO = 30;
  /** Fração do golpe que vale contra esteio: arco quase nada, mão inteiro. */
  public static final double DANO_MURALHA_ARCO = 0.15;
  public static final double DANO_MURALHA_MAO = 1;
  /** Quem apanha, reage: o quanto o posto estica, e por quanto tempo. */
  public static final double REACAO_EXTRA = 130;
  public static final double REACAO_TEMPO = 7000;
  /** Tanto tempo com alvo e sem acertar gente: corta a cerca. */
  public static final double SEM_ACERTAR = 12000;

  // --- IA do assalto ----------------------------------------------------
  /** Índio a menos disto da cerca dispara o alarme do fortim. */
  public static final double ALARME_PERTO = 210;
  /** O alarme acende o fortim e mais isto em volta. */
  public static final double ALARME_RAIO = 560;
  /** Tanto tempo sem golpe trocado e quem esperava ser avistado marcha. */
  public static final double IMPACIENCIA = 75000;
  /** Chegou ao ponto de reunião (era 6, e o ponto dentro de um tronco nunca chegava). */
  public static final double CHEGOU_MARCHA = 26;

  // --- roça (ROCA no jogo) ---------------------------------------------
  /** Quanto leva plantar, quanto leva para dar espiga, quanto rende, e o raio. */
  public static final double ROCA_PLANTAR = 2600;
  public static final double ROCA_CRESCE = 22000;
  public static final double ROCA_RENDE = 420;
  public static final double ROCA_RAIO = 52;

  // --- fauna --------------------------------------------------------------
  /** O alimento de um lobo-guará caçado. */
  public static final double LOBO_RENDE = 300;

  // --- campanha -----------------------------------------------------------
  /**
   * AS ESPADAS DA FERRARIA, compradas na Fase 1 com ferro: o dragão colonial
   * bate 1,35 vezes mais (arredondado, como o makeUnit do jogo).
   */
  public static final double BONUS_ESPADAS = 1.35;
}
