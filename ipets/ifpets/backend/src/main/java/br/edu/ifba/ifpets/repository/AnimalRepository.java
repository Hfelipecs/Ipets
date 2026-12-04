package br.edu.ifba.ifpets.repository;

import br.edu.ifba.ifpets.domain.Animal;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface AnimalRepository extends JpaRepository<Animal, Long>, JpaSpecificationExecutor<Animal> {

    /** Trava a linha do animal: evita duas aprovações simultâneas para o mesmo animal. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Animal a where a.id = :id")
    Optional<Animal> findByIdForUpdate(@Param("id") Long id);

    /** Quantos animais foram cadastrados depois do instante dado (teto global contra enxurrada de cadastros). */
    long countByCreatedAtAfter(LocalDateTime instante);
}
