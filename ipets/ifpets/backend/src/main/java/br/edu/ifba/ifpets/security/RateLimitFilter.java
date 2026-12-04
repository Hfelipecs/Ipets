package br.edu.ifba.ifpets.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limite de requisições por IP (janela deslizante, em memória). Protege o login contra
 * tentativa e erro e os formulários públicos contra spam. Em memória: vale por instância
 * da aplicação e zera ao reiniciar, o que basta para o porte deste projeto.
 * Não é um @Component de propósito: é criado no SecurityConfig e entra só na cadeia do Spring Security.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    /** Máximo de requisições por janela. */
    public record Regra(int max, long janelaMs) {}

    private final Map<String, Regra> regras;     // chave: "METODO /caminho"
    private final long maiorJanelaMs;
    private final ConcurrentHashMap<String, Deque<Long>> acessos = new ConcurrentHashMap<>();
    private volatile long ultimaLimpeza = System.currentTimeMillis();

    public RateLimitFilter(Map<String, Regra> regras) {
        this.regras = Map.copyOf(regras);
        this.maiorJanelaMs = regras.values().stream().mapToLong(Regra::janelaMs).max().orElse(60_000L);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Regra regra = regras.get(req.getMethod() + " " + req.getRequestURI());
        if (regra == null) {
            chain.doFilter(req, res);
            return;
        }
        long agora = System.currentTimeMillis();
        limparSeNecessario(agora);

        String chave = req.getMethod() + " " + req.getRequestURI() + "|" + req.getRemoteAddr();
        Deque<Long> fila = acessos.computeIfAbsent(chave, k -> new ArrayDeque<>());
        boolean liberado;
        long esperaSeg = 1;
        synchronized (fila) {
            while (!fila.isEmpty() && agora - fila.peekFirst() > regra.janelaMs()) {
                fila.pollFirst();
            }
            liberado = fila.size() < regra.max();
            if (liberado) {
                fila.addLast(agora);
            } else {
                Long primeiro = fila.peekFirst();
                long restanteMs = (primeiro == null) ? regra.janelaMs() : regra.janelaMs() - (agora - primeiro);
                esperaSeg = Math.max(1, (restanteMs + 999) / 1000);
            }
        }

        if (liberado) {
            chain.doFilter(req, res);
        } else {
            res.setStatus(429);
            res.setHeader("Retry-After", String.valueOf(esperaSeg));
            res.setContentType("application/json");
            res.setCharacterEncoding(StandardCharsets.UTF_8.name());
            res.getWriter().write("{\"mensagem\":\"Muitas tentativas em pouco tempo. Aguarde alguns minutos e tente de novo.\"}");
        }
    }

    /** Remove IPs que não aparecem há mais que a maior janela, para a memória não crescer sem limite. */
    private void limparSeNecessario(long agora) {
        if (agora - ultimaLimpeza < 60_000L) {
            return;
        }
        ultimaLimpeza = agora;
        acessos.entrySet().removeIf(e -> {
            Deque<Long> fila = e.getValue();
            synchronized (fila) {
                return fila.isEmpty() || agora - fila.peekLast() > maiorJanelaMs;
            }
        });
    }
}
