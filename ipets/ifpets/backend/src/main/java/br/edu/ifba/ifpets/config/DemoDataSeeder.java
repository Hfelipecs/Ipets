package br.edu.ifba.ifpets.config;

import br.edu.ifba.ifpets.domain.*;
import br.edu.ifba.ifpets.repository.AnimalRepository;
import br.edu.ifba.ifpets.repository.UsuarioRepository;
import br.edu.ifba.ifpets.util.CatalogoOpcoes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * SÓ PARA TESTES (DEMO_DATA=true): cria uma conta de ONG e alguns animais fictícios (os nomes não têm marca; a vitrine é identificada pelas fotos em /demo) com ilustrações
 * em /demo/*.svg (servidas pelo front-end). O perfil "prod" não aceita esta opção.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.demo-data", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final AnimalRepository animais;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public DemoDataSeeder(AnimalRepository animais, UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.animais = animais; this.usuarios = usuarios; this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (!usuarios.existsByEmailIgnoreCase("ong@ifpets.local")) {
            Usuario u = new Usuario();
            u.setNome("ONG de Teste");
            u.setEmail("ong@ifpets.local");
            u.setSenhaHash(encoder.encode("ong12345"));
            u.setPapel(Papel.ONG);
            usuarios.save(u);
        }
        if (animais.count() > 0) {
            return;
        }
        criar("Caramelo", Especie.CACHORRO, CatalogoOpcoes.SRD, Sexo.MACHO, Porte.MEDIO, 30, true, true, "caramelo.svg");
        criar("Mel", Especie.CACHORRO, CatalogoOpcoes.SRD, Sexo.FEMEA, Porte.PEQUENO, 8, false, true, "mel.svg");
        criar("Thor", Especie.CACHORRO, "Pastor Alemão", Sexo.MACHO, Porte.GRANDE, 60, true, true, "thor.svg");
        criar("Luna", Especie.GATO, CatalogoOpcoes.SRD, Sexo.FEMEA, Porte.PEQUENO, 14, true, true, "luna.svg");
        criar("Pipoca", Especie.GATO, CatalogoOpcoes.SRD, Sexo.MACHO, Porte.PEQUENO, 4, false, false, "pipoca.svg");
        criar("Nina", Especie.GATO, "Persa", Sexo.FEMEA, Porte.PEQUENO, 110, true, true, "nina.svg");
        log.warn("DEMO_DATA ativo: animais fictícios e usuário ong@ifpets.local criados. NÃO use em produção.");
    }

    private void criar(String nome, Especie especie, String raca, Sexo sexo, Porte porte, int meses,
                       boolean castrado, boolean vacinado, String arquivo) {
        Animal a = new Animal();
        a.setNome(nome);
        a.setEspecie(especie);
        a.setRaca(raca);
        a.setSexo(sexo);
        a.setPorte(porte);
        a.setIdadeMeses(meses);
        a.setCastrado(castrado);
        a.setVacinado(vacinado);
        a.setStatus(StatusAnimal.DISPONIVEL);
        AnimalFoto f = new AnimalFoto();
        f.setUrl("/demo/" + arquivo);
        f.setPrincipal(true);
        a.addFoto(f);
        animais.save(a);
    }
}
