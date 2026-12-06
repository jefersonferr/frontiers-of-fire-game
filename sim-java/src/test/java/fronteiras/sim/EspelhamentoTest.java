package fronteiras.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * O GUARDA-CORPO CONTRA A SEGUNDA CÓPIA DOS NÚMEROS.
 *
 * <p>Este motor é uma cópia do modelo que o jogo em JavaScript executa, e
 * cópia de número é a coisa que mais apodrece num projeto: alguém mexe num
 * lado, esquece o outro, e daí em diante as medições do motor descrevem um
 * jogo que não existe.
 *
 * <p>A defesa é ler {@code cenas/06-batalha-atalaia.html} e comparar valor
 * por valor. Mexer num número no JS sem mexer aqui <b>quebra o build</b>, e
 * é exatamente isso que se quer: a divergência aparece na hora, não seis
 * meses depois numa conclusão errada.
 *
 * <p>O que este teste NÃO cobre está dito no fim da classe.
 */
class EspelhamentoTest {

  private static String js;

  @BeforeAll
  static void lerOJogo() throws IOException {
    Path cena = acharCena();
    js = Files.readString(cena);
    assertTrue(js.contains("const RACAO"), "a cena lida não parece ser a da batalha: " + cena);
  }

  /**
   * Sobe do diretório de trabalho até achar a cena. O teste roda com o cwd
   * em {@code sim-java/}, mas o Maven pode ser chamado da raiz do
   * repositório — então não dá para cravar um caminho relativo.
   */
  private static Path acharCena() {
    Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
    for (int i = 0; i < 6 && dir != null; i++, dir = dir.getParent()) {
      Path tentativa = dir.resolve("cenas/06-batalha-atalaia.html");
      if (Files.isRegularFile(tentativa)) return tentativa;
    }
    return fail("não achei cenas/06-batalha-atalaia.html subindo de "
        + System.getProperty("user.dir"));
  }

  // ------------------------------------------------------------------
  // constantes escalares
  // ------------------------------------------------------------------

  /** As constantes escalares que o motor usa, com o valor que ele usa. */
  private static Map<String, Double> espelhadas() {
    Map<String, Double> esperado = new LinkedHashMap<>();
    esperado.put("RACAO", Constantes.RACAO);
    esperado.put("FOME_DANO", Constantes.FOME_DANO);
    esperado.put("FOGUEIRA_CONSUMO", Constantes.FOGUEIRA_CONSUMO);
    esperado.put("CUSTO_TORRE", (double) Constantes.CUSTO_TORRE);
    esperado.put("CUSTO_MURALHA", (double) Constantes.CUSTO_MURALHA);
    esperado.put("CUSTO_CONSERTO_TORRE", (double) Constantes.CUSTO_CONSERTO_TORRE);
    esperado.put("CUSTO_QUARTEL", (double) Constantes.CUSTO_QUARTEL);
    esperado.put("CUSTO_OCA", (double) Constantes.CUSTO_OCA);
    esperado.put("CUSTO_SEMENTE", (double) Constantes.CUSTO_SEMENTE);
    esperado.put("MAX_OCAS_NOVAS", (double) Constantes.MAX_OCAS_NOVAS);
    esperado.put("ALCANCE_TRABALHO", Constantes.ALCANCE_TRABALHO);
    esperado.put("URGENCIA", Constantes.URGENCIA);
    esperado.put("ALDEIA_PASSO", Constantes.ALDEIA_PASSO);
    esperado.put("PESCA_NOVA", (double) Constantes.PESCA_NOVA);
    // Estas duas o motor já usava, pelo nome, sem que ninguém conferisse o
    // valor. Batiam por sorte; o inventário abaixo as encontrou.
    esperado.put("RIO_MEIA", Geometria.RIO_MEIA);
    esperado.put("RAIO_ENTREGA", Geometria.RAIO_ENTREGA);
    // o movimento (Caminho), desde o sprint 10
    esperado.put("SONDA_DESVIO", Constantes.SONDA_DESVIO);
    esperado.put("TEMPO_DESVIO", Constantes.TEMPO_DESVIO);
    esperado.put("VAU_VAO", Constantes.VAU_VAO);
    esperado.put("RAIO_UNIDADE", Constantes.RAIO_UNIDADE);
    esperado.put("RAIO_PESSOAL", Constantes.RAIO_PESSOAL);
    // o nascimento (Batalha.povoar), desde o sprint 11
    esperado.put("GUARDA_FORTIM", Constantes.GUARDA_FORTIM);
    esperado.put("MARCHA_PRAZO", Constantes.MARCHA_PRAZO);
    return esperado;
  }

