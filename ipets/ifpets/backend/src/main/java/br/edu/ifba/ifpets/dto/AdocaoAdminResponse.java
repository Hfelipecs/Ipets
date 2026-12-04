package br.edu.ifba.ifpets.dto;

import br.edu.ifba.ifpets.domain.*;

import java.time.LocalDateTime;

public record AdocaoAdminResponse(
        Long id, Long animalId, String animalNome, String nome, String telefone, String email,
        String cidade, TipoMoradia tipoMoradia, StatusSolicitacao status, LocalDateTime createdAt) {

    public static AdocaoAdminResponse from(SolicitacaoAdocao s) {
        return new AdocaoAdminResponse(s.getId(), s.getAnimal().getId(), s.getAnimal().getNome(),
                s.getNome(), s.getTelefone(), s.getEmail(), s.getCidade(), s.getTipoMoradia(),
                s.getStatus(), s.getCreatedAt());
    }
}
