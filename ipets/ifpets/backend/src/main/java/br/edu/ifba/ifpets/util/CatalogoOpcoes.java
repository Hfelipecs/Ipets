package br.edu.ifba.ifpets.util;

import br.edu.ifba.ifpets.domain.Especie;

import java.util.List;
import java.util.Map;

/**
 * Listas fechadas do sistema: raças e cidades. O front-end monta os campos de seleção a partir de
 * GET /api/opcoes e o back-end confere de novo, então ninguém consegue enviar um valor fora da lista.
 */
public final class CatalogoOpcoes {

    public static final String SRD = "SRD (sem raça definida)";
    public static final String OUTRA_RACA = "Outra raça definida";
    public static final String OUTRA_CIDADE = "Outra cidade";

    private static final Map<Especie, List<String>> RACAS = Map.of(
            Especie.CACHORRO, List.of(SRD,
                    "Akita", "Beagle", "Border Collie", "Boxer", "Bulldog", "Chihuahua", "Cocker Spaniel",
                    "Dachshund (Salsicha)", "Dálmata", "Fila Brasileiro", "Golden Retriever", "Husky Siberiano",
                    "Labrador", "Lhasa Apso", "Maltês", "Pastor Alemão", "Pinscher", "Pit Bull", "Poodle", "Pug",
                    "Rottweiler", "Shih Tzu", "Spitz Alemão (Lulu da Pomerânia)", "Yorkshire", OUTRA_RACA),
            Especie.GATO, List.of(SRD,
                    "Angorá", "Bengal", "Birmanês", "Maine Coon", "Persa", "Ragdoll", "Siamês", "Sphynx", OUTRA_RACA));

    /** Brumado e municípios próximos. Para incluir outro, basta acrescentar na lista. */
    private static final List<String> CIDADES = List.of(
            "Brumado", "Aracatu", "Caculé", "Caetité", "Condeúba", "Contendas do Sincorá", "Dom Basílio",
            "Guajeru", "Ibiassucê", "Ituaçu", "Livramento de Nossa Senhora", "Malhada de Pedras",
            "Rio do Antônio", "Tanhaçu", "Vitória da Conquista", OUTRA_CIDADE);

    private CatalogoOpcoes() {}

    public static Map<Especie, List<String>> racas() {
        return RACAS;
    }

    public static List<String> racasDe(Especie especie) {
        return especie == null ? List.of() : RACAS.getOrDefault(especie, List.of());
    }

    public static boolean racaValida(Especie especie, String raca) {
        return raca != null && racasDe(especie).contains(raca);
    }

    public static List<String> cidades() {
        return CIDADES;
    }

    public static boolean cidadeValida(String cidade) {
        return cidade != null && CIDADES.contains(cidade);
    }
}
