<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { useAuth } from './stores/auth'
import AppFooter from './components/AppFooter.vue'

const auth = useAuth()
const router = useRouter()
const route = useRoute()

function sair() {
  auth.sair()
  router.push('/')
}

// Links do menu. Quem está logado ganha mais itens, então o menu "em linha"
// precisa de mais largura antes de virar o menu suspenso.
const itens = computed(() => [
  { to: { name: 'home', hash: '#animais' }, texto: 'Animais' },
  { to: { name: 'home', hash: '#como-funciona' }, texto: 'Como funciona' },
  { to: { name: 'animal-novo' }, texto: 'Cadastrar animal' },
  { to: { hash: '#suporte' }, texto: 'Suporte' },
  ...(auth.logado
    ? [
        { to: '/admin/adocoes', texto: 'Solicitações' },
        { to: '/admin/animais', texto: 'Gerenciar animais' },
        ...(auth.ehAdmin ? [{ to: '/admin/usuarios', texto: 'Usuários' }] : [])
      ]
    : [])
])

const larguraTela = ref(window.innerWidth)
const larguraMinima = computed(() => (!auth.logado ? 780 : auth.ehAdmin ? 1100 : 1000))
const emLinha = computed(() => larguraTela.value >= larguraMinima.value)

const aberto = ref(false)
const topo = ref(null)
const botao = ref(null)

function alternar() { aberto.value = !aberto.value }
function fechar() { aberto.value = false }

function aoRedimensionar() { larguraTela.value = window.innerWidth }
function aoTeclar(e) {
  if (e.key === 'Escape' && aberto.value) { fechar(); botao.value?.focus() }
}
function aoClicar(e) {
  if (aberto.value && topo.value && !topo.value.contains(e.target)) fechar()
}

watch(() => route.fullPath, fechar)   // trocou de página: fecha o menu
watch(emLinha, (v) => { if (v) fechar() })

onMounted(() => {
  window.addEventListener('resize', aoRedimensionar, { passive: true })
  document.addEventListener('keydown', aoTeclar)
  document.addEventListener('pointerdown', aoClicar)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', aoRedimensionar)
  document.removeEventListener('keydown', aoTeclar)
  document.removeEventListener('pointerdown', aoClicar)
})
</script>

<template>
  <header ref="topo" class="topo" :class="{ 'em-linha': emLinha, aberto }">
    <div class="container topo-in">
      <RouterLink to="/" class="marca" aria-label="IPets, página inicial">
        <span class="marca-pets">IPets</span>
      </RouterLink>

      <button
        ref="botao" type="button" class="burger" :aria-expanded="aberto" aria-controls="menu-principal"
        @click="alternar"
      >
        <span class="burger-barras" aria-hidden="true"><i></i><i></i><i></i></span>
        <span>{{ aberto ? 'Fechar' : 'Menu' }}</span>
      </button>

      <div id="menu-principal" class="menu-wrap">
        <nav class="menu" aria-label="Principal">
          <div class="menu-lista">
            <RouterLink v-for="(item, i) in itens" :key="item.texto" :to="item.to" :data-pagina="item.to.hash ? null : ''" :style="{ '--i': i }">
              {{ item.texto }}
            </RouterLink>
            <button v-if="auth.logado" class="link-btn" :style="{ '--i': itens.length }" @click="sair">Sair</button>
          </div>
        </nav>
      </div>
    </div>
  </header>

  <main>
    <RouterView />
  </main>

  <AppFooter />
</template>

<style scoped>
.topo {
  position: sticky; top: 0; z-index: 20;
  background: rgba(255, 253, 248, .94);
  -webkit-backdrop-filter: saturate(1.4) blur(10px); backdrop-filter: saturate(1.4) blur(10px);
  border-bottom: 1px solid var(--borda);
}
.topo-in { display: flex; align-items: center; justify-content: space-between; gap: 1rem; padding: .5rem 0; }

.marca { display: flex; align-items: center; gap: .35rem; text-decoration: none; font-family: var(--fonte-titulo); font-size: 1.6rem; font-weight: 700; }
.marca-if { background: var(--verde-escuro); color: var(--creme); padding: 0 .45rem; border-radius: 8px; }
.marca-pets { color: var(--marrom); }

