package br.edu.ifba.ifpets.dto;

import br.edu.ifba.ifpets.domain.*;
import jakarta.validation.constraints.*;

/**
 * Cadastro público de animal: só dados do animal. Todos os campos (menos o nome) são escolhas de listas
 * fechadas, conferidas de novo no servidor. Os campos captcha* e website existem só para barrar robôs.
 */
public record AnimalRequest(
        @NotBlank @Size(max = 60) String nome,
        @NotNull Especie especie,
        @NotBlank @Size(max = 60) String raca,
        @NotNull Sexo sexo,
        @NotNull Porte porte,
        @NotNull @Min(value = 1, message = "Informe a idade aproximada.")
        @Max(value = 240, message = "A idade máxima aceita é 20 anos.") Integer idadeMeses,
        boolean castrado,
        boolean vacinado,
        @NotBlank(message = "Responda à pergunta de segurança.") @Size(max = 300) String captchaToken,
        @NotBlank(message = "Responda à pergunta de segurança.") @Size(max = 10) String captchaResposta,
        @Size(max = 200) String website) {

    /** Isca (honeypot): pessoas nunca veem nem preenchem este campo. */
    public boolean pareceRobo() {
        return website != null && !website.isBlank();
    }
}
