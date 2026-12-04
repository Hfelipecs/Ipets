package br.edu.ifba.ifpets.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SenhaRequest(
        @NotBlank @Size(min = 8, max = 72, message = "A senha deve ter de 8 a 72 caracteres.") String senha) {}
