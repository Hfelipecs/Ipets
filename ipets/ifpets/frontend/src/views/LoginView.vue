<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuth } from '../stores/auth'
import { lerErro } from '../api/http'

const auth = useAuth()
const router = useRouter()
const route = useRoute()
const form = reactive({ email: '', senha: '' })
const erro = ref('')
const enviando = ref(false)

async function entrar() {
  erro.value = ''
  enviando.value = true
  try {
    await auth.entrar(form.email, form.senha)
    router.push(route.query.redirect || '/admin/adocoes')
  } catch (e) {
    erro.value = lerErro(e).mensagem
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <div class="container secao">
    <h1>Entrar</h1>
    <p>Acesso exclusivo para integrantes das ONGs e administradores (análise de pedidos de adoção e moderação). Para cadastrar um animal não é preciso entrar.</p>
    <form class="form" @submit.prevent="entrar">
      <div class="grupo"><label for="email">E-mail</label><input id="email" v-model="form.email" type="email" required autocomplete="username" /></div>
      <div class="grupo"><label for="senha">Senha</label><input id="senha" v-model="form.senha" type="password" required autocomplete="current-password" /></div>
      <p v-if="erro" class="aviso" role="alert">{{ erro }}</p>
      <button class="btn" :disabled="enviando">{{ enviando ? 'Entrando...' : 'Entrar' }}</button>
    </form>
  </div>
</template>
