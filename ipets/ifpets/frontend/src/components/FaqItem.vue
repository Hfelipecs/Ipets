<script setup>
import { useId } from 'vue'

// Pergunta que abre e fecha com animação. Quem controla qual está aberta é o pai (v-model:aberto).
defineProps({ pergunta: { type: String, required: true } })
const aberto = defineModel('aberto', { default: false })
const id = useId()
</script>

<template>
  <div class="faq" :class="{ aberto }">
    <h4 class="faq-titulo">
      <button
        :id="`${id}-botao`" type="button" class="faq-botao"
        :aria-expanded="aberto" :aria-controls="`${id}-painel`" @click="aberto = !aberto"
      >
        <span>{{ pergunta }}</span>
        <span class="faq-icone" aria-hidden="true"></span>
      </button>
    </h4>
    <div :id="`${id}-painel`" class="faq-painel" role="region" :aria-labelledby="`${id}-botao`">
      <div class="faq-miolo">
        <div class="faq-texto"><slot /></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.faq { border-top: 1px solid rgba(247, 242, 231, .22); }
.faq:last-child { border-bottom: 1px solid rgba(247, 242, 231, .22); }
.faq-titulo { margin: 0; font: inherit; }

.faq-botao {
  display: flex; align-items: center; justify-content: space-between; gap: 1rem; width: 100%;
  padding: 1rem .25rem; min-height: 3.25rem; background: none; border: 0; color: var(--creme);
  font: 700 1.05rem/1.35 var(--fonte-corpo); text-align: left; cursor: pointer;
  transition: color .25s, padding .4s var(--ease);
}
.faq-botao:hover, .aberto .faq-botao { color: var(--dourado); }
.aberto .faq-botao { padding-left: .6rem; }

/* + que vira − (a barra vertical gira e some) dentro de um círculo que se preenche */
.faq-icone {
  position: relative; flex: none; width: 2rem; height: 2rem; border-radius: 50%;
  border: 2px solid rgba(247, 242, 231, .4);
  transition: background-color .3s, border-color .3s, rotate .5s var(--ease);
}
.faq-icone::before, .faq-icone::after {
  content: ''; position: absolute; left: 50%; top: 50%; width: .8rem; height: 2.5px; margin: -1.25px 0 0 -.4rem;
  border-radius: 2px; background: currentColor; transition: transform .5s var(--ease), background-color .3s;
}
.faq-icone::after { transform: rotate(90deg); }
.faq-botao:hover .faq-icone { border-color: var(--dourado); }
.aberto .faq-icone { background: var(--dourado); border-color: var(--dourado); rotate: 180deg; color: var(--verde-escuro); }
.aberto .faq-icone::after { transform: rotate(0deg); }

/* A altura vai de 0 ao tamanho real do texto; o texto entra com um leve atraso. */
.faq-painel {
  display: grid; grid-template-rows: 0fr; visibility: hidden;
  transition: grid-template-rows .5s var(--ease), visibility 0s .5s;
}
.aberto .faq-painel { grid-template-rows: 1fr; visibility: visible; transition: grid-template-rows .5s var(--ease), visibility 0s; }
.faq-miolo { min-height: 0; overflow: hidden; }
.faq-texto {
  padding: 0 .25rem 1.1rem .6rem; opacity: 0; transform: translateY(-8px);
  transition: opacity .2s, transform .3s var(--ease);
}
.aberto .faq-texto { opacity: 1; transform: none; transition: opacity .4s ease .12s, transform .55s var(--ease) .1s; }
.faq-texto :deep(p) { margin: 0; max-width: 58ch; color: rgba(247, 242, 231, .92); }
.faq-texto :deep(a) { font-weight: 700; }
</style>
