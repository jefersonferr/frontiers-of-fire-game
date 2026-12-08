package fronteiras.motor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.JsonValue;
import fronteiras.sim.Campanha;
import fronteiras.sim.Campanha.Estado;
import fronteiras.sim.Campanha.Fase;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * O MAPA DA CAMPANHA — o centro do jogo, como o {@code index.html}.
 *
 * <p>O mapa é a décima prancha da abertura, desenhada pelo autor; o que o
 * código põe por cima é só o que MUDA: o trecho já percorrido, realçado
 * sobre o traço da arte (halo claro e latão por cima), e o marcador da
 * expedição, com dois anéis para se ler no pergaminho e no relevo. As
 * coordenadas são as do {@code campanha.js}, lidas da própria imagem.
 *
 * <p>Ao lado, as cinco fases com o estado de cada uma — e, na corrente, os
 * objetivos e o botão. Embaixo, o acervo: o que os registros dizem, que é
 * a recompensa do jogo, e por isso fica na tela. Quando uma fase acaba, o
 * anúncio cobre a tela e revela os fatos dela.
 *
 * <p>No PC só existem a Fase 1 e a batalha; as fases das cenas narrativas
 * aparecem como "só no navegador", e não travam a campanha. O mapa não
 * mente sobre o que está pronto.
 *
 * <p>Teclado: Enter começa a fase corrente, A revê a abertura, Esc sai.
 */
public final class TelaMapa extends InputAdapter {

  private static final float W = Campo.VIEW_W, H = Campo.VIEW_H;
  private static final int WOOD = 0x3a2814, WOOD_DARK = 0x201509, BRASS = 0xb0863e, BRASS_LIGHT = 0xe0bb6f;
  private static final int INK = 0x241a0e, CREAM = 0xf1e6c8, CREAM_DIM = 0xc9b98e, RUBRO = 0x8f2f1d;

  /** Os nomes correntes das estações, para as frases (o mapa não escreve por cima da arte). */
  private static final Map<String, String> ESTACOES_PT = Map.of(
      "curitiba", "Curitiba", "saoFelipe", "São Felipe", "linhares", "Linhares", "atalaia", "Fortim Atalaia");
  private static final Map<String, String> NOME_CENA = Map.of(
      "01", "A Roça da Esperança", "02", "O Primeiro Encontro", "03", "A Ordem do Padre",
      "04", "Onde Ficar", "05", "Com Quem se Alinhar", "06", "A Batalha do Fortim Atalaia",
      "11", "Trajeto Curitiba até São Felipe");

  // no idioma corrente, como o index.html: localize sobre o português da campanha
  private final JsonValue txtFases, txtEstacoes, txtFatos;

  private static JsonValue fasesPt() {
    JsonValue o = new JsonValue(JsonValue.ValueType.object);
    for (Fase f : Campanha.FASES) {
      JsonValue fv = new JsonValue(JsonValue.ValueType.object);
      fv.addChild("titulo", new JsonValue(f.titulo()));
      JsonValue obj = new JsonValue(JsonValue.ValueType.array);
      for (String ob : f.objetivos()) obj.addChild(new JsonValue(ob));
      fv.addChild("objetivos", obj);
      o.addChild(f.id(), fv);
    }
    return o;
  }

  private static JsonValue estacoesPt() {
    JsonValue o = new JsonValue(JsonValue.ValueType.object);
    for (String k : List.of("curitiba", "saoFelipe", "linhares", "atalaia")) o.addChild(k, new JsonValue(ESTACOES_PT.get(k)));
    return o;
  }

  private static JsonValue fatosPt() {
    JsonValue o = new JsonValue(JsonValue.ValueType.object);
    for (Campanha.Fato f : Campanha.FATOS.values()) {
      JsonValue fv = new JsonValue(JsonValue.ValueType.object);
      fv.addChild("texto", new JsonValue(f.texto()));
      fv.addChild("fonte", new JsonValue(f.fonte()));
      o.addChild(f.id(), fv);
    }
    return o;
  }

  String tituloFase(Fase f) {
    return txtFases.get(f.id()).getString("titulo");
  }

