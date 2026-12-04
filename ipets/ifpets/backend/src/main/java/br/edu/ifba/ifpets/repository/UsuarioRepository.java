package br.edu.ifba.ifpets.repository;

import br.edu.ifba.ifpets.domain.Papel;
import br.edu.ifba.ifpets.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmailAndAtivoTrue(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByPapelAndAtivoTrue(Papel papel);
    List<Usuario> findAllByOrderByNomeAsc();
}
