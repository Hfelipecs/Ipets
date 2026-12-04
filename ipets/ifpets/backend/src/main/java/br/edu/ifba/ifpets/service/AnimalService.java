package br.edu.ifba.ifpets.service;

import br.edu.ifba.ifpets.domain.*;
import br.edu.ifba.ifpets.dto.AnimalRequest;
import br.edu.ifba.ifpets.dto.AnimalResponse;
import br.edu.ifba.ifpets.dto.CadastroAnimalResponse;
import br.edu.ifba.ifpets.repository.AnimalFotoRepository;
import br.edu.ifba.ifpets.repository.AnimalRepository;
import br.edu.ifba.ifpets.repository.SolicitacaoAdocaoRepository;
import br.edu.ifba.ifpets.service.FotoStorageService.FotoPronta;
import br.edu.ifba.ifpets.util.CatalogoOpcoes;
import br.edu.ifba.ifpets.util.NomeValidador;
import br.edu.ifba.ifpets.util.ProcessadorImagem;
import br.edu.ifba.ifpets.web.CampoInvalidoException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class AnimalService {

    public static final int MAX_FOTOS = 3;

    private final AnimalRepository animais;
    private final AnimalFotoRepository fotosRepo;
    private final SolicitacaoAdocaoRepository solicitacoes;
    private final FotoStorageService storage;
    private final int cadastrosPorHora;

    public AnimalService(AnimalRepository animais, AnimalFotoRepository fotosRepo,
                         SolicitacaoAdocaoRepository solicitacoes, FotoStorageService storage,
                         @Value("${app.limites.cadastros-por-hora:30}") int cadastrosPorHora) {
        this.animais = animais;
        this.fotosRepo = fotosRepo;
        this.solicitacoes = solicitacoes;
        this.storage = storage;
        this.cadastrosPorHora = cadastrosPorHora;
    }

    // ---------------------------------------------------------------- vitrine pública

    @Transactional(readOnly = true)
    public Page<AnimalResponse> listarDisponiveis(Especie e, Porte p, Sexo s, FaixaEtaria faixa, Pageable pg) {
        Specification<Animal> spec = (root, query, cb) -> {
            List<Predicate> filtros = new ArrayList<>();
            filtros.add(cb.equal(root.get("status"), StatusAnimal.DISPONIVEL));
            if (e != null) filtros.add(cb.equal(root.get("especie"), e));
            if (p != null) filtros.add(cb.equal(root.get("porte"), p));
            if (s != null) filtros.add(cb.equal(root.get("sexo"), s));
            if (faixa != null) {
                if (faixa.getMin() != null) filtros.add(cb.greaterThanOrEqualTo(root.<Integer>get("idadeMeses"), faixa.getMin()));
                if (faixa.getMax() != null) filtros.add(cb.lessThanOrEqualTo(root.<Integer>get("idadeMeses"), faixa.getMax()));
            }
            return cb.and(filtros.toArray(new Predicate[0]));
        };
        return animais.findAll(spec, pg).map(AnimalResponse::from);
    }

    @Transactional(readOnly = true)
    public AnimalResponse buscarDisponivel(Long id) {
        Animal a = animais.findById(id)
                .filter(x -> x.getStatus() == StatusAnimal.DISPONIVEL)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Animal não encontrado ou não está mais disponível."));
        return AnimalResponse.from(a);
    }

    // ---------------------------------------------------------------- cadastro público

    /**
     * Qualquer pessoa pode cadastrar, então tudo é conferido aqui (a pergunta de segurança e a isca anti-robô
     * já foram tratadas no controller): nome plausível, raça da lista da espécie, fotos reais e não repetidas,
     * e um teto global de cadastros por hora.
     */
    @Transactional
    public CadastroAnimalResponse cadastrar(AnimalRequest r, List<MultipartFile> fotos) {
        String erroNome = NomeValidador.validarNomeAnimal(r.nome());
        if (erroNome != null) {
            throw new CampoInvalidoException("nome", erroNome);
        }
        if (!CatalogoOpcoes.racaValida(r.especie(), r.raca())) {
            throw new CampoInvalidoException("raca", "Escolha uma raça da lista.");
        }
        if (fotos == null || fotos.isEmpty() || fotos.size() > MAX_FOTOS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Envie de 1 a " + MAX_FOTOS + " fotos.");
        }
        if (animais.countByCreatedAtAfter(LocalDateTime.now().minusHours(1)) >= cadastrosPorHora) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Recebemos muitos cadastros em pouco tempo. Tente de novo daqui a alguns minutos.");
        }

        List<FotoPronta> prontas = fotos.stream().map(storage::preparar).toList();   // valida e limpa todas antes de gravar
        verificarFotosRepetidas(prontas);

        Animal a = new Animal();
        a.setNome(NomeValidador.formatar(r.nome()));
        a.setEspecie(r.especie());
        a.setRaca(r.raca());
        a.setSexo(r.sexo());
        a.setPorte(r.porte());
        a.setIdadeMeses(r.idadeMeses());
        a.setCastrado(r.castrado());
        a.setVacinado(r.vacinado());
        a.setStatus(StatusAnimal.DISPONIVEL);

        List<String> salvas = new ArrayList<>();
        try {
            boolean primeira = true;
            for (FotoPronta p : prontas) {
                String url = storage.gravar(p.jpeg());
                salvas.add(url);
                AnimalFoto foto = new AnimalFoto();
                foto.setUrl(url);
                foto.setPrincipal(primeira);
                foto.setHashVisual(p.hashVisual());
                primeira = false;
                a.addFoto(foto);
            }
            Animal salvo = animais.saveAndFlush(a);
            return new CadastroAnimalResponse(salvo.getId(), salvo.getNome());
        } catch (RuntimeException ex) {
            salvas.forEach(storage::remover);   // não deixa fotos órfãs no disco
            throw ex;
        }
    }

    private void verificarFotosRepetidas(List<FotoPronta> prontas) {
        for (int i = 0; i < prontas.size(); i++) {
            for (int j = i + 1; j < prontas.size(); j++) {
                if (prontas.get(i).hashVisual() == prontas.get(j).hashVisual()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Você enviou a mesma foto mais de uma vez. Escolha fotos diferentes.");
                }
            }
        }
        List<Long> existentes = fotosRepo.todosOsHashes();
        for (FotoPronta p : prontas) {
            for (Long h : existentes) {
                if (ProcessadorImagem.distancia(p.hashVisual(), h) <= ProcessadorImagem.DISTANCIA_MESMA_FOTO) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Esta foto já foi usada em outro cadastro. Se o animal já está na vitrine, não precisa cadastrar de novo.");
                }
            }
        }
    }

    // ---------------------------------------------------------------- moderação (ONG / admin)

    @Transactional(readOnly = true)
    public Page<AnimalResponse> listarTodos(Pageable pg) {
        return animais.findAll(pg).map(AnimalResponse::from);
    }

    /**
     * Mudança manual de status (inclusive OCULTO para tirar da vitrine). Um animal com adoção aprovada só
     * volta a ficar disponível depois que a aprovação for desfeita na tela de solicitações.
     */
    @Transactional
    public AnimalResponse alterarStatus(Long id, StatusAnimal status) {
        Animal a = animais.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Animal não encontrado."));
        if (status != StatusAnimal.ADOTADO
                && solicitacoes.existsByAnimalIdAndStatus(id, StatusSolicitacao.APROVADA)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este animal tem uma adoção aprovada. Desfaça a aprovação antes de mudar o status.");
        }
        a.setStatus(status);
        return AnimalResponse.from(a);
    }

    /** Exclui um cadastro indevido e as fotos dele. Animal com pedidos de adoção deve ser ocultado, não excluído. */
    @Transactional
    public void excluir(Long id) {
        Animal a = animais.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Animal não encontrado."));
        if (solicitacoes.existsByAnimalId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este animal tem pedidos de adoção. Oculte-o da vitrine em vez de excluir.");
        }
        List<String> urls = a.getFotos().stream().map(AnimalFoto::getUrl).toList();
        animais.delete(a);
        animais.flush();
        urls.forEach(storage::remover);
    }
}