  List<String> objetivos(Fase f) {
    List<String> l = new ArrayList<>();
    for (JsonValue v = txtFases.get(f.id()).get("objetivos").child; v != null; v = v.next) l.add(v.asString());
    return l;
  }

  String estacao(String id) {
    return txtEstacoes.getString(id, id);
  }

  String textoFato(String id) {
    return txtFatos.get(id).getString("texto");
  }

  String fonteFato(String id) {
    return txtFatos.get(id).getString("fonte");
  }

  static String nomeCena(String id) {
    return Idioma.t("cena." + id + ".nome", NOME_CENA.get(id));
  }

  // o mapa: 16:9, como a prancha
  private static final float MX = 24, MY = 112, MW = 920, MH = MW * 936f / 1664f;
  /** A coluna da direita: as fases em cima, os botões embaixo. */
  private static final float CX = MX + MW + 24, CW = W - CX - 24;

  private final Tela tela;
  private final Consumer<String> abrirCena;
  private final Runnable verAbertura;
  private final Runnable batalhaAvulsa;
  private final Runnable sair;
  /** A campanha, recarregada das preferências a cada vez que o mapa abre. */
  Campanha c;

  private SpriteBatch lote;
  private Texture prancha;
  private BitmapFont titulo, subtitulo, nome, texto, pequeno, botaoF;
  private final GlyphLayout medida = new GlyphLayout();
  private final List<float[]> alvos = new ArrayList<>();
  private final List<Runnable> acoes = new ArrayList<>();
  private final List<Texto> textos = new ArrayList<>();
  private int paginaAcervo;
  private long reinicioArmadoAte;
  /** A fase do anúncio na tela, ou null. */
  private Fase anuncio;
  private List<String> fatosDoAnuncio = List.of();

  private record Texto(BitmapFont f, String s, float x, float y, int cor, float largura) {
  }

  /**
   * @param abrirCena começa uma cena pelo id ("11" a Fase 1, "06" a batalha)
   */
  private Runnable aoTrocarIdioma = () -> { };

  /** Quem remonta as telas quando o idioma muda (o recarregar da página, na web). */
  void aoTrocarIdioma(Runnable r) {
    aoTrocarIdioma = r;
  }

  /** O seletor de idioma do jogo: são dois, e a troca remonta a tela. */
  void trocarIdioma() {
    Idioma.definir(Idioma.outro());
    aoTrocarIdioma.run();
  }

  public TelaMapa(Tela tela, Consumer<String> abrirCena, Runnable verAbertura, Runnable batalhaAvulsa,
                  Runnable sair) {
    this.tela = tela;
    this.abrirCena = abrirCena;
    this.verAbertura = verAbertura;
    this.batalhaAvulsa = batalhaAvulsa;
    this.sair = sair;
    this.txtFases = Idioma.localize("mapa.fases", fasesPt());
    this.txtEstacoes = Idioma.localize("mapa.estacoes", estacoesPt());
    this.txtFatos = Idioma.localize("mapa.fatos", fatosPt());
    recarregar();
  }

  public void criar(OrthographicCamera ortho) {
    lote = new SpriteBatch();
    lote.setProjectionMatrix(ortho.combined);
    prancha = new Texture(Gdx.files.classpath("abertura/slide-10.jpg"), true);
    prancha.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
    String acentos = "áàâãéêíóôõúüçÁÀÂÃÉÊÍÓÔÕÚÇ—–·×“”";
    FreeTypeFontGenerator fell = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/IMFellEnglishSC.ttf"));
    FreeTypeFontGenerator gara = new FreeTypeFontGenerator(Gdx.files.classpath("fontes/EBGaramond.ttf"));
    titulo = Hud.fonte(fell, 40, acentos);
    subtitulo = Hud.fonte(gara, 19, acentos);
    nome = Hud.fonte(fell, 21, acentos);
    texto = Hud.fonte(gara, 17, acentos);
    pequeno = Hud.fonte(gara, 15, acentos);
    botaoF = Hud.fonte(fell, 19, acentos);
    fell.dispose();
    gara.dispose();
  }

  /** Relê o progresso: o mapa abre depois de uma fase, e ela pode ter mudado tudo. */
  public void recarregar() {
    c = Progresso.carregar();
    paginaAcervo = 0;
    proximoAnuncio();
  }

