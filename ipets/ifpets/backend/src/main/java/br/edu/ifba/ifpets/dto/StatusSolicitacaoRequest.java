package br.edu.ifba.ifpets.dto;

import br.edu.ifba.ifpets.domain.StatusSolicitacao;
import jakarta.validation.constraints.NotNull;

public record StatusSolicitacaoRequest(@NotNull StatusSolicitacao status) {}
