package fronteiras.sim;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * O NÚCLEO DA BATALHA.
 *
 * <p>Sem entrada e sem saída: nada de imprimir, ler arquivo ou desenhar.
 * Quem quiser ver o que está acontecendo lê o estado. É o que permite a
 * mesma classe servir ao runner de lote hoje e a um renderer de desktop
 * depois — os dois chamam {@link #passo()} e olham o resultado.
 *
 * <h2>Passo de tempo FIXO</h2>
 *
 * <p>O jogo em JS recebe o {@code delta} variável do navegador. Aqui o
 * passo é fixo ({@link #PASSO_MS}), e é de propósito: com passo variável, a
 * mesma semente dá batalhas diferentes em máquinas diferentes, e aí não há
 * lote reproduzível nem replay. Um renderer que rode a 60 ou a 144 quadros
 * acumula o tempo e chama {@code passo()} o número inteiro de vezes que
 * couber.
 *
 * <h2>O que este motor AINDA NÃO modela</h2>
 *
 * <p>Duas fatias estão de pé. A <b>fatia 1</b> é a economia: ração, fome,
 * fogueiras, despensas separadas e formação de gente nos prédios. A
 * <b>fatia 2</b> é a coleta: frentes semeadas no mapa, viagem até a frente
 * e volta com a carga, escolha por urgência contra a reserva, frente que
 * esgota, e o portão como condição de alcance — com ele fechado, o fortim
 * só chega às duas roças de dentro.
 *
 * <p>A <b>fatia 3</b> é o movimento, desde o porte para desktop: desvio
 * de mata e pedra, contorno do fortim, vau, paliçada que ninguém atravessa
 * fechada, e espaço pessoal entre as pessoas — o {@link Caminho}, conferido
 * passo a passo contra trajetórias gravadas no jogo (CaminhoTest).
 *
 * <p><b>Não</b> estão: combate, paliçada como barreira de tiro, guarda do
 * posto, névoa de guerra, ondas do assalto, catequese e cura. Enquanto isso não existir, {@link #desfecho()} responde apenas pela
 * fome — e é por isso que ele distingue {@code FOME} de {@code INDEFINIDO}
 * em vez de fingir vitória e derrota.
 */
public final class Batalha {

  /** 60 passos por segundo de simulação. */
  public static final double PASSO_MS = 1000.0 / 60.0;

  private final Config config;
  private final Random sorte;
  /**
   * O sorteio da partida, depois do nascimento: a ordem de assalto espalha
   * os destinos com ele, como o jogo com Math.random. Trocável nos testes
   * de espelho, que reproduzem a sequência que o jogo sorteou.
   */
  java.util.function.DoubleSupplier aleatorio;
  private final List<Unidade> unidades = new ArrayList<>();
  /** Quem nasceu neste passo, à espera do fim da varredura. */
  private final Map<Lado, Despensa> despensas = new EnumMap<>(Lado.class);
  private final Map<Lado, Integer> fogueiras = new EnumMap<>(Lado.class);
  private final List<Frente> frentes = new ArrayList<>();

  /**
   * O PORTÃO COMEÇA FECHADO, como no jogo — e é a maior restrição da
   * economia colonial: toda a lenha do fortim está FORA da paliçada, e com
   * o portão fechado as únicas frentes alcançáveis são as duas roças de
   * dentro. Medido no navegador: com a madeira em 40 e o portão fechado, os
   * quinze trabalhadores continuam na roça.
   */
  private boolean portaoAberto;

  private double decorridoMs;
  private int proximoId;
  private final Map<Lado, Integer> mortosDeFome = new EnumMap<>(Lado.class);
  private Desfecho desfecho = Desfecho.INDEFINIDO;

  /** O movimento do jogo: desvio, colisão, paliçada, vau. Ver Caminho. */
  private final Caminho caminho = new Caminho(Terreno.daBatalha());

  /**
   * Uma batalha sem povo, para os testes de espelho montarem só a gente de
   * um cenário gravado no jogo.
   */
  static Batalha vazia(Config config) {
    return new Batalha(config, false);
  }

  /** Acrescenta uma unidade já criada — só para os testes de espelho. */
  void acrescentar(Unidade u) {
    unidades.add(u);
  }

  /**
   * Um passo SÓ de gente, sem fome nem fogueira nem formação: é o que os
   * espelhos da coleta e do combate gravam no jogo, chamando stepUnit e
   * separarUnidades sobre um grupo isolado.
   */
  void passoIsolado(double dt) {
    decorridoMs += dt;
    for (int i = 0, n = unidades.size(); i < n; i++) stepUnit(unidades.get(i), dt);
    caminho.separarUnidades(unidades);
  }

  public Batalha(Config config) {
    this(config, true);
  }

  private Batalha(Config config, boolean povoar) {
    this.config = config;
    this.sorte = new Random(config.semente());
    this.aleatorio = sorte::nextDouble;

    // O que as cenas narrativas deixaram (o heranca() do jogo): o milho
    // salvo, a lenha que chegou e as sementes. Sem partida jogada, todo
    // medidor vale 50.
    Heranca h = config.heranca();
    despensas.put(Lado.COLONIAL, new Despensa(h.alimentoInicial(), h.madeiraInicial(), h.sementesIniciais()));
    despensas.put(Lado.KAINGANG, new Despensa(
        Constantes.ALDEIA_INICIAL_ALIMENTO,
        Constantes.ALDEIA_INICIAL_MADEIRA,
        0));

    // duas fogueiras no abarracamento, uma no terreiro da aldeia
    fogueiras.put(Lado.COLONIAL, 2);
    fogueiras.put(Lado.KAINGANG, 1);

    mortosDeFome.put(Lado.COLONIAL, 0);
    mortosDeFome.put(Lado.KAINGANG, 0);

    for (Terreno.FrenteInicial fi : caminho.terreno().frentes) {
      Frente f = new Frente(fi.id(), Trabalho.porChaveJs(fi.tipo()), fi.x(), fi.y(),
          fi.quantidade(), fi.daAldeia());
      f.amadurecer(fi.maduro());
      frentes.add(f);
      proxFrenteId = Math.max(proxFrenteId, fi.id() + 1);
    }
    if (povoar) {
      povoar();
      for (Unidade u : unidades) forjar(u);
    }
  }

  // ------------------------------------------------------------------
  // leitura do estado
  // ------------------------------------------------------------------

  public Config config() { return config; }
  public double decorridoMs() { return decorridoMs; }
  public double decorridoS() { return decorridoMs / 1000.0; }
  public Desfecho desfecho() { return desfecho; }
  public List<Unidade> unidades() { return List.copyOf(unidades); }

  public Despensa despensa(Lado lado) { return despensas.get(lado); }
  public List<Frente> frentes() { return List.copyOf(frentes); }
  public boolean portaoAberto() { return portaoAberto; }
  public void abrirPortao(boolean aberto) {
    this.portaoAberto = aberto;
    caminho.portaoAberto(aberto);
  }

  public Caminho caminho() { return caminho; }

  public Frente frente(int id) {
    for (Frente f : frentes) if (f.id() == id) return f;
    return null;
  }
  public int mortosDeFome(Lado lado) { return mortosDeFome.get(lado); }

  /** Quantas bocas vivas este lado tem — quem come, não quem luta. */
  public int bocas(Lado lado) {
    int n = 0;
    for (Unidade u : unidades) {
      if (u.viva() && u.lado() == lado && u.tipo().comeRacao()) n++;
    }
    return n;
  }

  /** Quantos deste lado entram na conta que decide a batalha. */
  public int combatentes(Lado lado) {
    int n = 0;
    for (Unidade u : unidades) {
      if (u.viva() && u.lado() == lado && u.entraNaBatalha()) n++;
    }
    return n;
  }

  public int vivosDoTipo(Lado lado, Tipo tipo) {
    int n = 0;
    for (Unidade u : unidades) {
      if (u.viva() && u.lado() == lado && u.tipo() == tipo) n++;
    }
    return n;
  }

  // ------------------------------------------------------------------
  // o passo
  // ------------------------------------------------------------------

  /**
   * Um passo de {@link #PASSO_MS}, já com o ritmo da dificuldade.
   *
   * <p><b>O passo NÃO congela depois do desfecho.</b> Ele registra e segue.
   * A primeira versão retornava sem fazer nada quando o desfecho já estava
   * decidido, e isso é uma armadilha: qualquer chamador que rodasse
   * {@code while (decorridoS() < limite)} entrava em laço infinito, porque
   * o tempo parava de andar. Quem quer parar no desfecho usa
   * {@link #rodarAte(double)}; quem quer medir uma coisa que continua
   * depois dele — o relógio da fome de cada lado, por exemplo — chama
   * {@code passo()} e lê {@link #desfecho()} quando quiser.
   */
  public void passo() {
    double dt = PASSO_MS * config.dificuldade().ritmo();
    decorridoMs += dt;

    // A ORDEM É A DO update() DO JOGO: a vista e a IA do assalto, as
    // fogueiras, a ração e a fome, a produção da máquina, o stepUnit de
    // todos (prédio entrega gente ali dentro) e o espaço pessoal.
    vigiar();
    for (Frente f : frentes) f.crescer(dt);
    if (config.lado() != Lado.COLONIAL) comandarFortim(dt);
    for (Lado lado : Lado.values()) {
      despensas.get(lado).queimarFogueiras(fogueiras.get(lado), dt);
    }
    consumirAlimento(dt);
    iaProducao(dt);
    moverLobos(dt);
    // QUEM NASCE NESTE PASSO NÃO ANDA NESTE PASSO, como no forEach do jogo
    // (que visita só até o tamanho de quando começou) — mas já está na
    // lista para quem vem depois na mesma varredura, e para o espaço
    // pessoal. Daí o laço por índice com o tamanho fixado.
    for (int i = 0, n = unidades.size(); i < n; i++) {
      stepUnit(unidades.get(i), dt);
    }
    caminho.separarUnidades(unidades);

    conferirDesfecho();
  }

  /** Roda até o desfecho, ou até o teto de segurança. Devolve o desfecho. */
  public Desfecho rodarAte(double limiteS) {
    int teto = (int) Math.ceil(limiteS * 1000 / PASSO_MS);
    for (int i = 0; i < teto && desfecho == Desfecho.INDEFINIDO; i++) {
      passo();
    }
    return desfecho;
  }

  /**
   * A RAÇÃO E A FOME — o consumirAlimento do jogo. Cada lado paga RACAO por
   * boca viva; despensa seca e conta por pagar, o lado entra em fome, e
   * toda a gente dele perde vida. A fome NÃO poupa ninguém — nem o capelão,
   * nem o kujà, nem a população civil. O que ela não atinge é prédio.
   */
  private void consumirAlimento(double dt) {
    for (Lado lado : Lado.values()) {
      despensas.get(lado).consumirRacao(bocas(lado), dt);
    }
    boolean algum = false;
    for (Lado lado : Lado.values()) algum |= despensas.get(lado).emFome();
    if (!algum) return;
    double perda = Constantes.FOME_DANO * dt;
    for (Unidade u : unidades) {
      if (!u.viva() || !u.tipo().comeRacao() || !despensas.get(u.lado()).emFome()) continue;
      if (u.ferir(perda)) {
        u.alvoId = -1;
        u.semDestino();
        mortosDeFome.merge(u.lado(), 1, Integer::sum);
      }
    }
  }

  /**
   * O PRÉDIO ENTREGA QUEM ESTAVA FORMANDO — o stepPredio do jogo. A porta
   * gira (cada saída avança o ângulo); o ponto é empurrado para fora de
   * obstáculo; o id é o maior que já existe mais um; e quem nasce do lado
   * da máquina, combatente, já sai mandado: o índio para diante do portão,
   * o colono para diante da aldeia.
   */
  private void stepPredio(Unidade u, double dt) {
    if (u.encomenda() == null) return;
    Unidade.Encomenda e = u.encomenda().avancar(dt);
    if (!e.pronta()) { u.encomendar(e); return; }
    u.limparEncomenda();
    Tipo forma = e.receita().forma();
    double ang = u.proximaSaida() * 1.1 + 0.6;
    double[] p = pontoLivre(u.x() + Trig.cos(ang) * 52, u.y() + Trig.sin(ang) * 34);
    double vida = forma.vida();
    double guarda;
    Unidade proto = new Unidade(-1, u.lado(), forma, 0, 0);
    if (u.lado() == Lado.COLONIAL && combatente(proto)) {
      guarda = config.heranca().guarda();
    } else if (u.lado() == Lado.KAINGANG && combatente(proto)) {
      guarda = config.lado() == Lado.KAINGANG ? Constantes.GUARDA_FORTIM : Double.POSITIVE_INFINITY;
    } else {
      guarda = Double.POSITIVE_INFINITY;
      if (forma == Tipo.TRABALHADOR || forma == Tipo.KAINGANG) {
        vida = Math.round(forma.vida() * (u.lado() == Lado.COLONIAL ? config.heranca().firmeza() : 1));
      }
    }
    int maior = 0;
    for (Unidade o : unidades) maior = Math.max(maior, o.id());
    Unidade novo = new Unidade(maior + 1, u.lado(), forma, p[0], p[1], vida);
    forjar(novo);
    novo.guarda = guarda;
    if (u.lado() == Lado.KAINGANG && forma == Tipo.KAINGANG) novo.marcarDaAldeia();
    if (u.lado() != config.lado() && combatente(novo)) {
      Terreno t = caminho.terreno();
      double[] para = u.lado() == Lado.KAINGANG
          ? pontoLivre(t.portaoX - 150, t.portaoY)
          : pontoLivre(t.ponto("aldeia").x() + 180, t.ponto("aldeia").y());
      novo.destX = para[0];
      novo.destY = para[1];
      novo.ordenado = true;
    }
    unidades.add(novo);
  }

  /**
   * O LADO DA MÁQUINA TAMBÉM FORMA GENTE — o iaProducao do jogo. A cada
   * 3 s, cada prédio parado encomenda a próxima receita da vez que o lado
   * paga duas vezes; com fome não se forma ninguém.
   */
  private double iaProdCd;

  private void iaProducao(double dt) {
    iaProdCd -= dt;
    if (iaProdCd > 0) return;
    iaProdCd = 3000;
    for (Unidade u : unidades) {
      if (!u.viva() || u.lado() == config.lado() || Receita.de(u.tipo()).isEmpty()
          || u.encomenda() != null) continue;
      Despensa d = despensas.get(u.lado());
      if (d.emFome()) continue;
      List<Receita> opcoes = Receita.de(u.tipo());
      for (int i = 0; i < opcoes.size(); i++) {
        int k = (u.vez + i) % opcoes.size();
        Receita r = opcoes.get(k);
        if (d.alimento() < r.alimento() * 2) continue;
        if (d.madeira() < r.madeira() * 2) continue;
        if (encomendar(u, r.forma())) { u.vez = (k + 1) % opcoes.size(); break; }
      }
    }
  }

  // ------------------------------------------------------------------
  // COLETA: ida, colheita e volta
  // ------------------------------------------------------------------


  /**
   * Um passo até (x, y) pelo caminho do jogo — desviando da mata, dando a
   * volta no fortim, atravessando no vau — e a distância que ainda falta.
   *
   * <p>Antes do porte para desktop, o núcleo andava em linha reta e
   * descontava o que não simulava com dois fatores medidos no navegador:
   * 0,39 do passo dentro do pátio (quinze trabalhadores entre cinquenta de
   * tropa num quadrado de 470) e 0,90 em campo (os desvios de árvore e
   * pedra). Com o Caminho, desvio e congestionamento acontecem de verdade,
   * e os fatores saíram. A taxa de entrega contra o jogo, no ColetaTest:
   * aldeia de -23% para -13%; fortim de -12% para +22% — o congestionamento
   * do pátio agora depende de onde a tropa está, e o núcleo ainda a põe em
   * pontos de agrupamento, não nas posições do jogo.
   */
  private double andar(Unidade u, double x, double y, double dtMs) {
    mover(u, x, y, dtMs, decorridoMs);
    return Caminho.hypot(x - u.x(), y - u.y());
  }

  /** Onde este lado guarda o que colhe: o paiol do fortim, ou a aldeia. */
  private double[] pontoDeEntrega(Lado lado) {
    return lado == Lado.KAINGANG
        ? new double[] { Geometria.ALDEIA_X, Geometria.ALDEIA_Y }
        : new double[] { Geometria.PAIOL_X, Geometria.PAIOL_Y };
  }

  /**
   * Dá para ir e voltar desta frente?
   *
   * <p>Para o kaingang, sempre. Para o colonial, a paliçada manda: com o
   * portão fechado só as frentes de DENTRO do fortim são alcançáveis. É a
   * regra do jogo, e é o que faz abrir o portão ser uma decisão — toda a
   * lenha colonial está do lado de fora.
   */
  private boolean alcancavel(Unidade u, Frente f) {
    if (u.lado() == Lado.KAINGANG) return true;
    if (portaoAberto) return true;
    return Geometria.dentroDoForte(f.x(), f.y());
  }

  /**
   * A FRENTE QUE ESTA PESSOA ESCOLHE. É o {@code procurarTrabalho} do jogo,
   * com a mesma conta de custo:
   *
   * <pre>
   *   custo = distância
   *         + 260 por quem já está nela      (espalha a mão de obra)
   *         + 620 se for do outro lado       (o quintal de quem mora ali)
   *         − 700 se render o que FALTA      (ver RESERVA)
   * </pre>
   *
   * <p>E um teto de {@code ALCANCE_TRABALHO}: sem ele o fortim mandava
   * gente atravessar os 3400 do mapa, e a viagem durava mais que a fome.
   */
  public boolean procurarTrabalho(Unidade u) {
    Frente melhor = null;
    double melhorCusto = Double.POSITIVE_INFINITY;
    Despensa d = despensas.get(u.lado());

    for (Frente f : frentes) {
      if (f.acabou()) continue;
      if (f.verde()) continue;   // roça ainda verde
      double dist = Caminho.hypot(f.x() - u.x(), f.y() - u.y());
      if (dist > Constantes.ALCANCE_TRABALHO) continue;
      boolean meu = f.daAldeia() == (u.lado() == Lado.KAINGANG);
      if (!alcancavel(u, f.x(), f.y())) continue;

      int ocupados = 0;
      for (Unidade o : unidades) {
        if (o.viva() && o.frenteId() == f.id()) ocupados++;
      }
      double custo = dist + ocupados * 260 + (meu ? 0 : 620)
                   - (d.falta(f.tipo().rende()) ? Constantes.URGENCIA : 0);
      if (custo < melhorCusto) { melhorCusto = custo; melhor = f; }
    }
    if (melhor == null) return false;
    u.mandarPara(melhor.id());
    return true;
  }


  // ==================================================================
  // COLETA — tradução do ramo de coletor do stepUnit e do stepVillager
  // ==================================================================

  /**
   * O passo da GUERRA, sem economia: a vista e a IA do assalto, na ordem do
   * update() do jogo — revelar em volta de quem é do jogador, alarme da
   * paliçada, tirar da névoa quem foi avistado, impaciência — e então o
   * stepUnit de todos e o espaço pessoal. É o que o espelho da guerra grava.
   */
  void passoDeGuerra(double dt) {
    decorridoMs += dt;
    vigiar();
    for (int i = 0, n = unidades.size(); i < n; i++) stepUnit(unidades.get(i), dt);
    caminho.separarUnidades(unidades);
  }

  /** A parte do update() que decide quem se vê e quando o assalto marcha. */
  private void vigiar() {
    for (Unidade u : unidades) {
      if (u.lado() != config.lado() || !u.viva()) continue;
      double base = u.tipo() == Tipo.TORRE ? 300 : naoCombate(u.tipo()) ? 150 : 205;
      double raio = base * (u.lado() == Lado.COLONIAL ? config.heranca().visao() : 1);
      revelarEmVolta(u.x(), u.y(), raio);
    }
    alarmeDaPalicada();
    for (Unidade u : unidades) {
      if (u.escondida && explorado(u.x(), u.y())) u.escondida = false;
    }
    impacienciaDoAssalto();
  }

  private static boolean naoCombate(Tipo t) {
    return t == Tipo.TRABALHADOR || t == Tipo.ALDEAO || t == Tipo.ALDEIA_MULHER
        || t == Tipo.ALDEIA_CRIANCA || t == Tipo.PADRE || t == Tipo.PAJE;
  }

  private static boolean combatente(Unidade u) {
    return switch (u.tipo()) {
      case SOLDADO, MILICIANO, DRAGAO -> u.lado() == Lado.COLONIAL;
      case KAINGANG, KAINGANG_ARQUEIRO -> u.lado() == Lado.KAINGANG;
      default -> false;
    };
  }

  // ------------------------------------------------------------- névoa

  /** FOG_CELL no jogo: o lado da célula da névoa. */
  static final double CELULA_NEVOA = 90;
  private final java.util.Set<Long> explorados = new java.util.HashSet<>();

  private static long celula(long i, long j) { return (i << 32) ^ (j & 0xffffffffL); }

  /** Revela as células cujo CENTRO cai no círculo — como o revealAround. */
  void revelarEmVolta(double x, double y, double raio) {
    double c = CELULA_NEVOA;
    long i0 = (long) Math.floor((x - raio) / c), i1 = (long) Math.floor((x + raio) / c);
    long j0 = (long) Math.floor((y - raio) / c), j1 = (long) Math.floor((y + raio) / c);
    for (long i = i0; i <= i1; i++) {
      for (long j = j0; j <= j1; j++) {
        double cx = (i + 0.5) * c, cy = (j + 0.5) * c;
        if (Caminho.hypot(cx - x, cy - y) > raio) continue;
        explorados.add(celula(i, j));
      }
    }
  }

  public boolean explorado(double x, double y) {
    return explorados.contains(celula((long) Math.floor(x / CELULA_NEVOA),
                                      (long) Math.floor(y / CELULA_NEVOA)));
  }

  public int celulasExploradas() { return explorados.size(); }

  // ------------------------------------------------- IA do assalto

  private boolean alarmeDado;
  private int ordensDeAssalto;

  public boolean alarmeDado() { return alarmeDado; }
  public int ordensDeAssalto() { return ordensDeAssalto; }

  /** Distância de um ponto até a borda do fortim (0 se estiver dentro). */
  private double distanciaAoFortim(double x, double y) {
    Terreno t = caminho.terreno();
    double dx = Math.max(Math.max(t.fx - x, 0), x - (t.fx + t.fw));
    double dy = Math.max(Math.max(t.fy - y, 0), y - (t.fy + t.fh));
    return Caminho.hypot(dx, dy);
  }

  /**
   * ALARME DA PALIÇADA: índio a menos de ALARME_PERTO da cerca não passa
   * despercebido — a vigia acende o fortim e o campo em volta. Só vale
   * defendendo: jogando do lado de lá, a névoa é do kaingang.
   */
  private void alarmeDaPalicada() {
    if (config.lado() != Lado.COLONIAL || alarmeDado) return;
    boolean perto = false;
    for (Unidade u : unidades) {
      if (u.viva() && u.lado() == Lado.KAINGANG && combatenteKaingang(u.tipo())
          && distanciaAoFortim(u.x(), u.y()) < Constantes.ALARME_PERTO) {
        perto = true;
        break;
      }
    }
    if (!perto) return;
    Terreno t = caminho.terreno();
    revelarEmVolta(t.fx + t.fw / 2, t.fy + t.fh / 2,
        Caminho.hypot(t.fw, t.fh) / 2 + Constantes.ALARME_RAIO);
    alarmeDado = true;
  }

  private static boolean combatenteKaingang(Tipo t) {
    return t == Tipo.KAINGANG || t == Tipo.KAINGANG_ARQUEIRO;
  }

  /**
   * IMPACIÊNCIA: passado esse tempo sem golpe trocado — contado só depois
   * da hora da última onda —, quem ataca para de esperar ser avistado e
   * marcha.
   */
  private void impacienciaDoAssalto() {
    double desde = Math.max(ultimoCombate, assaltoPronto);
    if (decorridoMs - desde < Constantes.IMPACIENCIA) return;
    ultimoCombate = decorridoMs;          // uma ordem por janela
    ordenarAssalto();
  }

  /**
   * ORDEM DE ASSALTO: tira da névoa quem estava escondido e manda todo
   * combatente da máquina sobre a base do jogador. Quem já troca golpes
   * fica onde está.
   */
  int ordenarAssalto() {
    Terreno t = caminho.terreno();
    double ax, ay;
    if (config.lado() == Lado.COLONIAL || !t.pontos.containsKey("aldeia")) {
      ax = t.portaoX; ay = t.portaoY;
    } else {
      ax = t.ponto("aldeia").x(); ay = t.ponto("aldeia").y();
    }
    int n = 0;
    for (Unidade u : unidades) {
      if (!u.viva() || u.lado() == config.lado() || u.passo() == 0) continue;
      if (!combatente(u)) continue;
      if (u.escondida) { u.escondida = false; u.avancarParaX = Double.NaN; u.avancarParaY = Double.NaN; }
      if (u.alvoId >= 0) continue;
      double[] p = pontoLivre(ax + (aleatorio.getAsDouble() - 0.5) * 240,
                              ay + (aleatorio.getAsDouble() - 0.5) * 170);
      u.destX = p[0];
      u.destY = p[1];
      u.ordenado = true;
      u.emEspera = false;
      n++;
    }
    ordensDeAssalto++;
    return n;
  }

  /** O ponto mais perto fora de obstáculo — o pontoLivre do jogo. */
  double[] pontoLivre(double x, double y) {
    double px = x, py = y;
    for (int k = 0; k < 12; k++) {
      Terreno.Obstaculo o = caminho.bloqueadoSalvo(px, py, Constantes.RAIO_UNIDADE, null);
      if (o == null) break;
      double dx = px - o.x(), dy = py - o.y(), d = Caminho.hypot(dx, dy);
      if (d == 0) d = 1;
      px = o.x() + (dx / d) * (o.raio() + 11);
      py = o.y() + (dy / d) * (o.raio() + 11);
    }
    return new double[] {prender(px, 40, Constantes.WORLD_W - 40), prender(py, 40, Constantes.WORLD_H - 40)};
  }

  /**
   * A MARCHA ESCONDIDA: espera a hora de sair, anda até o ponto de reunião
   * e aparece ao chegar — ou quando o prazo da marcha vence, onde estiver.
   */
  private void avancarEscondido(Unidade u, double dt) {
    if (u.passo() == 0) return;
    if (u.avanco > 0) { u.avanco -= dt; return; }
    if (!Double.isNaN(u.marchaAte) && decorridoMs > u.marchaAte) {
      u.avancarParaX = Double.NaN; u.avancarParaY = Double.NaN; u.escondida = false; return;
    }
    if (Double.isNaN(u.avancarParaX)) { u.escondida = false; return; }
    double d = Caminho.hypot(u.avancarParaX - u.x(), u.avancarParaY - u.y());
    if (d < Constantes.CHEGOU_MARCHA) {
      u.avancarParaX = Double.NaN; u.avancarParaY = Double.NaN; u.escondida = false; return;
    }
    mover(u, u.avancarParaX, u.avancarParaY, dt, decorridoMs);
  }

  // ------------------------------------------ o fortim jogado pela máquina

  /** A surtida em curso: quem saiu, até quando, e o respiro antes da próxima. */
  private final List<Integer> surtidaIds = new ArrayList<>();
  private double surtidaAte, surtidaSaiuAte, surtidaEspera;

  public int emSurtida() { return surtidaIds.size(); }

  /**
   * O FORTIM JOGADO PELA MÁQUINA — o comandarFortim do jogo. A guarnição
   * sai quando os atacantes à vista são poucos diante dela (dragões
   * primeiro, até um terço da tropa), volta quando a surtida acaba —
   * inimigo some, prazo vence, ninguém conseguiu sair ou metade caiu —, e o
   * portão fica aberto enquanto houver gente fora ou nenhuma ameaça perto.
   */
  private void comandarFortim(double dt) {
    Terreno t = caminho.terreno();
    double cx = t.fx + t.fw / 2, cy = t.fy + t.fh / 2;
    List<Unidade> inimigos = new ArrayList<>();
    List<Unidade> meus = new ArrayList<>();
    for (Unidade u : unidades) {
      if (u.lado() == Lado.KAINGANG && u.viva() && !u.escondida && u.entraNaBatalha()
          && Caminho.hypot(u.x() - cx, u.y() - cy) < 620) inimigos.add(u);
      if (u.lado() == Lado.COLONIAL && u.viva() && u.atk > 0 && u.passo() > 0) meus.add(u);
    }
    List<Unidade> grupo = new ArrayList<>();
    for (int id : surtidaIds) {
      Unidade u = porId(id);
      if (u != null && u.viva()) grupo.add(u);
    }
    surtidaEspera -= dt;
    if (grupo.isEmpty() && surtidaEspera <= 0 && !inimigos.isEmpty()
        && inimigos.size() <= Math.max(3, meus.size() * 0.55)) {
      Unidade alvo = inimigos.get(0);
      double dAlvo = Double.POSITIVE_INFINITY;
      for (Unidade o : inimigos) {
        double d2 = Caminho.hypot(o.x() - cx, o.y() - cy);
        if (d2 < dAlvo) { dAlvo = d2; alvo = o; }
      }
      int quantos = (int) Math.min(Math.max(2, Math.ceil(inimigos.size() * 1.2)),
          Math.floor(meus.size() / 3.0));
      final Unidade a = alvo;
      List<Unidade> fila = new ArrayList<>(meus);
      // o sort do jogo é estável, e o List.sort também
      fila.sort((p, q) -> {
        int pp = p.tipo() == Tipo.DRAGAO ? 0 : 1, pq = q.tipo() == Tipo.DRAGAO ? 0 : 1;
        if (pp != pq) return pp - pq;
        return Double.compare(Caminho.hypot(p.x() - a.x(), p.y() - a.y()),
            Caminho.hypot(q.x() - a.x(), q.y() - a.y()));
      });
      if (quantos < fila.size()) fila = new ArrayList<>(fila.subList(0, Math.max(0, quantos)));
      if (!fila.isEmpty()) {
        surtidaIds.clear();
        for (Unidade u : fila) surtidaIds.add(u.id());
        surtidaAte = decorridoMs + 30000;
        surtidaSaiuAte = decorridoMs + 14000;   // prazo para cruzar o portão
        for (Unidade u : fila) {
          u.ordenado = true;
          u.guarda = Double.POSITIVE_INFINITY;
          u.emEspera = false;
          u.destX = a.x();
          u.destY = a.y();
          u.voltaAoFortim = false;
        }
      }
    }
    if (!grupo.isEmpty()) {
      boolean algumSaiu = false;
      for (Unidade u : grupo) if (!caminho.dentro(u.x(), u.y())) { algumSaiu = true; break; }
      boolean acabou = inimigos.isEmpty() || decorridoMs > surtidaAte
          || (!algumSaiu && decorridoMs > surtidaSaiuAte)
          || grupo.size() <= Math.ceil(surtidaIds.size() / 2.0);
      if (acabou) {
        for (Unidade u : grupo) {
          if (!u.voltaAoFortim) {
            u.voltaAoFortim = true;
            u.destX = cx - t.fw * 0.2;
            u.destY = cy;
            u.alvoId = -1;
          }
        }
        boolean todosDentro = true;
        for (Unidade u : grupo) if (!caminho.dentro(u.x(), u.y())) { todosDentro = false; break; }
        if (todosDentro) {
          for (Unidade u : grupo) {
            u.ordenado = false;
            u.guarda = config.heranca().guarda();
            u.postoX = u.x();
            u.postoY = u.y();
            u.semDestino();
            u.voltaAoFortim = false;
          }
          surtidaIds.clear();
          surtidaEspera = 12000;   // respira antes da próxima
        }
      }
    }
    boolean emSurtida = !surtidaIds.isEmpty();
    boolean alguemFora = false;
    for (Unidade u : unidades) {
      if (u.lado() == Lado.COLONIAL && u.viva() && !caminho.dentro(u.x(), u.y())) { alguemFora = true; break; }
    }
    boolean ameacaPerto = false;
    for (Unidade o : inimigos) {
      if (Caminho.hypot(o.x() - cx, o.y() - cy) < 520) { ameacaPerto = true; break; }
    }
    abrirPortao(emSurtida || alguemFora || !ameacaPerto);
  }

  /**
   * O stepUnit do jogo, na mesma ordem de ramos: escondido, chegando,
   * prédio, padre e pajé, civis, quem trabalha, o índio com serviço, o da
   * aldeia procurando serviço, estrutura que atira, e o combate.
   *
   * <p>Todos os ramos do jogo estão aqui; o comando do fortim jogado pela
   * máquina (quando o jogador é kaingang) é o que ainda falta, e fica no
   * passo, não no stepUnit.
   */
  void stepUnit(Unidade u, double dt) {
    if (!u.viva()) return;
    if (u.escondida) {
      if (u.lado() != config.lado()) avancarEscondido(u, dt);
      return;
    }
    if (u.chegadaMs > 0) { u.chegadaMs -= dt; return; }
    Tipo t = u.tipo();
    if (t.ehPredio()) { stepPredio(u, dt); return; }
    if (t == Tipo.PADRE) { stepPadre(u, dt); return; }
    if (t == Tipo.PAJE) { stepPaje(u, dt); return; }
    if (t == Tipo.ALDEIA_MULHER || t == Tipo.ALDEIA_CRIANCA) { stepCivil(u, dt); return; }
    if (t == Tipo.TRABALHADOR || t == Tipo.ALDEAO) { stepVillager(u, dt); return; }
    if (t == Tipo.KAINGANG && (u.frenteId() >= 0 || u.carga() > 0)) {
      stepVillager(u, dt);
      return;
    }
    // Quem vive na aldeia e está sem ordem procura serviço a cada 900 ms
    // (e não 700, como o trabalhador: são ramos diferentes no jogo). Com
    // inimigo ao alcance, o combate abaixo assume.
    if (t == Tipo.KAINGANG && u.daAldeia() && !u.ordenado && u.alvoId < 0 && !u.temDestino()) {
      boolean perto = false;
      for (Unidade o : unidades) {
        if (o.lado() != u.lado() && o.viva() && !o.escondida
            && Caminho.hypot(o.x() - u.x(), o.y() - u.y()) < u.alcance + 60) {
          perto = true;
          break;
        }
      }
      if (!perto) {
        u.buscaCd -= dt;
        if (u.buscaCd <= 0) {
          u.buscaCd = 900;
          procurarTrabalho(u);
        }
        if (u.frenteId() >= 0) { stepVillager(u, dt); return; }
      }
    }
    if (u.passo() == 0) { stepStructure(u, dt); return; }

    if (u.alvoId >= 0) {
      Unidade tgt = porId(u.alvoId);
      if (tgt == null || !tgt.viva()) { u.alvoId = -1; return; }
      double d = Caminho.hypot(tgt.x() - u.x(), tgt.y() - u.y());
      // Relógio de quem tem alvo e não acerta: zera a cada golpe em GENTE,
      // não a cada lasca tirada da cerca.
      u.semAcertar += dt;
      boolean mesmoLado = caminho.dentro(u.x(), u.y()) == caminho.dentro(tgt.x(), tgt.y());
      // A paliçada corta só a arma de mão; arco e fuzil atiram por cima.
      boolean deMao = u.alcance <= Constantes.CORPO_A_CORPO;
      boolean barrado = !mesmoLado && deMao;
      boolean atiraAgora = d <= u.alcance && !barrado;

      if (!atiraAgora) {
        // Encostar na cerca para atirar por cima, em vez de pedir caminho
        // até o outro lado (que não existe com o portão fechado).
        double[] alvoMov = (!mesmoLado && !deMao) ? pontoDeTiro(u, tgt)
                                                  : new double[] {tgt.x(), tgt.y()};
        boolean andou = mover(u, alvoMov[0], alvoMov[1], dt, decorridoMs);
        // Sem caminho, ou travado: o ATACANTE de fora derruba o trecho.
        boolean travado = u.semAcertar > Constantes.SEM_ACERTAR;
        if ((!andou || travado) && u.lado() == Lado.KAINGANG && !caminho.dentro(u.x(), u.y())) {
          Terreno.Trecho seg = trechoParaDerrubar(u);
          if (seg != null) {
            boolean junto = Math.abs(u.x() - seg.x) < 90
                && u.y() > seg.y0 - 40 && u.y() < seg.y1 + 40;
            if (!junto && travado) {
              mover(u, seg.x + (u.x() < seg.x ? -36 : 36),
                  prender(u.y(), seg.y0 + 10, seg.y1 - 10), dt, decorridoMs);
              return;
            }
            u.cd -= dt;
            if (u.cd <= 0) {
              double fator = deMao ? Constantes.DANO_MURALHA_MAO : Constantes.DANO_MURALHA_ARCO;
              seg.hp = Math.max(0, seg.hp - u.atk * fator);
              ultimoCombate = decorridoMs;
              u.cd = u.recarga;
              if (seg.hp <= 0) { seg.breached = true; escolherTrechoAlvo(); }
            }
          }
        }
      } else {
        u.cd -= dt;
        if (u.cd <= 0) {
          golpear(u, tgt);
          u.semAcertar = 0;
        }
      }
      return;
    }

    if (u.temDestino()) {
      double dFinal = Caminho.hypot(u.destX - u.x(), u.destY - u.y());
      // Chegou: volta à guarda, agora neste posto. 8, e não 3: com o espaço
      // pessoal empurrando, um ponto de 3 px podia nunca ser alcançado.
      if (dFinal < 8) { u.semDestino(); u.ordenado = false; return; }
      mover(u, u.destX, u.destY, dt, decorridoMs);
      return;
    }

    // Em espera ninguém engaja sozinho — mas responder ao tiro não é avançar.
    if (u.emEspera) {
      if (u.agressorId >= 0 && decorridoMs - u.agredidoEm < Constantes.REACAO_TEMPO) {
        Unidade ag = porId(u.agressorId);
        if (ag != null && ag.viva() && !ag.escondida
            && Caminho.hypot(ag.x() - u.x(), ag.y() - u.y()) <= u.alcance) {
          u.alvoId = ag.id();
        }
      }
      return;
    }

    // Sem ordem: engaja o inimigo visível mais próximo que alcança sem
    // abandonar o posto. Civil não é alvo.
    Unidade maisPerto = null;
    double melhor = Double.POSITIVE_INFINITY;
    for (Unidade o : unidades) {
      if (o.lado() == u.lado() || !o.viva() || o.escondida) continue;
      if (civil(o)) continue;
      double d = Caminho.hypot(o.x() - u.x(), o.y() - u.y());
      if (d >= melhor) continue;
      if (foraDaGuarda(u, o.x(), o.y(), u.alcance)) continue;
      melhor = d;
      maisPerto = o;
    }
    if (maisPerto != null) { u.alvoId = maisPerto.id(); u.ordenado = false; u.semAcertar = 0; }
  }

  /**
   * O moveToward do jogo COMEÇA pela guarda: ponto fora do que a unidade
   * guarda, ela não vai — devolve "não andei", e é isso que faz a guarnição
   * parar na muralha. O Caminho não sabe de posto; a pergunta fica aqui.
   * Achado pelo espelho do combate: um dragão do pátio, com o portão
   * aberto e alvo do lado de fora, ficava parado no jogo e saía no núcleo.
   */
  private boolean mover(Unidade u, double x, double y, double dt, double el) {
    if (foraDaGuarda(u, x, y, 0)) return false;
    return caminho.moveToward(u, x, y, dt, el);
  }

  private static boolean civil(Unidade o) {
    return o.tipo() == Tipo.ALDEIA_MULHER || o.tipo() == Tipo.ALDEIA_CRIANCA;
  }

  private Unidade porId(int id) {
    for (Unidade o : unidades) if (o.id() == id) return o;
    return null;
  }

  /**
   * Um golpe que acerta: dano com a redução do terreno e da cerca; quem
   * apanha guarda quem bateu (é o que deixa responder ao arqueiro de fora)
   * e, se estava livre, marca-o como alvo.
   */
  private void golpear(Unidade u, Unidade tgt) {
    double bonus = reducaoDeDano(u, tgt);
    boolean morreu = tgt.ferir(u.atk * (1 - bonus));
    ultimoCombate = decorridoMs;
    u.cd = u.recarga;
    if (u.tipo() == Tipo.CANHAO) u.tiros = Math.max(0, u.tiros - 1);
    if (!morreu) {
      tgt.agressorId = u.id();
      tgt.agredidoEm = decorridoMs;
      if (tgt.alvoId < 0) { tgt.alvoId = u.id(); tgt.semDestino(); }
    } else {
      tgt.alvoId = -1;
      tgt.semDestino();
    }
  }

  /** Torre e canhão: não andam; atiram no mais próximo ao alcance. */
  private void stepStructure(Unidade u, double dt) {
    // Canhão sem munição não atira: a peça fica de pé, o que acaba é a pólvora.
    if (u.tipo() == Tipo.CANHAO && u.tiros <= 0) return;
    Unidade tgt = null;
    double melhor = Double.POSITIVE_INFINITY;
    for (Unidade o : unidades) {
      if (o.lado() == u.lado() || !o.viva() || o.escondida) continue;
      if (civil(o)) continue;
      double d = Caminho.hypot(o.x() - u.x(), o.y() - u.y());
      if (d <= u.alcance && d < melhor) { melhor = d; tgt = o; }
    }
    if (tgt == null) return;
    u.cd -= dt;
    if (u.cd <= 0) golpear(u, tgt);
  }

  /**
   * O tanto que um golpe perde: o bônus do terreno para quem defende, mais
   * a cobertura da cerca para quem está atrás dela levando tiro de fora.
   */
  double reducaoDeDano(Unidade atacante, Unidade alvo) {
    double r = alvo.lado() == Lado.COLONIAL ? config.terreno().bonusDefesa() : 0;
    boolean alvoDentro = caminho.dentro(alvo.x(), alvo.y());
    boolean atacanteDentro = caminho.dentro(atacante.x(), atacante.y());
    if (alvoDentro && !atacanteDentro) r += Constantes.COBERTURA_PALICADA;
    return Math.min(0.8, r);
  }

  /**
   * O ponto fora da guarda? Guarda infinita (atacante, quem trabalha) ou
   * ordem nunca seguram. Alvo dentro do fortim, para quem está dentro,
   * nunca está fora: rompido o perímetro, a guarnição converge. E quem
   * apanhou estica o posto para responder a quem atirou — só a ele.
   */
  boolean foraDaGuarda(Unidade u, double x, double y, double folga) {
    if (u.ordenado || u.guarda == Double.POSITIVE_INFINITY) return false;
    if (caminho.dentro(x, y) && caminho.dentro(u.x(), u.y())) return false;
    if (u.agressorId >= 0 && decorridoMs - u.agredidoEm < Constantes.REACAO_TEMPO) {
      Unidade ag = porId(u.agressorId);
      if (ag != null && ag.viva() && Caminho.hypot(ag.x() - x, ag.y() - y) < 26) {
        return Caminho.hypot(x - u.postoX, y - u.postoY)
            > u.guarda + folga + Constantes.REACAO_EXTRA;
      }
    }
    return Caminho.hypot(x - u.postoX, y - u.postoY) > u.guarda + folga;
  }

  /** Até onde encostar para trazer o alvo do outro lado da cerca ao alcance. */
  private double[] pontoDeTiro(Unidade u, Unidade tgt) {
    Terreno t = caminho.terreno();
    double m = 12;
    double dx = tgt.x() - u.x(), dy = tgt.y() - u.y();
    double d = Caminho.hypot(dx, dy);
    if (d == 0) d = 1;
    double avanco = Math.max(0, d - u.alcance * 0.8);
    double px = u.x() + (dx / d) * avanco, py = u.y() + (dy / d) * avanco;
    if (caminho.dentro(u.x(), u.y())) {
      px = prender(px, t.fx + m, t.fx + t.fw - m);
      py = prender(py, t.fy + m, t.fy + t.fh - m);
    } else if (caminho.dentro(px, py)) {
      // de fora para dentro: para rente à cerca, sem entrar
      double fx = Math.abs(px - t.fx) < Math.abs(px - (t.fx + t.fw)) ? t.fx - m : t.fx + t.fw + m;
      double fy = Math.abs(py - t.fy) < Math.abs(py - (t.fy + t.fh)) ? t.fy - m : t.fy + t.fh + m;
      if (Math.abs(px - fx) < Math.abs(py - fy)) px = fx; else py = fy;
    }
    return new double[] {px, py};
  }

  /** O trecho escolhido, se está perto em Y; senão o mais perto que está de pé. */
  private Terreno.Trecho trechoParaDerrubar(Unidade u) {
    Terreno.Trecho alvo = trechoAlvo;
    if (alvo != null && !alvo.breached && Math.abs(u.y() - alvo.yMid) < 150) return alvo;
    Terreno.Trecho seg = null;
    double melhor = Double.POSITIVE_INFINITY;
    for (Terreno.Trecho s2 : caminho.terreno().muralha) {
      if (s2.breached) continue;
      double d2 = Math.abs(u.y() - s2.yMid);
      if (d2 < melhor) { melhor = d2; seg = s2; }
    }
    return seg;
  }

  private Terreno.Trecho trechoAlvo;
  private double ultimoCombate;

  public double ultimoCombate() { return ultimoCombate; }

  // ==================================================================
  // PADRE, PAJÉ E A ALDEIA — stepPadre, stepPaje, tratarFerido, stepCivil
  // ==================================================================

  /** CATEQUESE do jogo: alcance da conversa, quanto dura, descanso depois. */
  static final double CATEQUESE_ALCANCE = 34, CATEQUESE_TEMPO = 5200, CATEQUESE_DESCANSO = 9000;
  /** CURA do jogo: alcance, tempo, descanso e quanto da vida máxima volta. */
  static final double CURA_ALCANCE = 30, CURA_TEMPO = 4200, CURA_DESCANSO = 5200, CURA_QUANTO = 0.45;

  private int convertidos;
  private int proxFrenteId;

  public int convertidos() { return convertidos; }

  /** Os civis passeiam em volta de onde vivem — sorteando, como no jogo. */
  private void stepCivil(Unidade u, double dt) {
    u.vagarCd -= dt;
    if (u.vagarCd <= 0) {
      u.vagarCd = 2600 + aleatorio.getAsDouble() * 3400;
      double bx = Double.isNaN(u.perambulaX) ? u.x() : u.perambulaX;
      double by = Double.isNaN(u.perambulaX) ? u.y() : u.perambulaY;
      double ang = aleatorio.getAsDouble() * Math.PI * 2;
      double r = 18 + aleatorio.getAsDouble() * 46;
      u.destX = bx + Trig.cos(ang) * r;
      u.destY = by + Trig.sin(ang) * r * 0.6;
    }
    if (u.temDestino()) {
      if (Caminho.hypot(u.destX - u.x(), u.destY - u.y()) < 4) { u.semDestino(); return; }
      mover(u, u.destX, u.destY, dt, decorridoMs);
    }
  }

  /** O capelão: trata, se mandado; aborda quem lhe mandaram; anda. */
  private void stepPadre(Unidade u, double dt) {
    if (u.descanso > 0) u.descanso -= dt;
    if (u.curarId >= 0 && tratarFerido(u, dt)) return;
    Unidade alvo = u.converterId >= 0 ? porId(u.converterId) : null;
    if (alvo != null && !alvo.viva()) alvo = null;
    if (alvo != null) {
      double d = Caminho.hypot(alvo.x() - u.x(), alvo.y() - u.y());
      if (d > CATEQUESE_ALCANCE) {
        u.tentativa = 0;
        if (!mover(u, alvo.x(), alvo.y(), dt, decorridoMs)) u.converterId = -1;   // sem caminho
        return;
      }
      u.tentativa += dt;
      if (u.tentativa >= CATEQUESE_TEMPO) {
        u.tentativa = 0;
        u.converterId = -1;
        u.descanso = CATEQUESE_DESCANSO;
        double chance = 0.2 + (config.heranca().autoridade() / 100) * 0.55;   // a autoridade da herança
        if (aleatorio.getAsDouble() < chance) converter(alvo);
      }
      return;
    }
    if (u.temDestino()) {
      if (Caminho.hypot(u.destX - u.x(), u.destY - u.y()) < 9) { u.semDestino(); return; }
      mover(u, u.destX, u.destY, dt, decorridoMs);
    }
  }

  /** O pajé: trata quem está de pé — não volta ninguém da morte. */
  private void stepPaje(Unidade u, double dt) {
    if (u.descanso > 0) u.descanso -= dt;
    if (tratarFerido(u, dt)) return;
    if (u.temDestino()) {
      if (Caminho.hypot(u.destX - u.x(), u.destY - u.y()) < 9) { u.semDestino(); return; }
      mover(u, u.destX, u.destY, dt, decorridoMs);
    }
  }

  /** Um tratamento, pelas regras da CURA. True: o passo do tratador acaba aqui. */
  private boolean tratarFerido(Unidade u, double dt) {
    Unidade alvo = u.curarId >= 0 ? porId(u.curarId) : null;
    if (alvo == null || !alvo.viva()) return false;
    if (alvo.vida() >= alvo.vidaMaxima()) { u.curarId = -1; u.tentativa = 0; return true; }
    double d = Caminho.hypot(alvo.x() - u.x(), alvo.y() - u.y());
    if (d > CURA_ALCANCE) {
      u.tentativa = 0;
      if (!mover(u, alvo.x(), alvo.y(), dt, decorridoMs)) u.curarId = -1;   // sem caminho
      return true;
    }
    alvo.semDestino();
    u.tentativa += dt;
    if (u.tentativa >= CURA_TEMPO) {
      u.tentativa = 0;
      u.curarId = -1;
      u.descanso = CURA_DESCANSO;
      alvo.definirVida(Math.min(alvo.vidaMaxima(), alvo.vida() + alvo.vidaMaxima() * CURA_QUANTO));
    }
    return true;
  }

  private void converter(Unidade alvo) {
    alvo.converterEmTrabalhador();
    convertidos++;
  }

  private boolean padreVemFalar(Unidade u) {
    for (Unidade p : unidades) {
      if (p.tipo() == Tipo.PADRE && p.viva() && p.converterId == u.id()) {
        return Caminho.hypot(p.x() - u.x(), p.y() - u.y()) < 120;
      }
    }
    return false;
  }

  private boolean pajeTratando(Unidade u) {
    for (Unidade p : unidades) {
      if ((p.tipo() == Tipo.PAJE || p.tipo() == Tipo.PADRE) && p.viva() && p.curarId == u.id()) {
        return Caminho.hypot(p.x() - u.x(), p.y() - u.y()) < 90;
      }
    }
    return false;
  }

  /** Gente do lado de quem trata, viva e ferida — prédio, torre e canhão não. */
  public boolean podeSerCurado(Unidade u, Unidade tratador) {
    return u != null && u.viva() && u.lado() == tratador.lado() && u.vida() < u.vidaMaxima()
        && u.tipo() != Tipo.TORRE && u.tipo() != Tipo.CANHAO && !u.tipo().ehPredio();
  }

  /** Gente da aldeia que trabalha — civil, nunca. */
  public boolean podeSerCatequizado(Unidade u) {
    return u != null && u.viva() && u.lado() == Lado.KAINGANG && u.daAldeia() && !civil(u);
  }

  // ------------------------------------------------- ordens do jogador

  /** Manda tratar: pegar o doente cancela a conversa. Como o clique do jogo. */
  public boolean mandarCurar(Unidade tratador, Unidade alvo) {
    if (tratador == null || alvo == null || !podeSerCurado(alvo, tratador)
        || tratador.descanso > 0) return false;
    tratador.curarId = alvo.id();
    tratador.tentativa = 0;
    tratador.semDestino();
    tratador.ordenado = true;
    tratador.converterId = -1;
    return true;
  }

  /** Manda o capelão abordar alguém da aldeia. */
  public boolean mandarCatequese(Unidade padre, Unidade alvo) {
    if (padre == null || !podeSerCatequizado(alvo) || padre.descanso > 0) return false;
    padre.converterId = alvo.id();
    padre.tentativa = 0;
    padre.semDestino();
    padre.ordenado = true;
    return true;
  }

  /**
   * ATACAR: quem combate, entre os selecionados, marca o inimigo clicado.
   * Quem não combate ignora — como o clique do jogo.
   */
  public void mandarAtacar(List<Unidade> sel, Unidade alvo) {
    if (alvo == null || civil(alvo)) return;
    for (Unidade u : sel) {
      if (naoCombate(u.tipo())) continue;
      u.alvoId = alvo.id();
      u.semDestino();
      u.largarFrente();
      u.ordenado = true;
    }
  }

  /** COLHER: quem coleta, entre os selecionados, vai à frente clicada. */
  public void mandarColher(List<Unidade> sel, Frente f) {
    if (f == null || f.acabou()) return;
    for (Unidade u : sel) {
      if (!u.coleta()) continue;
      u.mandarPara(f.id());
      u.zerarCarga();
      u.semDestino();
      u.alvoId = -1;
      u.ordenado = true;
    }
  }

  /**
   * IR: a ordem de movimento, que vira o novo posto — e é o que tira a
   * guarnição da muralha quando o jogador quer.
   */
  public void mandarIr(Unidade u, double x, double y) {
    u.destX = x;
    u.destY = y;
    u.alvoId = -1;
    u.largarFrente();
    u.ordenado = true;
    u.postoX = x;
    u.postoY = y;
  }

  // ------------------------------------------------ obras do jogador

  private boolean segundaTorre, quartelPronto;
  private int ocasNovas;
  private final boolean[] ocaUsada = new boolean[Constantes.MAX_OCAS_NOVAS];

  public boolean segundaTorre() { return segundaTorre; }
  public boolean quartelPronto() { return quartelPronto; }
  public int ocasNovas() { return ocasNovas; }

  /** A forja: dragão colonial com as espadas da ferraria (ver Config.espadas). */
  private void forjar(Unidade u) {
    if (config.espadas() && u.tipo() == Tipo.DRAGAO && u.lado() == Lado.COLONIAL) {
      u.atk = Math.round(u.tipo().ataque() * Constantes.BONUS_ESPADAS);
    }
  }

  private int proximoIdDeUnidade() {
    int maior = 0;
    for (Unidade o : unidades) maior = Math.max(maior, o.id());
    return maior + 1;
  }

  /** O fazerPredio do jogo: prédio com a fila vazia e guarda infinita. */
  private Unidade fazerPredio(Lado lado, Tipo tipo, double x, double y) {
    Unidade u = new Unidade(proximoIdDeUnidade(), lado, tipo, x, y);
    return u;
  }

  /**
   * A SEGUNDA TORRE, no canto sul da face do portão. Sobe inteira no
   * clique, ocupa chão, e muda para onde o assalto vai (escolherTrechoAlvo).
   */
  public boolean construirTorre() {
    Despensa d = despensas.get(Lado.COLONIAL);
    if (segundaTorre || d.madeira() < Constantes.CUSTO_TORRE) return false;
    d.definir(d.alimento(), d.madeira() - Constantes.CUSTO_TORRE);
    segundaTorre = true;
    Terreno.Ponto p = caminho.terreno().ponto("torre2");
    unidades.add(new Unidade(proximoIdDeUnidade(), Lado.COLONIAL, Tipo.TORRE, p.x(), p.y()));
    caminho.terreno().acrescentar(new Terreno.Obstaculo(90002, "estrutura", p.x(), p.y(), 16));
    escolherTrechoAlvo();
    return true;
  }

  /** O QUARTEL, no ponto reservado do pátio: dele sai tropa paga. */
  public boolean construirQuartel() {
    Despensa d = despensas.get(Lado.COLONIAL);
    if (quartelPronto || d.madeira() < Constantes.CUSTO_QUARTEL) return false;
    d.definir(d.alimento(), d.madeira() - Constantes.CUSTO_QUARTEL);
    quartelPronto = true;
    Terreno.Ponto p = caminho.terreno().ponto("quartel");
    unidades.add(fazerPredio(Lado.COLONIAL, Tipo.QUARTEL, p.x(), p.y()));
    caminho.terreno().acrescentar(new Terreno.Obstaculo(90007, "estrutura", p.x(), p.y(), 28));
    return true;
  }

  /** OCA NOVA, no primeiro lugar livre em volta da aldeia: ela forma gente. */
  public boolean construirOca() {
    Despensa d = despensas.get(Lado.KAINGANG);
    if (d.madeira() < Constantes.CUSTO_OCA) return false;
    int i = 0;
    while (i < ocaUsada.length && ocaUsada[i]) i++;
    if (i == ocaUsada.length) return false;
    Terreno.Ponto spot = caminho.terreno().ponto("oca" + i);
    double[] p = pontoLivre(spot.x(), spot.y());
    d.definir(d.alimento(), d.madeira() - Constantes.CUSTO_OCA);
    ocaUsada[i] = true;
    Unidade oca = fazerPredio(Lado.KAINGANG, Tipo.OCA, p[0], p[1]);
    oca.variante = ++ocasNovas;
    unidades.add(oca);
    caminho.terreno().acrescentar(new Terreno.Obstaculo(94000 + ocasNovas, "estrutura", p[0], p[1], 22));
    return true;
  }

  /** A torre mais batida que ainda está de pé, se houver alguma ferida. */
  public Unidade torreMaisBatida() {
    Unidade pior = null;
    double piorPct = 1;
    for (Unidade u : unidades) {
      if (u.tipo() != Tipo.TORRE || !u.viva()) continue;
      double pct = u.vida() / u.vidaMaxima();
      if (pct < piorPct - 0.001) { piorPct = pct; pior = u; }
    }
    return pior;
  }

  /** CONSERTA A TORRE: apaga o fogo e refaz metade dos esteios. */
  public boolean consertarTorre() {
    Despensa d = despensas.get(Lado.COLONIAL);
    Unidade t2 = torreMaisBatida();
    if (t2 == null || d.madeira() < Constantes.CUSTO_CONSERTO_TORRE) return false;
    d.definir(d.alimento(), d.madeira() - Constantes.CUSTO_CONSERTO_TORRE);
    t2.definirVida(Math.min(t2.vidaMaxima(), t2.vida() + t2.vidaMaxima() * 0.5));
    return true;
  }

  /** CONSERTA A MURALHA: o trecho pior (brecha primeiro) volta de pé, com metade a mais. */
  public boolean consertarMuralha() {
    Despensa d = despensas.get(Lado.COLONIAL);
    if (d.madeira() < Constantes.CUSTO_MURALHA) return false;
    Terreno.Trecho pior = null;
    double piorPct = 2;
    for (Terreno.Trecho seg : caminho.terreno().muralha) {
      double pct = seg.breached ? -1 : seg.hp / seg.maxHp;
      if (pct < piorPct) { piorPct = pct; pior = seg; }
    }
    if (pior == null || piorPct >= 1) return false;
    d.definir(d.alimento(), d.madeira() - Constantes.CUSTO_MURALHA);
    pior.breached = false;
    pior.hp = Math.min(pior.maxHp, pior.hp + pior.maxHp * 0.5);
    return true;
  }

  /** POSTURA: 'espera' só ataca por ordem; quem passa a esperar larga o alvo. */
  public int mudarPostura(List<Unidade> sel, boolean espera) {
    int n = 0;
    for (Unidade u : sel) {
      if (!u.viva() || u.lado() != config.lado() || u.atk <= 0 || u.passo() <= 0) continue;
      u.emEspera = espera;
      if (espera) u.alvoId = -1;
      n++;
    }
    return n;
  }

  // ------------------------------------------------ fauna e o cenário

  /** Um lobo-guará do campo: anda de lado a lado, e caçado vira frente. */
  public static final class Lobo {
    double x, y, dir;
    final double vel, fase;

    Lobo(double x, double y, double dir, double vel, double fase) {
      this.x = x; this.y = y; this.dir = dir; this.vel = vel; this.fase = fase;
    }

    public double x() { return x; }
    public double y() { return y; }
    public double dir() { return dir; }
    public double fase() { return fase; }
  }

  /** Os três lobos do jogo, onde ele os põe. */
  private final List<Lobo> lobos = new ArrayList<>(List.of(
      new Lobo(Constantes.WORLD_W * 0.34, Constantes.WORLD_H * 0.16, 1, 0.021, 0),
      new Lobo(Constantes.WORLD_W * 0.58, Constantes.WORLD_H * 0.84, -1, 0.017, 1.4),
      new Lobo(Constantes.WORLD_W * 0.20, Constantes.WORLD_H * 0.62, 1, 0.024, 2.7)));

  public List<Lobo> lobos() { return List.copyOf(lobos); }

  /** Os ids do cenário que já foram derrubados — a tela deixa de desenhá-los. */
  private final List<Terreno.Obstaculo> derrubados = new ArrayList<>();

  public List<Terreno.Obstaculo> derrubados() { return List.copyOf(derrubados); }

  /** O lobo anda; na água ou na cerca, dá meia-volta; na borda do mundo, reaparece do outro lado. */
  private void moverLobos(double dt) {
    for (Lobo l : lobos) {
      double nx = l.x + l.dir * l.vel * dt;
      if (caminho.naAgua(nx, l.y, 6)) { l.dir = -l.dir; continue; }
      if (caminho.dentro(nx, l.y)) { l.dir = -l.dir; continue; }
      l.x = nx;
      if (l.x > Constantes.WORLD_W - 40) l.x = 40;
      if (l.x < 40) l.x = Constantes.WORLD_W - 40;
    }
  }

  private boolean maisPertoDaAldeia(double x, double y) {
    Terreno t = caminho.terreno();
    if (!t.pontos.containsKey("aldeia")) return false;
    Terreno.Ponto a = t.ponto("aldeia"), p = t.ponto("paiol");
    return Caminho.hypot(x - a.x(), y - a.y()) < Caminho.hypot(x - p.x(), y - p.y());
  }

  /** Quem coleta, entre os selecionados, vai à frente — a parte comum dos cliques. */
  private static void mandarColetores(List<Unidade> coletores, Frente f) {
    for (Unidade u : coletores) {
      u.mandarPara(f.id());
      u.zerarCarga();
      u.semDestino();
      u.alvoId = -1;
      u.ordenado = true;
    }
  }

  /** CAÇAR O LOBO: ele sai do campo e vira uma frente de caça onde estava. */
  public Frente cacarLobo(Lobo lobo, List<Unidade> sel) {
    List<Unidade> coletores = sel.stream()
        .filter(u -> u.coleta() && u.lado() == config.lado() && u.viva()).toList();
    if (!lobos.contains(lobo) || coletores.isEmpty()) return null;
    lobos.remove(lobo);
    Frente f = new Frente(proxFrenteId++, Trabalho.porChaveJs("caca"), lobo.x, lobo.y,
        Constantes.LOBO_RENDE, maisPertoDaAldeia(lobo.x, lobo.y));
    f.variante = proxFrenteId % 6;
    frentes.add(f);
    mandarColetores(coletores, f);
    return f;
  }

  /** A margem mais perto do ponto de água, do lado de quem pesca. */
  private double[] margemMaisProxima(double px, double py, Unidade u) {
    double dx = u.x() - px, dy = u.y() - py, d = Caminho.hypot(dx, dy);
    if (d == 0) d = 1;
    double ux = dx / d, uy = dy / d;
    for (int passo = 0; passo <= 300; passo += 8) {
      double x = px + ux * passo, y = py + uy * passo;
      if (caminho.naAgua(x, y, 10)) continue;
      double[] livre = pontoLivre(x, y);
      if (!caminho.naAgua(livre[0], livre[1], 6)) return livre;
    }
    return null;
  }

  /**
   * PESCAR: clique na água. Reaproveita um pesqueiro que ainda renda a
   * menos de 150 do clique; senão abre um na margem, do lado de quem foi.
   */
  public boolean pescarEm(double px, double py, List<Unidade> sel) {
    if (!caminho.naAgua(px, py, 0)) return false;
    List<Unidade> coletores = sel.stream()
        .filter(u -> u.coleta() && u.lado() == config.lado() && u.viva()).toList();
    if (coletores.isEmpty()) return false;
    Frente no = null;
    double melhor = 150;
    for (Frente f : frentes) {
      if (f.tipo() != Trabalho.porChaveJs("pesca") || f.acabou()) continue;
      double d = Caminho.hypot(f.x() - px, f.y() - py);
      if (d < melhor) { melhor = d; no = f; }
    }
    if (no == null) {
      double[] m = margemMaisProxima(px, py, coletores.get(0));
      if (m == null) return false;
      no = new Frente(proxFrenteId++, Trabalho.porChaveJs("pesca"), m[0], m[1],
          Constantes.PESCA_NOVA, maisPertoDaAldeia(m[0], m[1]));
      no.variante = proxFrenteId % 3;
      frentes.add(no);
    }
    mandarColetores(coletores, no);
    return true;
  }

  /** COLHEITA do jogo: o que cada árvore do cenário vira, e quanto rende. */
  private record Colheita(String frente, double quanto) {
  }

  private static Colheita colheita(String tipo, String modo) {
    return switch (tipo) {
      case "araucaria" -> "pinhao".equals(modo) ? new Colheita("pinhao", 150) : new Colheita("madeira", 260);
      case "pinheiro" -> new Colheita("madeira", 200);
      case "frutifera" -> new Colheita("fruta", 150);
      default -> null;
    };
  }

  /**
   * A ÁRVORE DO CENÁRIO VIRA FRENTE. Para lenha, ela cai — sai do cenário e
   * do caminho; para pinhão, fica de pé e a frente guarda de que árvore é.
   */
  public Frente promoverCenario(Terreno.Obstaculo o, String modo) {
    Colheita c = colheita(o.tipo(), modo);
    if (c == null || !caminho.terreno().obstaculos().contains(o)) return null;
    boolean derruba = !c.frente().equals("pinhao");
    if (derruba) {
      caminho.terreno().remover(o);
      derrubados.add(o);
    }
    Frente f = new Frente(proxFrenteId++, Trabalho.porChaveJs(c.frente()), o.x(), o.y(), c.quanto(), false);
    f.deCenario = derruba ? -1 : o.id();
    frentes.add(f);
    return f;
  }

  /** Clicar numa árvore do cenário com coletores: promove pelo modo do primeiro e manda todos. */
  public Frente colherArvore(Terreno.Obstaculo o, List<Unidade> sel) {
    List<Unidade> coletores = sel.stream().filter(Unidade::coleta).toList();
    if (coletores.isEmpty()) return null;
    Frente f = promoverCenario(o, coletores.get(0).modoArvore);
    if (f != null) mandarColetores(coletores, f);
    return f;
  }

  /** O modo de árvore dos coletores selecionados: colher pinhão ou derrubar para lenha. */
  public int marcarModoArvore(List<Unidade> sel, String modo) {
    int n = 0;
    for (Unidade u : sel) {
      if (!u.viva() || !u.coleta() || u.lado() != config.lado()) continue;
      u.modoArvore = modo;
      n++;
    }
    return n;
  }

  /**
   * Manda plantar uma roça: o trabalhador mais perto vai, gasta o tempo de
   * plantar e deixa a roça, que ainda leva para dar espiga.
   */
  public boolean mandarPlantar(List<Unidade> livres, double px, double py) {
    if (livres.isEmpty()) return false;
    Despensa d = despensas.get(Lado.COLONIAL);
    if (d.sementes() < Constantes.CUSTO_SEMENTE) return false;
    double x = prender(px, 40, Constantes.WORLD_W - 40);
    double y = prender(py, 40, Constantes.WORLD_H - 40);
    if (caminho.bloqueadoSalvo(x, y, Constantes.ROCA_RAIO * 0.5, null) != null) return false;
    Unidade quem = livres.get(0);
    double melhor = Double.POSITIVE_INFINITY;
    for (Unidade u : livres) {
      double dd = Caminho.hypot(u.x() - x, u.y() - y);
      if (dd < melhor) { melhor = dd; quem = u; }
    }
    d.gastarSemente();
    quem.plantarX = x;
    quem.plantarY = y;
    quem.plantarCd = Constantes.ROCA_PLANTAR;
    quem.largarFrente();
    quem.descarregar();
    quem.semDestino();
    quem.alvoId = -1;
    return true;
  }

  /**
   * O stepVillager do jogo: entregar, colher, ir à frente, esperar ou
   * procurar. Ficam de fora, por enquanto, as três coisas que dependem de
   * fatias que o núcleo ainda não tem: plantar (ordem do jogador ou da IA),
   * ir a um ponto mandado, e parar porque o padre veio conversar ou o pajé
   * está tratando.
   */
  private void stepVillager(Unidade u, double dt) {
    Terreno t = caminho.terreno();
    // ABORDADO PELO CAPELÃO, ou sendo tratado pelo pajé: para de andar.
    // Sem isso o padre (0,040) nunca alcançava quem trabalha (0,077).
    if (padreVemFalar(u)) return;
    if (pajeTratando(u)) return;

    // Plantar tem prioridade: é ordem explícita do jogador.
    if (!Double.isNaN(u.plantarX)) {
      double d = Caminho.hypot(u.plantarX - u.x(), u.plantarY - u.y());
      if (d > 16) {
        if (!mover(u, u.plantarX, u.plantarY, dt, decorridoMs)) {
          u.plantarX = Double.NaN; u.plantarY = Double.NaN;
          procurarTrabalho(u);
        }
        return;
      }
      u.plantarCd -= dt;
      if (u.plantarCd <= 0) {
        Frente roca = new Frente(proxFrenteId++, Trabalho.PLANTIO, u.plantarX, u.plantarY,
            Constantes.ROCA_RENDE, false);
        roca.semear(Constantes.ROCA_CRESCE);
        frentes.add(roca);
        u.plantarX = Double.NaN; u.plantarY = Double.NaN;
        procurarTrabalho(u);
      }
      return;
    }

    if (u.carga() > 0) {
      double[] drop = pontoDeEntrega(u.lado());
      // sem passagem até a despensa (portão fechado, ele do lado de fora):
      // espera junto ao portão, e a carga não se perde
      if (!alcancavel(u, drop[0], drop[1])) {
        double foraX = t.portaoX - 46, foraY = t.portaoY;
        if (Caminho.hypot(foraX - u.x(), foraY - u.y()) > 24) {
          mover(u, foraX, foraY, dt, decorridoMs);
        }
        return;
      }
      double d = Caminho.hypot(drop[0] - u.x(), drop[1] - u.y());
      // a entrega acontece na porta: o paiol ocupa chão e a colisão empurra
      if (d < Geometria.RAIO_ENTREGA) {
        Despensa desp = despensas.get(u.lado());
        if (u.cargaTipo() == Despensa.Rendimento.MADEIRA) desp.guardarMadeira(u.carga());
        else desp.guardarAlimento(u.carga());
        colhido.merge(u.lado(), u.carga(), Double::sum);
        u.descarregar();
        Frente f = frente(u.frenteId());
        if (f == null || f.acabou()) { u.largarFrente(); procurarTrabalho(u); }
        return;
      }
      mover(u, drop[0], drop[1], dt, decorridoMs);
      return;
    }
    if (u.frenteId() >= 0) {
      Frente f = frente(u.frenteId());
      if (f == null || f.acabou()) { u.largarFrente(); procurarTrabalho(u); return; }
      Trabalho tr = f.tipo();
      double d = Caminho.hypot(f.x() - u.x(), f.y() - u.y());
      if (d < tr.alcance()) {
        if (f.verde()) return;   // roça ainda verde: espera amadurecer
        u.gatherCd -= dt;
        if (u.gatherCd <= 0) {
          double take = f.tirar(tr.porViagem());
          u.carregar(take, tr.rende());
          u.gatherCd = tr.tempoMs();
        }
        return;
      }
      mover(u, f.x(), f.y(), dt, decorridoMs);
      return;
    }
    // mandado a um ponto: vai, e ao chegar fica
    if (u.temDestino()) {
      double dFinal = Caminho.hypot(u.destX - u.x(), u.destY - u.y());
      if (dFinal < 8) { u.semDestino(); return; }
      mover(u, u.destX, u.destY, dt, decorridoMs);
      return;
    }
    // o trabalhador do JOGADOR não procura serviço sozinho: espera ordem
    // junto ao portão, por dentro
    if (u.lado() == Lado.COLONIAL && config.lado() == Lado.COLONIAL) {
      double ex = t.portaoX + 70, ey = t.portaoY;
      if (Caminho.hypot(ex - u.x(), ey - u.y()) > 60) mover(u, ex, ey, dt, decorridoMs);
      return;
    }
    u.buscaCd -= dt;
    if (u.buscaCd <= 0) {
      u.buscaCd = 700;
      if (!procurarTrabalho(u) && caminho.dentro(u.x(), u.y())) {
        double ex = t.portaoX + 60, ey = t.portaoY;
        if (Caminho.hypot(ex - u.x(), ey - u.y()) > 46) mover(u, ex, ey, dt, decorridoMs);
      }
    }
  }

  /**
   * Dá para chegar lá? Do mesmo lado da paliçada, sempre; de lados
   * opostos, só com o portão aberto ou um trecho no chão. O núcleo dava
   * tudo por alcançável aos kaingang, e olhava só onde ficava a frente.
   */
  private boolean alcancavel(Unidade u, double x, double y) {
    if (caminho.dentro(u.x(), u.y()) == caminho.dentro(x, y)) return true;
    if (portaoAberto) return true;
    for (Terreno.Trecho seg : caminho.terreno().muralha) {
      if (seg.breached) return true;
    }
    return false;
  }


  /** Quanto cada lado já trouxe do mato, desde o início. */
  public double colhido(Lado lado) { return colhido.getOrDefault(lado, 0.0); }

  private final Map<Lado, Double> colhido = new EnumMap<>(Lado.class);

  // ------------------------------------------------------------------
  // encomendas
  // ------------------------------------------------------------------

  /**
   * Encomenda gente a um prédio. Paga na hora — o recurso sai da despensa
   * quando a encomenda entra, não quando fica pronta, senão daria para
   * encomendar dez com o alimento de uma.
   */
  public boolean encomendar(Unidade predio, Tipo forma) {
    if (predio == null || !predio.viva() || predio.encomenda() != null) return false;
    for (Receita r : Receita.de(predio.tipo())) {
      if (r.forma() != forma) continue;
      if (!despensas.get(predio.lado()).pagar(r.alimento(), r.madeira())) return false;
      predio.encomendar(new Unidade.Encomenda(r, r.tempoMs()));
      return true;
    }
    return false;
  }

  /** Cancela e devolve o que foi pago. */
  public void cancelarEncomenda(Unidade predio) {
    if (predio == null || predio.encomenda() == null) return;
    Receita r = predio.encomenda().receita();
    despensas.get(predio.lado()).devolver(r.alimento(), r.madeira());
    predio.limparEncomenda();
  }

  /** O primeiro prédio vivo deste tipo, se houver. */
  public Unidade predio(Lado lado, Tipo tipo) {
    for (Unidade u : unidades) {
      if (u.viva() && u.lado() == lado && u.tipo() == tipo) return u;
    }
    return null;
  }

  // ------------------------------------------------------------------
  // montagem
  // ------------------------------------------------------------------

  /**
   * O efetivo de cada tipo. A dificuldade mexe SÓ no efetivo combatente do
   * lado do jogador — é o {@code quantos()} do jogo.
   */
  /**
   * O quantos('kaingang', ...) do jogo: a base vezes a força do ataque; se
   * o jogador é o Kaingang, a dificuldade arredonda, senão fica quebrado.
   */
  private double quantosAssalto(int base) {
    double b = base * config.heranca().forcaAtaque();
    if (config.lado() != Lado.KAINGANG) return b;
    return Math.max(1, Math.round(b * config.dificuldade().fator()));
  }

  private int quantos(Lado lado, Tipo tipo, int base) {
    boolean ehJogador = lado == config.lado();
    boolean ehCombatente = tipo.entraNaBatalha() && tipo != Tipo.TORRE;
    if (!ehJogador || !ehCombatente) return base;
    return (int) Math.max(1, Math.round(base * config.dificuldade().fator()));
  }

  /**
   * QUEM NASCE ONDE — tradução do spawnUnits da cena 06, na mesma ordem de
   * ids e com os sorteios na mesma ordem de chamadas (a semente do núcleo
   * no lugar do Math.random). Conferido contra o povo exportado do jogo no
   * PovoarTest: exato onde o jogo é determinístico — a guarnição inteira,
   * os prédios, os coletores da aldeia —, e por regra onde ele sorteia —
   * a coluna do assalto e os civis da aldeia.
   *
   * <p>Substitui uma aproximação: a gente nascia em pontos de agrupamento
   * espalhados ao acaso, e a coluna do assalto tinha 12 de mãos e 23
   * arqueiros, quando o EFETIVO do jogo diz 20 e 15. O total batia (35), e
   * por isso ninguém viu; o EspelhamentoTest conferia o texto do EFETIVO no
   * JS, não o número que o núcleo usava.
   */
  private void povoar() {
    Terreno t = caminho.terreno();
    double gx = t.portaoX, gy = t.portaoY;
    double bx = t.fx, by = t.fy, bw = t.fw, bh = t.fh;
    // a herança das cenas narrativas: a firmeza (vida) e a guarda da guarnição
    double firmeza = config.heranca().firmeza();
    double guarda = config.heranca().guarda();
    boolean dividida = config.terreno().defesaDividida();

    int nTrab = quantos(Lado.COLONIAL, Tipo.TRABALHADOR, 15);
    for (double[] p : formacao(bx + bw * 0.42, by + bh * 0.62, nTrab, 26)) {
      double[] q = dentro(t, p);
      unidades.add(new Unidade(proximoId++, Lado.COLONIAL, Tipo.TRABALHADOR, q[0], q[1],
          Math.round(Tipo.TRABALHADOR.vida() * firmeza)));
    }
    for (int lado : new int[] {-1, 1}) {
      double cxC = prender(gx + 46, bx + 20, bx + bw - 20);
      double cyC = prender(gy + lado * 74, by + 20, by + bh - 20);
      Unidade uc = new Unidade(proximoId++, Lado.COLONIAL, Tipo.CANHAO, cxC, cyC);
      uc.tiros = Constantes.CANHAO_TIROS;
      unidades.add(uc);
    }
    unidades.add(new Unidade(proximoId++, Lado.COLONIAL, Tipo.TORRE, bx + 30, by + 30));
    Terreno.Ponto casa = t.ponto("casaComando");
    unidades.add(predio(Lado.COLONIAL, Tipo.CASA_COMANDO, casa.x(), casa.y()));
    boolean temAldeia = t.pontos.containsKey("aldeia");
    if (temAldeia) {
      Terreno.Ponto oca = t.ponto("ocaGrande");
      unidades.add(predio(Lado.KAINGANG, Tipo.OCA_GRANDE, oca.x(), oca.y()));
    }

    int nSold = quantos(Lado.COLONIAL, Tipo.SOLDADO, 15);
    List<double[]> pSold = formacao(gx + 78, gy, nSold, 30);
    for (int i = 0; i < pSold.size(); i++) {
      double[] q = dentro(t, pSold.get(i));
      Unidade u = new Unidade(proximoId++, Lado.COLONIAL, Tipo.SOLDADO, q[0], q[1]);
      u.chegadaMs = atrasoDe(dividida, i, nSold);
      u.guarda = guarda;
      unidades.add(u);
    }
    int nMil = quantos(Lado.COLONIAL, Tipo.MILICIANO, 6);
    int metade = (int) Math.ceil(nMil / 2.0);
    List<double[]> flancos = new ArrayList<>(formacao(gx + 54, gy - bh * 0.30, metade, 28));
    flancos.addAll(formacao(gx + 54, gy + bh * 0.30, nMil - metade, 28));
    for (int i = 0; i < flancos.size(); i++) {
      double[] q = dentro(t, flancos.get(i));
      Unidade u = new Unidade(proximoId++, Lado.COLONIAL, Tipo.MILICIANO, q[0], q[1],
          Math.round(Tipo.MILICIANO.vida() * firmeza));
      u.chegadaMs = atrasoDe(dividida, i, nMil);
      u.guarda = guarda;
      unidades.add(u);
    }
    int nDrag = quantos(Lado.COLONIAL, Tipo.DRAGAO, 14);
    List<double[]> pDrag = formacao(gx + 132, gy, nDrag, 40);
    for (int i = 0; i < pDrag.size(); i++) {
      double[] q = dentro(t, pDrag.get(i));
      Unidade u = new Unidade(proximoId++, Lado.COLONIAL, Tipo.DRAGAO, q[0], q[1]);
      u.chegadaMs = atrasoDe(dividida, i, nDrag);
      u.guarda = guarda;
      unidades.add(u);
    }
    Terreno.Ponto capela = t.ponto("capela");
    unidades.add(new Unidade(proximoId++, Lado.COLONIAL, Tipo.PADRE,
        capela.x() + 36, capela.y() + 30));
    Terreno.Ponto fogo = t.ponto("fogueiraAldeia");
    unidades.add(new Unidade(proximoId++, Lado.KAINGANG, Tipo.PAJE, fogo.x() + 48, fogo.y() + 26));

    // A COLUNA DO ASSALTO nasce sorteada a oeste do fortim, escondida
    double fcx = bx + bw / 2, fcy = by + bh / 2;
    double angle = Math.PI * 0.5 + sorte.nextDouble() * Math.PI;   // 90 a 270 graus
    double dist = 900 + sorte.nextDouble() * 700;
    double baseX = Math.min(prender(fcx + Trig.cos(angle) * dist, 150, Constantes.WORLD_W - 150),
        fcx - 700);
    double baseY = prender(fcy + Trig.sin(angle) * dist, 150, Constantes.WORLD_H - 150);
    double espalha = 34 * config.terreno().espalhaAtacante();
    // a força do ataque (atrito e confiança entre parcialidades) engrossa ou
    // afina a coluna. No jogo o quantos devolve o número QUEBRADO quando não
    // é o lado do jogador, e a formação o usa assim: o laço i < n dá
    // ceil(n) pessoas, e as linhas saem de n/cols com o n quebrado
    double nCorpo = quantosAssalto(20), nArco = quantosAssalto(15);
    List<double[]> linhaFrente = formacao(baseX, baseY - espalha * 1.6, nCorpo, espalha);
    List<double[]> linhaArco = formacao(baseX, baseY + espalha * 1.8, nArco, espalha);

    Terreno.Trecho trecho = escolherTrechoAlvo();
    double[][] pontosDeOnda = {
        {trecho != null ? trecho.x - 130 : gx - 130, trecho != null ? trecho.yMid : gy},
        {bx - 90, by - 120},
        {bx - 90, by + bh + 120}
    };
    double[] voltaIsca = {bx - 300, by + bh + 220};
    boolean atacando = config.lado() == Lado.KAINGANG;
    int n = 0;
    List<Object[]> coluna = new ArrayList<>();
    for (double[] p : linhaFrente) {
      coluna.add(new Object[] {p, Tipo.KAINGANG, false});
    }
    for (double[] p : linhaArco) {
      coluna.add(new Object[] {p, Tipo.KAINGANG_ARQUEIRO, true});
    }
    for (Object[] c : coluna) {
      double[] p = foraDeObstaculo(t, (double[]) c[0]);
      boolean arco = (boolean) c[2];
      int i = n++;
      boolean isca = !arco && (i % 5 == 4);
      int onda = isca ? 0 : (i % 3);
      Unidade u = new Unidade(proximoId++, Lado.KAINGANG, (Tipo) c[1], p[0], p[1]);
      u.escondida = true;
      u.avanco = atacando ? 0
          : ((isca ? 30000 : 48000 + onda * 24000) + sorte.nextDouble() * 6000) * config.heranca().atraso();
      u.guarda = atacando ? Constantes.GUARDA_FORTIM : Double.POSITIVE_INFINITY;
      assaltoPronto = Math.max(assaltoPronto, u.avanco);
      u.grupo = isca ? "isca" : ("onda" + onda);
      if (!atacando) {
        double[] destino = isca ? voltaIsca : pontosDeOnda[onda];
        double espalhaAng = i * 2.39996;   // ângulo de ouro: distribui sem alinhar
        double espalhaR = 40 + (i % 5) * 26;
        double[] para = foraDeObstaculo(t, new double[] {
            destino[0] + Trig.cos(espalhaAng) * espalhaR + (p[0] - baseX) * 0.25,
            destino[1] + Trig.sin(espalhaAng) * espalhaR * 0.7
                + (p[1] - baseY) * 0.25 + (arco ? 30 : 0)});
        u.avancarParaX = para[0];
        u.avancarParaY = para[1];
        u.marchaAte = u.avanco + Constantes.MARCHA_PRAZO;
      }
      unidades.add(u);
    }

    if (temAldeia) {
      Terreno.Ponto av = t.ponto("aldeia");
      povoarCivis(av, Tipo.ALDEIA_MULHER, Constantes.ALDEIA_MULHER, 120);
      povoarCivis(av, Tipo.ALDEIA_CRIANCA, Constantes.ALDEIA_CRIANCA, 88);
      for (int i = 0; i < Constantes.ALDEIA_COLETORES; i++) {
        double ang = ((double) i / Constantes.ALDEIA_COLETORES) * Math.PI * 2 + 1.2;
        double x = av.x() + Trig.cos(ang) * 150;
        double y = av.y() + Trig.sin(ang) * 86;
        Unidade u = new Unidade(proximoId++, Lado.KAINGANG, Tipo.KAINGANG,
            prender(x, 60, Constantes.WORLD_W - 60), prender(y, 60, Constantes.WORLD_H - 60));
        u.guarda = 420;
        u.postoX = av.x();
        u.postoY = av.y();
        u.marcarDaAldeia();
        unidades.add(u);
      }
    }
  }

  /** O instante em que a última onda do assalto parte, em ms. */
  private double assaltoPronto;

  public double assaltoPronto() { return assaltoPronto; }
  void definirAssaltoPronto(double ms) { assaltoPronto = ms; }

  private void povoarCivis(Terreno.Ponto av, Tipo tipo, int quantos, double raio) {
    for (int i = 0; i < quantos; i++) {
      double ang = ((double) i / quantos) * Math.PI * 2 + (tipo == Tipo.ALDEIA_CRIANCA ? 0.7 : 0);
      double x = av.x() + Trig.cos(ang) * raio * (0.5 + sorte.nextDouble() * 0.6);
      double y = av.y() + Trig.sin(ang) * raio * 0.55 * (0.5 + sorte.nextDouble() * 0.6);
      Unidade u = new Unidade(proximoId++, Lado.KAINGANG, tipo, x, y);
      u.perambulaX = x;
      u.perambulaY = y;
      unidades.add(u);
    }
  }

  /** fazerPredio: prédio não sai atrás de ninguém. */
  private Unidade predio(Lado lado, Tipo tipo, double x, double y) {
    Unidade u = new Unidade(proximoId++, lado, tipo, x, y);
    u.guarda = Double.POSITIVE_INFINITY;
    return u;
  }

  /** Pontos em grade quadrada centrada em (cx, cy) — a formacao() do jogo. */
  static List<double[]> formacao(double cx, double cy, double n, double passo) {
    int cols = Math.max(1, (int) Math.ceil(Math.sqrt(n)));
    List<double[]> pontos = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      int col = i % cols, row = i / cols;
      int linhas = (int) Math.ceil(n / cols);
      pontos.add(new double[] {
          cx + (col - (cols - 1) / 2.0) * passo,
          cy + (row - (linhas - 1) / 2.0) * passo});
    }
    return pontos;
  }

  private static double[] dentro(Terreno t, double[] p) {
    return new double[] {prender(p[0], t.fx + 16, t.fx + t.fw - 16),
        prender(p[1], t.fy + 16, t.fy + t.fh - 16)};
  }

  /** No terreno de dois postos, metade da tropa chega atrasada, em fila. */
  private static double atrasoDe(boolean dividida, int i, int n) {
    return (dividida && i >= n / 2) ? 1800 + (i - n / 2) * 260 : 0;
  }

  /** Empurra o ponto para fora de obstáculo, até dez vezes. */
  private double[] foraDeObstaculo(Terreno t, double[] pt) {
    double x2 = pt[0], y2 = pt[1];
    for (int tent = 0; tent < 10; tent++) {
      Terreno.Obstaculo o = caminho.bloqueadoSalvo(x2, y2, 6, null);
      if (o == null) {
        break;
      }
      double dx = x2 - o.x(), dy = y2 - o.y();
      double d = Caminho.hypot(dx, dy);
      if (d == 0) {
        d = 1;
      }
      x2 = o.x() + (dx / d) * (o.raio() + 9);
      y2 = o.y() + (dy / d) * (o.raio() + 9);
    }
    return new double[] {prender(x2, 40, Constantes.WORLD_W - 40),
        prender(y2, 40, Constantes.WORLD_H - 40)};
  }

  /**
   * O trecho da muralha que o assalto vai derrubar: o mais longe das torres,
   * porque bater no que a torre cobre é trabalhar debaixo de fogo.
   */
  Terreno.Trecho escolherTrechoAlvo() {
    Terreno.Trecho melhor = null;
    double melhorD = -1;
    for (Terreno.Trecho seg : caminho.terreno().muralha) {
      if (seg.breached) {
        continue;
      }
      double perto = Double.POSITIVE_INFINITY;
      for (Unidade tw : unidades) {
        if (tw.tipo() == Tipo.TORRE && tw.viva()) {
          perto = Math.min(perto, Caminho.hypot(seg.x - tw.x(), seg.yMid - tw.y()));
        }
      }
      if (perto > melhorD) {
        melhorD = perto;
        melhor = seg;
      }
    }
    trechoAlvo = melhor;
    return melhor;
  }

  private static double prender(double v, double min, double max) {
    return Math.max(min, Math.min(max, v));
  }



  /**
   * O DESFECHO COMO O JOGO DECIDE: depois de 400 ms, e só depois que algum
   * kaingang que decide já apareceu, a batalha acaba quando um dos lados
   * fica sem ninguém que decide — combatente, fora da aldeia, e nem torre
   * nem canhão. Registra o PRIMEIRO desfecho e não o revisa; o passo segue
   * (o jogo para de atualizar, o núcleo não, ver passo()).
   */
  private void conferirDesfecho() {
    if (desfecho != Desfecho.INDEFINIDO || decorridoMs <= 400) return;
    Lado eu = config.lado();
    int meus = 0, inimigos = 0;
    boolean apareceu = false;
    for (Unidade u : unidades) {
      boolean decide = u.entraNaBatalha() && u.tipo() != Tipo.TORRE && u.tipo() != Tipo.CANHAO;
      if (!decide) continue;
      // como no jogo, "já apareceu" não pergunta se ainda está vivo
      if (u.lado() == Lado.KAINGANG && !u.escondida) apareceu = true;
      if (!u.viva()) continue;
      if (u.lado() == eu) meus++; else inimigos++;
    }
    if (!apareceu || (meus > 0 && inimigos > 0)) return;
    Lado acabou = meus > 0 ? (eu == Lado.COLONIAL ? Lado.KAINGANG : Lado.COLONIAL) : eu;
    desfecho = acabou == Lado.COLONIAL ? Desfecho.COLONIAL_ACABOU : Desfecho.KAINGANG_ACABOU;
  }

  /** O que o motor sabe dizer sobre o fim da batalha. */
  public enum Desfecho {
    /** Ainda correndo, ou o teto de tempo foi atingido. */
    INDEFINIDO,
    /** O fortim ficou sem ninguém de combate. Nesta fatia, por fome. */
    COLONIAL_ACABOU,
    /** A coluna kaingang ficou sem ninguém de combate. Idem. */
    KAINGANG_ACABOU
  }
}
