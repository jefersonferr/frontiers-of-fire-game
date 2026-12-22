package fronteiras.motor;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.profiling.GLProfiler;
import fronteiras.sim.Batalha;
import fronteiras.sim.Config;
import fronteiras.sim.Heranca;
import fronteiras.sim.Lado;

import java.nio.ByteBuffer;
import java.util.Locale;

/**
 * FRONTEIRAS DE FOGO — a batalha do Fortim Atalaia, numa janela de PC.
 *
 * O laço é o de um RTS com simulação determinística: a tela roda no ritmo
 * do monitor, e o núcleo anda em passos FIXOS de 1/60 s (Batalha.PASSO_MS),
 * quantos couberem no tempo que passou. Com passo variável, a mesma
 * semente daria batalhas diferentes em máquinas diferentes.
 *
 * O núcleo é a partida inteira do jogo, conferida bit a bit contra ele:
 * economia, coleta, combate, a IA do assalto e a produção da aldeia,
 * padre, pajé e civis. A seleção e as ordens são as do jogo (ver
 * Comando). O título da janela faz de HUD até haver fonte.
 *
 * Controles: clique e arrasto selecionam, clique dá a ordem, botão direito
 * limpa; 1, 2 e X encomendam e cancelam no prédio selecionado; R planta, C
 * catequiza, U trata; clique no portão (ou P) abre e fecha; rolagem de
 * borda e setas movem a câmera; espaço pausa; F11 tela cheia; Esc sai.
 */
public final class Jogo extends ApplicationAdapter {

  /** Passos de simulação no máximo por quadro: impede a espiral de quem atrasa. */
  private static final int MAX_PASSOS = 12;

  private ShapeRenderer sr;
  private Pincel g;
  private Tela tela;
  private Batalha batalha;
  private Mapa mapa;
  private Camera camera;
  private double acumulado;
  private double abertura;
  private boolean pausado;
  private double proximoTitulo;
  private GLProfiler perfil;
  private Ajuda ajuda;
  private com.badlogic.gdx.InputProcessor processadorDaAjuda;
  private CamadaFixa campo;
  private Menu menu;
  private Abertura apresentacao;
  private TelaFase1 fase1;
  private TelaNarrativa narrativa;
  /** O mapa da campanha, o centro do jogo; visível quando naTelaMapa. */
  private TelaMapa telaMapa;
  private boolean naTelaMapa;
  /** A batalha corrente já foi registrada como concluída na campanha? */
  private boolean batalhaRegistrada;
  /** -Djogo.aberturaMs adianta a abertura na foto, para fotografar uma prancha. */
  private final float aberturaMs = Float.parseFloat(System.getProperty("jogo.aberturaMs", "3000"));
  private Comando comando;
  private Hud hud;
  private Nevoa nevoa;
  private OrthographicCamera ortho;
  /** Desliga o cache do campo — para conferir que o cache desenha igual. */
  private final boolean semCache = Boolean.getBoolean("jogo.semCache");
  /** Desliga a névoa — para as fotos de conferência do campo. */
  private final boolean semNevoa = Boolean.getBoolean("jogo.semNevoa");

  // modo de foto, para verificar o jogo sem ninguém na frente dele
  private final String foto = System.getProperty("jogo.foto");
  private final double adiantarS = Double.parseDouble(System.getProperty("jogo.adiantar", "0"));
  private int quadrosDeFoto;

