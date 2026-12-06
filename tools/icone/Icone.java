import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * O ÍCONE DO JOGO a partir da cena renderizada pela Sonda
 * (motor/pacote/icone.json): recorta o quadrado de 600 em (500, 150),
 * reduz em etapas (cada uma pela metade, para não serrilhar) e grava os
 * PNGs de cada tamanho e um .ico com as entradas em PNG (Windows Vista em
 * diante lê assim).
 *
 *   java tools/icone/Icone.java cena.png motor/pacote
 */
public final class Icone {

  private static BufferedImage reduzir(BufferedImage img, int lado) {
    BufferedImage atual = img;
    while (atual.getWidth() / 2 >= lado) atual = escalar(atual, atual.getWidth() / 2);
    return atual.getWidth() == lado ? atual : escalar(atual, lado);
  }

  private static BufferedImage escalar(BufferedImage img, int lado) {
    BufferedImage out = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_ARGB);
    var g = out.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    g.drawImage(img, 0, 0, lado, lado, null);
    g.dispose();
    return out;
  }

  public static void main(String[] a) throws Exception {
    BufferedImage cena = ImageIO.read(new File(a[0]));
    BufferedImage quadrado = cena.getSubimage(500, 150, 600, 600);
    File dir = new File(a[1]);
    dir.mkdirs();
    int[] lados = {256, 64, 48, 32, 16};
    List<byte[]> pngs = new ArrayList<>();
    for (int lado : lados) {
      BufferedImage img = reduzir(escalar(quadrado, 512), lado);
      ImageIO.write(img, "png", new File(dir, "icone-" + lado + ".png"));
      ByteArrayOutputStream b = new ByteArrayOutputStream();
      ImageIO.write(img, "png", b);
      pngs.add(b.toByteArray());
    }
    // .ico: cabeçalho, diretório de 16 bytes por imagem, e os PNGs
    ByteArrayOutputStream ico = new ByteArrayOutputStream();
    ByteBuffer cab = ByteBuffer.allocate(6 + 16 * lados.length).order(ByteOrder.LITTLE_ENDIAN);
    cab.putShort((short) 0).putShort((short) 1).putShort((short) lados.length);
    int offset = 6 + 16 * lados.length;
    for (int i = 0; i < lados.length; i++) {
      int lado = lados[i];
      cab.put((byte) (lado >= 256 ? 0 : lado)).put((byte) (lado >= 256 ? 0 : lado));
      cab.put((byte) 0).put((byte) 0).putShort((short) 1).putShort((short) 32);
      cab.putInt(pngs.get(i).length).putInt(offset);
      offset += pngs.get(i).length;
    }
    ico.write(cab.array());
    for (byte[] p : pngs) ico.write(p);
    try (FileOutputStream f = new FileOutputStream(new File(dir, "fronteiras-de-fogo.ico"))) {
      ico.writeTo(f);
    }
    System.out.println("ícones gravados em " + dir);
  }
}