  /** O anúncio de fase concluída: revela ANTES de mostrar, para fechar sem ler não custar o fato. */
  private void proximoAnuncio() {
    List<Fase> pendentes = c.anunciosPendentes();
    if (pendentes.isEmpty()) {
      anuncio = null;
      return;
    }
    anuncio = pendentes.get(0);
    c.revelar(anuncio.id());
    fatosDoAnuncio = anuncio.fatos();
    Progresso.guardar(c);
  }

  private void fecharAnuncio() {
    if (anuncio == null) return;
    c.marcarAnunciada(anuncio.id());
    Progresso.guardar(c);
    proximoAnuncio();
  }

  // ============================================================ entrada

  @Override
  public boolean keyDown(int k) {
    if (anuncio != null) {
      if (k == Input.Keys.ENTER || k == Input.Keys.NUMPAD_ENTER || k == Input.Keys.ESCAPE
          || k == Input.Keys.SPACE) {
        fecharAnuncio();
      }
      return true;
    }
    switch (k) {
      case Input.Keys.ENTER, Input.Keys.NUMPAD_ENTER -> comecarAtual();
      case Input.Keys.A -> verAbertura.run();
      case Input.Keys.L -> trocarIdioma();
      case Input.Keys.ESCAPE -> sair.run();
      default -> {
        return false;
      }
    }
    return true;
  }

  @Override
  public boolean touchUp(int wx, int wy, int pointer, int bt) {
    if (bt != Input.Buttons.LEFT) return false;
    double[] v = tela.paraVirtual(wx, wy);
    return clicar(v[0], v[1]);
  }

  /** Um clique em tela virtual (também o teste usa). */
  boolean clicar(double x, double y) {
    for (int i = alvos.size() - 1; i >= 0; i--) {
      float[] a = alvos.get(i);
      if (x >= a[0] && x <= a[0] + a[2] && y >= a[1] && y <= a[1] + a[3]) {
        acoes.get(i).run();
        return true;
      }
    }
    return false;
  }

  /** O botão da fase corrente: a próxima cena dela. */
  void comecarAtual() {
    Fase f = c.atual();
    String prox = c.proximaCena(f.id());
    if (prox != null && c.estados().get(f) == Estado.ATUAL) abrirCena.accept(prox);
  }

  private void reiniciar() {
    if (System.currentTimeMillis() < reinicioArmadoAte) {
      reinicioArmadoAte = 0;
      Progresso.reiniciar();
      recarregar();
    } else {
      reinicioArmadoAte = System.currentTimeMillis() + 8000;
    }
  }

  // ============================================================ desenho

  private void txt(BitmapFont f, String s, float x, float y, int cor) {
    textos.add(new Texto(f, s, x, y, cor, 0));
  }

  /** Texto que quebra na largura; devolve a altura. */
  private float bloco(BitmapFont f, String s, float x, float y, float largura, int cor) {
    textos.add(new Texto(f, s, x, y, cor, largura));
    return altura(f, s, largura);
  }

  private float altura(BitmapFont f, String s, float largura) {
    medida.setText(f, s, Color.WHITE, largura, Align.left, true);
    return medida.height;
  }

  private void botao(Pincel g, float x, float y, float w, float h, String rotulo, boolean principal,
                     boolean armado, Runnable acao) {
    g.fillStyle(principal ? BRASS : armado ? 0x6b1f12 : WOOD_DARK, 1);
    g.fillRect(x, y, w, h);
    g.lineStyle(1, principal ? BRASS_LIGHT : BRASS, 1);
    g.strokeRect(x, y, w, h);
    medida.setText(botaoF, rotulo);
    txt(botaoF, rotulo, x + (w - medida.width) / 2, y + (h - medida.height) / 2 - 3, principal ? INK : CREAM);
    alvos.add(new float[] {x, y, w, h});
    acoes.add(acao);
  }

