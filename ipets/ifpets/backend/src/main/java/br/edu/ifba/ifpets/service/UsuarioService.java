package br.edu.ifba.ifpets.service;

import br.edu.ifba.ifpets.domain.Papel;
import br.edu.ifba.ifpets.domain.Usuario;
import br.edu.ifba.ifpets.dto.UsuarioRequest;
import br.edu.ifba.ifpets.dto.UsuarioResponse;
import br.edu.ifba.ifpets.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Gestão das contas de ONG e administradores (somente ADMIN acessa). */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarios.findAllByOrderByNomeAsc().stream().map(UsuarioResponse::from).toList();
    }

    @Transactional
    public UsuarioResponse criar(UsuarioRequest r) {
        String email = r.email().trim().toLowerCase();
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um usuário com este e-mail.");
        }
        Usuario u = new Usuario();
        u.setNome(r.nome().trim());
        u.setEmail(email);
        u.setSenhaHash(encoder.encode(r.senha()));
        u.setPapel(r.papel());
        return UsuarioResponse.from(usuarios.save(u));
    }

    @Transactional
    public UsuarioResponse alterarAtivo(Long id, boolean ativo, String emailQuemPede) {
        Usuario u = buscar(id);
        if (!ativo) {
            if (u.getEmail().equalsIgnoreCase(emailQuemPede)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Você não pode desativar a sua própria conta.");
            }
            if (u.isAtivo() && u.getPapel() == Papel.ADMIN && usuarios.countByPapelAndAtivoTrue(Papel.ADMIN) <= 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Não é possível desativar o último administrador.");
            }
        }
        u.setAtivo(ativo);
        return UsuarioResponse.from(u);
    }

    @Transactional
    public void redefinirSenha(Long id, String novaSenha) {
        buscar(id).setSenhaHash(encoder.encode(novaSenha));
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
    }
}
