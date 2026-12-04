package br.edu.ifba.ifpets.service;

import br.edu.ifba.ifpets.domain.MensagemSuporte;
import br.edu.ifba.ifpets.dto.SuporteRequest;
import br.edu.ifba.ifpets.repository.MensagemSuporteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SuporteService {
    private final MensagemSuporteRepository repo;

    public void registrar(SuporteRequest r) {
        MensagemSuporte m = new MensagemSuporte();
        m.setNome(r.nome());
        m.setEmail(r.email());
        m.setAssunto(r.assunto());
        m.setMensagem(r.mensagem());
        repo.save(m);
    }
}