  @Test
  @DisplayName("as constantes escalares batem com o JS")
  void escalares() {
    List<String> divergencias = new ArrayList<>();
    espelhadas().forEach((nome, valorJava) -> {
      Double valorJs = escalarDoJs(nome);
      if (valorJs == null) {
        divergencias.add(nome + ": não existe mais no JS");
      } else if (Math.abs(valorJs - valorJava) > 1e-12) {
        divergencias.add(nome + ": JS=" + valorJs + " Java=" + valorJava);
      }
    });
    assertTrue(divergencias.isEmpty(), () -> "números fora de sincronia:\n  "
        + String.join("\n  ", divergencias));
  }

  @Test
  @DisplayName("as reservas e os estoques iniciais da aldeia batem com o JS")
  void objetosDeConfiguracao() {
    assertEquals(campoDeObjeto("RESERVA", "madeira"), Constantes.RESERVA_MADEIRA, 1e-12);
    assertEquals(campoDeObjeto("RESERVA", "alimento"), Constantes.RESERVA_ALIMENTO, 1e-12);
    assertEquals(campoDeObjeto("ALDEIA_INICIAL", "alimento"),
        Constantes.ALDEIA_INICIAL_ALIMENTO, 1e-12);
    assertEquals(campoDeObjeto("ALDEIA_INICIAL", "madeira"),
        Constantes.ALDEIA_INICIAL_MADEIRA, 1e-12);
    assertEquals(campoDeObjeto("ALDEIA", "mulher"), Constantes.ALDEIA_MULHER, 1e-12);
    assertEquals(campoDeObjeto("ALDEIA", "crianca"), Constantes.ALDEIA_CRIANCA, 1e-12);
    assertEquals(campoDeObjeto("ALDEIA", "ocas"), Constantes.ALDEIA_OCAS, 1e-12);
    assertEquals(campoDeObjeto("ALDEIA", "coletores"), Constantes.ALDEIA_COLETORES, 1e-12);
  }


  // ------------------------------------------------------------------
  // inventário: TODA constante numérica do JS tem destino declarado
  // ------------------------------------------------------------------

  /**
   * Constantes de regra que o motor AINDA NÃO modela, com a fatia a que
   * pertencem. Estar aqui não é estar resolvido: é estar à vista. Quando a
   * fatia entrar no motor, a constante sai daqui e vai para espelhadas().
   */
  private static final Map<String, String> AINDA_NAO_MODELADAS = Map.ofEntries(
      Map.entry("CANHAO_TIROS", "combate: munição contada do canhão"),
      Map.entry("COBERTURA_PALICADA", "combate: paliçada como abrigo de tiro"),
      Map.entry("CORPO_A_CORPO", "combate: distância do corpo a corpo"),
      Map.entry("SEM_ACERTAR", "combate: desiste do alvo que não acerta"),
      Map.entry("REACAO_EXTRA", "IA da defesa: alcance extra de reação"),
      Map.entry("REACAO_TEMPO", "IA da defesa: quanto dura a reação"),
      Map.entry("ALARME_PERTO", "IA da defesa: distância do alarme"),
      Map.entry("IMPACIENCIA", "IA do assalto: quando a coluna parte"),
      Map.entry("CHEGOU_MARCHA", "IA do assalto: quando conta como chegada"),
      Map.entry("LOBO_RENDE", "fauna: alimento da caça ao lobo-guará"));

  /**
   * Constantes cujo valor entra no núcleo pelo TERRENO exportado do jogo
   * (terreno-batalha.txt), e não por constante Java: o raio do paiol, por
   * exemplo, vira o raio de um obstáculo. A guarda delas é a do espelho do
   * campo, que reexporta o terreno e falha se ele divergir.
   */
  private static final Map<String, String> VEM_DO_TERRENO = Map.ofEntries(
      Map.entry("RAIO_PAIOL", "raio do obstáculo do paiol, no terreno exportado"));

