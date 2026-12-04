import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior(to) {
    if (to.hash) return { el: to.hash, behavior: 'smooth' }
    return { top: 0 }
  },
  routes: [
    { path: '/', name: 'home', component: HomeView },
    // Cadastro aberto a qualquer pessoa
    { path: '/animais/novo', name: 'animal-novo', component: () => import('../views/AnimalFormView.vue') },
    { path: '/adotar/sucesso', name: 'adocao-sucesso', component: () => import('../views/SucessoView.vue') },
    { path: '/adotar/:id', name: 'adotar', component: () => import('../views/AdocaoView.vue'), props: true },
    { path: '/termo-de-adocao', name: 'termo', component: () => import('../views/TermoView.vue') },
    { path: '/privacidade', name: 'privacidade', component: () => import('../views/PrivacidadeView.vue') },
    { path: '/login', name: 'login', component: () => import('../views/LoginView.vue') },
    // Área restrita (ONG/admin): análise de pedidos e moderação
    { path: '/admin/animais/novo', redirect: { name: 'animal-novo' } },   // endereço antigo
    { path: '/admin/animais', name: 'admin-animais', component: () => import('../views/AdminAnimaisView.vue'), meta: { requiresAuth: true } },
    { path: '/admin/adocoes', name: 'admin-adocoes', component: () => import('../views/AdminAdocoesView.vue'), meta: { requiresAuth: true } },
    // Somente administrador
    { path: '/admin/usuarios', name: 'admin-usuarios', component: () => import('../views/AdminUsuariosView.vue'), meta: { requiresAuth: true, requiresAdmin: true } }
  ]
})

router.beforeEach((to) => {
  if (to.meta.requiresAuth && !localStorage.getItem('token')) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin && localStorage.getItem('papel') !== 'ADMIN') {
    return { name: 'home' }
  }
})

export default router
