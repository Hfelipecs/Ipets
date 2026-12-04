package br.edu.ifba.ifpets.web;

import br.edu.ifba.ifpets.dto.AnimalResponse;
import br.edu.ifba.ifpets.dto.StatusAnimalRequest;
import br.edu.ifba.ifpets.service.AnimalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Área restrita (ONG/admin): moderação dos animais cadastrados. O cadastro em si é público. */
@RestController
@RequestMapping("/api/admin/animais")
@RequiredArgsConstructor
public class AdminAnimalController {
    private final AnimalService service;

    @GetMapping
    public Page<AnimalResponse> listar(@RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        return service.listarTodos(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by("createdAt").descending()));
    }

    @PatchMapping("/{id}/status")
    public AnimalResponse status(@PathVariable Long id, @Valid @RequestBody StatusAnimalRequest r) {
        return service.alterarStatus(id, r.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}
