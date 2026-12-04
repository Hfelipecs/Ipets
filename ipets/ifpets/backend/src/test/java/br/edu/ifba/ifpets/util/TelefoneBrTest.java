package br.edu.ifba.ifpets.util;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class TelefoneBrTest {

    @Test
    void normalizaDiferentesFormatos() {
        assertEquals(Optional.of("77981234567"), TelefoneBr.normalizar("(77) 98123-4567"));
        assertEquals(Optional.of("77981234567"), TelefoneBr.normalizar("77981234567"));
        assertEquals(Optional.of("77981234567"), TelefoneBr.normalizar("+55 77 98123-4567"));
        assertEquals(Optional.of("7734412233"), TelefoneBr.normalizar("(77) 3441-2233"));
    }

    @Test
    void recusaTelefonesInventados() {
        for (String t : new String[]{null, "", "123", "abc", "(00) 98123-4567", "(77) 88123-4567",
                "(77) 99999-9999", "(77) 98765-4321", "(77) 3999-9999", "(77) 1441-2233", "7798123456"}) {
            assertTrue(TelefoneBr.normalizar(t).isEmpty(), String.valueOf(t));
        }
    }
}
