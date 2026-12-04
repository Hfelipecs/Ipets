package br.edu.ifba.ifpets.dto;

import jakarta.validation.constraints.*;

/** O campo "website" é uma isca (honeypot) para robôs. */
public record SuporteRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Size(max = 120) String assunto,
        @NotBlank @Size(max = 2000) String mensagem,
        @Size(max = 200) String website) {

    public boolean pareceRobo() {
        return website != null && !website.isBlank();
    }
}
