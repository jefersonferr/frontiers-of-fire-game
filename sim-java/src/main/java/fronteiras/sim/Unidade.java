package fronteiras.sim;

/**
 * Uma pessoa ou um prédio no tabuleiro.
 *
 * <p>Prédio é unidade, como no jogo: ele apanha e tem ordens próprias. O
 * que muda é {@link Tipo#ehPredio()} e a encomenda em curso.
 *
 * <p>A posição está aqui desde já, embora a fatia atual do motor não mexa
 * nela: é o núcleo do jogo no desktop, e um núcleo que não sabe onde as
 * coisas estão teria de ser refeito para ganhar caminho e colisão.
 */
public final class Unidade {

  private final int id;
  /** Mudam só numa coisa: a catequese que dá certo. Ver Batalha.converter. */
  private Lado lado;
  private Tipo tipo;

  private double x;
  private double y;
  private double vida;
  private double vidaMaxima;
  private boolean viva = true;

  /** Quem vive na aldeia: coleta sozinho, e anda no passo de casa. */
  private boolean daAldeia;

  /** Encomenda em curso, se este for um prédio. */
  private Encomenda encomenda;

  /** Quantos já saíram por esta porta — gira o ângulo de saída. */
  private int saidas;

  // --- coleta -------------------------------------------------------
  /** A frente em que esta pessoa está trabalhando, ou -1. */
  private int frenteId = -1;
  /** O que ela carrega de volta, e de que espécie. */
  private double carga;
  private Despensa.Rendimento cargaTipo;

  // --- nascimento (ver Batalha.povoar, a tradução de spawnUnits) -----
  /**
   * Escondida: a coluna do assalto nasce fora da vista e marcha assim até
   * aparecer. Não é alvo, não é desenhada e não entra no espaço pessoal.
   */
  boolean escondida;
  /**
   * Até onde a unidade sai do posto atrás de alvo — infinito para quem
   * trabalha e para quem ataca; GUARDA_FORTIM, na herança, para a
   * guarnição. Regra de combate: quem a usa é a fatia de combate.
   */
  double guarda = Double.POSITIVE_INFINITY;
  double postoX, postoY;
  /** Atraso de chegada da tropa no terreno de dois postos, em ms. */
  double chegadaMs;
  /** A marcha do assalto: grupo, quando parte, para onde vai, até quando. */
  String grupo;
  double avanco;
  double avancarParaX = Double.NaN, avancarParaY = Double.NaN;
  double marchaAte = Double.NaN;
  /** O ponto em torno do qual os civis da aldeia vagueiam. */
  double perambulaX = Double.NaN, perambulaY = Double.NaN;

  public boolean escondida() { return escondida; }
  public double guarda() { return guarda; }
  public double chegadaMs() { return chegadaMs; }
  public String grupo() { return grupo; }

  // DESVIO DE OBSTÁCULO (ver Caminho.rumoLivre): até quando o lado
  // escolhido para contornar vale, e qual é. Do Caminho, não da regra.
  double desvioAte;
  double desvioLado = 1;
  /**
   * A recarga da coleta, como gatherCd no jogo: COMEÇA EM ZERO, então a
   * primeira chegada a uma frente pega a carga na hora, e só as viagens
   * seguintes esperam o tempo de trabalho. Só corre enquanto a pessoa está
   * na frente, e não zera quando ela troca de frente.
   */
  double gatherCd;
  /**
   * Espaçamento da busca por serviço. Varrer todas as frentes a cada quadro,
   * com a aldeia inteira ociosa, é trabalho para nada — no jogo é a mesma
   * folga de 700 ms.
   */
  double buscaCd;

