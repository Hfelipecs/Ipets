package br.edu.ifba.ifpets.service;

import br.edu.ifba.ifpets.domain.StatusSolicitacao;
import br.edu.ifba.ifpets.repository.MensagemSuporteRepository;
import br.edu.ifba.ifpets.repository.SolicitacaoAdocaoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Minimização de dados (LGPD): apaga dados pessoais que já cumpriram a finalidade.
 * Roda todo dia às 03:30. Prazos em application.yml (app.retencao.*); 0 desliga o item.
 */
@Service
public class RetencaoDadosService {

    private static final Logger log = LoggerFactory.getLogger(RetencaoDadosService.class);

    private final SolicitacaoAdocaoRepository solicitacoes;
    private final MensagemSuporteRepository mensagens;
    private final int recusadasDias;
    private final int aprovadasDias;
    private final int mensagensDias;

    public RetencaoDadosService(SolicitacaoAdocaoRepository solicitacoes,
                                MensagemSuporteRepository mensagens,
                                @Value("${app.retencao.recusadas-dias}") int recusadasDias,
                                @Value("${app.retencao.aprovadas-dias}") int aprovadasDias,
                                @Value("${app.retencao.mensagens-dias}") int mensagensDias) {
        this.solicitacoes = solicitacoes;
        this.mensagens = mensagens;
        this.recusadasDias = recusadasDias;
        this.aprovadasDias = aprovadasDias;
        this.mensagensDias = mensagensDias;
    }

    @Scheduled(cron = "0 30 3 * * *", zone = "America/Bahia")
    @Transactional
    public void limpar() {
        LocalDateTime agora = LocalDateTime.now();
        int r = recusadasDias > 0
                ? solicitacoes.apagarDecididasAntesDe(StatusSolicitacao.RECUSADA, agora.minusDays(recusadasDias)) : 0;
        int a = aprovadasDias > 0
                ? solicitacoes.apagarDecididasAntesDe(StatusSolicitacao.APROVADA, agora.minusDays(aprovadasDias)) : 0;
        int m = mensagensDias > 0
                ? mensagens.apagarAnterioresA(agora.minusDays(mensagensDias)) : 0;
        if (r + a + m > 0) {
            log.info("Retenção de dados: {} solicitações recusadas, {} aprovadas e {} mensagens apagadas.", r, a, m);
        }
    }
}
