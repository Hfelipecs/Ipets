package br.edu.ifba.ifpets.web;

import br.edu.ifba.ifpets.dto.AdocaoRequest;
import br.edu.ifba.ifpets.security.CaptchaService;
import br.edu.ifba.ifpets.service.AdocaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/adocoes")
@RequiredArgsConstructor
public class AdocaoController {
    private final AdocaoService service;
    private final CaptchaService captcha;

    /** Público: não devolve nenhum dado pessoal, só o protocolo. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> solicitar(@Valid @RequestBody AdocaoRequest r) {
        if (r.pareceRobo()) {
            // Isca preenchida: responde como se tivesse dado certo, sem gravar nada.
            return Map.of("protocolo", 0L);
        }
        captcha.consumir(r.captchaToken(), r.captchaResposta());
        return Map.of("protocolo", service.solicitar(r));
    }
}
