package br.edu.ifba.ifpets.web;

import br.edu.ifba.ifpets.domain.*;
import br.edu.ifba.ifpets.dto.AnimalRequest;
import br.edu.ifba.ifpets.dto.AnimalResponse;
import br.edu.ifba.ifpets.dto.CadastroAnimalResponse;
import br.edu.ifba.ifpets.security.CaptchaService;
import br.edu.ifba.ifpets.service.AnimalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Vitrine pública (só animais DISPONIVEL) e cadastro público de animais. */
@RestController
@RequestMapping("/api/animais")
@RequiredArgsConstructor
public class AnimalController {
    private final AnimalService service;
    private final CaptchaService captcha;

    @GetMapping
    public Page<AnimalResponse> listar(@RequestParam(required = false) Especie especie,
                                       @RequestParam(required = false) Porte porte,
                                       @RequestParam(required = false) Sexo sexo,
                                       @RequestParam(required = false) FaixaEtaria faixaEtaria,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "12") int size) {
        var pg = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by("createdAt").descending());
        return service.listarDisponiveis(especie, porte, sexo, faixaEtaria, pg);
    }

    @GetMapping("/{id}")
    public AnimalResponse detalhar(@PathVariable Long id) {
        return service.buscarDisponivel(id);
    }

    /**
     * Cadastro aberto a qualquer pessoa (multipart: "dados" em JSON + "fotos").
     * Ordem das defesas: validação dos campos, isca anti-robô, pergunta de segurança, regras do serviço.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CadastroAnimalResponse cadastrar(@RequestPart("dados") @Valid AnimalRequest dados,
                                            @RequestPart("fotos") List<MultipartFile> fotos) {
        if (dados.pareceRobo()) {
            return new CadastroAnimalResponse(0L, dados.nome());   // isca preenchida: finge sucesso e não grava
        }
        captcha.consumir(dados.captchaToken(), dados.captchaResposta());
        return service.cadastrar(dados, fotos);
    }
}
