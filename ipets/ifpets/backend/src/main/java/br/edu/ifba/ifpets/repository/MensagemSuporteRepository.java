package br.edu.ifba.ifpets.repository;

import br.edu.ifba.ifpets.domain.MensagemSuporte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface MensagemSuporteRepository extends JpaRepository<MensagemSuporte, Long> {

    @Modifying
    @Query("delete from MensagemSuporte m where m.createdAt < :limite")
    int apagarAnterioresA(@Param("limite") LocalDateTime limite);
}