  // --- combate (ver Batalha.stepUnit, a tradução do stepUnit do jogo) ----
  /**
   * Arma desta unidade. Começam nos números do tipo, como o makeUnit do
   * jogo começa no KIND_STATS — e são da unidade, porque a herança da
   * partida narrativa e a dificuldade mexem em cada uma.
   */
  double atk, alcance, recarga;
  /** Passo próprio; NaN usa o do tipo (com o acréscimo da aldeia). */
  double velocidade = Double.NaN;
  /** Recarga corrente: começa em zero, então o primeiro golpe é na hora. */
  double cd;
  /** O alvo marcado, ou -1. */
  int alvoId = -1;
  /** Para onde foi mandada; NaN = sem destino. */
  double destX = Double.NaN, destY = Double.NaN;
  /** Recebeu ordem: a guarda do posto não a segura. */
  boolean ordenado;
  /** Há quanto tempo tem alvo e não acerta gente. Ver SEM_ACERTAR. */
  double semAcertar;
  /** Quem bateu por último, e quando. Ver REACAO_TEMPO. */
  int agressorId = -1;
  double agredidoEm = -99999;
  /** Postura 'espera': só ataca por ordem (ou para responder ao tiro). */
  boolean emEspera;
  // --- padre, pajé, civis, plantio -------------------------------------
  /** Quem o pajé (ou o capelão) está tratando, ou -1. */
  int curarId = -1;
  /** Quem o capelão está abordando, ou -1. */
  int converterId = -1;
  /** Há quanto tempo a conversa (ou o tratamento) dura. */
  double tentativa;
  /** Descanso depois de uma conversa ou de um tratamento. */
  double descanso;
  /** O próximo passeio de quem vive na aldeia. */
  double vagarCd;
  /** Onde plantar a roça mandada (NaN = nada), e quanto falta. */
  double plantarX = Double.NaN, plantarY = Double.NaN;
  double plantarCd;

  public int curarId() { return curarId; }
  public int converterId() { return converterId; }
  public double descanso() { return descanso; }

  /**
   * A CATEQUESE QUE DÁ CERTO: a pessoa passa a trabalhar para o fortim — como
   * trabalhador, nunca como tropa —, com a vida e a arma do trabalhador.
   */
  void converterEmTrabalhador() {
    lado = Lado.COLONIAL;
    tipo = Tipo.TRABALHADOR;
    atk = tipo.ataque();
    alcance = tipo.alcance();
    recarga = tipo.recarga();
    velocidade = tipo.passo();
    vidaMaxima = tipo.vida();
    vida = tipo.vida();
    daAldeia = false;
    frenteId = -1;
    carga = 0;
    alvoId = -1;
    semDestino();
    ordenado = false;
    guarda = Double.POSITIVE_INFINITY;
    postoX = x;
    postoY = y;
  }

  /** Qual das ocas novas (1, 2, 3...) — muda o desenho. */
  int variante;

  public int variante() { return variante; }
  public boolean emEspera() { return emEspera; }

  /** Da surtida, a caminho de volta ao fortim. */
  boolean voltaAoFortim;

  /** O modo de árvore: "pinhao" (colhe de pé) ou "madeira" (derruba). */
  String modoArvore = "pinhao";

  public String modoArvore() { return modoArvore; }

  /** Qual receita o prédio da máquina encomenda na próxima vez. */
  int vez;
  /** Munição do canhão. Ver CANHAO_TIROS. */
  int tiros;

  public int alvoId() { return alvoId; }
  public boolean temDestino() { return !Double.isNaN(destX); }
  public double destX() { return destX; }
  public double destY() { return destY; }
  public double postoX() { return postoX; }
  public double postoY() { return postoY; }
  public boolean ordenado() { return ordenado; }
  public double ataque() { return atk; }
  public double alcance() { return alcance; }
  public int tiros() { return tiros; }

  void semDestino() { destX = Double.NaN; destY = Double.NaN; }

  /** Ordem de ir a um ponto: vale como o novo posto quando ela chega. */
  public void mandarIr(double x, double y) {
    destX = x; destY = y; alvoId = -1; ordenado = true;
  }

  /** Ordem de atacar uma unidade. */
  public void mandarAtacar(int id) {
    alvoId = id; semDestino(); ordenado = true; semAcertar = 0;
  }

  public void esperar(boolean espera) { emEspera = espera; }

  /** Vida corrente, sem matar nem curar — para os espelhos montarem cenários. */
  void definirVida(double v) { vida = v; }

  public Unidade(int id, Lado lado, Tipo tipo, double x, double y) {
    this(id, lado, tipo, x, y, tipo.vida());
  }

