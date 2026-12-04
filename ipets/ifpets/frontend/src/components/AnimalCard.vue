<script setup>
import { RouterLink } from 'vue-router'
import { ESPECIES, SEXOS, PORTES, formatarIdade } from '../utils/labels'

defineProps({ animal: { type: Object, required: true } })
</script>

<template>
  <article class="card">
    <img v-if="animal.fotos?.length" :src="animal.fotos[0]" :alt="`Foto de ${animal.nome}`" loading="lazy" />
    <div v-else class="sem-foto" role="img" :aria-label="`${animal.nome} ainda não tem foto`">Sem foto</div>
    <div class="corpo">
      <h3>{{ animal.nome }}</h3>
      <p class="dados">
        {{ ESPECIES[animal.especie] }}, {{ animal.raca }}<br />
        {{ SEXOS[animal.sexo] }}, porte {{ PORTES[animal.porte].toLowerCase() }}, {{ formatarIdade(animal.idadeMeses) }}
      </p>
      <p class="selos">
        <span v-if="animal.castrado">Castrado</span>
        <span v-if="animal.vacinado">Vacinado</span>
      </p>
      <RouterLink :to="{ name: 'adotar', params: { id: animal.id } }" class="btn">Quero adotar</RouterLink>
    </div>
  </article>
</template>

<style scoped>
.card { background: var(--papel); border: 1px solid var(--borda); border-radius: var(--raio); overflow: hidden; display: flex; flex-direction: column; }
img, .sem-foto { width: 100%; aspect-ratio: 4 / 3; object-fit: cover; }
.sem-foto { display: grid; place-items: center; background: var(--verde-claro); color: var(--verde); font-weight: 700; }
.corpo { padding: 1rem 1.1rem 1.2rem; display: grid; gap: .35rem; flex: 1; align-content: start; }
h3 { margin: 0; font-size: 1.4rem; }
.dados { margin: 0; font-size: .98rem; }
.selos { margin: 0; display: flex; flex-wrap: wrap; gap: .4rem; min-height: 1.6rem; }
.selos span { background: var(--verde-claro); color: var(--verde-escuro); font-size: .82rem; font-weight: 700; padding: .1rem .6rem; border-radius: 999px; }
.btn { margin-top: .4rem; }
</style>
