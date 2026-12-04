package br.edu.ifba.ifpets.web;

import br.edu.ifba.ifpets.dto.*;
import br.edu.ifba.ifpets.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Contas de ONG e administradores. Somente ADMIN (ver SecurityConfig). */
@RestController
@RequestMapping("/api/admin/usuarios")
@RequiredArgsConstructor
public class AdminUsuarioController {
    private final UsuarioService service;

    @GetMapping
    public List<UsuarioResponse> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse criar(@Valid @RequestBody UsuarioRequest r) {
        return service.criar(r);
    }

    @PatchMapping("/{id}/ativo")
    public UsuarioResponse ativo(@PathVariable Long id, @Valid @RequestBody AtivoRequest r, Authentication auth) {
        return service.alterarAtivo(id, r.ativo(), auth.getName());
    }

    @PatchMapping("/{id}/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void senha(@PathVariable Long id, @Valid @RequestBody SenhaRequest r) {
        service.redefinirSenha(id, r.senha());
    }
}
