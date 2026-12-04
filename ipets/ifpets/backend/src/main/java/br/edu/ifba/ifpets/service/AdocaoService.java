package br.edu.ifba.ifpets.service;

import br.edu.ifba.ifpets.domain.*;
import br.edu.ifba.ifpets.dto.*;
import br.edu.ifba.ifpets.repository.AnimalRepository;
import br.edu.ifba.ifpets.repository.SolicitacaoAdocaoRepository;
import br.edu.ifba.ifpets.util.CatalogoOpcoes;
import br.edu.ifba.ifpets.util.NomeValidador;
import br.edu.ifba.ifpets.util.TelefoneBr;
import br.edu.ifba.ifpets.web.CampoInvalidoException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdocaoService {

    /** Quantos pedidos em aberto um mesmo telefone pode ter ao mesmo tempo. */
    public static final int MAX_PEDIDOS_ABERTOS_POR_TELEFONE = 3;

    private static final Set<StatusSolicitacao> EM_ABERTO =
            EnumSet.of(StatusSolicitacao.RECEBIDA, StatusSolicitacao.EM_ANALISE);

    /** Transições permitidas. Qualquer outra é recusada com 409. */
    private static final Map<StatusSolicitacao, Set<StatusSolicitacao>> TRANSICOES = Map.of(
            StatusSolicitacao.RECEBIDA, EnumSet.of(StatusSolicitacao.EM_ANALISE, StatusSolicitacao.APROVADA, StatusSolicitacao.RECUSADA),
            StatusSolicitacao.EM_ANALISE, EnumSet.of(StatusSolicitacao.APROVADA, StatusSolicitacao.RECUSADA),
            StatusSolicitacao.APROVADA, EnumSet.of(StatusSolicitacao.RECUSADA),       // desfazer adoção
            StatusSolicitacao.RECUSADA, EnumSet.of(StatusSolicitacao.EM_ANALISE));    // reabrir análise

    private final SolicitacaoAdocaoRepository solicitacoes;
    private final AnimalRepository animais;

    /** Vários interessados são permitidos: o animal continua DISPONIVEL até a ONG aprovar alguém. */
    @Transactional
    public Long solicitar(AdocaoRequest r) {
        String erroNome = NomeValidador.validarNomePessoa(r.nome());
        if (erroNome != null) {
            throw new CampoInvalidoException("nome", erroNome);
        }
        String telefone = TelefoneBr.normalizar(r.telefone()).orElseThrow(() ->
                new CampoInvalidoException("telefone", "Informe um telefone válido com DDD, por exemplo (77) 98123-4567."));
        if (!CatalogoOpcoes.cidadeValida(r.cidade())) {
            throw new CampoInvalidoException("cidade", "Escolha uma cidade da lista.");
        }

        Animal animal = animais.findById(r.animalId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Animal não encontrado."));
        if (animal.getStatus() != StatusAnimal.DISPONIVEL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este animal não está mais disponível para adoção.");
        }
        if (solicitacoes.existsByAnimalIdAndTelefoneAndStatusIn(animal.getId(), telefone, EM_ABERTO)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Já recebemos um pedido deste telefone para este animal. A ONG entrará em contato.");
        }
        if (solicitacoes.countByTelefoneAndStatusIn(telefone, EM_ABERTO) >= MAX_PEDIDOS_ABERTOS_POR_TELEFONE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este telefone já tem " + MAX_PEDIDOS_ABERTOS_POR_TELEFONE
                            + " pedidos em análise. Aguarde o retorno da ONG antes de pedir outro animal.");
        }

        SolicitacaoAdocao s = new SolicitacaoAdocao();
        s.setAnimal(animal);
        s.setNome(NomeValidador.formatar(r.nome()));
        s.setTelefone(telefone);
        s.setEmail(r.email() == null || r.email().isBlank() ? null : r.email().trim().toLowerCase());
        s.setCidade(r.cidade());
        s.setTipoMoradia(r.tipoMoradia());
        s.setAceiteTermo(r.aceiteTermo());
        s.setAceiteLgpd(r.aceiteLgpd());
        return solicitacoes.save(s).getId();
    }

    @Transactional(readOnly = true)
    public List<AdocaoAdminResponse> listar(Long animalId) {
        var lista = (animalId == null)
                ? solicitacoes.findAllByOrderByCreatedAtDesc()
                : solicitacoes.findByAnimalIdOrderByCreatedAtDesc(animalId);
        return lista.stream().map(AdocaoAdminResponse::from).toList();
    }

    /**
     * Aprovar marca o animal como ADOTADO e recusa as demais em aberto.
     * Desfazer a aprovação (APROVADA -> RECUSADA) devolve o animal para DISPONIVEL.
     */
    @Transactional
    public AdocaoAdminResponse alterarStatus(Long id, StatusSolicitacao novo) {
        SolicitacaoAdocao s = solicitacoes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitação não encontrada."));

        if (!TRANSICOES.getOrDefault(s.getStatus(), Set.of()).contains(novo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Não é possível mudar uma solicitação de " + s.getStatus() + " para " + novo + ".");
        }

        // Trava o animal para que duas pessoas não aprovem solicitações diferentes ao mesmo tempo.
        Animal animal = animais.findByIdForUpdate(s.getAnimal().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Animal não encontrado."));
        StatusSolicitacao anterior = s.getStatus();

        if (novo == StatusSolicitacao.APROVADA || (anterior == StatusSolicitacao.RECUSADA && novo == StatusSolicitacao.EM_ANALISE)) {
            if (animal.getStatus() == StatusAnimal.ADOTADO) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Este animal já consta como adotado.");
            }
        }

        s.setStatus(novo);
        if (novo == StatusSolicitacao.APROVADA || novo == StatusSolicitacao.RECUSADA) {
            s.setDecididaEm(LocalDateTime.now());
        } else {
            s.setDecididaEm(null);
        }

        if (novo == StatusSolicitacao.APROVADA) {
            animal.setStatus(StatusAnimal.ADOTADO);
            LocalDateTime agora = LocalDateTime.now();
            solicitacoes.findByAnimalId(animal.getId()).stream()
                    .filter(o -> !o.getId().equals(s.getId()))
                    .filter(o -> EM_ABERTO.contains(o.getStatus()))
                    .forEach(o -> {
                        o.setStatus(StatusSolicitacao.RECUSADA);
                        o.setDecididaEm(agora);
                    });
        } else if (anterior == StatusSolicitacao.APROVADA && novo == StatusSolicitacao.RECUSADA) {
            if (animal.getStatus() == StatusAnimal.ADOTADO) {
                animal.setStatus(StatusAnimal.DISPONIVEL);
            }
        }
        return AdocaoAdminResponse.from(s);
    }
}
