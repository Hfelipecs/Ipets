package br.edu.ifba.ifpets.config;

import br.edu.ifba.ifpets.util.PastaUploads;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Serve as fotos gravadas no disco em /uploads/**. */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final String local;

    public WebConfig(@Value("${app.upload-dir}") String dir) {
        try {
            // Cria a pasta já aqui: este bean pode ser montado antes do FotoStorageService.
            this.local = PastaUploads.comoLocalDeRecurso(PastaUploads.resolver(dir));
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível preparar a pasta de fotos: " + dir, e);
        }
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**").addResourceLocations(local);
    }
}
