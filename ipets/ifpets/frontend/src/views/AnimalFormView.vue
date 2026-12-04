<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import http, { lerErro } from '../api/http'
import { ESPECIES, SEXOS, PORTES } from '../utils/labels'
import { useOpcoes } from '../composables/useOpcoes'
import CaptchaCampo from '../components/CaptchaCampo.vue'

const { opcoes, carregar: carregarOpcoes } = useOpcoes()

const vazio = () => ({
  nome: '', especie: '', raca: '', sexo: '', porte: '', anos: 0, meses: 0,
  castrado: false, vacinado: false,
  website: '',            // isca para robôs: fica escondida e deve continuar vazia
  captchaToken: '', captchaResposta: ''
})
const form = reactive(vazio())
const fotos = ref([])      // File[]
const previas = ref([])    // URLs de pré-visualização
const erros = ref({})
const erroGeral = ref('')
const enviando = ref(false)
const cadastrado = ref(null)
const erroOpcoes = ref('')
const captchaRef = ref(null)
const inputFotos = ref(null)

const racas = computed(() => opcoes.value?.racas?.[form.especie] ?? [])
const maxFotos = computed(() => opcoes.value?.fotosMaximo ?? 3)
const maxMb = computed(() => opcoes.value?.tamanhoMaximoFotoMb ?? 5)
const idadeMeses = computed(() => Number(form.anos) * 12 + Number(form.meses))
const ANOS = Array.from({ length: 21 }, (_, i) => i)        // 0 a 20
const MESES = Array.from({ length: 12 }, (_, i) => i)       // 0 a 11
const TIPOS = ['image/jpeg', 'image/png']

onMounted(async () => {
  try { await carregarOpcoes() } catch (e) { erroOpcoes.value = lerErro(e).mensagem }
})

// Trocar a espécie invalida a raça escolhida (cada espécie tem a sua lista)
watch(() => form.especie, () => { form.raca = '' })

function limparPrevias() {
  previas.value.forEach((u) => URL.revokeObjectURL(u))
  previas.value = []
}

function escolherFotos(e) {
  erros.value = { ...erros.value, fotos: '' }
  const lista = Array.from(e.target.files)
  const erroFoto = (msg) => { erros.value = { ...erros.value, fotos: msg }; e.target.value = ''; fotos.value = []; limparPrevias() }
  if (lista.length > maxFotos.value) return erroFoto(`Escolha no máximo ${maxFotos.value} fotos.`)
  const invalida = lista.find((f) => !TIPOS.includes(f.type) || f.size > maxMb.value * 1024 * 1024)
  if (invalida) return erroFoto(`"${invalida.name}" não é JPG ou PNG, ou passa de ${maxMb.value} MB.`)
  limparPrevias()
  fotos.value = lista
  previas.value = lista.map((f) => URL.createObjectURL(f))
}

