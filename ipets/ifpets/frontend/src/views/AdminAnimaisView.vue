<script setup>
import { onMounted, ref } from 'vue'
import http, { lerErro } from '../api/http'
import { ESPECIES, SEXOS, PORTES, STATUS_ANIMAL, formatarIdade, formatarData } from '../utils/labels'

const lista = ref([])
const pagina = ref(0)
const totalPaginas = ref(0)
const erro = ref('')
const carregando = ref(true)

async function carregar() {
  carregando.value = true
  try {
    const { data } = await http.get('/admin/animais', { params: { page: pagina.value, size: 20 } })
    lista.value = data.content
    totalPaginas.value = data.totalPages
  } catch (e) {
    erro.value = lerErro(e).mensagem
  } finally {
    carregando.value = false
  }
}

async function mudarStatus(a, status) {
  erro.value = ''
  try {
    await http.patch(`/admin/animais/${a.id}/status`, { status })
    await carregar()
  } catch (e) {
    erro.value = lerErro(e).mensagem
  }
}

async function excluir(a) {
  erro.value = ''
  if (!confirm(`Excluir ${a.nome} e as fotos dele? Isso não pode ser desfeito.`)) return
  try {
    await http.delete(`/admin/animais/${a.id}`)
    await carregar()
  } catch (e) {
    erro.value = lerErro(e).mensagem
  }
}

function irParaPagina(n) {
  pagina.value = n
  carregar()
}

onMounted(carregar)
</script>

<template>
  <div class="container secao">
    <h1>Gerenciar animais</h1>
    <p>
      Qualquer pessoa pode cadastrar animais. Aqui a equipe tira da vitrine (ocultar) ou exclui cadastros indevidos,
      falsos ou repetidos. Animais com pedidos de adoção só podem ser ocultados.
    </p>

    <p v-if="erro" class="aviso" role="alert">{{ erro }}</p>
    <p v-if="carregando" role="status">Carregando...</p>
    <p v-else-if="!lista.length" class="vazio">Nenhum animal cadastrado ainda.</p>

    <ul class="lista">
      <li v-for="a in lista" :key="a.id" class="item">
        <img v-if="a.fotos.length" :src="a.fotos[0]" :alt="`Foto de ${a.nome}`" loading="lazy" />
        <div v-else class="sem-foto">Sem foto</div>
        <div class="info">
          <header>
            <h2>{{ a.nome }}</h2>
            <span class="status" :data-status="a.status">{{ STATUS_ANIMAL[a.status] }}</span>
          </header>
          <p>
            {{ ESPECIES[a.especie] }}, {{ a.raca }}. {{ SEXOS[a.sexo] }}, porte {{ PORTES[a.porte].toLowerCase() }},
            {{ formatarIdade(a.idadeMeses) }}.
            {{ a.castrado ? 'Castrado.' : '' }} {{ a.vacinado ? 'Vacinado.' : '' }}
          </p>
          <p class="data">Cadastrado em {{ formatarData(a.criadoEm) }}. {{ a.fotos.length }} foto(s).</p>
          <div class="acoes">
            <button v-if="a.status === 'OCULTO'" class="btn btn-sec" @click="mudarStatus(a, 'DISPONIVEL')">Mostrar na vitrine</button>
            <button v-else-if="a.status === 'DISPONIVEL'" class="btn btn-sec" @click="mudarStatus(a, 'OCULTO')">Ocultar da vitrine</button>
            <button class="btn btn-sec perigo" @click="excluir(a)">Excluir</button>
          </div>
        </div>
      </li>
    </ul>

    <nav v-if="totalPaginas > 1" class="paginacao" aria-label="Paginação">
      <button class="btn btn-sec" :disabled="pagina === 0" @click="irParaPagina(pagina - 1)">Anterior</button>
      <span>Página {{ pagina + 1 }} de {{ totalPaginas }}</span>
      <button class="btn btn-sec" :disabled="pagina + 1 >= totalPaginas" @click="irParaPagina(pagina + 1)">Próxima</button>
    </nav>
  </div>
</template>

<style scoped>
.lista { list-style: none; padding: 0; display: grid; gap: 1rem; }
.item { display: grid; grid-template-columns: 120px minmax(0, 1fr); gap: 1rem; background: var(--papel); border: 1px solid var(--borda); border-radius: var(--raio); padding: 1rem; }
.item img, .sem-foto { width: 120px; height: 90px; object-fit: cover; border-radius: 10px; }
.sem-foto { display: grid; place-items: center; background: var(--verde-claro); color: var(--verde); font-weight: 700; font-size: .85rem; }
.item header { display: flex; justify-content: space-between; align-items: center; gap: .4rem 1rem; flex-wrap: wrap; }
.item h2 { font-size: 1.3rem; margin: 0; }
.item p { margin: 0 0 .4rem; max-width: none; }
.data { color: var(--verde); font-size: .9rem; }
.status { font-weight: 700; padding: .1rem .7rem; border-radius: 999px; background: var(--verde-claro); color: var(--verde-escuro); }
.status[data-status='ADOTADO'] { background: #cfe3c0; }
.status[data-status='OCULTO'] { background: #f8e2dd; color: var(--erro); }
.acoes { display: flex; gap: .6rem; flex-wrap: wrap; margin-top: .4rem; }
.perigo { color: var(--erro); border-color: var(--erro); }
.perigo:hover { background: #f8e2dd; color: var(--erro); }
.paginacao { display: flex; gap: 1rem; align-items: center; justify-content: center; margin-top: 2rem; flex-wrap: wrap; }
@media (max-width: 560px) {
  .item { grid-template-columns: minmax(0, 1fr); }
  .item img, .sem-foto { width: 100%; height: auto; aspect-ratio: 16 / 10; max-height: 14rem; }
  .acoes .btn { flex: 1 1 100%; }
}
</style>
