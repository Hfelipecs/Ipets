package br.edu.ifba.ifpets.dto;

import br.edu.ifba.ifpets.domain.Papel;
import jakarta.validation.constraints.*;

public record UsuarioRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Size(min = 8, max = 72, message = "A senha deve ter de 8 a 72 caracteres.") String senha,
        @NotNull Papel papel) {}
