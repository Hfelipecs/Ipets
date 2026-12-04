-- Decisões do projeto (reunião com a professora):
--  * qualquer pessoa cadastra animais, só com: nome, espécie, raça, sexo, porte, idade,
--    saúde (castração e vacinas) e fotos;
--  * o pedido de adoção coleta só: nome, contato, cidade, tipo de moradia e os dois aceites.
-- Colunas que deixaram de ser usadas são removidas (minimização de dados, LGPD).

-- ---------- animais ----------
-- O projeto aceita somente cachorros e gatos. Remove registros de teste de outras espécies
-- (somente os que não têm pedidos de adoção ligados).
DELETE FROM animais
 WHERE especie NOT IN ('CACHORRO', 'GATO')
   AND NOT EXISTS (SELECT 1 FROM solicitacoes_adocao s WHERE s.animal_id = animais.id);

UPDATE animais SET raca = 'SRD (sem raça definida)' WHERE raca IS NULL OR raca = '';
ALTER TABLE animais ALTER COLUMN raca SET NOT NULL;

ALTER TABLE animais DROP CONSTRAINT fk_animal_usuario;
ALTER TABLE animais
  DROP COLUMN cadastrado_por,
  DROP COLUMN cor,
  DROP COLUMN descricao,
  DROP COLUMN temperamento,
  DROP COLUMN vermifugado,
  DROP COLUMN local_atual;

-- Impressão digital visual da foto (dHash de 64 bits): detecta a mesma foto cadastrada de novo.
ALTER TABLE animal_fotos ADD COLUMN hash_visual BIGINT NULL;

-- ---------- solicitações de adoção ----------
UPDATE solicitacoes_adocao SET telefone = REGEXP_REPLACE(telefone, '[^0-9]', '', 'g');

ALTER TABLE solicitacoes_adocao
  DROP COLUMN possui_outros_animais,
  DROP COLUMN experiencia_previa,
  DROP COLUMN motivo,
  ALTER COLUMN email DROP NOT NULL;

CREATE INDEX idx_solic_telefone ON solicitacoes_adocao (telefone, status);