/* ---------- Botão do menu (celular e tablet) ---------- */
.burger {
  display: inline-flex; align-items: center; gap: .6rem; min-height: 2.75rem; padding: .35rem .95rem .35rem .8rem;
  border: 2px solid var(--borda); border-radius: 999px; background: var(--papel); color: var(--verde-escuro);
  font: 700 1rem var(--fonte-corpo); cursor: pointer;
  transition: background-color .2s, border-color .2s;
}
.burger:hover, .aberto .burger { background: var(--verde-claro); border-color: var(--verde); }
.burger-barras { position: relative; width: 1.15rem; height: .95rem; }
.burger-barras i {
  position: absolute; left: 0; width: 100%; height: 2.5px; border-radius: 2px; background: currentColor;
  transition: transform .45s var(--ease), opacity .2s, top .45s var(--ease);
}
.burger-barras i:nth-child(1) { top: 0; }
.burger-barras i:nth-child(2) { top: calc(50% - 1.25px); }
.burger-barras i:nth-child(3) { top: calc(100% - 2.5px); }
.aberto .burger-barras i:nth-child(1) { top: calc(50% - 1.25px); transform: rotate(45deg); }
.aberto .burger-barras i:nth-child(2) { opacity: 0; transform: scaleX(.2); }
.aberto .burger-barras i:nth-child(3) { top: calc(50% - 1.25px); transform: rotate(-45deg); }

/* ---------- Menu suspenso (celular e tablet) ---------- */
/* A altura anima de 0 até o tamanho real (grid 0fr -> 1fr), sem precisar medir nada em JS. */
.menu-wrap {
  position: absolute; top: 100%; left: 0; right: 0;
  display: grid; grid-template-rows: 0fr; visibility: hidden;
  background: var(--papel); border-bottom: 1px solid var(--borda); box-shadow: 0 22px 30px -22px rgba(31, 63, 32, .5);
  transition: grid-template-rows .42s var(--ease), visibility 0s .42s;
}
.aberto .menu-wrap { grid-template-rows: 1fr; visibility: visible; transition: grid-template-rows .42s var(--ease), visibility 0s; }
.menu { min-height: 0; overflow: hidden; }
.menu-lista {
  width: min(var(--largura), 100% - var(--margem) * 2); margin-inline: auto;
  display: flex; flex-direction: column; padding: .4rem 0 1rem;
}
.menu-lista > * {
  opacity: 0; transform: translateY(-10px);
  transition: opacity .2s, transform .3s var(--ease), color .2s;
}
.aberto .menu-lista > * {
  opacity: 1; transform: none;
  transition: opacity .35s ease calc(var(--i) * 40ms + 60ms), transform .5s var(--ease) calc(var(--i) * 40ms + 60ms), color .2s;
}
.menu a, .link-btn {
  display: block; width: 100%; text-align: left; padding: .85rem .15rem; min-height: 2.9rem;
  border-bottom: 1px solid rgba(217, 207, 187, .6);
  font: 700 1.1rem var(--fonte-corpo); text-decoration: none; color: var(--marrom);
}
.menu a:hover, .menu a[data-pagina].router-link-exact-active { color: var(--verde); }
/* só links de página ficam marcados; os de âncora (#animais...) não, pois o Vue Router ignora o hash */
.menu a[data-pagina].router-link-exact-active { box-shadow: inset 3px 0 0 var(--dourado); padding-left: .8rem; }
.link-btn { background: none; border: 0; color: var(--erro); cursor: pointer; }

/* ---------- Menu em linha (telas largas) ---------- */
.em-linha .burger { display: none; }
.em-linha .menu-wrap {
  position: static; display: block; visibility: visible; background: none; border: 0; box-shadow: none; transition: none;
}
.em-linha .menu { overflow: visible; }
.em-linha .menu-lista { width: auto; flex-direction: row; align-items: center; gap: clamp(.9rem, 1.7vw, 1.5rem); padding: 0; }
.em-linha .menu-lista > * { opacity: 1; transform: none; transition: color .2s; }
.em-linha .menu a, .em-linha .link-btn { display: inline-block; width: auto; min-height: 0; padding: .3rem 0; border: 0; font-size: 1rem; box-shadow: none; position: relative; }
.em-linha .menu a[data-pagina].router-link-exact-active { padding-left: 0; }
.em-linha .menu a::after {
  content: ''; position: absolute; left: 0; right: 0; bottom: 0; height: 2.5px; border-radius: 2px; background: var(--dourado);
  transform: scaleX(0); transform-origin: left; transition: transform .35s var(--ease);
}
.em-linha .menu a:hover::after, .em-linha .menu a[data-pagina].router-link-exact-active::after { transform: scaleX(1); }
.em-linha .link-btn:hover { text-decoration: underline; text-underline-offset: 4px; }

@media (max-width: 380px) {
  .marca { font-size: 1.4rem; }
  .burger { padding-inline: .7rem; }
}
</style>