  @Override
  public void create() {
    sr = new ShapeRenderer(20000);
    g = new Pincel(sr);
    ortho = new OrthographicCamera();
    // eixo invertido: as coordenadas do art.js valem como estão (ver Pincel)
    ortho.setToOrtho(true, Campo.VIEW_W, Campo.VIEW_H);
    sr.setProjectionMatrix(ortho.combined);
    ajuda = new Ajuda();
    ajuda.criar(ortho);
    tela = new Tela(Campo.VIEW_W, Campo.VIEW_H, Integer.getInteger("jogo.msaa", 8));
    mapa = Mapa.daBatalha();
    campo = new CamadaFixa();
    // O GLProfiler confere o erro do GL depois de CADA chamada — o que custa
    // quadros — e só serve para contar chamadas de desenho na foto de
    // conferência. Fora dela fica desligado (-Djogo.perfil=true liga).
    perfil = new GLProfiler(Gdx.graphics);
    if (foto != null || Boolean.getBoolean("jogo.perfil")) perfil.enable();
    menu = new Menu(tela, this::iniciar, this::irAoMapa);
    menu.criar(ortho);
    criarTelaMapa();
    // A FOTO e -Djogo.direto pulam a tela inicial; -Djogo.lado=kaingang joga
    // do outro lado
    boolean comAbertura = foto == null ? !Boolean.getBoolean("jogo.direto") && Abertura.deveMostrar()
        : "1".equals(System.getProperty("jogo.abertura"));
    if (comAbertura) {
      mostrarAbertura();
    } else if ("1".equals(System.getProperty("jogo.fase"))) {
      iniciarFase1();
    } else if (Roteiro.porId(System.getProperty("jogo.tela", "")) != null) {
      iniciarNarrativa(System.getProperty("jogo.tela"));
    } else if ("mapa".equals(System.getProperty("jogo.tela"))) {
      irAoMapa();
    } else if (Boolean.getBoolean("jogo.menu")) {
      irAoMenuDaBatalha();
    } else if (foto != null || Boolean.getBoolean("jogo.direto")) {
      Config pad = Config.padrao(Long.getLong("jogo.semente", 1L));
      Lado lado = "kaingang".equals(System.getProperty("jogo.lado")) ? Lado.KAINGANG : Lado.COLONIAL;
      iniciar(new Config(pad.terreno(), lado, pad.dificuldade(), pad.semente()));
    } else {
      irAoMapa();
      if (foto == null) Som.tocarJogo();
    }
    System.out.println("msaa: " + tela.amostras() + "x");
  }

  /** A abertura: as dez pranchas e a trilha, e depois o mapa. */
  private void mostrarAbertura() {
    apresentacao = new Abertura(tela, () -> {
      irAoMapa();
      Som.tocarJogo();
    });
    apresentacao.criar(ortho);
    Gdx.input.setInputProcessor(apresentacao);
  }

  /**
   * Começa a Fase 1. -Djogo.adiantar=s adianta a marcha (fotos); -Djogo.alvo=x,y
   * centra a câmera num ponto do mundo da fase; -Djogo.selecionar=todos marca quem trabalha.
   */
  private void iniciarFase1() {
    if (fase1 != null) fase1.dispose();
    naTelaMapa = false;
    fase1 = new TelaFase1(tela, Progresso.tecnologias(), this::irAoMapa);
    fase1.criar(ortho);
    // medição (docs 15.5, o pior caso): a intensidade de saída e o mapa todo destapado
    String inten = System.getProperty("jogo.intensidade");
    if (inten != null) fase1.f.intensidade = fronteiras.sim.Fase1.Intensidade.values()[Integer.parseInt(inten)];
    if (adiantarS > 0) fase1.adiantar(adiantarS * 1000);
    if (Boolean.getBoolean("jogo.revelar")) {
      for (double x = 0; x <= fronteiras.sim.Fase1.WORLD_W; x += 60) {
        for (double y = 0; y <= fronteiras.sim.Fase1.WORLD_H; y += 60) fase1.f.revelar(x, y, 80);
      }
    }
    String alvo = System.getProperty("jogo.alvo");
    if (alvo != null) {
      String[] xy = alvo.split(",");
      fase1.centrarEm(Double.parseDouble(xy[0]), Double.parseDouble(xy[1]));
    }
    if ("todos".equals(System.getProperty("jogo.selecionar"))) {
      for (fronteiras.sim.Fase1.Pessoa u : fase1.f.vivos()) fase1.selecionados.add(u.id);
    }
    Gdx.input.setInputProcessor(fase1);
    ajudaDaEntrada(Ajuda.Tela.FASE1);
  }

  /** O mapa da campanha: relê o progresso, que a fase que acabou pode ter mudado. */
  private void criarTelaMapa() {
    telaMapa = new TelaMapa(tela, this::abrirCena, this::mostrarAbertura, this::irAoMenuDaBatalha,
        () -> Gdx.app.exit());
    telaMapa.aoTrocarIdioma(() -> {
      // como a página que recarrega: a tela é montada de novo, já no outro idioma
      telaMapa.dispose();
      criarTelaMapa();
      irAoMapa();
    });
    telaMapa.criar(ortho);
  }

