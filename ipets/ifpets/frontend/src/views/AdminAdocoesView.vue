<script setup>
import { onMounted, ref } from 'vue'
import http, { lerErro } from '../api/http'
import { MORADIAS, STATUS_SOLICITACAO, formatarTelefone, formatarData } from '../utils/labels'

const lista = ref([])
const erro = ref('')
const carregando = ref(true)

async function carregar() {
  try {
    lista.value = (await http.get('/admin/adocoes')).data
  } catch (e) {
    erro.value = lerErro(e).mensagem
  } finally {
    carregando.value = false
  }
}

async function mudar(item, status) {
  erro.value = ''
  if (status === 'APROVADA' && !confirm(`Aprovar ${item.nome} para adotar ${item.animalNome}? As demais solicitações deste animal serão recusadas.`)) return
  if (item.status === 'APROVADA' && status === 'RECUSADA' && !confirm(`Desfazer a adoção de ${item.animalNome} por ${item.nome}? O animal volta a aparecer como disponível.`)) return
  try {
    await http.patch(`/admin/adocoes/${item.id}/status`, { status })
    await carregar()
  } catch (e) {
    erro.value = lerErro(e).mensagem
  }
}

onMounted(carregar)
</script>

<template>
  <div class="container secao">
    <h1>Solicitações de adoção</h1>
    <p v-if="erro" class="aviso" role="alert">{{ erro }}</p>
    <p v-if="carregando" role="status">Carregando...</p>
    <p v-else-if="!lista.length" class="vazio">Ainda não há solicitações.</p>

    <ul class="lista">
      <li v-for="s in lista" :key="s.id" class="item">
        <header>
          <h2>{{ s.animalNome }}</h2>
          <span class="status" :data-status="s.status">{{ STATUS_SOLICITACAO[s.status] }}</span>
        </header>
        <p><strong>{{ s.nome }}</strong>, {{ s.cidade }}. Mora em: {{ MORADIAS[s.tipoMoradia].toLowerCase() }}.</p>
        <p>
          {{ formatarTelefone(s.telefone) }}
          <a :href="`https://wa.me/55${s.telefone}`" target="_blank" rel="noopener">Chamar no WhatsApp</a>
          <span v-if="s.email"> / {{ s.email }}</span>
        </p>
        <p class="data">Pedido de {{ formatarData(s.createdAt) }}</p>
        <div class="acoes">
          <template v-if="s.status === 'RECEBIDA' || s.status === 'EM_ANALISE'">
            <button class="btn btn-sec" @click="mudar(s, 'EM_ANALISE')" :disabled="s.status !== 'RECEBIDA'">Marcar em análise</button>
            <button class="btn" @click="mudar(s, 'APROVADA')">Aprovar</button>
            <button class="btn btn-sec" @click="mudar(s, 'RECUSADA')">Recusar</button>
          </template>
          <button v-else-if="s.status === 'APROVADA'" class="btn btn-sec" @click="mudar(s, 'RECUSADA')">Desfazer adoção</button>
          <button v-else class="btn btn-sec" @click="mudar(s, 'EM_ANALISE')">Reabrir análise</button>
        </div>
      </li>
    </ul>
  </div>
</template>

<style scoped>
.lista { list-style: none; padding: 0; display: grid; gap: 1rem; }
.item { background: var(--papel); border: 1px solid var(--borda); border-radius: var(--raio); padding: 1rem 1.2rem; }
.item header { display: flex; justify-content: space-between; align-items: center; gap: .4rem 1rem; flex-wrap: wrap; }
.item h2 { font-size: 1.3rem; margin: 0; }
.item p { margin: 0 0 .4rem; max-width: none; overflow-wrap: anywhere; }
.data { color: var(--verde); font-size: .9rem; }
.status { font-weight: 700; padding: .1rem .7rem; border-radius: 999px; background: var(--verde-claro); color: var(--verde-escuro); }
.status[data-status='APROVADA'] { background: #cfe3c0; }
.status[data-status='RECUSADA'] { background: #f8e2dd; color: var(--erro); }
.status[data-status='RECEBIDA'] { background: #f6e6c8; color: var(--marrom); }
.acoes { display: flex; gap: .6rem; flex-wrap: wrap; margin-top: .6rem; }
@media (max-width: 560px) { .acoes .btn { flex: 1 1 100%; } }
</style>