  public void desenhar(ShapeRenderer sr, Pincel g) {
    alvos.clear();
    acoes.clear();
    textos.clear();

    // o fundo e a prancha
    Gdx.gl.glEnable(GL20.GL_BLEND);
    sr.begin(ShapeRenderer.ShapeType.Filled);
    g.fillStyle(WOOD_DARK, 1);
    g.fillRect(0, 0, W, H);
    g.fillStyle(0x000000, 0.45f);
    g.fillRect(MX - 2, MY + 6, MW + 4, MH + 4);
    sr.end();
    lote.begin();
    lote.setColor(Color.WHITE);
    lote.draw(prancha, MX, MY, MW, MH, 0, 0, prancha.getWidth(), prancha.getHeight(), false, true);
    lote.end();

    Gdx.gl.glEnable(GL20.GL_BLEND);   // o lote.end() desliga
    sr.begin(ShapeRenderer.ShapeType.Filled);
    g.lineStyle(2, BRASS, 1);
    g.strokeRect(MX, MY, MW, MH);
    rota(g);
    cabecalho(g);
    fases(g);
    acervo(g);
    rodape(g);
    if (anuncio != null) anuncio(g);
    sr.end();

    lote.begin();
    for (Texto t : textos) {
      t.f().setColor(new Color(((t.cor() >> 16) & 0xff) / 255f, ((t.cor() >> 8) & 0xff) / 255f,
          (t.cor() & 0xff) / 255f, 1));
      if (t.largura() > 0) t.f().draw(lote, t.s(), t.x(), t.y(), t.largura(), Align.left, true);
      else t.f().draw(lote, t.s(), t.x(), t.y());
    }
    lote.end();
  }

  private float px(double fx) {
    return (float) (MX + fx * MW);
  }

  private float py(double fy) {
    return (float) (MY + fy * MH);
  }

  /** O trecho percorrido e o marcador, na escala do viewBox de 1000 do index. */
  private void rota(Pincel g) {
    float k = MW / 1000f;
    for (String id : c.percorrido()) {
      double[][] pts = Campanha.ROTA.get(id);
      if (pts == null) continue;
      tracar(g, pts, 11 * k, 0xfff3d2, 0.55f);
      tracar(g, pts, 5.5f * k, 0xc9881f, 0.95f);
    }
    Campanha.Estacao e = Campanha.ESTACOES.get(c.posicao());
    float x = px(e.x()), y = py(e.y());
    g.lineStyle(5 * k, 0xfff3d2, 0.75f);
    g.strokeEllipse(x, y, 26 * k, 26 * k);
    g.lineStyle(2.6f * k, RUBRO, 1);
    g.strokeEllipse(x, y, 26 * k, 26 * k);
    g.fillStyle(RUBRO, 1);
    g.fillCircle(x, y, 4.2f * k);
  }

  private void tracar(Pincel g, double[][] pts, float largura, int cor, float alfa) {
    g.lineStyle(largura, cor, alfa);
    g.beginPath();
    for (int i = 0; i < pts.length; i++) {
      if (i == 0) g.moveTo(px(pts[i][0]), py(pts[i][1]));
      else g.lineTo(px(pts[i][0]), py(pts[i][1]));
    }
    g.strokePath();
    // as pontas redondas do stroke-linecap: round
    g.fillStyle(cor, alfa);
    g.fillCircle(px(pts[0][0]), py(pts[0][1]), largura / 2);
    g.fillCircle(px(pts[pts.length - 1][0]), py(pts[pts.length - 1][1]), largura / 2);
  }

  private void cabecalho(Pincel g) {
    txt(titulo, TelaNarrativa.plano(Idioma.t("hub.titulo", "Fronteiras de Fogo<br>A Saga de Guarapuava"))
        .replace("\n", " — "), MX, 18, BRASS_LIGHT);
    txt(subtitulo, Idioma.t("hub.subtitulo", "De Curitiba aos campos de Guarapuava, 1810. Cada fase cumprida revela o que os "
        + "registros dizem — e isso não muda com o seu desfecho nem com o lado que você escolher."), MX, 66, CREAM_DIM);
    // o seletor de idioma, como o mountSwitcher do index: o outro idioma, pelo nome
    botao(g, W - 24 - 150, 22, 150, 32, Idioma.traduzindo() ? "Português (PT)" : "English (EN)", false, false,
        this::trocarIdioma);
    txt(subtitulo, Idioma.t("mapa.onde", "A expedição está em {onde}.", Map.of("onde", estacao(c.posicao()))),
        MX + 4, MY + MH + 10, CREAM);
  }

