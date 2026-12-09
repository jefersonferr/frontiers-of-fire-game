package fronteiras.sim;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * O JOGADOR AUTOMÁTICO da Fase 1 — o robô com que o equilíbrio da fase se
 * mede (docs/FASES-DA-CAMPANHA.md, 14.4 e 15.3), agora guardado no
 * repositório. O do documento foi feito no navegador e não ficou; este é
 * novo, escrito só com as ordens que o jogador tem (encomendar, mandar à
 * picada, mandar explorar, forjar), e roda no núcleo — que é bit a bit o
 * jogo, então o que ele mede é o jogo.
 *
 * <p>Uma {@link Politica} diz a intensidade do trabalho, quantos vão ao
 * machado, quanto custa explorar e se compra as ferraduras.
 */
final class Fase1Equilibrio {

  /** Como a intensidade muda ao longo da partida. */
  enum Ritmo { BRANDA, FIRME, FORCADA, RAJADA }

  /**
   * @param nome            como a linha se chama
   * @param ritmo           a intensidade
   * @param machados        quantos o jogador manda abrir picada (além da cota automática)
   * @param exploraCadaS    a cada quantos segundos manda um olheiro à névoa (0: nunca)
   * @param compraFerradura forja as ferraduras assim que paga
   * @param comFerradura    já começa com elas (a campanha trouxe)
   * @param ferrariaPrimeiro a forja é a primeira obra encomendada (a tecnologia só existe com ela de pé)
   * @param voluntariosPrimeiro quem vai ao machado: os voluntários antes dos degredados (por padrão, a ordem das ids — os degredados primeiro)
   */
  record Politica(String nome, Ritmo ritmo, int machados, double exploraCadaS,
                  boolean compraFerradura, boolean comFerradura, boolean voluntariosPrimeiro,
                  boolean ferrariaPrimeiro) {
    Politica(String nome, Ritmo ritmo, int machados, double exploraCadaS, boolean compraFerradura,
             boolean comFerradura) {
      this(nome, ritmo, machados, exploraCadaS, compraFerradura, comFerradura, false, false);
    }

    Politica(String nome, Ritmo ritmo, int machados, double exploraCadaS, boolean compraFerradura,
             boolean comFerradura, boolean voluntariosPrimeiro) {
      this(nome, ritmo, machados, exploraCadaS, compraFerradura, comFerradura, voluntariosPrimeiro, false);
    }
  }

  /** O que a partida deu. */
  record Medida(String nome, String resultado, double minutos, double estradaMin, int degredados,
                int voluntarios, double picoRevolta, double sitioMin) {
    String linha() {
      return String.format(java.util.Locale.ROOT, "%s %s %.2f %.2f %d %d %.0f", nome,
          resultado, minutos, estradaMin, degredados, voluntarios, picoRevolta);
    }
  }

  static final double DT = 1000.0 / 60;
  static final double LIMITE_MIN = 40;

  private Fase1Equilibrio() {
  }

  /** O medidor "Revolta dos degredados" do painel, em %. */
  static double revolta(Fase1 f) {
    double rev = 0;
    int n = 0;
    for (Fase1.Pessoa u : f.vivos()) {
      if (!u.classe.equals("degredado")) continue;
      rev += u.revolta / u.limite;
      n++;
    }
    return n > 0 ? rev / n * 100 : 0;
  }

  static Medida jogar(Politica p) {
    return jogar(p, 1);
  }

