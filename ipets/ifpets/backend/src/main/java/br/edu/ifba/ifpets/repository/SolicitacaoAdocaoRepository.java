package br.edu.ifba.ifpets.repository;

import br.edu.ifba.ifpets.domain.SolicitacaoAdocao;
import br.edu.ifba.ifpets.domain.StatusSolicitacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface SolicitacaoAdocaoRepository extends JpaRepository<SolicitacaoAdocao, Long> {
    List<SolicitacaoAdocao> findAllByOrderByCreatedAtDesc();
    List<SolicitacaoAdocao> findByAnimalIdOrderByCreatedAtDesc(Long animalId);
    List<SolicitacaoAdocao> findByAnimalId(Long animalId);

    boolean existsByAnimalIdAndStatus(Long animalId, StatusSolicitacao status);

    boolean existsByAnimalId(Long animalId);

    /** Mesmo telefone já pediu este animal e o pedido ainda está em aberto. */
    boolean existsByAnimalIdAndTelefoneAndStatusIn(Long animalId, String telefone,
                                                   Collection<StatusSolicitacao> status);

    /** Quantos pedidos em aberto este telefone já tem (limite contra pedidos em série). */
    long countByTelefoneAndStatusIn(String telefone, Collection<StatusSolicitacao> status);

    /** Limpeza por prazo (LGPD): apaga solicitações já decididas há mais tempo que o limite. */
    @Modifying
    @Query("delete from SolicitacaoAdocao s where s.status = :status "
         + "and coalesce(s.decididaEm, s.createdAt) < :limite")
    int apagarDecididasAntesDe(@Param("status") StatusSolicitacao status,
                               @Param("limite") LocalDateTime limite);
}