  private static String marca(Estado e) {
    return switch (e) {
      case CONCLUIDA -> Idioma.t("mapa.marca.concluida", "concluída");
      case ATUAL -> Idioma.t("mapa.marca.atual", "agora");
      case FUTURA -> Idioma.t("mapa.marca.futura", "adiante");
      case A_CONSTRUIR -> Idioma.t("mapa.marca.aConstruir", "a construir");
      case FORA_DESTA_VERSAO -> Idioma.t("pc.noNavegador", "no navegador");
    };
  }

  private void fases(Pincel g) {
    float x = CX, w = CW, y = MY;
    for (Map.Entry<Fase, Estado> en : c.estados().entrySet()) {
      Fase f = en.getKey();
      Estado e = en.getValue();
      boolean atual = e == Estado.ATUAL;
      // o conteúdo do cartão, medido antes para o fundo ter a altura certa
      float pad = 12, cy = 34;
      String obj = String.join(" · ", objetivos(f));
      boolean comObj = atual || e == Estado.A_CONSTRUIR || e == Estado.FORA_DESTA_VERSAO;
      if (comObj) cy += altura(pequeno, obj, w - 2 * pad) + 8;
      String aviso = switch (e) {
        case A_CONSTRUIR -> Idioma.t("mapa.aConstruirAviso",
            "Esta fase ainda não foi construída. A campanha começa na primeira que existe.");
        case FORA_DESTA_VERSAO -> Idioma.t("pc.foraDestaVersao", "As cenas desta fase ({cenas}) existem no jogo do "
            + "navegador e ainda não foram trazidas para o PC. A campanha segue sem elas.",
            Map.of("cenas", String.join(", ", f.cenas().stream().map(TelaMapa::nomeCena).toList())));
        default -> null;
      };
      if (aviso != null) cy += altura(pequeno, aviso, w - 2 * pad) + 6;
      boolean listaCenas = f.cenas().size() > 1 && e != Estado.FORA_DESTA_VERSAO;
      if (listaCenas) cy += f.cenas().size() * 19 + 4;
      String prox = atual ? c.proximaCena(f.id()) : null;
      if (prox != null) cy += 44;
      float h = cy + pad - 6;

      int fundo = atual ? 0x4a3418 : e == Estado.CONCLUIDA ? 0x2c2312 : WOOD;
      g.fillStyle(fundo, e == Estado.FUTURA || e == Estado.A_CONSTRUIR || e == Estado.FORA_DESTA_VERSAO ? 0.7f : 1);
      g.fillRect(x, y, w, h);
      g.lineStyle(atual ? 2 : 1, atual ? BRASS_LIGHT : BRASS, atual ? 1 : 0.6f);
      g.strokeRect(x, y, w, h);
      int corNome = atual ? BRASS_LIGHT : e == Estado.CONCLUIDA ? CREAM : CREAM_DIM;
      // a seta do título não existe na IM Fell: vira travessão
      txt(nome, tituloFase(f).replace(" → ", " — "), x + pad, y + 8, corNome);
      String m = marca(e);
      medida.setText(pequeno, m);
      txt(pequeno, m, x + w - pad - medida.width, y + 12, atual ? BRASS_LIGHT : CREAM_DIM);

      float yy = y + 36;
      if (comObj) yy += bloco(pequeno, obj, x + pad, yy, w - 2 * pad, CREAM_DIM) + 8;
      if (aviso != null) yy += bloco(pequeno, aviso, x + pad, yy, w - 2 * pad, 0xd8b98a) + 6;
      if (listaCenas) {
        for (String cid : f.cenas()) {
          boolean feita = c.concluidas.contains(cid);
          boolean aqui = Progresso.CENAS_DO_PC.contains(cid);
          String rot = nomeCena(cid) + (aqui ? "" : " (" + Idioma.t("pc.noNavegador", "no navegador") + ")");
          marcaFeita(g, x + pad + 4, yy + 3, feita);
          txt(pequeno, rot, x + pad + 20, yy, feita ? CREAM : aqui ? CREAM_DIM : 0x8a7a58);
          yy += 19;
        }
        yy += 4;
      }
      if (prox != null) {
        boolean comecou = f.cenas().stream().anyMatch(c.concluidas::contains);
        String cena = prox;
        botao(g, x + pad, yy, w - 2 * pad, 36, comecou ? Idioma.t("mapa.continuar", "Continuar a fase")
            : Idioma.t("mapa.iniciar", "Iniciar"), true, false,
            () -> abrirCena.accept(cena));
      }
      y += h + 10;
    }
  }

