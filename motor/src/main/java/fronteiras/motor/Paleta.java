package fronteiras.motor;

/**
 * PALETA — as cores do PALETTE do src/shared/art.js, nos mesmos nomes.
 *
 * Nomes iguais de propósito: durante a tradução, qualquer divergência
 * entre os dois arquivos tem de saltar à vista numa comparação lado a
 * lado. Os valores vieram de lá sem conversão; se um deles mudar no JS,
 * muda aqui.
 */
public final class Paleta {

  private Paleta() {
  }

  // madeira e estrutura
  public static final int WOOD_DARK = 0x4a3626;
  public static final int WOOD_MID = 0x5a4126;
  public static final int WOOD_EDGE = 0x46321d;
  public static final int WOOD_DEEP = 0x2e2114;
  public static final int WOOD_POST = 0x4a3420;

  // vegetação
  public static final int FOLIAGE = 0x3f5a38;
  public static final int FOLIAGE_FAR = 0x4c5a44;
  public static final int FIELD = 0x8a9a5a;
  public static final int FIELD_LIGHT = 0x93a468;
  public static final int GRASS = 0x7a9c4e;

  // figuras
  public static final int[] SKIN_TONES = {0xcfa876, 0xc2966a, 0xd8b283};
  public static final int[] COAT_TONES = {0x3b4a63, 0x334059, 0x42526e};
  public static final int[] SHIRT_TONES = {0x7a5a35, 0x6e5030, 0x86633c};
  public static final int BRASS = 0xd9b968;
  public static final int FACING = 0x8f2d24;
  public static final int LEATHER = 0x241a0e;
  public static final int BOOT = 0x18120a;
  public static final int TROUSER = 0xb8b0a0;
  public static final int CASSOCK = 0x1c1a18;
  public static final int TRICORN = 0x1c1712;
  public static final int HAIR = 0x241c12;
  public static final int SASH = 0x8a6b45;

  // cocar Kaingang — dualidade ritual Kamé (preto) / Kairu (vermelho).
  // Penas de ave doméstica tingidas, não penas exóticas naturais.
  public static final int KAME_BLACK = 0x171009;
  public static final int KAIRU_RED = 0x8f2418;
  public static final int CORD = 0x6b5230;

  // interface
  public static final int GOLD = 0xe0bb6f;
  public static final int HP_GOOD = 0x5c7a3d;
  public static final int HP_WARN = 0xb8862f;
  public static final int HP_BAD = 0x963826;

  /**
   * Céu de dia e céu de entardecer. A cena 03 (A Ordem do Padre) se passa
   * ao entardecer e por isso usa tons quentes — isso é intencional, não
   * divergência, então virou parâmetro.
   */
  public record Ceu(int soft, float softAlpha, int body, int shade, float shadeAlpha,
                    float bobAmp, float bobRate, float phaseRate, float wobbleAmp) {
  }

  public static final Ceu CLOUD_DAY = new Ceu(
      0xeaf4fb, 0.42f, 0xffffff, 0xd7e7f3, 0.22f, 1.4f, 0.00045f, 0.0012f, 0.9f);

  public static final Ceu CLOUD_DUSK = new Ceu(
      0xf7efe4, 0.42f, 0xfff7ee, 0xe7d4cb, 0.18f, 1.2f, 0.00038f, 0.0011f, 0.8f);
}
