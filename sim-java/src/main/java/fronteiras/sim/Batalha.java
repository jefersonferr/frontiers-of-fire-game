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
    // herança das cenas narrativas: sem partida jogada, todo medidor em 50
    double firmeza = Constantes.firmeza(50);
    double guarda = Constantes.guarda(50);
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
      unidades.add(new Unidade(proximoId++, Lado.COLONIAL, Tipo.CANHAO, cxC, cyC));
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
    double baseX = Math.min(prender(fcx + StrictMath.cos(angle) * dist, 150, Constantes.WORLD_W - 150),
        fcx - 700);
    double baseY = prender(fcy + StrictMath.sin(angle) * dist, 150, Constantes.WORLD_H - 150);
    double espalha = 34 * config.terreno().espalhaAtacante();
    double forca = Constantes.forcaAtaque(50, 50);
    int nCorpo = quantos(Lado.KAINGANG, Tipo.KAINGANG, (int) Math.round(20 * forca));
    int nArco = quantos(Lado.KAINGANG, Tipo.KAINGANG_ARQUEIRO, (int) Math.round(15 * forca));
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
          : ((isca ? 30000 : 48000 + onda * 24000) + sorte.nextDouble() * 6000);
      u.guarda = atacando ? Constantes.GUARDA_FORTIM : Double.POSITIVE_INFINITY;
      assaltoPronto = Math.max(assaltoPronto, u.avanco);
      u.grupo = isca ? "isca" : ("onda" + onda);
      if (!atacando) {
        double[] destino = isca ? voltaIsca : pontosDeOnda[onda];
        double espalhaAng = i * 2.39996;   // ângulo de ouro: distribui sem alinhar
        double espalhaR = 40 + (i % 5) * 26;
        double[] para = foraDeObstaculo(t, new double[] {
            destino[0] + StrictMath.cos(espalhaAng) * espalhaR + (p[0] - baseX) * 0.25,
            destino[1] + StrictMath.sin(espalhaAng) * espalhaR * 0.7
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
        double x = av.x() + StrictMath.cos(ang) * 150;
        double y = av.y() + StrictMath.sin(ang) * 86;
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

  private void povoarCivis(Terreno.Ponto av, Tipo tipo, int quantos, double raio) {
    for (int i = 0; i < quantos; i++) {
      double ang = ((double) i / quantos) * Math.PI * 2 + (tipo == Tipo.ALDEIA_CRIANCA ? 0.7 : 0);
      double x = av.x() + StrictMath.cos(ang) * raio * (0.5 + sorte.nextDouble() * 0.6);
      double y = av.y() + StrictMath.sin(ang) * raio * 0.55 * (0.5 + sorte.nextDouble() * 0.6);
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
  static List<double[]> formacao(double cx, double cy, int n, double passo) {
    int cols = Math.max(1, (int) Math.ceil(Math.sqrt(n)));
    List<double[]> pontos = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      int col = i % cols, row = i / cols;
      int linhas = (int) Math.ceil((double) n / cols);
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
      double d = Math.hypot(dx, dy);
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
          perto = Math.min(perto, Math.hypot(seg.x - tw.x(), seg.yMid - tw.y()));
        }
      }
      if (perto > melhorD) {
        melhorD = perto;
        melhor = seg;
      }
    }
    return melhor;
  }

  private static double prender(double v, double min, double max) {
    return Math.max(min, Math.min(max, v));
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
