package br.edu.ifba.ifpets.web;

import br.edu.ifba.ifpets.dto.OpcoesResponse;
import br.edu.ifba.ifpets.service.AnimalService;
import br.edu.ifba.ifpets.util.CatalogoOpcoes;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Listas fechadas e limites usados pelos formulários (o back-end é a única fonte de verdade). */
@RestController
@RequestMapping("/api/opcoes")
public class OpcoesController {

    @GetMapping
    public OpcoesResponse opcoes() {
        return new OpcoesResponse(CatalogoOpcoes.racas(), CatalogoOpcoes.cidades(), 240, AnimalService.MAX_FOTOS, 5);
    }
}
