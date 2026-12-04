package br.edu.ifba.ifpets.dto;

import br.edu.ifba.ifpets.domain.*;

import java.time.LocalDateTime;
import java.util.List;

public record AnimalResponse(
        Long id, String nome, Especie especie, String raca, Sexo sexo, Porte porte,
        Integer idadeMeses, boolean castrado, boolean vacinado,
        StatusAnimal status, LocalDateTime criadoEm, List<String> fotos) {

    public static AnimalResponse from(Animal a) {
        return new AnimalResponse(a.getId(), a.getNome(), a.getEspecie(), a.getRaca(), a.getSexo(),
                a.getPorte(), a.getIdadeMeses(), a.isCastrado(), a.isVacinado(),
                a.getStatus(), a.getCreatedAt(),
                a.getFotos().stream().map(AnimalFoto::getUrl).toList());
    }
}
