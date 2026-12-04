package br.edu.ifba.ifpets.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Resolve a pasta de fotos e o endereço dela para o Spring servir os arquivos em /uploads/**. */
public final class PastaUploads {

    private PastaUploads() {}

    /** Caminho absoluto da pasta, criando-a se ainda não existir. */
    public static Path resolver(String dir) throws IOException {
        Path pasta = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(pasta);
        return pasta;
    }

    /**
     * Endereço "file:///.../uploads/" para o ResourceHandler. A barra final é obrigatória: sem ela o Spring
     * junta "uploads" + "arquivo.jpg" em "uploadsarquivo.jpg" e responde 404. Path.toUri() só coloca essa
     * barra quando a pasta já existe, por isso ela é garantida aqui.
     */
    public static String comoLocalDeRecurso(Path pasta) {
        String uri = pasta.toUri().toString();
        return uri.endsWith("/") ? uri : uri + "/";
    }
}
