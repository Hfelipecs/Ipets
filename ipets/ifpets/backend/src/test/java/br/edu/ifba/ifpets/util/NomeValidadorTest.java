package br.edu.ifba.ifpets.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NomeValidadorTest {

    @Test
    void formataComInicialMaiuscula() {
        assertEquals("Thor", NomeValidador.formatar("  tHOR  "));
        assertEquals("Maria da Silva", NomeValidador.formatar("maria   DA silva"));
    }

    @Test
    void aceitaNomesDeAnimaisComuns() {
        for (String nome : new String[]{"Thor", "Mel", "Nina", "Zé Pequeno", "Bolinha de Neve", "Tupã", "Nyx"}) {
            assertNull(NomeValidador.validarNomeAnimal(nome), nome);
        }
    }

    @Test
    void recusaOQueNaoParecaNomeDeAnimal() {
        for (String nome : new String[]{"", " ", "A", "123", "Thor123", "Rex!!!", "aaaaaa", "kjhgfd",
                "http://site.com", "www.venda.com", "Nome muito muito muito grande demais"}) {
            assertNotNull(NomeValidador.validarNomeAnimal(nome), nome);
        }
        assertNotNull(NomeValidador.validarNomeAnimal(null));
    }

    @Test
    void aceitaNomeCompletoDePessoa() {
        for (String nome : new String[]{"Maria Souza", "João da Silva", "Ana Li", "Maria de Fátima dos Santos", "D'Ávila Pereira"}) {
            assertNull(NomeValidador.validarNomePessoa(nome), nome);
        }
    }

    @Test
    void recusaNomeDePessoaIncompletoOuInventado() {
        for (String nome : new String[]{"Maria", "A B", "asdf ghjk", "Fulano 123", "xxxx yyyy", "João @silva", ""}) {
            assertNotNull(NomeValidador.validarNomePessoa(nome), nome);
        }
    }
}
