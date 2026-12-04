<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import http, { lerErro } from '../api/http'
import AnimalCard from '../components/AnimalCard.vue'
import { ESPECIES, SEXOS, PORTES, FAIXAS } from '../utils/labels'

const animais = ref([])
const filtros = reactive({ especie: '', porte: '', sexo: '', faixaEtaria: '' })
const pagina = ref(0)
const totalPaginas = ref(0)
const carregando = ref(false)
const erro = ref('')

async function carregar() {
  carregando.value = true
  erro.value = ''
  try {
    // só envia os filtros preenchidos
    const params = { page: pagina.value }
    for (const [k, v] of Object.entries(filtros)) if (v) params[k] = v
    const { data } = await http.get('/animais', { params })
    animais.value = data.content
    totalPaginas.value = data.totalPages
  } catch (e) {
    erro.value = lerErro(e).mensagem
  } finally {
    carregando.value = false
  }
}

watch(filtros, () => { pagina.value = 0; carregar() })
watch(pagina, carregar)
onMounted(carregar)

const passos = [
  { titulo: 'Escolha um animal', texto: 'Veja quem está esperando por um lar e use os filtros para achar o perfil ideal.' },
  { titulo: 'Preencha o pedido de adoção', texto: 'Informe seu nome, contato, cidade e tipo de moradia. É só nessa etapa que pedimos seus dados.' },
  { titulo: 'A ONG analisa', texto: 'Mais de uma família pode se interessar. A equipe escolhe a mais adequada e entra em contato.' },
  { titulo: 'Assine o termo e leve para casa', texto: 'Adoção consciente é um compromisso: castração, vacinas e nunca abandonar.' }
]
</script>

<template>
  <section class="hero">
    <div class="container hero-in">
      <div>
        <h1>Amor, respeito e cuidado também fazem parte do IF!</h1>
        <p class="lead">
          O IF Pets é a campanha de adoção consciente do IFBA Campus Brumado. Aqui você conhece os animais
          abandonados do município que estão esperando uma família.
        </p>
        <p class="data">Dia de Confluência: dezembro de 2026, no estacionamento do IFBA Campus Brumado.</p>
        <p class="acoes">
          <a href="#animais" class="btn">Ver animais para adoção</a>
          <RouterLink :to="{ name: 'animal-novo' }" class="btn btn-sec">Cadastrar um animal</RouterLink>
          <a href="#como-funciona" class="btn btn-sec">Como funciona</a>
        </p>
      </div>
    </div>
  </section>

  <section class="secao container sobre" id="sobre">
    <h2>Por que esta campanha existe</h2>
    <p>
      Brumado tem um número expressivo de animais abandonados. É um problema que não se resolve com boa vontade
      isolada: pede parceria entre escola, prefeitura, ONGs, empresas e moradores.
    </p>
    <p>
      Estudantes do 3º ano de Informática do IFBA, junto da Prefeitura, da OAB, da Câmara de Vereadores, da ONG Auau
      e da Magnesita, trabalham por um Projeto de Lei de Adoção Consciente e por um canal simples para que
      cada animal encontre um lar responsável.
    </p>
  </section>

  <section class="secao container" id="animais">
    <h2>Animais para adoção</h2>
    <p class="chamada">
      Conhece um animal que precisa de um lar?
      <RouterLink :to="{ name: 'animal-novo' }">Cadastre-o aqui</RouterLink>. É rápido e não pede dados pessoais.
    </p>

    <form class="filtros" @submit.prevent aria-label="Filtros">
      <div class="grupo">
        <label for="f-especie">Espécie</label>
        <select id="f-especie" v-model="filtros.especie">
          <option value="">Todas</option>
          <option v-for="(nome, chave) in ESPECIES" :key="chave" :value="chave">{{ nome }}</option>
        </select>
      </div>
      <div class="grupo">
        <label for="f-porte">Porte</label>
        <select id="f-porte" v-model="filtros.porte">
          <option value="">Todos</option>
          <option v-for="(nome, chave) in PORTES" :key="chave" :value="chave">{{ nome }}</option>
        </select>
      </div>
      <div class="grupo">
        <label for="f-idade">Idade</label>
        <select id="f-idade" v-model="filtros.faixaEtaria">
          <option value="">Todas</option>
          <option v-for="(nome, chave) in FAIXAS" :key="chave" :value="chave">{{ nome }}</option>
        </select>
      </div>
      <div class="grupo">
        <label for="f-sexo">Sexo</label>
        <select id="f-sexo" v-model="filtros.sexo">
          <option value="">Todos</option>
          <option v-for="(nome, chave) in SEXOS" :key="chave" :value="chave">{{ nome }}</option>
        </select>
      </div>
    </form>

    <p v-if="erro" class="aviso" role="alert">{{ erro }}</p>
    <p v-else-if="carregando" role="status">Carregando animais...</p>
    <div v-else-if="!animais.length" class="vazio">
      <p>Nenhum animal encontrado com esses filtros. Tente limpar a busca ou volte em breve.</p>
    </div>
    <div v-else class="grade">
      <AnimalCard v-for="a in animais" :key="a.id" :animal="a" />
    </div>

    <nav v-if="totalPaginas > 1" class="paginacao" aria-label="Paginação">
      <button class="btn btn-sec" :disabled="pagina === 0" @click="pagina--">Anterior</button>
      <span>Página {{ pagina + 1 }} de {{ totalPaginas }}</span>
      <button class="btn btn-sec" :disabled="pagina + 1 >= totalPaginas" @click="pagina++">Próxima</button>
    </nav>
  </section>

  <section class="secao como" id="como-funciona">
    <div class="container">
      <h2>Como funciona a adoção</h2>
      <ol class="passos">
        <li v-for="p in passos" :key="p.titulo">
          <h3>{{ p.titulo }}</h3>
          <p>{{ p.texto }}</p>
        </li>
      </ol>
    </div>
  </section>
