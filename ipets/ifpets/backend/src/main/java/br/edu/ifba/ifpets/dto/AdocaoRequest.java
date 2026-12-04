package br.edu.ifba.ifpets.dto;

import br.edu.ifba.ifpets.domain.TipoMoradia;
import jakarta.validation.constraints.*;

/**
 * Único ponto do sistema que coleta dados pessoais (LGPD: finalidade = análise da adoção):
 * nome, contato, cidade e tipo de moradia, mais os dois aceites. Sem CPF.
 * Os campos captcha* e website existem só para barrar robôs.
 */
public record AdocaoRequest(
        @NotNull Long animalId,
        @NotBlank(message = "Informe seu nome completo.") @Size(max = 100) String nome,
        @NotBlank(message = "Informe um telefone com DDD.") @Size(max = 25) String telefone,
        @Email(message = "E-mail inválido.") @Size(max = 160) String email,
        @NotBlank(message = "Escolha sua cidade.") @Size(max = 80) String cidade,
        @NotNull(message = "Escolha o tipo de moradia.") TipoMoradia tipoMoradia,
        @AssertTrue(message = "É necessário aceitar o termo de responsabilidade.") boolean aceiteTermo,
        @AssertTrue(message = "É necessário consentir com o uso dos dados (LGPD).") boolean aceiteLgpd,
        @NotBlank(message = "Responda à pergunta de segurança.") @Size(max = 300) String captchaToken,
        @NotBlank(message = "Responda à pergunta de segurança.") @Size(max = 10) String captchaResposta,
        @Size(max = 200) String website) {

    public boolean pareceRobo() {
        return website != null && !website.isBlank();
    }
}
