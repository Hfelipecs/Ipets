package br.edu.ifba.ifpets.util;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

/**
 * Recebe os bytes enviados pelo usuário e só devolve uma foto "limpa":
 * <ul>
 *   <li>confere pelo CONTEÚDO que é JPEG ou PNG de verdade e que dá para decodificar;</li>
 *   <li>recusa imagens minúsculas ou gigantes (proteção contra "bomba de descompressão");</li>
 *   <li>corrige a rotação do celular (EXIF) e reduz para no máximo 1280 px;</li>
 *   <li>regrava como JPEG novo, o que descarta EXIF (inclusive GPS) e qualquer dado escondido no arquivo;</li>
 *   <li>calcula um dHash de 64 bits para detectar a mesma foto cadastrada outra vez.</li>
 * </ul>
 * Java puro (sem Spring), para poder ser testado isoladamente.
 */
public final class ProcessadorImagem {

    public static final int LADO_MAXIMO = 1280;
    public static final int LADO_MINIMO = 200;
    public static final long PIXELS_MAXIMOS = 24_000_000L;
    private static final float QUALIDADE_JPEG = 0.85f;
    /** Diferença mínima de brilho (0 a 255) para contar como "mais claro"; evita que ruído de compressão vire bit. */
    private static final int TOLERANCIA_HASH = 3;
    /** Até esta distância (de 64 bits) duas fotos são consideradas a mesma. */
    public static final int DISTANCIA_MESMA_FOTO = 8;

    public record Resultado(byte[] jpeg, int largura, int altura, long hashVisual) {}

    private ProcessadorImagem() {}

    public static Resultado processar(byte[] bytes) throws ImagemInvalidaException {
        if (bytes == null || bytes.length < 16 || !pareceJpegOuPng(bytes)) {
            throw new ImagemInvalidaException("Formato inválido. Use uma foto em JPG ou PNG.");
        }
        BufferedImage original = decodificar(bytes);

        int orientacao = lerOrientacaoExif(bytes);
        BufferedImage orientada = aplicarOrientacao(original, orientacao);

        int maior = Math.max(orientada.getWidth(), orientada.getHeight());
        BufferedImage reduzida = maior > LADO_MAXIMO
                ? reduzir(orientada, Math.max(1, orientada.getWidth() * LADO_MAXIMO / maior),
                                     Math.max(1, orientada.getHeight() * LADO_MAXIMO / maior), BufferedImage.TYPE_INT_RGB)
                : paraRgb(orientada);

        long hash = dHash(reduzida);
        return new Resultado(codificarJpeg(reduzida), reduzida.getWidth(), reduzida.getHeight(), hash);
    }

    // ---------------------------------------------------------------- leitura

