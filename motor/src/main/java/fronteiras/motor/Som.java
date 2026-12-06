package fronteiras.motor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;

/**
 * AS DUAS MÚSICAS DO JOGO, como na web: a da abertura (abertura.mp3, a 55%)
 * só toca nela; a da partida (jogo.mp3) é baixa DE VERDADE — 16%, o VOLUME
 * da trilha.js — e cala enquanto a abertura roda. As duas obedecem a UMA
 * preferência de mudo, guardada entre uma execução e outra (a
 * 'guarapuava.som.mudo' da web vira a preferência "som.mudo" daqui).
 *
 * Sem dispositivo de som (o CI, uma máquina sem placa de áudio) o libGDX
 * cai no áudio mudo e nada aqui quebra.
 */
public final class Som {

  static final float VOLUME_ABERTURA = 0.55f, VOLUME_JOGO = 0.16f;

  private static Music abertura, jogo;
  private static boolean mudo;
  private static boolean carregado;

  private Som() {
  }

  static Preferences prefs() {
    return Gdx.app.getPreferences("fronteiras-de-fogo");
  }

  private static void carregar() {
    if (carregado) return;
    carregado = true;
    try {
      mudo = prefs().getBoolean("som.mudo", false);
      abertura = Gdx.audio.newMusic(Gdx.files.classpath("abertura/abertura.mp3"));
      abertura.setLooping(true);
      abertura.setVolume(VOLUME_ABERTURA);
      jogo = Gdx.audio.newMusic(Gdx.files.classpath("abertura/jogo.mp3"));
      jogo.setLooping(true);
      jogo.setVolume(VOLUME_JOGO);
    } catch (RuntimeException e) {
      // sem áudio no sistema: o jogo segue calado
      abertura = jogo = null;
    }
  }

  public static boolean mudo() {
    carregar();
    return mudo;
  }

  /** Liga ou desliga o som do jogo inteiro, e lembra da escolha. */
  public static void definirMudo(boolean v) {
    carregar();
    mudo = v;
    try {
      prefs().putBoolean("som.mudo", v).flush();
    } catch (RuntimeException e) { /* sem onde gravar: vale só nesta execução */ }
    if (v) {
      if (abertura != null) abertura.pause();
      if (jogo != null) jogo.pause();
    }
  }

  /** Durante a abertura: a dela toca, a do jogo cala. */
  public static void tocarAbertura() {
    carregar();
    if (jogo != null) jogo.pause();
    if (abertura != null && !mudo) abertura.play();
  }

  public static void pararAbertura() {
    carregar();
    if (abertura != null) abertura.stop();
  }

  /** A música da partida, no menu e na batalha. */
  public static void tocarJogo() {
    carregar();
    if (jogo != null && !mudo && !jogo.isPlaying()) jogo.play();
  }

  public static void dispose() {
    if (abertura != null) abertura.dispose();
    if (jogo != null) jogo.dispose();
  }
}
