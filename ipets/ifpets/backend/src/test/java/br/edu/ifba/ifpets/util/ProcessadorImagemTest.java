package br.edu.ifba.ifpets.util;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.*;

class ProcessadorImagemTest {

    // ------------------------------------------------------------ utilitários de teste

    /** Foto "de mentira" com formas coloridas: determinística para uma mesma semente. */
    private static BufferedImage foto(int w, int h, long semente) {
        Random r = new Random(semente);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(r.nextInt(256), r.nextInt(256), r.nextInt(256)));
        g.fillRect(0, 0, w, h);
        for (int i = 0; i < 12; i++) {
            g.setColor(new Color(r.nextInt(256), r.nextInt(256), r.nextInt(256)));
            g.fillOval(r.nextInt(w), r.nextInt(h), 20 + r.nextInt(w / 2), 20 + r.nextInt(h / 2));
        }
        g.dispose();
        return img;
    }

    private static byte[] codificar(BufferedImage img, String formato) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, formato, out);
        return out.toByteArray();
    }

    /** Insere um segmento APP1/Exif logo depois do SOI de um JPEG. */
    private static byte[] comExif(byte[] jpeg, byte[] tiff) {
        byte[] cabecalho = "Exif\0\0".getBytes(StandardCharsets.ISO_8859_1);
        int tamanho = 2 + cabecalho.length + tiff.length;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(jpeg, 0, 2);
        out.write(0xFF);
        out.write(0xE1);
        out.write(tamanho >> 8);
        out.write(tamanho & 0xFF);
        out.write(cabecalho, 0, cabecalho.length);
        out.write(tiff, 0, tiff.length);
        out.write(jpeg, 2, jpeg.length - 2);
        return out.toByteArray();
    }

    /** TIFF mínimo (little-endian) com uma única entrada: Orientation = valor. */
    private static byte[] tiffOrientacao(int valor, String textoExtra) {
        byte[] extra = textoExtra.getBytes(StandardCharsets.ISO_8859_1);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] cab = {'I', 'I', 42, 0, 8, 0, 0, 0};
        o.write(cab, 0, cab.length);
        byte[] ifd = {1, 0,                       // 1 entrada
                0x12, 0x01, 3, 0, 1, 0, 0, 0, (byte) valor, 0, 0, 0,   // tag 0x0112, SHORT, count 1, valor
                0, 0, 0, 0};                      // sem próximo IFD
        o.write(ifd, 0, ifd.length);
        o.write(extra, 0, extra.length);
        return o.toByteArray();
    }

    private static boolean contem(byte[] dados, String texto) {
        byte[] alvo = texto.getBytes(StandardCharsets.ISO_8859_1);
        for (int i = 0; i + alvo.length <= dados.length; i++) {
            int k = 0;
            while (k < alvo.length && dados[i + k] == alvo[k]) k++;
            if (k == alvo.length) return true;
        }
        return false;
    }

    private static BufferedImage ler(byte[] jpeg) throws Exception {
        return ImageIO.read(new ByteArrayInputStream(jpeg));
    }

    // ------------------------------------------------------------ casos

    @Test
    void aceitaJpegEPngReaisEDevolveJpegNovo() throws Exception {
        for (String formato : new String[]{"jpg", "png"}) {
            var r = ProcessadorImagem.processar(codificar(foto(400, 300, 1), formato));
            assertEquals(400, r.largura(), formato);
            assertEquals(300, r.altura(), formato);
            assertEquals(0xFF, r.jpeg()[0] & 0xFF, formato);
            assertEquals(0xD8, r.jpeg()[1] & 0xFF, formato);
            assertNotNull(ler(r.jpeg()), formato);
        }
    }

    @Test
    void reduzFotoGrandeMantendoAProporcao() throws Exception {
        var r = ProcessadorImagem.processar(codificar(foto(3000, 2000, 2), "jpg"));
        assertEquals(1280, r.largura());
        assertEquals(853, r.altura());
        var depois = ler(r.jpeg());
        assertEquals(1280, depois.getWidth());
    }

    @Test
    void pngComTransparenciaViraJpegComFundoBranco() throws Exception {
        BufferedImage png = new BufferedImage(300, 300, BufferedImage.TYPE_INT_ARGB);   // tudo transparente
        var r = ProcessadorImagem.processar(codificar(png, "png"));
        int pixel = ler(r.jpeg()).getRGB(150, 150) & 0xFFFFFF;
        int vermelho = (pixel >> 16) & 0xFF, verde = (pixel >> 8) & 0xFF, azul = pixel & 0xFF;
        assertTrue(vermelho > 240 && verde > 240 && azul > 240, "esperava branco, veio " + Integer.toHexString(pixel));
    }

    @Test
    void recusaArquivosQueNaoSaoImagem() {
        byte[] texto = "<?php echo 'oi'; ?> ........................".getBytes(StandardCharsets.UTF_8);
        assertThrows(ImagemInvalidaException.class, () -> ProcessadorImagem.processar(texto));
        assertThrows(ImagemInvalidaException.class, () -> ProcessadorImagem.processar(new byte[0]));
        assertThrows(ImagemInvalidaException.class, () -> ProcessadorImagem.processar(null));
        // cabeçalho de JPEG verdadeiro seguido de lixo: passa na checagem de assinatura, mas não decodifica
        byte[] lixo = new byte[64];
        lixo[0] = (byte) 0xFF; lixo[1] = (byte) 0xD8; lixo[2] = (byte) 0xFF;
        assertThrows(ImagemInvalidaException.class, () -> ProcessadorImagem.processar(lixo));
    }

    @Test
    void recusaGifEBmpMesmoSendoImagens() throws Exception {
        for (String formato : new String[]{"gif", "bmp"}) {
            byte[] dados = codificar(foto(300, 300, 3), formato);
            assertThrows(ImagemInvalidaException.class, () -> ProcessadorImagem.processar(dados), formato);
        }
    }

    @Test
    void recusaImagemPequenaDemais() throws Exception {
        var erro = assertThrows(ImagemInvalidaException.class,
                () -> ProcessadorImagem.processar(codificar(foto(100, 100, 4), "png")));
        assertTrue(erro.getMessage().contains("pequena"));
    }

    @Test
    void recusaBombaDeDescompressaoSemDecodificar() {
        // PNG só com assinatura + IHDR declarando 30000 x 30000 pixels (900 milhões)
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        o.write(assinatura, 0, 8);
        byte[] ihdr = {0, 0, 0x75, 0x30, 0, 0, 0x75, 0x30, 8, 2, 0, 0, 0};
        byte[] tipo = "IHDR".getBytes(StandardCharsets.ISO_8859_1);
        o.write(0); o.write(0); o.write(0); o.write(13);
        o.write(tipo, 0, 4);
        o.write(ihdr, 0, ihdr.length);
        CRC32 crc = new CRC32();
        crc.update(tipo);
        crc.update(ihdr);
        long c = crc.getValue();
        o.write((int) (c >> 24) & 0xFF); o.write((int) (c >> 16) & 0xFF); o.write((int) (c >> 8) & 0xFF); o.write((int) c & 0xFF);
        byte[] bomba = o.toByteArray();
        var erro = assertThrows(ImagemInvalidaException.class, () -> ProcessadorImagem.processar(bomba));
        assertTrue(erro.getMessage().contains("grande demais"), erro.getMessage());
    }

    @Test
    void descartaExifInclusiveLocalizacao() throws Exception {
        byte[] original = comExif(codificar(foto(400, 300, 5), "jpg"), tiffOrientacao(1, "LOCALIZACAO-GPS-SECRETA"));
        assertTrue(contem(original, "LOCALIZACAO-GPS-SECRETA"));     // o arquivo de entrada tem o dado sensível
        var r = ProcessadorImagem.processar(original);
        assertFalse(contem(r.jpeg(), "LOCALIZACAO-GPS-SECRETA"));
        assertFalse(contem(r.jpeg(), "Exif"));
    }

    @Test
    void corrigeARotacaoQueOCelularGravouNoExif() throws Exception {
        // 300x200 deitada: metade esquerda vermelha, metade direita azul
        BufferedImage img = new BufferedImage(300, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.RED);  g.fillRect(0, 0, 150, 200);
        g.setColor(Color.BLUE); g.fillRect(150, 0, 150, 200);
        g.dispose();
        byte[] jpeg = comExif(codificar(img, "jpg"), tiffOrientacao(6, ""));   // 6 = girar 90 graus horário

        var r = ProcessadorImagem.processar(jpeg);
        assertEquals(200, r.largura());
        assertEquals(300, r.altura());
        BufferedImage saida = ler(r.jpeg());
        int topo = saida.getRGB(100, 20), base = saida.getRGB(100, 280);
        assertTrue(((topo >> 16) & 0xFF) > 200 && (topo & 0xFF) < 80, "o topo deveria ser vermelho");
        assertTrue((base & 0xFF) > 200 && ((base >> 16) & 0xFF) < 80, "a base deveria ser azul");
    }

    @Test
    void aplicaTodasAsOrientacoesDoExif() {
        // imagem 4x2 com só o pixel (0,0) vermelho
        BufferedImage base = new BufferedImage(4, 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = base.createGraphics();
        g.setColor(Color.WHITE); g.fillRect(0, 0, 4, 2);
        g.dispose();
        base.setRGB(0, 0, Color.RED.getRGB());

        int[][] esperado = {   // orientacao, largura, altura, x, y do pixel vermelho
                {1, 4, 2, 0, 0}, {2, 4, 2, 3, 0}, {3, 4, 2, 3, 1}, {4, 4, 2, 0, 1},
                {5, 2, 4, 0, 0}, {6, 2, 4, 1, 0}, {7, 2, 4, 1, 3}, {8, 2, 4, 0, 3}};
        for (int[] e : esperado) {
            BufferedImage out = ProcessadorImagem.aplicarOrientacao(base, e[0]);
            assertEquals(e[1], out.getWidth(), "largura, orientação " + e[0]);
            assertEquals(e[2], out.getHeight(), "altura, orientação " + e[0]);
            assertEquals(Color.RED.getRGB(), out.getRGB(e[3], e[4]), "pixel vermelho, orientação " + e[0]);
            int vermelhos = 0;
            for (int y = 0; y < out.getHeight(); y++)
                for (int x = 0; x < out.getWidth(); x++)
                    if (out.getRGB(x, y) == Color.RED.getRGB()) vermelhos++;
            assertEquals(1, vermelhos, "só um pixel vermelho, orientação " + e[0]);
        }
    }

    @Test
    void leOrientacaoDoExifEmAmbasAsOrdensDeBytes() throws Exception {
        byte[] jpeg = codificar(foto(300, 300, 6), "jpg");
        assertEquals(1, ProcessadorImagem.lerOrientacaoExif(jpeg));                                    // sem EXIF
        assertEquals(8, ProcessadorImagem.lerOrientacaoExif(comExif(jpeg, tiffOrientacao(8, ""))));   // little-endian
        assertEquals(3, ProcessadorImagem.lerOrientacaoExif(comExif(jpeg, tiffOrientacao(3, "xx"))));

        byte[] grande = {'M', 'M', 0, 42, 0, 0, 0, 8,            // big-endian
                0, 1, 0x01, 0x12, 0, 3, 0, 0, 0, 1, 0, 6, 0, 0, 0, 0, 0, 0};
        assertEquals(6, ProcessadorImagem.lerOrientacaoExif(comExif(jpeg, grande)));

        assertEquals(1, ProcessadorImagem.lerOrientacaoExif(comExif(jpeg, tiffOrientacao(99, ""))));   // valor fora de 1..8
        assertEquals(1, ProcessadorImagem.lerOrientacaoExif(new byte[]{1, 2, 3}));                      // não é JPEG
    }

    @Test
    void hashVisualAcusaAMesmaFotoMesmoRecomprimidaOuReduzida() throws Exception {
        BufferedImage a = foto(800, 600, 7);
        var original = ProcessadorImagem.processar(codificar(a, "png"));
        var recomprimida = ProcessadorImagem.processar(codificar(a, "jpg"));
        var menor = ProcessadorImagem.processar(codificar(ProcessadorImagem.reduzir(a, 400, 300, BufferedImage.TYPE_INT_RGB), "jpg"));
        assertTrue(ProcessadorImagem.distancia(original.hashVisual(), recomprimida.hashVisual()) <= ProcessadorImagem.DISTANCIA_MESMA_FOTO);
        assertTrue(ProcessadorImagem.distancia(original.hashVisual(), menor.hashVisual()) <= ProcessadorImagem.DISTANCIA_MESMA_FOTO);

        int diferentes = 0;
        for (long semente = 100; semente < 120; semente++) {
            var outra = ProcessadorImagem.processar(codificar(foto(800, 600, semente), "jpg"));
            if (ProcessadorImagem.distancia(original.hashVisual(), outra.hashVisual()) > ProcessadorImagem.DISTANCIA_MESMA_FOTO) diferentes++;
        }
        assertTrue(diferentes >= 18, "fotos diferentes deveriam quase sempre ter hash distante; distantes: " + diferentes + "/20");
    }
}
