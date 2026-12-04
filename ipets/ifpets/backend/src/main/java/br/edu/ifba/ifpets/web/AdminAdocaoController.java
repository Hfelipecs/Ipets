package br.edu.ifba.ifpets.web;

import br.edu.ifba.ifpets.dto.AdocaoAdminResponse;
import br.edu.ifba.ifpets.dto.StatusSolicitacaoRequest;
import br.edu.ifba.ifpets.service.AdocaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/adocoes")
@RequiredArgsConstructor
public class AdminAdocaoController {
    private final AdocaoService service;

    @GetMapping
    public List<AdocaoAdminResponse> listar(@RequestParam(required = false) Long animalId) {
        return service.listar(animalId);
    }

    @PatchMapping("/{id}/status")
    public AdocaoAdminResponse status(@PathVariable Long id, @Valid @RequestBody StatusSolicitacaoRequest r) {
        return service.alterarStatus(id, r.status());
    }
}
