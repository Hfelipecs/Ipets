package br.edu.ifba.ifpets.dto;

import br.edu.ifba.ifpets.domain.StatusAnimal;
import jakarta.validation.constraints.NotNull;

public record StatusAnimalRequest(@NotNull StatusAnimal status) {}
