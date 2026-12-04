package br.edu.ifba.ifpets.web;

import br.edu.ifba.ifpets.security.CaptchaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/captcha")
@RequiredArgsConstructor
public class CaptchaController {
    private final CaptchaService captcha;

    @GetMapping
    public ResponseEntity<CaptchaService.Desafio> novo() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(captcha.novo());
    }
}