  /** Constantes que só existem para a tela — desenho e clique. */
  private static final Map<String, String> SO_DA_TELA = Map.ofEntries(
      Map.entry("ALTURA_PALICADA", "altura das peças da paliçada no desenho"),
      Map.entry("ALTURA_PORTAO", "altura do portão no desenho e no clique"),
      Map.entry("PASSO_ESTACA", "espaçamento das estacas no desenho"));

  /**
   * O TESTE QUE TERIA PEGADO O CANHÃO.
   *
   * <p>O commit "Seis tiros por canhão" pôs no JS a constante CANHAO_TIROS,
   * e este teste continuou verde — porque ele conferia uma lista escrita à
   * mão, e constante nova não entra na lista sozinha. Das 37 constantes
   * numéricas da batalha, 14 eram conferidas, e as outras 23 não tinham
   * destino declarado: nem espelhadas, nem dadas como fora do motor.
   *
   * <p>Agora toda constante numérica de topo do JS precisa estar em um de
   * três lugares — espelhada, ainda não modelada (com a fatia), ou só da
   * tela. Constante nova no JS quebra o build até alguém decidir onde ela
   * mora. E constante que sumiu do JS e continua classificada também
   * quebra, para a lista não apodrecer.
   */
  @Test
  @DisplayName("toda constante numérica do JS tem destino declarado")
  void inventario() {
    Pattern topo = Pattern.compile(
        "(?m)^  const ([A-Z][A-Z0-9_]*) = -?[\\d.]+(?: \\* [\\d.]+)*;");
    Matcher m = topo.matcher(js);
    java.util.Set<String> noJs = new java.util.TreeSet<>();
    while (m.find()) {
      noJs.add(m.group(1));
    }
    assertTrue(noJs.size() > 20, "o inventário leu poucas constantes (" + noJs.size()
        + ") — o padrão de leitura provavelmente quebrou");

    java.util.Set<String> classificadas = new java.util.TreeSet<>();
    classificadas.addAll(espelhadas().keySet());
    classificadas.addAll(AINDA_NAO_MODELADAS.keySet());
    classificadas.addAll(SO_DA_TELA.keySet());
    classificadas.addAll(VEM_DO_TERRENO.keySet());

    List<String> problemas = new ArrayList<>();
    for (String nome : noJs) {
      if (!classificadas.contains(nome)) {
        problemas.add(nome + ": está no JS e não tem destino — espelhe no motor, ou "
            + "declare em AINDA_NAO_MODELADAS (com a fatia), VEM_DO_TERRENO ou SO_DA_TELA");
      }
    }
    for (String nome : AINDA_NAO_MODELADAS.keySet()) {
      if (!noJs.contains(nome)) {
        problemas.add(nome + ": declarada como não modelada, mas não existe mais no JS");
      }
    }
    for (String nome : SO_DA_TELA.keySet()) {
      if (!noJs.contains(nome)) {
        problemas.add(nome + ": declarada como só da tela, mas não existe mais no JS");
      }
    }
    for (String nome : VEM_DO_TERRENO.keySet()) {
      if (!noJs.contains(nome)) {
        problemas.add(nome + ": declarada como vinda do terreno, mas não existe mais no JS");
      }
    }
    assertTrue(problemas.isEmpty(), () -> "inventário de constantes:\n  "
        + String.join("\n  ", problemas));
  }

  // ------------------------------------------------------------------
  // atributos de unidade
  // ------------------------------------------------------------------

  @Test
  @DisplayName("todo Tipo tem os mesmos atributos que KIND_STATS")
  void atributosDeUnidade() {
    List<String> divergencias = new ArrayList<>();
    for (Tipo t : Tipo.values()) {
      double[] js = statsDoJs(t.chaveJs());
      if (js == null) {
        divergencias.add(t.chaveJs() + ": não existe em KIND_STATS");
        continue;
      }
      confere(divergencias, t.chaveJs(), "hp", js[0], t.vida());
      confere(divergencias, t.chaveJs(), "atk", js[1], t.ataque());
      confere(divergencias, t.chaveJs(), "range", js[2], t.alcance());
      confere(divergencias, t.chaveJs(), "speed", js[3], t.passo());
      confere(divergencias, t.chaveJs(), "cooldown", js[4], t.recarga());
    }
    assertTrue(divergencias.isEmpty(), () -> "atributos fora de sincronia:\n  "
        + String.join("\n  ", divergencias));
  }

