-- Temperamento do animal (campo previsto no cadastro) e data da decisão da solicitação
-- (usada na limpeza de dados pessoais por prazo, conforme a LGPD).
ALTER TABLE animais ADD COLUMN temperamento VARCHAR(120) NULL;

ALTER TABLE solicitacoes_adocao ADD COLUMN decidida_em TIMESTAMP(6) NULL;
CREATE INDEX idx_solic_retencao ON solicitacoes_adocao (status, decidida_em);

CREATE INDEX idx_suporte_created ON mensagens_suporte (created_at);