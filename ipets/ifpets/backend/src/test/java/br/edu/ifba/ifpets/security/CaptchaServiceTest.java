package br.edu.ifba.ifpets.security;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class CaptchaServiceTest {

    private final AtomicLong agora = new AtomicLong(1_000_000L);
    private final CaptchaService captcha = new CaptchaService("segredo-de-teste-com-mais-de-32-caracteres", 4_000L, agora::get);

    private static final Pattern CONTA = Pattern.compile("Quanto é (\\d+) (mais|menos|vezes) (\\d+)\\?");

    /** Resolve a pergunta como uma pessoa faria. */
    private static int resolver(String pergunta) {
        Matcher m = CONTA.matcher(pergunta);
        assertTrue(m.matches(), pergunta);
        int a = Integer.parseInt(m.group(1)), b = Integer.parseInt(m.group(3));
        return switch (m.group(2)) {
            case "mais" -> a + b;
            case "menos" -> a - b;
            default -> a * b;
        };
    }

    private String mensagemDe(Runnable acao) {
        return assertThrows(CaptchaInvalidoException.class, acao::run).getMessage();
    }

    @Test
    void aceitaRespostaCertaDepoisDoTempoMinimo() {
        var d = captcha.novo();
        agora.addAndGet(6_000);
        captcha.consumir(d.token(), String.valueOf(resolver(d.pergunta())));
    }

    @Test
    void perguntaNaoRevelaAResposta() {
        var d = captcha.novo();
        assertFalse(d.token().contains(String.valueOf(resolver(d.pergunta())) + "|"));
        assertEquals(4, d.token().split("\\.").length);
    }

    @Test
    void naoPermiteReutilizarOMesmoDesafio() {
        var d = captcha.novo();
        agora.addAndGet(6_000);
        String certa = String.valueOf(resolver(d.pergunta()));
        captcha.consumir(d.token(), certa);
        assertTrue(mensagemDe(() -> captcha.consumir(d.token(), certa)).contains("já foi usada"));
    }

    @Test
    void respostaErradaGastaOTokenParaNaoPermitirTentativaEmSerie() {
        var d = captcha.novo();
        agora.addAndGet(6_000);
        int certa = resolver(d.pergunta());
        assertTrue(mensagemDe(() -> captcha.consumir(d.token(), String.valueOf(certa + 1))).contains("incorreta"));
        assertTrue(mensagemDe(() -> captcha.consumir(d.token(), String.valueOf(certa))).contains("já foi usada"));
    }

    @Test
    void enviarRapidoDemaisEhTratadoComoRobo() {
        var d = captcha.novo();
        agora.addAndGet(500);
        assertTrue(mensagemDe(() -> captcha.consumir(d.token(), String.valueOf(resolver(d.pergunta())))).contains("rápido demais"));
    }

    @Test
    void desafioExpira() {
        var d = captcha.novo();
        agora.addAndGet(CaptchaService.VALIDADE_MS + 1_000);
        assertTrue(mensagemDe(() -> captcha.consumir(d.token(), String.valueOf(resolver(d.pergunta())))).contains("expirou"));
    }

    @Test
    void rejeitaTokenForjadoOuAlterado() {
        var d = captcha.novo();
        agora.addAndGet(6_000);
        String certa = String.valueOf(resolver(d.pergunta()));
        String[] partes = d.token().split("\\.");

        // troca o nonce (para tentar reaproveitar a assinatura)
        String comOutroNonce = partes[0] + ".AAAAAAAAAAAAAAAA." + partes[2] + "." + partes[3];
        assertTrue(mensagemDe(() -> captcha.consumir(comOutroNonce, certa)).contains("inválida"));
        // inventa uma assinatura
        String semAssinatura = partes[0] + "." + partes[1] + ".abc.def";
        assertTrue(mensagemDe(() -> captcha.consumir(semAssinatura, certa)).contains("inválida"));
        // lixo
        assertTrue(mensagemDe(() -> captcha.consumir("lixo", certa)).contains("inválida"));
        // o token verdadeiro continua utilizável: os falsos não o gastaram
        captcha.consumir(d.token(), certa);
    }

    @Test
    void exigeTokenERespostaNumerica() {
        var d = captcha.novo();
        agora.addAndGet(6_000);
        assertNotNull(mensagemDe(() -> captcha.consumir(null, "5")));
        assertNotNull(mensagemDe(() -> captcha.consumir(d.token(), "")));
        assertTrue(mensagemDe(() -> captcha.consumir(d.token(), "cinco")).contains("número"));
        // resposta que não é número não gasta o token
        captcha.consumir(d.token(), String.valueOf(resolver(d.pergunta())));
    }

    @Test
    void tokenDeOutraChaveNaoValida() {
        var outro = new CaptchaService("outro-segredo-totalmente-diferente-123456", 0L, agora::get);
        var d = outro.novo();
        agora.addAndGet(6_000);
        assertTrue(mensagemDe(() -> captcha.consumir(d.token(), String.valueOf(resolver(d.pergunta())))).contains("inválida"));
    }
}
