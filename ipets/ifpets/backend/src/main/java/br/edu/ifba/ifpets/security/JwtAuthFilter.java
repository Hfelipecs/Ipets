package br.edu.ifba.ifpets.security;

import br.edu.ifba.ifpets.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Lê o JWT e consulta o usuário no banco a cada requisição: se a conta foi desativada,
 * o acesso cai na hora (sem esperar o token expirar) e o papel sempre vem do banco.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final UsuarioRepository usuarios;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims c = jwt.ler(header.substring(7));
                usuarios.findByEmailAndAtivoTrue(c.getSubject()).ifPresent(u -> {
                    var auth = new UsernamePasswordAuthenticationToken(
                            u.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + u.getPapel().name())));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                });
            } catch (JwtException | IllegalArgumentException ignored) {
                // token inválido/expirado: segue sem autenticação e o Security responde 401
            }
        }
        chain.doFilter(req, res);
    }
}
