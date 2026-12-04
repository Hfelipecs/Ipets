package br.edu.ifba.ifpets.util;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PastaUploadsTest {

    @Test
    void enderecoSempreTerminaEmBarraMesmoQuandoAPastaAindaNaoExiste() throws Exception {
        Path base = Files.createTempDirectory("ifpets-teste");
        Path aindaNaoExiste = base.resolve("uploads");

        // premissa que causava o 404: o JDK só põe a barra final se a pasta já existir
        assertFalse(aindaNaoExiste.toUri().toString().endsWith("/"));

        assertTrue(PastaUploads.comoLocalDeRecurso(aindaNaoExiste).endsWith("/"));
        Files.createDirectories(aindaNaoExiste);
        assertTrue(PastaUploads.comoLocalDeRecurso(aindaNaoExiste).endsWith("/"));
    }

    @Test
    void resolverCriaAPastaEDevolveCaminhoAbsoluto() throws Exception {
        Path base = Files.createTempDirectory("ifpets-teste");
        Path pasta = PastaUploads.resolver(base.resolve("a").resolve("fotos").toString());
        assertTrue(Files.isDirectory(pasta));
        assertTrue(pasta.isAbsolute());
        assertTrue(PastaUploads.comoLocalDeRecurso(pasta).startsWith("file:"));
    }
}
