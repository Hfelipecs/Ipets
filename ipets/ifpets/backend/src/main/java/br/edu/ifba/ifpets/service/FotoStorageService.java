package br.edu.ifba.ifpets.service;

import br.edu.ifba.ifpets.util.ImagemInvalidaException;
import br.edu.ifba.ifpets.util.ProcessadorImagem;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Guarda as fotos no Cloudinary. A foto continua sendo decodificada, reduzida e regravada como JPEG
 * novo (ver {@link ProcessadorImagem}) antes de subir; o nome (public_id) é gerado pelo Cloudinary.
 * No banco fica a URL https completa.
 */
@Service
public class FotoStorageService {

    /** Foto já limpa, pronta para gravar, com seu hash visual. */
    public record FotoPronta(byte[] jpeg, long hashVisual) {}

    private static final String PREFIXO = "https://res.cloudinary.com/";
    // https://res.cloudinary.com/<nuvem>/image/upload/v123/pasta/arquivo.jpg  ->  pasta/arquivo
    private static final Pattern PUBLIC_ID = Pattern.compile("/upload/(?:v\\d+/)?(.+)\\.[A-Za-z0-9]+$");

    private final Cloudinary cloudinary;
    private final String pasta;

    public FotoStorageService(@Value("${app.cloudinary.cloud-name}") String cloudName,
                              @Value("${app.cloudinary.api-key}") String apiKey,
                              @Value("${app.cloudinary.api-secret}") String apiSecret,
                              @Value("${app.cloudinary.pasta:ifpets}") String pasta) {
        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName,
                "api_key", apiKey,
                "api_secret", apiSecret,
                "secure", true));
        this.pasta = pasta;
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

    /** Sobe o JPEG e devolve a URL https da imagem. */
    public String gravar(byte[] jpeg) {
        try {
            Map<?, ?> r = cloudinary.uploader().upload(jpeg, ObjectUtils.asMap(
                    "folder", pasta,
                    "resource_type", "image"));
            return (String) r.get("secure_url");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Apaga uma foto que este serviço enviou. Fotos de demonstração e URLs antigas (/uploads/...) são ignoradas. */
    public void remover(String url) {
        if (url == null || !url.startsWith(PREFIXO)) {
            return;
        }
        Matcher m = PUBLIC_ID.matcher(url);
        if (!m.find()) {
            return;
        }
        try {
            cloudinary.uploader().destroy(m.group(1), ObjectUtils.asMap("resource_type", "image"));
        } catch (Exception ignorado) {
            // melhor esforço: imagem órfã não afeta o funcionamento
        }
    }
}