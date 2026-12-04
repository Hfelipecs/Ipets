package br.edu.ifba.ifpets.dto;

import br.edu.ifba.ifpets.domain.Especie;

import java.util.List;
import java.util.Map;

/** Listas e limites que o front-end usa para montar os formulários (uma única fonte de verdade: o back-end). */
public record OpcoesResponse(
        Map<Especie, List<String>> racas,
        List<String> cidades,
        int idadeMaximaMeses,
        int fotosMaximo,
        int tamanhoMaximoFotoMb) {}