function validar() {
  const e = {}
  const nome = form.nome.trim()
  if (nome.length < 2 || nome.length > 30 || !/^\p{L}[\p{L} '-]*$/u.test(nome)) e.nome = 'Use de 2 a 30 letras, sem números ou símbolos.'
  if (!form.especie) e.especie = 'Escolha a espécie.'
  if (!form.raca) e.raca = 'Escolha a raça.'
  if (!form.sexo) e.sexo = 'Escolha o sexo.'
  if (!form.porte) e.porte = 'Escolha o porte.'
  if (!Number.isFinite(idadeMeses.value) || idadeMeses.value < 1) e.idade = 'Informe a idade aproximada (se for filhote novinho, escolha 1 mês).'
  if (!fotos.value.length) e.fotos = 'Envie pelo menos uma foto.'
  if (!form.captchaResposta.trim()) e.captchaResposta = 'Responda à pergunta de segurança.'
  return e
}

async function salvar() {
  erroGeral.value = ''
  erros.value = validar()
  if (Object.keys(erros.value).length) return
  enviando.value = true
  try {
    const dados = {
      nome: form.nome.trim(), especie: form.especie, raca: form.raca, sexo: form.sexo, porte: form.porte,
      idadeMeses: idadeMeses.value, castrado: form.castrado, vacinado: form.vacinado,
      captchaToken: form.captchaToken, captchaResposta: form.captchaResposta.trim(), website: form.website
    }
    // multipart: "dados" (JSON) + "fotos" (arquivos)
    const fd = new FormData()
    fd.append('dados', new Blob([JSON.stringify(dados)], { type: 'application/json' }))
    fotos.value.forEach((f) => fd.append('fotos', f))
    const { data } = await http.post('/animais', fd)

    cadastrado.value = data
    Object.assign(form, vazio())
    fotos.value = []
    limparPrevias()
    if (inputFotos.value) inputFotos.value.value = ''
    window.scrollTo({ top: 0, behavior: 'smooth' })
  } catch (e) {
    const r = lerErro(e)
    erroGeral.value = r.mensagem
    erros.value = { ...r.campos, idade: r.campos.idadeMeses }
  } finally {
    enviando.value = false
    captchaRef.value?.recarregar()   // cada pergunta vale uma tentativa só
  }
}

onBeforeUnmount(limparPrevias)
</script>

<template>
  <div class="container secao">
    <h1>Cadastrar um animal</h1>
    <p>
      Qualquer pessoa pode cadastrar um animal que precisa de um lar. Pedimos só os dados do animal; nenhum
      dado pessoal é coletado aqui.
    </p>
    <p class="nota">
      Cadastre apenas animais reais que procuram adoção. Cadastros falsos ou repetidos são removidos pela equipe.
    </p>

    <div v-if="cadastrado" class="ok sucesso" role="status">
      <strong>{{ cadastrado.nome }}</strong> foi cadastrado e já aparece na vitrine.
      <RouterLink :to="{ name: 'home', hash: '#animais' }">Ver na vitrine</RouterLink>
      ou preencha o formulário abaixo para cadastrar outro.
    </div>

    <p v-if="erroOpcoes" class="aviso" role="alert">{{ erroOpcoes }} Recarregue a página para tentar de novo.</p>

    <form v-else class="form" novalidate @submit.prevent="salvar">
      <div class="grupo">
        <label for="nome">Nome do animal</label>
        <input id="nome" v-model="form.nome" type="text" maxlength="30" autocomplete="off" />
        <span v-if="erros.nome" class="erro-campo">{{ erros.nome }}</span>
      </div>

      <div class="linha">
        <div class="grupo">
          <label for="especie">Espécie</label>
          <select id="especie" v-model="form.especie">
            <option value="" disabled>Selecione</option>
            <option v-for="(n, k) in ESPECIES" :key="k" :value="k">{{ n }}</option>
          </select>
          <span v-if="erros.especie" class="erro-campo">{{ erros.especie }}</span>
        </div>
        <div class="grupo">
          <label for="raca">Raça</label>
          <select id="raca" v-model="form.raca" :disabled="!form.especie">
            <option value="" disabled>{{ form.especie ? 'Selecione' : 'Escolha a espécie antes' }}</option>
            <option v-for="r in racas" :key="r" :value="r">{{ r }}</option>
          </select>
          <span v-if="erros.raca" class="erro-campo">{{ erros.raca }}</span>
        </div>
      </div>

      <div class="linha">
        <div class="grupo">
          <label for="sexo">Sexo</label>
          <select id="sexo" v-model="form.sexo">
            <option value="" disabled>Selecione</option>
            <option v-for="(n, k) in SEXOS" :key="k" :value="k">{{ n }}</option>
          </select>
          <span v-if="erros.sexo" class="erro-campo">{{ erros.sexo }}</span>
        </div>
        <div class="grupo">
          <label for="porte">Porte</label>
          <select id="porte" v-model="form.porte">
            <option value="" disabled>Selecione</option>
            <option v-for="(n, k) in PORTES" :key="k" :value="k">{{ n }}</option>
          </select>
          <span v-if="erros.porte" class="erro-campo">{{ erros.porte }}</span>
        </div>
      </div>

      <fieldset class="idade">
        <legend>Idade aproximada</legend>
        <div class="linha">
          <div class="grupo">
            <label for="anos">Anos</label>
            <select id="anos" v-model="form.anos"><option v-for="n in ANOS" :key="n" :value="n">{{ n }}</option></select>
          </div>
          <div class="grupo">
            <label for="meses">Meses</label>
            <select id="meses" v-model="form.meses"><option v-for="n in MESES" :key="n" :value="n">{{ n }}</option></select>
          </div>
        </div>
        <span v-if="erros.idade" class="erro-campo">{{ erros.idade }}</span>
      </fieldset>

      <fieldset class="saude">
        <legend>Saúde</legend>
        <label class="check"><input v-model="form.castrado" type="checkbox" /> Castrado</label>
        <label class="check"><input v-model="form.vacinado" type="checkbox" /> Vacinado</label>
      </fieldset>

      <div class="grupo">
        <label for="fotos">Fotos (de 1 a {{ maxFotos }}, JPG ou PNG, até {{ maxMb }} MB cada)</label>
        <input id="fotos" ref="inputFotos" type="file" accept="image/jpeg,image/png" multiple @change="escolherFotos" />
        <div v-if="previas.length" class="previas">
          <img v-for="(u, i) in previas" :key="u" :src="u" :alt="`Prévia da foto ${i + 1}`" />
        </div>
        <small v-if="previas.length">A primeira foto será a principal.</small>
        <span v-if="erros.fotos" class="erro-campo">{{ erros.fotos }}</span>
      </div>

      <div class="isca" aria-hidden="true">
        <label for="website">Não preencha este campo</label>
        <input id="website" v-model="form.website" type="text" tabindex="-1" autocomplete="off" />
      </div>

      <CaptchaCampo ref="captchaRef" v-model:token="form.captchaToken" v-model:resposta="form.captchaResposta" :erro="erros.captchaResposta" />

      <p v-if="erroGeral" class="aviso" role="alert">{{ erroGeral }}</p>
      <button class="btn" :disabled="enviando">{{ enviando ? 'Enviando...' : 'Cadastrar animal' }}</button>
    </form>
  </div>
</template>

<style scoped>
fieldset { border: 0; padding: 0; margin: 0; display: grid; gap: .5rem; }
legend { padding: 0; margin-bottom: .3rem; }
.nota { background: var(--verde-claro); border-radius: 10px; padding: .6rem .9rem; font-size: .95rem; }
.sucesso { margin-bottom: 1.5rem; }
.sucesso a { color: inherit; }
.previas { display: flex; gap: .6rem; flex-wrap: wrap; margin-top: .4rem; }
.previas img { width: 96px; height: 96px; object-fit: cover; border-radius: 10px; border: 1px solid var(--borda); }
.isca { position: absolute; left: -10000px; width: 1px; height: 1px; overflow: hidden; }
</style>
