package br.edu.ifba.ifpets.util;

import br.edu.ifba.ifpets.domain.Especie;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CatalogoOpcoesTest {

    @Test
    void racaPrecisaSerDaEspecieEscolhida() {
        assertTrue(CatalogoOpcoes.racaValida(Especie.CACHORRO, "Poodle"));
        assertTrue(CatalogoOpcoes.racaValida(Especie.GATO, "Siamês"));
        assertTrue(CatalogoOpcoes.racaValida(Especie.CACHORRO, CatalogoOpcoes.SRD));
        assertTrue(CatalogoOpcoes.racaValida(Especie.GATO, CatalogoOpcoes.SRD));
        assertFalse(CatalogoOpcoes.racaValida(Especie.GATO, "Poodle"));
        assertFalse(CatalogoOpcoes.racaValida(Especie.CACHORRO, "Dragão"));
        assertFalse(CatalogoOpcoes.racaValida(Especie.CACHORRO, null));
        assertFalse(CatalogoOpcoes.racaValida(null, "Poodle"));
    }

    @Test
    void cidadePrecisaSerDaLista() {
        assertTrue(CatalogoOpcoes.cidadeValida("Brumado"));
        assertTrue(CatalogoOpcoes.cidadeValida(CatalogoOpcoes.OUTRA_CIDADE));
        assertFalse(CatalogoOpcoes.cidadeValida("Atlantida"));
        assertFalse(CatalogoOpcoes.cidadeValida(null));
    }
}
