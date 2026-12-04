package br.edu.ifba.ifpets.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** A lógica de imagem em si é testada em ProcessadorImagemTest; aqui só a integração com o disco e com o Spring. */
class FotoStorageServiceTest {

    @TempDir
    Path pasta;

    private static byte[] imagem(String formato) throws Exception {
        BufferedImage img = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 300; x++) for (int y = 0; y < 300; y++) img.setRGB(x, y, (x * 255 / 300) << 16 | (y * 255 / 300) << 8);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, formato, out);
        return out.toByteArray();
    }

    @Test
    void preparaFotoRealComoJpegNovo() throws Exception {
        var s = new FotoStorageService(pasta.toString());
        var pronta = s.preparar(new MockMultipartFile("fotos", "a.png", "image/png", imagem("png")));
        assertEquals((byte) 0xFF, pronta.jpeg()[0]);
        assertEquals((byte) 0xD8, pronta.jpeg()[1]);
    }

    @Test
    void recusaArquivoQueSoDizQueEImagem() throws Exception {
        var s = new FotoStorageService(pasta.toString());
        var falso = new MockMultipartFile("fotos", "foto.jpg", "image/jpeg",
                "<?php echo 'oi'; ?> ..............".getBytes(StandardCharsets.UTF_8));
        assertThrows(ResponseStatusException.class, () -> s.preparar(falso));
        var vazio = new MockMultipartFile("fotos", "foto.jpg", "image/jpeg", new byte[0]);
        assertThrows(ResponseStatusException.class, () -> s.preparar(vazio));
        assertThrows(ResponseStatusException.class, () -> s.preparar(null));
    }

    @Test
    void gravaComNomeGeradoPeloServidorERemove() throws Exception {
        var s = new FotoStorageService(pasta.toString());
        String url = s.gravar(imagem("jpg"));
        assertTrue(url.startsWith("/uploads/"));
        assertTrue(url.endsWith(".jpg"));
        assertFalse(url.contains(".."));
        Path arquivo = pasta.resolve(url.substring("/uploads/".length()));
        assertTrue(Files.exists(arquivo));
        s.remover(url);
        assertFalse(Files.exists(arquivo));
    }

    @Test
    void removerIgnoraCaminhosForaDaPasta() throws Exception {
        var s = new FotoStorageService(pasta.resolve("uploads").toString());
        Path fora = pasta.resolve("segredo.txt");
        Files.writeString(fora, "x");
        s.remover("/uploads/../segredo.txt");
        s.remover("/demo/thor.svg");
        s.remover(null);
        assertTrue(Files.exists(fora));
    }
}