  /** O visto de latão (cena feita) ou o ponto (por fazer): as fontes não têm o ✓. */
  private static void marcaFeita(Pincel g, float x, float y, boolean feita) {
    if (feita) {
      g.lineStyle(2, BRASS_LIGHT, 1);
      g.beginPath();
      g.moveTo(x, y + 6);
      g.lineTo(x + 4, y + 11);
      g.lineTo(x + 11, y);
      g.strokePath();
    } else {
      g.fillStyle(CREAM_DIM, 1);
      g.fillCircle(x + 5, y + 7, 2);
    }
  }

  private void acervo(Pincel g) {
    float x = MX, y = MY + MH + 44, w = MW, hMax = H - y - 12;
    txt(nome, Idioma.t("mapa.acervoTitulo", "O que já se sabe"), x, y, BRASS_LIGHT);
    List<String> sabidos = new ArrayList<>();
    for (String id : c.acervo) if (Campanha.FATOS.containsKey(id)) sabidos.add(id);
    if (sabidos.isEmpty()) {
      txt(texto, Idioma.t("mapa.acervoVazio", "Nada ainda. Cada fase concluída revela o que os registros dizem sobre ela."),
          x, y + 32, CREAM_DIM);
      return;
    }
    // em duas colunas, em páginas do que couber
    float colW = (w - 16) / 2, topo = y + 32;
    List<List<String>> paginas = new ArrayList<>();
    List<String> pag = new ArrayList<>();
    float[] alt = {0, 0};
    int col = 0;
    for (String id : sabidos) {
      float h = alturaFato(id, colW);
      // a coluna vazia aceita o fato mesmo que ele não caiba: senão ela
      // ficava em branco e o fato ia para a outra (foi o que a foto mostrou)
      if (alt[col] > 0 && alt[col] + h > hMax - 32) {
        if (col == 0) {
          col = 1;
        } else {
          paginas.add(pag);
          pag = new ArrayList<>();
          alt = new float[] {0, 0};
          col = 0;
        }
      }
      pag.add(col + ":" + id);
      alt[col] += h + 10;
    }
    paginas.add(pag);
    paginaAcervo = Math.max(0, Math.min(paginaAcervo, paginas.size() - 1));
    float[] yc = {topo, topo};
    for (String s : paginas.get(paginaAcervo)) {
      int cc = s.charAt(0) - '0';
      String id = s.substring(2);
      float fx = x + cc * (colW + 16);
      yc[cc] += fato(g, id, fx, yc[cc], colW) + 10;
    }
    if (paginas.size() > 1) {
      String p = Idioma.t("pc.paginaDe", "{p} de {n}", Map.of("p", paginaAcervo + 1, "n", paginas.size()));
      medida.setText(pequeno, p);
      txt(pequeno, p, x + w - 190 - medida.width, y + 6, CREAM_DIM);
      botao(g, x + w - 180, y - 2, 84, 28, Idioma.t("pc.anterior", "anterior"), false, false, () -> paginaAcervo--);
      botao(g, x + w - 88, y - 2, 88, 28, Idioma.t("pc.seguinte", "seguinte"), false, false, () -> paginaAcervo++);
    }
  }

  private float alturaFato(String id, float w) {
    Campanha.Fato f = Campanha.FATOS.get(id);
    return altura(texto, Campanha.semMarcas(textoFato(id)), w - 20) + 42;
  }

