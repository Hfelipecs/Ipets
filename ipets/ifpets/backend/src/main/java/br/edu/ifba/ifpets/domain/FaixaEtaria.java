package br.edu.ifba.ifpets.domain;

/** Faixas usadas no filtro da vitrine. Limites em meses (inclusivos); null = sem limite. */
public enum FaixaEtaria {
    FILHOTE(0, 11),      // até 11 meses
    ADULTO(12, 95),      // de 1 a 7 anos
    SENIOR(96, null);    // 8 anos ou mais

    private final Integer min;
    private final Integer max;

    FaixaEtaria(Integer min, Integer max) {
        this.min = min;
        this.max = max;
    }

    public Integer getMin() { return min; }
    public Integer getMax() { return max; }
}