  private void irAoMapa() {
    if (ajuda.aberta()) {   // a ajuda não segue para o mapa
      ajuda.fechar();
      processadorDaAjuda = null;
    }
    if (fase1 != null) {
      fase1.dispose();
      fase1 = null;
    }
    if (narrativa != null) {
      narrativa.dispose();
      narrativa = null;
    }
    batalha = null;
    naTelaMapa = true;
    telaMapa.recarregar();
    Gdx.input.setInputProcessor(telaMapa);
  }

  /** A tela de configuração da batalha (a da cena 06), antes de começar. */
  private void irAoMenuDaBatalha() {
    naTelaMapa = false;
    batalha = null;
    Gdx.input.setInputProcessor(menu);
  }

  /** O botão da fase, no mapa: a cena pelo id. */
  private void abrirCena(String id) {
    switch (id) {
      case "11" -> iniciarFase1();
      case "01", "02", "03", "04", "05" -> iniciarNarrativa(id);
      case "06" -> irAoMenuDaBatalha();
      default -> { }   // as outras narrativas ainda não existem no PC: o mapa nem oferece
    }
  }

  /**
   * Uma cena narrativa (01 a 05). -Djogo.lado=kaingang e -Djogo.decisao=0
   * a adiantam (fotos); -Djogo.tempoCena=ms põe o relógio do cenário.
   */
  private void iniciarNarrativa(String id) {
    naTelaMapa = false;
    narrativa = new TelaNarrativa(tela, Roteiro.porId(id), this::irAoMapa);
    narrativa.criar(ortho);
    String l = System.getProperty("jogo.lado");
    if (l != null) narrativa.escolherLado(l);
    String d = System.getProperty("jogo.decisao");
    if (narrativa.lado != null && d != null) narrativa.decidir(Integer.parseInt(d));
    narrativa.atualizar(Float.parseFloat(System.getProperty("jogo.tempoCena", "0")));
    Gdx.input.setInputProcessor(narrativa);
  }

