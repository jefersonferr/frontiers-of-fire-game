package fronteiras.motor;

import fronteiras.sim.Batalha;
import fronteiras.sim.Despensa;
import fronteiras.sim.Frente;
import fronteiras.sim.Lado;
import fronteiras.sim.Tipo;
import fronteiras.sim.Unidade;

/**
 * O RETRATO QUE O NÚCLEO PREENCHE — a ponte entre a regra e a tela.
 *
 * O Mundo foi conferido desenhando retratos exportados do jogo real; aqui
 * o mesmo retrato sai do núcleo Java. O que o núcleo modela vem dele
 * (gente, frentes, despensas, tempo, portão); o que ele não modela vem do
 * mapa (paiol, capela, aldeia, paliçada) ou fica no estado inicial — a
 * muralha, por exemplo, está sempre inteira, porque ainda não há combate
 * para feri-la. Quando a fatia de combate entrar no núcleo, ela passa a
 * preencher esses campos e nada no desenho muda.
 */
public final class RetratoDoNucleo {

  private RetratoDoNucleo() {
  }

  private static final double CANHAO_TIROS = 6;

  /**
   * @param abertura do portão, de 0 a 1, já animada pela tela — o núcleo
   *     só sabe se o portão está aberto ou fechado
   */
  public static Retrato de(Batalha b, Mapa m, double abertura) {
    Retrato r = new Retrato();
    r.elapsed = b.decorridoMs();
    r.lado = Lado.COLONIAL.chaveJs();
    r.muralha.addAll(m.muralha);
    r.portaoA = m.portaoA;
    r.portaoB = m.portaoB;
    r.portaoAbertura = abertura;
    r.pecas.addAll(m.pecas);
    r.aldeia = m.aldeia;
    r.fogueiraAldeia = m.fogueiraAldeia;
    r.ocas.addAll(m.ocas);
    r.paiol = m.paiol;
    r.capela = m.capela;
    r.barracas.addAll(m.barracas);
    r.fogueiras.addAll(m.fogueiras);
    r.lenha = b.despensa(Lado.COLONIAL).madeira();
    r.lenhaAldeia = b.despensa(Lado.KAINGANG).madeira();

    for (Frente f : b.frentes()) {
      r.frentes.add(new Retrato.Frente(f.tipo().chaveJs(), f.x(), f.y(), f.quantidade(),
          f.quantidadeInicial(), 0, f.id(), 1));
    }
    for (Unidade u : b.unidades()) {
      Unidade.Encomenda e = u.encomenda();
      String carga = u.cargaTipo() == Despensa.Rendimento.MADEIRA ? "wood" : "food";
      r.unidades.add(new Retrato.Unidade(u.id(), u.lado().chaveJs(), u.tipo().chaveJs(),
          u.x(), u.y(), u.vida(), u.vidaMaxima(), u.viva(), u.escondida(), u.carga(), carga,
          u.chegadaMs(),
          u.tipo() == Tipo.CANHAO ? CANHAO_TIROS : 0,
          e == null ? 0 : e.restanteMs(), e == null ? 0 : e.receita().tempoMs(), 0));
    }
    return r;
  }
}
