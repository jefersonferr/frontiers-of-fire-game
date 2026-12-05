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
  private final List<Unidade> unidades = new ArrayList<>();
  /** Quem nasceu neste passo, à espera do fim da varredura. */
  private final List<Unidade> nascidos = new ArrayList<>();
  private final Map<Lado, Despensa> despensas = new EnumMap<>(Lado.class);
  private final Map<Lado, Integer> fogueiras = new EnumMap<>(Lado.class);
  private final List<Frente> frentes = Geometria.semear();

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

  public Batalha(Config config) {
    this.config = config;
    this.sorte = new Random(config.semente());

    // Sem partida narrativa jogada, todo medidor vale 50 — é o caso padrão
    // que heranca() produz no jogo.
    despensas.put(Lado.COLONIAL, new Despensa(
        Constantes.alimentoInicial(50),
        Constantes.madeiraInicial(50),
        Constantes.sementesIniciais(50)));
    despensas.put(Lado.KAINGANG, new Despensa(
        Constantes.ALDEIA_INICIAL_ALIMENTO,
        Constantes.ALDEIA_INICIAL_MADEIRA,
        0));

    // duas fogueiras no abarracamento, uma no terreiro da aldeia
    fogueiras.put(Lado.COLONIAL, 2);
    fogueiras.put(Lado.KAINGANG, 1);

    mortosDeFome.put(Lado.COLONIAL, 0);
    mortosDeFome.put(Lado.KAINGANG, 0);

    povoar();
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

    for (Lado lado : Lado.values()) {
      Despensa d = despensas.get(lado);
      d.queimarFogueiras(fogueiras.get(lado), dt);
      d.consumirRacao(bocas(lado), dt);
      if (d.emFome()) passarFome(lado, dt);
    }

    for (Unidade u : unidades) {
      if (u.viva() && u.coleta()) passoColeta(u, dt);
    }

    // OS NASCIDOS ENTRAM DEPOIS DA VARREDURA. Adicionar à lista no meio do
    // for-each dela é ConcurrentModificationException — e foi o primeiro
    // teste de encomenda que pegou isso.
    for (Unidade u : unidades) {
      if (u.viva() && u.encomenda() != null) avancarEncomenda(u, dt);
    }
    if (!nascidos.isEmpty()) {
      unidades.addAll(nascidos);
      nascidos.clear();
    }

    // espaço pessoal, uma vez por quadro e depois de todos andarem — a
    // ordem do update() do jogo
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
   * A FOME NÃO POUPA NINGUÉM — nem o capelão, nem o kujà, nem a população
   * civil. Poupar uns e não outros seria inventar uma regra que a situação
   * não tem. O que ela não atinge é prédio: casa não come.
   */
  private void passarFome(Lado lado, double dtMs) {
    double perda = Constantes.FOME_DANO * dtMs;
    int mortos = 0;
    for (Unidade u : unidades) {
      if (!u.viva() || u.lado() != lado || !u.tipo().comeRacao()) continue;
      if (u.ferir(perda)) mortos++;
    }
    if (mortos > 0) mortosDeFome.merge(lado, mortos, Integer::sum);
  }

  private void avancarEncomenda(Unidade predio, double dtMs) {
    Unidade.Encomenda e = predio.encomenda().avancar(dtMs);
    if (!e.pronta()) {
      predio.encomendar(e);
      return;
    }
    predio.limparEncomenda();
    // A PORTA GIRA: cada saída avança o ângulo, senão o quinto nasce em
    // cima do primeiro. Mesma razão do jogo.
    double ang = predio.proximaSaida() * 1.1 + 0.6;
    Unidade novo = new Unidade(proximoId++, predio.lado(), e.receita().forma(),
        predio.x() + Math.cos(ang) * 52, predio.y() + Math.sin(ang) * 34);
    if (predio.lado() == Lado.KAINGANG && e.receita().forma() == Tipo.KAINGANG) {
      novo.marcarDaAldeia();
    }
    nascidos.add(novo);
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
    caminho.moveToward(u, x, y, dtMs, decorridoMs);
    return Math.hypot(x - u.x(), y - u.y());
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
    double melhorCusto = Double.MAX_VALUE;
    Despensa d = despensas.get(u.lado());

    for (Frente f : frentes) {
      if (f.acabou()) continue;
      double dist = f.distanciaDe(u.x(), u.y());
      if (dist > Constantes.ALCANCE_TRABALHO) continue;
      if (!alcancavel(u, f)) continue;

      int ocupados = 0;
      for (Unidade o : unidades) {
        if (o.viva() && o.frenteId() == f.id()) ocupados++;
      }
      boolean meu = f.daAldeia() == (u.lado() == Lado.KAINGANG);
      double custo = dist + ocupados * 260 + (meu ? 0 : 620)
                   - (d.falta(f.tipo().rende()) ? Constantes.URGENCIA : 0);
      if (custo < melhorCusto) { melhorCusto = custo; melhor = f; }
    }
    if (melhor == null) return false;
    u.mandarPara(melhor.id());
    return true;
  }

  /**
   * QUEM PROCURA SERVIÇO SOZINHO.
   *
   * <p>O trabalhador do fortim espera ordem <b>do jogador</b>: mandar quem
   * colhe o quê, e quando, é uma das decisões da partida. Mas quando o
   * fortim é da máquina não há quem mande — e com a ração sendo comida
   * desde o primeiro segundo, quinze parados junto ao portão faziam a
   * guarnição morrer de fome sem que o assalto encostasse na paliçada.
   *
   * <p>Quem vive na aldeia procura sozinho sempre: aquilo é a rotina de um
   * lugar onde se mora, não a mão de obra do jogador.
   */
  private boolean trabalhaSozinho(Unidade u) {
    if (u.daAldeia()) return true;
    if (u.lado() == Lado.COLONIAL) return config.lado() != Lado.COLONIAL;
    return false;
  }

  /** O ciclo: procurar, ir, encher os braços, voltar, entregar. */
  private void passoColeta(Unidade u, double dtMs) {
    // voltando carregado
    if (u.carga() > 0) {
      double[] casa = pontoDeEntrega(u.lado());
      double falta = andar(u, casa[0], casa[1], dtMs);
      if (falta <= Geometria.RAIO_ENTREGA) {
        Despensa d = despensas.get(u.lado());
        if (u.cargaTipo() == Despensa.Rendimento.MADEIRA) d.guardarMadeira(u.carga());
        else d.guardarAlimento(u.carga());
        colhido.merge(u.lado(), u.carga(), Double::sum);
        u.descarregar();
        Frente f = frente(u.frenteId());
        if (f == null || f.acabou()) { u.largarFrente(); procurarTrabalho(u); }
      }
      return;
    }

    // sem frente: procura, se for de procurar sozinho
    if (u.frenteId() < 0) {
      if (!trabalhaSozinho(u)) return;
      u.buscaCd -= dtMs;
      if (u.buscaCd <= 0) { u.buscaCd = 700; procurarTrabalho(u); }
      return;
    }

    Frente f = frente(u.frenteId());
    if (f == null || f.acabou()) { u.largarFrente(); procurarTrabalho(u); return; }

    double dist = f.distanciaDe(u.x(), u.y());
    if (dist > f.tipo().alcance()) {
      andar(u, f.x(), f.y(), dtMs);
      return;
    }

    // na frente: enche os braços
    u.encherOsBracos(dtMs);
    if (u.tempoNaFrente() >= f.tipo().tempoMs()) {
      double levou = f.tirar(f.tipo().porViagem());
      if (levou <= 0) { u.largarFrente(); procurarTrabalho(u); return; }
      u.carregar(levou, f.tipo().rende());
    }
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
  private int quantos(Lado lado, Tipo tipo, int base) {
    boolean ehJogador = lado == config.lado();
    boolean ehCombatente = tipo.entraNaBatalha() && tipo != Tipo.TORRE;
    if (!ehJogador || !ehCombatente) return base;
    return (int) Math.max(1, Math.round(base * config.dificuldade().fator()));
  }

  private void somar(Lado lado, Tipo tipo, int base, double x, double y, boolean daAldeia) {
    int n = quantos(lado, tipo, base);
    for (int i = 0; i < n; i++) {
      // espalha em torno do ponto: o sorteio é da semente, e por isso a
      // mesma semente sempre monta o mesmo tabuleiro
      Unidade u = new Unidade(proximoId++, lado, tipo,
          x + (sorte.nextDouble() - 0.5) * 120,
          y + (sorte.nextDouble() - 0.5) * 120);
      if (daAldeia) u.marcarDaAldeia();
      unidades.add(u);
    }
  }

  private void povoar() {
    // fortim, encostado na borda leste do mundo
    double fx = Constantes.WORLD_W - 425, fy = Constantes.WORLD_H / 2.0;
    somar(Lado.COLONIAL, Tipo.SOLDADO, 15, fx, fy, false);
    somar(Lado.COLONIAL, Tipo.MILICIANO, 6, fx, fy - 140, false);
    somar(Lado.COLONIAL, Tipo.DRAGAO, 14, fx + 130, fy, false);
    somar(Lado.COLONIAL, Tipo.TRABALHADOR, 15, fx - 40, fy + 60, false);
    somar(Lado.COLONIAL, Tipo.PADRE, 1, fx - 90, fy - 90, false);
    somar(Lado.COLONIAL, Tipo.TORRE, 1, fx - 190, fy - 190, false);
    somar(Lado.COLONIAL, Tipo.CASA_COMANDO, 1, fx - 75, fy + 105, false);

    // aldeia, no lado oposto
    double ax = 420, ay = Constantes.WORLD_H / 2.0;
    somar(Lado.KAINGANG, Tipo.OCA_GRANDE, 1, ax, ay, false);
    somar(Lado.KAINGANG, Tipo.PAJE, 1, ax + 48, ay + 26, false);
    somar(Lado.KAINGANG, Tipo.ALDEIA_MULHER, Constantes.ALDEIA_MULHER, ax, ay, false);
    somar(Lado.KAINGANG, Tipo.ALDEIA_CRIANCA, Constantes.ALDEIA_CRIANCA, ax, ay, false);
    somar(Lado.KAINGANG, Tipo.KAINGANG, Constantes.ALDEIA_COLETORES, ax, ay, true);

    // coluna de assalto, a oeste do fortim
    double cx = fx - 1100, cy = ay;
    somar(Lado.KAINGANG, Tipo.KAINGANG, 12, cx, cy - 60, false);
    somar(Lado.KAINGANG, Tipo.KAINGANG_ARQUEIRO, 23, cx, cy + 60, false);
  }

  private void conferirDesfecho() {
    // Registra o PRIMEIRO desfecho e não o revisa: quem acabou, acabou.
    if (desfecho != Desfecho.INDEFINIDO) return;
    // O desfecho diz QUEM acabou, e não quem venceu. Sem combate modelado,
    // a única causa possível é a fome; dizer "vitória" aqui seria inventar
    // um resultado que este motor não calculou.
    if (combatentes(Lado.COLONIAL) == 0) {
      desfecho = Desfecho.COLONIAL_ACABOU;
    } else if (combatentes(Lado.KAINGANG) == 0) {
      desfecho = Desfecho.KAINGANG_ACABOU;
    }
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