  private void renderNarrativa() {
    if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) telaCheia();
    narrativa.atualizar(foto != null ? 0 : Math.min(100, Gdx.graphics.getDeltaTime() * 1000f));
    tela.comecar();
    g.novoQuadro();
    Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    narrativa.desenhar(sr, g);
    tela.terminar();
    Gdx.graphics.setTitle(nomeDoJogo() + " — " + narrativa.html("title"));
    if (foto != null && ++quadrosDeFoto == 3) {
      gravar(foto);
      Gdx.app.exit();
    }
  }

  private void renderMapa() {
    if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) telaCheia();
    tela.comecar();
    g.novoQuadro();
    Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    telaMapa.desenhar(sr, g);
    tela.terminar();
    Gdx.graphics.setTitle(TelaNarrativa.plano(Idioma.t("hub.tituloAba", "Fronteiras de Fogo — A Saga de Guarapuava")));
    if (foto != null && ++quadrosDeFoto == 3) {
      gravar(foto);
      Gdx.app.exit();
    }
  }

  private void renderFase1() {
    if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) telaCheia();
    double dt = Math.min(100, Gdx.graphics.getDeltaTime() * 1000.0);
    double px = Double.NaN, py = Double.NaN;
    if (foto == null) {
      double[] v = tela.paraVirtual(Gdx.input.getX(), Gdx.input.getY());
      px = v[0];
      py = v[1];
    } else {
      dt = 0;   // na foto o tempo não anda: a fase já foi adiantada
    }
    TelaFase1 tf = fase1;
    if (ajuda.aberta()) {
      dt = 0;   // a fase espera, e a câmera também
      px = py = Double.NaN;
    }
    boolean livre = !ajuda.aberta();
    tf.atualizar(dt, px, py,
        livre && Gdx.input.isKeyPressed(Input.Keys.LEFT), livre && Gdx.input.isKeyPressed(Input.Keys.RIGHT),
        livre && Gdx.input.isKeyPressed(Input.Keys.UP), livre && Gdx.input.isKeyPressed(Input.Keys.DOWN));
    tela.comecar();
    g.novoQuadro();
    Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    perfil.reset();
    long t0 = System.nanoTime();
    tf.desenhar(sr, g);
    ajuda.desenhar(sr, g);
    long t1 = System.nanoTime();
    if (perfil.isEnabled() && quadrosMedidos > AQUECIMENTO) {
      chamadasMedidas += perfil.getDrawCalls();
      verticesMedidos += perfil.getVertexCount().total;
      glTotal += perfil.getCalls();
    }
    tela.terminar();
    if (quadrosMedidos > AQUECIMENTO) {
      nsDesenho += t1 - t0;
      nsTerminar += System.nanoTime() - t1;
    }
    int s = (int) (tf.f.elapsed / 1000);
    Gdx.graphics.setTitle(nomeDoJogo() + " — " + Idioma.t("pc.fase1", "Fase 1")
        + String.format(Locale.ROOT, " · %d:%02d", s / 60, s % 60));
    if (foto != null && ++quadrosDeFoto == 3) {
      gravar(foto);
      System.out.printf(Locale.ROOT, "foto: %s aos %.1f s de marcha, estrada em %.0f, %d obras%n",
          foto, tf.f.elapsed / 1000, tf.f.estradaAte, tf.f.feitas.size());
      Gdx.app.exit();
    }
  }

  private void telaCheia() {
    if (Gdx.graphics.isFullscreen()) {
      Gdx.graphics.setWindowedMode(Campo.VIEW_W, Campo.VIEW_H);
    } else {
      Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
    }
  }

  /** Começa uma batalha com a configuração escolhida. */
  private void iniciar(Config config) {
    if (hud != null) hud.dispose();
    // as espadas forjadas na Fase 1 chegam à batalha (o saco da campanha)
    config = config.comEspadas(config.espadas() || Progresso.tecnologias().contains("espadas"));
    // e o que as cinco cenas narrativas decidiram: o heranca() da cena 06
    config = config.comHeranca(Heranca.de(Progresso.escolhas()));
    batalha = new Batalha(config);
    naTelaMapa = false;
    batalhaRegistrada = false;
    camera = new Camera(mapa.camX, mapa.camY);
    // -Djogo.alvo=x,y centra a câmera num ponto do mundo (para conferir
    // uma região do mapa sem ninguém rolando a tela)
    String alvo = System.getProperty("jogo.alvo");
    if (alvo != null) {
      String[] xy = alvo.split(",");
      Arte.Ponto p = Campo.proj(Double.parseDouble(xy[0]), Double.parseDouble(xy[1]));
      camera = new Camera(p.x() - Campo.VIEW_W / 2.0, p.y() - Campo.VIEW_H / 2.0);
    }
    comando = new Comando(batalha, mapa, camera, tela);
    hud = new Hud(batalha, comando, tela);
    hud.criar(ortho, camera);
    nevoa = new Nevoa(camera);
    acumulado = 0;
    abertura = 0;
    // o HUD fica na frente: o clique num botão não vira ordem no mapa
    Gdx.input.setInputProcessor(new com.badlogic.gdx.InputMultiplexer(hud, comando));
    ajudaDaEntrada(Ajuda.Tela.BATALHA);

    if (adiantarS > 0) {
      while (batalha.decorridoS() < adiantarS && batalha.desfecho() == Batalha.Desfecho.INDEFINIDO) {
        batalha.passo();
      }
    }
    // -Djogo.selecionar=soldado pré-seleciona um tipo — para a foto mostrar
    // os anéis de seleção sem ninguém clicando
    String tipoSel = System.getProperty("jogo.selecionar");
    if (tipoSel != null) {
      for (fronteiras.sim.Unidade u : batalha.unidades()) {
        if (u.viva() && u.lado() == config.lado() && u.tipo().chaveJs().equals(tipoSel)) {
          comando.selecionados.add(u.id());
        }
      }
    }
  }

  private void renderAbertura() {
    float dt = foto != null ? (quadrosDeFoto == 0 ? aberturaMs : 0) : Math.min(100, Gdx.graphics.getDeltaTime() * 1000f);
    apresentacao.atualizar(dt);
    if (apresentacao != null && !apresentacao.ativa()) {
      apresentacao.dispose();
      apresentacao = null;
      return;
    }
    tela.comecar();
    g.novoQuadro();
    Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    apresentacao.desenhar(sr, g);
    tela.terminar();
    Gdx.graphics.setTitle(nomeDoJogo());
    if (foto != null && ++quadrosDeFoto == 3) {
      gravar(foto);
      Gdx.app.exit();
    }
  }

  /** A configuração da batalha, antes de ela começar (Esc volta ao mapa, pelo próprio Menu). */
  private void renderMenu() {
    tela.comecar();
    g.novoQuadro();
    Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    menu.desenhar(sr, g);
    tela.terminar();
    Gdx.graphics.setTitle(nomeDoJogo() + " — " + Idioma.t("s06.lugar", "Fortim Atalaia"));
    // -Djogo.foto com -Djogo.menu=true fotografa a tela inicial
    if (foto != null && ++quadrosDeFoto == 3) {
      gravar(foto);
      Gdx.app.exit();
    }
  }

  // -Djogo.medirFps=N: mede N quadros (depois de 60 de aquecimento), imprime os fps e sai.
  // Com -Djogo.semVsync=true, sem o vsync no caminho: a medição honesta (o quadro vai ao limite).
  private static final int MEDIR_QUADROS = Integer.getInteger("jogo.medirFps", 0);
  private static final int AQUECIMENTO = 60;
  private int quadrosMedidos;
  private long inicioMedicao, nsDesenho, nsTerminar, chamadasMedidas, verticesMedidos, glTotal;

  private void medirFps() {
    if (MEDIR_QUADROS <= 0 || ++quadrosMedidos < AQUECIMENTO) return;
    if (quadrosMedidos == AQUECIMENTO) {
      inicioMedicao = System.nanoTime();
      return;
    }
    if (quadrosMedidos - AQUECIMENTO >= MEDIR_QUADROS) {
      double seg = (System.nanoTime() - inicioMedicao) / 1e9;
      System.out.printf(Locale.ROOT, "fps: %.1f  (%d quadros em %.2fs, %.1f ms/quadro)%n", MEDIR_QUADROS / seg,
          MEDIR_QUADROS, seg, seg * 1000 / MEDIR_QUADROS);
      if (chamadasMedidas > 0) {
        System.out.printf(Locale.ROOT, "  por quadro: %d chamadas de desenho · %d vértices · %d chamadas de GL%n",
            chamadasMedidas / MEDIR_QUADROS, verticesMedidos / MEDIR_QUADROS, glTotal / MEDIR_QUADROS);
      }
      if (fase1 != null) {
        System.out.println("  sprites do mato: " + fase1.resumoDosSprites());
        String folha = System.getProperty("jogo.salvarFolha");
        if (folha != null) fase1.salvarFolha(folha);
        if (Boolean.getBoolean("jogo.verificarSprites")) System.out.println("  conferência: " + fase1.verificarSprites());
      }
      if (nsDesenho > 0) {
        // onde o quadro vai: montar o desenho (CPU do Java), resolver o MSAA e o resto (troca de buffers)
        System.out.printf(Locale.ROOT, "  por quadro: desenhar %.1f ms · resolver/blit %.1f ms · resto %.1f ms%n",
            nsDesenho / 1e6 / MEDIR_QUADROS, nsTerminar / 1e6 / MEDIR_QUADROS,
            seg * 1000 / MEDIR_QUADROS - (nsDesenho + nsTerminar) / 1e6 / MEDIR_QUADROS);
      }
      Gdx.app.exit();
    }
  }

  /**
   * F1 abre a ajuda da batalha ou da Fase 1; F1, Esc ou um clique a fecham.
   * Enquanto ela está aberta ninguém recebe a entrada (o processador é
   * guardado e devolvido), e o jogo não anda.
   */
  private void ajudaDoQuadro() {
    boolean emJogo = fase1 != null || (batalha != null && narrativa == null && !naTelaMapa);
    if (ajuda.aberta()) {
      if (Gdx.input.isKeyJustPressed(Input.Keys.F1) || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
          || Gdx.input.justTouched()) {
        ajuda.fechar();
        Gdx.input.setInputProcessor(processadorDaAjuda);
        processadorDaAjuda = null;
      }
    } else if (emJogo && foto == null && Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
      abrirAjuda(fase1 != null ? Ajuda.Tela.FASE1 : Ajuda.Tela.BATALHA);
    }
  }

  private void abrirAjuda(Ajuda.Tela t) {
    if (ajuda.aberta()) return;
    processadorDaAjuda = Gdx.input.getInputProcessor();
    Gdx.input.setInputProcessor(null);
    ajuda.abrir(t);
  }

  /** Na primeira vez que se entra na tela, a ajuda abre sozinha; -Djogo.ajuda=batalha|fase1 força (fotos). */
  private void ajudaDaEntrada(Ajuda.Tela t) {
    String forcada = System.getProperty("jogo.ajuda");
    boolean quer = forcada != null ? forcada.equals(t == Ajuda.Tela.FASE1 ? "fase1" : "batalha")
        : foto == null && !Boolean.getBoolean("jogo.direto") && Ajuda.primeiraVez(t);
    if (quer) abrirAjuda(t);
  }

  @Override
  public void render() {
    medirFps();
    ajudaDoQuadro();
    if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
      boolean mudo = !Som.mudo();
      Som.definirMudo(mudo);
      if (!mudo) {
        if (apresentacao != null) Som.tocarAbertura(); else Som.tocarJogo();
      }
    }
    if (apresentacao != null) {
      renderAbertura();
      return;
    }
    if (naTelaMapa) {
      renderMapa();
      return;
    }
    if (fase1 != null) {
      renderFase1();
      return;
    }
    if (narrativa != null) {
      renderNarrativa();
      return;
    }
    if (batalha == null) {
      renderMenu();
      return;
    }
    double dt = Math.min(100, Gdx.graphics.getDeltaTime() * 1000.0);
    // com a ajuda aberta (ou no quadro em que ela fechou) a entrada não vale: o Esc que a
    // fechou não pode largar a batalha
    if (!ajuda.aberta() && !ajuda.fechouAgora()) {
      entrada(dt);
      if (batalha == null) return;   // voltou à tela inicial
    }
    pausado = hud.pausado || ajuda.aberta();   // o botão de pausa do HUD e o espaço mexem no mesmo lugar

    if (!pausado && foto == null) {
      acumulado += dt;
      int passos = 0;
      while (acumulado >= Batalha.PASSO_MS && passos < MAX_PASSOS) {
        batalha.passo();
        acumulado -= Batalha.PASSO_MS;
        passos++;
      }
      if (passos == MAX_PASSOS) {
        acumulado = 0;   // atrasou demais: perde o resto em vez de acelerar o tempo
      }
    }
    // o portão anima como no jogo: 14% do caminho por quadro
    abertura += ((batalha.portaoAberto() ? 1 : 0) - abertura) * 0.14;

    perfil.reset();
    tela.comecar();
    g.novoQuadro();
    Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    Gdx.gl.glEnable(GL20.GL_BLEND);
    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    if (semCache) {
      sr.begin(ShapeRenderer.ShapeType.Filled);
      Campo.campo(g, camera.camRX, camera.camRY);
      sr.flush();
    } else {
      campo.desenhar(mapa, camera.camRX, camera.camRY, ortho, RetratoDoNucleo.derrubados(batalha, mapa));
      tela.religar();   // a repintura usa o seu próprio framebuffer
      Gdx.gl.glEnable(GL20.GL_BLEND);
      Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
      sr.begin(ShapeRenderer.ShapeType.Filled);
    }
    int chamadasCampo = perfil.getDrawCalls();
    Mundo.desenhar(g, RetratoDoNucleo.de(batalha, mapa, abertura, comando.selecionados),
        camera.camRX, camera.camRY);
    if (!semNevoa) nevoa.desenhar(g, batalha, camera.camRX, camera.camRY);
    comando.desenhar(g);
    sr.end();
    hud.desenhar(sr, g);
    ajuda.desenhar(sr, g);
    int chamadas = perfil.getDrawCalls();
    tela.terminar();

    titulo();
    if (foto != null && ++quadrosDeFoto == 3) {
      gravar(foto);
      System.out.printf(Locale.ROOT,
          "foto: %s aos %.1f s de partida, %d chamadas de desenho no quadro (campo %d, mundo %d)%n",
          foto, batalha.decorridoS(), chamadas, chamadasCampo, chamadas - chamadasCampo);
      Gdx.app.exit();
    }
  }

  private void entrada(double dt) {
    // a batalha acabou: a campanha registra a cena, qualquer que seja o
    // desfecho — como o registrarEscolha('06', result) do jogo
    if (batalha.desfecho() != Batalha.Desfecho.INDEFINIDO && !batalhaRegistrada && foto == null) {
      batalhaRegistrada = true;
      Progresso.concluir("06");
    }
    if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
      irAoMapa();   // largar a batalha: volta ao mapa, sem registrar
      return;
    }
    if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
      hud.pausado = !hud.pausado;
    }
    if (Gdx.input.isKeyJustPressed(Input.Keys.P) && batalha.config().lado() == Lado.COLONIAL) {
      batalha.abrirPortao(!batalha.portaoAberto());
    }
    // acabou: Enter volta ao mapa, que anuncia a fase se ela se fechou
    if (batalha.desfecho() != Batalha.Desfecho.INDEFINIDO && foto == null
        && Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
      irAoMapa();
      return;
    }
    if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) telaCheia();
    double px = Double.NaN, py = Double.NaN;
    if (foto == null) {   // no modo de foto o ponteiro não conta: a câmera fica parada
      double[] v = tela.paraVirtual(Gdx.input.getX(), Gdx.input.getY());
      px = v[0];
      py = v[1];
    }
    camera.atualizar(dt, px, py,
        Gdx.input.isKeyPressed(Input.Keys.LEFT), Gdx.input.isKeyPressed(Input.Keys.RIGHT),
        Gdx.input.isKeyPressed(Input.Keys.UP), Gdx.input.isKeyPressed(Input.Keys.DOWN));
  }

  /** O HUD provisório: tempo, despensa e gente, no título da janela. */
  private void titulo() {
    double agora = batalha.decorridoS();
    if (agora < proximoTitulo && proximoTitulo - agora < 1) {
      return;
    }
    proximoTitulo = agora + 0.5;
    int s = (int) agora;
    String fim = switch (batalha.desfecho()) {
      case INDEFINIDO -> pausado ? " · " + Idioma.t("pc.pausa", "PAUSA") : "";
      case KAINGANG_ACABOU -> " · " + Idioma.t("pc.vitoria", "Vitória").toUpperCase(Locale.ROOT);
      case COLONIAL_ACABOU -> " · " + Idioma.t("pc.derrota", "Derrota").toUpperCase(Locale.ROOT);
    };
    String modo = comando.plantando ? " · " + Idioma.t("pc.cliquePlantar", "clique onde plantar")
        : comando.catequizando ? " · " + Idioma.t("pc.cliqueAbordar", "clique em quem abordar")
        : comando.curando ? " · " + Idioma.t("pc.cliqueTratar", "clique em quem tratar") : "";
    int sel = comando.selecao().size();
    Gdx.graphics.setTitle(nomeDoJogo() + String.format(Locale.ROOT, " — %d:%02d · ", s / 60, s % 60)
        + Idioma.t("pc.tituloBatalha", "alimento {a} · madeira {m} · sementes {s} · gente {g} · portão {p}",
            java.util.Map.of("a", (int) batalha.despensa(batalha.config().lado()).alimento(),
                "m", (int) batalha.despensa(batalha.config().lado()).madeira(),
                "s", batalha.despensa(Lado.COLONIAL).sementes(),
                "g", batalha.bocas(batalha.config().lado()),
                "p", batalha.portaoAberto() ? Idioma.t("pc.aberto", "aberto") : Idioma.t("pc.fechado", "fechado")))
        + (sel > 0 ? " · " + Idioma.t("pc.selecionados", "{n} selecionado(s)", java.util.Map.of("n", sel)) : "")
        + modo + fim);
  }

  /** "Fronteiras de Fogo", no idioma corrente: a primeira linha do título do hub. */
  static String nomeDoJogo() {
    return TelaNarrativa.plano(Idioma.t("hub.titulo", "Fronteiras de Fogo<br>A Saga de Guarapuava")).split("\n")[0];
  }

  private static void gravar(String destino) {
    int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
    Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, w, h);
    ByteBuffer pixels = pm.getPixels();
    int porLinha = w * 4;
    byte[] linhas = new byte[porLinha * h];
    for (int i = 0; i < h; i++) {
      pixels.position((h - i - 1) * porLinha);
      pixels.get(linhas, i * porLinha, porLinha);
    }
    pixels.clear();
    pixels.put(linhas);
    pixels.clear();
    PixmapIO.writePNG(Gdx.files.absolute(destino), pm);
    pm.dispose();
  }

  @Override
  public void dispose() {
    sr.dispose();
    ajuda.dispose();
    if (hud != null) hud.dispose();
    if (apresentacao != null) apresentacao.dispose();
    if (fase1 != null) fase1.dispose();
    if (narrativa != null) narrativa.dispose();
    telaMapa.dispose();
    menu.dispose();
    Som.dispose();
    tela.dispose();
    campo.dispose();
  }
}
