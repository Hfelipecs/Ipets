package br.edu.ifba.ifpets.repository;

import br.edu.ifba.ifpets.domain.AnimalFoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AnimalFotoRepository extends JpaRepository<AnimalFoto, Long> {

    /** Hashes visuais das fotos já cadastradas (menos as de animais já adotados), para achar repetidas. */
    @Query("select f.hashVisual from AnimalFoto f "
         + "where f.hashVisual is not null and f.animal.status <> br.edu.ifba.ifpets.domain.StatusAnimal.ADOTADO")
    List<Long> todosOsHashes();
}
