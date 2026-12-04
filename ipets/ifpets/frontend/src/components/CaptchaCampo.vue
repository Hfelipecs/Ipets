<script setup>
import { onMounted, ref } from 'vue'
import http from '../api/http'

// Pergunta de segurança (conta simples). O token vale uma única tentativa:
// depois de QUALQUER envio (certo ou errado) chame recarregar() pelo componente pai.
const token = defineModel('token', { default: '' })
const resposta = defineModel('resposta', { default: '' })
defineProps({
  erro: { type: String, default: '' },
  idCampo: { type: String, default: 'captcha' }
})

const pergunta = ref('')
const carregando = ref(false)
const falhou = ref(false)

async function recarregar() {
  carregando.value = true
  falhou.value = false
  resposta.value = ''
  try {
    const { data } = await http.get('/captcha')
    token.value = data.token
    pergunta.value = data.pergunta
  } catch {
    token.value = ''
    falhou.value = true
  } finally {
    carregando.value = false
  }
}

onMounted(recarregar)
defineExpose({ recarregar })
</script>

<template>
  <div class="grupo captcha">
    <label :for="idCampo">Pergunta de segurança</label>
    <p v-if="falhou" class="aviso" role="alert">
      Não foi possível carregar a pergunta.
      <button type="button" class="link" @click="recarregar">Tentar de novo</button>
    </p>
    <template v-else>
      <p class="pergunta" aria-live="polite">{{ pergunta || 'Carregando...' }}</p>
      <div class="linha-captcha">
        <input
          :id="idCampo" v-model="resposta" type="text" inputmode="numeric" autocomplete="off"
          maxlength="3" placeholder="Sua resposta" required
        />
        <button type="button" class="btn btn-sec" :disabled="carregando" @click="recarregar">Outra pergunta</button>
      </div>
    </template>
    <span v-if="erro" class="erro-campo">{{ erro }}</span>
  </div>
</template>

<style scoped>
.pergunta { margin: 0; font-weight: 700; font-size: 1.15rem; }
.linha-captcha { display: flex; gap: .6rem; flex-wrap: wrap; }
.linha-captcha input { max-width: 11rem; }
.link { background: none; border: 0; padding: 0; color: inherit; text-decoration: underline; font: inherit; font-weight: 700; cursor: pointer; }
</style>
