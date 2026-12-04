package br.edu.ifba.ifpets.config;

import br.edu.ifba.ifpets.domain.Papel;
import br.edu.ifba.ifpets.domain.Usuario;
import br.edu.ifba.ifpets.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Cria o primeiro admin se a tabela estiver vazia. No perfil "prod" a senha de exemplo é barrada. */
@Component
@Order(1)
public class AdminSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String email, senha, nome;

    public AdminSeeder(UsuarioRepository usuarios, PasswordEncoder encoder,
                       @Value("${app.admin.email}") String email,
                       @Value("${app.admin.senha}") String senha,
                       @Value("${app.admin.nome}") String nome) {
        this.usuarios = usuarios; this.encoder = encoder;
        this.email = email; this.senha = senha; this.nome = nome;
    }

    @Override
    public void run(String... args) {
        if (usuarios.count() == 0) {
            Usuario u = new Usuario();
            u.setNome(nome);
            u.setEmail(email.trim().toLowerCase());
            u.setSenhaHash(encoder.encode(senha));
            u.setPapel(Papel.ADMIN);
            usuarios.save(u);
            if ("admin123".equals(senha)) {
                log.warn("Admin criado com a senha de EXEMPLO ({}). Use apenas para testes locais.", email);
            }
        }
    }
}
