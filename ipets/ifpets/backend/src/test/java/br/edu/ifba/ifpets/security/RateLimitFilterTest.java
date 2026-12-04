package br.edu.ifba.ifpets.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RateLimitFilterTest {

    private final RateLimitFilter filtro = new RateLimitFilter(
            Map.of("POST /api/suporte", new RateLimitFilter.Regra(2, 60_000L)));

    private int chamar(String metodo, String caminho, String ip) throws Exception {
        var req = new MockHttpServletRequest(metodo, caminho);
        req.setRemoteAddr(ip);
        var res = new MockHttpServletResponse();
        filtro.doFilter(req, res, new MockFilterChain());
        return res.getStatus();
    }

    @Test
    void bloqueiaDepoisDoLimiteMasSoParaAqueleIp() throws Exception {
        assertEquals(200, chamar("POST", "/api/suporte", "10.0.0.1"));
        assertEquals(200, chamar("POST", "/api/suporte", "10.0.0.1"));
        assertEquals(429, chamar("POST", "/api/suporte", "10.0.0.1"));
        assertEquals(200, chamar("POST", "/api/suporte", "10.0.0.2"));
    }

    @Test
    void naoLimitaRotasForaDasRegras() throws Exception {
        for (int i = 0; i < 10; i++) {
            assertEquals(200, chamar("GET", "/api/animais", "10.0.0.1"));
        }
    }
}