</template>

<style scoped>
.hero { background: var(--verde-escuro); color: var(--creme); padding: clamp(2.5rem, 7vw, 5rem) 0; }
.hero h1 { color: var(--creme); max-width: 18ch; }
.hero .lead { font-size: clamp(1.05rem, 1vw + .85rem, 1.25rem); max-width: 52ch; }
.hero .data { color: var(--dourado); font-weight: 700; }
.acoes { display: flex; gap: .8rem; flex-wrap: wrap; }
@media (max-width: 560px) { .acoes { flex-direction: column; } .acoes .btn { width: 100%; } }
.hero .btn { background: var(--dourado); border-color: var(--dourado); color: var(--marrom); }
.hero .btn:hover { background: #f0bd72; border-color: #f0bd72; }
.hero .btn-sec { background: transparent; border-color: var(--creme); color: var(--creme); }
.hero .btn-sec:hover { background: rgba(247, 242, 231, .15); }

.sobre { padding-bottom: 0; }
.chamada { margin-bottom: 1.2rem; }
.filtros { display: grid; gap: 1rem; grid-template-columns: repeat(auto-fill, minmax(min(150px, 100%), 1fr)); max-width: 56rem; margin-bottom: 1.5rem; }
.grade { display: grid; gap: 1.4rem; grid-template-columns: repeat(auto-fill, minmax(min(250px, 100%), 1fr)); }
.paginacao { display: flex; gap: 1rem; align-items: center; justify-content: center; margin-top: 2rem; flex-wrap: wrap; }

.como { background: var(--verde-claro); }
.passos { list-style: none; padding: 0; margin: 1.5rem 0 0; display: grid; gap: 1.5rem; grid-template-columns: repeat(auto-fit, minmax(min(220px, 100%), 1fr)); counter-reset: passo; }
.passos li { counter-increment: passo; background: var(--papel); border-radius: var(--raio); padding: 1.2rem; }
.passos li::before { content: counter(passo); display: grid; place-items: center; width: 2.2rem; height: 2.2rem; border-radius: 50%; background: var(--verde); color: #fff; font: 700 1.1rem var(--fonte-titulo); margin-bottom: .6rem; }
.passos h3 { font-size: 1.2rem; }
.passos p { margin: 0; }
</style>
