import { defineStore } from 'pinia'
import http from '../api/http'

export const useAuth = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    nome: localStorage.getItem('nome') || '',
    papel: localStorage.getItem('papel') || ''
  }),
  getters: {
    logado: (s) => !!s.token,
    ehAdmin: (s) => s.papel === 'ADMIN'
  },
  actions: {
    async entrar(email, senha) {
      const { data } = await http.post('/auth/login', { email, senha })
      this.token = data.token
      this.nome = data.nome
      this.papel = data.papel
      localStorage.setItem('token', data.token)
      localStorage.setItem('nome', data.nome)
      localStorage.setItem('papel', data.papel)
    },
    sair() {
      this.token = ''
      this.nome = ''
      this.papel = ''
      localStorage.removeItem('token')
      localStorage.removeItem('nome')
      localStorage.removeItem('papel')
    }
  }
})
