package br.edu.ifba.ifpets.web;

import br.edu.ifba.ifpets.dto.LoginRequest;
import br.edu.ifba.ifpets.dto.LoginResponse;
import br.edu.ifba.ifpets.repository.UsuarioRepository;
import br.edu.ifba.ifpets.security.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest r) {
        var u = usuarios.findByEmailAndAtivoTrue(r.email())
                .filter(x -> encoder.matches(r.senha(), x.getSenhaHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos."));
        return new LoginResponse(jwt.gerar(u), u.getNome(), u.getPapel().name());
    }
}
