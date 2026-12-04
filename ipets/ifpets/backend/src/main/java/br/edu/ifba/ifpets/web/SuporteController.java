package br.edu.ifba.ifpets.web;

import br.edu.ifba.ifpets.dto.SuporteRequest;
import br.edu.ifba.ifpets.service.SuporteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/suporte")
@RequiredArgsConstructor
public class SuporteController {
    private final SuporteService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void enviar(@Valid @RequestBody SuporteRequest r) {
        if (r.pareceRobo()) {
            return;   // isca preenchida: finge sucesso e não grava
        }
        service.registrar(r);
    }
}
