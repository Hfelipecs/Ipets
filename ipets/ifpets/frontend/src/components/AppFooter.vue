<script setup>
import { reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import http, { lerErro } from '../api/http'
import FaqItem from './FaqItem.vue'

// Contatos reais: defina VITE_CONTATO_EMAIL, VITE_CONTATO_WHATSAPP (só dígitos, com 55 + DDD)
// e VITE_CONTATO_WHATSAPP_TEXTO antes de gerar o build (ver .env.example na raiz do projeto).
const contato = {
  email: import.meta.env.VITE_CONTATO_EMAIL || 'contato@ifpets.exemplo',
  whatsapp: import.meta.env.VITE_CONTATO_WHATSAPP || '5577900000000',
  whatsappLabel: import.meta.env.VITE_CONTATO_WHATSAPP_TEXTO || '(77) 90000-0000'
}

const form = reactive({ nome: '', email: '', assunto: '', mensagem: '', website: '' })
const enviando = ref(false)
const ok = ref(false)
const erro = ref('')

async function enviar() {
  enviando.value = true; ok.value = false; erro.value = ''
  try {
    await http.post('/suporte', form)
    ok.value = true
    Object.assign(form, { nome: '', email: '', assunto: '', mensagem: '', website: '' })
  } catch (e) {
    erro.value = lerErro(e).mensagem
  } finally {
    enviando.value = false
  }
}

// Só uma pergunta aberta por vez (-1 = todas fechadas)
const aberta = ref(-1)
const perguntas = [
  {
    p: 'Preciso pagar para adotar?',
    r: 'Não, adotar é de graça. Em troca, a gente pede compromisso: castrar, vacinar e nunca abandonar.',
    link: { texto: 'Leia o termo de adoção responsável.', to: { name: 'termo' } }
  },
  {
    p: 'Que dados pessoais vocês pedem?',
    r: 'Só na hora de pedir uma adoção: nome, telefone, cidade e tipo de moradia (e e-mail, se quiser). Não pedimos CPF, e para cadastrar um animal você não informa nenhum dado pessoal.',
    link: { texto: 'Veja a política de privacidade.', to: { name: 'privacidade' } }
  },
  {
    p: 'Encontrei um animal sem lar. Posso cadastrá-lo?',
    r: 'Pode, e sem criar conta. Use "Cadastrar animal" no menu. A equipe revisa os cadastros e remove os falsos ou repetidos.'
  },
  {
    p: 'E se mais de uma pessoa quiser o mesmo animal?',
    r: 'A ONG analisa todos os pedidos e escolhe a família mais adequada. Quem for escolhida recebe o contato da equipe.'
  },
  {
    p: 'Depois de enviar o pedido, já posso levar o animal?',
    r: 'Ainda não. O pedido passa pela análise da ONG e, se for aprovado, o termo de adoção é assinado pessoalmente na entrega do animal.'
  }
]
</script>

<template>
  <footer id="suporte" class="rodape">
    <!-- patinha decorativa -->
    <svg class="pata" viewBox="0 0 100 100" aria-hidden="true" focusable="false">
      <ellipse cx="50" cy="66" rx="25" ry="20" />
      <ellipse cx="21" cy="42" rx="9.5" ry="13" transform="rotate(-18 21 42)" />
      <ellipse cx="38" cy="26" rx="9.5" ry="13.5" transform="rotate(-6 38 26)" />
      <ellipse cx="62" cy="26" rx="9.5" ry="13.5" transform="rotate(6 62 26)" />
      <ellipse cx="79" cy="42" rx="9.5" ry="13" transform="rotate(18 79 42)" />
    </svg>

    <div class="container grade">
      <section class="conversa" aria-labelledby="f-contato">
        <h2 id="f-contato">Dúvida antes de adotar? A gente conversa.</h2>
        <p class="intro">
          O IF Pets é feito por estudantes do 3º ano de Informática do IFBA Campus Brumado, junto com ONGs e parceiros
          do município. Escreva sobre um animal, sobre o cadastro ou sobre os seus dados.
        </p>

        <ul class="contatos">
          <li>
            <a class="contato" :href="`mailto:${contato.email}`">
              <span class="contato-icone" aria-hidden="true">
                <svg viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="14" rx="3" /><path d="m4 8 8 5.5L20 8" /></svg>
              </span>
              <span class="contato-texto"><small>Escreva por e-mail</small><strong>{{ contato.email }}</strong></span>
              <svg class="contato-seta" viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12h14m-6-6 6 6-6 6" /></svg>
            </a>
          </li>
          <li>
            <a class="contato" :href="`https://wa.me/${contato.whatsapp}`" target="_blank" rel="noopener">
              <span class="contato-icone" aria-hidden="true">
                <svg viewBox="0 0 24 24"><path d="M4 20l1.2-4.1A8 8 0 1 1 8.2 19z" /><path d="M9.2 9.2c.3 2.6 2.4 4.7 5 5l1.2-1.2-1.9-1-.9.7a3.6 3.6 0 0 1-1.9-1.9l.7-.9-1-1.9z" /></svg>
              </span>
              <span class="contato-texto"><small>Chame no WhatsApp</small><strong>{{ contato.whatsappLabel }}</strong></span>
              <svg class="contato-seta" viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12h14m-6-6 6 6-6 6" /></svg>
            </a>
          </li>
        </ul>

        <h3>Perguntas que sempre aparecem</h3>
        <div class="faq-lista">
          <FaqItem
            v-for="(item, i) in perguntas" :key="item.p" :pergunta="item.p"
            :aberto="aberta === i" @update:aberto="(v) => (aberta = v ? i : -1)"
          >
            <p>
              {{ item.r }}
              <RouterLink v-if="item.link" :to="item.link.to">{{ item.link.texto }}</RouterLink>
            </p>
          </FaqItem>
        </div>
      </section>

      <section class="cartao" aria-labelledby="f-form">
        <h2 id="f-form">Prefere escrever aqui?</h2>
        <p class="cartao-intro">Conte o que você precisa e a gente responde no e-mail que você informar.</p>
        <form class="form" @submit.prevent="enviar">
          <div class="linha">
            <div class="grupo"><label for="s-nome">Seu nome</label><input id="s-nome" v-model="form.nome" type="text" required maxlength="120" autocomplete="name" /></div>
            <div class="grupo"><label for="s-email">Seu e-mail</label><input id="s-email" v-model="form.email" type="email" required maxlength="160" autocomplete="email" /></div>
          </div>
          <div class="grupo"><label for="s-assunto">Sobre o que é?</label><input id="s-assunto" v-model="form.assunto" type="text" required maxlength="120" placeholder="Ex.: dúvida sobre um animal" /></div>
          <div class="grupo">
            <label for="s-msg">Mensagem</label>
            <textarea id="s-msg" v-model="form.mensagem" rows="5" required maxlength="2000"></textarea>
            <small class="contagem" aria-hidden="true">{{ form.mensagem.length }} / 2000</small>
          </div>
          <div class="isca" aria-hidden="true">
            <label for="s-website">Não preencha este campo</label>
            <input id="s-website" v-model="form.website" type="text" tabindex="-1" autocomplete="off" />
          </div>
          <button class="btn" :disabled="enviando">{{ enviando ? 'Enviando...' : 'Enviar mensagem' }}</button>

          <Transition name="msg">
            <p v-if="ok" class="ok" role="status">Mensagem enviada! Vamos responder no e-mail que você informou.</p>
          </Transition>
          <Transition name="msg">
            <p v-if="erro" class="aviso" role="alert">{{ erro }}</p>
          </Transition>
        </form>
      </section>
    </div>

    <div class="container fim">
      <p>IF Pets, IFBA Campus Brumado. Parceiros: Prefeitura Municipal de Brumado, OAB da Comarca de Brumado, Câmara de Vereadores, ONG Auau e Magnesita.</p>
      <ul class="links">
        <li><RouterLink :to="{ name: 'privacidade' }">Política de privacidade</RouterLink></li>
        <li><RouterLink :to="{ name: 'termo' }">Termo de adoção responsável</RouterLink></li>
        <li><RouterLink :to="{ name: 'login' }">Área da ONG</RouterLink></li>
      </ul>
    </div>
  </footer>
</template>

<style scoped>
.rodape {
  position: relative; overflow: hidden; background: var(--verde-escuro); color: var(--creme);
  padding: clamp(2.5rem, 6vw, 4rem) 0 1.5rem; margin-top: 3rem;
}
.rodape a { color: var(--dourado); }
.rodape h2 { color: var(--creme); font-size: clamp(1.6rem, 3vw + .5rem, 2.3rem); }
.rodape h3 { color: var(--creme); font-size: 1.25rem; margin: 2.2rem 0 .8rem; }

.pata { position: absolute; right: -3rem; top: -2.5rem; width: clamp(11rem, 26vw, 20rem); fill: var(--creme); opacity: .05; rotate: 14deg; pointer-events: none; }

.grade { position: relative; display: grid; gap: clamp(2rem, 5vw, 3.5rem); grid-template-columns: 1fr; align-items: start; }
@media (min-width: 900px) { .grade { grid-template-columns: minmax(0, 1.1fr) minmax(0, 1fr); } }

.intro { font-size: 1.05rem; color: rgba(247, 242, 231, .9); }

/* Cartões de contato */
.contatos { list-style: none; padding: 0; margin: 1.4rem 0 0; display: grid; gap: .8rem; grid-template-columns: repeat(auto-fit, minmax(min(300px, 100%), 1fr)); }
.contato {
  display: flex; align-items: center; gap: .9rem; height: 100%; padding: .9rem 1rem; border-radius: 16px; text-decoration: none; color: var(--creme);
  background: rgba(247, 242, 231, .07); border: 1px solid rgba(247, 242, 231, .2);
  transition: background-color .25s, border-color .25s, transform .35s var(--ease);
}
.rodape .contato { color: var(--creme); }
.contato:hover { background: rgba(247, 242, 231, .13); border-color: var(--dourado); transform: translateY(-2px); }
.contato-icone {
  flex: none; display: grid; place-items: center; width: 2.8rem; height: 2.8rem; border-radius: 50%;
  background: var(--dourado); color: var(--verde-escuro); transition: rotate .45s var(--ease);
}
.contato:hover .contato-icone { rotate: -8deg; }
.contato-icone svg, .contato-seta { fill: none; stroke: currentColor; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
.contato-icone svg { width: 1.45rem; height: 1.45rem; }
.contato-texto { display: grid; min-width: 0; line-height: 1.3; }
.contato-texto small { font-size: .85rem; color: rgba(247, 242, 231, .75); }
.contato-texto strong { font-size: 1.02rem; overflow-wrap: anywhere; }
.contato-seta { flex: none; width: 1.3rem; height: 1.3rem; margin-left: auto; color: var(--dourado); transition: transform .35s var(--ease); }
.contato:hover .contato-seta { transform: translateX(4px); }

/* Cartão do formulário (claro, para destacar do fundo verde) */
.cartao { background: var(--papel); color: var(--marrom); border-radius: 22px; padding: clamp(1.2rem, 3.5vw, 2rem); box-shadow: 0 24px 50px -24px rgba(0, 0, 0, .55); }
.cartao h2 { color: var(--verde-escuro); font-size: clamp(1.4rem, 2.4vw + .4rem, 1.8rem); }
.cartao a { color: var(--verde); }
.cartao-intro { margin-bottom: 1.2rem; }
.cartao .form { max-width: none; }
.contagem { justify-self: end; color: #7a6a58; font-size: .82rem; }
.isca { position: absolute; left: -10000px; width: 1px; height: 1px; overflow: hidden; }

/* Avisos de envio entram deslizando */
.msg-enter-active, .msg-leave-active { transition: opacity .3s, transform .45s var(--ease); }
.msg-enter-from, .msg-leave-to { opacity: 0; transform: translateY(-8px); }

.fim { position: relative; margin-top: clamp(2rem, 5vw, 3rem); padding-top: 1.2rem; border-top: 1px solid rgba(247, 242, 231, .25); font-size: .92rem; }
.fim p { max-width: none; margin-bottom: .8rem; color: rgba(247, 242, 231, .85); }
.links { list-style: none; padding: 0; margin: 0; display: flex; flex-wrap: wrap; gap: .4rem 1.5rem; }
.links a { display: inline-block; padding: .25rem 0; font-weight: 700; }

@media (max-width: 480px) {
  .contato { padding: .8rem; gap: .7rem; }
  .contato-icone { width: 2.5rem; height: 2.5rem; }
}
</style>
