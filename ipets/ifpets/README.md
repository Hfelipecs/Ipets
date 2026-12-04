# IF Pets: plataforma de adoção consciente (IFBA Campus Brumado)

Vue 3 + Spring Boot 3 (Java 21) + JPA + MySQL 8 + Flyway.

## Testar (jeito mais rápido: Docker)

Precisa só do Docker (com Docker Compose). Na pasta do projeto:

```bash
docker compose up --build
```

A primeira vez demora alguns minutos (baixa imagens e compila). Depois:

| O quê | Endereço |
|---|---|
| Site | http://localhost:8081 |
| API + Swagger | http://localhost:8080/swagger-ui.html |

Contas de **teste** (criadas automaticamente; não existem em produção):

| Perfil | E-mail | Senha |
|---|---|---|
| Administrador | `admin@ifpets.local` | `admin123` |
| ONG | `ong@ifpets.local` | `ong12345` |

Vêm 6 animais fictícios (com ilustrações, em vez de fotos) para a vitrine não ficar vazia.
Para recomeçar do zero: `docker compose down -v` (apaga banco e fotos).

### Teste automático de integração (front + back juntos)

Com o banco, o back-end e o front rodando (ver abaixo, ou o Docker), execute em outro terminal:

```bash
node scripts/teste-integracao.mjs                        # pelo front em modo dev (http://localhost:5173)
node scripts/teste-integracao.mjs http://localhost:8081  # pelo site do Docker
```

Precisa só do Node 18+. O script faz o mesmo caminho do navegador (pelo proxy do front): cadastra um animal com foto,
confere a vitrine, faz um pedido de adoção, entra como admin, aprova e desfaz, e testa as proteções (pergunta de
segurança, raça fora da lista, arquivo falso, foto repetida, telefone inventado, isca anti-robô). Leva cerca de 20 segundos
(o servidor exige 4 s entre pedir e responder a pergunta de segurança). Ele deixa 1 animal de teste **oculto** no final.
Se rodar mais de 1 vez em 10 minutos, o limite de cadastros por IP pode responder 429: espere ou aumente `app.rate-limit.animais-max`.

### Roteiro de teste manual sugerido

1. **Vitrine:** abra o site, use os filtros (espécie, porte, idade, sexo) e confira os cards.
2. **Cadastro público:** *Cadastrar animal* (sem login). Espécie, raça, sexo, porte e idade são listas; a raça só abre depois de escolher a espécie. Envie com foto e veja o animal na vitrine.
3. **Adoção:** *Quero adotar*, preencha (nome completo, telefone, cidade, moradia, os dois aceites, pergunta de segurança) e envie. Envie de novo com o mesmo telefone: deve avisar que já existe um pedido.
4. **Análise:** entre como admin, abra *Solicitações*, marque *em análise* e *aprove*. O animal some da vitrine e as outras solicitações dele viram *Recusada*. Use *Desfazer adoção* e ele volta.
5. **Moderação:** em *Gerenciar animais*, oculte um animal (some da vitrine) e exclua um cadastro sem pedidos.
6. **Perfis:** entre como ONG. O menu *Usuários* não aparece. Como admin, crie uma conta nova, desative-a e veja que o acesso cai na hora.
7. **Proteções:** tente cadastrar um arquivo que não é imagem renomeado para `.jpg`, a mesma foto duas vezes, e errar a pergunta de segurança. Envie o *Fale conosco* 6 vezes seguidas: a 6ª responde "Muitas tentativas".
8. **Celular:** abra `http://IP-DO-SEU-COMPUTADOR:8081` no celular (mesma rede Wi-Fi).

## Desenvolver sem Docker para o app

1. **Banco:** `docker compose -f docker-compose.dev.yml up -d` (MySQL em localhost:3306).
2. **Back-end:** `cd backend && mvn spring-boot:run` (para ver os animais de demonstração: `DEMO_DATA=true mvn spring-boot:run`).
3. **Front-end:** `cd frontend && npm install && npm run dev` → http://localhost:5173
4. **Testes automáticos:** back-end `cd backend && mvn test`; telas do front `cd frontend && npm test`.

## Publicar (produção)

1. Copie `.env.example` para `.env` e preencha **todas** as variáveis (`JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_SENHA`, senhas do banco, `CORS_ORIGIN`, contatos).
2. Mantenha `SPRING_PROFILES_ACTIVE=prod`. Nesse perfil a aplicação **não sobe** se o segredo do JWT for curto ou de exemplo, se a senha do admin for fraca ou de exemplo, se o banco ainda tiver o admin de teste ou se `DEMO_DATA=true`. O Swagger fica desligado.
3. No `docker-compose.yml`, remova a linha `"8080:8080"` do back-end para que o acesso passe só pelo nginx, e coloque HTTPS na frente (a hospedagem/domínio ainda está em aberto: IFBA ou Prefeitura).
4. Se houver outro proxy na frente do nginx (Cloudflare, Traefik...), ele precisa repassar o IP real do visitante em `X-Forwarded-For`, senão o limite de requisições enxerga um IP só.
5. Faça backup do volume do MySQL (`ifpets-data`) e das fotos (`ifpets-uploads`).

### Variáveis de ambiente do back-end