  /** Um fato, com a fonte embaixo — sem fonte não entra. Devolve a altura. */
  private float fato(Pincel g, String id, float x, float y, float w) {
    Campanha.Fato f = Campanha.FATOS.get(id);
    float h = alturaFato(id, w);
    g.fillStyle(0xf1e6c8, 0.08f);
    g.fillRect(x, y, w, h);
    g.fillStyle(BRASS, 1);
    g.fillRect(x, y, 3, h);
    bloco(texto, Campanha.semMarcas(textoFato(id)), x + 12, y + 6, w - 20, CREAM);
    txt(pequeno, fonteFato(id), x + 12, y + h - 24, CREAM_DIM);
    return h;
  }

  private void rodape(Pincel g) {
    float x = CX, w = CW, y = H - 150;
    String nota = Idioma.t("pc.notaFato", "O resultado histórico não muda com a sua escolha: o fortim resiste ao "
        + "ataque de 29 de agosto de 1810 em qualquer caminho. O que as decisões mudam é o estado com que se chega lá.");
    bloco(pequeno, nota, x, y, w, CREAM_DIM);
    float by = H - 84, gap = 8, bw = (w - 2 * gap) / 3;
    botao(g, x, by, bw, 34, Idioma.t("pc.verAbertura", "Ver a abertura"), false, false, verAbertura);
    botao(g, x + bw + gap, by, bw, 34, Idioma.t("pc.recomecarCurto", "Recomeçar"), false, System.currentTimeMillis() < reinicioArmadoAte,
        this::reiniciar);
    botao(g, x + 2 * (bw + gap), by, bw, 34, Idioma.t("pc.batalhaAvulsa", "Batalha avulsa"), false, false, batalhaAvulsa);
    String dica = System.currentTimeMillis() < reinicioArmadoAte
        ? Idioma.t("pc.confirmaReinicio", "Clique de novo em Recomeçar para apagar as decisões desta partida (o acervo fica).")
        : Idioma.t("pc.teclasMapa", "Enter começa a fase · A abertura · L idioma · M música · Esc sai");
    txt(pequeno, dica, x, by + 44, System.currentTimeMillis() < reinicioArmadoAte ? 0xe8a07a : 0x8a7a58);
  }

  /** O anúncio: o momento em que o jogo entrega o que ele existe para entregar. */
  private void anuncio(Pincel g) {
    // o véu e o painel cobrem tudo: o resto não pode furar
    alvos.clear();
    acoes.clear();
    textos.clear();
    g.fillStyle(0x000000, 0.65f);
    g.fillRect(0, 0, W, H);
    float w = 820, pad = 30;
    float hFatos = 0;
    for (String id : fatosDoAnuncio) hFatos += alturaFato(id, w - 2 * pad) + 12;
    float h = 90 + hFatos + 70, x = (W - w) / 2, y = (H - h) / 2;
    g.fillStyle(WOOD, 0.98f);
    g.fillRect(x, y, w, h);
    g.lineStyle(2, BRASS, 1);
    g.strokeRect(x, y, w, h);
    String tit = anuncio.trajeto()
        ? Idioma.t("mapa.anuncioTrajeto", "Trajeto {de} até {a} concluído",
            Map.of("de", estacao(anuncio.de()), "a", estacao(anuncio.a())))
        : Idioma.t("mapa.anuncioFase", "{titulo} — concluída", Map.of("titulo", tituloFase(anuncio)));
    // em inglês o título do trecho é mais longo que o painel: desce para a fonte dos nomes
    medida.setText(titulo, tit);
    txt(medida.width <= w - 2 * pad ? titulo : nome, tit, x + pad, y + 22, BRASS_LIGHT);
    float yy = y + 90;
    for (String id : fatosDoAnuncio) yy += fato(g, id, x + pad, yy, w - 2 * pad) + 12;
    botao(g, x + pad, y + h - 56, 220, 38, Idioma.t("mapa.anuncioFechar", "Voltar ao mapa"), true, false, this::fecharAnuncio);
  }

  public void dispose() {
    if (lote != null) lote.dispose();
    if (prancha != null) prancha.dispose();
    for (BitmapFont f : new BitmapFont[] {titulo, subtitulo, nome, texto, pequeno, botaoF}) if (f != null) f.dispose();
  }
}
