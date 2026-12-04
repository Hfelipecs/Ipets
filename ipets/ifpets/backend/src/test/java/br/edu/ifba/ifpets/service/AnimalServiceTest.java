package br.edu.ifba.ifpets.service;

import br.edu.ifba.ifpets.domain.*;
import br.edu.ifba.ifpets.dto.AnimalRequest;
import br.edu.ifba.ifpets.repository.AnimalFotoRepository;
import br.edu.ifba.ifpets.repository.AnimalRepository;
import br.edu.ifba.ifpets.repository.SolicitacaoAdocaoRepository;
import br.edu.ifba.ifpets.service.FotoStorageService.FotoPronta;
import br.edu.ifba.ifpets.web.CampoInvalidoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnimalServiceTest {

    @Mock AnimalRepository animais;
    @Mock AnimalFotoRepository fotosRepo;
    @Mock SolicitacaoAdocaoRepository solicitacoes;
    @Mock FotoStorageService storage;

    AnimalService service;

    @BeforeEach
    void criar() {
        service = new AnimalService(animais, fotosRepo, solicitacoes, storage, 30);
    }

    private static AnimalRequest pedido(String nome, Especie especie, String raca) {
        return new AnimalRequest(nome, especie, raca, Sexo.MACHO, Porte.MEDIO, 18, true, true, "token", "5", null);
    }

    private static MultipartFile foto() {
        return new MockMultipartFile("fotos", "a.jpg", "image/jpeg", new byte[]{1, 2, 3});
    }

    private static ResponseStatusException status(Runnable acao) {
        return assertThrows(ResponseStatusException.class, acao::run);
    }

    @Test
    void recusaRacaQueNaoEDaEspecie() {
        var erro = assertThrows(CampoInvalidoException.class,
                () -> service.cadastrar(pedido("Thor", Especie.GATO, "Poodle"), List.of(foto())));
        assertEquals("raca", erro.getCampo());
    }

    @Test
    void recusaNomeQueNaoParecaNome() {
        var erro = assertThrows(CampoInvalidoException.class,
                () -> service.cadastrar(pedido("Thor123", Especie.CACHORRO, "Poodle"), List.of(foto())));
        assertEquals("nome", erro.getCampo());
    }

    @Test
    void exigeDeUmaATresFotos() {
        var req = pedido("Thor", Especie.CACHORRO, "Poodle");
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.cadastrar(req, List.of())).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                status(() -> service.cadastrar(req, List.of(foto(), foto(), foto(), foto()))).getStatusCode());
    }

    @Test
    void respeitaOTetoGlobalDeCadastrosPorHora() {
        when(animais.countByCreatedAtAfter(any(LocalDateTime.class))).thenReturn(30L);
        var req = pedido("Thor", Especie.CACHORRO, "Poodle");
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, status(() -> service.cadastrar(req, List.of(foto()))).getStatusCode());
    }

    @Test
    void recusaFotoJaCadastrada() {
        when(animais.countByCreatedAtAfter(any(LocalDateTime.class))).thenReturn(0L);
        when(storage.preparar(any())).thenReturn(new FotoPronta(new byte[]{1}, 0b1010L));
        when(fotosRepo.todosOsHashes()).thenReturn(List.of(0b1011L));   // 1 bit de diferença: é a mesma foto
        var req = pedido("Thor", Especie.CACHORRO, "Poodle");
        assertEquals(HttpStatus.CONFLICT, status(() -> service.cadastrar(req, List.of(foto()))).getStatusCode());
    }

    @Test
    void recusaMesmaFotoEnviadaDuasVezesNoMesmoCadastro() {
        when(animais.countByCreatedAtAfter(any(LocalDateTime.class))).thenReturn(0L);
        when(storage.preparar(any())).thenReturn(new FotoPronta(new byte[]{1}, 77L));
        var req = pedido("Thor", Especie.CACHORRO, "Poodle");
        assertEquals(HttpStatus.BAD_REQUEST, status(() -> service.cadastrar(req, List.of(foto(), foto()))).getStatusCode());
    }

    @Test
    void cadastraComNomeFormatadoEFotoPrincipal() {
        when(animais.countByCreatedAtAfter(any(LocalDateTime.class))).thenReturn(0L);
        when(storage.preparar(any())).thenReturn(new FotoPronta(new byte[]{1}, 0L));
        when(fotosRepo.todosOsHashes()).thenReturn(List.of(Long.MAX_VALUE));   // bem distante
        when(storage.gravar(any())).thenReturn("/uploads/x.jpg");
        when(animais.saveAndFlush(any(Animal.class))).thenAnswer(inv -> {
            Animal a = inv.getArgument(0);
            a.setId(7L);
            return a;
        });

        var resposta = service.cadastrar(pedido("  tHOR ", Especie.CACHORRO, "Poodle"), List.of(foto()));

        assertEquals(7L, resposta.id());
        assertEquals("Thor", resposta.nome());
        ArgumentCaptor<Animal> capt = ArgumentCaptor.forClass(Animal.class);
        verify(animais).saveAndFlush(capt.capture());
        Animal a = capt.getValue();
        assertEquals(StatusAnimal.DISPONIVEL, a.getStatus());
        assertEquals(1, a.getFotos().size());
        assertTrue(a.getFotos().get(0).isPrincipal());
        assertEquals("/uploads/x.jpg", a.getFotos().get(0).getUrl());
        assertEquals(0L, a.getFotos().get(0).getHashVisual());
    }

    @Test
    void removeAsFotosJaGravadasSeAlgoFalhar() {
        when(animais.countByCreatedAtAfter(any(LocalDateTime.class))).thenReturn(0L);
        when(storage.preparar(any())).thenReturn(new FotoPronta(new byte[]{1}, 0L), new FotoPronta(new byte[]{2}, Long.MAX_VALUE));
        when(fotosRepo.todosOsHashes()).thenReturn(List.of());
        when(storage.gravar(any())).thenReturn("/uploads/a.jpg").thenThrow(new IllegalStateException("disco cheio"));

        assertThrows(IllegalStateException.class,
                () -> service.cadastrar(pedido("Thor", Especie.CACHORRO, "Poodle"), List.of(foto(), foto())));
        verify(storage).remover("/uploads/a.jpg");
    }

    @Test
    void naoExcluiAnimalQueTemPedidosDeAdocao() {
        Animal a = new Animal();
        a.setId(3L);
        when(animais.findById(3L)).thenReturn(Optional.of(a));
        when(solicitacoes.existsByAnimalId(3L)).thenReturn(true);
        assertEquals(HttpStatus.CONFLICT, status(() -> service.excluir(3L)).getStatusCode());
    }
}
