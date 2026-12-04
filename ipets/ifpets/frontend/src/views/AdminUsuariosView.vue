<script setup>
import { onMounted, reactive, ref } from 'vue'
import http, { lerErro } from '../api/http'
import { PAPEIS } from '../utils/labels'

const lista = ref([])
const carregando = ref(true)
const erro = ref('')
const ok = ref('')
const erros = ref({})
const enviando = ref(false)
const vazio = () => ({ nome: '', email: '', senha: '', papel: 'ONG' })
const form = reactive(vazio())

async function carregar() {
  try {
    lista.value = (await http.get('/admin/usuarios')).data
  } catch (e) {
    erro.value = lerErro(e).mensagem
  } finally {
    carregando.value = false
  }
}

async function criar() {
  erro.value = ''; ok.value = ''; erros.value = {}; enviando.value = true
  try {
    await http.post('/admin/usuarios', { ...form })
    ok.value = `Conta de ${form.nome} criada. Passe o e-mail e a senha para a pessoa e peça para guardar com cuidado.`
    Object.assign(form, vazio())
    await carregar()
  } catch (e) {
    const r = lerErro(e)
    erro.value = r.mensagem
    erros.value = r.campos
  } finally {
    enviando.value = false
  }
}

async function alternar(u) {
  erro.value = ''; ok.value = ''
  const novo = !u.ativo
  if (!novo && !confirm(`Desativar a conta de ${u.nome}? A pessoa perde o acesso na hora.`)) return
  try {
    await http.patch(`/admin/usuarios/${u.id}/ativo`, { ativo: novo })
    await carregar()
  } catch (e) {
    erro.value = lerErro(e).mensagem
  }
}

async function redefinir(u) {
  erro.value = ''; ok.value = ''
  const senha = window.prompt(`Nova senha para ${u.nome} (de 8 a 72 caracteres):`)
  if (!senha) return
  try {
    await http.patch(`/admin/usuarios/${u.id}/senha`, { senha })
    ok.value = `Senha de ${u.nome} redefinida.`
  } catch (e) {
    const r = lerErro(e)
    erro.value = r.campos?.senha || r.mensagem
  }
}

onMounted(carregar)
</script>

<template>
  <div class="container secao">
    <h1>Usuários</h1>
    <p>Contas de quem analisa pedidos de adoção e modera os animais cadastrados. Só administradores veem esta página.</p>

    <p v-if="ok" class="ok" role="status">{{ ok }}</p>
    <p v-if="erro" class="aviso" role="alert">{{ erro }}</p>

    <h2>Nova conta</h2>
    <form class="form" @submit.prevent="criar" novalidate>
      <div class="linha">
        <div class="grupo">
          <label for="u-nome">Nome</label>
          <input id="u-nome" v-model="form.nome" type="text" maxlength="120" required />
          <span v-if="erros.nome" class="erro-campo">{{ erros.nome }}</span>
        </div>
        <div class="grupo">
          <label for="u-email">E-mail</label>
          <input id="u-email" v-model="form.email" type="email" maxlength="160" required autocomplete="off" />
          <span v-if="erros.email" class="erro-campo">{{ erros.email }}</span>
        </div>
      </div>
      <div class="linha">
        <div class="grupo">
          <label for="u-senha">Senha inicial</label>
          <input id="u-senha" v-model="form.senha" type="password" minlength="8" maxlength="72" required autocomplete="new-password" />
          <span v-if="erros.senha" class="erro-campo">{{ erros.senha }}</span>
        </div>
        <div class="grupo">
          <label for="u-papel">Perfil</label>
          <select id="u-papel" v-model="form.papel">
            <option v-for="(n, k) in PAPEIS" :key="k" :value="k">{{ n }}</option>
          </select>
        </div>
      </div>
      <button class="btn" :disabled="enviando">{{ enviando ? 'Criando...' : 'Criar conta' }}</button>
    </form>

    <h2 class="titulo-lista">Contas existentes</h2>
    <p v-if="carregando" role="status">Carregando...</p>
    <ul v-else class="lista">
      <li v-for="u in lista" :key="u.id" class="item" :class="{ inativo: !u.ativo }">
        <div>
          <strong>{{ u.nome }}</strong>
          <span class="papel">{{ PAPEIS[u.papel] }}</span>
          <span v-if="!u.ativo" class="papel desativada">Desativada</span>
          <br />{{ u.email }}
        </div>
        <div class="acoes">
          <button class="btn btn-sec" @click="redefinir(u)">Redefinir senha</button>
          <button class="btn btn-sec" @click="alternar(u)">{{ u.ativo ? 'Desativar' : 'Reativar' }}</button>
        </div>
      </li>
    </ul>
  </div>
</template>

<style scoped>
.titulo-lista { margin-top: 2.5rem; }
.lista { list-style: none; padding: 0; display: grid; gap: .8rem; max-width: 760px; }
.item > div:first-child { min-width: 0; overflow-wrap: anywhere; }
.item { display: flex; justify-content: space-between; align-items: center; gap: 1rem; flex-wrap: wrap; background: var(--papel); border: 1px solid var(--borda); border-radius: var(--raio); padding: .8rem 1.1rem; }
.item.inativo { opacity: .65; }
.papel { margin-left: .6rem; font-size: .85rem; font-weight: 700; padding: .05rem .6rem; border-radius: 999px; background: var(--verde-claro); color: var(--verde-escuro); }
.papel.desativada { background: #f8e2dd; color: var(--erro); }
.acoes { display: flex; gap: .5rem; flex-wrap: wrap; }
.acoes .btn { padding: .4rem 1rem; font-size: .92rem; }
@media (max-width: 560px) { .acoes { width: 100%; } .acoes .btn { flex: 1 1 auto; } }
</style>
