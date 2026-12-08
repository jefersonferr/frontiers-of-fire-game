package fronteiras.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A PARTIDA DO NÚCLEO CONTRA A PARTIDA DO JOGO.
 *
 * <p>A fixture {@code partida.txt} foi gravada pelo
 * {@code tools/espelho-partida.mjs} chamando o update() DO JOGO quadro a
 * quadro, só com o desenho desligado: fogueiras, ração e fome, a produção
 * da máquina (a aldeia forma gente e manda para o portão), formação nos
 * prédios, vista, alarme, impaciência, stepUnit, espaço pessoal e o
 * desfecho. Aqui cada partida é refeita com {@link Batalha#passo()} — o
 * mesmo passo que o motor do desktop chama — e comparada em cada amostra:
 * cada unidade (inclusive as que nasceram), muralha, névoa, alarme,
 * ordens, os quatro estoques, a fome de cada lado e o desfecho, no mesmo
 * quadro. Tolerância zero.
 *
 * <p>Todo mundo está na partida: padre, pajé e os civis da aldeia também. A
 * partida "ordens" dá ordens do jogador no meio — abrir o portão, plantar
 * duas roças, mandar o capelão à catequese e a tratar feridos (que ele
 * nunca alcança: fica preso perto da aldeia e depois na margem do rio,
 * como no jogo). A partida "cura" fere um soldado de propósito, com o
 * capelão ao lado, para a cura acontecer.
 */
class PartidaEspelhoTest {

  private static double num(String s) {
    return switch (s) {
      case "inf" -> Double.POSITIVE_INFINITY;
      case "nan" -> Double.NaN;
      default -> Double.parseDouble(s);
    };
  }

  private static Lado lado(String chave) {
    for (Lado l : Lado.values()) if (l.chaveJs().equals(chave)) return l;
    throw new IllegalArgumentException(chave);
  }

  /** Uma partida gravada: a batalha montada e o que o jogo registrou dela. */
  private static final class Partida {
    String nome;
    Batalha b;
    final Map<Integer, Unidade> porId = new LinkedHashMap<>();
    final Map<Integer, List<String[]>> amostras = new LinkedHashMap<>();
    final Map<Integer, String[]> muralha = new LinkedHashMap<>();
    final List<Double> sorteios = new ArrayList<>();
    int fimEm;
    String resultado;
    final Map<Integer, String[]> ordens = new LinkedHashMap<>();
    final Map<Integer, String[]> lobos = new LinkedHashMap<>();
  }

  private static final int SEMENTES = 40;

  /** As unidades vivas cujos ids vêm na ordem, a partir do campo n. */
  private static List<Unidade> sel(Batalha b, String[] o, int n) {
    java.util.Set<Integer> ids = new java.util.HashSet<>();
    for (int i = n; i < o.length; i++) ids.add(Integer.parseInt(o[i]));
    return b.unidades().stream().filter(u -> ids.contains(u.id()) && u.viva()).toList();
  }

  /**
   * As ordens do jogador, como o espelho as dá: plantar e abrir o portão
   * pelas funções do núcleo que traduzem as do jogo; cura e catequese pelas
   * que traduzem o clique.
   */
  private static void ordenar(Batalha b, String[] o) {
    Unidade padre = null;
    for (Unidade u : b.unidades()) if (u.tipo() == Tipo.PADRE && u.viva()) { padre = u; break; }
    switch (o[0]) {
      case "portao" -> b.abrirPortao(true);
      case "assalto" -> {
        Terreno t = b.caminho().terreno();
        for (Unidade u : b.unidades()) {
          if (u.viva() && u.lado() == Lado.KAINGANG && !u.daAldeia()
              && (u.tipo() == Tipo.KAINGANG || u.tipo() == Tipo.KAINGANG_ARQUEIRO)) {
            b.mandarIr(u, t.portaoX - 120, t.portaoY);
          }
        }
      }
      case "arqueiros" -> {
        Terreno t = b.caminho().terreno();
        for (Unidade u : b.unidades()) {
          if (u.viva() && u.lado() == Lado.KAINGANG && u.tipo() == Tipo.KAINGANG_ARQUEIRO) {
            b.mandarIr(u, t.portaoX - num(o[1]), t.portaoY);
          }
        }
      }
      case "cacar" -> {
        int i = Integer.parseInt(o[1]);
        if (i < b.lobos().size()) b.cacarLobo(b.lobos().get(i), sel(b, o, 2));
      }
      case "pescar" -> b.pescarEm(num(o[1]), num(o[2]), sel(b, o, 3));
      case "modo" -> b.marcarModoArvore(sel(b, o, 2), o[1]);
      case "arvore" -> {
        int id = Integer.parseInt(o[1]);
        b.caminho().terreno().obstaculos().stream().filter(x -> x.id() == id).findFirst()
            .ifPresent(ob -> b.colherArvore(ob, sel(b, o, 2)));
      }
      case "torre" -> b.construirTorre();
      case "quartel" -> b.construirQuartel();
      case "oca" -> b.construirOca();
      case "muralha" -> b.consertarMuralha();
      case "conserto" -> b.consertarTorre();
      case "espera" -> {
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        for (int i = 1; i < o.length; i++) ids.add(Integer.parseInt(o[i]));
        b.mudarPostura(b.unidades().stream().filter(u -> ids.contains(u.id())).toList(), true);
      }
      case "ferir" -> {
        int id = Integer.parseInt(o[1]);
        b.unidades().stream().filter(u -> u.id() == id).findFirst()
            .ifPresent(u -> u.definirVida(num(o[2])));
      }
      case "plantar" -> {
        int id = Integer.parseInt(o[1]);
        List<Unidade> quem = b.unidades().stream().filter(u -> u.id() == id && u.viva()).toList();
        b.mandarPlantar(quem, num(o[2]), num(o[3]));
      }
      case "catequese" -> {
        int id = Integer.parseInt(o[1]);
        Unidade alvo = b.unidades().stream().filter(u -> u.id() == id).findFirst().orElse(null);
        if (alvo != null) b.mandarCatequese(padre, alvo);
      }
      case "curar" -> {
        if (padre == null) return;
        final Unidade p0 = padre;
        Unidade alvo = b.unidades().stream().filter(u -> u.lado() == Lado.COLONIAL && u.viva()
            && u.vida() < u.vidaMaxima() && (u.tipo() == Tipo.SOLDADO || u.tipo() == Tipo.MILICIANO
            || u.tipo() == Tipo.DRAGAO) && b.podeSerCurado(u, p0)).findFirst().orElse(null);
        if (alvo != null) b.mandarCurar(padre, alvo);
      }
      default -> throw new IllegalArgumentException("ordem desconhecida: " + o[0]);
    }
  }

  private static double dt;
  private static int passos;

  private static List<Partida> ler() throws IOException {
    List<Partida> out = new ArrayList<>();
    try (InputStream in = PartidaEspelhoTest.class.getResourceAsStream("/partida.txt")) {
      assertNotNull(in, "partida.txt não está no classpath de teste");
      BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
      Partida pt = null;
      String linha;
      while ((linha = br.readLine()) != null) {
        String[] p = linha.trim().split("\\s+");
        if (linha.startsWith("# dt")) {
          dt = Double.parseDouble(p[2]);
          passos = Integer.parseInt(p[4]);
          continue;
        }
        if (linha.startsWith("#") || linha.isBlank()) continue;
        switch (p[0]) {
          case "partida" -> {
            pt = new Partida();
            pt.nome = p[1];
            Config pad = Config.padrao(1);
            // a herança: os oito medidores que o jogo usou, depois das espadas
            Heranca h = p.length > 18
                ? new Heranca(num(p[11]), num(p[12]), num(p[13]), num(p[14]), num(p[15]), num(p[16]),
                    num(p[17]), num(p[18]), "1".equals(p[10]))
                : Heranca.NEUTRA;
            pt.b = Batalha.vazia(new Config(pad.terreno(), lado(p[2]), pad.dificuldade(), 1,
                p.length > 9 && "1".equals(p[9])).comHeranca(h));
            pt.b.definirAssaltoPronto(num(p[3]));
            assertEquals(h.visao(), num(p[4]), 0, "visão da herança");
            pt.b.despensa(Lado.COLONIAL).definir(num(p[5]), num(p[6]));
            pt.b.despensa(Lado.KAINGANG).definir(num(p[7]), num(p[8]));
            // as sementes do fortim: o espelho põe 40 (dez talhões) em toda partida
            pt.b.despensa(Lado.COLONIAL).definirSementes(SEMENTES);
            out.add(pt);
          }
          case "u" -> {
            Unidade u = new Unidade(Integer.parseInt(p[1]), lado(p[3]), Tipo.porChaveJs(p[2]),
                num(p[4]), num(p[5]), num(p[7]));
            u.definirVida(num(p[6]));
            u.atk = num(p[8]);
            u.alcance = num(p[9]);
            u.velocidade = num(p[10]);
            u.recarga = num(p[11]);
            u.guarda = num(p[12]);
            u.postoX = num(p[13]);
            u.postoY = num(p[14]);
            u.escondida = "1".equals(p[15]);
            if ("1".equals(p[16])) u.marcarDaAldeia();
            u.chegadaMs = num(p[17]);
            u.avanco = num(p[18]);
            u.avancarParaX = num(p[19]);
            u.avancarParaY = num(p[20]);
            u.marchaAte = num(p[21]);
            u.tiros = Integer.parseInt(p[22]);
            // A FORJA DO JOGO, conferida: com as espadas, o dragão colonial
            // que o jogo criou tem o ataque que o núcleo daria (Batalha.forjar)
            if (u.tipo() == Tipo.DRAGAO && u.lado() == Lado.COLONIAL) {
              double esperado = pt.b.config().espadas()
                  ? Math.round(Tipo.DRAGAO.ataque() * Constantes.BONUS_ESPADAS) : Tipo.DRAGAO.ataque();
              assertEquals(esperado, u.atk, 0, pt.nome + ": ataque do dragão " + u.id());
            }
            u.perambulaX = num(p[23]);
            u.perambulaY = num(p[24]);
            pt.b.acrescentar(u);
            pt.porId.put(u.id(), u);
          }
          case "p" -> pt.amostras.computeIfAbsent(Integer.parseInt(p[1]), k -> new ArrayList<>()).add(p);
          case "m" -> pt.muralha.put(Integer.parseInt(p[1]), p);
          case "l" -> pt.lobos.put(Integer.parseInt(p[1]), p);
          case "o" -> pt.ordens.put(Integer.parseInt(p[1]),
              java.util.Arrays.copyOfRange(p, 2, p.length));
          case "fim" -> { pt.fimEm = Integer.parseInt(p[1]); pt.resultado = p[2]; }
          case "r" -> {
            for (int i = 1; i < p.length; i++) pt.sorteios.add(Double.parseDouble(p[i]));
          }
          default -> throw new IOException("linha inesperada: " + linha);
        }
      }
    }
    return out;
  }

  @Test
  @DisplayName("o passo do núcleo é o update() do jogo, partida inteira, amostra a amostra")
  void partida() throws IOException {
    List<Partida> partidas = ler();
    assertTrue(partidas.size() >= 10, "a fixture tem " + partidas.size() + " partidas");
    List<String> falhas = new ArrayList<>();
    for (Partida pt : partidas) {
      String f = rodar(pt);
      if (f != null) falhas.add(pt.nome + ": " + f);
    }
    assertTrue(falhas.isEmpty(), "o núcleo joga diferente do jogo:\n  " + String.join("\n  ", falhas));
  }

  private static String rodar(Partida pt) {
    Batalha b = pt.b;
    int[] proximo = {0};
    b.aleatorio = () -> {
      if (proximo[0] >= pt.sorteios.size()) throw new IllegalStateException("o núcleo sorteou mais que o jogo");
      return pt.sorteios.get(proximo[0]++);
    };
    b.escolherTrechoAlvo();
    List<Terreno.Trecho> trechos = b.caminho().terreno().muralha;

    String primeiro = null;
    double maior = 0;
    assertEquals(dt, Batalha.PASSO_MS * b.config().dificuldade().ritmo(), 0, "o passo de tempo");
    int ultimo = pt.fimEm > 0 ? pt.fimEm : passos;
    for (int k = 1; k <= ultimo && primeiro == null; k++) {
      String[] ordem = pt.ordens.get(k);
      if (ordem != null) ordenar(b, ordem);
      b.passo();
      List<String[]> aqui = pt.amostras.get(k);
      if (aqui == null) continue;
      for (String[] s : aqui) {
        Unidade u = null;
        for (Unidade o : b.unidades()) if (o.id() == Integer.parseInt(s[2])) u = o;
        if (u == null) {
          primeiro = "passo " + k + ": " + s[3] + " " + s[2] + " (" + s[4] + ") existe no jogo e não no núcleo";
          break;
        }
        if (!u.tipo().chaveJs().equals(s[3]) || !u.lado().chaveJs().equals(s[4])) {
          primeiro = "passo " + k + ": unidade " + s[2] + " é " + u.tipo().chaveJs() + " no núcleo e " + s[3] + " no jogo";
          break;
        }
        s = java.util.Arrays.copyOfRange(s, 2, s.length);
        s[2] = s[0];
        double erro = Math.hypot(u.x() - num(s[3]), u.y() - num(s[4]));
        maior = Math.max(maior, erro);
        boolean difere = erro > 0 || u.vida() != num(s[5]) || u.viva() != "1".equals(s[6])
            || u.escondida() != "1".equals(s[7]) || u.alvoId() != Integer.parseInt(s[8])
            // a guarda de quem nasceu no meio da partida e de quem voltou da surtida (a tensão herdada)
            || (s.length > 9 && !"nan".equals(s[9]) && u.guarda() != num(s[9]));
        if (difere) {
          primeiro = String.format("passo %d, %s %d: núcleo (%.6f, %.6f) vida %.3f %s%s alvo %d guarda %s; "
              + "jogo (%s, %s) vida %s %s%s alvo %s guarda %s", k, u.tipo().chaveJs(), u.id(), u.x(), u.y(),
              u.vida(), u.viva() ? "viva" : "morta", u.escondida() ? " escondida" : "", u.alvoId(), u.guarda(),
              s[3], s[4], s[5], "1".equals(s[6]) ? "viva" : "morta", "1".equals(s[7]) ? " escondida" : "",
              s[8], s.length > 9 ? s[9] : "-");
          break;
        }
      }
      String[] m = pt.muralha.get(k);
      if (m != null && primeiro == null) {
        for (int i = 0; i < trechos.size(); i++) {
          Terreno.Trecho seg = trechos.get(i);
          if (seg.hp != num(m[2 + 2 * i]) || seg.breached != "1".equals(m[3 + 2 * i])) {
            primeiro = "passo " + k + ", trecho " + i + ": núcleo " + seg.hp + ", jogo " + m[2 + 2 * i];
          }
        }
        int base = 2 + 2 * trechos.size();
        if (primeiro == null && (b.celulasExploradas() != Integer.parseInt(m[base])
            || b.alarmeDado() != "1".equals(m[base + 1])
            || b.ordensDeAssalto() != Integer.parseInt(m[base + 2]))) {
          primeiro = String.format("passo %d: núcleo %d células, alarme %s, %d ordens; jogo %s, %s, %s",
              k, b.celulasExploradas(), b.alarmeDado(), b.ordensDeAssalto(), m[base], m[base + 1], m[base + 2]);
        }
        Despensa dc = b.despensa(Lado.COLONIAL), dk = b.despensa(Lado.KAINGANG);
        double[] nucleo = {dc.alimento(), dc.madeira(), dk.alimento(), dk.madeira()};
        for (int i = 0; i < 4 && primeiro == null; i++) {
          if (nucleo[i] != num(m[base + 3 + i])) {
            primeiro = String.format("passo %d: estoque %d no núcleo %s, no jogo %s", k, i,
                nucleo[i], m[base + 3 + i]);
          }
        }
        if (primeiro == null && (dc.emFome() != "1".equals(m[base + 7])
            || dk.emFome() != "1".equals(m[base + 8]))) {
          primeiro = "passo " + k + ": fome difere (núcleo " + dc.emFome() + "/" + dk.emFome() + ")";
        }
        String res = b.desfecho() == Batalha.Desfecho.INDEFINIDO ? "-"
            : (b.desfecho() == Batalha.Desfecho.KAINGANG_ACABOU) == (b.config().lado() == Lado.COLONIAL)
                ? "vitoria" : "derrota";
        if (primeiro == null && !res.equals(m[base + 9])) {
          primeiro = "passo " + k + ": desfecho no núcleo " + res + ", no jogo " + m[base + 9];
        }
        if (primeiro == null && (dc.sementes() != Integer.parseInt(m[base + 10])
            || b.frentes().size() != Integer.parseInt(m[base + 11])
            || b.convertidos() != Integer.parseInt(m[base + 12]))) {
          primeiro = String.format("passo %d: núcleo %d sementes, %d frentes, %d convertidos; jogo %s, %s, %s",
              k, dc.sementes(), b.frentes().size(), b.convertidos(), m[base + 10], m[base + 11], m[base + 12]);
        }
        String[] l = pt.lobos.get(k);
        if (primeiro == null && l != null) {
          var ls = b.lobos();
          int barra = java.util.Arrays.asList(l).indexOf("|");
          if ((barra - 2) / 3 != ls.size()) {
            primeiro = "passo " + k + ": " + ls.size() + " lobos no núcleo, " + (barra - 2) / 3 + " no jogo";
          } else {
            for (int i = 0; i < ls.size() && primeiro == null; i++) {
              if (ls.get(i).x() != num(l[2 + 3 * i]) || ls.get(i).y() != num(l[3 + 3 * i])
                  || ls.get(i).dir() != num(l[4 + 3 * i])) {
                primeiro = "passo " + k + ": lobo " + i + " em " + ls.get(i).x() + " no núcleo, " + l[2 + 3 * i] + " no jogo";
              }
            }
          }
          // as frentes: soma das quantidades e das posições, na ordem da lista
          double qt = 0, sx = 0, sy = 0;
          for (Frente f : b.frentes()) { qt += f.quantidade(); sx += f.x(); sy += f.y(); }
          if (primeiro == null && (qt != num(l[barra + 2]) || sx != num(l[barra + 3]) || sy != num(l[barra + 4]))) {
            primeiro = String.format("passo %d: frentes somam %s / %s / %s no núcleo, %s / %s / %s no jogo",
                k, qt, sx, sy, l[barra + 2], l[barra + 3], l[barra + 4]);
          }
          if (primeiro == null && b.caminho().terreno().obstaculos().size() != Integer.parseInt(l[barra + 1])) {
            primeiro = "passo " + k + ": cenário com " + b.caminho().terreno().obstaculos().size()
                + " itens no núcleo, " + l[barra + 1] + " no jogo";
          }
        }
        if (primeiro == null && b.portaoAberto() != "1".equals(m[base + 13])) {
          primeiro = "passo " + k + ": portão " + (b.portaoAberto() ? "aberto" : "fechado") + " no núcleo";
        }
      }
    }
    if (primeiro == null && proximo[0] != pt.sorteios.size()) {
      primeiro = "o núcleo usou " + proximo[0] + " de " + pt.sorteios.size() + " sorteios";
    }
    long colonos = b.unidades().stream().filter(u -> u.viva() && u.lado() == Lado.COLONIAL
        && u.entraNaBatalha() && u.passo() > 0).count();
    long kaingang = b.unidades().stream().filter(u -> u.viva() && u.lado() == Lado.KAINGANG
        && u.entraNaBatalha() && u.passo() > 0).count();
    System.out.printf("  %-14s %d unidades, maior erro %.2e px; no fim, combatentes coloniais %d,"
        + " kaingang %d; alarme %s; %d ordem(ns) de assalto; %d sorteio(s); mortos de fome %d + %d%n",
        pt.nome, b.unidades().size(), maior, colonos, kaingang, b.alarmeDado(), b.ordensDeAssalto(),
        pt.sorteios.size(), b.mortosDeFome(Lado.COLONIAL), b.mortosDeFome(Lado.KAINGANG));
    return primeiro;
  }
}