  // ------------------------------------------------------------------
  // receitas
  // ------------------------------------------------------------------

  @Test
  @DisplayName("as receitas de FORMACAO batem, prédio por prédio")
  void receitas() {
    Map<String, List<String>> doJs = formacaoDoJs();
    List<String> divergencias = new ArrayList<>();

    for (Tipo predio : Tipo.values()) {
      if (!predio.ehPredio()) continue;
      List<String> esperado = new ArrayList<>();
      for (Receita r : Receita.de(predio)) {
        esperado.add(r.forma().chaveJs() + "/" + r.alimento() + "/" + r.madeira()
            + "/" + r.tempoMs());
      }
      List<String> achado = doJs.get(predio.chaveJs());
      if (achado == null) {
        divergencias.add(predio.chaveJs() + ": não existe em FORMACAO");
      } else if (!achado.equals(esperado)) {
        divergencias.add(predio.chaveJs() + ": JS=" + achado + " Java=" + esperado);
      }
    }
    // e o contrário: prédio novo no JS que o motor ainda não conhece
    for (String chaveJs : doJs.keySet()) {
      boolean conhecido = Receita.predios().stream()
          .anyMatch(t -> t.chaveJs().equals(chaveJs));
      if (!conhecido) divergencias.add(chaveJs + ": existe no JS e não no motor");
    }
    assertTrue(divergencias.isEmpty(), () -> "receitas fora de sincronia:\n  "
        + String.join("\n  ", divergencias));
  }

  // ------------------------------------------------------------------
  // heranca das decisoes
  // ------------------------------------------------------------------

  @Test
  @DisplayName("as fórmulas dos estoques iniciais batem com heranca()")
  void estoquesIniciais() {
    assertTrue(js.contains("Math.round(suprimento * 4)"),
        "a fórmula do alimento inicial mudou no JS");
    assertTrue(js.contains("Math.round(60 + (100 - corte) * 3.0)"),
        "a fórmula da madeira inicial mudou no JS");
    assertTrue(js.contains("Math.max(4, Math.round(4 + suprimento / 6))"),
        "a fórmula da semente inicial mudou no JS");

    // e o caso padrão, que é o que o motor usa: todo medidor em 50
    assertEquals(200, Constantes.alimentoInicial(50), 1e-9);
    assertEquals(210, Constantes.madeiraInicial(50), 1e-9);
    assertEquals(12, Constantes.sementesIniciais(50));
  }

  @Test
  @DisplayName("os efetivos e as dificuldades batem com o JS")
  void efetivosEDificuldades() {
    assertTrue(js.contains("colonial: { soldado: 15, miliciano: 6, dragao: 14, trabalhador: 15 }"),
        "o efetivo colonial mudou no JS");
    assertTrue(js.contains("kaingang: { kaingang: 20, 'kaingang-arqueiro': 15 }"),
        "o efetivo kaingang mudou no JS");
    for (Config.Dificuldade d : Config.Dificuldade.values()) {
      Matcher m = Pattern.compile(
          d.chaveJs() + ":\\s*\\{\\s*fator:\\s*([\\d.]+),\\s*ritmo:\\s*([\\d.]+)").matcher(js);
      assertTrue(m.find(), "dificuldade " + d.chaveJs() + " não achada no JS");
      assertEquals(Double.parseDouble(m.group(1)), d.fator(), 1e-12,
          "fator de " + d.chaveJs());
      assertEquals(Double.parseDouble(m.group(2)), d.ritmo(), 1e-12,
          "ritmo de " + d.chaveJs());
    }
  }

  // ------------------------------------------------------------------
  // leitura do JS
  // ------------------------------------------------------------------

  private static void confere(List<String> saida, String tipo, String campo,
                              double js, double java) {
    if (Math.abs(js - java) > 1e-12) {
      saida.add(tipo + "." + campo + ": JS=" + js + " Java=" + java);
    }
  }

  private static Double escalarDoJs(String nome) {
    Matcher m = Pattern.compile("\\bconst\\s+" + nome + "\\s*=\\s*([\\d.eE+-]+)\\s*;")
        .matcher(js);
    return m.find() ? Double.parseDouble(m.group(1)) : null;
  }