  public Unidade(int id, Lado lado, Tipo tipo, double x, double y, double vidaMaxima) {
    this.id = id;
    this.lado = lado;
    this.tipo = tipo;
    this.x = x;
    this.y = y;
    this.vidaMaxima = vidaMaxima;
    this.vida = vidaMaxima;
    this.postoX = x;
    this.postoY = y;
    this.atk = tipo.ataque();
    this.alcance = tipo.alcance();
    this.recarga = tipo.recarga();
  }

  public int id() { return id; }
  public Lado lado() { return lado; }
  public Tipo tipo() { return tipo; }
  public double x() { return x; }
  public double y() { return y; }
  public double vida() { return vida; }
  public double vidaMaxima() { return vidaMaxima; }
  public boolean viva() { return viva; }
  public boolean daAldeia() { return daAldeia; }
  public Encomenda encomenda() { return encomenda; }
  public int saidas() { return saidas; }

  public int frenteId() { return frenteId; }
  public double carga() { return carga; }
  public Despensa.Rendimento cargaTipo() { return cargaTipo; }

  public void mandarPara(int frenteId) {
    this.frenteId = frenteId;
  }


  public void largarFrente() {
    this.frenteId = -1;
  }



  public void carregar(double quanto, Despensa.Rendimento tipo) {
    this.carga = quanto;
    this.cargaTipo = tipo;
  }


  /** O carrying = 0 do jogo: zera a carga e mantém a espécie anotada. */
  void zerarCarga() { this.carga = 0; }

  public void descarregar() {
    this.carga = 0;
    this.cargaTipo = null;
  }

  /** Sabe coletar? É o {@code COLETAM} do jogo. */
  public boolean coleta() {
    return tipo == Tipo.TRABALHADOR || tipo == Tipo.ALDEAO || tipo == Tipo.KAINGANG;
  }

  public void posicionar(double x, double y) { this.x = x; this.y = y; }


  public void marcarDaAldeia() { this.daAldeia = true; }
  public void encomendar(Encomenda e) { this.encomenda = e; }
  public void limparEncomenda() { this.encomenda = null; }
  public int proximaSaida() { return saidas++; }

  /**
   * Tira vida. Devolve true se esta foi a batida que matou — o chamador usa
   * isso para contar a causa da morte sem varrer a lista de novo.
   */
  public boolean ferir(double quanto) {
    if (!viva) return false;
    vida -= quanto;
    if (vida <= 0) {
      vida = 0;
      viva = false;
      return true;
    }
    return false;
  }

  /** Trata: nunca passa da vida cheia, e nunca ressuscita. */
  public void tratar(double quanto) {
    if (!viva) return;
    vida = Math.min(vidaMaxima, vida + quanto);
  }

  /**
   * Entra na conta que decide a batalha?
   *
   * <p>A regra é do jogo, e é de UNIDADE, não de tipo: quem vive na aldeia
   * fica fora mesmo sendo índio de mãos — os três coletores são a rotina
   * do lugar, não a coluna de assalto. Em {@code Tipo} isso não caberia,
   * porque {@code daAldeia} é de cada um.
   */
  public boolean entraNaBatalha() {
    return tipo.entraNaBatalha() && !daAldeia;
  }

  /** O passo desta unidade, já com o acréscimo de quem vive na aldeia. */
  public double passo() {
    // ALDEIA_PASSO no JS: a planilha dá 0,077 ao índio de mãos, e esse
    // número vale para a COLUNA DE ASSALTO. Quem vive na aldeia anda um
    // pouco mais — conhece o mato em volta e não está marchando.
    if (!Double.isNaN(velocidade)) return velocidade;
    if (daAldeia && tipo == Tipo.KAINGANG) return Constantes.ALDEIA_PASSO;
    return tipo.passo();
  }

  /** Uma encomenda em curso num prédio. */
  public record Encomenda(Receita receita, double restanteMs) {
    public Encomenda avancar(double dtMs) {
      return new Encomenda(receita, restanteMs - dtMs);
    }

    public boolean pronta() {
      return restanteMs <= 0;
    }
  }
}
