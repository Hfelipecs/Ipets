package br.edu.ifba.ifpets.dto;

import br.edu.ifba.ifpets.domain.Papel;
import br.edu.ifba.ifpets.domain.Usuario;

import java.time.LocalDateTime;

public record UsuarioResponse(Long id, String nome, String email, Papel papel, boolean ativo, LocalDateTime createdAt) {
    public static UsuarioResponse from(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.getPapel(), u.isAtivo(), u.getCreatedAt());
    }
}