    static boolean pareceJpegOuPng(byte[] b) {
        boolean jpeg = (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
        boolean png = (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
        return jpeg || png;
    }

    private static BufferedImage decodificar(byte[] bytes) throws ImagemInvalidaException {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(in);
            if (!leitores.hasNext()) {
                throw new ImagemInvalidaException("Não foi possível ler a foto. Tente outra imagem.");
            }
            ImageReader leitor = leitores.next();
            try {
                String formato = leitor.getFormatName().toLowerCase();
                if (!formato.equals("jpeg") && !formato.equals("png")) {
                    throw new ImagemInvalidaException("Formato inválido. Use uma foto em JPG ou PNG.");
                }
                leitor.setInput(in, false, true);
                int largura = leitor.getWidth(0);      // lê só o cabeçalho, sem decodificar a imagem
                int altura = leitor.getHeight(0);
                if (Math.min(largura, altura) < LADO_MINIMO) {
                    throw new ImagemInvalidaException("A foto é pequena demais. Use uma imagem com pelo menos "
                            + LADO_MINIMO + " x " + LADO_MINIMO + " pixels.");
                }
                if ((long) largura * altura > PIXELS_MAXIMOS) {
                    throw new ImagemInvalidaException("A foto é grande demais. Reduza a resolução e tente de novo.");
                }
                ImageReadParam param = leitor.getDefaultReadParam();
                int salto = Math.max(1, Math.max(largura, altura) / LADO_MAXIMO);   // lê já reduzida se for enorme
                if (salto > 1) param.setSourceSubsampling(salto, salto, 0, 0);
                BufferedImage img = leitor.read(0, param);
                if (img == null) {
                    throw new ImagemInvalidaException("Não foi possível ler a foto. Tente outra imagem.");
                }
                return img;
            } finally {
                leitor.dispose();
            }
        } catch (IOException | RuntimeException e) {
            throw new ImagemInvalidaException("Não foi possível ler a foto. Tente outra imagem.");
        }
    }

    // ---------------------------------------------------------------- orientação (EXIF)

    /** Lê a orientação (1 a 8) do EXIF de um JPEG. Devolve 1 (normal) se não houver ou se algo estiver estranho. */
    public static int lerOrientacaoExif(byte[] b) {
        if (b.length < 4 || (b[0] & 0xFF) != 0xFF || (b[1] & 0xFF) != 0xD8) return 1;
        int i = 2;
        while (i + 4 <= b.length) {
            if ((b[i] & 0xFF) != 0xFF) return 1;
            int marcador = b[i + 1] & 0xFF;
            if (marcador == 0xFF) { i++; continue; }                                  // preenchimento
            if (marcador == 0x01 || (marcador >= 0xD0 && marcador <= 0xD8)) { i += 2; continue; }
            if (marcador == 0xDA || marcador == 0xD9) return 1;                      // início da imagem / fim
            int tamanho = ((b[i + 2] & 0xFF) << 8) | (b[i + 3] & 0xFF);
            if (tamanho < 2) return 1;
            int fimSegmento = Math.min(b.length, i + 2 + tamanho);
            if (marcador == 0xE1 && i + 10 <= fimSegmento
                    && b[i + 4] == 'E' && b[i + 5] == 'x' && b[i + 6] == 'i' && b[i + 7] == 'f'
                    && b[i + 8] == 0 && b[i + 9] == 0) {
                return orientacaoDoTiff(b, i + 10, fimSegmento);
            }
            i += 2 + tamanho;
        }
        return 1;
    }

    private static int orientacaoDoTiff(byte[] b, int base, int fim) {
        if (base + 8 > fim) return 1;
        boolean pequeno;
        if (b[base] == 'I' && b[base + 1] == 'I') pequeno = true;
        else if (b[base] == 'M' && b[base + 1] == 'M') pequeno = false;
        else return 1;
        long deslocamento = u32(b, base + 4, pequeno);
        long ifd = base + deslocamento;
        if (deslocamento < 8 || ifd + 2 > fim) return 1;
        int n = u16(b, (int) ifd, pequeno);
        for (int k = 0; k < n; k++) {
            long entrada = ifd + 2 + 12L * k;
            if (entrada + 12 > fim) return 1;
            if (u16(b, (int) entrada, pequeno) == 0x0112) {
                int v = u16(b, (int) entrada + 8, pequeno);
                return (v >= 1 && v <= 8) ? v : 1;
            }
        }
        return 1;
    }

    private static int u16(byte[] b, int p, boolean pequeno) {
        int a = b[p] & 0xFF, c = b[p + 1] & 0xFF;
        return pequeno ? (c << 8) | a : (a << 8) | c;
    }

    private static long u32(byte[] b, int p, boolean pequeno) {
        long r = 0;
        for (int k = 0; k < 4; k++) {
            int v = b[p + (pequeno ? 3 - k : k)] & 0xFF;
            r = (r << 8) | v;
        }
        return r;
    }

    /** Gira/espelha a imagem conforme o código de orientação do EXIF (2 a 8). 1 devolve a própria imagem. */
    public static BufferedImage aplicarOrientacao(BufferedImage src, int orientacao) {
        int w = src.getWidth(), h = src.getHeight();
        AffineTransform t;
        boolean troca = false;
        switch (orientacao) {
            case 2 -> t = new AffineTransform(-1, 0, 0, 1, w, 0);      // espelho horizontal
            case 3 -> t = new AffineTransform(-1, 0, 0, -1, w, h);     // 180 graus
            case 4 -> t = new AffineTransform(1, 0, 0, -1, 0, h);      // espelho vertical
            case 5 -> { t = new AffineTransform(0, 1, 1, 0, 0, 0); troca = true; }
            case 6 -> { t = new AffineTransform(0, 1, -1, 0, h, 0); troca = true; }   // 90 horário
            case 7 -> { t = new AffineTransform(0, -1, -1, 0, h, w); troca = true; }
            case 8 -> { t = new AffineTransform(0, -1, 1, 0, 0, w); troca = true; }   // 90 anti-horário
            default -> { return src; }
        }
        BufferedImage dst = new BufferedImage(troca ? h : w, troca ? w : h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, dst.getWidth(), dst.getHeight());
        g.drawImage(src, t, null);
        g.dispose();
        return dst;
    }

    // ---------------------------------------------------------------- redução e saída

    private static BufferedImage paraRgb(BufferedImage src) {
        if (src.getType() == BufferedImage.TYPE_INT_RGB) return src;
        BufferedImage dst = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setColor(Color.WHITE);                      // PNG com transparência vira fundo branco
        g.fillRect(0, 0, dst.getWidth(), dst.getHeight());
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return dst;
    }

    /** Reduz em etapas (metade por vez), que dá resultado bem mais nítido que um salto único. */
    static BufferedImage reduzir(BufferedImage src, int largura, int altura, int tipo) {
        BufferedImage atual = src;
        while (atual.getWidth() / 2 >= largura && atual.getHeight() / 2 >= altura) {
            atual = escalar(atual, atual.getWidth() / 2, atual.getHeight() / 2, BufferedImage.TYPE_INT_RGB);
        }
        return escalar(atual, largura, altura, tipo);
    }

    private static BufferedImage escalar(BufferedImage src, int largura, int altura, int tipo) {
        BufferedImage dst = new BufferedImage(largura, altura, tipo);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        if (tipo == BufferedImage.TYPE_INT_RGB) {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, largura, altura);
        }
        g.drawImage(src, 0, 0, largura, altura, null);
        g.dispose();
        return dst;
    }

