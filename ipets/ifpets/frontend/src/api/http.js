import axios from 'axios'

// Todas as chamadas à API passam por aqui. O token (se existir) vai no header.
const http = axios.create({ baseURL: import.meta.env.VITE_API_URL || '/api' })

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  (r) => r,
  (erro) => {
    // Token expirado em rota protegida: limpa e manda para o login
    if (erro.response?.status === 401 && localStorage.getItem('token')) {
      localStorage.removeItem('token')
      localStorage.removeItem('nome')
      localStorage.removeItem('papel')
      window.location.href = '/login'
    }
    return Promise.reject(erro)
  }
)

/** Extrai { mensagem, campos } do erro padronizado da API. */
export function lerErro(erro) {
  const d = erro.response?.data
  return {
    mensagem: d?.mensagem || 'Não foi possível concluir. Tente novamente em instantes.',
    campos: d?.campos || {}
  }
}

export default http