| Variável | Padrão (dev) | Produção |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | (nenhum) | `prod` |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | MySQL local | obrigatórias |
| `JWT_SECRET` | exemplo | obrigatória, 32+ caracteres |
| `ADMIN_EMAIL`, `ADMIN_SENHA` | `admin@ifpets.local` / `admin123` | obrigatórias, senha com 10+ caracteres |
| `CORS_ORIGIN` | `http://localhost:5173` | obrigatória |
| `UPLOAD_DIR` | `./uploads` | pasta persistente (volume) |
| `DEMO_DATA` | `false` | proibida (`false`) |

Ajustes finos (limites de requisição e prazos de retenção) ficam em `application.yml`, em `app.rate-limit.*` e `app.retencao.*`.

## O que mudou nesta versão

**Decisões da reunião com a professora (aplicadas)**
- **Qualquer pessoa cadastra animais**, sem login, em `/animais/novo`. O cadastro tem só: nome, espécie, raça, sexo, porte, idade, castrado, vacinado e de 1 a 3 fotos. Saíram descrição, temperamento, cor, vermifugado e local atual (menos texto livre, menos spam).
- **Pedido de adoção** coleta só: nome completo, telefone/WhatsApp (e-mail opcional), cidade, tipo de moradia e os dois aceites (termo e LGPD). Sem CPF. Saíram "outros animais", experiência e motivo.
- A migration `V3__cadastro_publico.sql` remove as colunas que deixaram de existir. Cachorros e gatos são as únicas espécies (registros de teste de outra espécie, sem pedidos, são apagados).

**Como limitamos cadastros falsos (cadastro de animal e pedido de adoção)**
- **Listas fechadas, conferidas no servidor:** espécie, sexo, porte, raça (lista própria de cada espécie, vinda de `GET /api/opcoes`), idade (anos/meses, de 1 mês a 20 anos) e cidade. Mesmo que alguém adultere o formulário, o servidor recusa valores fora da lista.
- **Único texto livre é o nome**, validado: só letras, 2 a 30 caracteres, sem "aaaa" nem sequências sem vogais. Nome do adotante: nome e sobrenome. Telefone: DDD válido, 10 ou 11 dígitos, sem números repetidos.
- **Pergunta de segurança** (conta simples, sem serviço externo): cada pergunta vale uma tentativa, expira em 15 min e o envio em menos de 4 s é tratado como robô. Campo-isca escondido nos dois formulários.
- **Limites:** por IP (10 cadastros e 20 pedidos a cada 10 min), teto global de 30 cadastros por hora e no máximo 3 pedidos em aberto por telefone.
- **Fotos:** validadas pelo conteúdo (JPG ou PNG reais), reduzidas e **regravadas como JPEG novo**, o que apaga EXIF (inclusive a localização do celular) e qualquer arquivo escondido. Imagens minúsculas ou gigantes são recusadas. A **mesma foto não pode ser cadastrada duas vezes** (hash visual, resiste a recompressão e redimensionamento).
- **Moderação:** a tela *Gerenciar animais* (admin/ONG) oculta ou exclui cadastros indevidos.
- Para trocar o desafio por algo mais forte no futuro (Cloudflare Turnstile ou hCaptcha), basta substituir `CaptchaService` e o componente `CaptchaCampo.vue`.

**Segurança (já existia)**
- Perfil `prod` com travas contra credenciais de exemplo (ver acima).
- Limite de requisições por IP no login, no pedido de adoção, no *Fale conosco*, no cadastro de animal e no pedido de perguntas, com resposta 429.
- O filtro JWT confere o usuário no banco a cada requisição: conta desativada perde o acesso na hora.
- Erros inesperados nunca expõem detalhes técnicos. Cabeçalhos de segurança no nginx (CSP, nosniff, sem iframe).

**Regras de adoção (já existiam)**
- Transições de status validadas: não dá para aprovar duas solicitações do mesmo animal. *Desfazer adoção* devolve o animal à vitrine; *Reabrir análise* recupera uma solicitação recusada. Aprovação com trava no animal.

**LGPD (já existia)**
- Limpeza automática diária: solicitações recusadas (90 dias), aprovadas (365 dias) e mensagens do *Fale conosco* (180 dias). Páginas de termo de adoção e política de privacidade (atualizadas para os dados atuais).

## Pendências

- **Textos jurídicos:** o termo e a política de privacidade são minutas redigidas para este projeto. Peça revisão à OAB (parceira) antes do evento. Se mudar os prazos de retenção no `application.yml`, atualize também a política.
- Trocar os contatos do rodapé pelos reais (`VITE_CONTATO_*`).
- Hospedagem e domínio; definir quem serão os administradores de cada ONG.
- Fase 2: notificações por e-mail e edição de animais (hoje a moderação oculta ou exclui; não edita).
- Fase 3: acompanhamento pós-adoção e relatórios para a Prefeitura.
- Melhoria futura: guardar o token de login em cookie `HttpOnly` (hoje fica no `localStorage`) e mover as fotos para um armazenamento em nuvem.
- Lembrete: como o cadastro é público, vale alguém da equipe olhar *Gerenciar animais* com frequência, principalmente depois do evento.
