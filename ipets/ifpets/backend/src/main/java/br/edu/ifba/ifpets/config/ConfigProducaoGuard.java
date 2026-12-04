package br.edu.ifba.ifpets.config;

import br.edu.ifba.ifpets.domain.Usuario;
import br.edu.ifba.ifpets.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Só no perfil "prod": a aplicação se recusa a subir com segredo ou senha de exemplo.
 * Rode com SPRING_PROFILES_ACTIVE=prod ao publicar.
 */
@Component
@Profile("prod")
public class ConfigProducaoGuard implements CommandLineRunner {

    private static final String ADMIN_PADRAO = "admin@ifpets.local";
    private static final String SENHA_PADRAO = "admin123";

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public ConfigProducaoGuard(@Value("${app.jwt.secret}") String segredo,
                               @Value("${app.admin.senha}") String senha,
                               @Value("${app.admin.email}") String email,
                               @Value("${app.demo-data:false}") boolean demo,
                               UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;

        List<String> problemas = new ArrayList<>();
        if (segredo.getBytes(StandardCharsets.UTF_8).length < 32 || segredo.startsWith("troque-")) {
            problemas.add("JWT_SECRET está curto (mínimo 32 caracteres) ou é o valor de exemplo.");
        }
        if (senha.length() < 10 || SENHA_PADRAO.equals(senha)) {
            problemas.add("ADMIN_SENHA precisa ter pelo menos 10 caracteres e não pode ser a senha de exemplo.");
        }
        if (ADMIN_PADRAO.equalsIgnoreCase(email)) {
            problemas.add("ADMIN_EMAIL não pode ser o e-mail de exemplo (" + ADMIN_PADRAO + ").");
        }
        if (demo) {
            problemas.add("DEMO_DATA=true não é permitido em produção.");
        }
        if (!problemas.isEmpty()) {
            throw new IllegalStateException("Configuração insegura para produção:\n - " + String.join("\n - ", problemas));
        }
    }

    /** Barra também um banco antigo que ainda tenha o admin com a senha de exemplo. */
    @Override
    public void run(String... args) {
        usuarios.findByEmailAndAtivoTrue(ADMIN_PADRAO)
                .map(Usuario::getSenhaHash)
                .filter(hash -> encoder.matches(SENHA_PADRAO, hash))
                .ifPresent(h -> {
                    throw new IllegalStateException("O banco tem o admin " + ADMIN_PADRAO
                            + " com a senha de exemplo. Troque a senha ou desative essa conta antes de publicar.");
                });
    }
}