    private static byte[] codificarJpeg(BufferedImage rgb) throws ImagemInvalidaException {
        Iterator<ImageWriter> escritores = ImageIO.getImageWritersByFormatName("jpeg");
        if (!escritores.hasNext()) {
            throw new IllegalStateException("O servidor não tem suporte a JPEG.");
        }
        ImageWriter escritor = escritores.next();
        try (ByteArrayOutputStream saida = new ByteArrayOutputStream();
             MemoryCacheImageOutputStream fluxo = new MemoryCacheImageOutputStream(saida)) {
            ImageWriteParam param = escritor.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(QUALIDADE_JPEG);
            escritor.setOutput(fluxo);
            escritor.write(null, new IIOImage(rgb, null, null), param);   // sem metadados: nada de EXIF/GPS
            fluxo.flush();
            return saida.toByteArray();
        } catch (IOException e) {
            throw new ImagemInvalidaException("Não foi possível processar a foto. Tente outra imagem.");
        } finally {
            escritor.dispose();
        }
    }

    // ---------------------------------------------------------------- hash visual

    /** dHash: compara o brilho de pixels vizinhos numa miniatura 9x8. Fotos parecidas geram hashes parecidos. */
    public static long dHash(BufferedImage img) {
        BufferedImage mini = reduzir(img, 9, 8, BufferedImage.TYPE_BYTE_GRAY);
        long hash = 0;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int a = mini.getRaster().getSample(x, y, 0);
                int b = mini.getRaster().getSample(x + 1, y, 0);
                hash = (hash << 1) | (a - b > TOLERANCIA_HASH ? 1 : 0);
            }
        }
        return hash;
    }

    /** Quantos bits diferem entre dois hashes (0 = visualmente igual). */
    public static int distancia(long a, long b) {
        return Long.bitCount(a ^ b);
    }
}