  private static double campoDeObjeto(String constante, String campo) {
    Matcher m = Pattern.compile("\\bconst\\s+" + constante + "\\s*=\\s*\\{([^}]*)\\}")
        .matcher(js);
    assertTrue(m.find(), "const " + constante + " não achada no JS");
    Matcher c = Pattern.compile("\\b" + campo + "\\s*:\\s*([\\d.]+)").matcher(m.group(1));
    assertTrue(c.find(), campo + " não achado em " + constante);
    return Double.parseDouble(c.group(1));
  }

  /** hp, atk, range, speed, cooldown — ou null se o tipo não existe mais. */
  private static double[] statsDoJs(String chave) {
    // a chave aparece com ou sem aspas simples, e 'oca' não pode casar com
    // 'oca-grande': depois do nome vem aspas opcionais e DOIS-PONTOS.
    Matcher m = Pattern.compile("(?:^|[\\s{,])'?" + Pattern.quote(chave)
            + "'?\\s*:\\s*\\{\\s*hp:\\s*([\\d.]+)\\s*,\\s*atk:\\s*([\\d.]+)\\s*,"
            + "\\s*range:\\s*([\\d.]+)\\s*,\\s*speed:\\s*([\\d.]+)\\s*,"
            + "\\s*cooldown:\\s*([\\d.]+)")
        .matcher(js);
    if (!m.find()) return null;
    return new double[] {
        Double.parseDouble(m.group(1)), Double.parseDouble(m.group(2)),
        Double.parseDouble(m.group(3)), Double.parseDouble(m.group(4)),
        Double.parseDouble(m.group(5))
    };
  }

  /**
   * As receitas por prédio, na ordem em que o JS as declara — a ordem
   * importa, porque é ela que decide qual botão é o "formar-0" no rodapé.
   *
   * <p>Varre linha a linha em vez de por regex de bloco: o valor de
   * FORMACAO tem chaves aninhadas, e {@code [^}]*} não atravessa isso.
   */
  private static Map<String, List<String>> formacaoDoJs() {
    Map<String, List<String>> saida = new LinkedHashMap<>();
    Pattern abrePredio = Pattern.compile("^\\s{4}'?([\\w-]+)'?\\s*:\\s*\\[");
    Pattern linhaReceita = Pattern.compile(
        "\\{\\s*kind:\\s*'([\\w-]+)'\\s*,\\s*alimento:\\s*(\\d+)\\s*,"
        + "\\s*madeira:\\s*(\\d+)\\s*,\\s*tempo:\\s*(\\d+)\\s*\\}");

    boolean dentro = false;
    String predio = null;
    for (String linha : js.split("\n")) {
      if (!dentro) {
        if (linha.contains("const FORMACAO = {")) dentro = true;
        continue;
      }
      if (linha.startsWith("  };")) break;      // fim do FORMACAO
      Matcher a = abrePredio.matcher(linha);
      if (a.find()) {
        predio = a.group(1);
        saida.put(predio, new ArrayList<>());
      }
      Matcher r = linhaReceita.matcher(linha);
      while (r.find() && predio != null) {
        saida.get(predio).add(r.group(1) + "/" + r.group(2) + "/" + r.group(3)
            + "/" + r.group(4));
      }
    }
    return saida;
  }

  // ------------------------------------------------------------------
  // O QUE ESTE TESTE NÃO COBRE, e é bom saber:
  //
  //   - a GEOMETRIA do mapa (onde fica o fortim, a aldeia, o rio, as
  //     frentes de trabalho). São dezenas de coordenadas derivadas umas das
  //     outras, e espelhá-las por leitura de texto daria um teste frágil
  //     que quebra em qualquer reorganização do layout.
  //   - o COMPORTAMENTO: escolha de frente, caminho, combate, catequese,
  //     cura. Número igual não garante regra igual, e é para isso que
  //     serve o harness que roda o próprio jogo.
  //   - as fórmulas de heranca() além das três dos estoques.
  //   - CONSTANTE QUE NÃO É `const NOME = número;` no topo da cena: objetos,
  //     listas e números calculados ficam fora do inventário. O inventário
  //     fecha a porta por onde o CANHAO_TIROS passou, não todas.
  //
  // Ou seja: ele garante que os NÚMEROS não divergem, não que os MODELOS
  // concordam. A segunda garantia é do harness, e por isso os dois existem.
  // ------------------------------------------------------------------
}