  /** A mesma política num mundo de outra semente. */
  static Medida jogar(Politica p, long semente) {
    Fase1 f = new Fase1(p.comFerradura() ? Set.of("ferraduras") : Set.of(), semente);
    f.intensidade = p.ritmo() == Ritmo.BRANDA ? Fase1.Intensidade.BRANDA
        : p.ritmo() == Ritmo.FORCADA || p.ritmo() == Ritmo.RAJADA ? Fase1.Intensidade.FORCADA
        : Fase1.Intensidade.FIRME;
    List<Fase1.Pessoa> trabalham = new ArrayList<>();
    for (Fase1.Pessoa u : f.gente) if (u.trabalha) trabalham.add(u);
    if (p.voluntariosPrimeiro()) trabalham.sort((a, b) -> Boolean.compare(!a.classe.equals("voluntario"), !b.classe.equals("voluntario")));
    List<Fase1.Pessoa> aoMachado = new ArrayList<>(trabalham.subList(0, Math.min(p.machados(), trabalham.size())));
    if (!aoMachado.isEmpty()) f.picada(aoMachado);

    double pico = 0, proximaExploracao = p.exploraCadaS() * 1000, estradaMs = -1;
    int olheiro = 0;
    boolean rajadaForcando = true;
    long passos = (long) (LIMITE_MIN * 60000 / DT);
    for (long k = 0; k < passos && f.resultado == null; k++) {
      f.passo(DT);
      if (f.resultado != null) break;
      double rev = revolta(f);
      pico = Math.max(pico, rev);
      if (estradaMs < 0 && f.chegouAoSitio()) estradaMs = f.elapsed;
      // a rajada: força até a revolta passar de 55%, solta até cair abaixo de 40%
      if (p.ritmo() == Ritmo.RAJADA) {
        if (rajadaForcando && rev > 55) rajadaForcando = false;
        else if (!rajadaForcando && rev < 40) rajadaForcando = true;
        f.intensidade = rajadaForcando ? Fase1.Intensidade.FORCADA : Fase1.Intensidade.BRANDA;
      }
      // o robô do espelho: encomenda toda obra que paga, na ordem da lista
      if (p.ferrariaPrimeiro()) f.construir(Fase1.obraPorId("ferraria"));
      for (Fase1.Obra o : Fase1.OBRAS) f.construir(o);
      if (p.compraFerradura()) {
        for (Fase1.Tecnologia t : Fase1.TECNOLOGIAS) if (t.id().equals("ferraduras")) f.conquistar(t);
      }
      // o olheiro: o mais perto do ponto da névoa, mandado ao primeiro ponto não visto à frente da ponta
      if (p.exploraCadaS() > 0 && f.elapsed >= proximaExploracao) {
        proximaExploracao += p.exploraCadaS() * 1000;
        Fase1.Ponto alvo = proximoPontoDaNevoa(f);
        if (alvo != null) {
          List<Fase1.Pessoa> livres = new ArrayList<>();
          for (Fase1.Pessoa u : trabalham) if (u.viva && !aoMachado.contains(u)) livres.add(u);
          if (!livres.isEmpty()) {
            Fase1.Pessoa u = livres.get(olheiro++ % livres.size());
            f.ordenar(alvo.x, alvo.y, null, null, List.of(u), "explorar");
          }
        }
      }
      // quem foi ao machado e desertou sai da turma; a turma se refaz
      if (!aoMachado.isEmpty() && k % 600 == 0) {
        aoMachado.removeIf(u -> !u.viva);
        for (Fase1.Pessoa u : trabalham) {
          if (aoMachado.size() >= p.machados()) break;
          if (u.viva && !aoMachado.contains(u)) aoMachado.add(u);
        }
        if (!f.chegouAoSitio()) f.picada(aoMachado);
      }
    }
    int deg = 0, vol = 0;
    for (Fase1.Pessoa u : f.vivos()) {
      if (u.classe.equals("degredado")) deg++;
      else if (u.classe.equals("voluntario")) vol++;
    }
    return new Medida(p.nome(), f.resultado == null ? "-" : f.resultado, f.elapsed / 60000,
        estradaMs < 0 ? -1 : estradaMs / 60000, deg, vol, pico, estradaMs);
  }

  /** O ponto mais perto da ponta da estrada, à frente dela, que a névoa ainda cobre e se anda até. */
  private static Fase1.Ponto proximoPontoDaNevoa(Fase1 f) {
    Fase1.Ponto ponta = f.pontaEstrada();
    for (double dx = 0; dx <= 2600; dx += 90) {
      for (double dy : new double[] {0, -100, 100, -170, 170}) {
        double x = ponta.x + dx, y = f.eixoY + dy;
        if (x > Fase1.WORLD_W - 10) continue;
        if (f.acessivel(x, y) && !f.explorado(x, y)) return new Fase1.Ponto(x, y);
      }
    }
    return null;
  }

  /** As políticas do documento (15.3), com a mesma ordem das linhas. */
  static List<Politica> politicas() {
    List<Politica> l = new ArrayList<>();
    double e = 12;   // "exploração a cada 12 s"
    // as quatro linhas da remedição de 15.11: sem ordem de machado, só a intensidade e a tecnologia
    l.add(new Politica("so-a-autonomia", Ritmo.FIRME, 0, e, false, false));
    l.add(new Politica("autonomia+ferraduras", Ritmo.FIRME, 0, e, true, false));
    l.add(new Politica("autonomia+ferraduras-forja1a", Ritmo.FIRME, 0, e, true, false, false, true));
    l.add(new Politica("autonomia-branda", Ritmo.BRANDA, 0, e, false, false));
    l.add(new Politica("autonomia-forcada", Ritmo.FORCADA, 0, e, false, false));
    l.add(new Politica("4-no-machado", Ritmo.FIRME, 4, e, false, false));
    l.add(new Politica("8-no-machado", Ritmo.FIRME, 8, e, false, false));
    l.add(new Politica("14-no-machado", Ritmo.FIRME, 14, e, false, false));
    l.add(new Politica("8-voluntarios", Ritmo.FIRME, 8, e, false, false, true));
    l.add(new Politica("14-voluntarios", Ritmo.FIRME, 14, e, false, false, true));
    l.add(new Politica("branda-8", Ritmo.BRANDA, 8, e, false, false));
    l.add(new Politica("forcada-8", Ritmo.FORCADA, 8, e, false, false));
    l.add(new Politica("rajada-8", Ritmo.RAJADA, 8, e, false, false));
    l.add(new Politica("8-ferraduras", Ritmo.FIRME, 8, e, true, false));
    l.add(new Politica("8-ferradura-gratis", Ritmo.FIRME, 8, e, false, true));
    return l;
  }

  static Set<String> nomes() {
    Set<String> s = new LinkedHashSet<>();
    for (Politica p : politicas()) s.add(p.nome());
    return s;
  }
}
