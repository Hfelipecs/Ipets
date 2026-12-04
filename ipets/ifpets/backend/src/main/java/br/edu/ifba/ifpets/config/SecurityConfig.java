package br.edu.ifba.ifpets.config;

import br.edu.ifba.ifpets.security.JwtAuthFilter;
import br.edu.ifba.ifpets.security.RateLimitFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;
import java.util.Map;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtAuthFilter jwtFilter,
                                    @Value("${app.rate-limit.adocoes-max}") int adocoesMax,
                                    @Value("${app.rate-limit.adocoes-janela-seg}") int adocoesJanela,
                                    @Value("${app.rate-limit.suporte-max}") int suporteMax,
                                    @Value("${app.rate-limit.suporte-janela-seg}") int suporteJanela,
                                    @Value("${app.rate-limit.login-max}") int loginMax,
                                    @Value("${app.rate-limit.login-janela-seg}") int loginJanela,
                                    @Value("${app.rate-limit.animais-max}") int animaisMax,
                                    @Value("${app.rate-limit.animais-janela-seg}") int animaisJanela,
                                    @Value("${app.rate-limit.captcha-max}") int captchaMax,
                                    @Value("${app.rate-limit.captcha-janela-seg}") int captchaJanela) throws Exception {

        var rateLimit = new RateLimitFilter(Map.of(
                "POST /api/adocoes", new RateLimitFilter.Regra(adocoesMax, adocoesJanela * 1000L),
                "POST /api/suporte", new RateLimitFilter.Regra(suporteMax, suporteJanela * 1000L),
                "POST /api/auth/login", new RateLimitFilter.Regra(loginMax, loginJanela * 1000L),
                "POST /api/animais", new RateLimitFilter.Regra(animaisMax, animaisJanela * 1000L),
                "GET /api/captcha", new RateLimitFilter.Regra(captchaMax, captchaJanela * 1000L)));

        http.csrf(c -> c.disable())   // API stateless com JWT no header
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/auth/login", "/uploads/**",
                                 "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/animais", "/api/animais/*", "/api/opcoes", "/api/captcha").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/animais", "/api/adocoes", "/api/suporte").permitAll()
                .requestMatchers("/api/admin/usuarios", "/api/admin/usuarios/**").hasRole("ADMIN")
                .requestMatchers("/api/admin/**").hasAnyRole("ADMIN", "ONG")
                .requestMatchers(HttpMethod.GET, "/", "/api/animais", "/api/animais/*", "/api/opcoes", "/api/captcha").permitAll()
                .anyRequest().denyAll())
            .addFilterBefore(rateLimit, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * O Spring Boot registra sozinho todo Filter que é @Component também na cadeia do servlet.
     * Desligamos esse registro: o filtro JWT deve rodar uma única vez, dentro do Spring Security.
     */
    @Bean
    FilterRegistrationBean<JwtAuthFilter> jwtFilterSemRegistroDuplicado(JwtAuthFilter filtro) {
        FilterRegistrationBean<JwtAuthFilter> reg = new FilterRegistrationBean<>(filtro);
        reg.setEnabled(false);
        return reg;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.cors-origin}") String origem) {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(List.of(origem));
        cfg.setAllowedMethods(List.of("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource src = new UrlBasedCorsConfigurationSource();
        src.registerCorsConfiguration("/**", cfg);
        return src;
    }
}
