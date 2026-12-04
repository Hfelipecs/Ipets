package br.edu.ifba.ifpets.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Pergunta de segurança (conta simples) sem estado no servidor e sem serviço externo.
 *
 * <p>O token tem 4 partes: {@code emitidoEm.nonce.assinaturaDoToken.assinaturaDaResposta}. A resposta
 * certa nunca é enviada ao navegador: só a assinatura (HMAC) dela. Para conferir, o servidor refaz
 * a assinatura com a resposta enviada. Regras:
 * <ul>
 *   <li>token forjado ou alterado é rejeitado sem gastar memória (1ª assinatura);</li>
 *   <li>cada token vale uma única tentativa: acertando ou errando, não dá para reutilizar;</li>
 *   <li>expira em 15 minutos;</li>
 *   <li>envio rápido demais (menos que a idade mínima) é tratado como robô.</li>
 * </ul>
 * Java puro (sem Spring) para ser testado isoladamente. Troque por Cloudflare Turnstile/hCaptcha
 * se um dia precisar de algo mais forte.
 */
public class CaptchaService {

    public record Desafio(String token, String pergunta) {}

    static final long VALIDADE_MS = 15 * 60_000L;
    private static final int LIMITE_TOKENS_USADOS = 100_000;

    private final byte[] chave;
    private final long idadeMinimaMs;
    private final LongSupplier relogio;
    private final SecureRandom aleatorio = new SecureRandom();
    private final ConcurrentHashMap<String, Long> usados = new ConcurrentHashMap<>();
    private volatile long ultimaLimpeza = 0;

    public CaptchaService(String segredo, long idadeMinimaMs) {
        this(segredo, idadeMinimaMs, System::currentTimeMillis);
    }

    CaptchaService(String segredo, long idadeMinimaMs, LongSupplier relogio) {
        this.chave = segredo.getBytes(StandardCharsets.UTF_8);
        this.idadeMinimaMs = idadeMinimaMs;
        this.relogio = relogio;
    }

    public Desafio novo() {
        int a, b, resposta;
        String pergunta;
        switch (aleatorio.nextInt(3)) {
            case 0 -> { a = aleatorio.nextInt(3, 16); b = aleatorio.nextInt(2, 10); resposta = a + b; pergunta = "Quanto é " + a + " mais " + b + "?"; }
            case 1 -> { a = aleatorio.nextInt(10, 21); b = aleatorio.nextInt(2, 10); resposta = a - b; pergunta = "Quanto é " + a + " menos " + b + "?"; }
            default -> { a = aleatorio.nextInt(2, 10); b = aleatorio.nextInt(2, 6); resposta = a * b; pergunta = "Quanto é " + a + " vezes " + b + "?"; }
        }
        long emitido = relogio.getAsLong();
        byte[] sorteio = new byte[12];
        aleatorio.nextBytes(sorteio);
        String nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(sorteio);
        String base = emitido + "." + nonce;
        String token = base + "." + assinar("token|" + base) + "." + assinar("resposta|" + base + "|" + resposta);
        return new Desafio(token, pergunta);
    }

    /** Confere e consome o desafio. Lança CaptchaInvalidoException (mensagem pronta para o usuário) se falhar. */
    public void consumir(String token, String resposta) {
        if (token == null || token.isBlank() || resposta == null || resposta.isBlank()) {
            throw new CaptchaInvalidoException("Responda à pergunta de segurança.");
        }
        String[] p = token.split("\\.", -1);
        if (p.length != 4 || p[1].length() > 32) {
            throw new CaptchaInvalidoException("A pergunta de segurança é inválida. Peça outra.");
        }
        String base = p[0] + "." + p[1];
        if (!iguais(assinar("token|" + base), p[2])) {
            throw new CaptchaInvalidoException("A pergunta de segurança é inválida. Peça outra.");
        }
        long emitido;
        try {
            emitido = Long.parseLong(p[0]);
        } catch (NumberFormatException e) {
            throw new CaptchaInvalidoException("A pergunta de segurança é inválida. Peça outra.");
        }
        long agora = relogio.getAsLong();
        long idade = agora - emitido;
        if (idade < 0 || idade > VALIDADE_MS) {
            throw new CaptchaInvalidoException("A pergunta de segurança expirou. Peça outra.");
        }
        int numero;
        try {
            numero = Integer.parseInt(resposta.trim());
        } catch (NumberFormatException e) {
            throw new CaptchaInvalidoException("Responda com um número.");
        }

        limparExpirados(agora);
        if (usados.size() >= LIMITE_TOKENS_USADOS) {
            throw new CaptchaInvalidoException("Muitos acessos agora. Tente de novo em alguns minutos.");
        }
        if (usados.putIfAbsent(p[1], emitido + VALIDADE_MS) != null) {
            throw new CaptchaInvalidoException("Essa pergunta já foi usada. Peça outra.");
        }
        if (!iguais(assinar("resposta|" + base + "|" + numero), p[3])) {
            throw new CaptchaInvalidoException("Resposta incorreta. Tente a nova pergunta.");
        }
        if (idade < idadeMinimaMs) {
            throw new CaptchaInvalidoException("Você enviou rápido demais. Confira os dados e tente de novo.");
        }
    }

    private void limparExpirados(long agora) {
        if (agora - ultimaLimpeza < 60_000L) return;
        ultimaLimpeza = agora;
        usados.values().removeIf(expiraEm -> expiraEm < agora);
    }

    private String assinar(String texto) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(chave, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean iguais(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
