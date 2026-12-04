package br.edu.ifba.ifpets.service;

import br.edu.ifba.ifpets.util.ImagemInvalidaException;
import br.edu.ifba.ifpets.util.ProcessadorImagem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Grava no disco (em Docker, num volume). Trocar por S3/Cloudinary depois, sem mudar quem chama.
 * Nada do que o usuário envia é guardado como veio: a foto é decodificada, reduzida e regravada como
 * JPEG novo (ver {@link ProcessadorImagem}), e o nome do arquivo é sempre gerado pelo servidor.
 */
@Service
public class FotoStorageService {

    /** Foto já limpa, pronta para gravar, com seu hash visual. */
    public record FotoPronta(byte[] jpeg, long hashVisual) {}

    private final Path pasta;

    public FotoStorageService(@Value("${app.upload-dir}") String dir) throws IOException {
        this.pasta = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(pasta);
    }

    /** Valida pelo conteúdo e processa. Lança 400 com mensagem amigável se não for uma foto aceitável. */
    public FotoPronta preparar(MultipartFile f) {
        if (f == null || f.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uma das fotos veio vazia.");
        }
        try {
            var r = ProcessadorImagem.processar(f.getBytes());
            return new FotoPronta(r.jpeg(), r.hashVisual());
        } catch (ImagemInvalidaException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Nome gerado pelo servidor (UUID): nunca usamos o nome enviado pelo cliente. */
    public String gravar(byte[] jpeg) {
        String nome = UUID.randomUUID() + ".jpg";
        try {
            Files.write(pasta.resolve(nome), jpeg);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return "/uploads/" + nome;
    }

    /** Apaga uma foto gravada por este serviço (desfaz cadastro que falhou, ou exclusão de animal). */
    public void remover(String url) {
        if (url == null || !url.startsWith("/uploads/")) {
            return;   // fotos de demonstração (/demo/...) não são daqui
        }
        Path alvo = pasta.resolve(url.substring("/uploads/".length())).normalize();
        if (!alvo.startsWith(pasta)) {
            return;   // proteção contra caminhos fora da pasta de uploads
        }
        try {
            Files.deleteIfExists(alvo);
        } catch (IOException ignorado) {
            // melhor esforço: arquivo órfão não afeta o funcionamento
        }
    }
}
