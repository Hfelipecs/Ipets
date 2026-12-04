<script setup>
import { onMounted, reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import http, { lerErro } from '../api/http'
import { ESPECIES, SEXOS, PORTES, MORADIAS, formatarIdade, mascararTelefone } from '../utils/labels'
import { useOpcoes } from '../composables/useOpcoes'
import CaptchaCampo from '../components/CaptchaCampo.vue'

const props = defineProps({ id: { type: String, required: true } })
const router = useRouter()
const { opcoes, carregar: carregarOpcoes } = useOpcoes()

const animal = ref(null)
const erroCarga = ref('')
const form = reactive({
  nome: '', telefone: '', email: '', cidade: '', tipoMoradia: '',
  aceiteTermo: false, aceiteLgpd: false,
  website: '',            // isca para robôs: fica escondida e deve continuar vazia
  captchaToken: '', captchaResposta: ''
})
const erros = ref({})
const erroGeral = ref('')
const enviando = ref(false)
const captchaRef = ref(null)

onMounted(async () => {
  try {
    const [resp] = await Promise.all([http.get(`/animais/${props.id}`), carregarOpcoes()])
    animal.value = resp.data
  } catch (e) {
    erroCarga.value = lerErro(e).mensagem
  }
})

function digitarTelefone(e) {
  form.telefone = mascararTelefone(e.target.value)
}

function validar() {
  const e = {}
  const partes = form.nome.trim().split(/\s+/).filter(Boolean)
  if (partes.length < 2 || !/^\p{L}[\p{L} '-]*$/u.test(form.nome.trim())) e.nome = 'Informe seu nome completo, só com letras.'
  if (form.telefone.replace(/\D/g, '').length < 10) e.telefone = 'Informe um telefone com DDD.'
  if (!form.cidade) e.cidade = 'Escolha sua cidade.'
  if (!form.tipoMoradia) e.tipoMoradia = 'Escolha o tipo de moradia.'
  if (!form.aceiteTermo) e.aceiteTermo = 'É necessário aceitar o termo de responsabilidade.'
  if (!form.aceiteLgpd) e.aceiteLgpd = 'É necessário consentir com o uso dos dados.'
  if (!form.captchaResposta.trim()) e.captchaResposta = 'Responda à pergunta de segurança.'
  return e
}

async function enviar() {
  erroGeral.value = ''
  erros.value = validar()
  if (Object.keys(erros.value).length) return
  enviando.value = true
  try {
    await http.post('/adocoes', {
      animalId: Number(props.id),
      nome: form.nome.trim(),
      telefone: form.telefone,
      email: form.email.trim() || null,
      cidade: form.cidade,
      tipoMoradia: form.tipoMoradia,
      aceiteTermo: form.aceiteTermo,
      aceiteLgpd: form.aceiteLgpd,
      captchaToken: form.captchaToken,
      captchaResposta: form.captchaResposta.trim(),
      website: form.website
    })
    router.push({ name: 'adocao-sucesso', query: { nome: animal.value?.nome } })
  } catch (e) {
    const r = lerErro(e)
    erroGeral.value = r.mensagem
    erros.value = r.campos
    captchaRef.value?.recarregar()   // cada pergunta vale uma tentativa só
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <div class="container secao">
    <p v-if="erroCarga" class="aviso" role="alert">{{ erroCarga }}</p>

    <template v-else-if="animal">
      <h1>Quero adotar {{ animal.nome }}</h1>

      <div class="layout">
        <aside class="resumo">
          <img v-if="animal.fotos.length" :src="animal.fotos[0]" :alt="`Foto de ${animal.nome}`" />
          <h2>{{ animal.nome }}</h2>
          <p>
            {{ ESPECIES[animal.especie] }}, {{ animal.raca }}.<br />
            {{ SEXOS[animal.sexo] }}, porte {{ PORTES[animal.porte].toLowerCase() }}, {{ formatarIdade(animal.idadeMeses) }}.
          </p>
          <p class="selos">
            <span v-if="animal.castrado">Castrado</span>
            <span v-if="animal.vacinado">Vacinado</span>
          </p>
        </aside>

        <form class="form" novalidate @submit.prevent="enviar">
          <p>
            Pedimos só o necessário para a ONG analisar o seu pedido. Mais de uma pessoa pode querer o
            {{ animal.nome }}, e a equipe escolhe a família mais adequada.
          </p>

          <div class="grupo">
            <label for="nome">Nome completo</label>
            <input id="nome" v-model="form.nome" type="text" maxlength="100" autocomplete="name" />
            <span v-if="erros.nome" class="erro-campo">{{ erros.nome }}</span>
          </div>

          <div class="linha">
            <div class="grupo">
              <label for="tel">Telefone ou WhatsApp</label>
              <input id="tel" :value="form.telefone" type="tel" inputmode="tel" placeholder="(77) 98123-4567" autocomplete="tel" @input="digitarTelefone" />
              <span v-if="erros.telefone" class="erro-campo">{{ erros.telefone }}</span>
            </div>
            <div class="grupo">
              <label for="email">E-mail <small>(opcional)</small></label>
              <input id="email" v-model="form.email" type="email" maxlength="160" autocomplete="email" />
              <span v-if="erros.email" class="erro-campo">{{ erros.email }}</span>
            </div>
          </div>

          <div class="linha">
            <div class="grupo">
              <label for="cidade">Cidade</label>
              <select id="cidade" v-model="form.cidade">
                <option value="" disabled>Selecione</option>
                <option v-for="c in opcoes?.cidades || []" :key="c" :value="c">{{ c }}</option>
              </select>
              <span v-if="erros.cidade" class="erro-campo">{{ erros.cidade }}</span>
            </div>
            <div class="grupo">
              <label for="moradia">Tipo de moradia</label>
              <select id="moradia" v-model="form.tipoMoradia">
                <option value="" disabled>Selecione</option>
                <option v-for="(n, k) in MORADIAS" :key="k" :value="k">{{ n }}</option>
              </select>
              <span v-if="erros.tipoMoradia" class="erro-campo">{{ erros.tipoMoradia }}</span>
            </div>
          </div>

          <div class="grupo">
            <label class="check">
              <input v-model="form.aceiteTermo" type="checkbox" />
              <span>Li e aceito o <RouterLink :to="{ name: 'termo' }" target="_blank">termo de responsabilidade</RouterLink>: vou castrar, vacinar e cuidar do animal, e nunca o abandonar.</span>
            </label>
            <span v-if="erros.aceiteTermo" class="erro-campo">{{ erros.aceiteTermo }}</span>
            <label class="check">
              <input v-model="form.aceiteLgpd" type="checkbox" />
              <span>Concordo que meus dados sejam usados somente para a análise desta adoção, conforme a LGPD e a <RouterLink :to="{ name: 'privacidade' }" target="_blank">política de privacidade</RouterLink>.</span>
            </label>
            <span v-if="erros.aceiteLgpd" class="erro-campo">{{ erros.aceiteLgpd }}</span>
          </div>

          <div class="isca" aria-hidden="true">
            <label for="website">Não preencha este campo</label>
            <input id="website" v-model="form.website" type="text" tabindex="-1" autocomplete="off" />
          </div>

          <CaptchaCampo ref="captchaRef" v-model:token="form.captchaToken" v-model:resposta="form.captchaResposta" :erro="erros.captchaResposta" />

          <p v-if="erroGeral" class="aviso" role="alert">{{ erroGeral }}</p>
          <button class="btn" :disabled="enviando">{{ enviando ? 'Enviando...' : 'Enviar pedido de adoção' }}</button>
        </form>
      </div>
    </template>

    <p v-else role="status">Carregando...</p>
  </div>
</template>

<style scoped>
.layout { display: grid; gap: clamp(1.5rem, 4vw, 2.5rem); grid-template-columns: minmax(240px, 340px) minmax(0, 1fr); align-items: start; }
.layout > .form { max-width: none; }
.resumo { background: var(--papel); border: 1px solid var(--borda); border-radius: var(--raio); padding: 1rem; position: sticky; top: 5.5rem; }
.resumo img { border-radius: 10px; margin-bottom: .8rem; aspect-ratio: 4 / 3; object-fit: cover; width: 100%; }
.resumo h2 { font-size: 1.5rem; }
.selos { margin: 0; display: flex; flex-wrap: wrap; gap: .4rem; }
.selos span { background: var(--verde-claro); color: var(--verde-escuro); font-size: .82rem; font-weight: 700; padding: .1rem .6rem; border-radius: 999px; }
.isca { position: absolute; left: -10000px; width: 1px; height: 1px; overflow: hidden; }
@media (max-width: 760px) {
  .layout { grid-template-columns: minmax(0, 1fr); }
  .resumo { position: static; }
  .resumo img { aspect-ratio: 16 / 10; max-height: 15rem; }
}
</style>
