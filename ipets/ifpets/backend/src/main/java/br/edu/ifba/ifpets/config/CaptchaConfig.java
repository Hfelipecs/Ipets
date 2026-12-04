package br.edu.ifba.ifpets.config;

import br.edu.ifba.ifpets.security.CaptchaService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CaptchaConfig {

    /** A assinatura usa o mesmo segredo do JWT. {@code idade-minima-seg}: abaixo disso o envio é tratado como robô. */
    @Bean
    CaptchaService captchaService(@Value("${app.jwt.secret}") String segredo,
                                  @Value("${app.captcha.idade-minima-seg:4}") int idadeMinimaSeg) {
        return new CaptchaService("captcha:" + segredo, idadeMinimaSeg * 1000L);
    }
}
