package br.edu.ifba.ifpets.service;

import br.edu.ifba.ifpets.domain.*;
import br.edu.ifba.ifpets.dto.AdocaoRequest;
import br.edu.ifba.ifpets.repository.AnimalRepository;
import br.edu.ifba.ifpets.repository.SolicitacaoAdocaoRepository;
import br.edu.ifba.ifpets.web.CampoInvalidoException;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdocaoServiceTest {

    @Mock SolicitacaoAdocaoRepository solicitacoes;
    @Mock AnimalRepository animais;

    AdocaoService service;

    @BeforeEach
    void criar() {
        service = new AdocaoService(solicitacoes, animais);
    }

    private static Animal animal(long id, StatusAnimal status) {
        Animal a = new Animal();
        a.setId(id);
        a.setNome("Rex");
        a.setStatus(status);
        return a;
    }

    private static SolicitacaoAdocao sol(long id, Animal animal, StatusSolicitacao status) {
        SolicitacaoAdocao s = new SolicitacaoAdocao();
        s.setId(id);
        s.setAnimal(animal);
        s.setStatus(status);
        s.setNome("Pessoa " + id);
        return s;
    }

    private static void assertConflito(ResponseStatusException ex) {
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void aprovarAdotaOAnimalERecusaAsOutrasEmAberto() {
        Animal animal = animal(10L, StatusAnimal.DISPONIVEL);
        var a = sol(1L, animal, StatusSolicitacao.RECEBIDA);
        var b = sol(2L, animal, StatusSolicitacao.EM_ANALISE);
        var c = sol(3L, animal, StatusSolicitacao.RECUSADA);
        when(solicitacoes.findById(1L)).thenReturn(Optional.of(a));
        when(animais.findByIdForUpdate(10L)).thenReturn(Optional.of(animal));
        when(solicitacoes.findByAnimalId(10L)).thenReturn(List.of(a, b, c));

        service.alterarStatus(1L, StatusSolicitacao.APROVADA);

        assertEquals(StatusSolicitacao.APROVADA, a.getStatus());
        assertNotNull(a.getDecididaEm());
        assertEquals(StatusAnimal.ADOTADO, animal.getStatus());
        assertEquals(StatusSolicitacao.RECUSADA, b.getStatus());
        assertNotNull(b.getDecididaEm());
        assertEquals(StatusSolicitacao.RECUSADA, c.getStatus());
    }

    @Test
    void naoAprovaParaAnimalJaAdotado() {
        Animal animal = animal(10L, StatusAnimal.ADOTADO);
        var a = sol(1L, animal, StatusSolicitacao.EM_ANALISE);
        when(solicitacoes.findById(1L)).thenReturn(Optional.of(a));
        when(animais.findByIdForUpdate(10L)).thenReturn(Optional.of(animal));

        assertConflito(assertThrows(ResponseStatusException.class,
                () -> service.alterarStatus(1L, StatusSolicitacao.APROVADA)));
        assertEquals(StatusSolicitacao.EM_ANALISE, a.getStatus());
    }

    @Test
    void transicaoInvalidaEhRecusada() {
        Animal animal = animal(10L, StatusAnimal.ADOTADO);
        var a = sol(1L, animal, StatusSolicitacao.APROVADA);
        when(solicitacoes.findById(1L)).thenReturn(Optional.of(a));

        assertConflito(assertThrows(ResponseStatusException.class,
                () -> service.alterarStatus(1L, StatusSolicitacao.EM_ANALISE)));
        assertEquals(StatusAnimal.ADOTADO, animal.getStatus());
    }

    @Test
    void desfazerAprovacaoDevolveOAnimalParaAdocao() {
        Animal animal = animal(10L, StatusAnimal.ADOTADO);
        var a = sol(1L, animal, StatusSolicitacao.APROVADA);
        when(solicitacoes.findById(1L)).thenReturn(Optional.of(a));
        when(animais.findByIdForUpdate(10L)).thenReturn(Optional.of(animal));

        service.alterarStatus(1L, StatusSolicitacao.RECUSADA);

        assertEquals(StatusSolicitacao.RECUSADA, a.getStatus());
        assertEquals(StatusAnimal.DISPONIVEL, animal.getStatus());
    }

    /** Pedido válido: o telefone normalizado fica "77981234567". */
    private static AdocaoRequest pedido(String nome, String telefone, String cidade) {
        return new AdocaoRequest(10L, nome, telefone, null, cidade, TipoMoradia.CASA, true, true, "token", "5", null);
    }

    @Test
    void pedidoDuplicadoDoMesmoTelefoneEhRecusado() {
        Animal animal = animal(10L, StatusAnimal.DISPONIVEL);
        when(animais.findById(10L)).thenReturn(Optional.of(animal));
        when(solicitacoes.existsByAnimalIdAndTelefoneAndStatusIn(eq(10L), eq("77981234567"), any())).thenReturn(true);

        assertConflito(assertThrows(ResponseStatusException.class,
                () -> service.solicitar(pedido("Ana Souza", "(77) 98123-4567", "Brumado"))));
    }

    @Test
    void limitaPedidosEmAbertoPorTelefone() {
        when(animais.findById(10L)).thenReturn(Optional.of(animal(10L, StatusAnimal.DISPONIVEL)));
        when(solicitacoes.countByTelefoneAndStatusIn(eq("77981234567"), any()))
                .thenReturn((long) AdocaoService.MAX_PEDIDOS_ABERTOS_POR_TELEFONE);

        assertConflito(assertThrows(ResponseStatusException.class,
                () -> service.solicitar(pedido("Ana Souza", "77981234567", "Brumado"))));
    }

    @Test
    void recusaAnimalOcultoOuAdotado() {
        for (StatusAnimal status : new StatusAnimal[]{StatusAnimal.OCULTO, StatusAnimal.ADOTADO}) {
            when(animais.findById(10L)).thenReturn(Optional.of(animal(10L, status)));
            assertConflito(assertThrows(ResponseStatusException.class,
                    () -> service.solicitar(pedido("Ana Souza", "77981234567", "Brumado"))));
        }
    }

    @Test
    void recusaCamposInvalidosAntesDeConsultarOBanco() {
        assertEquals("nome", assertThrows(CampoInvalidoException.class,
                () -> service.solicitar(pedido("Ana", "77981234567", "Brumado"))).getCampo());
        assertEquals("nome", assertThrows(CampoInvalidoException.class,
                () -> service.solicitar(pedido("asdf ghjk", "77981234567", "Brumado"))).getCampo());
        assertEquals("telefone", assertThrows(CampoInvalidoException.class,
                () -> service.solicitar(pedido("Ana Souza", "99999-9999", "Brumado"))).getCampo());
        assertEquals("cidade", assertThrows(CampoInvalidoException.class,
                () -> service.solicitar(pedido("Ana Souza", "77981234567", "Atlantida"))).getCampo());
    }

    @Test
    void gravaTelefoneSoComDigitosENomeFormatado() {
        when(animais.findById(10L)).thenReturn(Optional.of(animal(10L, StatusAnimal.DISPONIVEL)));
        when(solicitacoes.save(any(SolicitacaoAdocao.class))).thenAnswer(inv -> {
            SolicitacaoAdocao s = inv.getArgument(0);
            s.setId(55L);
            return s;
        });

        Long protocolo = service.solicitar(pedido("  maria   DA silva ", "(77) 98123-4567", "Brumado"));

        assertEquals(55L, protocolo);
        ArgumentCaptor<SolicitacaoAdocao> capt = ArgumentCaptor.forClass(SolicitacaoAdocao.class);
        verify(solicitacoes).save(capt.capture());
        SolicitacaoAdocao gravada = capt.getValue();
        assertEquals("Maria da Silva", gravada.getNome());
        assertEquals("77981234567", gravada.getTelefone());
        assertNull(gravada.getEmail());
        assertEquals("Brumado", gravada.getCidade());
    }
}
