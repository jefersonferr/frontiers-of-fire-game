package fronteiras.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * O EQUILÍBRIO DA FASE 1, medido no núcleo (que é bit a bit o jogo) em seis
 * mundos — o jogo só tem a semente 1, mas uma semente só não separa a
 * política do mundo (docs/FASES-DA-CAMPANHA.md, 15.8). O jogador automático
 * é o {@link Fase1Equilibrio}.
 *
 * <p>Aqui ficam as AFIRMAÇÕES do documento que a remedição confirmou, em
 * cada um dos seis mundos e não só na média: se uma mudança de balanço
 * quebrar uma delas, o teste diz qual, em que mundo. O que a remedição NÃO
 * confirmou (o tamanho do ganho das ferraduras e do machado) está no
 * motor/README.md, com os números, e não aqui — um teste que fixasse
 * números de um robô novo contra o robô antigo do documento seria
 * enganar-se.
 */
class Fase1EquilibrioTest {

  private static final int MUNDOS = 6;
  private static final Map<String, Fase1Equilibrio.Medida[]> CACHE = new HashMap<>();

  private static Fase1Equilibrio.Medida[] mede(String nome) {
    return CACHE.computeIfAbsent(nome, n -> {
      Fase1Equilibrio.Politica p = Fase1Equilibrio.politicas().stream().filter(x -> x.nome().equals(n))
          .findFirst().orElseThrow();
      Fase1Equilibrio.Medida[] m = new Fase1Equilibrio.Medida[MUNDOS];
      for (int s = 1; s <= MUNDOS; s++) m[s - 1] = Fase1Equilibrio.jogar(p, s);
      return m;
    });
  }

  private static double media(String nome) {
    double t = 0;
    for (Fase1Equilibrio.Medida m : mede(nome)) t += m.minutos();
    return t / MUNDOS;
  }

  @Test
  @DisplayName("o jogador automático é determinístico: a mesma política no mesmo mundo dá a mesma partida")
  void determinismo() {
    Fase1Equilibrio.Politica p = Fase1Equilibrio.politicas().get(0);
    assertEquals(Fase1Equilibrio.jogar(p, 3), Fase1Equilibrio.jogar(p, 3));
    assertTrue(Fase1Equilibrio.jogar(p, 1).minutos() != Fase1Equilibrio.jogar(p, 2).minutos(),
        "mundos de sementes diferentes têm de dar partidas diferentes");
  }

  @Test
  @DisplayName("sem ordem nenhuma, a fase fecha sozinha em todos os mundos, sem perder ninguém")
  void aFaseFechaSozinha() {
    for (Fase1Equilibrio.Medida m : mede("so-a-autonomia")) {
      assertEquals("vitoria", m.resultado(), "mundo: " + m.linha());
      assertEquals(14, m.degredados(), m.linha());
      assertEquals(8, m.voluntarios(), m.linha());
    }
  }

  @Test
  @DisplayName("a intensidade máxima o tempo todo é a pior jogada: acaba sem nenhum degredado, em todos os mundos")
  void forcadaSempreCustaOsDegredados() {
    for (Fase1Equilibrio.Medida m : mede("autonomia-forcada")) assertEquals(0, m.degredados(), m.linha());
    // e perde a fase em ao menos um mundo — a de graça não é uma intensidade a deixar ligada
    assertTrue(java.util.Arrays.stream(mede("autonomia-forcada")).anyMatch(m -> m.resultado().equals("derrota")));
  }

  @Test
  @DisplayName("a branda é mais lenta que a firme em todos os mundos")
  void brandaMaisLenta() {
    Fase1Equilibrio.Medida[] firme = mede("so-a-autonomia"), branda = mede("autonomia-branda");
    for (int i = 0; i < MUNDOS; i++) {
      assertTrue(branda[i].minutos() > firme[i].minutos(), "mundo " + (i + 1) + ": " + branda[i].linha()
          + " contra " + firme[i].linha());
    }
  }

  @Test
  @DisplayName("o bônus das ferraduras de graça nunca sai pior que a tecnologia comprada (o erro de 15.8)")
  void ferraduraDeGracaNaoPerdeParaAComprada() {
    Fase1Equilibrio.Medida[] gratis = mede("8-ferradura-gratis"), paga = mede("8-ferraduras");
    for (int i = 0; i < MUNDOS; i++) {
      assertTrue(gratis[i].minutos() <= paga[i].minutos(), "mundo " + (i + 1) + ": grátis " + gratis[i].linha()
          + " contra paga " + paga[i].linha());
    }
  }

  @Test
  @DisplayName("mandar os voluntários ao machado encurta a fase em média, e a fecha em todos os mundos")
  void voluntariosAoMachadoValem() {
    for (Fase1Equilibrio.Medida m : mede("8-voluntarios")) assertEquals("vitoria", m.resultado(), m.linha());
    assertTrue(media("8-voluntarios") < media("so-a-autonomia"),
        media("8-voluntarios") + " contra " + media("so-a-autonomia"));
    assertTrue(media("14-voluntarios") <= media("8-voluntarios") + 1e-9);
  }

  @Test
  @DisplayName("QUEM vai ao machado importa: mandar os degredados custa a fase em um dos mundos")
  void mandarOsDegredadosTemCusto() {
    List<String> perdidos = new ArrayList<>();
    for (Fase1Equilibrio.Medida m : mede("8-no-machado")) if (!m.resultado().equals("vitoria")) perdidos.add(m.linha());
    assertEquals(1, perdidos.size(), "os degredados ao machado: " + perdidos);
  }
}
