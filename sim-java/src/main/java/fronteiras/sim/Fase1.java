package fronteiras.sim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A FASE 1 — o trajeto de Curitiba a São Felipe — no núcleo.
 *
 * <p>Tradução da simulação de {@code cenas/11-trajeto-curitiba-sao-felipe.html}:
 * o mundo ({@code montarMundo}, {@code montarGente}), o passo
 * ({@code passoGente}, {@code racao}, {@code animo}, {@code conferirFim}),
 * as ordens ({@code ordenar}) e o painel ({@code construir},
 * {@code conquistar}). A ordem das operações em ponto flutuante e a dos
 * sorteios do gerador são as do JS, porque o espelho
 * ({@code Fase1EspelhoTest}) confere cada amostra com tolerância zero.
 *
 * <p>A fase não usa {@code Math.random}: o mundo sai de um gerador
 * congruencial de semente fixa, e o resto é determinístico.
 *
 * <p>As distâncias usam {@link Caminho#hypot}, que é o {@code Math.hypot}
 * do V8 — o da JDK difere no último bit — e o leque das ordens de ir usa
 * {@link Trig}, pelo mesmo motivo.
 */
public final class Fase1 {

  // ------------------------------------------------------------- o mundo
  public static final double WORLD_W = 4200, WORLD_H = 1050;
  public static final double ISO_KX = 0.9, ISO_KY = 0.45, ISO_OX = 300, ISO_OY = 80;

  // ------------------------------------------------------ os números da fase
  public static final double INICIAL_MADEIRA = 160, INICIAL_ALIMENTO = 760, INICIAL_FERRO = 70;
  public static final int DEGREDADOS = 14, VOLUNTARIOS = 8;
  /** A escolta: soldados, milicianos e dragões, que comem e não trabalham. */
  public static final String[] ESCOLTA_KIND = {"soldado", "miliciano", "dragao"};
  public static final int[] ESCOLTA_QUANTOS = {8, 6, 4};
  public static final int CARROS = 3;
  public static final double CORREDOR = 185;
  public static final double COLUNA_MATO = 300;
  public static final int DENSIDADE_MATO = 1100;
  public static final double ESTRADA_TEMPO = 5200, ESTRADA_AVANCO = 26, ESTRADA_ALCANCE = 60,
      ESTRADA_MADEIRA = 2;
  public static final double ESFORCO_POR_MADEIRA = 520;
  public static final double OBRA_ALCANCE = 56;
  public static final int QUOTA_ESTRADA = 5;
  public static final int ESTRADA_VAGAS = 8;
  public static final double RACAO = 0.00003;
  public static final double RESERVA_MINUTOS = 6;
  public static final double REVOLTA_FOME = 0.0006;
  public static final double REVOLTA_LIMITE = 80;
  public static final int REVOLTA_FOLGA = 60;
  public static final double PACIENCIA_MS = 16 * 60 * 1000;
  public static final double INTERVALO_SAIDA = 50 * 1000;
  public static final double PASSO_BASE = 0.030, PASSO_MATO = 0.42, RAIO_ENTREGA = 46;
  public static final double RAIO_VISTA = 62, RAIO_EXPLORA = 175;
  public static final double BONUS_FERRADURAS = 1.22;
  public static final double CELULA = 110;

  /** As três intensidades: ritmo do ciclo, revolta por ms, fator de bocas. */
  public enum Intensidade {
    BRANDA("branda", 0.74, -0.00012, 0.85),
    FIRME("firme", 1.00, 0.00010, 1.00),
    FORCADA("forçada", 1.42, 0.00040, 1.35);

    public final String rotulo;
    public final double ritmo, revolta, bocas;

    Intensidade(String rotulo, double ritmo, double revolta, double bocas) {
      this.rotulo = rotulo;
      this.ritmo = ritmo;
      this.revolta = revolta;
      this.bocas = bocas;
    }
  }

  /** O que uma frente rende, quanto demora e de onde se trabalha. */
  public record Trabalho(double tempo, int porViagem, double alcance) {}

  public static final Trabalho TRABALHO_MADEIRA = new Trabalho(7000, 5, 34);
  public static final Trabalho TRABALHO_ALIMENTO = new Trabalho(5200, 6, 32);

  /** As oito obras de São Felipe, na ordem das notas. {@code art} é o desenho. */
  public record Obra(String id, String nome, double madeira, double alimento, String art) {}

  public static final List<Obra> OBRAS = List.of(
      new Obra("roca", "Roças", 129, 0, "roca"),
      new Obra("capela", "Capela", 294, 105, "capela"),
      new Obra("armazem", "Dois armazéns", 495, 0, "paiol"),
      new Obra("quartel", "Quartéis", 423, 129, "quartel"),
      new Obra("ferraria", "Ferraria", 290, 88, "ferraria"),
      new Obra("farinha", "Casas de farinha", 314, 76, "barraca"),
      new Obra("monjolo", "Monjolos", 250, 0, "monjolo"),
      new Obra("acude", "Açude", 205, 0, "acude"));

  /** As tecnologias da ferraria: custam ferro, que não se repõe, e são da campanha. */
  public record Tecnologia(String id, String nome, double ferro, double madeira, double alimento,
                           String efeito) {}

  public static final List<Tecnologia> TECNOLOGIAS = List.of(
      new Tecnologia("ferraduras", "Ferraduras", 30, 80, 0,
          "Carga e gente andam 22% mais rápido, aqui e nas fases seguintes."),
      new Tecnologia("espadas", "Espadas", 40, 0, 120,
          "Os dragões batem mais forte na batalha do fortim."));

  // ------------------------------------------------------------- as peças

  /** Um ponto do mundo. */
  public static final class Ponto {
    public double x, y;

    public Ponto(double x, double y) {
      this.x = x;
      this.y = y;
    }
  }

  /** Uma frente de trabalho: madeira ou alimento. */
  public static final class Frente {
    public final int id;
    public final boolean madeira;
    public final double x, y;
    public double resta;
    public final int variante;

    Frente(int id, boolean madeira, double x, double y, double resta, int variante) {
      this.id = id;
      this.madeira = madeira;
      this.x = x;
      this.y = y;
      this.resta = resta;
      this.variante = variante;
    }

    public String tipo() {
      return madeira ? "madeira" : "alimento";
    }
  }

  /** Uma árvore do mato, só cenário. */
  public record Mato(double x, double y, String tipo, double h, int variante) {}

  /** Uma casa da rua de Curitiba, ou a igreja. */
  public record Casa(double x, double y, boolean igreja, int variante) {}

  /** Um canteiro aberto: a obra encomendada e o trabalho que já recebeu. */
  public static final class Canteiro {
    public final String id;
    public double feito;
    public final double esforco;

    Canteiro(String id, double esforco) {
      this.id = id;
      this.esforco = esforco;
    }

    public boolean aberto() {
      return feito < esforco;
    }
  }

  /** Um carro de boi da bagagem. */
  public static final class Carro {
    public final int id;
    public double x, y;
    public final boolean carregado = true;

    Carro(int id, double x, double y) {
      this.id = id;
      this.x = x;
      this.y = y;
    }
  }

  /** Alguém da expedição: degredado, voluntário ou da escolta. */
  public static final class Pessoa {
    public final int id;
    /** "degredado", "voluntario" ou "tropa". */
    public final String classe;
    /** Na escolta: "soldado", "miliciano" ou "dragao". */
    public final String kind;
    public final boolean trabalha;
    public final double postoDx, postoDy;
    public double x, y;
    public boolean viva = true;
    public int frente = -1;
    public double carga;
    public boolean cargaMadeira;
    public double cd;
    public double revolta;
    public final double limite;
    public boolean mandado, naEstrada, comVaga;
    public String obra;
    public Ponto explorarAte;

    Pessoa(int id, String classe, String kind, boolean trabalha, double postoDx, double postoDy,
           double x, double y, double limite) {
      this.id = id;
      this.classe = classe;
      this.kind = kind;
      this.trabalha = trabalha;
      this.postoDx = postoDx;
      this.postoDy = postoDy;
      this.x = x;
      this.y = y;
      this.limite = limite;
    }

    public boolean tropa() {
      return !trabalha;
    }
  }

  /** O que a fase avisa no rodapé, com a hora em que aconteceu. */
  public record Aviso(String chave, String texto, double em) {}

  // ------------------------------------------------------------- o estado
  public final Ponto vila;
  public final double eixoY;
  public final Ponto acampamento;
  public final Ponto sitio;
  public final Ponto botelho;
  public final double vilaX0;
  public double estradaAte;
  public boolean marchaInicial = true;
  public final Map<String, Ponto> lugarDaObra = new LinkedHashMap<>();
  public final List<Frente> frentes = new ArrayList<>();
  public final List<Mato> mato = new ArrayList<>();
  public final List<Casa> vilaCasas = new ArrayList<>();
  public final List<Pessoa> gente = new ArrayList<>();
  public final List<Pessoa> tropa = new ArrayList<>();
  public final List<Carro> carros = new ArrayList<>();
  public final List<Canteiro> canteiros = new ArrayList<>();
  /** As obras de pé, na ordem em que ficaram prontas. */
  public final Set<String> feitas = new LinkedHashSet<>();
  /** Tecnologias da campanha (as que já vieram e as conquistadas aqui). */
  public final Set<String> tecnologias = new LinkedHashSet<>();
  private final Set<Long> exploradas = new HashSet<>();

  public double elapsed;
  public double madeira = INICIAL_MADEIRA, alimento = INICIAL_ALIMENTO, ferro = INICIAL_FERRO;
  public Intensidade intensidade = Intensidade.BRANDA;
  public int desertaram;
  public boolean descobriuBotelho;
  public boolean fome, jaPassouFome;
  public double paciencia = 1;
  private double proximaSaida = Double.NaN;
  /** "vitoria", "derrota" ou null enquanto a fase corre. */
  public String resultado;
  public Aviso aviso;

  private long sorte = 1;

  /** O gerador do montarMundo: congruencial, semente 1. */
  private double sorte() {
    sorte = (sorte * 9301 + 49297) % 233280;
    return sorte / 233280.0;
  }

  public Fase1() {
    this(Set.of());
  }

  /** @param tecnologias as que a campanha já tem (lerTecnologias, no create) */
  public Fase1(Set<String> tecnologias) {
    this(tecnologias, 1);
  }

  /**
   * Um mundo de outra semente. O jogo só tem a semente 1 — é a que o
   * jogador vê —; as outras existem para medir o equilíbrio da fase em mais
   * de um mundo (docs/FASES-DA-CAMPANHA.md, 15.8), onde uma semente só não
   * separa a política do mundo.
   */
  public Fase1(Set<String> tecnologias, long semente) {
    this.sorte = semente;
    this.tecnologias.addAll(tecnologias);

    // ------ montarMundo
    vila = new Ponto(WORLD_W - 260, WORLD_H * 0.52);
    eixoY = WORLD_H * 0.52;
    acampamento = new Ponto(vila.x - 60, eixoY);
    estradaAte = vila.x - 620;
    sitio = new Ponto(1380, eixoY);
    for (int ix = 0; ix < OBRAS.size(); ix++) {
      lugarDaObra.put(OBRAS.get(ix).id(), new Ponto(
          sitio.x + 55 + Math.floor(ix / 2) * 72,
          sitio.y + ((ix % 2) != 0 ? 1 : -1) * 78));
    }
    vilaX0 = estradaAte;

    int i;
    for (i = 0; i < 4; i++) naFaixa(true, i % 6, 200 + Math.round(sorte() * 70), estradaAte + 60, vila.x - 200);
    for (i = 0; i < 3; i++) naFaixa(false, i % 6, 190 + Math.round(sorte() * 70), estradaAte + 60, vila.x - 200);
    for (i = 0; i < 9; i++) naFaixa(true, i % 6, 250 + Math.round(sorte() * 150), sitio.x - 20, sitio.x + 420);
    for (i = 0; i < 11; i++) naFaixa(false, i % 6, 240 + Math.round(sorte() * 150), sitio.x - 20, sitio.x + 420);
    for (i = 0; i < 6; i++) naFaixa(true, i % 6, 230 + Math.round(sorte() * 140), sitio.x + 520, estradaAte - 40);
    for (i = 0; i < 6; i++) naFaixa(false, i % 6, 220 + Math.round(sorte() * 130), sitio.x + 520, estradaAte - 40);

    for (i = 0; i < DENSIDADE_MATO; i++) {
      double mx = sorte() * WORLD_W;
      double my = sorte() * WORLD_H;
      boolean aberto = mx > estradaAte && Math.abs(my - eixoY) < CORREDOR;
      if (aberto && sorte() > 0.12) continue;
      String tipo = sorte() < 0.58 ? "araucaria" : (sorte() < 0.6 ? "pinheiro" : "arbusto");
      double h = 20 + sorte() * 30;
      mato.add(new Mato(mx, my, tipo, h, i % 6));
    }

    for (i = 0; i < 9; i++) {
      vilaCasas.add(new Casa(
          vila.x - 120 + (i % 5) * 62 + (i > 4 ? 26 : 0),
          eixoY + (i % 2 != 0 ? 1 : -1) * (74 + Math.floor(i / 2) * 11),
          false, i % 4));
    }
    vilaCasas.add(new Casa(vila.x + 40, eixoY - 10, true, 0));

    double bx = sitio.x + 300 + sorte() * 700;
    double lado = sorte() < 0.5 ? -1 : 1;
    botelho = new Ponto(bx, eixoY + lado * (CORREDOR + 90 + sorte() * 140));

    for (double vx = estradaAte - 40; vx < WORLD_W; vx += 70) revelar(vx, eixoY, CORREDOR + 40);

    // ------ montarGente
    int k = 0;
    for (i = 0; i < DEGREDADOS; i++) gente.add(pessoa("degredado", k++));
    for (i = 0; i < VOLUNTARIOS; i++) gente.add(pessoa("voluntario", k++));
    for (i = 0; i < ESCOLTA_KIND.length; i++) {
      for (int j = 0; j < ESCOLTA_QUANTOS[i]; j++) tropa.add(soldado(ESCOLTA_KIND[i], k++, i, j));
    }
    for (i = 0; i < CARROS; i++) {
      carros.add(new Carro(i, vila.x - 40 - i * 62, eixoY + ((i % 2) != 0 ? 26 : -22)));
    }
  }

  private int proximaFrente;

  private void naFaixa(boolean madeira, int variante, double resta, double xmin, double xmax) {
    double x = xmin + sorte() * (xmax - xmin);
    double y = eixoY + (sorte() - 0.5) * CORREDOR * 1.75;
    frentes.add(new Frente(proximaFrente++, madeira, x,
        Math.max(70, Math.min(WORLD_H - 70, y)), resta, variante));
  }

  private Pessoa pessoa(String classe, int i) {
    double dx = -10 - Math.floor(i / 4) * 26;
    double dy = ((i % 4) - 1.5) * 26;
    return new Pessoa(i, classe, null, true, dx, dy, acampamento.x + dx, eixoY + dy,
        REVOLTA_LIMITE + (i * 37 % REVOLTA_FOLGA));
  }

  private Pessoa soldado(String kind, int id, int fila, int n) {
    double x = acampamento.x + 40 - fila * 46 + (n % 3) * 15;
    double y = eixoY + ((n % 2) != 0 ? 1 : -1) * (34 + Math.floor(n / 2) * 19);
    double pdx = 40 - fila * 46 + (n % 3) * 15;
    double pdy = ((n % 2) != 0 ? 1 : -1) * (34 + Math.floor(n / 2) * 19);
    return new Pessoa(id, "tropa", kind, false, pdx, pdy, x, y, Double.POSITIVE_INFINITY);
  }

  // ------------------------------------------------------------ consultas

  /** Toda a gente: quem trabalha e quem acompanha, nessa ordem. */
  public List<Pessoa> todos() {
    List<Pessoa> l = new ArrayList<>(gente);
    l.addAll(tropa);
    return l;
  }

  public Pessoa pessoaPorId(int id) {
    for (Pessoa u : gente) if (u.id == id) return u;
    for (Pessoa u : tropa) if (u.id == id) return u;
    return null;
  }

  public Frente frentePorId(int id) {
    for (Frente f : frentes) if (f.id == id) return f;
    return null;
  }

  /** Quem trabalha e está vivo. */
  public List<Pessoa> vivos() {
    List<Pessoa> l = new ArrayList<>();
    for (Pessoa u : gente) if (u.viva) l.add(u);
    return l;
  }

  public int bocas() {
    int n = 0;
    for (Pessoa u : gente) if (u.viva) n++;
    for (Pessoa u : tropa) if (u.viva) n++;
    return n;
  }

  public double reservaAlimento() {
    return bocas() * intensidade.bocas * RACAO * 60000 * RESERVA_MINUTOS;
  }

  public boolean acessivel(double x, double y) {
    return x > estradaAte - 30 && Math.abs(y - eixoY) < CORREDOR;
  }

  private Ponto puxarParaFaixa(double x, double y) {
    return new Ponto(Math.max(x, estradaAte + 10),
        Math.max(eixoY - CORREDOR + 14, Math.min(eixoY + CORREDOR - 14, y)));
  }

  private static long chave(long i, long j) {
    return (i << 32) ^ (j & 0xffffffffL);
  }

  public void revelar(double x, double y, double raio) {
    double c = CELULA;
    long i0 = (long) Math.floor((x - raio) / c), i1 = (long) Math.floor((x + raio) / c);
    long j0 = (long) Math.floor((y - raio) / c), j1 = (long) Math.floor((y + raio) / c);
    for (long i = i0; i <= i1; i++) {
      for (long j = j0; j <= j1; j++) {
        double cx = (i + 0.5) * c, cy = (j + 0.5) * c;
        if (Caminho.hypot(cx - x, cy - y) <= raio) exploradas.add(chave(i, j));
      }
    }
  }

  public boolean explorado(double x, double y) {
    return exploradas.contains(chave((long) Math.floor(x / CELULA), (long) Math.floor(y / CELULA)));
  }

  /** A célula (i, j) da névoa já foi vista? */
  public boolean exploradaCelula(int i, int j) {
    return exploradas.contains(chave(i, j));
  }

  public int quantasExploradas() {
    return exploradas.size();
  }

  public Ponto pontaEstrada() {
    return new Ponto(estradaAte, eixoY);
  }

  public boolean chegouAoSitio() {
    return estradaAte <= sitio.x;
  }

  public double passo() {
    double mult = tecnologias.contains("ferraduras") ? BONUS_FERRADURAS : 1;
    return PASSO_BASE * mult * intensidade.ritmo;
  }

  // ---------------------------------------------------------------- o passo

  /** Um quadro, na ordem do passoDoJogo: gente, ração, ânimo, fim. */
  public void passo(double delta) {
    if (resultado != null) return;
    double dt = Math.min(delta, 48);
    elapsed += dt;
    passoGente(dt);
    racao(dt);
    animo(dt);
    conferirFim();
  }

  private boolean andar(Pessoa u, Ponto alvo, double dt) {
    return andar(u, alvo.x, alvo.y, dt);
  }

  private boolean andar(Pessoa u, double ax, double ay, double dt) {
    double d = Caminho.hypot(ax - u.x, ay - u.y);
    if (d < 1) return true;
    double p = Math.min(passo() * dt, d);
    double nx = u.x + (ax - u.x) / d * p;
    double ny = u.y + (ay - u.y) / d * p;
    if (!acessivel(nx, ny)) {
      if (u.explorarAte != null && u.carga == 0) {
        nx = u.x + (nx - u.x) * PASSO_MATO;
        ny = u.y + (ny - u.y) * PASSO_MATO;
      } else {
        Ponto dentro = puxarParaFaixa(nx, ny);
        nx = dentro.x;
        ny = dentro.y;
        // INALCANÇÁVEL, no jogo e aqui: o passo nunca passa de 2,5 px e a
        // faixa devolve 14 px para dentro, então ninguém "encosta". Quem
        // carrega e é mandado ao mato fica oscilando na beira, com a carga,
        // até outra ordem (medido no espelho, partida "ruina"). É do jogo.
        if (Caminho.hypot(nx - u.x, ny - u.y) < 0.4) return true;
      }
    }
    u.x = nx;
    u.y = ny;
    revelar(u.x, u.y, u.explorarAte != null ? RAIO_EXPLORA : RAIO_VISTA);
    return false;
  }

  private Canteiro canteiroPara(Pessoa u) {
    if (u.obra != null) {
      for (Canteiro k : canteiros) {
        if (k.id.equals(u.obra) && k.feito < k.esforco) return k;
      }
      u.obra = null;
    }
    Canteiro melhor = null;
    double custo = Double.POSITIVE_INFINITY;
    for (Canteiro k : canteiros) {
      if (k.feito >= k.esforco) continue;
      Ponto lug = lugarDaObra.get(k.id);
      double c = Caminho.hypot(lug.x - u.x, lug.y - u.y) - k.feito / k.esforco * 500;
      if (c < custo) {
        custo = c;
        melhor = k;
      }
    }
    return melhor;
  }

  private void levantarObra(Pessoa u, Canteiro k, double dt, double fator) {
    Ponto lug = lugarDaObra.get(k.id);
    if (Caminho.hypot(lug.x - u.x, lug.y - u.y) > OBRA_ALCANCE) {
      andar(u, lug, dt);
      return;
    }
    k.feito += dt * fator;
    if (k.feito >= k.esforco) {
      feitas.add(k.id);
      aviso = new Aviso("f1.obraPronta", obraPorId(k.id).nome() + " de pé.", elapsed);
    }
  }

  private void baterPicada(Pessoa u, double dt, double fator) {
    Ponto ponta = pontaEstrada();
    if (Caminho.hypot(ponta.x - u.x, ponta.y - u.y) > ESTRADA_ALCANCE) {
      andar(u, ponta.x + 26, ponta.y, dt);
      return;
    }
    u.cd -= dt * fator;
    if (u.cd <= 0) {
      u.cd = ESTRADA_TEMPO;
      if (chegouAoSitio()) {
        u.naEstrada = false;
        return;
      }
      estradaAte -= ESTRADA_AVANCO;
      madeira += ESTRADA_MADEIRA;
      revelar(estradaAte, eixoY, CORREDOR + 40);
      if (chegouAoSitio()) {
        estradaAte = sitio.x;
        for (Pessoa o : gente) {
          o.frente = -1;
          o.mandado = false;
          o.naEstrada = false;
          o.comVaga = false;
        }
        aviso = new Aviso("f1.chegouSitio",
            "A estrada chegou ao sítio: aqui se levanta São Felipe.", elapsed);
      }
    }
  }

  private boolean procurar(Pessoa u) {
    Frente melhor = null;
    double custo = Double.POSITIVE_INFINITY;
    boolean faltaComida = alimento < reservaAlimento();
    for (Frente f : frentes) {
      if (f.resta <= 0 || !explorado(f.x, f.y)) continue;
      if (!acessivel(f.x, f.y)) continue;
      int ocupados = 0;
      for (Pessoa o : gente) if (o.viva && o.frente == f.id) ocupados++;
      double c = Caminho.hypot(f.x - u.x, f.y - u.y) + ocupados * 190;
      if ((!f.madeira) == faltaComida) c -= 420;
      if (c < custo) {
        custo = c;
        melhor = f;
      }
    }
    if (melhor != null) {
      u.frente = melhor.id;
      return true;
    }
    return false;
  }

  private void passoGente(double dt) {
    double fator = intensidade.ritmo;

    double alvoAcamp = chegouAoSitio() ? sitio.x : Math.max(sitio.x, estradaAte + 190);
    if (acampamento.x > alvoAcamp) {
      double v = marchaInicial ? passo() * 0.92 : 0.02;
      acampamento.x = Math.max(alvoAcamp, acampamento.x - v * dt);
    }
    if (marchaInicial && acampamento.x <= alvoAcamp + 2) {
      marchaInicial = false;
      aviso = new Aviso("f1.chegouBoca",
          "A coluna chegou à boca do sertão: daqui em diante é picada.", elapsed);
    }

    for (Pessoa u : tropa) {
      if (!u.viva) continue;
      // a escolta vai olhar, mas não confere a ruína ao chegar: só o laço
      // de quem trabalha confere. É do jogo (espelho, partida "ruina").
      if (u.explorarAte != null) {
        if (andar(u, u.explorarAte, dt)) u.explorarAte = null;
        continue;
      }
      andar(u, acampamento.x + u.postoDx, eixoY + u.postoDy, dt);
    }

    for (int i = 0; i < carros.size(); i++) {
      Carro c = carros.get(i);
      double ax = acampamento.x + 70 + i * 58, ay = eixoY + ((i % 2) != 0 ? 26 : -22);
      double d = Caminho.hypot(ax - c.x, ay - c.y);
      if (d > 2) {
        double pp = Math.min(PASSO_BASE * 0.8 * dt, d);
        c.x += (ax - c.x) / d * pp;
        c.y += (ay - c.y) / d * pp;
      }
    }

    List<Pessoa> naPicada = new ArrayList<>();
    for (Pessoa u : gente) if (u.viva && u.naEstrada && u.carga <= 0) naPicada.add(u);
    // o sort do V8 é estável (TimSort), como o List.sort
    naPicada.sort(Comparator.comparingDouble(u -> Math.abs(u.x - estradaAte)));
    for (int i = 0; i < naPicada.size(); i++) naPicada.get(i).comVaga = i < ESTRADA_VAGAS;

    if (!chegouAoSitio() && !marchaInicial) {
      int quantos = naPicada.size();
      if (quantos < QUOTA_ESTRADA) {
        for (Pessoa u : gente) {
          if (quantos >= QUOTA_ESTRADA) break;
          if (!u.viva || u.naEstrada || u.carga > 0 || u.mandado) continue;
          u.naEstrada = true;
          u.comVaga = true;
          u.frente = -1;
          quantos++;
        }
      }
    } else {
      for (Pessoa u : gente) {
        u.naEstrada = false;
        u.comVaga = false;
      }
    }

    for (Pessoa u : gente) {
      if (!u.viva) continue;

      if (marchaInicial && !u.mandado && u.explorarAte == null && !u.naEstrada) {
        andar(u, acampamento.x + u.postoDx, eixoY + u.postoDy, dt);
        continue;
      }

      if (u.naEstrada && u.comVaga && u.carga <= 0) {
        baterPicada(u, dt, fator);
        continue;
      }

      if (u.carga <= 0 && !(alimento < reservaAlimento() && u.id % 2 == 0)) {
        Canteiro k = canteiroPara(u);
        if (k != null) {
          levantarObra(u, k, dt, fator);
          continue;
        }
      }

      if (u.explorarAte != null) {
        if (andar(u, u.explorarAte, dt)) {
          u.explorarAte = null;
          if (!descobriuBotelho && Caminho.hypot(u.x - botelho.x, u.y - botelho.y) < 190) {
            descobriuBotelho = true;
            madeira += 60;
            revelar(botelho.x, botelho.y, 520);
            aviso = new Aviso("f1.achouBotelho",
                "Caminho de Botelho encontrado — a picada de 1771, e madeira já cortada.", elapsed);
          }
        }
        continue;
      }

      if (u.carga > 0) {
        if (andar(u, acampamento, dt)
            || Caminho.hypot(u.x - acampamento.x, u.y - acampamento.y) < RAIO_ENTREGA) {
          if (u.cargaMadeira) madeira += u.carga;
          else alimento += u.carga;
          u.carga = 0;
          u.cargaMadeira = false;
        }
        continue;
      }

      if (u.frente < 0) u.mandado = false;
      if (u.frente < 0 && !procurar(u)) {
        if (!chegouAoSitio()) {
          baterPicada(u, dt, fator);
          continue;
        }
        andar(u, acampamento, dt);
        continue;
      }

      Frente f = frentePorId(u.frente);
      if (f == null || f.resta <= 0) {
        u.frente = -1;
        u.mandado = false;
        continue;
      }

      Trabalho reg = f.madeira ? TRABALHO_MADEIRA : TRABALHO_ALIMENTO;
      if (Caminho.hypot(f.x - u.x, f.y - u.y) > reg.alcance()) {
        andar(u, f.x, f.y, dt);
        continue;
      }

      u.cd -= dt * fator;
      if (u.cd <= 0) {
        double leva = Math.min(reg.porViagem(), f.resta);
        f.resta -= leva;
        u.carga = leva;
        u.cargaMadeira = f.madeira;
        u.cd = reg.tempo();
      }
    }
  }

  private void racao(double dt) {
    double bocas = bocas() * intensidade.bocas;
    alimento = Math.max(0, alimento - bocas * RACAO * dt);
    fome = bocas > 0 && alimento <= 0;
    if (fome) jaPassouFome = true;
  }

  private void animo(double dt) {
    double ganho = intensidade.revolta + (fome ? REVOLTA_FOME : 0);
    for (Pessoa u : gente) {
      if (!u.viva || !u.classe.equals("degredado")) continue;
      u.revolta += ganho * dt;
      if (u.revolta < 0) u.revolta = 0;
      if (u.revolta >= u.limite) {
        u.viva = false;
        desertaram++;
        aviso = new Aviso("f1.desertou", "Um degredado desertou. Não volta.", elapsed);
      }
    }

    paciencia = Math.max(0, 1 - elapsed / PACIENCIA_MS);
    if (Double.isNaN(proximaSaida)) proximaSaida = PACIENCIA_MS;
    if (paciencia <= 0 && elapsed >= proximaSaida) {
      Pessoa vol = null;
      for (Pessoa u : gente) {
        if (u.viva && u.classe.equals("voluntario")) {
          vol = u;
          break;
        }
      }
      proximaSaida = elapsed + INTERVALO_SAIDA;
      if (vol != null) {
        vol.viva = false;
        desertaram++;
        aviso = new Aviso("f1.voluntarioFoi",
            "Um voluntário desistiu: a terra prometida está longe demais.", elapsed);
      }
    }
  }

  private void conferirFim() {
    int n = 0;
    for (Obra o : OBRAS) if (feitas.contains(o.id())) n++;
    if (n == OBRAS.size()) {
      resultado = "vitoria";
      return;
    }
    if (vivos().isEmpty()) resultado = "derrota";
  }

  /**
   * O IMPASSE: nenhuma frente explorada ainda rende, e o que está guardado
   * não paga a obra mais barata que falta. O painel avisa.
   */
  public boolean semOndeTrabalhar() {
    for (Frente f : frentes) if (f.resta > 0 && explorado(f.x, f.y)) return false;
    for (Obra o : OBRAS) {
      if (!feitas.contains(o.id()) && madeira >= o.madeira() && alimento >= o.alimento()) return false;
    }
    return true;
  }

  // ---------------------------------------------------------------- o painel

  public static Obra obraPorId(String id) {
    for (Obra o : OBRAS) if (o.id().equals(id)) return o;
    return null;
  }

  /** O canteiro desta obra, se foi encomendada e ainda não acabou. */
  public Canteiro canteiroDe(String id) {
    for (Canteiro k : canteiros) if (k.id.equals(id) && k.feito < k.esforco) return k;
    return null;
  }

  public boolean podeObra(Obra o) {
    return chegouAoSitio() && !feitas.contains(o.id()) && canteiroDe(o.id()) == null
        && madeira >= o.madeira() && alimento >= o.alimento();
  }

  /** Encomenda a obra: paga o material e abre o canteiro. */
  public boolean construir(Obra o) {
    if (!podeObra(o)) return false;
    madeira -= o.madeira();
    alimento -= o.alimento();
    canteiros.add(new Canteiro(o.id(), o.madeira() * ESFORCO_POR_MADEIRA));
    return true;
  }

  public boolean podeTec(Tecnologia t) {
    return feitas.contains("ferraria") && !tecnologias.contains(t.id())
        && ferro >= t.ferro() && madeira >= t.madeira() && alimento >= t.alimento();
  }

  /** Conquista a tecnologia. Quem guarda na campanha é quem chama. */
  public boolean conquistar(Tecnologia t) {
    if (!podeTec(t)) return false;
    ferro -= t.ferro();
    madeira -= t.madeira();
    alimento -= t.alimento();
    tecnologias.add(t.id());
    return true;
  }

  // ---------------------------------------------------------------- as ordens

  /**
   * A ORDEM DO JOGADOR, como o {@code ordenar} do jogo, com o que o clique
   * acertou já resolvido: o ponto do mundo, a frente debaixo do cursor e o
   * canteiro debaixo do cursor (o motor faz os testes de tela).
   *
   * @param armado "explorar", "construir" ou null — o botão do rodapé
   * @return o tipo da marca de ordem ("trabalho", "estrada", "ir"), ou null
   */
  public String ordenar(double mx, double my, Frente f, Canteiro noClique, List<Pessoa> escolhidos,
                        String armado) {
    if (escolhidos.isEmpty()) return null;
    if ("explorar".equals(armado)) {
      f = null;
    } else if ("construir".equals(armado)) {
      Canteiro alvo = noClique != null ? noClique : canteiroMaisPerto(mx, my);
      if (alvo != null) {
        for (Pessoa u : escolhidos) {
          if (!u.trabalha) continue;
          u.explorarAte = null;
          u.frente = -1;
          u.naEstrada = false;
          u.obra = alvo.id;
        }
        marcaOrdem = new Marca(lugarDaObra.get(alvo.id).x, lugarDaObra.get(alvo.id).y, elapsed, "trabalho");
        return "trabalho";
      }
    }

    Ponto ponta = pontaEstrada();
    if (f == null && !chegouAoSitio() && Caminho.hypot(mx - ponta.x, my - ponta.y) < 150) {
      for (Pessoa u : escolhidos) {
        if (!u.trabalha) continue;
        u.explorarAte = null;
        u.frente = -1;
        u.mandado = false;
        u.obra = null;
        u.naEstrada = true;
      }
      marcaOrdem = new Marca(ponta.x, ponta.y, elapsed, "estrada");
      return "estrada";
    }

    if (noClique != null) {
      for (Pessoa u : escolhidos) {
        if (!u.trabalha) continue;
        u.explorarAte = null;
        u.frente = -1;
        u.naEstrada = false;
        u.obra = noClique.id;
      }
      Ponto lug = lugarDaObra.get(noClique.id);
      marcaOrdem = new Marca(lug.x, lug.y, elapsed, "trabalho");
      return "trabalho";
    }

    if (f != null) {
      for (Pessoa u : escolhidos) {
        if (!u.trabalha) continue;
        u.explorarAte = null;
        u.obra = null;
        u.frente = f.id;
        u.mandado = true;
        u.naEstrada = false;
      }
      marcaOrdem = new Marca(f.x, f.y, elapsed, "trabalho");
      return "trabalho";
    }

    for (int i = 0; i < escolhidos.size(); i++) {
      Pessoa u = escolhidos.get(i);
      double ang = ((double) i / Math.max(1, escolhidos.size())) * Math.PI * 2;
      u.explorarAte = new Ponto(mx + Trig.cos(ang) * (i != 0 ? 26 : 0),
          my + Trig.sin(ang) * (i != 0 ? 18 : 0));
      u.frente = -1;
      u.mandado = false;
      u.naEstrada = false;
      u.obra = null;
    }
    marcaOrdem = new Marca(mx, my, elapsed, "ir");
    return "ir";
  }

  // ------------------------------------------------- as ordens do rodapé
  // Os botões da ficha mexem direto em quem está marcado, como no jogo
  // (mostrarRodape e montarObrasNoRodape). Cada uma é cópia do handler.

  /** "Erguer" na lista de obras: encomenda e põe a turma marcada nela. */
  public boolean erguer(Obra o, List<Pessoa> sel) {
    if (!podeObra(o)) return false;
    construir(o);
    for (Pessoa u : sel) {
      if (!u.trabalha) continue;
      u.explorarAte = null;
      u.frente = -1;
      u.naEstrada = false;
      u.obra = o.id();
    }
    Ponto lug = lugarDaObra.get(o.id());
    marcaOrdem = new Marca(lug.x, lug.y, elapsed, "trabalho");
    return true;
  }

  /** "Picada": a turma marcada vai à ponta da estrada (sem largar o mandado). */
  public void picada(List<Pessoa> sel) {
    for (Pessoa u : sel) {
      if (!u.trabalha) continue;
      u.explorarAte = null;
      u.frente = -1;
      u.obra = null;
      u.naEstrada = true;
    }
    Ponto pt = pontaEstrada();
    marcaOrdem = new Marca(pt.x, pt.y, elapsed, "estrada");
  }

  /** "Ao serviço": devolve a turma ao trabalho que ela mesma achar. */
  public void aoServico(List<Pessoa> sel) {
    for (Pessoa u : sel) {
      if (!u.trabalha) continue;
      u.explorarAte = null;
      u.obra = null;
      u.naEstrada = false;
      u.frente = -1;
      u.mandado = false;
    }
  }

  /** "Ao posto": a escolta volta ao lugar dela na coluna. */
  public void aoPosto(List<Pessoa> sel) {
    for (Pessoa u : sel) if (u.tropa()) u.explorarAte = null;
  }

  /**
   * O canteiro que esta pessoa levantaria agora — a ficha usa para contar
   * quem está na obra. Como no jogo, larga a ordem de uma obra que acabou.
   */
  public Canteiro canteiroDaPessoa(Pessoa u) {
    return canteiroPara(u);
  }

  /** O anel que abre no ponto da ordem, para o clique devolver sinal. */
  public record Marca(double x, double y, double em, String tipo) {}

  public Marca marcaOrdem;

  public Canteiro canteiroMaisPerto(double mx, double my) {
    Canteiro melhor = null;
    double perto = Double.POSITIVE_INFINITY;
    for (Canteiro k : canteiros) {
      if (k.feito >= k.esforco) continue;
      Ponto lug = lugarDaObra.get(k.id);
      double d = Caminho.hypot(lug.x - mx, lug.y - my);
      if (d < perto) {
        perto = d;
        melhor = k;
      }
    }
    return melhor;
  }

  // ------------------------------------------------------------ a projeção

  public static double projX(double lx, double ly) {
    return ISO_OX + (lx - ly) * ISO_KX;
  }

  public static double projY(double lx, double ly) {
    return ISO_OY + (lx + ly) * ISO_KY;
  }
}
